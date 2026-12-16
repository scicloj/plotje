(ns scicloj.plotje.impl.compositor
  "Composite-pose chrome layout, composite-pose->draft, and
   composite-draft->plan. Pure data-side: shared-scale reconciliation,
   chrome geometry computation, per-leaf opt adjustment. The
   plan-to-membrane rendering for composites lives in
   `render/composite.clj`, keeping this namespace free of membrane
   dependencies.

   Shared scales: the pose stage says which cells share an axis
   (impl.pose/shared-axis-groups), and `composite-draft->plan` measures
   what those cells draw, pools it, and plans each with the pooled
   extent.

   When the composite root carries a legend-producing mapping
   (:color/:size/:alpha), the chrome reserves a strip on the right
   of the grid; the per-leaf opts get :suppress-legend true so each
   cell hides its own legend, and the rendering side (render/
   composite.clj) draws ONE shared legend in the reserved strip."
  (:require [clojure.set]
            [clojure.string :as str]
            [tablecloth.api :as tc]
            [scicloj.plotje.impl.pose :as pose]
            [scicloj.plotje.impl.plan :as plan]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.resolve :as resolve]
            [scicloj.plotje.impl.scale :as scale]))

(defn- long-or [x default]
  (long (Math/round (double (or x default)))))

(defn- leaf-share
  "The share groups of a leaf (`pose/shared-axis-groups`), leaving out
   an axis mapped with `:scale false`: it measures in drawing units and
   has no domain to share."
  [leaf share]
  (let [unscaled? (fn [axis]
                    (false? (:scale (get-in leaf [:mapping axis]))))]
    (not-empty (into {} (remove (fn [[axis _]] (unscaled? axis))) share))))

(defn- shared-extents
  "The extent each sharing cell is planned with, as
   `{path {:x-scale-domain e :y-scale-domain e}}`.

   Every cell in a share group is asked what it draws
   (`plan/draft->extents`: its stats run, so a stack's top, an error
   bar's ends and a count are all in it), and a group's answers are
   pooled -- numbers by lowest and highest, categories by union, in the
   order of the data where the cells read one dataset
   (`plan/order-categories`) and cell by cell where they do not. The
   plan reads the pooled extent from the cell's opts as the extent its
   own values would give, and pads and anchors it there, so every cell
   of a group ends on one domain.

   An extent, not a `:domain`: a `:domain` says draw exactly this
   interval, and the plan honours it without padding, which is right
   for a domain the writer specified and wrong for one the cells were
   given.

   A `:domain` one member specifies for the shared axis is the group's:
   every member is planned as though it had specified it, exactly and
   unpadded, under `:x-shared-domain` / `:y-shared-domain` in its opts.
   Members specifying different domains, or a `:domain` beside another
   member's `:include`, report an error. A categorical `:domain` orders
   the pooled categories, as it orders the axis of one plot.

   An end of the pooled extent that a member keeps unpadded -- reported
   by `plan/draft->extents` as `:x-anchors` / `:y-anchors` -- is given
   to every member as `:x-shared-anchors` / `:y-shared-anchors`, so a
   bar's zero stays on the panel edge in the cells beside it too.

   One function with the facet's panels: both pool what is drawn and
   pad once. Until a stat's result is kept between the two passes, a
   sharing cell's stats run twice."
  [sub-drafts]
  (let [sharing (filter :share sub-drafts)
        measured (into {} (map (fn [{:keys [path draft opts]}]
                                 [path (plan/draft->extents draft opts)]))
                       sharing)
        members (for [{:keys [path share]} sharing
                      [axis {:keys [group order]}] share]
                  {:path path :axis axis :group group :order order})
        ;; The scale spec a member specifies for the shared axis, read where
        ;; the plan reads it -- the first of its draft layers naming one
        ;; (`plan/resolve-panel-domains`).
        draft-of (into {} (map (juxt :path :draft)) sharing)
        layers-of (fn [path] (let [d (draft-of path)] (if (map? d) [d] d)))
        spec-of (fn [{:keys [path axis]}]
                  (some (if (= axis :x) :x-scale :y-scale) (layers-of path)))
        specified (comp :domain spec-of)
        column-of (fn [{:keys [path axis]}] (some axis (layers-of path)))
        flipped? (fn [{:keys [path]}] (= :flip (some :coord (layers-of path))))
        ;; `:share-scales` names the axis as drawn.
        drawn-axis (fn [m] (if (flipped? m) ({:x :y :y :x} (:axis m)) (:axis m)))
        same (fn [d] (mapv #(if (number? %) (double %) %) d))]
    (reduce (fn [m [_ ms]]
              (let [specifying (filter specified ms)
                    domains (vals (group-by (comp same specified) specifying))
                    shared-axis (drawn-axis (first ms))
                    _ (when (next domains)
                        (let [[a b] (map first domains)]
                          (throw (ex-info
                                  (str "The cells sharing " shared-axis " specify different"
                                       " domains for it: " (pr-str (vec (specified a)))
                                       " in the cell drawing " (pr-str (column-of a))
                                       " and " (pr-str (vec (specified b)))
                                       " in the cell drawing " (pr-str (column-of b))
                                       ". A shared axis has one domain. Keep the :domain"
                                       " on one of these cells and take it off the"
                                       " others"
                                       ;; A scale on the arrangement reaches only
                                       ;; the cells specifying none, so on these
                                       ;; cells as they stand it changes nothing.
                                       (when-not (some flipped? ms)
                                         (str ", or take it off every cell and specify"
                                              " it once on the arrangement, (pj/scale"
                                              " <the arrangement> " shared-axis
                                              " {:domain ...})"))
                                       "; or leave " shared-axis " out of :share-scales and"
                                       " each cell keeps its own.")
                                  {:caller "share-scales"
                                   :axis shared-axis
                                   :domains (mapv (fn [g] {:domain (vec (specified (first g)))
                                                           :columns (mapv column-of g)
                                                           :paths (mapv :path g)})
                                                  domains)}))))
                    the-domain (some-> (first specifying) specified vec)
                    ;; On one plot a `:domain` and an `:include` for one
                    ;; axis report an error. Handed the group's domain,
                    ;; a member specifying an `:include` would be blamed
                    ;; for both, so the group says it here.
                    _ (when-let [inc (and the-domain (first (filter (comp :include spec-of) ms)))]
                        (throw (ex-info
                                (str "The cells sharing " shared-axis " specify both a :domain"
                                     " and an :include for it: :domain " (pr-str the-domain)
                                     " in the cell drawing " (pr-str (column-of (first specifying)))
                                     " and :include " (pr-str (:include (spec-of inc)))
                                     " in the cell drawing " (pr-str (column-of inc))
                                     ". A shared axis has one domain, and a :domain replaces"
                                     " the extent an :include adds to. Take one off, or leave "
                                     shared-axis " out of :share-scales.")
                                {:caller "share-scales" :axis shared-axis
                                 :domain the-domain :include (:include (spec-of inc))})))
                    ;; The members specifying a domain first: where the
                    ;; axis holds categories their order leads, as it
                    ;; does on a single plot.
                    ms' (concat specifying (remove specified ms))
                    pooled (plan/pool-extents (map #(get-in measured [(:path %) (:axis %)]) ms'))
                    _ (when (= :scicloj.plotje.impl.plan/mixed pooled)
                        (throw (ex-info
                                (str "The cells sharing an axis disagree about what it"
                                     " holds: some draw categories there and some draw"
                                     " numbers. Leave the axis out of :share-scales, or"
                                     " give the cells a column of one type.")
                                {:caller "share-scales"
                                 :extents (mapv #(get-in measured [(:path %) (:axis %)]) ms)})))
                    categories? (and (seq pooled) (not (number? (first pooled))))
                    pooled (if (and categories? (not the-domain))
                             (plan/order-categories pooled (some :order ms))
                             pooled)
                    ;; A specified domain on an axis of numbers or dates
                    ;; is the group's domain, exactly: every member is
                    ;; planned as though it had specified it.
                    exact (when (and the-domain (not categories?)) the-domain)
                    ;; An end of the pooled extent that one member keeps
                    ;; unpadded -- a bar's zero, an `:include` -- is kept
                    ;; unpadded by every member. Otherwise a point cell
                    ;; beside a bar cell padded below zero, and the
                    ;; settling pass (`settle-shared`) widened the bar
                    ;; cell to match: both drew bars standing off the
                    ;; panel edge, as neither does alone.
                    anchors (when (and (seq pooled) (not categories?))
                              (let [[lo hi] (map double pooled)
                                    anchor-key (if (= :x (:axis (first ms))) :x-anchors :y-anchors)]
                                (not-empty
                                 (vec (distinct
                                       (for [{:keys [path]} ms
                                             a (get-in measured [path anchor-key])
                                             :when (or (== a lo) (== a hi))]
                                         a))))))]
                (if (seq pooled)
                  (reduce (fn [m {:keys [path axis]}]
                            ;; An exact domain stands alone: handed the
                            ;; pooled extent beside it, a date axis
                            ;; picked its ticks over the extent and not
                            ;; over the domain, as a single plot does.
                            (if exact
                              (assoc-in m [path (if (= axis :x) :x-shared-domain :y-shared-domain)]
                                        exact)
                              (cond-> (-> m
                                          (assoc-in [path (if (= axis :x) :x-scale-domain :y-scale-domain)]
                                                    pooled)
                                          ;; Ticked at whole numbers only where
                                          ;; every member reads whole numbers, so
                                          ;; the cells of one domain agree.
                                          (assoc-in [path (if (= axis :x) :x-shared-whole? :y-shared-whole?)]
                                                    (every? #(get-in measured [(:path %) (if (= axis :x) :x-whole? :y-whole?)] true)
                                                            ms)))
                                anchors (assoc-in [path (if (= axis :x) :x-shared-anchors :y-shared-anchors)]
                                                  anchors))))
                          m ms)
                  m)))
            {}
            (group-by :group members))))

(defn- shared-floors
  "Where the planned cells of a share group ended on different domains,
   the widest of them for each of its cells, as `{path {axis [lo hi]}}`
   by data axis; empty where every group agrees. Categorical domains
   are left out: they are shared whole and nothing widens them."
  [sub-drafts sub-plots]
  (let [plan-of (into {} (map (juxt :path :plan)) sub-plots)
        final (fn [path axis]
                (let [doms (for [p (:panels (plan-of path))
                                 :let [k (if (= (= axis :x) (not= :flip (:coord p)))
                                           :x-domain :y-domain)
                                       d (get p k)]
                                 :when (and (sequential? d) (= 2 (count d)) (number? (first d)))]
                             d)]
                  (when (seq doms)
                    [(reduce min (map first doms)) (reduce max (map second doms))])))
        members (for [{:keys [path share]} sub-drafts
                      [axis {:keys [group]}] share
                      :let [d (final path axis)]
                      :when d]
                  {:path path :axis axis :group group :domain d})]
    (reduce (fn [m [_ ms]]
              (let [widest [(reduce min (map (comp first :domain) ms))
                            (reduce max (map (comp second :domain) ms))]]
                (if (every? #(= widest (:domain %)) ms)
                  m
                  (reduce (fn [m {:keys [path axis]}] (assoc-in m [path axis] widest)) m ms))))
            {}
            (group-by :group members))))

(defn- settle-shared
  "The planned cells, with the cells of every share group on one domain.

   A cell's numeric domain is widened after it is planned so that its
   text marks are drawn in full, by an amount that depends on its own
   labels and its own width. Two cells sharing an axis start from one
   pooled extent and can end apart. Where they do, they are planned
   again with the widest domain as a floor, which each may still widen
   for its labels; if they are still apart, once more with the floor
   and the fit switched off on that axis, which leaves them equal. A
   facet does the same within its one plan, pooling again after each
   fit."
  [sub-drafts sub-plots replan]
  (loop [plots sub-plots
         k 0]
    (let [floors (shared-floors sub-drafts plots)]
      (if (or (empty? floors) (>= k 2))
        plots
        (recur (mapv (fn [sub plot]
                       (if-let [f (get floors (:path sub))]
                         (replan (update sub :opts merge
                                         (cond-> {:domain-floors f}
                                           (= k 1) (assoc :domains-settled (set (keys f))))))
                         plot))
                     sub-drafts plots)
               (inc k))))))

(defn- outer-dimensions
  "The composite's total `[width height]`: its own `:width`/`:height`,
   and otherwise the configuration's, resolved at draw time the way
   `plan/draft->plan` resolves a leaf's -- so `pj/set-config!` and
   `pj/with-config` size a composite as they size a single plot. The
   fallback used to be 600 by 400 written here, which a composite built
   by `pj/pose` from `pj/cross` always drew at."
  [pose]
  (let [opts (or (:opts pose) {})
        cfg (defaults/resolve-config opts)]
    [(long-or (:width opts) (:width cfg))
     (long-or (:height opts) (:height cfg))]))

(def ^:private axis-title-band
  "Room for an axis title a composite draws once beside its grid."
  22)

(def ^:private title-band-h
  "Height reserved at the top of a composite when :title is set."
  30)

(def ^:private subtitle-band-h
  "Height reserved under the title band when :subtitle is set."
  18)

(def ^:private caption-band-h
  "Height reserved under the grid when :caption is set."
  18)

(def ^:private composite-chrome-opt-keys
  "Opts that live at the composite root -- the outer title band, etc.
   They must not inherit down to leaves (where resolve-tree's parent/
   child merge would otherwise stamp them into every cell's chrome)."
  [:title :subtitle :caption])

(defn- block-band-h
  "Height a title band takes for `title` and `subtitle`: a line for
   each that is set. The root's band and a nested composite's band are
   the same height."
  [title subtitle]
  (+ (if title title-band-h 0) (if subtitle subtitle-band-h 0)))

(declare grid-strip-h grid-strip-w)

(defn- strip-nested-titles
  "A composite nested in another -- an arrangement placed as a cell, a
   facet over columns arranged beside another pose -- with its
   `:title`, `:subtitle` and `:caption` moved out of its `:opts` into
   `:plotje/block-title`, at every depth below the root.

   Left in `:opts`, `resolve-tree` merged them into every leaf below,
   so the title was drawn over each cell of the block. Moved, the
   layout reserves a band above the block (`pose/compute-layout` reads
   `:plotje/block-band-h`) and the title is drawn there once
   (`block-titles`); the caption likewise, in a band below the block
   (`:plotje/block-caption-h`). A nested grid's strips
   (`:grid-strip-labels`) and the axis titles it draws once
   (`:grid-axis-titles`) are drawn in bands beside its block, as the
   root's are beside the grid."
  [pose]
  (if-not (seq (:poses pose))
    pose
    (update pose :poses
            (fn [children]
              (mapv (fn [child]
                      (let [child (strip-nested-titles child)
                            {:keys [title subtitle caption]} (:opts child)
                            {:keys [col-labels row-labels]} (:grid-strip-labels child)
                            strip-h (if (seq col-labels) grid-strip-h 0)
                            strip-w (if (seq row-labels) (grid-strip-w row-labels) 0)
                            axes (set (:grid-axis-titles child))]
                        (if (and (seq (:poses child))
                                 (or title subtitle caption (seq col-labels) (seq row-labels)
                                     (seq axes)))
                          (-> child
                              (update :opts #(not-empty (dissoc % :title :subtitle :caption)))
                              (assoc :plotje/block-title (cond-> {}
                                                           title (assoc :title title)
                                                           subtitle (assoc :subtitle subtitle)
                                                           caption (assoc :caption caption)
                                                           (seq col-labels) (assoc :col-labels (vec col-labels))
                                                           (seq row-labels) (assoc :row-labels (vec row-labels))
                                                           (seq axes) (assoc :axis-axes axes))
                                     :plotje/block-band-h (+ (block-band-h title subtitle) strip-h)
                                     :plotje/block-strip-h strip-h
                                     :plotje/block-strip-w strip-w
                                     :plotje/block-x-title-h (if (axes :x) axis-title-band 0)
                                     :plotje/block-y-title-w (if (axes :y) axis-title-band 0)
                                     :plotje/block-caption-h (if caption caption-band-h 0)))
                          child)))
                    children)))))

(defn- composite-with-stripped-leaf-opts
  "Return the composite with composite-level chrome opts removed from
   its root :opts, so resolve-tree doesn't propagate them into leaves,
   and the titles of the composites nested in it moved where they are
   drawn once (`strip-nested-titles`)."
  [composite]
  (-> composite
      pose/apply-track-weights
      (update :opts #(apply dissoc % composite-chrome-opt-keys))
      strip-nested-titles))

(defn- block-cells
  "The cells of the nested composite `pose` at `path`, as rows of
   `{:path :rect}`, for the strips drawn beside its block: rows of cells
   as `pj/arrange` builds them, or one flat row, or a flat column under
   `:vertical`."
  [pose path layout]
  (let [vertical? (= :vertical (get-in pose [:layout :direction]))
        cell (fn [p] {:path p :rect (get layout p)})]
    (if (every? :poses (:poses pose))
      (vec (map-indexed (fn [r row]
                          (mapv #(cell (conj path r %)) (range (count (:poses row)))))
                        (:poses pose)))
      (let [cells (mapv #(cell (conj path %)) (range (count (:poses pose))))]
        (if vertical? (mapv vector cells) [cells])))))

(defn- block-titles
  "The title of each composite nested in `stripped`, with the band
   reserved for it above its block: `{:title :subtitle :rect [x y w
   h]}`, and its caption with the band below, `:caption-rect`. The block is where its leaves were laid out, so the band is
   read from `layout` rather than computed a second time."
  [stripped layout]
  (letfn [(walk [pose path]
            (concat
             (when-let [bt (:plotje/block-title pose)]
               (let [rects (keep (fn [[p r]] (when (= path (subvec p 0 (min (count p) (count path)))) r))
                                 layout)]
                 (when (seq rects)
                   (let [x0 (reduce min (map #(nth % 0) rects))
                         y0 (reduce min (map #(nth % 1) rects))
                         x1 (reduce max (map #(+ (nth % 0) (nth % 2)) rects))
                         y1 (reduce max (map #(+ (nth % 1) (nth % 3)) rects))
                         band (double (:plotje/block-band-h pose))
                         x-title-h (double (or (:plotje/block-x-title-h pose) 0))
                         y-title-w (double (or (:plotje/block-y-title-w pose) 0))]
                     [(cond-> (assoc bt :rect [x0 (- y0 band) (- x1 x0) band])
                        (:caption bt)
                        (assoc :caption-rect [x0 (+ y1 x-title-h) (- x1 x0)
                                              (double (:plotje/block-caption-h pose))])
                        (:axis-axes bt)
                        (assoc :x-title-rect [x0 y1 (- x1 x0) x-title-h]
                               :y-title-rect [(- x0 y-title-w) y0 y-title-w (- y1 y0)]
                               :path path)
                        (or (:col-labels bt) (:row-labels bt))
                        (assoc :strip-h (double (:plotje/block-strip-h pose))
                               :strip-w (double (:plotje/block-strip-w pose))
                               :cells (block-cells pose path layout)))]))))
             (mapcat (fn [i child] (walk child (conj path i)))
                     (range) (:poses pose))))]
    (vec (walk stripped []))))

(def ^:private legend-bearing-aesthetics
  "Aesthetics that produce a legend at render time. Derived from
   `defaults/aesthetic-registry`."
  defaults/legend-bearing-aesthetics)

(defn- layer-color-labels
  "The colour categories the layers of a resolved leaf take by default,
   where they disagree about a column and no `:color` is specified
   (`pose/default-color-labels`), for `:color`; empty for any other
   aesthetic. The draft gives each such layer its label as a value read
   through the colour scale. Cells holding such layers share one colour
   per label and one legend, as cells mapping one column to `:color` do."
  [leaf a]
  (if (= :color a) (pose/default-color-labels leaf) []))

(defn- leaf-aesthetic-values
  "Set of mapping values an aesthetic resolves to inside a single
   leaf (counting both the leaf's :mapping and each layer's
   :mapping) that earn a legend entry. Two leaves agree on the
   aesthetic when their value sets are equal -- the same legend will
   be produced for both.

   A written value drawn as it stands -- `{:color \"black\"}` on a
   trend line, where the data has no column of that name -- earns no
   legend entry, so it is left out: a cell drawing a black line beside
   points coloured by `:species` draws the same legend as a cell
   without the line. The data decides whether a value names a column,
   as it does for the layer; a value written `{:scale true}` is read
   as data and counts."
  [leaf a]
  (let [cols (into #{} (mapcat #(tc/column-names %))
                   (distinct (keep identity (cons (:data leaf) (map :data (:layers leaf))))))
        ;; A map is kept unless it writes a value drawn as it stands: a
        ;; scale written for the column, as `pj/scale` writes it, is
        ;; part of what the legend explains.
        legend? (fn [v]
                  (if (map? v)
                    (not (and (contains? v :value) (not (true? (:scale v)))))
                    (contains? cols v)))
        v (get-in leaf [:mapping a])
        layer-vs (keep #(get-in % [:mapping a]) (:layers leaf))
        ;; The key column of a series pivot left unnamed: a series is
        ;; one layer per column, and its colours are the colours those
        ;; one-column layers take by default, with the same labels and
        ;; the same untitled legend. A key named with `:as` titles its
        ;; legend, and stays a source of its own.
        series-key? (fn [v]
                      (let [c (if (map? v) (or (:from v) (:column v)) v)]
                        (and (= :color a)
                             (= pose/default-series-label c)
                             (some (fn [ds]
                                     (when-let [col (get ds c)]
                                       (= c (:plotje/series-key (meta col)))))
                                   (distinct (keep identity (cons (:data leaf) (map :data (:layers leaf)))))))))
        vs (filter legend? (cond-> layer-vs v (conj v)))]
    ;; The colours layers take by default are one source, whichever
    ;; labels a cell holds, as a column is one source whichever of its
    ;; values a cell holds.
    (cond-> (set (remove series-key? vs))
      (or (seq (layer-color-labels leaf a))
          (some series-key? vs))
      (conj ::layer-colors))))

(defn- shared-aesthetics-by-leaves
  "The subset of legend-bearing aesthetics that produce the same
   legend across every leaf. Considers the merged-down :mapping
   (so root-level mappings flow into every leaf, and sub-pose-only
   mappings count as shared when every sub-pose agrees). Layer-
   level mappings (e.g. lay-point's opts {:color :c}) are folded
   in, so a cell whose color comes from a layer mapping participates
   in the unanimity check. When the result is non-empty, the
   compositor renders one shared legend at composite level and
   per-channel suppresses only those aesthetics on each leaf --
   legends for non-unanimous aesthetics keep rendering per-leaf."
  [composite]
  (let [;; An empty cell draws no legend, so it neither agrees nor
        ;; disagrees with the cells that do.
        leaves (remove :plotje/empty-cell (pose/resolve-tree composite))]
    (set
     (filter (fn [a]
               ;; A cell of a facet that maps nothing to `a` neither
               ;; agrees nor disagrees: the facet is one plot, and the
               ;; diagonal of a scatter plot matrix coloured on a layer
               ;; draws a histogram the layer does not reach. A cell of an
               ;; arrangement with no colour keeps the others' legends
               ;; beside them.
               (let [vss (keep (fn [leaf]
                                 (let [vs (leaf-aesthetic-values leaf a)]
                                   (when-not (and (empty? vs) (:plotje/facet-cell leaf)) vs)))
                               leaves)]
                 (and (seq vss) (every? seq vss) (apply = vss))))
             legend-bearing-aesthetics))))

;; ---- One scale behind a shared legend ----
;;
;; A shared legend is drawn once for every cell, so it is only true if
;; every cell encodes the column the same way. Each cell used to scale
;; its own data: a numeric column stretched the gradient over the
;; cell's own range, and categories took palette entries in the cell's
;; own order. The legend, taken from the first cell, then misdescribed
;; the others -- ggpubr's `ggarrange(common.legend = TRUE)` does the
;; same. Here the cells sharing a column are given one scale: the union
;; of their ranges, or one colour (or symbol) per category of their
;; union. A cell that writes its own scale keeps it, and the legend is
;; then drawn per cell rather than shared.

(defn- mapping-column [v]
  (if (map? v) (or (:from v) (:column v)) v))

(defn- written-scale
  "The scale spec written for aesthetic `a` on a resolved leaf -- on the
   leaf's mapping or on one of its layers' -- or nil."
  [leaf a]
  (or (let [v (get-in leaf [:mapping a])] (when (map? v) (:scale v)))
      (some #(let [v (get-in % [:mapping a])] (when (map? v) (:scale v)))
            (:layers leaf))))

(defn- leaf-aesthetic-columns
  "The columns mapped to `a` in a resolved leaf, on its mapping or on
   one of its layers'."
  [leaf a]
  (distinct (keep #(when-let [c (mapping-column %)]
                     (when (resolve/column-ref? c) c))
                  (cons (get-in leaf [:mapping a])
                        (map #(get-in % [:mapping a]) (:layers leaf))))))

(defn- leaf-aesthetic-data
  "Every non-nil value the columns mapped to `a` take in a resolved leaf."
  [leaf a]
  (let [cols (leaf-aesthetic-columns leaf a)]
    (concat
     (for [c cols
           ds (distinct (keep identity (cons (:data leaf) (map :data (:layers leaf)))))
           :when (contains? (set (tc/column-names ds)) c)
           v (ds c)
           :when (some? v)]
       v)
     (layer-color-labels leaf a))))

(defn- leaf-scale-kinds
  "How the columns mapped to `a` in a resolved leaf are read, as the
   plan reads them: a set of `:categorical` and `:numerical`. A shape
   is always a set of categories; a colour, a size and an alpha follow
   `resolve/column-type`, so a numeric column written
   `{:color-type :categorical}` is categories, and a size or an alpha is
   numeric where its column is numerical. The colours layers take by
   default (`layer-color-labels`) are categories."
  [leaf a]
  (into
   (if (seq (layer-color-labels leaf a)) #{:categorical} #{})
   (for [[m ds] (cons [(:mapping leaf) (:data leaf)]
                      (map (fn [l] [(pose/merge-mappings (:mapping leaf) (:mapping l))
                                    (or (:data l) (:data leaf))])
                           (:layers leaf)))
         :let [c (mapping-column (get m a))]
         :when (and (resolve/column-ref? c) ds
                    (contains? (set (tc/column-names ds)) c))]
     (case a
       :shape :categorical
       :color (if (= :categorical (resolve/column-type ds m :color))
                :categorical
                :numerical)
       (if (= :numerical (resolve/column-type ds m a)) :numerical :categorical)))))

(defn- stamp-scale
  "Give leaf a scale spec for `a` beneath whatever it wrote: a key the
   leaf wrote wins, unless `force-keys` names it."
  [leaf a spec force-keys]
  (update leaf :mapping
          (fn [m]
            (let [v (get m a)
                  put (fn [written] (merge spec (apply dissoc written force-keys)))]
              (assoc m a (cond (map? v) (update v :scale #(put (or % {})))
                               (some? v) {:from v :scale spec}
                               :else {:scale spec}))))))

(defn- restrict-domain
  "Leaf with each `:domain` for `a` that reads `domain` -- on its mapping
   or on one of its layers' -- replaced by `cut`. A domain written
   otherwise is that cell's own and is left as written."
  [leaf a domain cut]
  (let [swap (fn [m]
               (let [v (get m a)]
                 (if (and (map? v) (= domain (get-in v [:scale :domain])))
                   (assoc-in m [a :scale :domain] cut)
                   m)))]
    (cond-> (update leaf :mapping swap)
      (:layers leaf) (update :layers (partial mapv #(update % :mapping swap))))))

(defn- rgba->hex [[r g b a]]
  (let [c #(long (Math/round (* 255.0 (double %))))]
    (format "#%02X%02X%02X%02X" (c r) (c g) (c b) (c (or a 1.0)))))

(defn- unify-one
  "One scale for `a` over `leaves`, or nil where the cells cannot share
   one. Returns {:leaves :categories}. `whole` is the dataset every
   cell reads, whole or in part, or nil where they read no one dataset:
   categories are then listed in the order of its rows
   (`plan/order-categories`), as a shared categorical axis lists them,
   and cell by cell otherwise."
  [leaves a cfg whole]
  (let [per-leaf (mapv #(vec (leaf-aesthetic-data % a)) leaves)
        all (apply concat per-leaf)
        written (mapv #(written-scale % a) leaves)
        ;; Numeric or categorical is decided as the plan decides it,
        ;; not from the values: a column of numbers written
        ;; `:color-type :categorical` is shared as categories.
        kinds (apply clojure.set/union (map #(leaf-scale-kinds % a) leaves))]
    (cond
      ;; Sharing is between cells: one cell keeps the scale it has.
      (or (empty? all) (< (count (filter seq per-leaf)) 2)) {:leaves leaves}

      (= kinds #{:numerical})
      (when (#{:color :size :alpha} a)
        (let [free (keep-indexed (fn [i vs] (when-not (:domain (written i)) vs)) per-leaf)
              vs (apply concat free)
              leaves' (if (seq vs)
                        (let [dom [(reduce min vs) (reduce max vs)]]
                          (mapv (fn [leaf w] (if (or (:domain w) (:plotje/empty-cell leaf)) leaf (stamp-scale leaf a {:domain dom} [])))
                                leaves written))
                        leaves)]
          (when (apply = (map #(:domain (written-scale % a)) (remove :plotje/empty-cell leaves')))
            {:leaves leaves'})))

      (= kinds #{:categorical})
      (when (#{:color :shape} a)
        (let [domain (some #(let [d (:domain %)] (when (sequential? d) d)) written)
              union (vec (distinct all))
              union (plan/order-categories
                     union
                     (pose/data-category-order
                      whole (distinct (mapcat #(leaf-aesthetic-columns % a) leaves))))
              ;; A series split across the cells lists its columns in
              ;; the order it is written (`pose/join-series-parts`),
              ;; not in the order of the cells.
              union (if-let [series (some #(some :scicloj.plotje.impl.pose/series-order (:layers %))
                                          leaves)]
                      (let [label defaults/fmt-category-label
                            rank (zipmap (map label series) (range))]
                        (vec (sort-by #(get rank (label %) (count rank)) union)))
                      union)
              ;; The colours layers take by default are listed in the
              ;; order the layers are written: first the layers written
              ;; on the cells, cell by cell, then the layers added to
              ;; the composite above them (`pose/added-layer?`). An
              ;; added layer is drawn in each cell it fits, so its label
              ;; ranks by the earliest place it takes among the added
              ;; layers of a cell, which keeps the order they were
              ;; written in.
              by-layer (if (= :color a)
                         (mapv pose/default-color-labels-by-layer leaves)
                         [])
              own-labels (distinct (for [pairs by-layer
                                         [layer labels] pairs
                                         :when (not (pose/added-layer? layer))
                                         l labels]
                                     l))
              added-rank (reduce (fn [m labels]
                                   (reduce-kv (fn [m i l] (update m l #(min (or % i) i))) m labels))
                                 {}
                                 (map (fn [pairs]
                                        (vec (distinct (for [[layer labels] pairs
                                                             :when (pose/added-layer? layer)
                                                             l labels]
                                                         l))))
                                      by-layer))
              n-own (count own-labels)
              label-rank (reduce (fn [m [l i]] (if (contains? m l) m (assoc m l (+ n-own i))))
                                 (zipmap own-labels (range))
                                 added-rank)
              union (if (seq label-rank)
                      (vec (sort-by #(get label-rank % Long/MAX_VALUE) union))
                      union)
              union (if domain
                      (vec (concat (filter (set union) domain) (remove (set domain) union)))
                      union)
              own-map (fn [w] (map? (:values w)))
              palette (some #(let [v (:values %)] (when (and v (not (map? v))) v)) written)
              values (if (= a :color)
                       (let [pal (or palette (defaults/scale-setting :color :values nil cfg))]
                         (into {} (map (fn [c] [c (rgba->hex (defaults/color-for union c pal))]) union)))
                       (zipmap union (cycle (or (seq palette) (defaults/shape-palette)))))
              leaves' (mapv (fn [leaf w] (if (or (own-map w) (:plotje/empty-cell leaf)) leaf (stamp-scale leaf a {:values values} [:values])))
                            leaves written)]
          (when (apply = (map #(:values (written-scale % a)) (remove :plotje/empty-cell leaves')))
            ;; The shared legend draws `union`, so the `:domain` is
            ;; checked once, against it. Each cell is then handed the
            ;; domain cut down to the categories that cell holds, in
            ;; the shared order, so the check the plan makes in each
            ;; cell (`plan/collect-colors`, `collect-shapes`) finds
            ;; nothing to report: a cell holding some of the
            ;; categories is not a domain naming absent ones.
            (when domain
              (scale/warn-category-domain-mismatch! a union domain))
            {:leaves (if domain
                       (mapv (fn [leaf cats]
                               (if (or (:plotje/empty-cell leaf) (empty? cats))
                                 leaf
                                 (let [held (set (map defaults/fmt-category-label cats))]
                                   (restrict-domain leaf a domain
                                                    (filterv (comp held defaults/fmt-category-label)
                                                             union)))))
                             leaves' per-leaf)
                       leaves')
             :categories union})))

      :else
      (do (println (str "Warning: the cells of this composite map " a
                        " to a column that holds numbers in some cells and"
                        " categories in others, so they cannot share one "
                        (name a) " scale, and each cell draws its own legend."))
          nil))))

(defn- unify-legend-scales
  "Give the cells of a composite one scale for each aesthetic whose
   legend they would share. Returns {:leaves :shared :categories}: the
   aesthetics that could not be unified are dropped from `shared`, so
   each cell keeps its own legend for them."
  [leaves shared cfg whole]
  (reduce (fn [acc a]
            (if-let [{ls :leaves cats :categories} (unify-one (:leaves acc) a cfg whole)]
              (cond-> (assoc acc :leaves ls)
                cats (assoc-in [:categories a] cats))
              (update acc :shared disj a)))
          {:leaves leaves :shared (set shared) :categories {}}
          (filter #{:color :size :alpha :shape} shared)))

(def ^:private aesthetic->suppress-key
  {:color :suppress-color-legend
   :size :suppress-size-legend
   :alpha :suppress-alpha-legend
   :shape :suppress-shape-legend})

(def ^:private aesthetic->legend-plan-key
  {:color :legend
   :size :size-legend
   :alpha :alpha-legend
   :shape :shape-legend})

(def ^:private shared-legend-strip-w
  "Pixel width reserved on the right side of the composite for the
   shared legend strip."
  120)

(def ^:private grid-strip-h
  "Pixel height reserved at the top of a grid composite for column
   strip labels."
  20)

(defn- grid-strip-w
  "Width reserved at the right of a grid composite for row strip
   labels. Scales with the longest label so long column names fit."
  [row-labels]
  (let [max-chars (reduce max 0 (map count row-labels))]
    (+ 8 (* max-chars 7))))

(defn- resolve-composite-chrome
  "Compute the resolved leaves, layout map, and chrome geometry for a
   composite pose. Used by composite-pose->draft to produce the
   sub-drafts and the chrome-spec.

   Returns:
     {:width  outer width
      :height outer height
      :leaves resolved leaves with their share groups (`::share`) + suppress-* applied
      :layout map of leaf-path -> [x y w h]
      :shared? true when the composite carries a legend-producing root mapping
      :chrome {:title :title-band-h :grid-rect :legend-w :strip-h :strip-w
               :col-labels :row-labels :n-cols :n-rows :matrix? :layout}}"
  [composite]
  (let [[w h] (outer-dimensions composite)
        opts (or (:opts composite) {})
        title (:title opts)
        subtitle (:subtitle opts)
        caption (:caption opts)
        ;; A subtitle takes a line under the title band; a caption a
        ;; line under the grid.
        top-pad (block-band-h title subtitle)
        caption-h (if caption caption-band-h 0)
        ;; Strip composite-chrome keys before resolve-tree so leaves
        ;; don't inherit them. The composite itself still renders
        ;; chrome via the title band above the leaf trees.
        stripped (composite-with-stripped-leaf-opts composite)
        share-groups (pose/shared-axis-groups stripped)
        ;; Detect which legend-bearing aesthetics are unanimous across
        ;; all descendant leaves; those produce one shared legend at
        ;; composite level. Aesthetics that disagree (or are absent)
        ;; render per-leaf as before.
        shared-aesthetics (shared-aesthetics-by-leaves composite)
        ;; One scale behind each shared legend; an aesthetic whose
        ;; cells cannot share one is dropped, and drawn per cell.
        {leaves :leaves shared-aesthetics :shared shared-categories :categories}
        (unify-legend-scales (mapv (fn [leaf]
                                     (if-let [sh (leaf-share leaf (get share-groups (:path leaf)))]
                                       (assoc leaf ::share sh)
                                       leaf))
                                   (pose/resolve-tree stripped))
                             shared-aesthetics
                             (defaults/resolve-config opts)
                             ;; The one dataset the cells read, where
                             ;; they do: the composite's own, each cell
                             ;; holding it whole or a part of it -- the
                             ;; test `pose/shared-axis-groups` makes for
                             ;; a shared axis.
                             (when-let [data (:data stripped)]
                               (when (every? #(or (:plotje/empty-cell %)
                                                  (identical? data (:data %))
                                                  (:plotje/part-of-parent-data %))
                                             (pose/resolve-tree stripped))
                                 data)))
        shared? (boolean (seq shared-aesthetics))
        legend-w (if shared? shared-legend-strip-w 0)
        ;; Grid-composite (rows-of-cols SPLOM) stamps :grid-strip-labels
        ;; on its root. Matrix-direction composites have the labels
        ;; derived lazily from leaf positions via pose/matrix-axes.
        ;; Either way, we end up with :col-labels / :row-labels.
        ;; Reserve strip-h at the top for column labels and strip-w
        ;; at the right for row labels, and draw the strips outside
        ;; the cell rects so per-cell layout stays untouched.
        matrix-axes (when (= :matrix (:direction (:layout composite)))
                      (pose/matrix-axes composite))
        {:keys [col-labels row-labels]}
        (or (:grid-strip-labels composite)
            (when matrix-axes
              {:col-labels (:col-labels matrix-axes)
               :row-labels (:row-labels matrix-axes)}))
        col-labels (vec col-labels)
        row-labels (vec row-labels)
        strip-h (if (seq col-labels) grid-strip-h 0)
        strip-w (if (seq row-labels) (grid-strip-w row-labels) 0)
        n-cols (count col-labels)
        n-rows (count row-labels)
        ;; Axis titles the composite draws once, beside the grid, as a
        ;; facet does: a band below for x, one at the left for y.
        axis-titles (set (:grid-axis-titles composite))
        x-title-h (if (axis-titles :x) axis-title-band 0)
        y-title-w (if (axis-titles :y) axis-title-band 0)
        grid-w (max 1 (- w legend-w strip-w y-title-w))
        ;; Row strips stand at the right of the grid, as a facet's do.
        grid-rect [(double y-title-w)
                   (double (+ top-pad strip-h))
                   (double grid-w)
                   (double (- h top-pad strip-h x-title-h caption-h))]
        layout (pose/compute-layout stripped grid-rect)
        ;; In matrix layout, the strip labels at the top carry the
        ;; column's x-col name and the strip labels on the right carry
        ;; the row's y-col name. Suppress the per-leaf x-label /
        ;; y-label so they don't render redundantly inside each cell.
        ;; Same idea SPLOM cells use, applied uniformly here.
        leaves (if matrix-axes
                 (let [suppress-x? (seq (:col-labels matrix-axes))
                       suppress-y? (seq (:row-labels matrix-axes))]
                   (mapv (fn [leaf]
                           (update leaf :opts
                                   (fn [o]
                                     (cond-> (or o {})
                                       suppress-x? (assoc :suppress-x-label true)
                                       suppress-y? (assoc :suppress-y-label true)))))
                         leaves))
                 leaves)
        chrome {:title title
                :subtitle subtitle
                :block-titles (block-titles stripped layout)
                :caption caption
                :title-band-h top-pad
                :axis-title-axes axis-titles
                :grid-rect grid-rect
                :legend-w legend-w
                :strip-h strip-h
                :strip-w strip-w
                :col-labels col-labels
                :row-labels row-labels
                :n-cols n-cols
                :n-rows n-rows
                :matrix? (boolean matrix-axes)
                :layout layout}]
    {:width w
     :height h
     :leaves leaves
     :layout layout
     :shared? shared?
     :shared-aesthetics shared-aesthetics
     :shared-categories shared-categories
     :chrome chrome}))

(defn- align-direction
  "Which way a composite's cells run, for aligning their drawing areas.
   `pj/arrange` builds rows stacked vertically, so the root says
   `:vertical` for a single row and for a grid alike, and aligning
   either as a column left its bottom edges uneven. Rows of several
   cells are aligned both ways -- equal widths and level bottoms -- as a
   grid; a single column, and anything else, by the direction the root
   writes. An axis title shared by every cell is drawn once by the
   composite (`:grid-axis-titles`), so no row pays for a title only the
   bottom row draws."
  [composite]
  (let [d (:direction (:layout composite))
        rows (:poses composite)
        row-of? #(= :horizontal (get-in % [:layout :direction]))]
    (if (and (= :vertical d) (seq rows) (every? row-of? rows))
      (let [n-rows (count rows)
            n-cols (reduce max 0 (map #(count (:poses %)) rows))]
        (if (> n-cols 1) :grid d))
      d)))

(defn- pairs-written-as-rows
  "The rows of `composite` where they have the shape of pairs of columns
   written out of the habit of 0.16.1's `pj/pose` -- every row two cells,
   each cell a bare column on `:x` with no layer of its own, as
   `(pj/arrange data [[:a :b] [:c :d]])` writes -- as `[[:a :b] ...]`;
   nil otherwise."
  [composite]
  (let [rows (:poses composite)
        column-of (fn [cell]
                    (let [m (:mapping cell)]
                      (when (and (= [:x] (keys m))
                                 (keyword? (:x m))
                                 (empty? (:layers cell))
                                 (nil? (:poses cell)))
                        (:x m))))
        pairs (mapv #(mapv column-of (:poses %)) rows)]
    (when (and (seq rows)
               ;; Written as rows: a flat list records its `:cols`.
               (not (contains? (:layout composite) :cols))
               (every? #(= :horizontal (get-in % [:layout :direction])) rows)
               (every? #(and (= 2 (count %)) (every? some? %)) pairs))
      pairs)))

(defn- hint-pairs-written-as-rows
  "Report the error `e` again, with a sentence added where the cells
   have the shape of pairs (`pairs-written-as-rows`) and a layer was
   missing its `:y` column: in `pj/arrange` a pair is a row of two cells."
  [composite e]
  (let [pairs (pairs-written-as-rows composite)]
    (if (and pairs (= [:y] (:missing (ex-data e))))
      (throw (ex-info (str (ex-message e)
                           (when-not (str/ends-with? (ex-message e) ".") ".")
                           " In pj/arrange, " (pr-str (first pairs))
                           " is a row of two cells, one column each. For a panel"
                           " per pair, write each pair as a mapping: (pj/arrange data ["
                           (str/join " " (map (fn [[x y]] (str "{:x " (pr-str x) " :y " (pr-str y) "}"))
                                              pairs))
                           "]).")
                      (ex-data e)
                      e))
      (throw e))))

(declare composite-draft->plan)

(defn- composite-pose->draft*
  "Resolve a composite pose into a CompositeDraft. Each sub-draft entry
   carries the leaf's path, its rect inside the composite, the
   contextualized leaf draft (shared-scale domains injected,
   per-leaf opts adjusted), and the per-leaf opts (width/height
   merged from the rect).

   Per-leaf draft contextualization happens here, not at plan stage:
     - The share groups of each leaf ride along as `:share`; the
       plan stage pools what the groups draw (`shared-extents`).
     - Matrix-layout strip labels suppress the per-leaf x-label /
       y-label (so axis labels appear only on the strip, not inside
       each cell).

   The chrome-spec captures the resolved chrome geometry for the
   composite as a whole; the layout map (path -> rect) is kept as a
   first-class field on the CompositeDraft so downstream stages do
   not need to recompute layout from the original pose tree."
  [composite]
  (pose/report-unread-positions! composite :composites)
  (let [;; The cells as written, before layers are fitted into them, for
        ;; `hint-pairs-written-as-rows`.
        written composite
        ;; The draft's choices written in first -- a default mapping, a
        ;; concrete layer type for every inferred layer -- so sharing,
        ;; layout and the leaf drafts read layer types rather than
        ;; predicting them.
        strip-mode (:strip-labels (defaults/resolve-config (:opts composite)))
        composite (pose/fit-layers composite)
        ;; Asked of the cells as the layers are fitted to them: a layer
        ;; on a pose reaches every cell below it.
        _ (pose/report-unread-positions! composite :leaves)
        composite (-> composite
                      pose/elaborate
                      (pose/infer-chrome strip-mode)
                      (pose/infer-nested-chrome strip-mode))
        {:keys [width height leaves layout shared? shared-aesthetics shared-categories chrome]}
        (resolve-composite-chrome composite)
        suppress-keys (mapv aesthetic->suppress-key shared-aesthetics)
        blank-notes (atom [])
        sub-drafts (try
                    (binding [pose/*blank-notes* blank-notes]
                     (mapv (fn [leaf]
                             (let [rect (get layout (:path leaf))
                                   [_ _ rw rh] rect
                                   leaf' (dissoc leaf ::share)
                                   leaf-opts (cond-> (assoc (or (:opts leaf') {})
                                                            :width (max 1 (long-or rw 1))
                                                            :height (max 1 (long-or rh 1)))
                                               (seq suppress-keys)
                                               (as-> $ (reduce #(assoc %1 %2 true)
                                                               $ suppress-keys)))
                                 ;; The shared categories are in one order
                                 ;; for every cell, so each cell lists and
                                 ;; draws its own in that order rather than
                                 ;; in the order of its own rows -- the key
                                 ;; `pose/leaf->draft` writes for the
                                 ;; panels of a facet.
                                   order-keys (cond-> {}
                                                (seq (:color shared-categories))
                                                (assoc :__color-order (:color shared-categories))
                                                (seq (:shape shared-categories))
                                                (assoc :__shape-order (:shape shared-categories)))
                                   draft (cond->> (pose/leaf->draft leaf')
                                           (seq order-keys) (mapv #(merge % order-keys)))]
                               (cond-> {:path (:path leaf)
                                        :rect rect
                                        :draft draft
                                        :opts leaf-opts}
                                 (::share leaf) (assoc :share (::share leaf)))))
                           leaves))
                    (catch clojure.lang.ExceptionInfo e
                      (hint-pairs-written-as-rows written e)))
        ;; Where the whole arrangement draws nothing, the Notes the
        ;; cells collected, once. Where other cells draw, a Note for each
        ;; blank cell that is not `nil`: written `nil` is a cell left
        ;; empty on purpose, and any other cell drawing nothing has
        ;; nothing to say why.
        blank-cells (keep (fn [[leaf sub]]
                            (when (or (:plotje/names-nothing leaf)
                                      (and (empty? (:draft sub))
                                           (not (:plotje/empty-cell leaf))))
                              (:path leaf)))
                          (map vector leaves sub-drafts))
        _ (if (every? (comp empty? :draft) sub-drafts)
            (run! println (distinct (deref blank-notes)))
            (doseq [path blank-cells]
              (println (str "Note: "
                            (case (count path)
                              2 (str "the cell in row " (inc (first path))
                                     ", column " (inc (second path)))
                              1 (str "cell " (inc (first path)))
                              "a cell of a nested arrangement")
                            " draws nothing: it names no column on :x or :y,"
                            " and no layer of the arrangement reaches it. Name its"
                            " columns, as in {:x :a :y :b}, or write nil for a"
                            " cell left empty."))))
        chrome-spec (-> chrome
                        (assoc :y-ticks-inferred-off (set (:plotje/y-ticks-inferred-off composite)))
                        (assoc :shared? shared?)
                        (assoc :shared-aesthetics shared-aesthetics)
                        (assoc :shared-categories shared-categories))]
    (cond-> (resolve/->CompositeDraft width height sub-drafts chrome-spec layout)
      ;; Weights share out the drawing areas, which takes the alignment
      ;; `drawing-tracks` does, as `pj/marginal` asks for it.
      (or (get-in composite [:opts :align-panels])
          (some #(get-in composite [:opts %]) pose/track-weight-keys))
      ;; The direction as the composite wrote it, not as the computed
      ;; layout holds it: `layout` here is a map of path to rect, and
      ;; which pads have to agree is a question about how the cells
      ;; were asked to run.
      (assoc :align-panels true
             :align-direction (align-direction composite)))))

(defn- cell-too-small
  "The error for a cell of an arrangement too small to draw its panels,
   from the error its own plan raised (`layout/too-small-error`).

   A cell's width and height are its share of the arrangement's, so the
   cell's own message -- \"The plot's height, 40 ... Increase :height\"
   -- names a size nobody wrote and an option that is not read on a
   cell. This names the arrangement's size, how many rows or columns of
   cells divide it, and where the size is written."
  [e {:keys [rect path]} sub-drafts width height]
  (let [d (ex-data e)
        across? (contains? d :panel-width)
        {:keys [overhead breakdown]} (:too-small d)
        [_ _ rw rh] rect
        r #(Math/round (double %))
        ;; Rows and columns of cells, where the arrangement is one grid:
        ;; a row of cells, or rows of cells.
        grid? (every? #(<= (count (:path %)) 2) sub-drafts)
        n (when grid?
            (if across?
              (reduce max 1 (vals (frequencies (map #(r (second (:rect %))) sub-drafts))))
              (count (distinct (map #(r (second (:rect %))) sub-drafts)))))
        dim (if across? "width" "height")
        total (if across? width height)
        cell (if across? rw rh)]
    (ex-info
     (str "A cell of this arrangement is " (r cell) (if across? " wide" " high")
          ", which leaves no room for its panel: the arrangement's " dim ", " (r total)
          ", is divided among "
          (if n
            (str n (if across?
                     (if (= 1 n) " column" " columns")
                     (if (= 1 n) " row" " rows"))
                 " of cells")
            "its cells")
          ", and the cell's labels and legend take " (r overhead)
          (when breakdown (str " (" breakdown ")"))
          ". An arrangement keeps its " dim " however many cells it holds."
          " Give the arrangement more " dim ", as in (pj/arrange cells {:" dim " ...})"
          " or (pj/options arrangement {:" dim " ...})"
          (if across?
            ", or fewer cells in a row with a smaller :cols."
            ", or fewer rows with a larger :cols."))
     (assoc d :caller "pj/arrange" :path path :cell-rect rect
            :width width :height height)
     e)))

(defn- keep-ticks-beside-a-legend
  "The paths of the cells that get their y tick labels back: a cell
   whose tick labels were dropped because a cell at its left shares its
   y axis (`pose/infer-axis-chrome`, `inferred-off`), where the nearest
   cell at its left in the row draws a legend of its own. A cell's own
   legend is drawn at the right of its panel, so it lies between the two
   panels, and the tick labels at the far side of the legend are not
   beside this panel to be read.

   Asked here and not where the tick labels are dropped, because
   whether a cell draws a legend is known once it is planned
   (`:legend-w` of its layout): a layer's default colour, and a literal
   colour that names no column, are both decided past the pose."
  [inferred-off planned]
  (let [same? (fn [a b] (< (Math/abs (- (double a) (double b))) 1e-6))
        left? (fn [[x y _ h] [x2 y2 _ h2]]
                (and (< x2 x) (same? y y2) (same? h h2)))]
    (set (for [{:keys [path rect]} planned
               :when (contains? inferred-off path)
               :let [beside (filter #(left? rect (:rect %)) planned)]
               :when (seq beside)
               :let [nearest (apply max-key #(double (first (:rect %))) beside)]
               :when (pos? (double (or (get-in nearest [:plan :layout :legend-w]) 0.0)))]
           path))))

(defn- drawing-tracks
  "A cell that draws no tick labels reserves no room for them
   (`layout/pad-y-label`, `layout/pad-x-label`), so beside a cell that
   draws them its drawing area would come out larger. The room is
   given back here: the columns (`axis` `:x`) or rows (`:y`) of cells
   are resized so the drawing areas keep the proportions the cells
   were laid out in.

   In an aligned grid, the cells of one grid column share their left
   edge, so each reserves the widest y-label pad of its column, whether
   it draws its own tick labels or not. A column whose cells all hide
   them keeps a pad of zero; one whose cells draw them in some rows
   only -- a scatter plot matrix, ticked where each scale is first
   drawn -- lines up. The grid columns are then resized so the drawing
   areas keep the proportions the cells were laid out in -- equal in a
   grid: a column is as wide as its share of the drawing width plus its
   own pad, as a facet's margin sits outside its panels. Only where
   nothing else a cell reserves differs between the columns.

   Rows are the mirror, with `axis` `:y`: a row reserves the tallest
   x-label pad of its row, so a matrix's rows above the last, which
   draw no x tick labels, keep a pad of zero, and the rows are resized
   the same way. A marginal plot's short cell keeps its share.

   `resize?` says whether to resize at all: in an aligned arrangement,
   and wherever a cell hides its tick labels on the axis the tracks
   share. Only where the tracks tile the arrangement -- a nested
   arrangement can put a full-width cell above two narrower ones, and
   then there are no columns to resize.

   Returns the resized `:sub-drafts` and `:layout`, and the pad of each
   cell by path under `:column-pad` (`:x`) or `:row-pad` (`:y`) -- nil
   where nothing was resized."
  [axis resize? first-pass sub-drafts layout]
  (let [[pos-i size-i pad-k guard-k size-opt out-k]
        (case axis
          :x [0 2 :y-label-pad :legend-w :width :column-pad]
          :y [1 3 :x-label-pad :legend-h :height :row-pad])
        track-of (fn [rect] [(Math/round (double (nth rect pos-i))) (Math/round (double (nth rect size-i)))])
        tracks (when resize?
                 (->> first-pass
                      (group-by (comp track-of :rect))
                      (sort-by ffirst)
                      vec))
        pad-of (fn [p] (double (or (get-in p [:plan :layout pad-k]) 0.0)))
        guards (set (map #(Math/round (double (or (get-in % [:plan :layout guard-k]) 0.0))) first-pass))
        ;; Each track ends where the next begins, or before it: the
        ;; start and size are rounded, so one drawing unit is allowed.
        tiled? (every? true? (map (fn [[[a-start a-size] _] [[b-start _] _]]
                                    (<= (+ a-start a-size) (inc b-start)))
                                  tracks (rest tracks)))]
    (if (and (next tracks) tiled? (= 1 (count guards)))
      (let [pads (mapv (fn [[_ ps]] (reduce max 0.0 (map pad-of ps))) tracks)
            starts (mapv (comp first first) tracks)
            sizes (mapv (comp second first) tracks)
            gaps (mapv (fn [i] (- (nth starts (inc i)) (+ (nth starts i) (nth sizes i)))) (range (dec (count starts))))
            total (double (reduce + sizes))
            share (/ (- total (reduce + pads)) total)
            ;; The running total is rounded, not each size, so no track
            ;; is more than one drawing unit off and the grid keeps its
            ;; size.
            edges (mapv #(Math/round (double %))
                        (reductions + 0.0 (map #(+ %2 (* share %1)) sizes pads)))
            new-sizes (mapv - (rest edges) edges)
            new-starts (reductions + (first starts) (map + new-sizes gaps))
            resize (into {} (map-indexed (fn [i [k _]] [k [(nth new-starts i) (nth new-sizes i)]])) tracks)
            track-pad (into {} (mapcat (fn [[_ ps] pad] (map (fn [p] [(:path p) pad]) ps)) tracks pads))
            moved (fn [rect]
                    (if-let [[start size] (get resize (track-of rect))]
                      (-> (vec rect)
                          (assoc pos-i start)
                          (assoc size-i size))
                      rect))
            sub-drafts (mapv (fn [sub]
                               (let [r (moved (:rect sub))]
                                 (-> sub
                                     (assoc :rect r)
                                     (assoc-in [:opts size-opt] (max 1 (long (nth r size-i)))))))
                             sub-drafts)]
        {:sub-drafts sub-drafts
         :layout (into {} (map (fn [[k r]] [k (moved r)])) layout)
         out-k track-pad})
      {:sub-drafts sub-drafts :layout layout out-k nil})))

(defn composite-draft->plan
  "Convert a CompositeDraft into a CompositePlan. Per sub-draft, this
   calls draft->plan to produce a leaf plan and wraps it with its rect
   and path in :sub-plots. The shared-legend spec is computed once
   from a representative leaf draft (eliminating the rep-leaf-plan
   N+1 issue from the round-2 internals review)."
  [composite-draft]
  (binding [defaults/*report-removed-rows?* false]
    (let [{:keys [width height sub-drafts chrome-spec layout]} composite-draft
        ;; The cells sharing an axis are measured and pooled first, and
        ;; every later pass plans a cell with its pooled extent.
          shared (shared-extents sub-drafts)
          sub-drafts (mapv #(update % :opts merge (get shared (:path %))) sub-drafts)
        ;; The room a cell's rotated x tick labels may take is capped by
        ;; the height the cell was laid out at, which resizing its row
        ;; (`drawing-tracks`) leaves alone: capped by the resized height,
        ;; the room would grow after the rows were sized for it.
          sub-drafts (mapv (fn [{[_ _ _ h] :rect :as sub}]
                             (assoc-in sub [:opts :laid-out-height] h))
                           sub-drafts)
        ;; `:opts` rides along so the render stage can read what the
        ;; cell asked for. Plan-stage options already reach the cell
        ;; through `draft->plan` here; render-stage ones -- `:theme`
        ;; above all -- are resolved where the drawables are made, and
        ;; the composite used to hand every cell its own options there,
        ;; so a per-cell `{:theme {:bg ...}}` was accepted and dropped.
          plan-sub (fn [{:keys [path rect draft opts] :as sub}]
                     {:path path
                      :rect rect
                      :opts opts
                      :plan (try
                              (plan/draft->plan draft opts)
                              (catch clojure.lang.ExceptionInfo e
                              ;; A size the cell pins itself is the
                              ;; cell's own, and its message stands.
                                (throw (if (and (:too-small (ex-data e))
                                                (not (:facet (ex-data e)))
                                                (not (or (:panel-width opts) (:panel-height opts))))
                                         (cell-too-small e sub sub-drafts width height)
                                         e))))})
        ;; Each cell's unread-option warnings are collected rather
        ;; than printed, and a line is printed only where every cell
        ;; raised it -- see `plan/*unread-option-warnings*`. The
        ;; second, aligning pass would raise them all again, so its
        ;; are dropped.
          warnings (atom [])
        ;; The one pass that reports the rows each cell drops; the
        ;; others, before it and after, drop the same rows again.
          first-pass (binding [plan/*unread-option-warnings* warnings
                               defaults/*report-removed-rows?* true]
                       (mapv plan-sub sub-drafts))
        ;; A cell beside a legend keeps its y tick labels, and is
        ;; planned again with them.
          keep-ticks (keep-ticks-beside-a-legend (:y-ticks-inferred-off chrome-spec) first-pass)
          sub-drafts (mapv #(cond-> % (keep-ticks (:path %)) (update :opts dissoc :suppress-y-ticks))
                           sub-drafts)
          first-pass (if (seq keep-ticks)
                       (binding [plan/*unread-option-warnings* (atom [])]
                         (mapv (fn [sub plot] (if (keep-ticks (:path sub)) (plan-sub sub) plot))
                               sub-drafts first-pass))
                       first-pass)
          direction (:align-direction composite-draft)
        ;; In an aligned grid, the cells of one grid column share their
        ;; left edge, and the cells of one row their bottom edge. See
        ;; `drawing-tracks`: columns, then rows.
          hides? (fn [k] (some #(get-in % [:opts k]) sub-drafts))
          {:keys [sub-drafts layout column-pad]}
          (drawing-tracks :x (or (and (:align-panels composite-draft) (= direction :grid))
                                 (hides? :suppress-y-ticks))
                          first-pass sub-drafts layout)
          {:keys [sub-drafts layout row-pad]}
          (drawing-tracks :y (or (and (:align-panels composite-draft) (#{:grid :vertical} direction))
                                 (hides? :suppress-x-ticks))
                          first-pass sub-drafts layout)
        ;; Aligning drawing areas takes a second pass, because the pad a
        ;; cell needs is only known once that cell has been planned.
        ;; Pass one measures every cell's pads; pass two re-plans them
        ;; all with the widest of each as a floor. A cell whose own
        ;; labels need more still gets more, so one extra pass reaches a
        ;; common value and a third would change nothing.
          widest (fn [k] (->> first-pass
                              (map #(double (or (get-in % [:plan :layout k]) 0.0)))
                              (reduce max 0.0)))
        ;; Which pads have to agree depends on which way the cells run.
        ;; A column of cells shares its left and right edges, so the
        ;; y-label pad and the legend column are floored: only a cell
        ;; with a y title pays for the first, and only a cell drawing a
        ;; legend reserves the second. A row shares its top and bottom
        ;; edges instead, so the x-label pad is floored. A layout that
        ;; is neither -- a grid -- shares both.
          align-floors (cond-> {}
                         (not= direction :horizontal)
                         (assoc :min-y-label-pad (widest :y-label-pad)
                                :min-legend-w (widest :legend-w))
                         (not= direction :vertical)
                         (assoc :min-x-label-pad (widest :x-label-pad)))
        ;; In an aligned grid a cell takes the pad of its grid column
        ;; and of its grid row. Elsewhere a cell that draws no :y (:x)
        ;; tick labels takes no floor for them: its pad stays zero, so
        ;; its drawing area keeps the width (height) of its neighbours
        ;; that draw none either.
          floors-for (fn [sub]
                       (cond-> align-floors
                         column-pad
                         (assoc :min-y-label-pad (get column-pad (:path sub) 0.0))

                         (and (not column-pad) (get-in sub [:opts :suppress-y-ticks]))
                         (dissoc :min-y-label-pad)

                         row-pad
                         (assoc :min-x-label-pad (get row-pad (:path sub) 0.0))

                         (and (not row-pad) (get-in sub [:opts :suppress-x-ticks]))
                         (dissoc :min-x-label-pad)))
          sub-plots (if (:align-panels composite-draft)
                      (binding [plan/*unread-option-warnings* (atom [])]
                        (mapv (fn [sub]
                                (plan-sub (update sub :opts merge (floors-for sub))))
                              sub-drafts))
                      ;; Resized cells are planned again at their new size.
                      (if (or column-pad row-pad)
                        (binding [plan/*unread-option-warnings* (atom [])]
                          (mapv plan-sub sub-drafts))
                        first-pass))
          sub-plots (settle-shared sub-drafts sub-plots
                                   (fn [sub]
                                     (binding [plan/*unread-option-warnings* (atom [])]
                                       (plan-sub (cond-> sub
                                                   (:align-panels composite-draft)
                                                   (update :opts #(merge (floors-for sub) %)))))))
          shared-legend (when (:shared? chrome-spec)
                          (when-let [first-sub
                                   ;; The legend is planned from a cell that
                                   ;; draws it: a cell of a facet may map
                                   ;; nothing to it, as the diagonal of a
                                   ;; scatter plot matrix coloured on a layer
                                   ;; does (`shared-aesthetics-by-leaves`).
                                     (or (first (filter (fn [sub]
                                                          (some (fn [layer]
                                                                  (some #(some? (get layer %))
                                                                        (:shared-aesthetics chrome-spec)))
                                                                (:draft sub)))
                                                        sub-drafts))
                                         (first sub-drafts))]
                            (let [shared-aes (:shared-aesthetics chrome-spec)
                                  shared-suppress-keys (mapv aesthetic->suppress-key shared-aes)
                                  rep-opts (-> (:opts first-sub)
                                               (dissoc :suppress-legend)
                                               (as-> $ (reduce #(dissoc %1 %2)
                                                               $ shared-suppress-keys))
                                               (assoc :width 600 :height 400))
                                  plan-legends (fn [sub]
                                                 (plan/draft->plan (:draft sub)
                                                                   (merge (:opts sub) (select-keys rep-opts [:width :height]))))
                                  rep-plan (binding [plan/*unread-option-warnings* warnings]
                                             (plan/draft->plan (:draft first-sub) rep-opts))
                                  shared-keys (mapv aesthetic->legend-plan-key shared-aes)
                                ;; The first cell's legend lists only the
                                ;; categories it holds. Where the cells
                                ;; hold more between them, every cell's
                                ;; entries are gathered, in the order of
                                ;; the union their colours were given by.
                                  cats (:shared-categories chrome-spec)
                                  merge-entries
                                  (fn [legends k]
                                    (let [legend (get rep-plan k)
                                          aes ({:legend :color :shape-legend :shape} k)
                                          n (count (get cats aes))]
                                      (if (and (:entries legend) (> n (count (:entries legend))))
                                        (let [all (binding [plan/*unread-option-warnings* (atom [])]
                                                    (mapv #(get (plan-legends
                                                                 (update % :opts
                                                                         (fn [o] (reduce dissoc (dissoc o :suppress-legend)
                                                                                         shared-suppress-keys))))
                                                                k)
                                                          sub-drafts))]
                                          (assoc legends k
                                                 (assoc legend :entries
                                                      ;; Gathered cell by cell, then put in
                                                      ;; the order of the union: an entry's
                                                      ;; label is the display form of its
                                                      ;; category.
                                                        (plan/order-categories-by
                                                         :label
                                                         (:out (reduce (fn [{:keys [seen] :as acc} e]
                                                                         (if (seen (:label e))
                                                                           acc
                                                                           (-> acc
                                                                               (update :seen conj (:label e))
                                                                               (update :out conj e))))
                                                                       {:seen #{} :out []}
                                                                       (mapcat :entries all)))
                                                         (map defaults/fmt-category-label (get cats aes))))))
                                        legends)))]
                              (reduce merge-entries (select-keys rep-plan shared-keys) shared-keys))))
          _ (when (seq (deref warnings))
              (run! println (sort (reduce clojure.set/intersection (deref warnings)))))
        ;; The titles a composite draws once are the ones a cell would
        ;; draw: planned from one cell with its own titles left in, so a
        ;; written `:x-label` is read by the one rule that reads it.
          cell-axis-titles
          (fn [axes sub]
            (when sub
              (let [p (binding [plan/*unread-option-warnings* (atom [])]
                                  ;; Planned at the cell's own size, so a
                                  ;; cell too narrow for its titles is
                                  ;; reported here although the titles
                                  ;; are drawn beside the grid: fifteen
                                  ;; cells in a row of 600 fit without
                                  ;; them, on panels a few units wide.
                        (try
                          (plan/draft->plan (:draft sub)
                                            (dissoc (:opts sub) :suppress-x-label
                                                    :suppress-y-label))
                          (catch clojure.lang.ExceptionInfo e
                            (throw (if (:too-small (ex-data e))
                                     (cell-too-small e sub sub-drafts width height)
                                     e)))))]
                (into {} (keep (fn [k]
                                 (when-let [t (get p (if (= k :x) :x-label :y-label))]
                                   [k t])))
                      axes))))
          axis-titles (when-let [axes (seq (:axis-title-axes chrome-spec))]
                        (cell-axis-titles axes (first (filter #(seq (:draft %)) sub-drafts))))
        ;; A grid nested as a cell titles its axes once beside its block,
        ;; planned from its first cell as the root's are from the first.
          block-titles (mapv (fn [bt]
                               (if-let [axes (seq (:axis-axes bt))]
                                 (let [path (:path bt)
                                       n (count path)
                                       sub (first (filter #(and (<= n (count (:path %)))
                                                                (= path (subvec (:path %) 0 n))
                                                                (seq (:draft %)))
                                                          sub-drafts))]
                                   (assoc bt :axis-titles (cell-axis-titles axes sub)))
                                 bt))
                             (:block-titles chrome-spec))
          chrome (-> chrome-spec
                     (dissoc :shared?)
                     (assoc :shared-legend shared-legend)
                     (assoc :axis-titles axis-titles)
                     (assoc :block-titles block-titles)
                     (assoc :layout layout))]
      (assoc (resolve/->CompositePlan width height sub-plots chrome)
             :composite? true
           ;; Mirror the LeafPlan keys read by the plan->plot
           ;; defmethods (render/svg.clj, render/bufimg.clj) -- these
           ;; are how render-opts flow into membrane->plot. Without
           ;; them, plan->plot on a CompositePlan would build a
           ;; figure with no title and zero outer dimensions.
             :total-width width
             :total-height height
             :title (:title chrome)))))

(defn composite-pose->draft
  "Resolve a composite pose into a CompositeDraft
   (`composite-pose->draft*`), first sizing it where it pins its panels.

   `:panel-width` and `:panel-height` on a composite pin the panels of
   its columns and rows, as they pin a single plot's panel: a number for
   every column (row), a vector for each. They are the composite's
   column (row) weights, and its width (height) is worked out from
   them, as a single plot's is: the composite is planned once at its
   given size to measure what its labels, strips and legend take, and
   that room plus the pinned panels is its size. No cell reads them."
  [composite]
  (let [{:keys [panel-width panel-height col-weights row-weights]} (:opts composite)]
    (if-not (or panel-width panel-height)
      (composite-pose->draft* composite)
      (let [{:keys [n-cols n-rows]} (pose/track-counts composite)
            both (fn [pinned weights]
                   (throw (ex-info (str (pr-str pinned) " pins the panels in drawing units and "
                                        (pr-str weights) " shares them out of the plot's size;"
                                        " give one of the two.")
                                   {:caller "pj/options" :keys [pinned weights]})))
            _ (when (and panel-width col-weights) (both :panel-width :col-weights))
            _ (when (and panel-height row-weights) (both :panel-height :row-weights))
            sizes (fn [k v n what]
                    (let [v (if (number? v) (vec (repeat n v)) v)]
                      (pose/check-track-weights! k v n what)
                      (mapv double v)))
            pws (some-> panel-width (as-> v (sizes :panel-width v n-cols "column")))
            phs (some-> panel-height (as-> v (sizes :panel-height v n-rows "row")))
            weighted (update composite :opts
                             #(cond-> (dissoc % :panel-width :panel-height)
                                pws (assoc :col-weights pws)
                                phs (assoc :row-weights phs)))
            [w0 h0] (outer-dimensions weighted)
            ;; The measuring pass prints nothing: its Notes and warnings
            ;; are the final pass's to print.
            plan0 (binding [*out* (java.io.StringWriter.)]
                    (composite-draft->plan (composite-pose->draft* weighted)))
            ;; The panel of each column (row), read by the left (top)
            ;; edge of its cells.
            measured (fn [pos-i k n]
                       (let [tracks (->> (:sub-plots plan0)
                                         (group-by #(Math/round (double (nth (:rect %) pos-i))))
                                         (sort-by key)
                                         (mapv (fn [[_ ss]] (reduce max 0.0 (map #(double (or (get-in % [:plan k]) 0)) ss)))))]
                         (when-not (= n (count tracks))
                           (throw (ex-info (str (pr-str k) " pins the panels of an arrangement's"
                                                " columns and rows, and this arrangement's cells"
                                                " do not stand in " n
                                                (if (= k :panel-width) " columns" " rows") ".")
                                           {:caller "pj/options" :key k})))
                         tracks))
            size (fn [given pinned pos-i k n]
                   (Math/round (+ (- (double given) (reduce + (measured pos-i k n)))
                                  (reduce + pinned))))]
        (composite-pose->draft*
         (cond-> weighted
           pws (assoc-in [:opts :width] (size w0 pws 0 :panel-width n-cols))
           phs (assoc-in [:opts :height] (size h0 phs 1 :panel-height n-rows))))))))
