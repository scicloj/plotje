(ns scicloj.plotje.impl.pose
  "Pose substrate -- the recursive plain-map type that is the
   library's spec vocabulary. This namespace holds the pure tree
   operations (resolve, layout, shared-scale injection) and the
   leaf->draft emitter that feeds plan.clj.

   Shape of a pose:
     {:data         ?  dataset (inherited from ancestor if absent)
      :mapping      ?  aesthetic mappings (merges with ancestors)
      :layers       ?  layers at this level (accumulate into leaves)
      :poses       ?  sub-poses; absence = leaf
      :layout       ?  {:direction :horizontal|:vertical
                        :weights   [pos-num ...]}
      :opts         ?  plot options (inheritable)
      :share-scales ?  #{:x :y}  for composites}"
  (:require [clojure.set]
            [scicloj.plotje.impl.rowid :as rowid]
            [clojure.string :as str]
            [tablecloth.api :as tc]
            [tech.v3.datatype :as dtype]
            [tech.v3.datatype.functional :as dfn]
            [scicloj.plotje.impl.aesthetics :as aes]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.resolve :as resolve]
            [scicloj.plotje.impl.scale :as scale]
            [scicloj.plotje.impl.stat :as stat]
            [scicloj.plotje.layer-type :as layer-type]))

;; ---- Structural predicates ----

(defn pose?
  "True if x looks pose-shaped: a map carrying :layers, :poses, or a
   map-valued :mapping. Permissive by design -- schema-level
   validation lives in impl.pose-schema.

   A pose carrying only a mapping is a template: given data by
   `api/with-data`, it draws the layer its data chooses, and drawn
   without data it reports an error. Read as data instead
   -- which is what a map with none of these keys is -- it became a
   dataset whose columns were :mapping and :data, and drew that.

   The :mapping value is tested rather than the key, because a dataset
   written as a map of columns may hold a column called :mapping. Its
   value is then the column, a sequence, and not a mapping."
  [x]
  (and (map? x)
       (or (contains? x :layers)
           (contains? x :poses)
           (map? (:mapping x)))))

(defn leaf?
  "A leaf pose has no sub-poses. (An empty :poses vector also
   counts as leaf because it has nothing to tile.)"
  [f]
  (not (seq (:poses f))))

(defn composite?
  "A composite pose has at least one sub-pose."
  [f]
  (not (leaf? f)))

;; ---- Tree resolver ----

(def source-keys
  "The three ways an explicit mapping can name its source.

   `:column` reads the value from the layer's data and `:value` is the
   value itself; `:from` is the plain reading spelled out -- ask the
   data, and take whichever answer it gives, exactly as a mapping
   written plainly does. `:from` is what lets a plain mapping carry a
   `:scale`, since a bare `:size :weight` has no room for one."
  #{:column :value :from})

(def mapping-source
  "What a mapping value names, with the full form unwrapped: the
   `:column`, the `:value` or the `:from`. A mapping that names only a
   scale names no source, and answers nil. `resolve/mapping-source`,
   read here under the same name."
  resolve/mapping-source)

(defn- as-scale-spec
  "A scale statement as a spec map, or nil where it states no spec.
   `true` and `false` say which side of the scale a value passes and
   name no scale, so neither is one."
  [s]
  (cond
    (map? s)     s
    (keyword? s) {:type s}
    :else        nil))

(defn combine-scales
  "Combine an outer scale statement with an inner one.

   Scale settings accumulate down the scope chain: where both name a
   spec the two merge key by key, so a pose that sets a range and a
   layer that names a type give a plot with both. The innermost wins
   per key.

   `true` and `false` are not specs and do not merge. `false` says the
   value passes through no scale at all, so it replaces whatever was
   set above; `true` says it does pass through one without saying
   which, so it leaves an outer spec standing."
  [outer inner]
  (cond
    (false? inner) false
    (nil? inner)   outer
    (true? inner)  (if (some? outer) outer true)
    :else          (let [o (as-scale-spec outer)
                         i (as-scale-spec inner)]
                     (if o (merge o i) i))))

(defn- merge-mapping-value
  "Combine an outer mapping value for `k` with the inner one that
   overrides it.

   The source is replaced, because a mapping states one source and two
   cannot combine -- a merged `{:column :n :value 7}` is refused by
   name. The scale accumulates, because it is a set of independent
   settings, the same one `pj/scale` writes.

   Where the inner value is written plainly it has no room for a scale,
   so it is rewritten in the full form under `:from`, which is the
   plain reading spelled out: ask the data.

   An inner value that names only a scale replaces no source, because
   it names none: it says how to read whatever is named further out,
   so the outer source is carried through. This is the shape
   `pj/scale` writes, so a scale set on a layer or a composite cell
   would otherwise delete the mapping its own pose made."
  [k outer inner]
  (let [scale-of #(when (map? %) (:scale %))
        outer-scale (scale-of outer)
        inner-scale (scale-of inner)
        combined (combine-scales outer-scale inner-scale)
        inner-source-key (when (map? inner)
                           (some #(when (contains? inner %) %) source-keys))
        outer-source-key (when (map? outer)
                           (some #(when (contains? outer %) %) source-keys))]
    ;; A narrower `:scale false` wins, as a narrower anything does --
    ;; but it leaves the scale set above it doing nothing, and that is
    ;; worth a word.
    (when (and (false? inner-scale) (map? (as-scale-spec outer-scale)))
      (println (str "Warning: " k " is drawn as it stands here (:scale false),"
                    " and a scale is set for it further out: "
                    (pr-str (as-scale-spec outer-scale))
                    ". The nearer setting wins, so nothing reads the scale.")))
    (cond
      (nil? inner)      nil            ; an explicit nil cancels the mapping

      ;; The inner names a scale and no source. Keep the source from
      ;; further out, in the spelling it was written in, and let the
      ;; scale accumulate onto it.
      ;;
      ;; `:scale` has to be present for this to be a mapping written in
      ;; full at all: this function merges every key of a mapping map,
      ;; option keys included, and a plain option map such as a label's
      ;; `{:corner-radius 8}` is also a map naming no source.
      (and (map? inner) (contains? inner :scale)
           (nil? inner-source-key) (some? outer-source-key))
      (cond-> (assoc inner outer-source-key (get outer outer-source-key))
        (some? combined) (assoc :scale combined))

      (and (map? inner) (contains? inner :scale)
           (nil? inner-source-key) (some? outer) (not (map? outer)))
      (cond-> (assoc inner :from outer)
        (some? combined) (assoc :scale combined))

      (nil? combined)   inner
      (map? inner)      (assoc inner :scale combined)
      :else             {:from inner :scale combined})))

(defn merge-mappings
  "Merge an outer mapping into an inner one, the way pose mappings have
   always merged -- the inner value wins -- except for the scale, which
   accumulates. See `merge-mapping-value`."
  [outer inner]
  (reduce (fn [acc [k v]]
            (assoc acc k (if (contains? acc k)
                           (merge-mapping-value k (get acc k) v)
                           v)))
          (or outer {})
          (or inner {})))

(defn put-scale
  "Write a scale spec into `mapping` for `aesthetic` -- what `pj/scale`
   does.

   A scale lives with the mapping it reads, so this is an update of the
   mapping rather than of the pose's options. Where the aesthetic is
   mapped plainly there is no room for a scale, so the value is
   rewritten in the full form under `:from`, which says the same thing:
   ask the data. Where it is not mapped here at all, the scale is
   written on its own and applies to whatever source is named below.

   A mapping cancelled with `nil` stays cancelled: an aesthetic that
   draws nothing has nothing to scale. A mapping that says `:scale
   false` on this same pose is refused rather than overridden: one pose
   cannot both draw a value as it stands and read it through a scale."
  [mapping aesthetic spec]
  (let [mapping (or mapping {})
        existing (get mapping aesthetic)]
    (when (and (map? existing) (false? (:scale existing)))
      (throw (ex-info (str "pj/scale " aesthetic " " (pr-str spec) " sets a"
                           " scale, and " aesthetic " is mapped on this pose"
                           " as " (pr-str existing) ", which passes through"
                           " no scale. Drop the :scale false to scale the"
                           " mapping, or drop the pj/scale call to draw it as"
                           " it stands.")
                      {:aesthetic aesthetic :mapping existing :spec spec})))
    (cond
      (and (contains? mapping aesthetic) (nil? existing)) mapping
      (map? existing) (assoc mapping aesthetic
                             (assoc existing :scale
                                    (combine-scales (:scale existing) spec)))
      (contains? mapping aesthetic) (assoc mapping aesthetic
                                           {:from existing :scale spec})
      :else (assoc mapping aesthetic {:scale spec}))))

(defn added-layer
  "`layer` marked as one added to a composite pose, above the cell it is
   drawn in, rather than written on the cell: by `pj/lay-*` on an
   arrangement, or on the pose a facet splits. Metadata, so it changes
   no equality. The compositor reads it to order a shared legend
   (`added-layer?`)."
  [layer]
  (vary-meta layer assoc ::added true))

(defn added-layer?
  "Whether `layer` was added to a composite pose above its cell
   (`added-layer`)."
  [layer]
  (boolean (::added (meta layer))))

(defn resolve-tree
  "Walk the pose tree top-down, merging parent context into each
   descendant. Returns a vector of resolved leaves; each leaf carries
   merged :data, :mapping, :layers, :opts, and a :path vector of
   indices describing its position in the tree.

   Context inheritance rules:
   - :data     -- nearest ancestor wins (child overrides parent).
   - :mapping  -- merged, with child keys overriding parent keys, and
                  scale settings accumulating (see `merge-mappings`).
   - :layers   -- concatenated (ancestor layers distribute down, then
                  the leaf's own layers append).
   - :opts     -- combined (`defaults/combine-options`: child overrides on key
                  collision, and a `:theme` combines key by key). So a
                  `:share-scales` written on a composite reaches a
                  faceted leaf below that writes none, in place of
                  the facet's own default: under an outer
                  `{:x :all}` the facet's panels share `:x` only. A
                  facet that writes its own keeps it.

   Extra keys on a leaf (anything not in
   #{:data :mapping :layers :poses :layout :opts :share-scales})
   pass through to the resolved leaf so callers can attach metadata
   like :path-labels from facet-style generators."
  ([pose]
   (resolve-tree pose {} []))
  ([pose parent-ctx path]
   (let [ctx (if (:plotje/empty-cell pose)
               ;; A cell left empty -- `nil` in `pj/arrange` -- takes
               ;; nothing from above but the options, so it draws no
               ;; mark: inheriting the root's data and layers, it would
               ;; be an ordinary cell asked to draw with no columns.
               {:data nil :mapping {} :layers []
                :opts (defaults/combine-options (:opts parent-ctx) (:opts pose))}
               {:data    (or (:data pose) (:data parent-ctx))
                :mapping (merge-mappings (:mapping parent-ctx) (:mapping pose))
                ;; A composite's layers reach its cells marked as
                ;; added above them (`added-layer`).
                :layers  (into (vec (:layers parent-ctx))
                               (cond->> (:layers pose)
                                 (not (leaf? pose)) (map added-layer)))
                ;; `:share-scales` at the top of a hand-written single
                ;; pose is read as it is at the top of a composite.
                :opts    (defaults/combine-options
                          (merge {} (:opts parent-ctx)
                                 (when (and (leaf? pose) (contains? pose :share-scales))
                                   {:share-scales (:share-scales pose)}))
                          (:opts pose))})
         ;; The record of a series pivoted out of the data
         ;; (`pivot-leaf-series`) goes down with that data: a facet over
         ;; columns pivots its pose once, and the cells it splits read
         ;; the series by the columns written (`series-columns`).
         series-record (when-not (:plotje/empty-cell pose)
                         (if (some? (:data pose))
                           (:plotje/series-columns pose)
                           (:plotje/series-columns parent-ctx)))
         ctx (cond-> ctx
               series-record (assoc :plotje/series-columns series-record))]
     (if (leaf? pose)
       (let [structural-keys #{:data :mapping :layers :poses :layout
                               :opts :share-scales}
             extras (into {} (remove (fn [[k _]] (structural-keys k))
                                     pose))]
         [(merge extras (assoc ctx :path path))])
       (into []
             (mapcat (fn [[i child]]
                       (resolve-tree child ctx (conj path i))))
             (map vector (range) (:poses pose)))))))

;; ---- Layout computer ----

(defn- normalize-weights
  "Convert weights to fractions summing to 1."
  [weights]
  (let [total (double (reduce + weights))]
    (when (or (zero? total) (neg? total))
      (throw (ex-info "Layout :weights must sum to a positive number."
                      {:weights (vec weights)})))
    (mapv #(/ (double %) total) weights)))

(def track-weight-keys
  "The plot options that share out a composite's columns and rows of
   panels. Each is read on the composite it is written on and reaches
   none of its cells (`apply-track-weights`)."
  [:col-weights :row-weights])

(defn check-track-weights!
  "Report a weight vector that is not one positive number for each of
   the `n` columns or rows (`what`) it shares out."
  [k weights n what]
  (when-not (and (sequential? weights)
                 (seq weights)
                 (every? #(and (number? %) (pos? %)) weights))
    (throw (ex-info (str (pr-str k) " takes " (when (#{:panel-width :panel-height} k) "a positive number, or ")
                         "a vector of positive numbers, one per "
                         what ", as in [3 1]; it was given " (pr-str weights) ".")
                    {:caller "pj/options" :key k :value weights})))
  (when-not (= n (count weights))
    (throw (ex-info (str (pr-str k) " " (pr-str (vec weights)) " gives "
                         (count weights) (if (= 1 (count weights)) " value" " values")
                         ", and the panels stand in " n " " what
                         (when (not= 1 n) "s") ". Give one positive number per " what ".")
                    {:caller "pj/options" :key k :value weights :count n}))))

(defn track-counts
  "How many columns and rows of cells a composite lays out:
   `{:n-cols :n-rows :row-lengths :rows? :direction}`. A vertical
   composite of rows -- as `pj/arrange` and a facet over columns build
   them -- has a row per child; a horizontal one is one row, and a
   vertical one of single cells one column."
  [pose]
  (let [direction (get-in pose [:layout :direction] :horizontal)
        children (:poses pose)
        row? (fn [c] (and (not (leaf? c))
                          (= :horizontal (get-in c [:layout :direction] :horizontal))))
        rows? (and (= :vertical direction) (every? row? children))
        row-lengths (if rows? (vec (distinct (map (comp count :poses) children))) [(count children)])]
    {:direction direction
     :rows? rows?
     :row-lengths row-lengths
     :n-rows (if (= :vertical direction) (count children) 1)
     :n-cols (cond rows? (first row-lengths)
                   (= :vertical direction) 1
                   :else (count children))}))

(defn apply-track-weights
  "The composite with its `:col-weights` and `:row-weights` written as
   the `:weights` of its layout, at every depth: the rows of cells a
   vertical composite holds take the column weights, and the composite
   the row weights. A horizontal composite is one row, and a vertical
   one of single cells one column. The keys are then removed from the
   options, so no cell reads them.

   The cells are laid out in these proportions, and the composite is
   aligned (`compositor/drawing-tracks`), so its drawing areas keep
   them once the tick labels have taken their room."
  [pose]
  (if (leaf? pose)
    pose
    (let [{:keys [col-weights row-weights]} (:opts pose)
          {:keys [direction rows? row-lengths n-rows n-cols]} (track-counts pose)
          children (:poses pose)
          _ (when (and (or col-weights row-weights) (= :matrix direction))
              (throw (ex-info (str ":col-weights and :row-weights share out an"
                                   " arrangement's rows and columns of cells; a"
                                   " layout with :direction :matrix places its cells"
                                   " by their columns and takes no weights.")
                              {:caller "pj/options"})))
          _ (when (and col-weights (next row-lengths))
              (throw (ex-info (str ":col-weights weights the columns of panels, and the"
                                   " rows of this arrangement hold different numbers of"
                                   " cells: " (str/join ", " row-lengths) ". Write every row"
                                   " with as many cells, nil for a cell left empty.")
                              {:caller "pj/options" :key :col-weights :row-lengths (vec row-lengths)})))
          _ (when col-weights (check-track-weights! :col-weights col-weights n-cols "column"))
          _ (when row-weights (check-track-weights! :row-weights row-weights n-rows "row"))
          children (cond->> children
                     (and col-weights rows?)
                     (mapv #(assoc-in % [:layout :weights] (vec col-weights))))]
      (cond-> (assoc pose :poses (mapv apply-track-weights children))
        (and col-weights (= :horizontal direction))
        (assoc-in [:layout :weights] (vec col-weights))

        (and row-weights (= :vertical direction))
        (assoc-in [:layout :weights] (vec row-weights))

        (or col-weights row-weights)
        (update :opts #(apply dissoc % track-weight-keys))))))

(def ^:private no-x-key
  "Sentinel row/col key for leaves that have no :x mapping (univariate
   on y) or no :y mapping (univariate on x). They get their own grid
   row/column distinct from any data column."
  ::no-x)

(def ^:private no-y-key
  ::no-y)

(defn matrix-axes
  "For a composite whose layout is `:matrix`, walk its leaves in
   DFS order and compute the grid axes:

   - col-key per leaf: the leaf's :x mapping. Two leaves sharing
     (x, y) keep the same col-key.
   - row-key per leaf: the leaf's :y mapping, with a DFS-occurrence
     discriminator when (x, y) repeats. The first (a, b) gets row
     b; the second (a, b) gets row [b 1]; the third [b 2]; etc.
     Same column, new row in DFS order.
   - col-keys / row-keys: distinct keys in order of first appearance.
   - col-labels / row-labels: human-readable strings via
     defaults/fmt-name; nil when only one column or one row exists
     so we don't render a redundant strip header.

   Univariate leaves (missing :x or :y) use the no-x-key / no-y-key
   sentinels so they get their own grid lane.

   Returns {:col-keys [...] :row-keys [...]
            :col-labels [...|nil] :row-labels [...|nil]
            :positions {path -> [col-idx row-idx]}
            :x-vars [...] :y-vars [...]}.

   The compositor consumes :positions for rect math and the labels
   for strip rendering; :x-vars / :y-vars surface in plan introspection."
  [composite]
  (let [resolved   (resolve-tree composite)
        leaves     (filterv :path resolved)
        path+xy    (mapv (fn [leaf]
                           (let [m (:mapping leaf)]
                             [(:path leaf)
                              (or (:x m) no-x-key)
                              (or (:y m) no-y-key)]))
                         leaves)
        ;; DFS-occurrence index for each (x, y) pair.
        xy-counts  (volatile! {})
        annotated  (mapv (fn [[path x y]]
                           (let [counts  (vswap! xy-counts update [x y] (fnil inc 0))
                                 sub     (dec (get counts [x y]))
                                 row-key (if (zero? sub) y [y sub])]
                             {:path path :col-key x :row-key row-key
                              :x x :y y}))
                         path+xy)
        col-keys   (vec (distinct (map :col-key annotated)))
        row-keys   (vec (distinct (map :row-key annotated)))
        col-idx    (zipmap col-keys (range))
        row-idx    (zipmap row-keys (range))
        positions  (into {} (map (fn [{:keys [path col-key row-key]}]
                                   [path [(col-idx col-key) (row-idx row-key)]])
                                 annotated))
        ;; Strip labels: use the data-column name for non-sentinel keys;
        ;; nil for sentinels and for single-axis grids.
        label-of   (fn [k]
                     (cond
                       (= k no-x-key) ""
                       (= k no-y-key) ""
                       (vector? k)    (defaults/fmt-name (first k))
                       :else          (defaults/fmt-name k)))
        col-labels (when (> (count col-keys) 1) (mapv label-of col-keys))
        row-labels (when (> (count row-keys) 1) (mapv label-of row-keys))
        x-vars     (vec (distinct (keep #(when-not (= % no-x-key) %)
                                        (map :x annotated))))
        y-vars     (vec (distinct (keep #(when-not (= % no-y-key) %)
                                        (map :y annotated))))]
    {:col-keys   col-keys
     :row-keys   row-keys
     :col-labels col-labels
     :row-labels row-labels
     :positions  positions
     :x-vars     x-vars
     :y-vars     y-vars}))

(defn- compute-matrix-layout
  "Place each leaf in its (col, row) cell of an n-cols x n-rows grid.
   Empty cells get no entry in the returned map. The grid takes the
   full rect; cells are equal-sized (matrix layouts don't honour
   :weights -- columns and rows are determined by the data, not by
   user-supplied proportions)."
  [composite [x y w h]]
  (let [{:keys [col-keys row-keys positions]} (matrix-axes composite)
        n-cols (max 1 (count col-keys))
        n-rows (max 1 (count row-keys))
        cw     (/ (double w) n-cols)
        rh     (/ (double h) n-rows)]
    (into {}
          (map (fn [[path [ci ri]]]
                 [path [(+ (double x) (* ci cw))
                        (+ (double y) (* ri rh))
                        cw
                        rh]]))
          positions)))

(defn compute-layout
  "Walk the pose tree and assign a pixel rectangle to each leaf.
   Returns a map of path -> [x y w h].

   Composite :layout is {:direction :horizontal|:vertical|:matrix
                         :weights   [pos-num ...]}. Defaults:
     :direction :horizontal
     :weights   (repeat n 1)  (equal share)

   Matrix layout (`:direction :matrix`) places leaves on a grid
   derived from their :x / :y mappings -- distinct x-cols become
   grid columns, distinct y-cols become grid rows, leaves land at
   their (x, y) intersection cell. Duplicate (x, y) pairs stack
   into new rows in DFS order. Empty cells get no entry. See
   `matrix-axes` for the full algorithm and the corresponding
   strip-label derivation. :weights are ignored under :matrix.

   Rectangle arithmetic is in doubles; callers that need integer
   pixels should coerce at the render boundary (see pj/plot's
   width/height coercion)."
  ([pose rect]
   (compute-layout pose rect []))
  ([pose [x y w h] path]
   ;; A nested composite drawing a title of its own keeps a band of its
   ;; rectangle for it, above its cells, for a caption a band below
   ;; them, for row strips a band at their right, and for the axis
   ;; titles it draws once a band below and one at the left
   ;; (`compositor/strip-nested-titles`).
   (let [band (double (or (:plotje/block-band-h pose) 0))
         caption-band (double (or (:plotje/block-caption-h pose) 0))
         strip-w (double (or (:plotje/block-strip-w pose) 0))
         x-title-h (double (or (:plotje/block-x-title-h pose) 0))
         y-title-w (double (or (:plotje/block-y-title-w pose) 0))
         x (+ (double x) y-title-w)
         w (max 1.0 (- (double w) strip-w y-title-w))
         y (+ (double y) band)
         h (max 1.0 (- (double h) band caption-band x-title-h))]
     (cond
       (leaf? pose)
       {path [(double x) (double y) (double w) (double h)]}

       (= :matrix (:direction (:layout pose)))
     ;; Matrix layout: rect math handled by compute-matrix-layout, but
     ;; we still need to recurse into any nested composites that aren't
     ;; themselves matrix. For now we only support flat matrix
     ;; composites (children are leaves), the shape a matrix layout
     ;; written by hand has. Nested matrix-
     ;; in-matrix is reserved for a future iteration.
       (let [cell-rects (compute-matrix-layout pose [x y w h])]
         (into {}
               (map (fn [[child-i [cx cy cw ch]]]
                      (let [child (nth (:poses pose) child-i)
                            full-path (into path [child-i])]
                        [full-path [cx cy cw ch]])))
             ;; cell-rects keys are paths within the composite (single
             ;; integer for direct children); convert to absolute paths.
               (map (fn [[child-path rect]]
                      [(first child-path) rect])
                    cell-rects)))

       :else
       (let [{:keys [direction weights] :or {direction :horizontal}}
             (:layout pose)
             children (:poses pose)
             n (count children)
             ws (normalize-weights (or weights (repeat n 1)))
             horizontal? (= direction :horizontal)]
         (loop [i 0
                cursor (double (if horizontal? x y))
                acc {}]
           (if (>= i n)
             acc
             (let [child (nth children i)
                   frac (nth ws i)
                   child-span (if horizontal? (* (double w) frac) (* (double h) frac))
                   child-rect (if horizontal?
                                [cursor y child-span h]
                                [x cursor w child-span])
                   child-path (conj path i)
                   sub (compute-layout child child-rect child-path)]
               (recur (inc i)
                      (+ cursor child-span)
                      (merge acc sub))))))))))

;; ---- Tree utilities ----

(defn last-leaf-path
  "Return the path vector of the last leaf visited in left-to-right
   depth-first order. Nil if the pose is itself a leaf with no path
   context (the caller is the root leaf)."
  [pose]
  (if (leaf? pose)
    []
    (let [n (count (:poses pose))]
      (when (pos? n)
        (into [(dec n)] (last-leaf-path (peek (:poses pose))))))))

(defn leaf-at
  "Fetch the leaf at `path` in `pose`. Returns nil if the path does
   not land on a leaf."
  [pose path]
  (let [node (reduce (fn [f i] (get-in f [:poses i])) pose path)]
    (when (leaf? node) node)))

(defn path->update-in-path
  "Translate a leaf path like [0 1] into the get-in / update-in navigation
   [:poses 0 :poses 1]. A root path [] translates to []."
  [path]
  (into [] (mapcat (fn [i] [:poses i])) path))

;; ---- Shared scales: who shares with whom ----
;;
;; A composite's `:share-scales` says which cells share an axis. This
;; stage decides only that: the cells are put in groups
;; (`shared-axis-groups`), and no extent is read from a column. What a
;; group's axis covers is what its cells draw, which is known once
;; their stats have run, so the plan stage measures each cell, pools the
;; group and plans every cell with the pooled extent
;; (`compositor/composite-draft->plan`, `plan/draft->extents`).
;;
;; Sharing is by column: cells drawing one column on an axis share it,
;; and cells drawing different columns keep their own. That gives a
;; scatter plot matrix its aligned rows and columns and a marginal its
;; panel's axis.

(defn- mapping-scale-type
  "The scale type a mapping value names, or nil where it names none.

   Reads the mapping as written, before normalizing: an explicit
   mapping's `:scale` can be a type keyword, a spec map holding
   `:type`, or a boolean, which names no type."
  [mapping-value]
  (when (map? mapping-value)
    (let [s (:scale mapping-value)]
      (cond
        (map? s)     (:type s)
        (keyword? s) s
        :else        nil))))

(defn- effective-axis-col
  "The column ref this resolved leaf uses for `axis`. Layer-level
   mappings take precedence over the leaf's own :mapping, and the first
   layer naming `axis` answers.

   A leaf whose layers draw several columns on `axis` draws them on its
   one panel, and this reads only the first; `drawn-axis-cols` reads
   them all."
  [leaf axis]
  (or (some (fn [layer] (mapping-source (get-in layer [:mapping axis])))
            (:layers leaf))
      (mapping-source (get-in leaf [:mapping axis]))))

(defn- series-columns
  "The columns of the data as written that `col` stands for on `axis`
   of `leaf`: the columns a series there reads, where `col` is the
   value column the pivot invented for them, and `col` itself anywhere
   else. `layer` is the layer naming `col`, or nil for the leaf's own
   mapping.

   The pivot records what it read (`:plotje/series-columns`,
   `pivot-leaf-series`): on the leaf for a series pivoted out of the
   leaf's data, and on a layer for a series pivoted out of that layer's
   own data, or for the one column of the leaf's series a layer beside
   it reads. A layer with data of its own is read by its own record
   alone, so a `:value` column in data a layer brings is that column."
  [leaf layer axis col]
  (let [{:keys [from columns]} (if (and layer (some? (:data layer)))
                                 (get-in layer [:plotje/series-columns axis])
                                 (get-in leaf [:plotje/series-columns axis]))]
    (if (and (some? col) (= col from))
      columns
      [col])))

(defn- panel-axis-cols
  "The columns the layers of a one-panel leaf draw on `axis`, in layer
   order and without repeats: each layer's own column, or the leaf's
   where the layer names none. A layer that draws a count or a density
   on `:y` names no column there and adds none. A series is read as the
   columns it was pivoted from (`series-columns`), never as the value
   column the pivot invented: cells share an axis by the columns the
   writer named."
  [leaf axis]
  (let [own (series-columns leaf nil axis (mapping-source (get-in leaf [:mapping axis])))
        layers (:layers leaf)]
    (vec (distinct (remove nil? (if (seq layers)
                                  (mapcat #(if-let [c (mapping-source (get-in % [:mapping axis]))]
                                             (series-columns leaf % axis c)
                                             own)
                                          layers)
                                  own))))))

(defn- drawn-axis-cols
  "The columns a leaf is bucketed under for a shared scale on `axis`,
   where its layers draw several together on its panel
   (`panel-axis-cols`). Nil where the leaf draws one column."
  [leaf axis]
  (let [cols (panel-axis-cols leaf axis)]
    (when (next cols) cols)))

(defn- data-axis
  "The axis of a leaf's mapping that is drawn along `axis` of the page:
   `axis` itself, and the other one under `:coord :flip`. Sharing names
   the axis as drawn -- `:x` is the horizontal one -- because it is
   along a direction of the page that panels side by side are compared,
   so an upright cell and a flipped one drawing a column the same way
   share it. (`pj/scale` and `:x-label` name the mapping instead.)"
  [leaf axis]
  (if (= :flip (get-in leaf [:opts :coord]))
    ({:x :y :y :x} axis)
    axis))

(defn- axis-buckets
  "The leaves of `subtree` grouped by the column they draw along `axis`
   of the page (`data-axis`), as `{col [leaf ...]}`.

   A leaf whose panels read several columns is placed in the bucket of
   each. Every reader of the buckets goes through this, so the check,
   the union and the stamp agree about which leaves share. Grouping by
   `effective-axis-col` alone placed such a leaf in its first column's
   bucket, and the panel reading the second column was stamped the
   first column's extent: its marks were drawn off the panel, with
   nothing said."
  [subtree axis]
  (reduce (fn [m [col leaf]] (update m col (fnil conj []) leaf))
          {}
          (mapcat (fn [leaf]
                    (let [a (data-axis leaf axis)]
                      (if-let [cols (drawn-axis-cols leaf a)]
                        (map #(vector % leaf) cols)
                        [[(effective-axis-col leaf a) leaf]])))
                  subtree)))

(declare axis-computes)

(defn- counted-key
  "What a leaf whose every layer computes what it draws along its axis
   `a` is grouped under there -- a count or a density on `:y`: what is
   computed (`stat/computes`) and the column it is computed from. Such
   an axis has no column of its own, and counts of one column are one
   measure -- the histograms of a split share their count axis -- while
   a count is not the values of the column counted, nor a density of
   it, so this is a key apart from the column's."
  [leaf a]
  (when-let [c (axis-computes leaf a)]
    {::computes c
     ::of (effective-axis-col leaf ({:x :y :y :x} a))}))

(defn- counted-keys
  "The `counted-key` of a leaf, once for each column counted: a count of
   a series is a count of each column the series reads
   (`series-columns`). Nil where the leaf draws a column on `a`."
  [leaf a]
  (when-let [k (counted-key leaf a)]
    (map #(assoc k ::of %)
         (series-columns leaf nil ({:x :y :y :x} a) (::of k)))))

(defn- counted-key? [k] (and (map? k) (contains? k ::computes)))

(defn- share-key-buckets
  "The leaves of `subtree` grouped by what they draw along `axis` of
   the page, for sharing: `axis-buckets`, with a leaf drawing a count or
   a density there under its `counted-key`."
  [subtree axis]
  (reduce (fn [m [k leaf]] (update m k (fnil conj []) leaf))
          {}
          (mapcat (fn [leaf]
                    (let [a (data-axis leaf axis)]
                      (if-let [ks (counted-keys leaf a)]
                        (map #(vector % leaf) ks)
                        (if-let [cols (drawn-axis-cols leaf a)]
                          (map #(vector % leaf) cols)
                          [[(effective-axis-col leaf a) leaf]]))))
                  subtree)))

(defn- share-groups
  "The sets of keys a share spec puts together on an axis, beyond each
   on its own. Keys go together only where they measure alike: columns
   with columns, counts with counts, densities with densities
   (`counted-key`). `:all` puts every key together with those it
   measures alike with; a vector of groups names columns, and puts
   together those columns, and what is computed from them, each with
   its like; `:same-column` adds nothing."
  [how ks]
  (let [computed (distinct (map ::computes (filter counted-key? ks)))]
    (cond
      (= :all how) (mapv set (vals (group-by #(when (counted-key? %) (::computes %))
                                             (remove nil? ks))))
      (sequential? how) (into (mapv set how)
                              (for [group how
                                    c computed]
                                (set (map (fn [col] {::computes c ::of col}) group))))
      :else [])))

(declare infer-layer-type-key coerce-dataset)

(defn- layer-stat
  "The stat the plan assigns this layer. `elaborate` has written a layer
   type in wherever one was left to inference, so this reads the layer
   type; a layer still `:infer` -- the one `elaborate-leaf` puts on a
   leaf with a place and no layer, read before that step writes its
   type in -- takes the type the data chooses here, by the same rule.
   The stat a fixed mark defaults to is `resolve/infer-layer-type`'s, so
   a `:rect` with no `:y` counts. Nil where no mark can be known."
  [layer leaf-mapping leaf-data]
  (let [v (merge leaf-mapping (:mapping layer))
        lt-key (if (= :infer (:layer-type layer))
                 (infer-layer-type-key v (or (:data layer) leaf-data))
                 (:layer-type layer))
        lt-info (when (keyword? lt-key) (layer-type/lookup lt-key))
        mark (or (:mark layer) (:mark lt-info))
        stat (or (:stat layer) (:stat lt-info))
        x (mapping-source (:x v))
        y (mapping-source (:y v))
        ;; One column on both axes is counted
        ;; (`resolve/infer-layer-type`), so `:x` is passed for that
        ;; case and no other.
        diagonal? (and (some? x) (= x y))]
    (when mark
      (:stat (resolve/infer-layer-type (cond-> {:mark mark
                                                :stat stat
                                                :y y}
                                         diagonal? (assoc :x x))
                                       nil nil false false)))))

(defn- layer-computes
  "What the stat of this layer computes for `axis` -- `:count`,
   `:density`, whatever an extension's stat declares
   (`stat/computes`) -- or nil where the layer draws a column there. The
   stat is asked with the layer's options, the layer type's defaults
   under them."
  [layer leaf-mapping leaf-data axis]
  (when-let [stat (layer-stat layer leaf-mapping leaf-data)]
    (let [lt-key (:layer-type layer)
          defaults (when (and (keyword? lt-key) (not= :infer lt-key))
                     (:defaults (layer-type/lookup lt-key)))]
      (get (stat/computes (assoc (merge defaults leaf-mapping (:mapping layer))
                                 :stat stat))
           axis))))

(declare coerce-dataset)

(defn- fitted-diagonal?
  "Whether `leaf` is the diagonal of a scatter plot matrix over a
   numerical column, whose count or density is drawn within that
   column's extent (`plan/fit-diagonal`) -- so it shares the row's axis.
   A categorical column's diagonal counts on an axis of its own."
  [leaf]
  (boolean
   (when (:plotje/diagonal leaf)
     (let [ds (some-> (:data leaf) coerce-dataset)]
       ;; Dates are drawn as numbers but are temporal; the plan fits
       ;; numerical columns only.
       (and ds (= :numerical (resolve/column-type ds (:mapping leaf) :x)))))))

(defn- axis-computes
  "What every layer of this leaf computes for `axis`, where every layer
   computes something there: the first layer's answer. Nil where a
   layer draws a column on it, or the leaf has no layers."
  [leaf axis]
  (let [cs (map #(layer-computes % (:mapping leaf) (:data leaf) axis) (:layers leaf))]
    ;; A scatter plot matrix's diagonal draws its count within its
    ;; column's extent, on the row's axis (`plan/fit-diagonal`).
    (when (and (seq cs) (every? some? cs)
               (not (and (= :y axis) (fitted-diagonal? leaf))))
      (first cs))))

(defn- col-values
  "Non-nil values for a column reference from a dataset. The reference
   must match a column name literally (a keyword does not match a
   string column with the same characters and vice versa)."
  [ds col-ref]
  (when (and ds col-ref)
    (when (contains? (set (tc/column-names ds)) col-ref)
      (remove nil? (ds col-ref)))))

(defn data-category-order
  "The values the columns `cols` of `data` hold, each once, in the order
   of the rows -- the order a categorical axis and a categorical legend
   list them in, whichever panel a row is drawn in. Nil where `data`
   holds none of the columns.

   The values are the data's own, which is what a legend's categories
   are matched against; an axis is matched against display labels, so
   its callers map `defaults/fmt-category-label` over the answer. One
   function for the panels of a facet (`leaf->draft`), the cells of an
   arrangement (`shared-axis-groups`) and the legend they share
   (`compositor/unify-legend-scales`), because the three ask one
   question."
  [data cols]
  (when data
    (not-empty (vec (distinct (mapcat #(col-values data %) cols))))))

(defn- leaf-share-key
  "Compatibility descriptor for a leaf when sharing the scale drawn
   along `axis` of the page. Two leaves in one bucket must produce the
   same descriptor to be sharable; mismatches signal a `:share-scales`
   across cells that would mean different things on that axis (mixed
   coord, mixed numeric/categorical/temporal, mixed linear/log). A
   flipped cell and an upright one agree: the flip decides which of the
   leaf's columns is drawn there (`data-axis`), and nothing else."
  [leaf axis col]
  (let [axis (data-axis leaf axis)
        coord (let [c (or (get-in leaf [:opts :coord]) :cartesian)]
                (if (= :flip c) :cartesian c))
        ;; The mapping is where a scale lives, whether it was written
        ;; there or set with `pj/scale` -- the leaf's mapping or a
        ;; layer's, which a layer naming its own column carries. The
        ;; plan reads the scale of an axis from the first draft layer
        ;; naming one (`plan/resolve-panel-domains`), and a draft
        ;; layer's scale is the layer's own with the leaf's beneath it
        ;; (`merge-mapping-value`), so this reads the same: the first
        ;; layer whose own mapping, or the leaf's beneath it, names a
        ;; type.
        own-type (mapping-scale-type (get-in leaf [:mapping axis]))
        scale-type (or (some (fn [layer]
                               (or (mapping-scale-type (get-in layer [:mapping axis]))
                                   own-type))
                             (:layers leaf))
                       own-type
                       :linear)
        ds (:data leaf)
        type-temporal (if (counted-key? col)
                        ;; A count or a density is a number.
                        [:numerical false]
                        (when (and ds col)
                          (try
                            (let [;; A column a series reads is not in
                                  ;; the pivoted data; its values are in
                                  ;; the value column the pivot wrote.
                                  {:keys [from columns]} (get-in leaf [:plotje/series-columns axis])
                                  drawn (if (some #{col} columns) from col)
                                  ;; The type written beside the axis, as
                                  ;; the plan reads it: on the first layer
                                  ;; drawing this column, with the leaf's
                                  ;; mapping beneath it.
                                  m (or (some (fn [layer]
                                                (let [m (merge (:mapping leaf) (:mapping layer))]
                                                  (when (= col (mapping-source (get m axis))) m)))
                                              (:layers leaf))
                                        (:mapping leaf))
                                  t (resolve/column-type ds (assoc m axis drawn) axis)]
                              ;; A temporal axis holds numbers, so the
                              ;; flag names it (`describe-share-conflict`).
                              [(if (= :temporal t) :numerical t) (= :temporal t)])
                            (catch Throwable _ nil))))]
    {:coord coord :scale-type scale-type :type-temporal type-temporal}))

(defn- describe-share-conflict
  "Build a human-readable list of differing fields across a set of
   share-keys, for use in the error message."
  [keys-set]
  (let [fields [[:coord "coordinate system" name]
                [:scale-type "scale type" name]
                ;; `[type temporal?]`: a temporal column is typed
                ;; numerical, so the flag names it.
                [:type-temporal "Plotje column type"
                 (fn [[t temporal?]] (cond temporal? "temporal"
                                           t (name t)
                                           :else "unknown"))]]]
    (->> fields
         (keep (fn [[field label describe]]
                 (let [vs (distinct (map field keys-set))]
                   (when (next vs)
                     (str label ": " (str/join " and " (map describe vs)))))))
         (str/join "; "))))

(defn- share-buckets
  "The cells that share `axis` under `how`, as a seq of
   `{:cols [...] :pairs [[col leaf] ...]}` -- one entry per set of
   keys that go together (`share-groups`), each key in no group on its
   own. A key is a column, or the `counted-key` of a count or density
   axis. Read by the checks below and by `shared-axis-groups`, so they
   agree about which cells share."
  [subtree axis how]
  (let [by-col (dissoc (share-key-buckets subtree axis) nil)
        groups (share-groups how (keys by-col))
        grouped (reduce (fn [groups link]
                          (let [{hit true miss false} (group-by #(boolean (some link %)) groups)]
                            (conj (vec miss) (reduce into link hit))))
                        (mapv hash-set (keys by-col))
                        groups)]
    (for [group grouped
          :let [cols (filterv group (keys by-col))]
          :when (seq cols)]
      {:cols cols
       :pairs (for [col cols
                    leaf (get by-col col)]
                [col leaf])})))

(defn- describe-share-key
  [k]
  (if (counted-key? k)
    (str "the " (name (::computes k)) " of " (pr-str (::of k)))
    (pr-str k)))

(defn- describe-share-cols
  [cols]
  (if (next cols)
    (str "columns " (str/join ", " (map describe-share-key cols)) " have")
    (str "column " (describe-share-key (first cols)) " has")))

(defn- validate-share-bucket-compatibility!
  "For each set of cells sharing an axis under `spec`, refuse when the
   cells disagree about coord / scale-type / inferred type. Throws an
   ex-info naming the conflict."
  [subtree spec]
  (doseq [[axis how] spec
          {:keys [cols pairs]} (share-buckets subtree axis how)
          :let [keys-set (set (map (fn [[col leaf]] (leaf-share-key leaf axis col)) pairs))]
          :when (> (count keys-set) 1)]
    (throw (ex-info
            (str ":share-scales cannot share " axis " between these cells: "
                 (describe-share-cols cols)
                 " no one axis to be drawn on. The cells differ in "
                 (describe-share-conflict keys-set)
                 ". Cells sharing an axis must agree on the coordinate"
                 " system, the Plotje column type (numerical, categorical or"
                 " temporal) and the scale type (linear or log). Leave "
                 axis " out of :share-scales, or name only the columns"
                 " that go together.")
            {:caller "share-scales"
             :axis axis
             :column (first cols)
             :columns cols
             :share-keys keys-set}))))

(defn- warn-share-scales-overrides-free!
  "Warn when faceted sub-poses write a `:share-scales` of their own that
   leaves out an axis the composite shares. The composite's share wins:
   the shared extent is stamped on the sub-pose, and its panels draw it.
   One message per axis, however many sub-poses it is true of."
  [subtree spec]
  (doseq [axis (keys spec)
          :let [owns (keep (fn [leaf]
                             (let [own (get-in leaf [:opts :share-scales])]
                               (when (and (some? own)
                                          (not (contains? (defaults/share-scales-axes own) axis)))
                                 own)))
                           subtree)]
          :when (seq owns)]
    (println (str "Warning: a composite's :share-scales shares " axis
                  ", and " (if (next owns)
                             (str (count owns) " poses inside it write")
                             "a pose inside it writes")
                  " a :share-scales that leaves " axis " out ("
                  (str/join ", " (distinct (map pr-str owns)))
                  "). The composite's share wins, and the panels of "
                  (if (next owns) "those poses" "that pose")
                  " share " axis ". Drop one of the two to remove the"
                  " conflict."))))

(declare share-buckets)

(defn- warn-share-scales-without-effect!
  "Warn where `:share-scales` names an axis and no two cells share it:
   `:same-column` on an axis where every cell draws a column of its own,
   or a group of which fewer than two columns are drawn. The picture is
   the one drawn without the option, so without this the option reads as
   ignored. Names the group that would share the columns."
  [subtree spec]
  (doseq [[axis how] spec
          :let [buckets (remove (comp empty? :pairs) (share-buckets subtree axis how))
                drawn-keys (vec (mapcat :cols buckets))
                ;; A group names columns; a count is named by the
                ;; column counted.
                drawn (vec (distinct (map #(if (counted-key? %) (::of %) %) drawn-keys)))
                drawn-text (str/join ", " (map describe-share-key drawn-keys))]
          ;; Only where every column is drawn by one cell. A column two
          ;; cells draw, one of them as a count -- the diagonal of a
          ;; two-by-two matrix -- shares nothing either, but the option
          ;; there is the matrix's own, and right for any larger one.
          ;;
          ;; Nor where a column drawn here is drawn on the other axis by
          ;; another cell: a marginal on the right draws the panel's
          ;; `:y` column along its own `:x` under a flip, and the two
          ;; agree by each taking that column's extent. A count is
          ;; left out of that test: the column it counts is always on
          ;; the other axis, the bars' own.
          :let [other (set (keys (dissoc (axis-buckets subtree (if (= axis :x) :y :x)) nil)))
                drawn-columns (remove counted-key? drawn-keys)]
          :when (and (< 1 (count buckets))
                     (not-any? #(next (:pairs %)) buckets)
                     (every? #(= 1 (count %))
                             (vals (dissoc (axis-buckets subtree axis) nil)))
                     (not-any? other drawn-columns))
          ;; A group of these columns, or `:all`, is suggested only
          ;; where it would be accepted: the cells are checked as
          ;; `validate-share-bucket-compatibility!` would check them
          ;; under that group.
          :let [share-keys (set (for [{:keys [pairs]} buckets
                                      [col leaf] pairs]
                                  (leaf-share-key leaf axis col)))
                cannot (when (next share-keys)
                         (str " The cells cannot share " axis " as a group either:"
                              " they differ in " (describe-share-conflict share-keys)
                              ". Leave " axis " out of :share-scales."))]]
    (println
     (str "Warning: :share-scales shares " axis
          (if (sequential? how)
            (str " between the columns of " (pr-str how)
                 ", and the cells draw " drawn-text
                 " there, each in one cell, so no two cells share " axis "."
                 (or cannot
                     (str " Name the columns the cells draw, as in {"
                          axis " " (pr-str [drawn]) "}.")))
            (str " among the cells drawing the same column, and the cells"
                 " draw " drawn-text
                 " there, each in one cell, so no two cells share " axis "."
                 (or cannot
                     (str " To share " axis " between columns that measure one"
                          " quantity, name them as a group: {:share-scales {"
                          axis " " (pr-str [drawn]) "}}; {" axis
                          " :all} shares it between every cell."))))))))

(declare share-axes share-spec)

(defn- declared-split?
  "True of a composite whose cells are the parts of one declared split:
   the composite carries the data and no cell brings data of its own,
   so every cell draws a part of the same dataset -- a column, a
   mapping, or a `:where` subset. Cells that each carry their own data were
   handed over as separate plots. Provisional (Rule 1, PR #61 agenda);
   a grouped dataset is the case this does not yet read."
  [pose]
  (and (seq (:poses pose))
       (some? (:data pose))
       (every? #(or (nil? (:data %)) (:plotje/part-of-parent-data %))
               (:poses pose))))

(defn shared-axis-groups
  "Which cells of a pose tree share an axis with which, as
   `{path {axis {:group id :order [category ...]}}}` for every leaf in
   a group of two or more. `axis` there is the leaf's own -- the axis
   of its mapping -- while `:share-scales` names the axis as drawn
   (`data-axis`).

   Each composite with a `:share-scales` -- written in `(:opts pose)` or
   at the top of a hand-built composite, or inferred where its cells are
   the parts of one declared split (`share-spec`) -- links the cells of
   each of its buckets (`share-buckets`). Links chain: a cell whose
   layers draw `:a` and `:b` on one panel is in both columns' buckets,
   and a cell linked by an outer composite and by an inner one joins
   the two sets, so sharing is one relation over the whole tree and
   every cell of a group ends on the same domain.

   A flipped cell and an upright one drawing a column along the same
   direction of the page are in one bucket: a marginal on the right
   names the panel's `:y` column on its own `:x` under a flip, and
   follows whatever the panel's layers draw there.

   `:order` is given where every cell of a group reads the dataset of
   the composite that links it, whole or in part, and the columns the
   group draws hold categories: it lists them in the order of that
   dataset's rows, which is the order a shared categorical axis then
   takes (`plan/order-categories`), as the same plot unsplit does.

   The checks and warnings about a `:share-scales` are raised here."
  [root]
  (let [links (atom [])
        walk (fn walk [pose path inherited-mapping inherited-data]
               (when (seq (:poses pose))
                 (let [data (or (:data pose) inherited-data)
                       mapping (merge-mappings inherited-mapping (:mapping pose))]
                   (when-let [spec (not-empty (share-spec pose))]
                     (let [subtree (resolve-tree pose
                                                 {:mapping inherited-mapping
                                                  :data inherited-data}
                                                 path)
                           _ (validate-share-bucket-compatibility! subtree spec)
                           _ (warn-share-scales-overrides-free! subtree spec)
                           _ (warn-share-scales-without-effect! subtree spec)
                           buckets (into {} (for [[axis how] spec]
                                              [axis (vec (share-buckets subtree axis how))]))
                           one-dataset? (fn [pairs]
                                          (and (some? data)
                                               (every? (fn [[_ leaf]]
                                                         (or (identical? data (:data leaf))
                                                             (:plotje/part-of-parent-data leaf)))
                                                       pairs)))]
                       (doseq [[axis bs] buckets
                               {:keys [cols pairs]} bs
                               :when (seq pairs)]
                         (swap! links conj
                                {:nodes (set (map (fn [[_ leaf]] [(:path leaf) (data-axis leaf axis)]) pairs))
                                 :cols (vec (remove counted-key? cols))
                                 :data (when (one-dataset? pairs) data)
                                 ;; Whether the cells read the axis as
                                 ;; categories, asked as the check of the
                                 ;; cells' agreement asks it, so a type
                                 ;; written on a cell is read here too.
                                 :categorical? (boolean
                                                (some (fn [[col leaf]]
                                                        (= :categorical
                                                           (first (:type-temporal (leaf-share-key leaf axis col)))))
                                                      pairs))}))))
                   (doseq [[i child] (map-indexed vector (:poses pose))]
                     (walk child (conj path i) mapping data)))))
        _ (walk root [] {} nil)
        merge-links (fn [a b]
                      {:nodes (into (:nodes a) (:nodes b))
                       :cols (vec (distinct (concat (:cols a) (:cols b))))
                       ;; One dataset for the whole group, or none.
                       :data (when (and (:data a) (identical? (:data a) (:data b)))
                               (:data a))
                       :categorical? (or (:categorical? a) (:categorical? b))})
        ;; The categories of the group's columns in the order of the
        ;; rows, where the cells read the columns as categories.
        order-of (memoize
                  (fn [data cols categorical?]
                    (when categorical?
                      (when-let [vs (data-category-order data cols)]
                        ;; As the axis lists them: display labels
                        ;; (`stat/format-category-column`), so a
                        ;; keyword category is found by its label.
                        (vec (distinct (map defaults/fmt-category-label vs)))))))
        groups (reduce (fn [groups link]
                         (let [{hit true miss false}
                               (group-by #(boolean (some (:nodes link) (:nodes %))) groups)]
                           (conj (vec miss) (reduce merge-links link hit))))
                       []
                       (deref links))]
    (reduce (fn [m [id {:keys [nodes cols data categorical?]}]]
              (if (next nodes)
                (reduce (fn [m [path axis]]
                          (assoc-in m [path axis]
                                    (cond-> {:group id}
                                      (seq (order-of data cols categorical?))
                                      (assoc :order (order-of data cols categorical?)))))
                        m nodes)
                m))
            {}
            (map-indexed vector groups))))

;; ---- Leaf-to-draft ----
;;
;; The draft emitter. Consumes one resolved leaf and produces a draft
;; vector -- the same shape plan/draft->plan accepts.

(defn- coerce-dataset
  "Coerce raw data to a Tablecloth dataset. Returns nil for nil."
  [d]
  (when d
    (if (tc/dataset? d) d (tc/dataset d))))

(defn coerce-data-in-tree
  "A pose with the `:data` of every pose in it a dataset. `pj/pose`
   coerces the data it is given; a pose written as a map may hold a
   plain map or rows, and the sharing of axes reads columns from
   `:data` as a dataset -- on a plain map it found no column, and cells
   asked to share an axis kept their own, with no message."
  [pose]
  (cond-> pose
    (and (some? (:data pose)) (not (tc/dataset? (:data pose))))
    (update :data coerce-dataset)

    (seq (:poses pose))
    (update :poses #(mapv coerce-data-in-tree %))))

(defn- resolve-layer-type-info
  "Look up layer-type info from a layer's :layer-type key.
   Keyword -> registry lookup (throws on unknown). Map -> pass through.
   :infer -> sentinel.

   A layer type's `:defaults` come along as ordinary layer settings, which
   is how two layer types sharing one mark differ -- `:label` is `:text`
   with `{:box true}`. The caller's own options are merged over this map
   (see the resolved layer below), so an explicit `{:box false}` wins."
  [layer-type-key]
  (cond
    (= :infer layer-type-key)
    {:mark :infer}

    (keyword? layer-type-key)
    (let [m (layer-type/lookup layer-type-key)]
      (if m
        (-> (select-keys m [:mark :stat :position :x-only])
            (merge (:defaults m))
            (assoc :layer-type layer-type-key))
        (let [registered (sort (keys (layer-type/registered)))]
          (throw (ex-info (str "Unknown layer type: " layer-type-key
                               ". Use pj/lay-* with a registered layer type, or "
                               "(pj/layer-type-lookup ...) to inspect. Registered layer types: "
                               (vec registered))
                          {:layer-type layer-type-key :registered registered})))))

    :else
    layer-type-key))

(defn- mapping-origin
  "Return :layer, :layer-type, or :pose to indicate where the
   effective value of `k` in the resolved mapping originated.

   Not to be confused with `mapping-source`, which answers what a
   mapping names rather than where it was written."
  [k layer-mapping layer-type-info]
  (cond
    (contains? layer-mapping k)   :layer
    (contains? layer-type-info k) :layer-type
    :else                          :pose))

(def ^:private drawn-value-nouns
  "What a written value on each aesthetic is, in one word. Only the
   aesthetics that accept one appear -- the registry's `:value?` is
   what says so, and naming a reading an aesthetic does not have would
   send the reader after a fix that is not there."
  {:color "a color"
   :shape "a symbol"
   :size  "a radius"
   :alpha "an opacity"
   :text  "a label"
   :tooltip "hover text"})

(defn- drawn-value-description
  "What each aesthetic accepts as a written value, spelled out. Stated
   once, for the two messages that have to name it: the value that
   names no column, and the value the writer marked `:value` out loud."
  [k]
  (case k
    :color "a color is a CSS name, or a hex string written with its #"
    :shape (str "one layer's shape is one of "
                (str/join ", " (map pr-str (defaults/drawable-shapes))))
    :size  "a fixed size is a positive number"
    :alpha "a fixed alpha is a number within 0 and 1"
    :text  "a label is a string"
    :tooltip "hover text is a string, or a hiccup vector for markup"
    nil))

(defn- also-not-drawable-sentence
  "Extra guidance when the failing value was plausibly meant as
   something to draw rather than a column, naming what the aesthetic
   would have accepted.

   Not offered for a keyword on `:color`. Every aesthetic reads a
   keyword as a column name, and a keyword that names a color is drawn
   rather than reaching here -- so a keyword at this point is a
   mistyped column name, and the column message is the whole of the
   answer. A string is the case worth catching: it is how a hex code
   missing its `#` arrives."
  [k col]
  (when (and (:value? (defaults/aesthetic-registry k))
             (or (not= :color k) (string? col)))
    (when-let [noun (drawn-value-nouns k)]
      (str " It is not " noun " either -- " (drawn-value-description k) "."))))

(defn- not-drawable-message
  "The message for a value the writer marked `:value` out loud that the
   aesthetic cannot draw.

   It names no columns on purpose. `{:value :sp}` says the value is not
   a column reference, so listing the columns available answers a
   question the writer has already declined to ask -- and reads as a
   contradiction when the dataset does carry a column of that name."
  [k col]
  (str k " " (pr-str {:value col}) " is not "
       (or (drawn-value-nouns k) (str "one " k " can draw"))
       (when-let [d (drawn-value-description k)] (str " -- " d))
       "."))

(defn- column-not-found-message
  "Build a focused error message for a missing column reference.
   When the layer carries its own :data and the failing key is `:x` or
   `:y`, say that the layer's data lacks the column and that the layer
   call is where to name one it holds.

   `explicit-column?` marks a reference the writer wrote as
   `{:column ...}`. The drawn-value sentence is dropped there: they
   have said which reading they meant, so the other one is not the
   answer."
  [k col col-names {:keys [layer-type-key layer-own-data? source explicit-column?]}]
  (let [layer-name (if (keyword? layer-type-key) (name layer-type-key) "*")]
    (case (when (and layer-own-data? (#{:x :y} k) (not explicit-column?)) :panel-column)
      ;; The layer reads this column from the pose's mapping, or from
      ;; the panel's columns where the pose names none
      ;; (`read-panel-columns` has then written it into the layer), or
      ;; names it itself. Each way it is a column the layer's own data
      ;; has to hold.
      :panel-column
      (str "pj/lay-" layer-name " " k " " (pr-str col)
           (if (= :pose source)
             ", inherited from the pose's mapping,"
             ", the panel's column or the layer's own,")
           " names a column absent from this layer's :data. Available columns: "
           (vec (sort-by str col-names))
           ". Set " k " on the layer call to a column that exists in"
           " :data.")
      ;; Default: simple "not found" with the available columns
      (str "Column " col " (from " k ") not found in dataset."
           " Available: " (sort-by str col-names)
           (when-not explicit-column?
             (also-not-drawable-sentence k col))
           ;; A slot that places a mark reads a bare name as a column,
           ;; strictly, so a category or a place is written as a value.
           (when (and (not explicit-column?) (#{:x :y :x-end :y-end} k))
             (str " To place the mark at " (pr-str col) " itself rather than"
                  " read a column, write {" k " {:value " (pr-str col) "}}."))))))

(def ^:private column-only-accepts
  "What to tell the user each column-only aesthetic takes. The set
   itself comes from `defaults/aesthetic-registry` -- these are the
   aesthetics whose entry has a `:column?` and no `:value?`.

   A value on one of them used to pass every check in silence and then
   do nothing, because `resolve/resolve-aesthetics` classifies
   `:color`, `:size`, `:alpha` and `:text` only. `{:shape 4}` drew
   default circles and `{:group 4}` drew nothing at all -- the layer
   resolved to zero groups, so a plot came back with a layer missing
   and no word about it.

   `:shape` has since gained that reading, which is what took it off
   this list. `:fill` is to gain one: its registry entry already
   carries the `:by-source` scale default, and flipping `:value?` is
   what would turn this error into that reading -- **necessary and not
   sufficient.** The tile extractor derives its color through a
   gradient and has no branch for a value that already is one, which is
   why `:drawn-column?` is false there too, so flipping the flag alone
   would put back the silent nothing this gate was added to remove.
   `dev-notes/backlog.md` lists what else the path needs. `:group`
   keeps it -- it splits the data and draws nothing of its own, so
   there is nothing a value could mean."
  {:group "one column, or a vector of columns"})

(defn- column-only-accepts-str [k]
  (get column-only-accepts k "one column"))

(defn- validate-column-only-aesthetics
  "Throw when an aesthetic that reads a column and nothing else --
   `:fill` or `:group`, which is `defaults/column-only-aesthetics`,
   derived from the registry's `:column?` and `:value?` -- carries a
   value that names no column."
  [resolved d]
  (when d
    (doseq [k defaults/column-only-aesthetics
            :let [v (get resolved k)]
            :when (some? v)]
      (when-not (or (resolve/column-ref? v)
                    (and (= k :group)
                         (sequential? v)
                         (every? resolve/column-ref? v)))
        (throw (ex-info (str k " takes " (column-only-accepts-str k)
                             ", but got " (pr-str v)
                             ". A column reference is a keyword or a string"
                             " naming a column of the layer's data;"
                             " " k " has no reading for a value.")
                        {:option k :value v}))))))

(def ^:private channel-type-key
  "The `-type` override that goes with an aesthetic, where there is
   one. Not in the registry, because two of the three name an axis
   rather than an aesthetic's own reading."
  {:color :color-type :x :x-type :y :y-type})

(def ^:private scale-reading-keys
  "The scale spec keys that say how a value is read through the scale,
   as opposed to how the result is worded. A `:scale false` contradicts
   these -- the aesthetic passes through no scale for them to
   configure. It does not contradict an axis title or its tick text,
   which are drawn either way."
  #{:range :values :by :from-zero :midpoint})

(defn- validate-unscaled-channel-options
  "Throw when a channel told not to scale also carries an option that
   configures the scale it has just left.

   `{:color {:column :hex :scale false} :color-type :categorical}` and
   `(pj/scale pose :color {:domain [...]})` both rendered identically
   to the option being absent: a column drawn as it stands passes
   through no scale, so there is nothing for either to configure. That
   follows from the convention rather than contradicting it -- but a
   silently ignored option is the defect this release exists to
   remove, and the writer has asked for two things that cannot both
   hold. `:scale true` is the one word that makes both take effect.

   The scale itself is no longer among the options: a `:scale false`
   written below a scale replaces it, which is the ordinary rule for a
   setting written in a narrower scope. What is left here are the
   settings that do not accumulate -- the column-type overrides, and
   the plot options that are the outer scope of a scale setting, such
   as `:color-range`."
  [resolved opts]
  (doseq [[k {:keys [scale-key]}] defaults/aesthetic-registry
          :when (and scale-key (false? (get-in resolved [:__scale k])))
          :let [type-key (channel-type-key k)
                named (cond-> (vec (for [sk (sort (get defaults/channel-scale-options k #{}))
                                         :when (contains? scale-reading-keys sk)
                                         :let [option (defaults/scale-option-key k sk)]
                                         :when (contains? opts option)]
                                     (str option)))
                        (and type-key (get resolved type-key))
                        (conj (str type-key " " (pr-str (get resolved type-key)))))]
          :when (seq named)]
    (let [one? (= 1 (count named))]
      (throw (ex-info (str k " was given :scale false, so it passes through no"
                           " scale, and " (str/join " and " named)
                           (if one? " configures" " configure")
                           " the scale it just left -- nothing reads "
                           (if one? "it" "them") ". Drop the :scale false to"
                           " configure the scale, write :scale true to do both,"
                           " or drop " (if one? "the option" "the options")
                           " to draw the column as it stands.")
                      {:key k :options named})))))

(defn- drawn-at-this-gate?
  "Whether a value naming no column is one this gate should let past:
   the aesthetic accepts a written value at all, and the value is one
   it can draw -- ask the layer's data, then ask what the aesthetic can
   draw.

   **Both questions.** `drawn-value-schemas` states the grammar for
   every aesthetic that has one, including the ones not accepting a
   written value yet, so it answers what a value *would* mean and not
   whether it is allowed. That permission is the registry's `:value?`,
   and consulting the grammar without it let `{:fill \"red\"}` past:
   `:fill` has a `Color` grammar and `:value? false`, so the tile drew
   the default blue in silence, where `main` reported the column it
   could not find. A value that happens to name a color was the only
   one affected, which is why nothing noticed.

   `:text` needs no exception here even though its written value is a
   label rather than a column. `resolve-positional-values` runs first
   and has already turned that string into a constant column, so what
   reaches this gate is an ordinary column reference."
  [k col]
  (and (:value? (defaults/aesthetic-registry k))
       (aes/drawable? k col)))

(defn- validate-columns
  "Validate that every aesthetic column reference in the resolved
   mapping names a real column in the dataset. Rejects heterogeneous
   object columns (mixed numbers/strings/keywords). Matching is
   strict: a keyword reference does not match a string column name
   and vice versa. The optional `ctx` map carries source-of-mapping
   information so the error can name whether the failing reference
   came from the pose or from the layer, and the columns of the data
   as given (`:available`), which the error lists.

   The data decides which values are column references, for every
   aesthetic alike. What used to stand here was a type test plus a
   carve-out -- `column-ref?` was keyword-or-string, and `:color`
   strings were exempted so that literal colors survived. That exempted
   `\"notacolor\"` too, deferring it to a render-time `Unknown color`,
   and it exempted nothing on the other aesthetics, so `:color :red`
   was reported as a missing column. Asking what the aesthetic can draw
   answers both: a value that names no column and cannot be drawn is
   the mistake, whatever its type.

   Two kinds of value are policed. One that could plausibly be a column
   name -- a keyword or a string -- and one written for an aesthetic
   that accepts written values, whatever its type: `{:shape 4}` names
   no column and is no symbol either, and saying so beats drawing a
   default circle in silence. A value on an aesthetic that takes none
   is `validate-column-only-aesthetics`'s business, and it names what
   that aesthetic takes, which is the more useful message of the two.

   Honoring `{:column ...}` is not the same as believing it. The
   writer's choice settles which of the two readings applies; whether
   the column is there is still asked, and asked here."
  ([resolved d] (validate-columns resolved d nil))
  ([resolved d ctx]
   (when d
     ;; Without the identity Plotje attached (`impl/rowid`): it is not a
     ;; column the writer wrote, so it neither resolves a mapping nor
     ;; appears in the list of what they could have written instead.
     (let [col-names (rowid/visible-names d)
           col-lookup #(get d %)
           {:keys [layer-mapping layer-type-info layer-type-key layer-own-data? available]} ctx
           ;; The columns a message lists are those of the data as
           ;; given (`:available`), not `d`: a value written for an
           ;; aesthetic has been made a column of `d` by then
           ;; (`resolve-positional-values`), under the aesthetic's
           ;; name, and it is no column the writer could name.
           listed (or available col-names)
           not-found! (fn [k col explicit-column?]
                        (let [source (mapping-origin k (or layer-mapping {}) (or layer-type-info {}))]
                          (throw (ex-info
                                  (column-not-found-message
                                   k col listed
                                   {:layer-type-key layer-type-key
                                    :layer-own-data? layer-own-data?
                                    :source source
                                    :explicit-column? explicit-column?})
                                  {:key k :column col :available (sort-by str listed)
                                   :source source}))))]
       (doseq [k defaults/column-keys
               :let [col (get resolved k)
                     said (get-in resolved [:__source k])]
               :when (and col
                          (not (sequential? col))
                          (or (resolve/column-ref? col)
                              (:value? (defaults/aesthetic-registry k))))]
         (if (= :column (aes/source col col-names said))
           (do
             ;; A written `{:column :typo}` reaches here as a column
             ;; reference whatever the data holds, because that is what
             ;; the writer said it was. Unchecked it is dropped without
             ;; a word: a mistyped `:color` drew the default grey and a
             ;; mistyped `:group` resolved to zero groups, so the layer
             ;; left the plot and nothing said why.
             (when-not (contains? col-names col)
               (not-found! k col true))
             ;; Whether a column of this aesthetic can be drawn at all.
             ;; `:scale-default` says what the reading would mean and
             ;; `:drawn-column?` says whether it is written; asking
             ;; only the first let `{:shape {:column c :scale false}}`
             ;; through to `collect-shapes`, which assigned symbols by
             ;; category order regardless -- so a column holding
             ;; `:cross` drew a circle, under a legend labelling that
             ;; circle "cross".
             (when (and (false? (get-in resolved [:__scale k]))
                        (not (:drawn-column? (defaults/aesthetic-registry k))))
               (throw (ex-info (str k " " (pr-str col) " was given :scale false,"
                                    " and a " k " column drawn as it stands is"
                                    " not a reading Plotje has yet -- it would"
                                    " be ignored, and the column read through "
                                    k "'s scale as though the :scale were absent."
                                    " Drop the :scale to ask for that in so many"
                                    " words.")
                               {:key k :column col})))
             ;; What a column told not to scale has to hold, which
             ;; differs by what the aesthetic draws.
             (when (false? (get-in resolved [:__scale k]))
               (case (:scale-default (defaults/aesthetic-registry k))
                 ;; An axis measures in drawing units from the panel
                 ;; background's top left, so the column holds numbers.
                 ;; Unchecked it reached the renderer and died on
                 ;; `String cannot be cast to Number`, which is the
                 ;; error this work replaced for `:size` and `:alpha`.
                 :always
                 (let [ctype (resolve/column-type d resolved k)]
                   (when-not (= :numerical ctype)
                     (throw (ex-info (str k " " (pr-str col) " was given :scale false,"
                                          " so its values are drawing units measured"
                                          " from the top left of the panel background,"
                                          " but " (pr-str col) " "
                                          ;; A column with no values has the
                                          ;; dtype of missing values, not a type
                                          ;; of its own (`resolve/column-phrase`).
                                          (if (resolve/no-values? d col)
                                            (resolve/column-phrase d col)
                                            (str "is " (name ctype)))
                                          ". Drop the :scale to place the column"
                                          " through the axis instead.")
                                     {:key k :column col :column-type ctype}))))

                 ;; The values are drawn as they stand, so they have to
                 ;; be values the aesthetic can draw. On `:color`,
                 ;; `hex->rgba` reads a bare `a` as `#aaaaaa`, so a
                 ;; category column came out in near-identical greys
                 ;; with nothing said. On `:size`, a column holding a
                 ;; negative simply did not draw that mark -- the plan
                 ;; counted it, `svg-summary` counted it, and the
                 ;; picture was two points short. The written forms
                 ;; `{:size -4}` and `{:size {:value -4}}` were refused
                 ;; all along, so only the column skipped the
                 ;; constraint.
                 :by-source
                 (when-let [bad (->> (col-lookup col)
                                     (remove nil?)
                                     (remove #(aes/drawable? k %))
                                     seq)]
                   (throw (ex-info (str k " " (pr-str col) " was given :scale false,"
                                        " so its values are drawn as they stand,"
                                        " but " (pr-str (first bad)) " is not one "
                                        k " can draw."
                                        (also-not-drawable-sentence k (first bad))
                                        " Drop the :scale to let the column be"
                                        " read through " k "'s scale instead.")
                                   {:key k :column col :value (first bad)})))

                 nil)))

           (when-not (drawn-at-this-gate? k col)
             (cond
               ;; The writer wrote `:value` out loud on an aesthetic
               ;; that has no reading for one. Neither the missing
               ;; column nor the vocabulary is the answer -- what it
               ;; takes is.
               (and (= :value said)
                    (not (:value? (defaults/aesthetic-registry k))))
               (throw (ex-info (str k " " (pr-str {:value col}) " writes a value, and "
                                    k " takes " (column-only-accepts-str k)
                                    " -- it has no reading for a value.")
                               {:option k :value col}))

               (= :value said)
               (throw (ex-info (not-drawable-message k col)
                               {:key k :value col}))

               :else (not-found! k col false)))))))))

(def explicit-mapping-keys
  "The keys an explicit mapping map may carry: one source, and
   optionally the scale to read it through."
  (conj source-keys :scale))

(defn explicit-mapping?
  "True of a mapping value written in the explicit form -- a map naming
   its source, as `{:column :species}` or `{:value \"red\" :scale true}`,
   or naming only a scale, as `pj/scale` writes.

   A map is unambiguous here because no aesthetic takes one as a value:
   a color is a string or a keyword, a size is a number, a shape is a
   symbol from a fixed list."
  [v]
  (and (map? v)
       (boolean (some #(contains? v %) (conj source-keys :scale)))))

(defn scale-only-mapping?
  "True of a mapping value that names a scale and no source -- what
   `pj/scale` writes for an aesthetic this pose does not map. It says
   how to read whatever source is named elsewhere, and where none is,
   nothing is drawn and the scale is inert."
  [v]
  (and (map? v)
       (contains? v :scale)
       (not-any? #(contains? v %) source-keys)))

(defn check-panel-domain!
  "Throw unless `spec`, the `:scale` of a panel aesthetic, is a map
   holding a `:domain` of categories and nothing else.

   `:col` and `:row` draw nothing through a scale, so they take no scale
   type, range or breaks. What they share with a categorical axis and a
   categorical legend is an order of categories, and the `:domain` that
   orders those two orders the panels: the listed categories first, the
   others after, in the order of the data. Called from the mapping check
   and from `pj/scale`, so the two refuse the same things."
  [k v spec]
  (when-not (and (map? spec)
                 (= #{:domain} (set (keys spec)))
                 (sequential? (:domain spec))
                 (seq (:domain spec)))
    (throw (ex-info (str k " " (pr-str v) " sets :scale to " (pr-str spec)
                         ". " k " sends each category to a panel and draws"
                         " nothing through a scale, so the one setting it"
                         " takes is the order of the panels: {:domain [..]},"
                         " listing the categories in the order to draw them.")
                    {:key k :value v :scale spec}))))

(defn panel-domain
  "The `:domain` specified for a panel aesthetic in a mapping value, or
   nil where none is."
  [v]
  (when (map? v)
    (let [s (:scale v)]
      (when (map? s) (not-empty (:domain s))))))

(defn check-panel-domain-key!
  "Throw where a `:domain` is specified for a panel aesthetic that
   reads several columns as a compound key. A `:domain` lists the
   categories of one column, and a compound key has a panel for each
   combination of values the data holds, so the list has nothing to be
   matched against. Called where the two are written together
   (`check-panel-mapping!`) and where the panels are made
   (`panel-order`), since a `pj/scale` on an outer pose meets the
   facet of an inner one only there."
  [k col domain]
  (when (and domain (sequential? col) (next col))
    (throw (ex-info (str k " facets by the compound key " (pr-str (vec col))
                         " and has a :domain, " (pr-str (vec domain)) ". A :domain"
                         " orders the categories of one column, and a compound"
                         " key draws a panel for each combination of values the"
                         " data holds. Facet by one column to order its panels"
                         " with a :domain, or order the rows of the data: the"
                         " panels of a compound key follow them.")
                    {:key k :columns (vec col) :domain (vec domain)}))))

(defn check-panel-mapping!
  "Throw where `v`, a mapping value written for the panel aesthetic `k`
   in full, cannot be read: a `:scale` that is not a `:domain` alone
   (`check-panel-domain!`), or a `:domain` beside a compound key
   (`check-panel-domain-key!`). Called from the mapping check, from
   `pj/facet` and from `pj/scale`, so the three refuse the same
   things."
  [k v]
  (when (and (map? v) (contains? v :scale))
    (check-panel-domain! k v (:scale v))
    (check-panel-domain-key! k (mapping-source v) (panel-domain v))))

(defn- has-missing?
  "Whether a facet value -- one column's value, or the tuple of several
   columns' values -- holds a missing value."
  [v]
  (if (sequential? v) (boolean (some nil? v)) (nil? v)))

(defn- panel-order
  "The categories of a facet in the order its panels are drawn: the
   order of the data, or, where a `:domain` is specified, the listed
   ones first and the others after (`scale/order-by-domain`, which
   orders a categorical axis and a categorical legend). `observed` are
   the categories in the order of the data; `key-fn` gives the category
   of an item, for the tuples `facet-variants` holds. `col` is what the
   aesthetic `k` names. One function for the panels of a facet kept in
   the mapping (`facet-variants`), for a category part of a facet over
   columns (`facet-part-items`) and for the listed pose a facet means
   (`expand-variation`)."
  [k col key-fn observed domain]
  (check-panel-domain-key! k col domain)
  (let [ordered (if domain
                  (do (scale/warn-category-domain-mismatch! k (map key-fn (remove has-missing? observed)) domain)
                      (scale/order-by-domain key-fn observed domain))
                  (vec observed))
        ;; The panel of rows whose value is missing comes last, as
        ;; ggplot2 draws it; within each part the order above holds.
        {missing true present false} (group-by (comp boolean has-missing?) ordered)]
    (into (vec present) missing)))

(defn check-explicit-mapping!
  "Throw when an explicit mapping is malformed. Nothing here reads the
   layer's data, which is what lets `api` run it at the `pj/pose` or
   `lay-*` call rather than at `pj/draft`: a mistyped key inside the
   map is a mistake about the form, and the form is fully visible
   where it is written. The checks that need the data -- whether the
   column is there, whether the value is one the aesthetic can draw --
   stay in `validate-columns`.

   Called both from the call site and from
   `normalize-explicit-mapping`, so a pose built by hand and threaded
   straight to `pj/draft` is held to the same rules."
  [k v]
  (let [unknown (remove explicit-mapping-keys (keys v))]
    (when (seq unknown)
      (throw (ex-info (str k " " (pr-str v) " has unexpected key(s): "
                           (vec unknown) ". An explicit mapping names"
                           " its source with :column or :value, and may"
                           " add :scale.")
                      {:key k :value v :unknown (vec unknown)})))
    (let [named (filterv #(contains? v %) [:column :value :from])]
      (when (> (count named) 1)
        (throw (ex-info (str k " " (pr-str v) " names " (count named)
                             " sources: " named ". It is one of them:"
                             " :column reads the value from the layer's"
                             " data, :value is the value itself, and :from"
                             " lets the data decide between the two.")
                        {:key k :value v :named named}))))
    ;; This is the "reported where the mapping is built" that
    ;; `impl.aesthetics/scaled?` defers to. An aesthetic with no scale
    ;; cannot be taken off one, and silently dropping the key would
    ;; leave a writer believing they had changed something.
    ;;
    ;; Two aesthetics have none, for different reasons, and both are
    ;; refused here: `nil` is `:group`, which draws nothing of its own,
    ;; and `:never` is `:text`, which draws a label as it stands. Only
    ;; `:group` was refused at first, so `{:text {:value "hi" :scale
    ;; true}}` was accepted and the key dropped -- the very thing this
    ;; check exists to prevent, under the same reasoning one entry over.
    (when (and (contains? v :scale) (defaults/panel-aesthetics k))
      (check-panel-mapping! k v))
    (when (and (contains? v :scale) (not (defaults/panel-aesthetics k)))
      (let [{:keys [scale-default scale-key]} (defaults/aesthetic-registry k)]
        (when-let [why (cond
                         (nil? scale-default)
                         (str "It splits a layer into one drawn group per"
                              " value and draws nothing of its own, so"
                              " there is no scale for a value to pass"
                              " through.")

                         (= :never scale-default)
                         (str "A label is drawn as it stands, whether it"
                              " comes from a column or is written in the"
                              " mapping, so there is no scale for it to"
                              " pass through.")

                         ;; The secondary positional aesthetics -- a
                         ;; band's edges, an errorbar's bounds, an
                         ;; interval's far end -- are drawn through the
                         ;; panel's own axis and have no scale of their
                         ;; own. A `:scale` here was accepted and read
                         ;; by nothing.
                         (nil? scale-key)
                         (let [axis (if (= \x (first (name k))) :x :y)]
                           (str "It is drawn through the panel's " axis
                                " axis, which takes its scale from " axis
                                ". Write the :scale there, or set it for"
                                " the pose with (pj/scale pose " axis
                                " ...)."))

                         :else nil)]
          (throw (ex-info (str k " " (pr-str v) " sets :scale, and " k
                               " has no scale to set. " why)
                          {:key k :value v})))))
    ;; Beside `true` and `false`, `:scale` takes a scale type or a whole
    ;; spec, and reads *this mapping* through it: `{:size {:column :w
    ;; :scale :log}}` is one log-scaled size mapping, whatever the pose
    ;; says. `true` keeps meaning the aesthetic's default type -- it is
    ;; not an opinion about the scale, only about which side of it the
    ;; value passes.
    (let [s (when-not (defaults/panel-aesthetics k) (:scale v))]
      (when-not (contains? #{true false nil} s)
        (when-not (or (keyword? s) (map? s))
          (throw (ex-info (str k " " (pr-str v) " sets :scale to " (pr-str s)
                               ". A mapping's :scale is true or false --"
                               " whether this value passes through " k "'s"
                               " scale -- or a scale type such as :log, or a"
                               " spec map such as {:type :log :range [2 12]}.")
                          {:key k :value v :scale s})))
        (let [spec (scale/spec-lists-as-vectors (if (keyword? s) {:type s} s))
              valid-types (defaults/channel-scale-types k)]
          ;; Before the unknown-key check, so that a drawn-range option
          ;; written on an aesthetic that has no such quantity is
          ;; answered with what it means rather than with a list of keys.
          (scale/validate-spec-values! k spec "A mapping's :scale on")
          (scale/validate-drawn-range-options! k spec "A mapping's :scale on")
          (scale/validate-spec-keys! k spec "A mapping's :scale on")
          (when-let [t (:type spec)]
            (when-not (contains? valid-types t)
              (throw (ex-info (str k " " (pr-str v) " sets :scale type "
                                   (pr-str t) ", and " k " has no such scale."
                                   " Supported for " k ": "
                                   (vec (sort valid-types)) ".")
                              {:key k :value v :scale-type t
                               :supported (vec (sort valid-types))})))))))
    ;; A source named as nothing is not a source. Left through, a nil
    ;; `:value` broadcast a column of nils and drew an empty panel
    ;; reading "no data", and a nil `:column` reached `pj/plan` and died
    ;; on a schema error -- both because the checks below skip a nil.
    (when (empty? (select-keys v (conj source-keys :scale)))
      (throw (ex-info (str k " " (pr-str v) " names no source and no scale."
                           " A mapping written in full says which reading it"
                           " means, with :column, :value or :from; :scale says"
                           " which scale to read that source through.")
                      {:key k :value v})))
    (let [named (first (filter #(contains? v %) [:column :value :from]))]
      (when (and named (nil? (get v named)))
        (throw (ex-info (str k " " (pr-str v) " names " named " nil."
                             " To cancel a mapping inherited from an"
                             " outer scope, write " k " nil on its own.")
                        {:key k :value v :source named}))))))

(defn- normalize-explicit-mapping
  "Rewrite one explicit mapping into the plain value the rest of the
   pipeline already reads, and return `[value source scale]`.

   Normalizing rather than carrying the map onward is the same move
   `:x` makes when a value becomes a constant column: what the stat,
   the extract and every mark receive is the ordinary shape, and only
   what cannot be re-derived travels beside it. What cannot be
   re-derived is exactly the two things the writer said out loud --
   which source they meant, and which side of the scale.

   `:from` names no source of its own: it says to ask the data, which
   is what happens where no source was said at all. So it normalizes
   to a source of `nil` and the conventions decide, exactly as they do
   for a mapping written plainly."
  [k v]
  (check-explicit-mapping! k v)
  (cond
    (contains? v :column) [(:column v) :column (get v :scale)]
    (contains? v :value)  [(:value v) :value (get v :scale)]
    :else                 [(:from v) nil (get v :scale)]))

(defn- normalize-explicit-mappings
  "Rewrite every explicit mapping in `resolved` into its plain value,
   collecting what was said explicitly under two internal keys:
   `:__source` and `:__scale`, each a map from aesthetic to the choice.

   Both are absent for a mapping written plainly, which is what lets
   the conventions decide there. Absence and an explicit `nil` cannot
   be told apart by a lookup, which is why an explicit `:scale nil`
   means the same as writing no `:scale` at all: the convention
   decides. `false` is the way to say unscaled.

   A `:from` mapping names no source, so it records none and the
   conventions decide, as they do for a mapping written plainly. What
   it does carry is the accumulated scale -- `merge-mappings` rewrites
   a plain value that way when an outer scope set one."
  [resolved]
  (reduce (fn [acc [k v]]
            (if-not (explicit-mapping? v)
              acc
              (let [[value source scale] (normalize-explicit-mapping k v)]
                (cond-> (if (scale-only-mapping? v)
                          ;; It names how to read a source, not one to
                          ;; read. Leaving a nil value here would cancel
                          ;; the aesthetic rather than leave it unmapped.
                          (dissoc acc k)
                          (assoc acc k value))
                  (some? source) (assoc-in [:__source k] source)
                  (some? scale)  (assoc-in [:__scale k] scale)
                  ;; An unscaled `:x` or `:y` is a distance across the
                  ;; panel rather than a value on the axis. The renderer
                  ;; needs to know per axis, because the two can differ:
                  ;; x read through its scale while y is a place.
                  (and (false? scale) (= :x k)) (assoc :x-drawn? true)
                  (and (false? scale) (= :y k)) (assoc :y-drawn? true)))))
          resolved
          (select-keys resolved defaults/column-keys)))

(defn- mark-value-columns
  "Record, as `:__value-aesthetics`, the appearance aesthetics whose
   column was made from a value read through the scale (`{:color {:value
   \"Model A\" :scale true}}`). Such a column contributes a category and
   is named after the aesthetic, not by the writer, so a legend is not
   titled by it (`plan/collect-colors`)."
  [resolved ks]
  (if (seq ks)
    (update resolved :__value-aesthetics (fnil into #{}) ks)
    resolved))

(defn- forget-explicit-source
  "Drop the recorded `:__source` for aesthetics whose written value has
   just become a column.

   `{:x {:value 2}}` says the 2 is a value and not the column named 2,
   and that is true of what the writer wrote. Once the value has been
   broadcast into a constant column the mapping names that column, so
   leaving the note in place would have the gate check a column
   reference against a rule for values and report a column it can see
   as missing. The choice has been honored; what is left is ordinary."
  [resolved ks]
  (let [remaining (apply dissoc (:__source resolved) ks)]
    (if (seq remaining)
      (assoc resolved :__source remaining)
      (dissoc resolved :__source))))

(defn- free-column-name
  "A name close to `k` that `taken` does not hold, for a synthesized
   constant column whose natural name the data has already used.

   Keeps the aesthetic's own name recognizable, because it is what the
   axis and the legend are titled with."
  [k taken]
  (let [base (if (keyword? k) (name k) (str k))]
    (first (remove taken (map #(keyword (str base "-" %)) (iterate inc 1))))))

(defn- resolve-positional-values
  "Rewrite an `:x` or `:y` given as a value into data the rest of the
   pipeline already handles, and return the new `[mapping data]` pair.

   `:color`, `:size` and `:alpha` accept a column or a value --
   `{:color :species}` beside `{:color \"red\"}`. `:x` and `:y` accept
   both too, and which of two shapes a value takes is decided here, where
   the merged mapping and the layer's data are both known:

   - **No positional aesthetic reads the data.** The layer does not
     describe the data at all -- it marks a place on the panel -- so one
     row holding those values draws the single mark it asks for. `:text`
     is handled only here: a string normally names a column, and a layer
     with no data has no column for it to name, so there the string is
     the text.
   - **One of them is a column.** The layer describes the data, and each
     value broadcasts over it as a constant column, so `{:x 6.5 :y :weight}`
     labels every row at one x. The column is a `dtype/const-reader`, so a
     value costs one number however long the data is -- less than the
     `(tc/add-column data :x (constantly 6.5))` this replaces.

   Either way the synthesized column takes the aesthetic's own name, so a
   plot made only of values labels its axes \"x\" and \"y\" -- the names raw
   data without a mapping already gets. Reducing a value to data rather
   than carrying it as a second kind of coordinate means the stat, the
   extract, the domains and every mark receive the shape they handle."
  [resolved d layer-own-data?]
  (let [col-names (when d (rowid/visible-names d))
        ;; A dataset built without column names is given integer ones, so
        ;; a number here can be either a column name or a value to draw
        ;; at. The data decides: a number naming a column reads it.
        ;; An explicit `{:column ...}` or `{:value ...}` has already
        ;; been unwrapped, leaving its choice under `:__source`. That is
        ;; the only way to settle a number on a dataset whose columns
        ;; carry integer names, where the shorthand is ambiguous and so
        ;; refused.
        said     (fn [k] (get-in resolved [:__source k]))
        column?  (fn [k v] (if-let [s (said k)]
                             (= :column s)
                             (or (resolve/column-ref? v) (contains? col-names v))))
        value?   (fn [k v] (if-let [s (said k)]
                             (= :value s)
                             (and (resolve/literal-position? v)
                                  (not (contains? col-names v)))))
        literals (into {} (for [k resolve/positional-aesthetics
                                :let [v (get resolved k)]
                                :when (value? k v)]
                            [k v]))
        ;; A string on `:text` naming no column is the label itself. It
        ;; broadcasts the same way a value on `:x` does, so every row is
        ;; labelled with it -- which is what `{:text "n = 150"}` beside a
        ;; column of x means. Handled here rather than downstream for the
        ;; same reason the positional values are: once it is a column,
        ;; the stat, the extract and the mark all receive the shape they
        ;; already handle.
        text-literal (let [t (:text resolved)]
                       (when (and (string? t) (not (contains? col-names t))) t))
        ;; A written value asked to go *through* its scale -- ggplot2's
        ;; constant inside `aes()`. One value repeated over every row is
        ;; a column of one distinct value, and a column is what the
        ;; scales, the domains and the legends already read. So the
        ;; datum reading needs no machinery of its own: broadcast it and
        ;; the rest falls out, legend entry included.
        ;; Only where the writer said so. The convention never reads a
        ;; written value as data on an appearance aesthetic: a value
        ;; that is neither a column nor something the aesthetic can
        ;; draw is a mistake far more often than a series label, and
        ;; inferring the datum would turn `{:color :speceis}` into a
        ;; legend entry rather than the report it should be. The
        ;; positional aesthetics do scale a value by convention, and
        ;; `literals` above is that rule -- stated through
        ;; `literal-position?`, which also refuses a value that could
        ;; not be data at all.
        scaled-values (into {} (for [k defaults/column-keys
                                     :let [scale (get-in resolved [:__scale k])
                                           v (get resolved k)]
                                     :when (and (some? v)
                                                (= :value (aes/source v col-names (said k)))
                                                ;; `:scale true`, or a scale spec
                                                ;; beside a `:value`. A scale spec
                                                ;; that reached a plain value from
                                                ;; a wider scope -- a legend title
                                                ;; set on the pose, above a layer's
                                                ;; `:color "black"` -- configures
                                                ;; the scale and does not ask for
                                                ;; the value to be read through it.
                                                (or (true? scale)
                                                    (and (some? scale)
                                                         (not (false? scale))
                                                         (= :value (said k)))))]
                                 [k v]))
        broadcast (cond-> (merge literals scaled-values)
                    (and text-literal d) (assoc :text text-literal))]
    (cond
      (empty? broadcast)
      [resolved d]

      (and (not layer-own-data?)
           (not-any? #(column? % (get resolved %))
                     resolve/positional-aesthetics))
      ;; The one-row dataset this branch synthesizes carries the scaled
      ;; values too. A datum is a column of one distinct value wherever
      ;; it is written, and leaving it out of the row left
      ;; `{:x 2 :y 3 :color {:value "Model A" :scale true}}` reporting a
      ;; column missing from a dataset the writer never wrote.
      (let [text   (:text resolved)
            values (cond-> (merge literals scaled-values)
                     (string? text) (assoc :text text))]
        [(-> resolved
             (merge (zipmap (keys values) (keys values)))
             (forget-explicit-source (keys values))
             (mark-value-columns (keys scaled-values)))
         (coerce-dataset (into {} (for [[k v] values] [k [v]])))])

      ;; A column reference with no data anywhere resolves to nothing
      ;; downstream, as it does without a value beside it.
      (nil? d)
      [resolved d]

      :else
      ;; The synthesized column takes the aesthetic's own name where
      ;; that name is free, so a plot made only of values labels its
      ;; axes "x" and "y". Where the data already carries a column of
      ;; that name, taking it anyway *replaced* the data:
      ;; `(pj/lay-point :a :size {:size {:value 7 :scale true}})` drew
      ;; every mark at y=7 on an axis still labelled `size`. Mapping a
      ;; coordinate to a column named after an aesthetic is ordinary,
      ;; so the synthesized name steps aside instead.
      (let [names (into {} (for [k (keys broadcast)]
                             [k (if (contains? col-names k)
                                  (free-column-name k col-names)
                                  k)]))]
        [(-> resolved
             (merge names)
             (forget-explicit-source (keys broadcast))
             (mark-value-columns (keys scaled-values)))
         (reduce (fn [ds [k v]]
                   (tc/add-column ds (names k) (dtype/const-reader v (tc/row-count ds))))
                 d
                 broadcast)]))))

(defn- resolve-facet-col
  "Resolve a facet column ref against a dataset; throw with a clear
   message if the column is missing."
  [ds role ref]
  (let [col-names (rowid/visible-names ds)
        fname (resolve/resolve-col-name ds ref)]
    (when-not (contains? col-names fname)
      (throw (ex-info (str "Column " ref " (from " role ") not found in dataset. Available: " (sort-by str col-names))
                      {:role role :column ref :available (sort-by str col-names)})))
    fname))

(def facet-label-separator
  "What joins the parts of a compound facet label. A panel faceted by
   several columns is labelled by each column's value in turn, and this
   is what stands between them."
  " / ")

(defn- facet-columns
  "The columns a facet aesthetic names, as a vector, or nil where it
   names none.

   One column is the one-column case of several, which is the rule
   `resolve/infer-grouping` already applies to `:group`: a distinction
   read by value is made of one or more columns, united.

   Any value is passed on as a column reference: the data decides what
   names a column, as it does for every other mapping, so an integer
   names column 2 of a dataset whose columns are integers.
   `resolve-facet-col` reports a reference the data does not have --
   filtered out here by type, an integer drew one panel and no message."
  [v]
  (cond
    (nil? v) nil
    (sequential? v) (when (seq v) (vec v))
    :else [v]))

(defn- facet-keys
  "The facet key of every row, as a vector aligned with the dataset --
   each entry the tuple of values the facet columns hold in that row.

   Read column by column rather than row by row: one column is the
   one-column case, so the tuple is built by zipping the columns the
   aesthetic names."
  [ds role refs]
  (let [names (mapv #(resolve-facet-col ds role %) refs)
        cols  (mapv #(ds %) names)]
    (apply mapv vector cols)))

(defn- facet-value-label
  "A facet value as a strip prints it: \"NA\" for a missing value, as
   ggplot2 labels that panel, and otherwise through the formatter a
   category label goes through anywhere else. A facet keeps the rows
   whose value is missing, in a panel of their own drawn last
   (`panel-order`); formatted as a category, the missing value gave
   that panel an empty strip."
  [v]
  (if (nil? v) "NA" (defaults/fmt-category-label v)))

(defn- facet-label
  "What a facet key prints as: each column's value in turn, through
   `facet-value-label`."
  [key-tuple]
  (str/join facet-label-separator (map facet-value-label key-tuple)))

(defn- same-value?
  "Whether a column value `x` matches a value `v` written to select it.
   Numbers compare by value, so `4` selects a row holding `4.0`."
  [x v]
  (if (and (number? x) (number? v)) (== x v) (= x v)))

(defn- same-values?
  "Whether two sequences of values match element by element, as
   `same-value?` matches one -- a compound key's values compared within."
  [a b]
  (and (= (count a) (count b))
       (every? true? (map (fn [x y]
                            (if (and (sequential? x) (sequential? y))
                              (same-values? x y)
                              (same-value? x y)))
                          a b))))

(defn- rows-where
  "The indices at which `ks` holds `k`, or one of the values of `k`
   where it is a set. `tc/select-rows` takes them directly, so no row
   map is built to ask a question about a column."
  [ks k]
  (let [match? (if (set? k)
                 (fn [x] (some #(same-value? x %) k))
                 (fn [x] (same-value? x k)))]
    (into [] (keep-indexed (fn [i v] (when (match? v) i))) ks)))

(defn- rows-by-key
  "The row indices at which each distinct key of `ks` appears, as a map
   from the key to a vector of indices in row order. One pass over
   `ks`, where `rows-where` once per key is a pass per key.

   Keys are matched by `=`, as `rows-where` matches a key that is a
   vector, and every facet key is a vector (`facet-keys`)."
  [ks]
  (group-by ks (range (count ks))))

(defn- facet-variants
  "Build one (data + labels) variant per facet-value combination.
   Returns a vector of maps {:data ds-subset, :facet-col <label>?, :facet-row <label>?}.
   When neither axis is faceted, returns a single-element vector carrying the
   input dataset unchanged and no labels.

   A facet aesthetic may name several columns, which are united into a
   compound key -- one panel per combination the data holds, labelled
   by each column's value in turn. That is the same reading `:group`
   and `:color` give a vector, and it differs from a grid,
   `{:col :a :row :b}`, which crosses two distinctions and fills the rectangle whether the
   data holds a combination or not."
  [data facet-col facet-row col-domain row-domain]
  (let [ds    (coerce-dataset data)
        crefs (facet-columns facet-col)
        rrefs (facet-columns facet-row)
        ;; The keys in the order of the data, or in the order a
        ;; `:domain` specifies (`panel-order`). A key is a tuple, one
        ;; value per column.
        ordered (fn [aesthetic refs ks domain]
                  (panel-order aesthetic refs first (distinct ks) domain))
        variants (cond
                   (not (or crefs rrefs))
                   [{:data ds}]

                   (and crefs rrefs)
                   (let [ck (facet-keys ds :col crefs)
                         rk (facet-keys ds :row rrefs)
                         rows (rows-by-key (mapv vector ck rk))
                         ;; Ordered once, outside the loop over the columns, so a
                         ;; warning about the domain is printed once.
                         rvs (ordered :row rrefs rk row-domain)]
                     (vec
                      (for [cv (ordered :col crefs ck col-domain)
                            rv rvs]
                        ;; A combination the data does not hold keeps its panel,
                        ;; with no rows.
                        {:data (tc/select-rows ds (get rows [cv rv] []))
                         :facet-col (facet-label cv)
                         :facet-row (facet-label rv)
                         ::keys {crefs cv rrefs rv}})))

                   crefs
                   (let [ck (facet-keys ds :col crefs)
                         rows (rows-by-key ck)]
                     (vec
                      (for [cv (ordered :col crefs ck col-domain)]
                        {:data (tc/select-rows ds (rows cv))
                         :facet-col (facet-label cv)
                         ::keys {crefs cv}})))

                   rrefs
                   (let [rk (facet-keys ds :row rrefs)
                         rows (rows-by-key rk)]
                     (vec
                      (for [rv (ordered :row rrefs rk row-domain)]
                        {:data (tc/select-rows ds (rows rv))
                         :facet-row (facet-label rv)
                         ::keys {rrefs rv}}))))]
    ;; Data of no rows holds no value to facet by. It draws one panel,
    ;; reading "no data", as the same pose with no facet does, rather
    ;; than no panel and an empty image.
    (if (seq variants) variants [{:data ds}])))

(defn- facet-conditions
  "The facet panel `variant`'s key, as the pairs of column and value of
   `ds` it selects by: the facet's columns that `ds` has."
  [ds variant]
  (let [names (rowid/visible-names ds)]
    (vec (for [[refs tuple] (::keys variant)
               [ref v] (map vector refs tuple)
               :let [c (resolve/resolve-col-name ds ref)]
               :when (contains? names c)]
           [c v]))))

(declare layer-series-caller)

(defn- report-rows-in-no-panel!
  "Report the rows of a layer's own data that no panel of the facet
   draws: rows whose value on a facet column is not among the panels,
   which are made from the pose's data."
  [layer variants]
  (when (and (:data layer) (not (::leaf-pivot layer)) (some ::keys variants))
    (let [ds (coerce-dataset (:data layer))
          condss (keep #(not-empty (facet-conditions ds %)) variants)]
      (when (seq condss)
        (let [n (tc/row-count ds)
              in-a-panel? (fn [i]
                            (some (fn [conds]
                                    (every? (fn [[c v]] (same-value? ((ds c) i) v)) conds))
                                  condss))
              dropped (count (remove in-a-panel? (range n)))]
          (defaults/report-removed-rows!
           dropped
           (str "of the data of " (layer-series-caller layer)
                " whose value on " (str/join ", " (map (comp pr-str first) (first condss)))
                " is in no panel of the facet")))))))

(defn- split-layer-data
  "The part of a layer's own data, `ld`, drawn in the facet panel
   `variant`: the rows whose values match the panel's key on each facet
   column `ld` has. A facet applies to every layer whose data has its
   column, as ggplot2 divides a layer's `data =` among the panels; data
   lacking every one of the facet's columns is read as holding each of
   their values, and is drawn whole in every panel. Values match as
   `same-value?` matches them, so `4` in a layer's data is the panel of
   a pose whose data holds `4.0`."
  [ld variant]
  (let [ds (coerce-dataset ld)
        conds (facet-conditions ds variant)]
    (if (empty? conds)
      ld
      (let [cols (mapv (fn [[c _]] (ds c)) conds)
            vs (mapv second conds)
            n (tc/row-count ds)]
        (tc/select-rows ds
                        (filterv (fn [i]
                                   (every? true? (map (fn [col v] (same-value? (col i) v)) cols vs)))
                                 (range n)))))))

(defn- mapping-scale-spec
  "The scale spec a mapping states, or nil where it states none.

   `true` and `false` are not opinions about the scale: they say which
   side of it a value passes, which is a different question from which
   scale it is. So `(pj/scale pose :size :log)` beside
   `{:size {:column :w :scale true}}` stays logarithmic, while
   `{:scale :linear}` there overrides it for that one mapping."
  [scale]
  (cond
    (map? scale)     (scale/spec-lists-as-vectors scale)
    (keyword? scale) {:type scale}
    :else            nil))

(defn- layer-scale-specs
  "The scale spec each channel is drawn through on this layer, keyed by
   the key the plan reads it from.

   Every scale comes from the mapping now -- `pj/scale` writes one
   there too -- so what arrives here has already accumulated down the
   scope chain, and there is nothing left to combine.

   The type is defaulted here rather than where a scale is written,
   because a spec that names no type is not an opinion that the scale
   is linear. Filling one in at the call would make the second of two
   `pj/scale` calls silently undo the type the first one set, and would
   leave a scale written as a mapping without a type at all."
  [resolved]
  (into {} (for [[k scale-key] defaults/channel->scale-key
                 :let [spec (mapping-scale-spec (get-in resolved [:__scale k]))]
                 :when (some? spec)]
             [scale-key (if (some? (:type spec))
                          spec
                          (assoc spec :type (defaults/default-scale-type k)))])))

(defn position-mapping-key
  "A mapping's place, as `[x-source y-source]`, or nil where it names
   neither."
  [m]
  (let [m (or m {})
        x (mapping-source (:x m))
        y (mapping-source (:y m))]
    ;; A scale written by `pj/scale` puts a map under `:x` that names
    ;; no column; that is not a place.
    (when (or x y)
      [x y])))

(defn layer-position-key
  "The place a layer draws at, as `[x-source y-source]` -- what decides
   which panel it lands on. Nil where the layer names no place of its
   own, which is what makes it draw on every panel.

   Whether the layer names a place is read from its own `:mapping`: a
   layer that names none is not choosing the leaf's, it is declining to
   choose, and the two answers place it differently. The place itself is
   read from the leaf's mapping merged with the layer's, so that a layer
   naming one axis draws at the same place as one naming both."
  [leaf-mapping layer data]
  (let [own (or (:mapping layer) {})
        ;; A written value is not a column: it places a mark on the panel
        ;; the layer is added to and asks for no panel of its own, so
        ;; `(pj/lay-text pose {:x 7.5 :y 4.2 :text "note"})` annotates the
        ;; panel rather than starting one. The layer's data answers which
        ;; of the two a value is -- the same question `leaf->draft` asks
        ;; when it draws the layer, and the same rule `identity-columns`
        ;; applies where the layer is added.
        col-names (when data (try (set (tc/column-names (coerce-dataset data)))
                                  (catch Exception _ nil)))
        column? (fn [k]
                  (and (contains? own k)
                       (let [src (mapping-source (get own k))]
                         (if col-names
                           (contains? col-names src)
                           (resolve/column-ref? src)))))
        ;; Only the axes the layer names by column; an axis it writes a
        ;; value at leaves the leaf's column standing, so a label at
        ;; `{:x 2.0 :y :weight}` draws at the place the panel already has
        ;; rather than asking for one whose x is the number 2.0.
        cols (select-keys own (filterv column? [:x :y]))]
    (when (seq cols)
      (let [m (merge-mappings (or leaf-mapping {}) cols)]
        [(mapping-source (:x m)) (mapping-source (:y m))]))))

(defn- layer-place
  "The place a layer of `leaf` names, or nil -- `layer-position-key`
   read against the leaf's mapping and the data the layer draws from."
  [leaf layer]
  (layer-position-key (:mapping leaf) layer (or (:data layer) (:data leaf))))

(defn leaf-place
  "The place a leaf draws at -- the panel's columns -- as
   `[x-source y-source]`, or nil where neither it nor any layer names
   one. Decided axis by axis: the leaf's own column, and where its
   mapping names none on that axis, that of the first layer naming one
   there. A `lay-*` call keeps its columns on its layer, so a pose built
   by `lay-*` alone names them only there. The layers of a leaf share
   this one panel; separate panels come from a split or from
   `pj/arrange`.

   Where the layers name several columns on an axis, this is the first
   of them, one place for what needs one (a cell to match, a facet's
   base). A layer naming none is given them all, as a series, by
   `give-panel-series`, which runs before this is read for it, so it
   reads this only on an axis holding one column. A rule or a band,
   drawn once from written values, is given no series and reads the
   first."
  [leaf]
  (let [places (cons (position-mapping-key (:mapping leaf))
                     (keep #(layer-place leaf %) (:layers leaf)))
        x (some first places)
        y (some second places)]
    (when (or x y) [x y])))

(defn leaf-columns
  "The columns a leaf draws on `:x` and `:y` on its first panel, as
   `{:x source :y source}` with the axes it does not name left out. The
   leaf's own mapping where it names an axis, and otherwise the columns
   its layers name: a `lay-*` call keeps its columns on its layer, so a
   pose built by `lay-*` alone names them only there."
  [leaf]
  (let [[x y] (leaf-place leaf)]
    (cond-> {}
      x (assoc :x x)
      y (assoc :y y))))

(defn- panel-columns
  "The panel's first column on each axis as a mapping, `{:x v :y v}`,
   leaving out an axis nothing names: the leaf's own, or where it names
   none, the first column a layer names there (`leaf-place`); where the
   layers name several, the others are given by `give-panel-series`.
   Each axis keeps the value it was specified with -- the leaf's, or
   that of the first layer naming the column -- so a scale specified
   beside the column comes too."
  [leaf]
  (let [k (leaf-place leaf)
        mappings (cons (or (:mapping leaf) {}) (map :mapping (:layers leaf)))]
    (into {}
          (for [[i axis] [[0 :x] [1 :y]]
                :let [src (nth k i nil)]
                :when src]
            [axis (or (some #(let [v (get % axis)]
                               (when (= src (mapping-source v)) v))
                            mappings)
                      src)]))))

(defn- panel-axes-read
  "The axes on which a layer of `leaf` reads the panel's columns: both
   for a layer naming no column, and for a layer naming one column whose
   layer type draws only from two (`layer-type/column-counts` lacks 1),
   the axis it leaves out. A layer type that can draw from one column
   reads no second: `(pj/lay-bar pose :drv)` beside points counts. None
   for a layer placed in the drawing area, which reads drawing units.
   A rug naming no column reads the panel's `:y` only where its `:side`
   draws ticks on `:y` (`:y` or `:both`): with the default `:side :x` it
   draws no `:y`, and reading one would drop the rows whose `:y` is
   missing. This is a special case for one layer type; the general form
   is a declaration on `register!` of the axes a layer type reads, which
   for a rug would be a function of its `:side`.
   One rule for the two places that ask: `layer-panel-columns`, which
   writes the columns in, and `read-series-column`, which decides
   whether a layer beside a series reads the series' rows."
  [leaf layer]
  (let [own (or (:mapping layer) {})
        k (layer-place leaf layer)
        lt (:layer-type layer)
        mark (or (:mark own)
                 (:mark (if (keyword? lt) (layer-type/lookup lt) lt)))]
    (cond
      (= :drawing-area (:in own)) []
      (nil? k) (if (and (= :rug mark) (not (#{:y :both} (:side own))))
                 [:x]
                 [:x :y])
      (contains? (layer-type/column-counts (:layer-type layer)) 1) []
      (nil? (first k)) [:x]
      (nil? (second k)) [:y]
      :else [])))

(defn- rug-side-from-columns
  "The `:side` a rug draws on when none is written: `:y` where its own
   mapping names a column on `:y` and none on `:x`, and the panel gives
   it an `:x`. So `(pj/lay-rug pose {:y :cty})` marks `:cty` along the
   left, the column it names. Nil otherwise, and the default `:side :x`
   stands. A rug naming only `:y` on a pose with no `:x` is not covered
   here: it is drawn on its side under `:coord :flip`."
  [mark own leaf-mapping]
  (let [from-panel (or (::from-panel (meta own)) #{})]
    (when (and (= :rug mark)
               (not (contains? own :side))
               (mapping-source (:y own))
               (not (contains? from-panel :y))
               (or (not (contains? own :x)) (contains? from-panel :x))
               (or (contains? from-panel :x) (mapping-source (:x leaf-mapping))))
      :y)))

(defn- layer-panel-columns
  "The panel's columns one layer of a leaf reads, as a mapping to put
   under the layer's own, on the axes `panel-axes-read` answers. Nothing
   for an axis the layer's own mapping holds. Nothing either, for a layer
   reading the leaf's data, for a column that data does not hold:
   another layer bringing its own `:data` names columns of that data,
   and this layer has no such column to read. (A layer bringing its own
   `:data` is still given the panel's columns, and a column its data
   lacks is reported by `column-not-found-message`, which says where to
   name one it holds.)"
  [leaf layer columns]
  (let [own (or (:mapping layer) {})
        data (when-not (:data layer) (:data leaf))
        col-names (when data (try (set (tc/column-names (coerce-dataset data)))
                                  (catch Exception _ nil)))
        ;; Only a plain column reference is checked: a series or a
        ;; written value is not a column name to look up.
        absent? (fn [v]
                  (let [src (mapping-source v)]
                    (and col-names
                         (resolve/column-ref? src)
                         (not (contains? col-names src)))))
        columns (into {} (remove (fn [[_ v]] (absent? v))) columns)]
    (into {} (remove (fn [[axis _]] (contains? own axis)))
          (select-keys columns (panel-axes-read leaf layer)))))

(defn- read-panel-columns
  "A leaf whose layers hold the panel's columns they read
   (`layer-panel-columns`), written into each layer's mapping. An axis
   the leaf's own mapping names is left out: it reaches every layer by
   scope. Idempotent: a layer that was given a column names it.

   The axes written are recorded as metadata on the layer's mapping
   (`::from-panel`), which changes no equality and lets a message say
   that the layer reads the column from the panel and does not name it
   (`missing-columns-message`)."
  [leaf]
  (let [m (or (:mapping leaf) {})
        columns (into {} (remove (fn [[axis _]] (mapping-source (get m axis))))
                      (panel-columns leaf))]
    (if (empty? columns)
      leaf
      (update leaf :layers
              (fn [ls]
                (mapv (fn [layer]
                        (let [add (layer-panel-columns leaf layer columns)]
                          (if (seq add)
                            (update layer :mapping
                                    #(with-meta (merge add %)
                                       (assoc (meta %) ::from-panel
                                              (into (or (::from-panel (meta %)) #{})
                                                    (keys add)))))
                            layer)))
                      ls))))))

(defn- write-panel-columns
  "A leaf whose own mapping names the panel's columns: on each axis
   where it names none, every column its layers name there
   (`panel-axis-cols`, Rule LP6). One column is written as the first
   layer naming it wrote it, so a scale written beside it comes too;
   several are written as a series, as `cell-panel-mapping` reads the
   columns of an arrangement's cell. For the pose a facet over columns
   expands: its cells are made from the panel's columns, and the facet
   replaces the axis it names, so a cell no layer reaches draws every
   column the layers name on the other axis."
  [leaf]
  (let [m (or (:mapping leaf) {})
        firsts (panel-columns leaf)
        add (into {}
                  (for [axis [:x :y]
                        :when (not (mapping-source (get m axis)))
                        :let [cols (panel-axis-cols leaf axis)]
                        :when (seq cols)]
                    [axis (if (next cols) cols (get firsts axis (first cols)))]))]
    (if (seq add)
      (assoc leaf :mapping (merge-mappings add m))
      leaf)))

(defn- written-place-layer?
  "Whether `layer` is a rule or a band -- a mark drawn once, from values
   written on the layer, which reads no row of the columns it names."
  [layer]
  (let [lt (:layer-type layer)]
    (boolean
     (resolve/written-position-marks
      (cond (keyword? lt) (:mark (layer-type/lookup lt))
            (map? lt) (:mark lt))))))

(defn- rule-columns-not-drawn
  "For each layer of `leaf`, aligned with `(:layers leaf)`, the axes on
   which a rule or a band names a column of its own that the panel does
   not draw -- nil for every other layer, and nil throughout where no
   layer draws rows.

   On a composite pose a rule's columns are fitted to its cells, as any
   layer's are (`pj/lay-rule-h` and the other three). On a leaf there
   is no cell to fit, and read as the extent of the rule they stretched the panel's
   axes to hold columns no layer draws a row of. `leaf->draft` leaves
   them out of the rule's mapping, so the rule is drawn as one naming
   no column, and marks the layer for `plan`'s warning. A leaf holding
   nothing but rules and bands keeps their columns: they are the axes
   the panel has (`stat/written-extent`)."
  [leaf]
  (let [layers (vec (:layers leaf))
        drawers (remove #(or (written-place-layer? %)
                             (= :drawing-area (:in (:mapping %))))
                        layers)]
    (when (seq drawers)
      (let [;; Each place with the layer it came from, nil for the
            ;; leaf's own. A series is counted as the columns it was
            ;; pivoted from (`series-columns`, as `panel-axis-cols`
            ;; reads them), not as the value column the pivot invented,
            ;; so a rule beside a series and one beside one-column
            ;; layers of the same columns are read alike.
            places (cons [nil (position-mapping-key (:mapping leaf))]
                         (keep #(when-let [p (layer-place leaf %)] [% p]) drawers))
            drawn-on (fn [axis i]
                       (set (mapcat (fn [[layer p]]
                                      (when-let [src (nth p i nil)]
                                        (series-columns leaf layer axis src)))
                                    places)))
            drawn {:x (drawn-on :x 0)
                   :y (drawn-on :y 1)}]
        (mapv (fn [layer]
                (when (written-place-layer? layer)
                  (let [own (or (:mapping layer) {})
                        data (or (:data layer) (:data leaf))
                        cols (when data
                               (try (set (tc/column-names (coerce-dataset data)))
                                    (catch Exception _ nil)))]
                    (not-empty
                     (vec (for [axis [:x :y]
                                :let [src (mapping-source (get own axis))]
                                :when (and (some? src)
                                           (contains? cols src)
                                           (not (contains? (drawn axis) src)))]
                            axis))))))
              layers)))))

(declare series-title)

(defn overlay-labels
  "The column each layer of a panel draws where its layers disagree, as
   a vector aligned with `(:layers leaf)`, or nil where they all draw
   one place.

   Read for two things, which do not depend on one another. The axis is
   titled by every column drawn on it, so each labelled layer is marked
   for the title. And the label is the default for a layer's `:color`:
   a layer with no `:color` specified takes its label as a colour and a
   legend entry (`default-color-layers`).

   Layers that disagree about a column take a panel each, and the
   panels name the columns. Overlaid, they share a panel and nothing
   names them: the marks are drawn in one colour under an axis titled
   after whichever layer came first, which is a picture that shows
   less than the writer asked for and says nothing about it.

   The label is the column a layer draws where the layers disagree:
   the column itself, which is what a series' key column holds for each
   of its columns, so a layer drawing `:revenue` beside a series of
   `[:revenue :cost]` takes the revenue colour. Where the layers disagree
   on both axes, a text naming the two. A series is read as the columns
   it was pivoted from (`series-columns`), never as the value column the
   pivot invented, so its columns and a one-column layer's are told
   apart by one rule. Answered nil where nothing distinguishes them,
   which is the ordinary case of layers drawing one place."
  [leaf]
  (let [layers (vec (:layers leaf))
        leaf-mapping (:mapping leaf)
        ;; A layer naming no place draws at the leaf's place, so it is
        ;; told apart like any other.
        place (leaf-place leaf)
        ;; A rule or a band is drawn once, from written values, and
        ;; draws no column: it has no label, so it takes no default
        ;; colour and no legend entry, and the axis title is left to the
        ;; layers that draw columns.
        written-place? written-place-layer?
        ;; A layer placed in the drawing area reads drawing units, not
        ;; a column of the panel's axes, so it names nothing an axis
        ;; title or a legend entry could.
        ;; A series' columns in place of the value column the pivot
        ;; invented for them: a vector, where a one-column layer has one.
        as-written (fn [layer p]
                     (when p
                       (mapv (fn [axis c]
                               (let [cols (series-columns leaf layer axis c)]
                                 (if (next cols) cols (first cols))))
                             [:x :y] p)))
        places (mapv #(when-not (or (= :drawing-area (:in (:mapping %)))
                                    (written-place? %))
                        (as-written % (or (layer-position-key leaf-mapping %
                                                              (or (:data %) (:data leaf)))
                                          place)))
                     layers)
        relevant (keep-indexed (fn [i p] (when p i)) places)
        sources (fn [axis] (vec (distinct (keep #(nth (nth places %) axis nil) relevant))))
        place-name (fn [c] (if (vector? c)
                             (series-title c)
                             (defaults/fmt-name c)))]
    (when (seq relevant)
      (let [disagreeing (vec (keep (fn [axis] (when (< 1 (count (sources axis))) axis))
                                   [0 1]))]
        (when (seq disagreeing)
          (mapv (fn [i place]
                  (when place
                    (let [c (nth place (first disagreeing) nil)]
                      (if (and (not (next disagreeing)) (or (keyword? c) (string? c)))
                        c
                        (str/join " / " (map #(place-name (nth place % nil))
                                             disagreeing))))))
                (range (count layers))
                places))))))

(defn- color-specified?
  "Whether `mapping` -- the mapping a layer resolves to -- has a `:color`
   specified.

   A scale set with no column or value -- `(pj/scale pose :color
   {:label \"Measure\"})` -- specifies how a colour is read and leaves
   what is coloured unspecified, so that part is still inferred. `nil`
   specifies no colour."
  [mapping]
  (and (contains? mapping :color)
       (let [v (:color mapping)]
         (or (not (map? v))
             (some #(contains? v %) [:from :column :value])))))

(defn- color-column?
  "Whether the `:color` of `mapping` names a column of `data`: a
   `{:column ...}`, or a plain value or a `:from` that the data holds
   as a column."
  [mapping data]
  (let [v (:color mapping)
        src (mapping-source v)]
    (boolean
     (and (color-specified? mapping)
          (some? src)
          (not (map? src))
          (not (and (map? v) (contains? v :value)))
          (or (and (map? v) (contains? v :column))
              (when-let [ds (when data (coerce-dataset data))]
                (contains? (set (tc/column-names ds)) src)))))))

(defn- series-key-column?
  "Whether `col` is the key column a series pivot made in `data`: the
   column holding, for each row, the name of the column the row came
   from (`pivot-mapping` tags it)."
  [data col]
  (boolean
   (when (and data (some? col) (not (map? col)))
     (let [ds (coerce-dataset data)]
       (when (contains? (set (tc/column-names ds)) col)
         (= col (:plotje/series-key (meta (get ds col)))))))))

(defn- default-color-layers
  "Which layers of a leaf take the default colour, as a vector of
   booleans aligned with `(:layers leaf)`.

   The default is decided layer by layer: a layer with no `:color`
   specified, in the mapping it resolves to, takes the colour and the
   legend entry of the column it draws. A `:color` on the pose is a
   mapping like any other and reaches every layer, so no layer below it
   needs a default.

   No layer takes the default on a panel where a layer is coloured by a
   column. The entries of that legend are the column's values, and a
   column name listed among them would read as one more value. A
   series' key column is not such a column: its values are the names of
   the series' columns, the entries a one-column layer drawing each
   column takes (`series-key-column?`)."
  [leaf]
  (let [leaf-mapping (or (:mapping leaf) {})
        layers (:layers leaf)
        resolved (mapv #(merge-mappings leaf-mapping (:mapping %)) layers)
        data-of #(or (:data %) (:data leaf))
        by-column? (some true? (map #(and (color-column? %1 (data-of %2))
                                          (not (series-key-column? (data-of %2)
                                                                   (mapping-source (:color %1)))))
                                    resolved layers))]
    (mapv (fn [m]
            (and (not by-column?)
                 (not (color-specified? m))))
          resolved)))

(declare series-parts)

(defn default-color-labels-by-layer
  "The colour categories the layers of `leaf` take by default, layer by
   layer: `[layer labels]` for each layer that takes one, in the order
   the layers are written, a series as its parts (`series-parts`). See
   `default-color-labels`."
  [leaf]
  (let [leaf-mapping (or (:mapping leaf) {})
        expanded (update leaf :layers #(vec (mapcat series-parts %)))
        defaults (default-color-layers expanded)
        labels (overlay-labels expanded)
        leaf-series (fn [layer]
                      (let [m (merge-mappings leaf-mapping (:mapping layer))]
                        (some #(resolve/series-columns (get m %)) [:x :y])))]
    (vec (keep (fn [[i layer]]
                 (when (nth defaults i nil)
                   (when-let [ls (or (leaf-series layer)
                                     (some-> labels (nth i nil) vector))]
                     [layer ls])))
               (map-indexed vector (:layers expanded))))))

(defn default-color-labels
  "The colour categories the layers of `leaf` take by default, in the
   order the layers are written: the labels of the layers that disagree
   about a column where no `:color` is specified (`overlay-labels`,
   `default-color-layers`). A series is read as one layer per column, as
   it is placed and coloured (`series-parts`), so its columns are
   labels; a series on the leaf's own mapping gives its columns too.
   Empty where no layer takes one. The compositor reads them to give the
   cells of a composite one colour per label and one legend, as it does
   for a column mapped to `:color` (`compositor/unify-one`)."
  [leaf]
  (vec (distinct (mapcat second (default-color-labels-by-layer leaf)))))

(defn- default-color
  "The default colour of a layer labelled `label`, in the form a pose
   can specify: a value read through the colour scale, which draws one
   palette colour and a legend entry. `scale` is `{:label \"\"}` where
   the entries name columns and the legend needs no title, and `true`
   where the legend is titled elsewhere."
  [label scale]
  {:value label :scale scale})

(defn- legend-titled?
  "Whether the writer titled the legend of `aesthetic` on `leaf`: the
   `<aesthetic>-label` option, or a `:label` in a scale spec for the
   aesthetic on the leaf's mapping or in `layer-mapping`. A legend whose
   entries name columns is given no title of its own, and only where
   this answers false: a title in a scale spec outranks an option, so an
   empty one written here would hide the writer's."
  [leaf layer-mapping aesthetic]
  (let [label? (fn [m]
                 (let [sc (:scale (get m aesthetic))]
                   (and (map? sc) (contains? sc :label))))]
    (boolean
     (or (contains? (:opts leaf) (keyword (str (name aesthetic) "-label")))
         (label? (:mapping leaf))
         (label? layer-mapping)))))

(def default-series-label
  "The name the key column a series invents takes when the writer does
   not give one. It titles the legend, so it is a word a reader can read
   there."
  :series)

(defn- series-key-named?
  "Whether a series on the panel of `leaf` has a key column the writer
   named with `:as`. That column titles the legend, so an entry a layer
   beside the series takes leaves the title alone."
  [leaf]
  (boolean
   (some (fn [data]
           (when data
             (let [ds (coerce-dataset data)]
               (some #(let [c (get ds %)]
                        (and (= % (:plotje/series-key (meta c)))
                             (not= % default-series-label)))
                     (tc/column-names ds)))))
         (cons (:data leaf) (map :data (:layers leaf))))))

(def series-value-column
  "The name the value column a series invents takes. It titles the
   value axis, which `:x-label` and `:y-label` already rename, so it
   needs no second spelling of its own."
  :value)

(declare series-pair-value-columns)

(defn series-value-columns
  "The columns a series pivot invents to hold the values: one for a
   series, one per axis for series in pairs."
  []
  (conj (set (vals series-pair-value-columns)) series-value-column))

(defn series-title
  "How a message names a series: the columns it reads, each once,
   joined -- \"revenue, cost\". A message that prints a layer's columns
   prints this where the layer draws a series: the writer never wrote
   the column the pivot invents, and the data holds no column of that
   name."
  [cols]
  (str/join ", " (map defaults/fmt-name (distinct cols))))

(defn series-mapping
  "The series a mapping value asks for, as `{:cols [...] :as label}`, or
   nil where it asks for none.

   Two spellings, one meaning. A vector of columns on a positional
   aesthetic is the short one; `{:series [...] :as :measure}` is the
   same thing written out, and the only reason to write it is to name
   the key column the pivot invents.

   A vector of pairs is not a series -- `pj/pose` reports it, naming
   `pj/arrange` -- so a vector whose elements are themselves
   sequential answers nil and is left to it."
  [v]
  ;; Which values are series is `resolve/series-columns`'s to say, so
  ;; the pivot and the reading of a series' type agree.
  (when-let [cols (resolve/series-columns v)]
    (if (map? v)
      (cond-> {:cols cols :as (get v :as default-series-label)}
        ;; The scale rides along, so the value column the pivot invents is
        ;; read through it. Without this the `:scale` was accepted and
        ;; dropped, and the axis came out linear with no word said.
        (contains? v :scale) (assoc :scale (:scale v)))
      {:cols cols :as default-series-label})))

(def series-aesthetics
  "The aesthetics a series may be written under. A series names the
   columns a mark is drawn from, so it belongs where a column goes on
   an axis; on an appearance aesthetic there would be nothing for the
   pivot to draw."
  [:x :y])

(def series-pair-value-columns
  "The names the two value columns take where a series on `:x` and a
   series on `:y` are pivoted together as pairs. Each titles its axis,
   which `:x-label` and `:y-label` rename."
  {:x :x-value :y :y-value})

(defn series-clashes
  "The columns a series reading `cols`, with its key column named
   `label`, would write over in data whose columns are `column-names`,
   as `{:key <label or nil> :value <value column or nil>}`.

   The pivot drops the columns it reads and writes the two it invents,
   so only the columns it leaves are at risk. One rule for both places
   that ask: `api/pivot-series` reports a clash, and
   `report-panel-split` offers a series only where there is none --
   offering it where the pivot would then refuse sent a writer from one
   message straight into another."
  [cols label column-names]
  (let [remaining (set (remove (set cols) column-names))]
    {:key (when (contains? remaining label) label)
     :value (when (contains? remaining series-value-column) series-value-column)}))

;; ---- The series pivot ----

(defn- check-series-columns!
  "Throw where the columns a series names cannot be pivoted: fewer than
   two, one that is not a column reference, or one the data does not
   have. Shared by a series on one aesthetic and by the pairs two
   series on `:x` and `:y` make."
  [caller ds cols]
  (let [available (vec (sort-by str (tc/column-names ds)))
        present (set available)
        missing (vec (remove present cols))]
    (when (< (count cols) 2)
      (throw (ex-info (str caller " was given " (count cols) " column in a"
                           " slot where several are read as several series: "
                           (pr-str (vec cols)) ". Name the column on its own"
                           " where there is one.")
                      {:caller caller :columns (vec cols)})))
    (doseq [c cols]
      (when-not (resolve/column-ref? c)
        (throw (ex-info (str caller " was given " (pr-str (vec cols))
                             ", and " (pr-str c) " is not a column reference"
                             " -- a keyword or a string naming a column of"
                             " the data.")
                        {:caller caller :column c :columns (vec cols)}))))
    (when (seq missing)
      (throw (ex-info (str caller " was given several columns to read as"
                           " series, and the data does not have "
                           (pr-str missing) ". Available columns: "
                           available ".")
                      {:caller caller :missing missing :columns available})))))

(defn- check-single-series!
  "Throw where one series cannot be pivoted out of `ds`: its columns
   (see `check-series-columns!`), an `:as` naming the value column, or
   a key or value column the data already has."
  [caller ds spec]
  (let [{cols :cols label :as} spec
        present (set (tc/column-names ds))]
    (check-series-columns! caller ds cols)
    ;; Reported before the clash check below, whose set literal held
    ;; both names and threw a bare `Duplicate key: :value` when `:as`
    ;; named the value column.
    (when (= label series-value-column)
      (throw (ex-info (str caller " was given :as " (pr-str label)
                           ", which is the name the pivot gives the value"
                           " column it invents. The key column needs a name"
                           " of its own -- {:series " (pr-str (vec cols))
                           " :as :measure}.")
                      {:caller caller
                       :as label
                       :value-column series-value-column})))
    ;; Each clash is named on its own, with the remedy that moves it:
    ;; `:as` renames the key column and cannot rename the value column,
    ;; so a clash on the value column is offered only a rename in the
    ;; data. The value clash is reported first, because `:as` cannot
    ;; clear it.
    (let [clashes (series-clashes cols label present)
          key-clash? (some? (:key clashes))
          value-clash? (some? (:value clashes))
          key-named (if (= label default-series-label)
                      (str "the pivot names its key column " (pr-str label))
                      (str ":as names the key column " (pr-str label)))]
      (when (or key-clash? value-clash?)
        (throw (ex-info (str caller " cannot pivot these columns: "
                             (if value-clash?
                               (str "the pivot names its value column "
                                    (pr-str series-value-column)
                                    ", and the data already has a "
                                    (pr-str series-value-column) " column."
                                    " Rename that column in the data."
                                    (when key-clash?
                                      (str " Also, " key-named
                                           ", which the data has as well --"
                                           " name the key column something"
                                           " else with :as.")))
                               (str key-named ", and the data already has a "
                                    (pr-str label) " column. Name the key"
                                    " column something else -- {:series "
                                    (pr-str (vec cols)) " :as :measure} -- or"
                                    " rename the column in the data.")))
                        {:caller caller
                         :clashes (vec (cond-> []
                                         key-clash? (conj label)
                                         value-clash? (conj series-value-column)))
                         :key-column label
                         :value-column series-value-column}))))))

(defn- pivot-series
  "Pivot the columns a series names into a key column and a value
   column. Returns the new dataset. Checked by `check-single-series!`."
  [ds spec]
  (let [{cols :cols label :as} spec]
    ;; `tc/pivot->longer` drops a row whose value is missing, and its
    ;; defaults are kept rather than overridden -- a Tablecloth user
    ;; comparing the two should find them the same. What is said about
    ;; the drop is Plotje's own contract: a row that does not reach the
    ;; plot is named. Counted from the pivot's own effect -- one row per
    ;; original row and pivoted column, less what came back.
    (let [pivoted (tc/pivot->longer ds (vec cols)
                                    {:target-columns label
                                     :value-column-name series-value-column})]
      (defaults/report-removed-rows!
       (- (* (tc/row-count ds) (count cols)) (tc/row-count pivoted))
       (str "with a missing value among the columns read as series ("
            (str/join ", " (map pr-str cols)) ")"))
      pivoted)))

(defn- series-pairs-label
  "The key column a pair of series names: the `:as` either names, or the
   default."
  [x-spec y-spec]
  (or (first (remove #(= % default-series-label) [(:as x-spec) (:as y-spec)]))
      default-series-label))

(defn- check-series-pairs!
  "Throw where a series on `:x` and a series on `:y` cannot be pivoted
   together out of `ds`: different numbers of columns, columns that are
   missing or hold different kinds of value, two different `:as` names,
   or invented columns the data already has."
  [caller ds x-spec y-spec]
  (let [{xs :cols} x-spec
        {ys :cols} y-spec]
    (when (not= (count xs) (count ys))
      (throw (ex-info (str caller " was given " (count xs)
                           (if (= 1 (count xs)) " column" " columns")
                           " on :x, " (pr-str (vec xs)) ", and " (count ys)
                           " on :y, " (pr-str (vec ys)) ". Two series"
                           " are read in pairs, the first :x column"
                           " with the first :y column, so they take"
                           " as many columns each.")
                      {:caller caller :x (vec xs) :y (vec ys)})))
    (check-series-columns! caller ds xs)
    (check-series-columns! caller ds ys)
    (let [named (distinct (remove #(= % default-series-label)
                                  [(:as x-spec) (:as y-spec)]))]
      (when (next named)
        (throw (ex-info (str caller " was given a series on :x named :as "
                             (pr-str (:as x-spec)) " and a series on :y"
                             " named :as " (pr-str (:as y-spec)) ". The"
                             " two are pivoted together into one key"
                             " column, so name it once.")
                        {:caller caller :as (vec named)}))))
    (let [label (series-pairs-label x-spec y-spec)
          {xv :x yv :y} series-pair-value-columns
          consumed (set (concat xs ys))
          remaining (vec (remove consumed (tc/column-names ds)))
          clashes (filterv (set remaining) [label xv yv])]
      (when (seq clashes)
        (throw (ex-info (str caller " cannot pivot these columns in pairs:"
                             " the pivot names its key column "
                             (pr-str label) " and its value columns "
                             (pr-str xv) " and " (pr-str yv) ", and the"
                             " data already has " (pr-str clashes) "."
                             " Rename that column in the data"
                             (when (some #{label} clashes)
                               ", or name the key column with :as")
                             ".")
                        {:caller caller :clashes clashes}))))))

(defn- pivot-series-pairs
  "Pivot a series on `:x` and a series on `:y` together, pairing their
   columns in order: the first `:x` column with the first `:y` column,
   and so on. Each pair becomes a group of rows labelled with both
   names, `\"a / c\"`, holding the pair's values in two value columns.
   Returns the new dataset. Checked by `check-series-pairs!`."
  [ds x-spec y-spec]
  (let [{xs :cols} x-spec
        {ys :cols} y-spec
        label (series-pairs-label x-spec y-spec)
        {xv :x yv :y} series-pair-value-columns
        consumed (set (concat xs ys))
        remaining (vec (remove consumed (tc/column-names ds)))
        n (tc/row-count ds)
        ;; Through the formatter the legend gives a single series' key
        ;; column, so `:time-a` reads `time a` in both legends.
        col-label defaults/fmt-category-label
        kept (tc/select-columns ds remaining)
        parts (mapv (fn [x y]
                      (-> kept
                          (tc/add-column label (vec (repeat n (str (col-label x) " / " (col-label y)))))
                          (tc/add-column xv (ds x))
                          (tc/add-column yv (ds y))))
                    xs ys)
        joined (apply tc/concat parts)
        ;; A pair missing either value has no place to be drawn. The
        ;; drop is named, as the single-series pivot names its own.
        pivoted (tc/drop-missing joined [xv yv])]
    (defaults/report-removed-rows!
     (- (tc/row-count joined) (tc/row-count pivoted))
     (str "with a missing value among the columns read as series in pairs ("
          (str/join ", " (map pr-str (concat xs ys))) ")"))
    pivoted))

(defn check-series!
  "Throw where the series written in mapping `m` cannot be pivoted out
   of `data` -- the checks the pivot makes, without pivoting. Run by a
   `lay-*` call that has the data, so the error names the call, and by
   the draft before it pivots."
  [caller data m]
  (let [ks (filterv #(series-mapping (get m %)) series-aesthetics)
        specs (into {} (map (fn [k] [k (series-mapping (get m k))])) ks)
        ds (coerce-dataset data)]
    (cond
      (next ks) (check-series-pairs! caller ds (:x specs) (:y specs))
      (seq ks) (check-single-series! caller ds (get specs (first ks))))
    ;; The same mapping naming one of the series' columns on another
    ;; aesthetic -- `(pj/lay-point data :hwy [:hwy :cty])` -- names a
    ;; column the pivot consumes. Reported here, before the pivot, so the
    ;; message names the columns the writer wrote rather than the two
    ;; the pivot invents.
    (let [cols (vec (mapcat :cols (vals specs)))
          consumed (set cols)
          hits (for [[k v] m
                     :when (not (contains? specs k))
                     :let [src (mapping-source v)]
                     :when (and (some? src) (not (map? src)) (consumed src))]
                 [k src])]
      (when-let [[k col] (first hits)]
        (throw (ex-info (str caller " reads " (pr-str cols) " as series on "
                             (str/join " and " (map pr-str ks)) ", and names "
                             (pr-str col) " on " (pr-str k) " too. The series"
                             " pivots " (pr-str cols) " into a key column and a"
                             " value column, so the rows it draws have no column "
                             (pr-str col) ". Name another column on " (pr-str k)
                             ", or draw " (pr-str col) " on " (pr-str k)
                             " in a layer of its own.")
                        {:caller caller :columns cols :conflicts (vec hits)}))))))

(defn- series-colour-type
  "`{:color-type :categorical}` where the key column the pivot invents
   would otherwise be read as a continuous colour, and `nil` where it
   would not.

   `tc/pivot->longer` reads a column name that looks like a number as
   one, so a wide table of years gives an `:int64` key column. The
   column holds column names whatever its type, and a colour infers
   continuous or categorical from the type, so the years were drawn as
   a gradient. The pivot knows what the column holds and says so here.

   Written only where the column is numeric, so an ordinary series
   carries no `:color-type`, and only where the writer has said nothing
   about the colour's type in the leaf's mapping or the layer's."
  [leaf-mapping layer-mapping pivoted label group-key]
  (when (and (= :color group-key)
             (not (contains? leaf-mapping :color-type))
             (not (contains? (or layer-mapping {}) :color-type))
             (let [col (get pivoted label)]
               (and col (not (contains? #{:string :keyword}
                                        (dtype/elemwise-datatype col))))))
    {:color-type :categorical}))

(defn- series-in
  "The aesthetics of mapping `m` that hold a series."
  [m]
  (filterv #(series-mapping (get m %)) series-aesthetics))

(defn- pivot-mapping
  "Pivot the series written in `m` out of `data`. Returns `{:data
   pivoted :values {aesthetic column} :label key-column :cols [...]}`."
  [caller data m]
  (let [ks (series-in m)
        specs (into {} (map (fn [k] [k (series-mapping (get m k))])) ks)
        pairs? (next ks)
        label (if pairs?
                (or (first (remove #(= % default-series-label) (map :as (vals specs))))
                    default-series-label)
                (:as (get specs (first ks))))
        ds (coerce-dataset data)
        _ (check-series! caller ds m)
        ;; Each value column has the column type its series' columns
        ;; share, whatever dtype the pivot gives it: `LocalDate` beside
        ;; `Instant` pivots to `:object` and is still temporal, as the
        ;; layers drawing each column read it. Read before the pivot,
        ;; from the dtypes, and here rather than where a series is
        ;; written: a series faceted by its own key is a facet over its
        ;; columns, which draws each on an axis of its own and is never
        ;; pivoted. Columns reading as different types are an error
        ;; (`resolve/column-type`), and an `:object` column of the series
        ;; is reported as such a column is on its own. Series in pairs
        ;; are read one axis at a time.
        value-column-of (fn [k] (if pairs? (get series-pair-value-columns k) series-value-column))
        series-types (into {}
                           (keep (fn [k]
                                   (when-let [t (resolve/column-type ds {k (:cols (get specs k))} k)]
                                     [(value-column-of k) t])))
                           ks)
        ;; Tagged before the pivot, so each pivoted row carries the
        ;; data row it was made from: both columns of row r carry r, as
        ;; both panels of a facet over columns do (`impl/rowid`).
        tagged (rowid/tag ds)
        pivoted (if pairs?
                  (pivot-series-pairs tagged (:x specs) (:y specs))
                  (pivot-series tagged (get specs (first ks))))
        ;; The key column holds column names, and a message about it --
        ;; grouping by it, in `impl.plan` -- names the columns written.
        ;; Column metadata travels with the column through row selection.
        tag {:plotje/series-of (vec (mapcat :cols (vals specs)))
             :plotje/series-key label}
        pivoted (reduce (fn [ds c]
                          (if-let [col (get ds c)]
                            (assoc ds c (vary-meta col merge tag
                                                   (when-let [t (series-types c)]
                                                     {:plotje/series-type t})))
                            ds))
                        pivoted
                        (cons label (series-value-columns)))
        ;; The value column, read through the scale the writer gave the
        ;; series, if any: `:from` rather than `:column`, so that a
        ;; series reading through a scale names the invented column as a
        ;; plain one does. The axis title and the colours are not made
        ;; here: the plan titles an axis by the columns drawn on it, and
        ;; the draft colours the layers of a panel, both reading the
        ;; record the pivot leaves (`series-record`), as they do for
        ;; one-column layers.
        value-mapping (fn [k]
                        (let [col (if pairs?
                                    (get series-pair-value-columns k)
                                    series-value-column)
                              sc (:scale (get specs k))]
                          (if (nil? sc) col {:from col :scale sc})))]
    {:data pivoted
     :values (into {} (map (fn [k] [k (value-mapping k)])) ks)
     :label label
     ;; Whether the writer named the key column with `:as`; a name the
     ;; pivot chose titles no legend.
     :named? (not= label default-series-label)
     :cols (vec (mapcat :cols (vals specs)))
     ;; The columns each aesthetic's series reads, for the record the
     ;; pivot leaves (`series-record`).
     :axis-cols (into {} (map (fn [k] [k (:cols (get specs k))])) ks)}))

(defn- series-record
  "What a pivot leaves behind for whoever asks which columns a pivoted
   leaf or layer draws on an axis (`series-columns`), as
   `{aesthetic {:from value-column :columns [...]}}`. The pivoted data
   holds the value column and none of the columns it was made from, and
   an axis is shared by the columns the writer named."
  [pv]
  (into {}
        (for [[k cols] (:axis-cols pv)]
          [k {:from (mapping-source (get (:values pv) k))
              :columns (vec cols)}])))

(defn- layer-series-caller
  [l]
  (let [t (:layer-type l)]
    (if (keyword? t) (str "pj/lay-" (name t)) "pj/lay")))

(declare drawn-on-side?)

(defn- layer-reads-aesthetic?
  "Whether a layer of `leaf` reads a mapping on the axis `a` -- so whether
   a series there reaches it (rule 2: a series reaches a layer only on an
   aesthetic the layer reads, as a plain column does). Not where its stat
   computes what it draws on `a` (`stat/computes`: a histogram's count on
   `:y`), not for a rug on an axis its `:side` draws no tick on, and not
   for a layer placed in the drawing area, which reads drawing units.

   The rug is a special case for one layer type, as in `panel-axes-read`;
   the general form is a declaration on `register!` of the axes a layer
   type reads."
  [leaf layer a]
  (let [own (or (:mapping layer) {})
        lt (:layer-type layer)
        info (cond (and (keyword? lt) (not= :infer lt)) (layer-type/lookup lt)
                   (map? lt) lt)
        mark (or (:mark own) (:mark info))]
    (cond
      (= :drawing-area (:in own)) false
      ;; On its side, a layer reads what is named on `:y` -- the column
      ;; moves to `:x` and the stat computes the other axis -- so a
      ;; series on `:y` reaches a histogram there, as `{:y :a}` does.
      (drawn-on-side? leaf) (= :y a)
      ;; Asked of the mappings as the pivot leaves them, a series read
      ;; as its value column: the written-out form,
      ;; `{:series [...] :as :measure}`, names no column until then, and
      ;; a bar naming no `:y` counts.
      (let [as-pivoted (fn [mp]
                         (into {} (map (fn [[k v]] [k (if (series-mapping v) series-value-column v)]))
                               mp))]
        (try (layer-computes (update layer :mapping as-pivoted)
                             (as-pivoted (or (:mapping leaf) {}))
                             (:data leaf) a)
             (catch Exception _ nil))) false
      (= :rug mark) (let [side (or (:side own)
                                   (when (and (some? (mapping-source (:y own)))
                                              (not (contains? own :x)))
                                     :y)
                                   :x)]
                      (or (= :both side) (= side a)))
      :else true)))

(defn- series-spec
  "The series of a mapping's series values, `{aesthetic {:cols [...] :as
   label}}`, for telling whether two layers draw the same series."
  [m]
  (into {} (keep (fn [[k v]] (when-let [s (series-mapping v)] [k s]))) m))

(defn- effective-series
  "The series a layer of `leaf` draws, as `{aesthetic value}`: on each
   aesthetic, its own mapping's value, and the leaf's where the layer
   writes nothing there -- scope, as for any mapping -- where that value
   is a series and the layer reads the aesthetic (`layer-reads-aesthetic?`).
   A layer writing its own value for the aesthetic does not get the
   leaf's series. Series in pairs, one on `:x` and one on `:y`, reach a
   layer reading both axes, and no other."
  [leaf layer]
  (let [m (or (:mapping leaf) {})
        own (or (:mapping layer) {})
        scoped (into {}
                     (for [a series-aesthetics
                           :let [v (if (contains? own a) (get own a) (get m a))]
                           :when (series-mapping v)]
                       [a v]))
        read (into {} (filter (fn [[a _]] (layer-reads-aesthetic? leaf layer a))) scoped)]
    (if (and (next scoped) (not= (count read) (count scoped)))
      {}
      read)))

(defn- own-column-on?
  "Whether `layer`'s own mapping names a column of the data it reads, or
   a series, on the axis `a`. A written value, such as a label's
   `{:x 2.0}`, names no column."
  [leaf layer a]
  (let [own (or (:mapping layer) {})
        v (get own a)]
    (or (some? (series-mapping v))
        (and (contains? own a)
             (let [src (mapping-source v)
                   data (or (:data layer) (:data leaf))
                   cols (when data (try (set (tc/column-names (coerce-dataset data)))
                                        (catch Exception _ nil)))]
               (and (some? src)
                    (if cols (contains? cols src) (resolve/column-ref? src))))))))

(declare facet-named-columns)

(defn- within-own-data
  "What a layer with data of its own is given of `add`, the series
   `give-panel-series` gives it: the columns its data holds. A series
   keeps the columns there, and is left out where fewer than two
   remain -- the layer then reads the panel's column, as a layer naming
   none does. A pair of series keeps the pairs whose two columns are
   there. In 0.19.0 such a layer read the panel's first column, and
   given a column its data lacks, the `lay-*` call reported an error."
  [layer add]
  (let [names (try (set (tc/column-names (coerce-dataset (:data layer))))
                   (catch Exception _ nil))
        cols-of resolve/series-columns]
    (cond
      (nil? names) add

      (and (cols-of (:x add)) (cols-of (:y add)))
      (let [kept (filterv (fn [[x y]] (and (names x) (names y)))
                          (map vector (cols-of (:x add)) (cols-of (:y add))))]
        (cond (= (count kept) (count (cols-of (:x add)))) add
              (next kept) {:x (mapv first kept) :y (mapv second kept)}
              :else {}))

      :else
      (into {}
            (keep (fn [[a v]]
                    (let [cs (cols-of v)
                          kept (when cs (filterv names cs))]
                      (cond (nil? cs) [a v]
                            (= kept cs) [a v]
                            (next kept) [a kept]))))
            add))))

(defn- give-panel-series
  "A leaf whose layers naming no column on an axis are given, as a
   series, every column the panel draws there, where it draws several:
   `(-> data (pj/lay-line :t [:a :b]) pj/lay-point)` and
   `(-> data (pj/lay-line :t :a) (pj/lay-line :t :b) pj/lay-point)` both
   draw the points of `:a` and `:b`, coloured by column, as the lines
   are. Where the leaf's own mapping names a column or a series on an
   axis, that reaches the layers by scope, and nothing is given there.

   The panel's columns are those named by the layers that draw rows of
   the leaf's data: not a rule or a band, drawn once from written
   values (`written-place-layer?`), and not a layer with data of its
   own, whose columns are not in the leaf's. One such layer's series is
   given as written. Where several layers name columns on both axes,
   what is given is every pair of columns they draw, as a pair of series
   -- `(pj/lay-line :a :t)` beside `(pj/lay-line :b :u)` gives `[:a :b]`
   on `:x` with `[:t :u]` on `:y` -- so the layer naming none is drawn
   where each of them is, under the same legend entries.

   A layer is given a series on the axes it reads from the panel
   (`panel-axes-read`) and reads at all (`layer-reads-aesthetic?`), as a
   plain column would be given: on both axes, the pairs; on one, every
   column the panel draws there.

   A leaf split into a cell per column (a facet over columns, or the
   leaf `expand-facet-node` pivots before splitting it, marked
   `::spans-cells`) holds the layers of several panels, so there the
   first layer naming a series gives it; each cell gives its own panel's
   columns when it is elaborated.

   Each layer then pivots its own dataset (`pivot-leaf-series`)."
  [leaf]
  (let [m (or (:mapping leaf) {})
        layers (vec (or (:layers leaf) []))
        open (filterv #(not (or (series-mapping (get m %))
                                (some? (mapping-source (get m %)))))
                      series-aesthetics)
        ;; A layer already pivoted from the leaf's rows -- a cell's own
        ;; layer, elaborated once with its composite and drafted again
        ;; -- names the value column; its series is in its record. The
        ;; leaf's data is as written then, so the series' columns are
        ;; there to pivot.
        written (fn [l a]
                  (or (when (::leaf-pivot l)
                        (get-in l [:plotje/series-columns a :columns]))
                      (get (:mapping l) a)))
        cols-of (fn [l a]
                  (when (own-column-on? leaf l a)
                    (let [w (written l a)]
                      (or (resolve/series-columns w)
                          (some-> (mapping-source w) vector)))))
        spans-cells? (or (::spans-cells leaf)
                         (seq (facet-named-columns (:facet leaf))))
        drawers (filterv (fn [l]
                           (and (not (written-place-layer? l))
                                (or (nil? (:data l)) (::leaf-pivot l))
                                (some #(own-column-on? leaf l %) open)))
                         layers)
        first-series (fn [ls]
                       (into {}
                             (for [a open
                                   :let [l (first (filter #(own-column-on? leaf % a) ls))
                                         v (when l (written l a))]
                                   :when (series-mapping v)]
                               [a v])))
        axis-cols (into {}
                        (for [a open]
                          [a (vec (distinct (mapcat #(cols-of % a) drawers)))]))
        varying (filterv #(next (axis-cols %)) open)
        reads-from-panel? (fn [l a]
                            (and (contains? (set (panel-axes-read leaf l)) a)
                                 (layer-reads-aesthetic? leaf l a)))
        ;; Each layer's pairs: its own columns zipped where it names a
        ;; series on both axes, and otherwise each of its columns on one
        ;; axis with each of the panel's on the other, where it reads
        ;; that axis. A layer computing what it draws on an axis -- a
        ;; histogram's count -- draws no pair.
        pairs (when (= 2 (count varying))
                (vec (distinct
                      (mapcat (fn [l]
                                (let [ox (cols-of l :x)
                                      oy (cols-of l :y)
                                      xs (or ox (when (reads-from-panel? l :x) (axis-cols :x)))
                                      ys (or oy (when (reads-from-panel? l :y) (axis-cols :y)))]
                                  (if (and ox oy (= (count ox) (count oy)))
                                    (map vector ox oy)
                                    (for [x xs y ys] [x y]))))
                              drawers))))
        panel (cond
                spans-cells? (first-series layers)
                (< (count drawers) 2) (first-series drawers)
                :else (into {} (for [a varying] [a (axis-cols a)])))
        paired (when (and (not spans-cells?) (>= (count drawers) 2) (seq pairs))
                 {:x (mapv first pairs) :y (mapv second pairs)})]
    (if (empty? panel)
      leaf
      (assoc leaf :layers
             (mapv (fn [l]
                     (let [own (or (:mapping l) {})
                           ;; A rule or a band is drawn once, from
                           ;; written values, so it is given no series:
                           ;; pivoted, it was drawn once per column.
                           axes (filterv #(and (not (written-place-layer? l))
                                               (contains? panel %)
                                               (not (contains? own %))
                                               (reads-from-panel? l %))
                                         series-aesthetics)
                           add (cond-> (if (and paired (= [:x :y] axes))
                                         paired
                                         (select-keys panel axes))
                                 (and (some? (:data l)) (not (::leaf-pivot l)))
                                 (->> (within-own-data l)))]
                       ;; Marked, so that a Note words its advice for
                       ;; a series only where the writer wrote one
                       ;; (`written-series?`).
                       (if (seq add)
                         (vary-meta (assoc l :mapping (merge own add))
                                    assoc ::given-series true)
                         l)))
                   layers)))))

(defn- written-series?
  "Whether a layer of a leaf, or the leaf's own mapping, draws a series
   the writer wrote, rather than one `give-panel-series` gave a layer
   naming no column."
  [leaf-mapping layers]
  (boolean (or (seq (series-in (or leaf-mapping {})))
               (some #(and (seq (series-in (or (:mapping %) {})))
                           (not (::given-series (meta %))))
                     layers))))

(defn- check-invented-columns!
  "Throw where a layer drawing no series names a column that another
   layer's series invents -- the value column, `:value`, or the key
   column, `:series` -- and its data does not hold. Each layer pivots its
   own dataset, so a layer drawing no series reads its data as written,
   where those columns do not exist. The message names the two spellings
   that draw the series in that layer: the axis left out, so that the
   layer is given the series (`give-panel-series`, or scope from the
   pose), or the series written again on the layer. `effs` are the
   layers' `effective-series`, aligned with `layers`."
  [leaf layers effs]
  (let [invented (into {}
                       (for [[l eff] (map vector layers effs)
                             :when (seq eff)
                             :let [spec (series-spec eff)
                                   ks (vec (keys spec))
                                   pairs? (next ks)
                                   owner (if (every? #(series-mapping (get (:mapping l) %)) ks)
                                           (layer-series-caller l)
                                           "the pose")
                                   key-col (if pairs?
                                             (or (first (remove #(= % default-series-label)
                                                                (map :as (vals spec))))
                                                 default-series-label)
                                             (:as (get spec (first ks))))]
                             [col what] (cons [key-col "key column"]
                                              (for [k ks]
                                                [(if pairs?
                                                   (get series-pair-value-columns k)
                                                   series-value-column)
                                                 "value column"]))]
                         [col {:what what :owner owner :spec spec}]))]
    (when (seq invented)
      (doseq [[l eff] (map vector layers effs)
              :when (empty? eff)
              :let [ds (or (:data l) (:data leaf))
                    names (when ds (try (set (tc/column-names (coerce-dataset ds)))
                                        (catch Exception _ nil)))]
              :when names
              [k v] (or (:mapping l) {})
              :let [src (mapping-source v)]
              :when (and (some? src) (not (map? src)) (not (vector? src))
                         (not (contains? names src))
                         (contains? invented src))]
        (let [{:keys [what owner spec]} (invented src)
              caller (layer-series-caller l)
              [a {:keys [cols]}] (first spec)
              other ({:x :y :y :x} a)
              own-other (mapping-source (get (:mapping l) other))
              left-out (if (and (some? own-other) (not= other k))
                         (str "(" caller " " (pr-str own-other) ")")
                         (str "a bare " caller))
              again (str "(" caller " "
                         (if (= :y a)
                           (str (if (some? own-other) (pr-str own-other) ":x-column") " " (pr-str cols))
                           (str (pr-str cols)
                                (when (some? own-other) (str " " (pr-str own-other)))))
                         ")")]
          (throw (ex-info (str caller " names " (pr-str src) " on " (pr-str k) ", the " what
                               " that the series " (pr-str cols) " of " owner " pivots into."
                               " Each layer pivots its own data, and this layer draws no"
                               " series, so it reads its data as written, which has no column "
                               (pr-str src) ". To draw the series in this layer too, leave "
                               (pr-str a) " out of it -- " left-out " -- or write the series"
                               " on it again: " again ".")
                          {:caller caller :aesthetic k :column src :series cols})))))))

(defn check-series-leaf!
  "Throw where the series of a leaf cannot be pivoted together with the
   rest of each layer's mapping: the pose's own mapping naming a column
   its series consumes, or a layer drawing a series -- its own, or the
   pose's by scope -- whose mapping names one of the series' columns on
   another aesthetic, where the pivoted rows would have no such column.
   Run by every `lay-*` call on a leaf, so the call that makes the
   conflict is the one that reports it, and by the draft."
  [leaf]
  (let [leaf (give-panel-series leaf)
        m (or (:mapping leaf) {})
        pose-ks (series-in m)
        cols (vec (mapcat #(:cols (series-mapping (get m %))) pose-ks))
        consumed (set cols)
        layers (or (:layers leaf) [])
        effs (mapv #(effective-series leaf %) layers)
        ;; The pose's own mapping, where a layer draws the pose's series
        ;; -- or where no layer is written, and the pose draws it.
        pose-drawn? (and (seq pose-ks)
                         (or (empty? layers)
                             (some (fn [eff] (some #(= (get eff %) (get m %)) pose-ks)) effs)))
        hits (when pose-drawn?
               (vec (for [[k v] (apply dissoc m pose-ks)
                          :let [src (mapping-source v)]
                          :when (and (not (map? src)) (consumed src))]
                      ["this pose's mapping" k src])))]
    (when (seq hits)
      (let [[what k col] (first hits)]
        (throw (ex-info (str what " names " (pr-str col) " on " k ", a column that"
                             " a series on this pose has already read: the series"
                             " pivots " (pr-str cols) " into a key column and a"
                             " value column, so the rows it draws have no column "
                             (pr-str col) ". To draw " (pr-str col) " as well, name"
                             " it in a lay-* call that draws no series -- such a layer"
                             " reads the data as written -- or drop the mapping that"
                             " names it.")
                        {:columns cols :conflicts hits}))))
    ;; The pose's mapping naming, on another aesthetic, a column that a
    ;; layer's own series reads: named as the pose's, which wrote it.
    (doseq [[l eff] (map vector layers effs)
            :when (seq eff)
            :let [cols (vec (distinct (mapcat #(:cols (series-mapping %)) (vals eff))))
                  consumed (set cols)
                  from-pose (apply dissoc m (concat (keys (or (:mapping l) {}))
                                                    (keys eff)
                                                    (series-in m)))
                  [k col] (first (for [[k v] from-pose
                                       :let [src (mapping-source v)]
                                       :when (and (not (map? src)) (consumed src))]
                                   [k src]))]
            :when col]
      (throw (ex-info (str "this pose's mapping names " (pr-str col) " on " k
                           ", a column that the series " (pr-str cols) " of "
                           (layer-series-caller l) " reads: the series pivots "
                           (pr-str cols) " into a key column and a value column,"
                           " so the rows that layer draws have no column "
                           (pr-str col) ". Name another column on " k
                           " in the pose's mapping, or write " (pr-str {k col})
                           " on the layers that draw no series.")
                      {:columns cols :conflicts [["this pose's mapping" k col]]})))
    (doseq [[l eff] (map vector layers effs)
            :when (seq eff)
            :let [ds (or (:data l) (:data leaf))]
            :when ds]
      (check-series! (layer-series-caller l) ds
                     (let [mm (merge-mappings m (:mapping l))]
                       (merge (apply dissoc mm (series-in mm)) eff))))
    (check-invented-columns! leaf layers effs)))

(declare note-columns-of-different-size! names-another-column?)

(def ^:dynamic *quiet-ancestor-pivots*
  "True while `elaborate` reads a cell of a composite with its
   ancestors' layers beside its own. What it writes into those layers is
   not kept, and the draft pivots their series again, so their pivots
   print nothing here: a cell reports each drop and each Note once."
  false)

(defn pivot-leaf-series
  "A leaf whose series are pivoted: the columns a series reads become a
   key column and a value column, and the mapping that drew the series
   names those two instead -- the key column on `:color`, or on `:group`
   where that mapping writes `:color` itself, so the series stay
   separate marks either way.

   Each layer whose mapping, after scope, holds a series pivots its own
   dataset: its own `:data`, else the leaf's. A series on the leaf's
   mapping reaches every layer below it that writes no value of its own
   there and reads that aesthetic (`effective-series`, rule 2); a
   series on a layer is that layer's; a layer naming no column is
   given, as a series, every column the panel's layers draw on an axis
   it reads, where they draw several (`give-panel-series`). A layer
   drawing no series reads its dataset as written.

   Layers reading the same dataset with the same series share one
   pivot. Where every layer reading the leaf's data draws the same
   series, the leaf's data is pivoted once and the leaf carries the
   pivot's record (`:plotje/series-columns`); otherwise the leaf's data
   stays as written, and each layer drawing a series carries its pivoted
   rows as its `:data`, marked `::leaf-pivot` -- rows of the leaf's
   data, which a facet splits and a legend orders as the leaf's own --
   with its own record. The two give the same plot: one shared pivot is
   the form every layer agreeing takes. Checked first by
   `check-series-leaf!`.

   `leaf` carries its full context, as `elaborate-leaf` receives it.
   Idempotent: a pivoted leaf names no series that is not drawn."
  [leaf]
  (check-series-leaf! leaf)
  (let [leaf (give-panel-series leaf)
        leaf-mapping (or (:mapping leaf) {})
        layers (vec (or (:layers leaf) []))
        wide (:data leaf)
        no-data (fn [k]
                  (ex-info (str "A pose reads several columns on " (pr-str k)
                                " as series and has no data to pivot. Pass"
                                " the data to the lay-* call, or put it on"
                                " the pose with pj/pose.")
                           {:aesthetic k}))
        ;; The key column's legend lists the columns, so it is titled
        ;; only where the writer named the key column with `:as`, or
        ;; titled the legend (`legend-titled?`). A `:shape` reading the
        ;; key column is the same legend, and is untitled with it.
        ;; `scope` is the mapping above `m` where the series reached `m`
        ;; from it: whether that mapping writes a `:color` decides, as
        ;; `m`'s own does, whether the key column goes on `:group`.
        rewrite (fn [m {:keys [data values label named?]} outer scope]
                  (let [cm (merge scope m)
                        ;; A `:color` that sets only a scale names no
                        ;; colour, so the key column takes that scale.
                        scale-only (let [c (:color cm)]
                                     (when (and (map? c) (nil? (mapping-source c)))
                                       c))
                        group-key (if (and (contains? cm :color) (not scale-only))
                                    :group
                                    :color)
                        untitled (fn [k v]
                                   (if (or named? (legend-titled? leaf cm k))
                                     v
                                     {:from label :scale {:label ""}}))
                        keyed (cond
                                scale-only (cond-> (assoc scale-only :from label)
                                             (not (or named? (legend-titled? leaf cm :color)))
                                             (update :scale #(assoc (or (as-scale-spec %) {})
                                                                    :label "")))
                                (= :color group-key) (untitled :color label)
                                :else label)
                        m (cond-> m
                            (= label (:shape cm)) (assoc :shape (untitled :shape (:shape cm))))]
                    (merge (apply dissoc m (series-in m))
                           values {group-key keyed}
                           (series-colour-type (or outer m) (when outer m) data label group-key))))
        effs (mapv #(effective-series leaf %) layers)
        reads-leaf (vec (keep-indexed (fn [i l] (when (nil? (:data l)) i)) layers))
        leaf-specs (distinct (map #(series-spec (effs %)) reads-leaf))
        pose-ks (series-in leaf-mapping)
        pose-spec (series-spec (select-keys leaf-mapping pose-ks))
        ;; An ancestor's layer that writes a series of its own -- one
        ;; added to a composite, read in each cell -- is pivoted with
        ;; the cell's data, never written onto the cell
        ;; (`elaborate`), so the cell's data stays as written there.
        ancestor-series? (some #(and (::ancestor (meta (layers %)))
                                     (seq (series-in (:mapping (layers %)))))
                               reads-leaf)
        shared (cond
                 (and (empty? reads-leaf) (seq pose-spec) wide) pose-spec
                 (and (= 1 (count leaf-specs)) (seq (first leaf-specs))
                      (not ancestor-series?))
                 (first leaf-specs))
        ;; The columns of a series share an axis as the layers of a
        ;; panel do, so the same Note is due before they are pivoted
        ;; into one value column, where the columns can no longer be
        ;; told apart. A layer beside the series, naming another column
        ;; on that axis, is counted here too: after the pivot the series
        ;; is one column, `:value`, which names nothing the writer
        ;; wrote.
        wide-cols (when wide (set (tc/column-names (coerce-dataset wide))))
        beside-of (fn [k]
                    (when wide
                      (distinct
                       (for [i reads-leaf
                             :let [l (layers i)]
                             :when (not= :drawing-area (:in (:mapping l)))
                             ;; A rule or a band reads no row of the
                             ;; column it names (`rule-columns-not-drawn`).
                             :when (not (written-place-layer? l))
                             :let [c (mapping-source (get (:mapping l) k))]
                             :when (and c (not (vector? c)) (wide-cols c))]
                         c))))
        ;; One Note per axis, over the columns of every series drawn
        ;; from the leaf's data there and the columns beside them --
        ;; an ancestor's layers aside while their pivots are quiet
        ;; (`*quiet-ancestor-pivots*`).
        _ (when wide
            (let [noted (cond->> reads-leaf
                          *quiet-ancestor-pivots* (remove #(::ancestor (meta (layers %)))))
                  specs (distinct (remove empty? (cons (when (empty? reads-leaf) pose-spec)
                                                       (map #(series-spec (effs %)) noted))))]
              (doseq [k [:x :y]
                      :let [cols (distinct (mapcat #(get-in % [k :cols]) specs))]
                      :when (seq cols)
                      ;; Listed in the order the layers are written --
                      ;; each layer's series, or the column it names
                      ;; beside one -- which is the order the axis title
                      ;; and the legend list them in, so the Note names
                      ;; the columns as the plot does.
                      :let [held (set (concat cols (beside-of k)))
                            written (distinct
                                     (concat (when (empty? reads-leaf) (get-in pose-spec [k :cols]))
                                             (mapcat (fn [i]
                                                       (or (seq (get-in (series-spec (effs i)) [k :cols]))
                                                           (let [c (mapping-source (get (:mapping (layers i)) k))]
                                                             (when (and c (not (vector? c))
                                                                        (not (written-place-layer? (layers i))))
                                                               [c]))))
                                                     reads-leaf)))
                            ordered (distinct (concat (filter held written) (concat cols (beside-of k))))]]
                (note-columns-of-different-size!
                 k
                 (mapv #(vector % wide) ordered)
                 (cons leaf-mapping (map :mapping layers))
                 (written-series? leaf-mapping layers)))))
        ;; One pivot per dataset and series.
        pivots (atom {})
        pivot (fn [caller ds m]
                (let [k [(System/identityHashCode ds) (series-spec (select-keys m (series-in m)))]]
                  (or (get @pivots k)
                      (let [pv (pivot-mapping caller ds m)]
                        (swap! pivots assoc k pv)
                        pv))))
        ;; The mapping a layer draws its series with: the leaf's beneath
        ;; its own, with the series it draws and no other.
        drawn-mapping (fn [l eff]
                        (let [mm (merge-mappings leaf-mapping (:mapping l))]
                          (merge (apply dissoc mm (series-in mm)) eff)))
        own-pivot (fn [l eff]
                    (let [own (or (:mapping l) {})
                          ds (or (:data l) wide
                                 (throw (no-data (first (keys eff)))))
                          pv (binding [defaults/*report-removed-rows?*
                                       (and defaults/*report-removed-rows?*
                                            (not (and *quiet-ancestor-pivots*
                                                      (::ancestor (meta l)))))]
                               (pivot (layer-series-caller l) ds (drawn-mapping l eff)))
                          inherited? (some #(not (contains? own %)) (keys eff))]
                      (cond-> (assoc l
                                     :data (:data pv)
                                     :mapping (rewrite (merge own eff) pv leaf-mapping
                                                       (when inherited? leaf-mapping))
                                     :plotje/series-columns (series-record pv))
                        (nil? (:data l)) (assoc ::leaf-pivot true))))]
    (if shared
      (let [pose-shared? (= shared pose-spec)
            pv (pivot (if pose-shared?
                        "pj/pose"
                        (layer-series-caller (layers (first reads-leaf))))
                      (or wide (throw (no-data (first (keys shared)))))
                      (if pose-shared?
                        leaf-mapping
                        (drawn-mapping (layers (first reads-leaf))
                                       (effs (first reads-leaf)))))
            reads-leaf? (set reads-leaf)]
        (-> leaf
            (assoc :data (:data pv)
                   :plotje/series-columns (series-record pv))
            (cond-> pose-shared? (assoc :mapping (rewrite leaf-mapping pv nil nil)))
            (assoc :layers
                   (vec (map-indexed
                         (fn [i l]
                           (cond
                             ;; A layer with data of its own pivots that
                             ;; data, where it draws a series.
                             (not (reads-leaf? i))
                             (if (seq (effs i)) (own-pivot l (effs i)) l)

                             (seq (series-in (:mapping l)))
                             (update l :mapping rewrite pv leaf-mapping nil)

                             :else l))
                         layers)))))
      (assoc leaf :layers
             (mapv (fn [l eff]
                     (if (seq eff)
                       (own-pivot l eff)
                       ;; A layer drawing no series reads its dataset as
                       ;; written, so the leaf's series is no mapping of
                       ;; its: the aesthetic it does not read (rule 2) is
                       ;; written `nil`, as an explicit `nil` erases a
                       ;; mapping from above.
                       (let [own (or (:mapping l) {})
                             unread (into {} (for [k pose-ks
                                                   :when (not (contains? own k))]
                                               [k nil]))]
                         (cond-> l
                           (seq unread) (assoc :mapping (merge own unread))))))
                   layers effs)))))

(defn- layer-axis-draws
  "What a layer of `leaf` draws on `axis`, for comparing the layers that
   share its panel: `{:computes c}` where its stat computes what it draws
   there (a count or a density on `:y`, `stat/computes`),
   `{:column c :columns cs :type t}` for a column (`resolve/column-type`),
   `cs` being the columns of the data as written that `c` stands for --
   a series' columns, where the layer draws a series, with `:series`
   naming them -- or nil where the layer draws a written value there or
   nothing."
  [leaf layer axis]
  (let [leaf-mapping (or (:mapping leaf) {})
        data (coerce-dataset (or (:data layer) (:data leaf)))
        computed (layer-computes layer leaf-mapping (:data leaf) axis)
        src (mapping-source (get (merge leaf-mapping (:mapping layer)) axis))]
    (cond
      computed {:computes computed}
      (and src data (contains? (set (tc/column-names data)) src))
      (let [m (merge leaf-mapping (:mapping layer))
            ;; A type the writer gave with `:x-type` or `:y-type` is the
            ;; type the axis reads, as the one function reads it. (A
            ;; categorical scale written on the mapping is not read here:
            ;; the plan does not yet place the numbers of such a column
            ;; among another layer's categories.)
            cols (series-columns leaf layer axis src)]
        (cond-> {:column src :columns cols :type (resolve/column-type data m axis)}
          (not= cols [src]) (assoc :series (series-title cols))
          ;; A column with no values has the dtype tech.ml.dataset gives
          ;; missing values, not a type of its own (`resolve/column-phrase`),
          ;; so it does not disagree with another layer's column.
          (resolve/no-values? data src) (assoc :no-values true))))))

(def ^:private small-share-of-axis
  "The part of a shared axis below which a column counts as drawn flat:
   a column whose own extent is less than one twentieth of the axis."
  1/20)

(defn- note-columns-of-different-size!
  "Print a Note where numeric columns drawn together on `axis` differ so
   much in size that one of them takes less than `small-share-of-axis`
   of it -- highway mileage beside the model year, drawn as a flat band
   at the foot of an axis that runs to 2008.

   The columns share the axis because the layers of a pose share its
   panel, or because a series names them together, and the picture is
   seldom the one meant.

   The Note belongs to the inference of the axis's extent: it reports
   what fitting one linear axis to these columns gives. So it is
   printed only where that inference runs -- not where the axis has a
   `:domain` specified, where no extent is fitted, nor under a log
   scale, where the columns are not compared on a linear axis
   (`mappings` are every mapping that could carry either). It reads the
   data and the scale specified for the axis, nothing else.

   `col->data` holds each column with the dataset it is read from, as
   `[column dataset]` pairs in the order the Note lists them: the order
   the layers are written, which the axis title and the legend follow.
   `series?` says the columns are named together as a series, so the
   Note suggests a facet over those columns written in place of the
   series."
  [axis col->data mappings series?]
  (let [scale-of (fn [m] (let [v (get m axis)] (when (map? v) (:scale v))))
        settled? (some (fn [m] (let [sc (scale-of m)]
                                 (or (= :log sc)
                                     (and (map? sc) (or (contains? sc :domain)
                                                        (= :log (:type sc)))))))
                       mappings)
        extents (for [[col data] col->data
                      :let [ds (coerce-dataset data)
                            vs (when ds (filter number? (col-values ds col)))]
                      :when (seq vs)]
                  [col (double (reduce min vs)) (double (reduce max vs))])]
    (when (and (not settled?) (next extents))
      (let [lo (reduce min (map second extents))
            hi (reduce max (map #(nth % 2) extents))
            span (- hi lo)
            flat (filter (fn [[_ a b]] (and (< a b) (< (- b a) (* small-share-of-axis span))))
                         extents)
            fmt (fn [v] (if (== v (Math/rint v)) (str (long v)) (format "%.3g" v)))]
        (when (seq flat)
          (println (str "Note: the " axis " axis holds "
                        (str/join ", " (map (fn [[c a b]] (str (pr-str c) " (" (fmt a) " to " (fmt b) ")"))
                                            extents))
                        ", which together span " (fmt lo) " to " (fmt hi) ", so "
                        (str/join " and " (map (comp pr-str first) flat))
                        (if (next flat) " are each" " is")
                        " drawn within a small part of it. To give each column an"
                        " axis of its own, draw a panel per column: "
                        (if series?
                          (str "name the columns in a facet in place of the series"
                               " -- (pj/facet pose "
                               (pr-str {axis (mapv first extents)})
                               "), where no layer of the pose names a column on "
                               axis ".")
                          (str "(pj/facet pose "
                               (pr-str {axis (mapv first extents)}) ").")))))))))

(defn check-shared-panel!
  "Report layers of a leaf that share its one panel and disagree about
   what an axis holds.

   The layers of a pose share its panel, so each axis is one scale for
   all of them. Columns of different kinds on one axis -- a category
   beside a number -- cannot be placed on one scale, and drawing them
   anyway placed the numbers as category places: an error, naming the
   layers and the two ways to separate panels. A count or a density
   beside a column on `:y` can be placed, and so can a count beside a
   density, but the axis then reads in two units: a Note, with the same
   advice. Numeric columns of very different
   size can be placed too, and one of them is then drawn flat: a Note
   (`note-columns-of-different-size!`)."
  [leaf]
  (let [;; A rule or a band reads no row, and beside layers that do its
        ;; columns are either the panel's or not read at all
        ;; (`rule-columns-not-drawn`), so it has nothing to disagree
        ;; about.
        layers (let [ls (:layers leaf)
                     drawers (remove written-place-layer? ls)]
                 (if (seq drawers) drawers ls))
        caller layer-series-caller
        ;; A facet over the columns of a series is written in place of
        ;; the series, as `note-columns-of-different-size!` words it: a
        ;; series draws its columns on one panel.
        advice (fn [axis draws]
                 (let [cols (vec (distinct (mapcat :columns draws)))]
                   (str " To draw them on separate panels, give each its own pose"
                        " and arrange the poses with pj/arrange"
                        (when (next cols)
                          (if (some :series draws)
                            (str ", or name the columns in a facet in place of the series -- (pj/facet pose "
                                 (pr-str {axis cols}) "), where no layer of the pose names a column on "
                                 axis)
                            (str ", or split the pose over the columns: (pj/facet pose "
                                 (pr-str {axis cols}) ")")))
                        ".")))]
    (when (next layers)
      (doseq [axis [:x :y]
              :let [draws (keep (fn [l] (when-let [d (layer-axis-draws leaf l axis)]
                                          (assoc d :caller (caller l))))
                                layers)
                    columns (filter #(and (:column %) (not (:no-values %))) draws)
                    stats (filter :computes draws)
                    describe (fn [d] (str (:caller d) " draws "
                                          (if (:column d)
                                            (str (if (:series d)
                                                   (str "the series " (:series d))
                                                   (pr-str (:column d)))
                                                 " (" (name (:type d)) ")")
                                            (str "a " (name (:computes d))))))]]
        (cond
          (next (distinct (map :type columns)))
          (throw (ex-info (str "The layers of this pose share one panel, and on " axis
                               " they draw columns of different kinds: "
                               (str/join ", " (map (comp describe first) (vals (group-by :type columns)))) ". "
                               "One axis cannot place "
                               (str/join " and " (map {:categorical "categories" :numerical "numbers"
                                                       :temporal "dates"}
                                                      (distinct (map :type columns))))
                               " together."
                               (when (= #{:categorical :numerical} (set (map :type columns)))
                                 (str " To read the numeric column as categories on this"
                                      " axis, set " (if (= :x axis) ":x-type" ":y-type")
                                      " :categorical on its layer."))
                               (advice axis columns))
                          {:axis axis :draws (vec draws)}))

          (and (seq stats) (seq columns))
          (println (str "Note: the layers of this pose share one panel, and on " axis " "
                        (str/join ", " (map describe (concat (take 1 stats) (take 1 columns))))
                        ", so the axis reads in two units."
                        (advice axis nil)))

          ;; A count beside a density: both computed, and not alike.
          (next (distinct (map :computes stats)))
          (println (str "Note: the layers of this pose share one panel, and on " axis " "
                        (str/join ", " (map (comp describe first)
                                            (vals (group-by :computes stats))))
                        ", so the axis reads in two units."
                        (when (some #{:count} (map :computes stats))
                          (str " To draw a histogram as a density, write"
                               " {:normalize :density} on its layer."))
                        (advice axis nil)))

          ;; Not where a series has been pivoted into its value column:
          ;; `pivot-leaf-series` printed the Note for it, naming the
          ;; columns as written. Nor for a layer placed in the drawing
          ;; area, whose values are drawing units and not a column of
          ;; the axis.
          (and (next (distinct (map :column columns)))
               (= [:numerical] (distinct (map :type columns)))
               (not-any? #{series-value-column} (map :column columns)))
          (note-columns-of-different-size!
           axis
           ;; In the order the layers are written, as the Note
           ;; `pivot-leaf-series` prints for a series lists them.
           (reduce (fn [acc [c _ :as pair]]
                     (if (some #(= c (first %)) acc) acc (conj acc pair)))
                   []
                   (for [l layers
                         :when (not= :drawing-area (:in (:mapping l)))
                         :let [d (layer-axis-draws leaf l axis)]
                         :when (:column d)]
                     [(:column d) (or (:data l) (:data leaf))]))
           (cons (:mapping leaf) (map :mapping layers))
           false))))))

(defn panel-facet-call
  "The `pj/facet` call that writes panel aesthetic `k` -- `:col` or
   `:row`, or the retired `:facet-col` / `:facet-row` -- with `v`, as a
   message shows it: `(pj/facet pose :drv)` across,
   `(pj/facet pose {:row :drv})` down. One form for both messages that
   report a panel aesthetic written on a layer."
  [k v]
  (if (#{:row :facet-row} k)
    (str "(pj/facet pose {:row " (pr-str v) "})")
    (str "(pj/facet pose " (pr-str v) ")")))

(defn report-panel-aesthetic-on-layer
  "Report a panel aesthetic written on a layer.

   `:row` and `:col` send a distinction to panels, and a facet
   multiplies the whole leaf rather than one layer of it, so a panel
   aesthetic on a layer names a division the draft cannot build. It is
   reported here rather than dropped, which is what a mapping key with
   no reading used to do."
  [layer-mapping]
  (let [panel-keys (filter layer-mapping [:col :row])]
    (when (seq panel-keys)
      (throw (ex-info (str "A panel aesthetic " (vec panel-keys) " was written on a"
                           " layer. A facet divides every layer of the pose, so"
                           " write it on the pose: "
                           (panel-facet-call (first panel-keys)
                                             (get layer-mapping (first panel-keys)))
                           ", or put it in the pose's mapping.")
                      {:layer-mapping layer-mapping
                       :panel-aesthetics (vec panel-keys)}))))
  layer-mapping)

(defn unread-positions
  "The `:x` and `:y` that a pose in `pose`'s tree writes in its own
   `:mapping` and that nothing below it reads. Returns `[[path k] ...]`,
   `path` the pose's `:poses` indices from the root.

   - A composite's: where each cell, or a pose between, maps its own --
     on its mapping, or on every one of its own layers, which is where a
     `lay-*` call naming columns keeps them (Rule C6 in `pose_rules.clj`).
     Read on the cells as written, before the layers of the poses above
     are fitted into them: a facet over columns writes on its composite
     the column its layers share, and those layers, fitted into the
     cells, name that column themselves.
   - A cell's: where every layer drawn on it names another column there.
     Read on the tree `fit-layers` has placed the layers in, as the
     draft draws it: a layer still on a pose reaches every cell below
     that pose, and a cell no layer reaches draws a chosen one, which
     reads the mapping."
  [pose]
  (letfn [(reaches? [node k]
            (cond (nil? node) false
                  (contains? (:mapping node) k) false
                  (composite? node) (boolean (some #(reaches? % k) (:poses node)))
                  ;; A leaf with no layer draws an inferred one, which
                  ;; reads the mapping; so does a layer naming no `k`.
                  :else (or (empty? (:layers node))
                            (boolean (some #(not (contains? (:mapping %) k))
                                           (:layers node))))))
          (walk [node path above]
            (if (composite? node)
              (concat
               (for [k [:x :y]
                     ;; A scale written with no column names nothing
                     ;; to draw; it reaches each cell's own column.
                     :when (and (some? (mapping-source (get (:mapping node) k)))
                                (not-any? #(reaches? % k) (:poses node)))]
                 [path k])
               (mapcat (fn [i child]
                         (walk child (conj path i) (into above (:layers node))))
                       (range) (:poses node)))
              ;; A cell: its own mapping and the layers drawn on it --
              ;; its own, and those still on the poses above it. A layer
              ;; naming the column the cell names draws it, and so does
              ;; a layer whose series reads it.
              (let [layers (into (vec above) (:layers node))]
                (for [k [:x :y]
                      :let [col (mapping-source (get (:mapping node) k))
                            ;; The cell's columns: those of its series,
                            ;; or its one column.
                            cols (set (or (resolve/series-columns (get (:mapping node) k)) [col]))]
                      :when (and (some? col)
                                 (seq layers)
                                 (every? #(let [v (get (:mapping %) k)]
                                            (and (contains? (:mapping %) k)
                                                 (not (cols (mapping-source v)))
                                                 (not (some cols (resolve/series-columns v)))))
                                         layers))]
                  [path k]))))]
    (vec (walk pose [] []))))

(defn report-unread-positions!
  "Warn about an `:x` or `:y` that a pose writes and nothing below it
   reads (`unread-positions`). `pj/pose` writes the pose's own mapping,
   and a cell that maps its own `:x` or `:y`, or whose layers each name
   another column there, leaves it undrawn, so without this the write
   changes nothing and says nothing.

   `which` is `:composites` or `:leaves`, asked at different moments,
   both after the facets are expanded into cells: a composite before
   the layers above the cells are fitted into them, a cell after."
  [pose which]
  (doseq [[path k] (unread-positions pose)
          :let [node (get-in pose (mapcat (fn [i] [:poses i]) path))
                col (pr-str (mapping-source (get-in node [:mapping k])))]
          :when (= which (if (composite? node) :composites :leaves))]
    (println
     (cond
       (composite? node)
       (str "Warning: a composite pose maps " k " to " col
            ", and every cell below it names its own " k
            ", on its mapping or on its layers, so it is not drawn."
            " To change the columns of the cells,"
            " arrange them anew: (pj/arrange data [{:x :a :y :b} {:x :c :y :d}]).")
       (:plotje/facet-cell node)
       ;; A cell a facet made: the facet, not a pose's mapping, wrote
       ;; the column.
       (str "Warning: a panel of the facet draws " col " on " k
            ", and every layer drawn on it names its own " k
            ", so " col " is not drawn. To draw it, add a layer that"
            " names no " k " -- for example (pj/lay-point pose).")
       :else
       ;; The layers of a pose share one panel, and a layer naming a
       ;; column of its own draws that column there. Nothing is added
       ;; for the pose's column, so it is said.
       (str "Warning: a pose maps " k " to " col
            ", and every layer drawn on it names its own " k
            ", so " col " is not drawn. To draw it, add a layer that"
            " names no " k " -- for example (pj/lay-point pose) -- or"
            " remove " k " from the pose's mapping."))))
  pose)

;; ---- Sharing and chrome decided from the listed cells ----
;;
;; Provisional (PR #61; Rule 1 agreed 2026-10-09): cells that are the
;; parts of one declared split share each axis they can, and an axis
;; they share on one column is ticked and titled once, as a facet does.
;; Both are read from the listed pose, so cells written by hand and cells
;; generated by `expand-variation` draw the same picture. A written
;; `:share-scales`, `:grid-axis-titles` or per-cell `:suppress-*` wins.

(defn default-share-axes
  "The axes the cells of a composite do share by default -- two or more
   cells draw one column there (or count one column), and the cells of
   each bucket agree on the kind of scale. Sharing is
   by column, so cells reading different columns on an axis keep their
   own extents, and an axis where every cell draws a column of its own
   is not in the default: written out, the default changes nothing and
   draws no message (`warn-share-scales-without-effect!`). An axis the
   cells cannot share is left alone, with no message: the writer did
   not ask for it."
  [composite]
  (let [subtree (vec (remove :plotje/empty-cell (resolve-tree composite)))]
    (set (filter (fn [axis]
                   (try (validate-share-bucket-compatibility! subtree {axis :same-column})
                        (boolean (some #(next (:pairs %))
                                       (share-buckets subtree axis :same-column)))
                        (catch clojure.lang.ExceptionInfo _ false)))
                 [:x :y]))))

(defn share-spec
  "How a composite's cells share each axis, as the map
   `defaults/share-scales-spec` describes: the written `:share-scales`
   (in `:opts`, or at the top of a hand-built composite), or -- where
   none is written and the cells are the parts of one declared split --
   every axis they can share, each column on its own. Read by
   `shared-axis-groups` and by `infer-chrome`, so the domains and the
   chrome agree."
  [pose]
  (cond
    (contains? (:opts pose) :share-scales) (defaults/share-scales-spec (get-in pose [:opts :share-scales]))
    (contains? pose :share-scales) (defaults/share-scales-spec (:share-scales pose))
    (declared-split? pose) (zipmap (default-share-axes pose) (repeat :same-column))
    :else {}))

(defn share-axes
  "The axes a composite's cells share in some way -- the axes
   `share-spec` names."
  [pose]
  (set (keys (share-spec pose))))

(defn- axis-column
  "The column a cell draws along `axis` of the page (`data-axis`), as
   `leaf-columns` gives it, with a series read as the columns written: a
   cell pivoted on its own names the value column the pivot invented,
   read through its record (`series-columns`), and a cell beside it
   names the series as written, and the two draw the same columns. Nil
   where the cell draws none."
  [leaf axis]
  (let [a (data-axis leaf axis)
        c (get (leaf-columns leaf) a)]
    (cond
      (sequential? c) (vec c)
      (some? c) (let [cs (series-columns leaf nil a c)]
                  (if (= cs [c]) c (vec cs))))))

(defn unanimous-column
  "The column every cell of `leaves` draws along `axis` of the page, or
   nil where they do not all draw the same one -- a series counting as
   its columns (`axis-column`). Cells left empty do not vote. Read along
   the page (`data-axis`), as the sharing is, because the title it
   decides is drawn there: under a flip the column on a cell's `:y` is
   titled along the bottom."
  [leaves axis]
  (let [cols (map #(axis-column % axis)
                  (remove :plotje/empty-cell leaves))]
    (when (and (seq cols) (every? some? cols) (apply = cols))
      (first cols))))

(defn- infer-axis-chrome
  "Where the cells all draw one column on an axis, that axis is titled
   once beside the grid (`:grid-axis-titles`). On a shared axis, a cell
   drops its tick labels where a cell with rows below it (x) or to its
   left (y) shares that axis with it (`share-buckets`: the same
   column, the same count, or what `:share-scales` puts together) --
   read from where the
   layout places the cells, so a row, a column, a grid and a matrix are
   treated alike: a facet ticks its outer panels, a scatter plot matrix
   ticks its bottom row and left column. An axis left free keeps its
   ticks in every cell, since each cell has its own scale. A cell left
   empty draws nothing and is skipped. A written `:grid-axis-titles` is
   kept as written; a cell's own `:suppress-*` options win over the
   inferred ones. A cell below or beside counts only where it lines up:
   the same extent across (x) or down (y).

   The cells whose y tick labels are dropped here, and not by an option
   the cell wrote, are recorded on the composite as
   `:plotje/y-ticks-inferred-off`, a set of paths. Whether a cell draws
   a legend of its own is known only once the cell is planned, so the
   compositor gives the tick labels back to a recorded cell whose
   neighbour at the left draws a legend between the two panels
   (`compositor/keep-ticks-beside-a-legend`)."
  [composite]
  (if (contains? composite :grid-axis-titles)
    composite
    (let [spec (share-spec composite)
          leaves (resolve-tree composite)
          ;; The buckets each cell is in on a shared axis, by path: two
          ;; cells one scale draws are in a bucket together -- the same
          ;; column, the same count, or what the share spec puts
          ;; together (`share-buckets`, which the domains are shared
          ;; by).
          buckets (into {}
                        (for [[axis how] spec]
                          [axis (reduce (fn [m [i {:keys [pairs]}]]
                                          (reduce (fn [m [_ leaf]]
                                                    (update m (:path leaf) (fnil conj #{}) i))
                                                  m pairs))
                                        {}
                                        (map-indexed vector (share-buckets leaves axis how)))]))
          together? (fn [axis a b]
                      (boolean (some (get-in buckets [axis (:path a)] #{})
                                     (get-in buckets [axis (:path b)] #{}))))
          ;; A shared axis every cell draws the same thing on -- one
          ;; column, which a cell's layers may name where its mapping
          ;; does not, or one count -- is titled once as well.
          live-leaves (remove :plotje/empty-cell leaves)
          one-key? (fn [axis]
                     (let [ks (map #(keys (share-key-buckets [%] axis)) live-leaves)]
                       (and (contains? spec axis)
                            (seq ks)
                            (every? #(and (= 1 (count %)) (some? (first %))) ks)
                            (apply = ks))))
          once-x? (or (unanimous-column leaves :x) (one-key? :x))
          once-y? (or (unanimous-column leaves :y) (one-key? :y))
          rects (compute-layout composite [0 0 1000 1000])
          live (vec (for [leaf live-leaves]
                      {:rect (rects (:path leaf)) :path (:path leaf)}))
          ;; Only a cell in the same column of the grid -- the same
          ;; horizontal extent -- carries ticks a cell above it can read;
          ;; a wider panel below, whose axis does not line up, does not.
          same? (fn [a b] (< (Math/abs (- (double a) (double b))) 1e-6))
          below? (fn [[x y w _] [x2 y2 w2 _]]
                   (and (> y2 y) (same? x x2) (same? w w2)))
          left? (fn [[x y _ h] [x2 y2 _ h2]]
                  (and (< x2 x) (same? y y2) (same? h h2)))
          column-of axis-column
          by-path (into {} (map (juxt :path identity)) live-leaves)
          ;; A cell drops its title where the cell that keeps its tick
          ;; labels -- below it (x) or at its left (y), sharing the axis
          ;; -- draws the same column, so the title is drawn once, at
          ;; the ticks. An axis whose cells all draw one column is
          ;; titled beside the grid instead (`once-x?`, `once-y?`).
          titled-there? (fn [leaf axis other]
                          (let [col (column-of leaf axis)]
                            (and (some? col) (= col (column-of (by-path (:path other)) axis)))))
          ;; Only the nearest live cell below (x) or at the left (y) is
          ;; the one a reader reads a panel against: a cell further away
          ;; drawing the same column does not keep ticks for this one
          ;; when the cell between draws another scale. A panel of
          ;; `:coord :fixed` is sized by its data, so it does not line
          ;; up with its neighbour, and keeps its ticks.
          fixed? #(= :fixed (get-in % [:opts :coord]))
          nearest (fn [leaf axis pred key-fn]
                    (let [rect (rects (:path leaf))
                          cands (filter #(pred rect (:rect %)) live)
                          n (when (seq cands) (apply min-key key-fn cands))]
                      (when (and n (together? axis leaf n)
                                 (not (fixed? leaf))
                                 (not (fixed? (by-path (:path n)))))
                        [n])))
          ;; The tick labels go with the title: a cell drops them only
          ;; where its title is drawn elsewhere too -- the neighbour draws
          ;; the same column, or the axis is titled beside the grid -- or
          ;; where the cell names no column there, as a count axis. Under
          ;; `:all`, a cell drawing another column than its neighbour
          ;; keeps its numbers beside its title.
          ticks-there? (fn [leaf axis once? others]
                         (and (seq others)
                              (or once?
                                  (some #(titled-there? leaf axis %) others)
                                  (nil? (column-of leaf axis)))))
          chrome (fn [leaf]
                   (let [x-below (nearest leaf :x below? #(second (:rect %)))
                         y-left (nearest leaf :y left? #(- (first (:rect %))))]
                     (cond-> {}
                       (or once-x? (some #(titled-there? leaf :x %) x-below))
                       (assoc :suppress-x-label true)
                       (ticks-there? leaf :x once-x? x-below) (assoc :suppress-x-ticks true)
                       (or once-y? (some #(titled-there? leaf :y %) y-left))
                       (assoc :suppress-y-label true)
                       (ticks-there? leaf :y once-y? y-left) (assoc :suppress-y-ticks true))))]
      (cond-> (reduce (fn [c leaf]
                        (let [ch (when-not (:plotje/empty-cell leaf) (chrome leaf))]
                          (if (seq ch)
                            (cond-> (update-in c (vec (interleave (repeat :poses) (:path leaf)))
                                               update :opts #(merge ch %))
                              (and (:suppress-y-ticks ch)
                                   (not (contains? (:opts leaf) :suppress-y-ticks)))
                              (update :plotje/y-ticks-inferred-off (fnil conj #{}) (:path leaf)))
                            c)))
                      composite
                      leaves)
        (or once-x? once-y?)
        (assoc :grid-axis-titles (cond-> #{} once-x? (conj :x) once-y? (conj :y)))))))

(defn- cell-grid
  "The cells of a composite as rows of cells, for the two shapes strips
   are drawn against: a flat list of cells (a row, or a column under
   `:vertical`), and rows of cells under a vertical root, as
   `pj/arrange` builds them. Nil for any other shape."
  [composite]
  (let [ps (:poses composite)
        leafish? #(not (:poses %))
        dir (or (get-in composite [:layout :direction]) :horizontal)]
    (cond
      (= :matrix dir) nil
      (every? leafish? ps) (if (= :vertical dir) (mapv vector ps) [(vec ps)])
      (and (= :vertical dir)
           (every? #(and (seq (:poses %)) (every? leafish? (:poses %))) ps)
           (apply = (map #(count (:poses %)) ps)))
      (mapv (comp vec :poses) ps))))

(defn- label-each-cell
  "A composite whose cells all filter the data, with each cell labelled
   on its own, as the panels of a facet are, by the values its filter
   holds that the others' do not all hold -- for cells no row or column
   of a grid labels: a list wrapped onto rows with `:cols`, its last row
   short, or a grid whose rows and columns share no value. Drawn as a
   strip above the cell (`:plotje/strip-label`, read by `leaf->draft`).
   Any other composite is returned as it is. A value is printed as
   `:strip-labels` (`strip-mode`) says (`defaults/strip-text`)."
  [composite strip-mode]
  (let [leaves (vec (remove :plotje/empty-cell (resolve-tree composite)))
        where-of #(or (:plotje/where %) {})
        common (apply clojure.set/intersection (map (comp set where-of) leaves))
        key-order (vec (distinct (mapcat (comp keys where-of) leaves)))
        label-of (fn [leaf]
                   (let [m (into {} (clojure.set/difference (set (where-of leaf)) common))]
                     (when (seq m)
                       (facet-label (keep #(when (contains? m %)
                                             (let [v (m %)]
                                               (defaults/strip-text
                                                strip-mode %
                                                (if (set? v)
                                                  (str/join ", " (map facet-value-label (sort-by str v)))
                                                  (facet-value-label v)))))
                                          key-order)))))]
    (if (and (< 1 (count leaves)) (every? :plotje/where leaves))
      (reduce (fn [c leaf]
                (if-let [lbl (label-of leaf)]
                  (update-in c (vec (interleave (repeat :poses) (:path leaf)))
                             update :opts assoc :plotje/strip-label lbl)
                  c))
              composite
              leaves)
      composite)))

(defn- infer-strips
  "Strips read from the filters the cells draw (`:plotje/where`, kept by
   `elaborate`): a column of cells is labelled by the filter values all
   its cells hold in common, and a row likewise, leaving out the values
   every cell holds -- so a row of species cells is labelled by species,
   and a grid by one value across the top and the other down the side.
   Labels are formatted as a facet's are (`facet-label`).

   In a grid -- several rows and several columns of cells, none empty or
   drawn on its side -- a side the filters do not label is labelled by
   the column the cells draw on its axis, where every cell of a grid
   column draws one `:x` column and they differ across the grid (the
   matrix's strips), and likewise rows by `:y` -- but only where the
   other side is labelled too, by its columns or its filters, so the
   grid is a crossing; the cells then drop that axis title, which the
   strip carries. A single row or column of cells
   told apart by their columns gets no strip: its axis titles name them.
   A written `:grid-strip-labels` is kept. A filter value is printed as
   `:strip-labels` (`strip-mode`) says (`defaults/strip-text`)."
  [composite strip-mode]
  (if (contains? composite :grid-strip-labels)
    composite
    (if-let [grid (cell-grid composite)]
      (let [where-of #(or (:plotje/where %) {})
            entries #(set (where-of %))
            all-cells (apply concat grid)
            common (apply clojure.set/intersection (map entries all-cells))
            key-order (vec (distinct (mapcat (comp keys where-of) all-cells)))
            ;; A filter value that is a set keeps the rows of any of
            ;; its members, and is labelled by them: each formatted as a
            ;; category is, in the order the data holds them where the
            ;; composite carries the data, joined by a comma. Printed
            ;; whole it read `#{"4" "f"}`.
            value-label (fn [k v]
                          (if (set? v)
                            (let [order (data-category-order (:data composite) [k])
                                  rank (fn [x] (or (first (keep-indexed
                                                           (fn [i o] (when (same-value? o x) i))
                                                           order))
                                                   (count order)))]
                              (str/join ", " (map facet-value-label
                                                  (sort-by (juxt rank str) v))))
                            v))
            label (fn [cells]
                    (let [m (into {} (clojure.set/difference
                                      (apply clojure.set/intersection (map entries cells))
                                      common))]
                      (when (seq m)
                        (facet-label (keep #(when (contains? m %)
                                              (defaults/strip-text
                                               strip-mode %
                                               (facet-value-label (value-label % (m %)))))
                                           key-order)))))
            n-rows (count grid)
            n-cols (count (first grid))
            col-labels (when (> n-cols 1)
                         (mapv (fn [ci] (label (map #(nth % ci) grid))) (range n-cols)))
            row-labels (when (> n-rows 1)
                         (mapv label grid))
            ;; The matrix's strips: the column each grid column draws on
            ;; `:x`, and each grid row on `:y`.
            flat? (every? #(not (:poses %)) (:poses composite))
            path-of (fn [r c] (if flat?
                                (if (= 1 n-rows) [c] [r])
                                [r c]))
            by-path (into {} (map (juxt :path identity)) (resolve-tree composite))
            leaf-at (fn [r c] (by-path (path-of r c)))
            ;; A margin of a matrix -- a cell naming a column on one axis
            ;; only, drawn on its side, or the empty corner -- stands in
            ;; the grid too: it names no column on the other axis, and
            ;; does not vote there (`axis-labels`).
            margin? (fn [l] (or (:plotje/empty-cell l)
                                (and (= :flip (get-in l [:opts :coord]))
                                     (= 1 (count (leaf-columns l))))))
            regular? (and (> n-rows 1) (> n-cols 1)
                          (every? (fn [[r c]]
                                    (let [l (leaf-at r c)]
                                      (and l (or (margin? l)
                                                 (nil? (get-in l [:opts :coord]))))))
                                  (for [r (range n-rows) c (range n-cols)] [r c])))
            axis-labels (fn [axis groups]
                          ;; A cell naming no column on the axis -- the
                          ;; matrix's diagonal, drawing one column's
                          ;; density -- does not vote.
                          (let [named (fn [g] (set (keep #(let [l (apply leaf-at %)]
                                                            (when-not (margin? l)
                                                              (get (leaf-columns l) axis)))
                                                         g)))
                                cols (mapv (fn [g] (let [cs (named g)]
                                                     (when (= 1 (count cs))
                                                       (first cs))))
                                           groups)
                                ;; A group naming no column on the axis --
                                ;; margins only, or the matrix's `nil`
                                ;; row, whose cells draw one column's
                                ;; count on `:x` -- is labelled by nothing.
                                names-none? (fn [g] (empty? (named g)))]
                            (when (and (every? (fn [[g c]] (or (some? c) (names-none? g)))
                                               (map vector groups cols))
                                       (< 1 (count (distinct (remove nil? cols)))))
                              (mapv #(some-> % defaults/fmt-name) cols))))
            x-columns (when (and regular? (not-any? some? col-labels))
                        (axis-labels :x (for [c (range n-cols)] (for [r (range n-rows)] [r c]))))
            y-columns (when (and regular? (not-any? some? row-labels))
                        (axis-labels :y (for [r (range n-rows)] (for [c (range n-cols)] [r c]))))
            ;; Columns are named by strips only on a crossing: the other
            ;; side is labelled too, by its columns or by its filters, so
            ;; each cell reads as its grid column's label against its
            ;; row's. Elsewhere an aligned axis is titled once, as a
            ;; shared axis is (`infer-axis-chrome`).
            x-strips (when (or y-columns (some some? row-labels)) x-columns)
            y-strips (when (or x-columns (some some? col-labels)) y-columns)
            labels (cond-> {}
                     (some some? col-labels) (assoc :col-labels col-labels)
                     (some some? row-labels) (assoc :row-labels row-labels)
                     x-strips (assoc :col-labels x-strips)
                     y-strips (assoc :row-labels y-strips))
            suppress (cond-> {}
                       x-strips (assoc :suppress-x-label true)
                       y-strips (assoc :suppress-y-label true))
            ;; Strips naming the columns on one axis, and on the other a
            ;; row (or a column) of cells drawing one column, as beside
            ;; a matrix's margins: that column is titled once, at the
            ;; row's first cell (the column's last), as one axis is.
            one-column? (fn [axis cells]
                          (= 1 (count (set (keep #(let [l (apply leaf-at %)]
                                                    (when-not (margin? l)
                                                      (get (leaf-columns l) axis)))
                                                 cells)))))
            suppress-at (fn [r cc]
                          (cond-> suppress
                            (and x-strips (not y-strips) (pos? cc)
                                 (one-column? :y (for [c (range n-cols)] [r c])))
                            (assoc :suppress-y-label true)
                            (and y-strips (not x-strips) (< r (dec n-rows))
                                 (one-column? :x (for [rr (range n-rows)] [rr cc])))
                            (assoc :suppress-x-label true)))
            cells (for [r (range n-rows) cc (range n-cols)] [r cc])]
        (cond-> composite
          (seq labels) (assoc :grid-strip-labels labels)
          (empty? labels) (label-each-cell strip-mode)
          (some #(seq (apply suppress-at %)) cells)
          (as-> c (reduce (fn [c [r cc]]
                            (update-in c (vec (interleave (repeat :poses) (path-of r cc)))
                                       update :opts #(merge (suppress-at r cc) %)))
                          c
                          cells))))
      (label-each-cell composite strip-mode))))

(defn infer-chrome
  "An elaborated composite with its chrome written in, where its cells
   are the parts of one declared split: the once-only axis titles and
   ticks (`infer-axis-chrome`) and the strips naming each cell's part
   of the data (`infer-strips`); where its cells are asked to share an
   axis with `:share-scales`, the axis titles and ticks. Anything
   written is kept. `strip-mode` is `:strip-labels` (`defaults/strip-text`)."
  ([composite] (infer-chrome composite nil))
  ([composite strip-mode]
   (cond
     (declared-split? composite)
     (-> composite
         infer-axis-chrome
         (infer-strips strip-mode))

    ;; Cells carrying data of their own that are asked to share an axis
    ;; draw it on one scale, so it is titled once and ticked on the
    ;; outer cells, as the parts of one split are.
     (or (contains? (:opts composite) :share-scales)
         (contains? composite :share-scales))
     (infer-axis-chrome composite)

     :else composite)))

(defn infer-nested-chrome
  "`composite` with the chrome of each composite nested below its root
   written in as `infer-chrome` writes the root's -- a facet over
   columns placed as a cell of an arrangement is drawn as it is drawn
   alone: its axis titles once, its ticks on the outer cells, its
   strips. A nested composite's strips and axis titles are drawn in
   bands beside its block (`compositor/strip-nested-titles`). The cells
   whose y tick labels it drops are recorded on the root
   (`:plotje/y-ticks-inferred-off`), by their paths from the root."
  ([composite] (infer-nested-chrome composite nil))
  ([composite strip-mode]
   (let [off (atom #{})]
     (letfn [(walk [p path]
               (if (seq (:poses p))
                 (update p :poses
                         (fn [cs]
                           (vec (map-indexed
                                 (fn [i c]
                                   (let [cpath (conj path i)
                                         c (if (seq (:poses c)) (infer-chrome c strip-mode) c)]
                                     (swap! off into (map #(into cpath %))
                                            (:plotje/y-ticks-inferred-off c))
                                     (walk (dissoc c :plotje/y-ticks-inferred-off) cpath)))
                                 cs))))
                 p))]
       (let [walked (walk composite [])]
         (cond-> walked
           (seq (deref off)) (update :plotje/y-ticks-inferred-off (fnil into #{}) (deref off))))))))

;; ---- Expansion of a variation into listed cells ----

(declare expand-variation*)

(defn expand-variation
  "A pose with cells generated from a variation, written as the listed
   pose they expand to. Provisional prototype (step 7 of the PR #61
   plan; the verb and whether this is published are open).

   - A column of the data -- `:species` -- is a category: one cell per
     value the column holds, in the order the data holds them, each the
     full data with a written row filter, `{:where {:species v}}`.
   - `{:x [:a :b]}` or `{:y [...]}` names columns: one cell per column,
     each writing its column on that axis, as `pj/pose` would.
   - `{:col c :row r}` crosses two categories into a grid, a row per
     value of `r`; a combination the data does not hold is a filter that
     keeps no rows, which draws as an empty cell.

   The cells inherit the pose's data, mapping and layers, as cells of a
   composite do, so they are the parts of one declared split: they share
   each axis they can, and an axis they share on one column is ticked
   and titled once, and each is labelled in a strip by the value its
   filter keeps (`share-axes`, `infer-chrome`), as cells written by
   hand would be. The expansion adds only one drawing area for the cells."
  [pose variation]
  (let [listed (expand-variation* pose variation)]
    (cond-> listed
      (seq (default-share-axes listed)) (assoc-in [:opts :align-panels] true))))

(defn- expand-variation*
  [pose variation]
  (let [ds (coerce-dataset (:data pose))
        ;; A category is one column, or several united into a compound
        ;; key -- one value per combination the data holds, in the order
        ;; the data holds them.
        ;; A category may be written in full, as the mapping holds it
        ;; -- `{:column :cyl :scale {:domain [..]}}` -- and its cells
        ;; are then listed in the order the `:domain` specifies
        ;; (`panel-order`).
        values (fn [k written]
                 (let [col (mapping-source written)]
                   (panel-order k col identity
                                (if (sequential? col)
                                  (vec (distinct (apply map vector (map ds col))))
                                  (vec (distinct (ds col))))
                                (panel-domain written))))
        where-of (fn [written v]
                   (let [col (mapping-source written)]
                     (if (sequential? col) (zipmap col v) {col v})))]
    (cond
      (and (map? variation) (or (contains? variation :col) (contains? variation :row)))
      (let [{c :col r :row} variation
            cvs (if c (values :col c) [nil])
            rvs (if r (values :row r) [nil])
            cell (fn [cv rv]
                   {:where (cond-> {}
                             c (merge (where-of c cv))
                             r (merge (where-of r rv)))})]
        (assoc pose
               :layout {:direction :vertical}
               :poses (vec (for [rv rvs]
                             {:layout {:direction :horizontal}
                              :poses (vec (for [cv cvs] (cell cv rv)))}))))

      (map? variation)
      (let [[k cols] (first variation)]
        (-> pose
            (update :mapping #(not-empty (dissoc % k)))
            (assoc :layout {:direction :horizontal}
                   :poses (vec (for [c cols] {:mapping {k c}})))))

      :else
      (let [vs (values :col variation)]
        ;; One row in a vertical stack, the shape `pj/arrange` builds,
        ;; which the strips are drawn against.
        (assoc pose
               :layout {:direction :vertical}
               :poses [{:layout {:direction :horizontal}
                        :poses (vec (for [v vs]
                                      {:where (where-of variation v)}))}])))))

;; ---- A facet by category as the cells it means ----
;;
;; A regular split is drawn as one plan (`collapse-regular-split`), so
;; nothing draws through this; it states what a facet means, and the
;; facet laws are tested against it.

(defn expand-facets
  "A leaf whose mapping writes `:col` or `:row`, as the listed pose its
   facet expands to: `:col` alone is a row of cells, `:row` alone a
   column of them, both a grid with an empty cell for each combination
   the data does not hold. The facet's
   `:share-scales` stays where it is, on the listed pose. Any other
   pose is returned as it is -- a composite, a leaf with no data of its
   own, a grid naming one column on both sides, and a facet wrapped by
   `:grid-cols` or `:grid-rows`, which needs a strip over each cell."
  [pose]
  (let [m (:mapping pose)
        c (mapping-source (:col m))
        r (mapping-source (:row m))
        opts (or (:opts pose) {})]
    (if (or (composite? pose)
            (not (or c r))
            (nil? (:data pose))
            ;; A column on both sides keeps one cell per value on the
            ;; diagonal; one filter map cannot say "this value and that",
            ;; so such a grid stays one plan as written.
            (and c r (some (set (if (sequential? c) c [c]))
                           (if (sequential? r) r [r])))
            (:grid-cols opts)
            (:grid-rows opts))
      pose
      (let [;; The series is pivoted first, on the leaf (infer, pivot,
            ;; then expand): the cells then filter the long table, and
            ;; no layer reaches them reading a series.
            base (-> pose
                     pivot-leaf-series
                     (update :mapping #(not-empty (dissoc % :col :row))))
            ;; Each facet as the mapping holds it, so an order of panels
            ;; specified there is the order of the listed cells.
            c (when c (:col m))
            r (when r (:row m))
            variation (cond (and c r) {:col c :row r}
                            r {:row r}
                            :else {:col c})]
        (expand-variation base variation)))))

;; ---- A regular split drawn as one plan ----
;;
;; The listed cells are what a facet means; for a regular split -- cells
;; that differ only in which values of the facet columns they keep -- one
;; plan is how it is drawn: the facet layout reserves the axis margins
;; once, draws "no data" panels and fits many panels, which composing
;; one plan per cell does not yet. So a facet and the same cells written
;; by hand take the same path.

(defn collapse-regular-split
  "A composite whose cells are a regular split of its data, as the
   faceted leaf that draws it in one plan; any other pose as it is.

   Regular: the composite holds the data and writes no strips or axis
   titles of its own; each cell carries only a `:where` of single
   values; and the cells keep exactly the values the data holds for the
   facet columns, in the order the data holds them -- one row of cells
   by `:col`, one column by `:row`, or a grid by both, with every
   combination present, as `expand-variation` writes it. A written
   `:share-scales` is kept in the faceted leaf's options, where the
   facet plan reads it."
  [pose]
  (let [grid (when (composite? pose) (cell-grid pose))
        cells (vec (apply concat grid))
        n-rows (count grid)
        n-cols (count (first grid))]
    (if-not (and (> (count cells) 1)
                 (some? (:data pose))
                 (not (contains? pose :grid-strip-labels))
                 (not (contains? pose :grid-axis-titles))
                 (every? #(and (map? (:where %))
                               (seq (:where %))
                               (= #{:where} (set (keys %)))
                               (not-any? set? (vals (:where %))))
                         cells))
      pose
      (let [ds (coerce-dataset (:data pose))
            ks (vec (keys (:where (first cells))))
            in-data? (every? (set (tc/column-names ds)) ks)
            values (fn [cols]
                     (if (= 1 (count cols))
                       (vec (distinct (ds (first cols))))
                       (vec (distinct (apply map vector (map ds cols))))))
            kept (fn [cols cs]
                   (mapv #(let [w (:where %)]
                            (if (= 1 (count cols)) (w (first cols)) (mapv w cols)))
                         cs))
            same-keys? (every? #(= (set ks) (set (keys (:where %)))) cells)
            ;; In a grid, the keys that hold one value down each column,
            ;; and those that hold one value along each row.
            constant-in? (fn [k groups]
                           (every? #(let [vs (map (fn [cell] (get (:where cell) k)) %)]
                                      (every? (fn [v] (same-value? (first vs) v)) vs))
                                   groups))
            columns (for [ci (range n-cols)] (map #(nth % ci) grid))
            col-ks (filterv #(constant-in? % columns) ks)
            row-ks (filterv #(constant-in? % grid) ks)
            facet (cond
                    (not (and in-data? same-keys?)) nil
                    (= 1 n-rows)
                    (when (same-values? (values ks) (kept ks cells)) {:col ks})
                    (= 1 n-cols)
                    (when (same-values? (values ks) (kept ks cells)) {:row ks})
                    (and (seq col-ks) (seq row-ks)
                         (= (set ks) (into (set col-ks) row-ks))
                         (empty? (filter (set col-ks) row-ks))
                         (same-values? (values col-ks) (kept col-ks (first grid)))
                         (same-values? (values row-ks) (kept row-ks (map first grid))))
                    {:col col-ks :row row-ks})
            one-or-many (fn [cols] (if (= 1 (count cols)) (first cols) cols))
            written (cond (contains? (:opts pose) :share-scales) (get-in pose [:opts :share-scales])
                          (contains? pose :share-scales) (:share-scales pose))]
        (if-not facet
          pose
          (cond-> (-> pose
                      (dissoc :poses :layout :share-scales)
                      (update :mapping #(cond-> (or % {})
                                          (:col facet) (assoc :col (one-or-many (:col facet)))
                                          (:row facet) (assoc :row (one-or-many (:row facet)))))
                      (update :opts #(not-empty (dissoc % :share-scales :align-panels))))
            (some? written) (assoc-in [:opts :share-scales] written)))))))

;; ---- A facet over columns: the `:facet` node (provisional) ----
;;
;; `pj/facet` keeps a facet that holds columns under the pose's `:facet`
;; (categories go in the mapping). Drawing expands it into listed cells:
;; a part holding categories gives a cell per value, filtered by `:where`;
;; a part holding columns gives a cell per column, writing it; a grid
;; crosses a `:col` part with a `:row` part. `nil` in a vector of columns
;; leaves that cell without a column on that axis -- a margin.

(defn- facet-part-categories?
  "True of a part of a facet node written in full as a mapping value
   naming a column of categories: `{:column :cyl}`, or the `{:from :cyl
   :scale {:domain [..]}}` that `pj/scale` writes."
  [part]
  (and (map? part) (some? (some #(find part %) [:column :from]))))

(defn- facet-part-items
  "The cells one part of a facet node asks for, each a map of the
   `:where` it keeps and the `:mapping` it writes. `k` is the panel
   aesthetic the part is written under, `:col` or `:row`."
  [ds k part]
  (cond
    (nil? part) [{}]

    (and (map? part) (not (facet-part-categories? part)))
    (let [varied (filterv #(sequential? (get part %)) [:x :y])
          n (count (get part (first varied)))]
      (when-not (every? #(= n (count (get part %))) varied)
        (throw (ex-info (str "pj/facet pairs the :x and :y columns one by one, so the"
                             " two vectors need the same length; got " (pr-str part) "."
                             " For every :x column against every :y column, write"
                             " {:col {:x [...]} :row {:y [...]}}.")
                        {:facet part})))
      (for [i (range n)]
        ;; A `nil` is kept: the cell is specified to have no column on
        ;; that axis, which differs from an axis the facet leaves to
        ;; the pose.
        {:mapping (into {} (map (fn [k] [k (nth (get part k) i)])) varied)}))

    :else
    (let [col (mapping-source part)
          values (if (sequential? col)
                   (vec (distinct (apply map vector (map ds col))))
                   (vec (distinct (ds col))))
          ;; In the order a `:domain` specifies, as `facet-variants`
          ;; orders the panels of a facet kept in the mapping.
          values (panel-order k col identity values (panel-domain part))]
      (for [v values]
        {:where (if (sequential? col) (zipmap col v) {col v})}))))

(defn- facet-cell
  "One listed cell from the items of a row and a column, holding what
   the facet specified for it: the diagonal of a scatter plot matrix
   names its column on both axes, `{:x a :y a}`, as `pj/arrange` and
   a facet `{:col {:x cols} :row {:y cols}}` write it, and a margin keeps its `nil`. One column
   named on both axes is read as one column by the fit
   (`columns-named`) and by inference."
  [row-item col-item]
  (let [w (merge (:where row-item) (:where col-item))
        m (merge (:mapping row-item) (:mapping col-item))]
    ;; Marked, so the legends of the facet's cells are read as the
    ;; legends of one plot (`compositor/shared-aesthetics-by-leaves`).
    ;; A cell where a column across meets the same column down is the
    ;; diagonal of a scatter plot matrix: what it computes on `:y` is
    ;; drawn on the row's axis (`plan/fit-diagonal`).
    (cond-> {:plotje/facet-cell true}
      (seq w) (assoc :where w)
      (seq m) (assoc :mapping m)
      (let [x (get-in col-item [:mapping :x])]
        (and (some? x) (= x (get-in row-item [:mapping :y]))))
      (assoc :plotje/diagonal true)
      ;; `nil` written on both axes, as in the corner of
      ;; `{:col {:x [:a nil]} :row {:y [nil :b]}}`, is a cell left empty
      ;; on purpose, as a `nil` cell of `pj/arrange` is: it draws
      ;; nothing and prints no Note.
      (and (contains? m :x) (contains? m :y) (nil? (:x m)) (nil? (:y m)))
      (assoc :plotje/empty-cell true))))

(defn facet-columns-direction
  "The direction a facet over columns with no direction of its own
   places its panels in: down for columns of `:y` alone, so they share
   the `:x` axis, and across otherwise."
  [node]
  (if (= [:y] (filterv #(sequential? (get node %)) [:x :y])) :row :col))

(defn facet-node-directions
  "The directions a facet node holds a part in, `nil` parts left out:
   `[]` for a facet over columns with no direction of its own."
  [node]
  (if (map? node) (filterv #(some? (get node %)) [:col :row]) []))

(defn fold-facet-categories
  "A facet node with the categories `cats` -- a map from `:col` or
   `:row` to the mapping value a pose, or a pose above it, writes there
   -- crossed into it, as the grid they draw together. Columns with no
   direction of their own take the direction the categories leave.
   Categories in a direction the node holds, or in both directions
   beside columns with none, report an error: the panels have no
   direction left for them.

   Categories are kept in the mapping, where they follow the scope
   rules, and meet the facet over columns here, when the pose is drawn
   -- so a facet over categories written on an arrangement crosses a
   cell's facet over columns as it crosses the cell's own."
  [node cats]
  (let [other {:col :row :row :col}
        shown (fn [v] (or (mapping-source v) v))
        taken (fn [held given]
                (ex-info (str "pj/facet: this pose divides its panels in both"
                              " directions -- :col by " (pr-str (shown (:col held)))
                              " and :row by " (pr-str (shown (:row held)))
                              " -- and also by " (pr-str (shown given)) ". A further"
                              " distinction has no direction left: map it to an"
                              " aesthetic such as :color, or arrange one pose per"
                              " value with pj/arrange.")
                         {:caller "pj/facet" :facet node :categories cats}))
        node-dirs (facet-node-directions node)]
    (cond
      (or (not (map? node)) (empty? cats)) node

      (empty? node-dirs)
      (if (= 1 (count cats))
        (let [[d c] (first cats)] {d c (other d) node})
        (throw (taken cats node)))

      :else
      (do (doseq [[d c] cats
                  :when (some #{d} node-dirs)]
            (throw (if (some #{(other d)} (concat node-dirs (keys cats)))
                     (taken (merge cats (select-keys node node-dirs)) c)
                     (ex-info (str "pj/facet: this pose facets " d " by "
                                   (pr-str (mapping-source c)) " and also over "
                                   (pr-str (get node d)) ". A pose divides its panels"
                                   " once per direction; write the two in one map, one"
                                   " in each direction: (pj/facet pose "
                                   (pr-str {d (get node d) (other d) (mapping-source c)}) ").")
                              {:caller "pj/facet" :facet node :categories cats}))))
          (merge node cats)))))

(declare series-parts)

(defn expand-facet-node
  "A leaf holding a `:facet` node, as the listed pose it expands to;
   any other pose as it is. A part over columns of `:y` alone stacks its
   cells down, so they share the `:x` axis; any other single part runs
   across; `:col` and `:row` make a grid. The leaf's series is pivoted
   first, as for a facet over categories.

   `panel-mapping` is what the pose and the poses above it map `:col`
   and `:row` to. An order of panels specified there with no column --
   `(pj/scale pose :col {:domain [..]})` written before the facet, or
   on a pose above -- orders the categories of that part of the node,
   where the part specifies no order of its own."
  [pose panel-mapping]
  (let [cats (into {} (keep (fn [d] (let [v (get panel-mapping d)]
                                      (when (some? (mapping-source v)) [d v]))))
                   [:col :row])
        node (fold-facet-categories (:facet pose) cats)
        node (if (and (map? node) (or (contains? node :col) (contains? node :row)))
               (reduce (fn [node k]
                         (let [part (get node k)
                               outer (get panel-mapping k)]
                           (if (and (some? part)
                                    (or (not (map? part)) (facet-part-categories? part))
                                    (nil? (panel-domain part))
                                    (some? (panel-domain outer)))
                             (assoc node k {:column (mapping-source part)
                                            :scale (:scale outer)})
                             node)))
                       node
                       [:col :row])
               node)]
    (if (or (nil? node) (composite? pose))
      pose
      (let [;; The axes the facet names columns on. A layer's series
            ;; there is fitted column by column (`series-parts`), so it
            ;; is split before the pivot: its columns are the cells'.
            column-axes (set (for [part (if (and (map? node) (or (contains? node :col)
                                                                 (contains? node :row)))
                                          [(:col node) (:row node)]
                                          [node])
                                   :when (and (map? part) (not (facet-part-categories? part)))
                                   k [:x :y]
                                   :when (sequential? (get part k))]
                               k))
            ;; A series on the other axis is split too: its columns
            ;; are the panel's columns there, which every cell draws
            ;; (`write-panel-columns`), so its parts and one-column
            ;; layers of the same columns are placed alike.
            on-column-axis? (fn [layer]
                              (and (seq column-axes)
                                   (some #(resolve/series-columns (get-in layer [:mapping %]))
                                         [:x :y])))
            base (-> pose
                     (dissoc :facet)
                     (cond-> (some on-column-axis? (:layers pose))
                       (update :layers (fn [ls] (vec (mapcat #(if (on-column-axis? %) (series-parts %) [%]) ls)))))
                     ;; The categories crossed into the grid are drawn by
                     ;; it: `nil` stops them from reaching the cells, as
                     ;; `(pj/facet cell nil)` stops a facet from above.
                     (update :mapping #(reduce (fn [m d] (assoc m d nil)) (or % {}) (keys cats)))
                     ;; Split over columns, its layers are those of every
                     ;; cell, so no one panel's columns are given here
                     ;; (`give-panel-series`); each cell gives its own
                     ;; when it is elaborated.
                     (cond-> (:data pose) (-> (cond-> (seq column-axes) (assoc ::spans-cells true))
                                              pivot-leaf-series
                                              (dissoc ::spans-cells)))
                     write-panel-columns)
            ds (coerce-dataset (:data base))
            grid? (or (contains? node :col) (contains? node :row))
            rows (if grid?
                   (vec (for [r (facet-part-items ds :row (:row node))]
                          (mapv #(facet-cell r %) (facet-part-items ds :col (:col node)))))
                   (let [items (facet-part-items ds nil node)
                         down? (and (map? node) (= [:y] (filterv #(sequential? (get node %)) [:x :y])))]
                     (if down?
                       (mapv #(vector (facet-cell {} %)) items)
                       [(mapv #(facet-cell {} %) items)])))
            ;; An axis the facet names columns on is the cells' to
            ;; write: the pose's own column there is replaced in every
            ;; cell, and left on the pose it was reported as not drawn
            ;; -- or read by a matrix's diagonal, which names one column.
            ;; A scale written there stays, with no column: it is a
            ;; setting of the axis, not of the column, and reaches each
            ;; cell's own column as scale settings do -- so
            ;; `(pj/scale pose :y {:domain [0 50]})` gives every panel
            ;; that domain.
            varied (set (mapcat (comp keys :mapping) (apply concat rows)))
            scale-only (fn [v] (when (and (map? v) (contains? v :scale))
                                 (select-keys v [:scale])))
            base (cond-> base
                   (seq (select-keys (:mapping base) varied))
                   (update :mapping
                           (fn [m]
                             (not-empty
                              (reduce (fn [m k]
                                        (if-let [kept (scale-only (get m k))]
                                          (assoc m k kept)
                                          (dissoc m k)))
                                      m
                                      varied)))))]
        (cond-> (assoc base
                       :layout {:direction :vertical}
                       :poses (mapv (fn [cells] {:layout {:direction :horizontal} :poses cells}) rows))
          ;; A grid crossing `:col` with `:row` -- a scatter plot matrix
          ;; among them -- lines its cells up by column: each cell
          ;; reserves the y-label pad its grid column needs, whether
          ;; it draws its own tick labels or not
          ;; (`compositor/composite-draft->plan`).
          (and (contains? node :col) (contains? node :row))
          (update :opts #(merge {:align-panels true} %)))))))

(defn- series-key-facet
  "A leaf whose series is faceted by its own key column, as the facet
   over the series' columns it is; any other pose as it is.

   `{:y [:hwy :cty]}` faceted by the key the series invents draws a
   panel per column, which is what `(pj/facet pose {:y [:hwy :cty]})`
   says. The two were drawn by different paths and disagreed about the
   axes, the titles and the legend, so the first is rewritten into the
   second: the series is taken off the axis, leaving a scale written
   beside it, and the facet's `:col` and `:row` move from the mapping
   into a `:facet` node, with the columns where the key was. A facet by
   another column beside the key stays, as the other side of the grid.

   Left alone: a series on both axes (pairs), a compound facet key, a
   pose that already holds a `:facet` node, and a pose where anything
   else reads the key column -- a `:color` or a `:group` specified on
   it -- which needs the pivot's rows."
  [pose]
  (let [m (or (:mapping pose) {})
        layers (vec (:layers pose))
        dir-col (fn [d] (let [v (get m d)]
                          (cond (resolve/column-ref? v) v
                                (and (map? v) (resolve/column-ref? (:column v))) (:column v))))
        on-pose (series-in m)
        on-layers (vec (keep-indexed (fn [i l] (when (and (seq (series-in (:mapping l)))
                                                          (nil? (:data l)))
                                                 i))
                                     layers))
        specs (cond
                (seq on-pose) [(select-keys m on-pose)]
                (seq on-layers) (distinct (map #(select-keys (:mapping (layers %))
                                                             (series-in (:mapping (layers %))))
                                               on-layers)))
        spec (when (and (= 1 (count specs)) (= 1 (count (first specs)))
                        (not (and (seq on-pose) (seq on-layers))))
               (first specs))
        [axis written] (first spec)
        {:keys [cols] label :as} (when spec (series-mapping written))
        key-dir (when label (first (filter #(= label (dir-col %)) [:col :row])))
        other-dir (when key-dir (first (remove #{key-dir} [:col :row])))
        reads-key? (fn [mapping skip]
                     (some (fn [[k v]] (and (not (skip k)) (= label (mapping-source v))))
                           mapping))]
    (if (or (composite? pose)
            (:facet pose)
            (nil? key-dir)
            (reads-key? m #{:col :row})
            (some #(reads-key? (:mapping %) #{}) layers))
      pose
      (let [unseries (fn [mapping]
                       (let [sc (when (map? written) (:scale written))]
                         (if (some? sc)
                           (assoc mapping axis {:scale sc})
                           (dissoc mapping axis))))
            node (cond-> {key-dir {axis cols}}
                   (contains? m other-dir) (assoc other-dir (get m other-dir)))
            ;; The column the series' layers draw on the other axis is
            ;; the panels' common column, so it goes to the pose, where
            ;; a facet over columns reads it: the axis is then titled
            ;; once, as it is where the writer put the column there.
            across ({:x :y :y :x} axis)
            common (when (and (seq on-layers) (not (contains? m across)))
                     (let [vs (distinct (map #(get (:mapping (layers %)) across) on-layers))]
                       (when (and (= 1 (count vs)) (some? (first vs)))
                         (first vs))))
            relayer (fn [mapping] (cond-> (unseries mapping)
                                    (some? common) (dissoc across)))]
        (-> pose
            (assoc :mapping (cond-> (dissoc m :col :row)
                              (seq on-pose) unseries
                              (some? common) (assoc across common)))
            (update :mapping not-empty)
            (cond-> (seq on-layers)
              (assoc :layers (reduce (fn [ls i] (update-in ls [i :mapping] relayer))
                                     layers on-layers)))
            (assoc :facet node))))))

(defn expand-facet-nodes
  "`expand-facet-node` on every pose of a tree that holds a `:facet`
   node, so a pose faceted over columns draws the same panels as a cell
   of an arrangement as it does alone. A faceted cell with no data of
   its own is expanded with the data it inherits, which the expansion
   reads to pivot a series and to list a category's values. A series
   faceted by its own key is such a pose (`series-key-facet`)."
  ([pose] (expand-facet-nodes pose nil nil))
  ([pose inherited] (expand-facet-nodes pose inherited nil))
  ([pose inherited panel-mapping]
   (let [data (or (:data pose) inherited)
         ;; What `:col` and `:row` are mapped to down to this pose: an
         ;; order of panels specified above reaches a facet node here
         ;; (`expand-facet-node`), as it reaches a facet in the mapping
         ;; through `resolve-tree`.
         pose (series-key-facet pose)
         panel-mapping (merge-mappings panel-mapping
                                       (select-keys (:mapping pose) defaults/panel-aesthetics))
         pose (if (and (:facet pose) (not (composite? pose)))
                (expand-facet-node (cond-> pose
                                     (and data (nil? (:data pose))) (assoc :data data))
                                   panel-mapping)
                pose)]
     (cond-> pose
       (seq (:poses pose))
       (update :poses (fn [ps] (mapv #(expand-facet-nodes % data panel-mapping) ps)))))))

;; ---- Layers fitted to cells ----
;;
;; A layer written above a split reaches every cell below it, and is
;; drawn in the cells whose columns it draws: the number of columns the
;; cell and the layer name together is one its layer type draws from
;; (`layer-type/column-counts` -- one for a histogram, two for a scatter,
;; either for a bar), and the layer names no other column on an axis
;; where the cell's panel draws one -- whether the cell's mapping, a pose
;; above it, or the cell's own layers name that column.
;; A cell left with no layer is a pose with no layers, so it draws what
;; inference chooses for its columns -- the histogram on the diagonal of
;; a matrix of points -- and a cell naming no column draws nothing.
;;
;; A layer that fits no cell is drawn in every cell, as written: where
;; the cells all have one shape, the layers belong to the split as a
;; whole, as they belong to a single pose -- a histogram written on a
;; faceted scatter draws a histogram in each panel.

(defn- columns-named
  "How many distinct columns a mapping names on `:x` and `:y`."
  [m]
  (count (distinct (remove nil? [(mapping-source (:x m)) (mapping-source (:y m))]))))

(defn- names-another-column?
  "Whether a layer's own mapping names something on `:x` or `:y` other
   than what the cell's own mapping names there: another column, or
   `nil` where the cell draws a column.

   The two clauses are one rule read from each side. An axis the cell
   specifies with `nil` -- a margin -- has no column, so any column the
   layer names there is another; and a layer's `nil` on an axis keeps
   the layer out of cells that draw a column on that axis, so
   `(pj/lay-bar {:x :class :y nil})` is drawn in the top cell of a
   matrix of marginals alone. On a single pose a layer's `nil` still
   removes the column it would inherit there, as an explicit `nil`
   does for any mapping."
  [own-mapping layer]
  (let [lm (:mapping layer)]
    (boolean (some (fn [k] (let [varied (mapping-source (get own-mapping k))
                                 mine (mapping-source (get lm k))
                                 ;; A cell whose series reads the layer's
                                 ;; column draws it.
                                 drawn (set (or (resolve/series-columns (get own-mapping k))
                                                [varied]))]
                             (or (and (contains? own-mapping k) mine
                                      ;; A layer pivoted before it is fitted
                                      ;; -- a facet over columns pivots its
                                      ;; pose first -- names the value column
                                      ;; the pivot invented, and is read by
                                      ;; the columns of its series
                                      ;; (`series-columns`), every one of
                                      ;; which the cell draws.
                                      (not (every? drawn (series-columns nil layer k mine))))
                                 ;; A written `nil`, not a value or a
                                 ;; series written out, which name no
                                 ;; column either.
                                 (and (contains? lm k) (nil? (get lm k)) (some? varied)))))
                   [:x :y]))))

(defn- layer-fits-cell?
  "Whether `layer` fits a cell: on each axis the layer names, the cell's
   panel draws no other column -- wherever the panel's columns are
   written, on the cell, above it, or on the cell's layers
   (`cell-mapping`) -- and the layer type draws from the number of
   columns the cell and the layer name together."
  [cell-mapping layer]
  (and (not (names-another-column? cell-mapping layer))
       (contains? (layer-type/column-counts (:layer-type layer))
                  (columns-named (merge cell-mapping (:mapping layer))))))

(defn- leaf-entries
  "Every leaf below a composite, with its path, its mapping as merged
   from the composite down (`:mapping`), and the part of it written
   below the composite (`:own`)."
  [pose inherited own path]
  (if (seq (:poses pose))
    (vec (mapcat (fn [i child]
                   (leaf-entries child
                                 (merge-mappings inherited (:mapping child))
                                 (merge own (:mapping child))
                                 (conj path i)))
                 (range) (:poses pose)))
    [{:path path :mapping inherited :own own :leaf pose}]))

(defn- columns-no-cell-has
  "The columns of a layer that no cell it reaches draws: for each of
   `:x` and `:y` on which the layer names a column of the data and some
   cell names another, `{:axis :column :cells}` -- but only where every
   cell names another column than the layer on some axis, so the layer
   fits none for that reason. Nil otherwise.

   Narrower than `names-another-column?`, which a written value
   satisfies too (`{:x 3 :y 30}` is another source than `:displ`): a
   value marks a place on every panel and is drawn in every cell."
  [entries layer col-names]
  (let [lm (:mapping layer)
        column? (fn [src] (and (some? src)
                               (if col-names
                                 (contains? col-names src)
                                 (resolve/column-ref? src))))
        mine (into {} (for [k [:x :y]
                            :let [src (mapping-source (get lm k))]
                            :when (column? src)]
                        [k src]))
        clash (fn [e k] (let [varied (mapping-source (get (:own e) k))]
                          (and (contains? (:own e) k) (contains? mine k) (not= varied (mine k)))))]
    (when (and (seq mine) (seq entries)
               (every? (fn [e] (some #(clash e %) [:x :y])) entries))
      (vec (for [k [:x :y]
                 :when (some #(clash % k) entries)
                 :let [cells (vec (distinct (keep #(mapping-source (get (:own %) k)) entries)))]]
             {:axis k
              :column (mine k)
              :cells cells
              ;; A column the series pivot invented, known by the title
              ;; the pivot wrote beside it: the message names the series.
              :series (let [v (get lm k)]
                        (when (and (map? v)
                                   (contains? (conj (set (vals series-pair-value-columns))
                                                    series-value-column)
                                              (:from v)))
                          (get-in v [:scale :label])))
              ;; Whether no cell at all names the layer's column here,
              ;; or some do and none of those agrees on the other axis.
              :absent? (not (some #{(mine k)} cells))})))))

(defn- layer-fits-no-cell-message
  "The report for a layer naming a column no panel draws
   (`columns-no-cell-has`). The cells are those of a facet over columns,
   or those `pj/arrange` makes from columns for a pose that already has
   the layer: `(-> (pj/lay-point data :a :b) (pj/arrange [{:x :c :y :d}]))`.
   A `lay-*` call on a composite pose reaches it too, where a cell
   holds no layer of its own: the layer, fitting no cell, would be drawn
   in every cell in place of the layer inferred for it."
  [layer clashes entries]
  (let [lt (:layer-type layer)
        fn-name (if (keyword? lt) (str "pj/lay-" (name lt)) "A layer")
        one-of (fn [cs] (if (next cs)
                          (str (str/join ", " (map pr-str (butlast cs))) " and " (pr-str (last cs)))
                          (pr-str (first cs))))
        absent (filterv :absent? clashes)
        ;; Each column is in some cell and no cell has the two together.
        pair? (empty? absent)
        told (if pair? clashes absent)
        it (if (next told) "them" "it")
        series? (some :series told)
        ;; The panels may come from a facet over columns or from the
        ;; cells of `pj/arrange`, so the message names neither.
        where "the panels draw "]
    (str fn-name " names "
         (str/join " and " (for [{:keys [axis column series]} told]
                             (str (if series
                                    (str "the series " series)
                                    (pr-str column))
                                  " on " axis
                                  ;; One column of a series written on the
                                  ;; layer, fitted as its own layer.
                                  (when-let [{whole :layer series-axis :axis} (::series-of layer)]
                                    (when (= axis series-axis)
                                      (str ", in the series "
                                           (pr-str (resolve/series-columns
                                                    (get-in whole [:mapping axis])))))))))
         (if pair?
           (str ", and no panel draws the two together: " where
                (str/join ", "
                          (distinct
                           (for [e entries]
                             (pr-str (into {} (for [k [:x :y]
                                                    :let [c (mapping-source (get (:own e) k))]
                                                    :when c]
                                                [k c]))))))
                ". ")
           (str ", and no panel draws " it ": " where
                (str/join ", and " (for [{:keys [axis cells]} told]
                                     (str (one-of cells) " on " axis)))
                ". "))
         (cond
           series?
           (str "A series draws its columns on one panel, and a facet over columns"
                " draws each on a panel of its own: write one of the two.")

           ;; The layer draws data of its own, so its columns are not
           ;; the facet's to list.
           (some? (:data layer))
           (str "This layer draws data of its own, which the facet's columns are"
                " not read from: draw it on a pose of its own and put the two side"
                " by side with pj/arrange, or name a column the panels draw.")

           :else
           (str (if pair?
                  "Add the pair to the columns the panels are made from -- the facet's, or the cells given to pj/arrange --"
                  (str "Add "
                       (str/join " and " (for [{:keys [axis column]} told]
                                           (str (pr-str column) " to the " axis " columns")))
                       " the panels are made from -- the facet's, or the cells given to pj/arrange --"))
                " and leave " (str/join " and " (map (comp str :axis) told))
                " off the layer, or draw the layer on a pose of its own and put the"
                " two side by side with pj/arrange."))
         " A layer naming no column reads each panel's own columns.")))

(defn- layers-columns
  "The columns the layers of `leaf` name on axis `k`, in the order
   written: every column of a series, and the one column of a layer
   naming one. A layer naming no column, or a value, names none."
  [leaf k]
  (vec (distinct (mapcat (fn [layer]
                           (let [v (get-in layer [:mapping k])]
                             (or (resolve/series-columns v)
                                 (when-not (and (map? v) (contains? v :value))
                                   (some-> (mapping-source v) vector)))))
                         (:layers leaf)))))

(defn- cell-panel-mapping
  "A cell's mapping as merged from the composite down, with the panel's
   columns on an axis it names none (`leaf-columns`): a cell whose
   columns are named only on its own layers is fitted by those columns,
   as a cell naming them on its mapping is. Where its layers name
   several columns on an axis -- a series, or one-column layers -- the
   axis holds them as a series, so a layer naming any one of them fits
   the cell, as it fits a cell whose own mapping is that series
   (`names-another-column?`)."
  [entry data]
  (let [leaf (:leaf entry)
        own (:mapping entry)]
    (merge (reduce (fn [m k]
                     (let [cols (layers-columns leaf k)]
                       (if (and (not (contains? own k)) (next cols))
                         (assoc m k cols)
                         m)))
                   (leaf-columns (assoc leaf
                                        :mapping own
                                        :data (or (:data leaf) data)))
                   [:x :y])
           own)))

(defn- series-parts
  "A layer drawing a series on `:x` or `:y`, as one layer per column of
   the series, each marked with the layer it came from (`::series-of`),
   so `join-series-parts` can put the columns that land in one cell back
   together. Any other layer, as a vector of itself. A series added to a
   composite is placed as its one-column layers are."
  [layer]
  (if-let [k (first (filter #(resolve/series-columns (get-in layer [:mapping %])) [:x :y]))]
    (let [v (get-in layer [:mapping k])]
      (mapv (fn [col] (assoc-in (assoc layer ::series-of {:layer layer :axis k})
                                [:mapping k] col))
            (resolve/series-columns v)))
    [layer]))

(defn- join-series-parts
  "`layers` with the parts of each series (`series-parts`) that stand
   next to each other joined back into one layer: the layer as written
   where all its columns are there, a series of the columns there where
   several are, and the one-column layer where one is."
  [layers]
  (vec (mapcat (fn [run]
                 (let [{:keys [layer axis]} (::series-of (first run))]
                   (if-not layer
                     run
                     (let [cols (mapv #(get-in % [:mapping axis]) run)
                           v (get-in layer [:mapping axis])
                           whole (resolve/series-columns v)]
                       (cond
                         (= cols whole) [layer]
                         ;; Marked with the whole series, so a legend
                         ;; the cells share lists the columns in the
                         ;; order the series is written
                         ;; (`compositor/unify-one`), as the series does
                         ;; in one panel.
                         (next cols) [(-> layer
                                          (assoc-in [:mapping axis]
                                                    (if (map? v) (assoc v :series cols) cols))
                                          (assoc ::series-order whole))]
                         :else [(dissoc (first run) ::series-of)])))))
               (partition-by #(some-> % ::series-of :layer) layers))))

(defn- stat-unreadable-columns
  "The columns `layer`'s stat reads as numbers and cannot read, in a
   cell with the panel mapping `cell-mapping` and the data `data`, as
   `{axis column}` (`stat/unreadable-columns`). The columns' types are
   read as the plan reads them (`resolve/column-type`), with its
   messages held back: the plan prints them."
  [cell-mapping layer data]
  (let [lt (:layer-type layer)
        info (when (and (keyword? lt) (not= :infer lt))
               (try (resolve-layer-type-info lt) (catch Exception _ nil)))
        m (merge-mappings cell-mapping (:mapping layer))
        st (:stat (merge info (:mapping layer) (select-keys layer [:stat])))]
    (when (and data (seq (stat/numeric-axes {:stat st})))
      (binding [*out* (java.io.StringWriter.)]
        (try
          (let [ds (coerce-dataset data)
                types (into {} (for [k [:x :y]]
                                 [k (when (some? (get m k)) (resolve/column-type ds m k))]))]
            (not-empty (stat/unreadable-columns {:stat st
                                                 :x-type (:x types) :y-type (:y types)
                                                 :x (mapping-source (:x m))
                                                 :y (mapping-source (:y m))})))
          (catch Exception _ nil))))))

(defn- report-unread-by-stat!
  "A Note for each layer left out of the cells whose column its stat
   cannot read (`fit-layers`). `left-out` is a vector of `[layer
   columns]`."
  [left-out]
  (doseq [[layer cols] left-out]
    (println (str "Note: " (let [lt (:layer-type layer)]
                             (if (keyword? lt) (str "pj/lay-" (name lt)) "a layer"))
                  " is not drawn in the panels that draw "
                  (str/join " or " (map pr-str cols))
                  ": its stat, "
                  (:stat (merge (try (resolve-layer-type-info (:layer-type layer))
                                     (catch Exception _ nil))
                                (:mapping layer) (select-keys layer [:stat])))
                  ", computes from numbers, and "
                  (if (next cols) "those columns are" "that column is")
                  " categorical. It is drawn in the other panels."))))

(defn fit-layers
  "A composite whose layers are fitted to its cells, as above. Returned
   unchanged where every layer fits every cell it reaches.

   A layer that fits no cell because it names a column on an axis where
   every cell names another (`columns-no-cell-has`) reports an error
   where it leaves some cell with no layer drawing that cell's own
   columns: the facet's column would be drawn nowhere. Beside layers
   that fit every cell it is drawn in every cell, as a column shown in
   each panel for comparison.

   A layer is not drawn in a cell whose column its stat reads as numbers
   and cannot read (`stat-unreadable-columns`), where it is drawn in
   another cell, and a Note names those columns. A cell left without a
   layer this way is one no layer reaches, so the draft chooses a layer
   for it there, as `pj/elaborate` does. Where the stat can read no
   cell's columns, the layer is placed by its columns alone, and the
   stat reports its error when it is planned."
  ([pose] (fit-layers pose {} nil))
  ([pose inherited] (fit-layers pose inherited nil))
  ([pose inherited data]
   (if-not (seq (:poses pose))
     pose
     (let [m (merge-mappings inherited (:mapping pose))
           data (or (:data pose) data)
           ;; A series is fitted column by column, as its one-column
           ;; layers are, and its columns that land in one cell are drawn
           ;; there as one series.
           layers (vec (mapcat series-parts (:layers pose)))
           entries (vec (leaf-entries (dissoc pose :mapping) m {} []))
           cell-mappings (mapv #(cell-panel-mapping % data) entries)
           fits (vec (for [cell-mapping cell-mappings]
                       (mapv #(layer-fits-cell? cell-mapping %) layers)))
           ;; The cells each layer fits whose column its stat cannot
           ;; read, as `{axis column}`.
           unread (vec (for [[e cell-mapping row] (map vector entries cell-mappings fits)]
                         (mapv (fn [f l]
                                 (when f
                                   (stat-unreadable-columns cell-mapping l
                                                            (or (:data l) (:data (:leaf e)) data))))
                               row layers)))
           readable-somewhere (set (for [[row urow] (map vector fits unread)
                                         [i f] (map-indexed vector row)
                                         :when (and f (not (urow i)))]
                                     i))
           left-out (vec (for [i (range (count layers))
                               :when (readable-somewhere i)
                               :let [cols (distinct (mapcat #(vals ((nth unread %) i))
                                                            (range (count fits))))]
                               :when (seq cols)]
                           [(or (:layer (::series-of (layers i))) (layers i)) cols]))
           ;; The parts of one series (`series-parts`) are one layer
           ;; as written, so they share one Note, naming every column
           ;; any part left out.
           left-out (reduce (fn [acc [layer cols]]
                              (if-let [j (first (keep-indexed #(when (= layer (first %2)) %1) acc))]
                                (update-in acc [j 1] #(vec (distinct (concat % cols))))
                                (conj acc [layer cols])))
                            [] left-out)
           _ (report-unread-by-stat! left-out)
           fits (vec (for [[row urow] (map vector fits unread)]
                       (vec (map-indexed (fn [i f] (and f (not (and (readable-somewhere i) (urow i)))))
                                         row))))
           fit-somewhere (set (for [row fits [i f] (map-indexed vector row) :when f] i))
           _ (doseq [[i layer] (map-indexed vector layers)
                     :when (not (fit-somewhere i))]
               (let [d (or (:data layer) data)
                     col-names (when d (try (set (tc/column-names (coerce-dataset d)))
                                            (catch Exception _ nil)))]
                 (when-let [clashes (and
                                     ;; Some cell has no layer drawing its
                                     ;; own columns: none of this level's
                                     ;; fits it, and it has none of its own.
                                     (not (every? (fn [[e row]]
                                                    (or (some true? row)
                                                        (seq (:layers (:leaf e)))))
                                                  (map vector entries fits)))
                                     ;; A cell's own columns are those its
                                     ;; mapping or its own layers name, as
                                     ;; the fitting reads them (`cell-panel-
                                     ;; mapping`), but not those inherited.
                                     (columns-no-cell-has
                                      (mapv (fn [e]
                                              (let [leaf (:leaf e)]
                                                (assoc e :own (merge (leaf-columns
                                                                      (assoc leaf
                                                                             :mapping (:own e)
                                                                             :data (or (:data leaf) data)))
                                                                     (:own e)))))
                                            entries)
                                      layer col-names))]
                   (throw (ex-info (layer-fits-no-cell-message layer clashes entries)
                                   {:layer-type (:layer-type layer)
                                    ;; The layer as written, for a column
                                    ;; of its series.
                                    :mapping (:mapping (or (:layer (::series-of layer)) layer))
                                    :clashes clashes})))))
           kept (vec (for [row fits]
                       (vec (keep-indexed (fn [i f] (when (or f (not (fit-somewhere i))) (layers i)))
                                          row))))
           changed? (and (seq layers) (some #(not= (count %) (count layers)) kept))
           pose' (if-not changed?
                   (cond-> pose (some ::series-of layers) (assoc :layers (join-series-parts layers)))
                   (reduce (fn [p [e ls]]
                             (update-in p (vec (interleave (repeat :poses) (:path e)))
                                        (fn [leaf]
                                          (cond
                                            (seq ls) (update leaf :layers #(into (mapv added-layer (join-series-parts ls)) %))
                                            ;; Nothing to draw, and nothing to infer
                                            ;; from: an empty cell, as `pj/arrange`
                                            ;; marks a nil one -- and marked as not
                                            ;; written nil, so the compositor prints
                                            ;; a Note for it.
                                            (and (empty? (:layers leaf))
                                                 (zero? (columns-named (:mapping e)))
                                                 (nil? (:data leaf)))
                                            ;; A `nil` written for both axes is a
                                            ;; matrix's corner, empty on purpose.
                                            (cond-> (assoc leaf :plotje/empty-cell true)
                                              (not (or (:plotje/empty-cell leaf)
                                                       (and (contains? (:mapping e) :x)
                                                            (contains? (:mapping e) :y))))
                                              (assoc :plotje/names-nothing true))
                                            :else leaf))))
                           (dissoc pose :layers)
                           (map vector entries kept)))]
       (update pose' :poses (fn [ps] (mapv #(fit-layers % m data) ps)))))))

(defn cells-fitting-layer
  "The panel mappings of the cells of the composite `pose` that `layer`
   fits, by the rule `fit-layers` draws a layer at a composite's root
   with: on each axis the layer names, the cell's panel draws no other
   column, on an axis the layer writes `nil` it draws none, and the
   cell's columns together with the layer's are a number of columns the
   layer type draws from. `pj/elaborate` asks this, for a facet over
   columns, whether one layer naming no column is drawn in exactly the
   cells that chose its type (`facet-cells-filled`)."
  [pose layer]
  (let [m (or (:mapping pose) {})
        entries (leaf-entries (dissoc pose :mapping) m {} [])]
    (vec (for [e entries
               :let [cell-mapping (cell-panel-mapping e (:data pose))]
               :when (and (not (:plotje/empty-cell (:leaf e)))
                          (layer-fits-cell? cell-mapping layer))]
           cell-mapping))))

;; ---- Row filter ----

(def ^:dynamic *where-warnings*
  "Within one `elaborate`, the row-filter warnings already printed: a
   composite's filter reaches every cell, and a value it misspells is
   reported once rather than once per cell."
  nil)

(defn- warn-where! [msg]
  (if-let [printed *where-warnings*]
    (when-not (contains? @printed msg)
      (swap! printed conj msg)
      (println (str "Warning: " msg)))
    (println (str "Warning: " msg))))

(defn- where-indices
  "The row indices of `ds` that the row filter `w` keeps: the first
   key's matches, narrowed by each further key. Nil where `w` is empty."
  [ds w]
  (reduce (fn [idxs [c v]]
            (let [col (ds c)]
              (if idxs
                (let [kept (rows-where (mapv col idxs) v)]
                  (mapv idxs kept))
                (rows-where col v))))
          nil
          w))

(defn apply-where
  "A pose whose written row filter, `:where`, is applied to its data:
   `{:where {:species \"setosa\"}}` keeps the rows whose `:species` is
   \"setosa\". Several keys must all match; a set is any of its values.
   The filter is consumed, so the result carries the filtered data and
   no `:where`. A pose with no data, and no layer with data of its own,
   keeps its filter for the data it is given later.

   The filter applies to the pose's data and to each layer's own `:data`,
   each by the columns of the filter that dataset has: a dataset lacking
   a column is read as holding every value of it, so a `:where` naming
   two columns filters a dataset by whichever of them it has. A column
   that no dataset has is reported.

   Numbers compare by value (`same-value?`). A value that appears
   nowhere in its column is reported -- a misspelling, or a category the
   data does not hold -- since it selects no rows; a cell generated from
   the data never names one.

   A cell generated from a category keeps the full data and writes its
   filter, so the listed pose says that its cells split one dataset.
   The spelling `:where` is provisional."
  [pose]
  (let [w (:where pose)]
    (when (and (some? w) (not (map? w)))
      (throw (ex-info (str "A row filter is a map from column to value or set"
                           " of values, as {:where {:drv \"f\"}}, and was given "
                           (pr-str w) ".")
                      {:where w})))
    (if (and (map? w) (or (some? (:data pose)) (some :data (:layers pose))))
      (let [ds (some-> (:data pose) coerce-dataset)
            layer-dss (keep #(some-> (:data %) coerce-dataset) (:layers pose))
            dss (cond->> layer-dss ds (cons ds))
            has? (fn [d c] (contains? (rowid/visible-names d) c))
            names (into #{} (mapcat rowid/visible-names) dss)
            missing (vec (remove (fn [c] (some #(has? % c) dss)) (keys w)))
            _ (when (seq missing)
                (throw (ex-info (str "A row filter names " (pr-str missing)
                                     ", which the data does not have. Available"
                                     " columns: " (vec (sort-by str names)) ".")
                                {:where w :missing missing})))
            ;; A value is absent where no dataset holding its column
            ;; holds it. Stops at the first match, so only a value that
            ;; is absent costs a whole pass over its column.
            absent (vec (for [[c v] w
                              x (if (set? v) v [v])
                              :when (not (some (fn [d]
                                                 (and (has? d c)
                                                      (some #(same-value? % x) (d c))))
                                               dss))]
                          [c x]))
            ;; An empty set is any of no values, which selects no rows
            ;; and names no value the check above could find absent.
            empty-sets (vec (for [[c v] w :when (and (set? v) (empty? v))] c))
            _ (when (or (seq absent) (seq empty-sets))
                (let [msg (str "A row filter names "
                               (str/join ", " (concat
                                               (for [[c x] absent] (str (pr-str x) " on " (pr-str c)))
                                               (for [c empty-sets] (str "an empty set on " (pr-str c)))))
                               " -- "
                               (cond (seq empty-sets) "no value the data holds"
                                     (next absent) "values the data does not hold"
                                     :else "a value the data does not hold")
                               ", which selects no rows.")]
                  (if (:strict (defaults/config))
                    (throw (ex-info msg {:where w :absent absent}))
                    (warn-where! msg))))
            ;; The rows of a dataset the filter keeps, by the columns of
            ;; the filter it has; nil where it has none of them.
            own-where (fn [d] (not-empty (into {} (filter (fn [[c _]] (has? d c))) w)))
            idxs (when ds (when-let [w' (own-where ds)] (where-indices ds w')))
            ;; Each value is in its column, and no row holds them all.
            all-held? (and ds (next w) (= (count (own-where ds)) (count w)))
            _ (when (and all-held? (empty? absent) (empty? empty-sets)
                         idxs (empty? idxs))
                (let [msg (str "A row filter " (pr-str w) " selects no rows:"
                               " each value is in its column, and no row holds"
                               " them all.")]
                  (if (:strict (defaults/config))
                    (throw (ex-info msg {:where w}))
                    (warn-where! msg))))
            ;; A dataset the filter leaves with no rows, where some other
            ;; dataset holds the value -- the check above finds a value
            ;; that no dataset holds. The layers reading it draw nothing.
            _ (when (and (empty? absent) (empty? empty-sets))
                (doseq [[who d] (cond->> (keep (fn [l] (when (:data l)
                                                         [(str "the data of " (layer-series-caller l))
                                                          (coerce-dataset (:data l))]))
                                               (:layers pose))
                                  ds (cons ["the pose's data" ds]))
                        :let [w' (own-where d)]
                        :when (and w' (empty? (where-indices d w'))
                                   (not (and all-held? (identical? d ds))))]
                  (let [msg (str "A row filter " (pr-str w') " selects no rows of " who
                                 ", so the layers reading it draw nothing.")]
                    (if (:strict (defaults/config))
                      (throw (ex-info msg {:where w}))
                      (warn-where! msg)))))
            ;; Tagged before the rows are selected, so a filtered cell
            ;; numbers its rows as the dataset does, as a facet's panels do
            ;; (`impl/rowid`).
            filter-ds (fn [d] (if-let [w' (own-where d)]
                                (tc/select-rows (rowid/tag d) (where-indices d w'))
                                d))]
        (-> pose
            (cond-> ds (assoc :data (if idxs (tc/select-rows (rowid/tag ds) idxs) ds)))
            (update :layers (fn [ls]
                              (when ls
                                (mapv #(cond-> % (:data %) (update :data (comp filter-ds coerce-dataset)))
                                      ls))))
            (cond-> (nil? (:layers pose)) (dissoc :layers))
            (dissoc :where)))
      pose)))

;; ---- Elaboration ----
;;
;; The choices the draft makes for a pose, written into the pose: series
;; pivoted, the default mapping of raw data, and a concrete layer type wherever one
;; was left to inference. Internal; a pose to a pose, so that everything
;; downstream -- shared scales, panels, the draft -- reads a layer type
;; rather than predicting one.

(defn default-mapping
  "The mapping raw data gets when nothing names a column: the first
   1-3 columns, as `:x`, `:y` and `:color`. Nil for 0 or 4+ columns."
  [d]
  (let [cols (vec (remove #{rowid/row-key} (tc/column-names d)))]
    (case (count cols)
      1 {:x (cols 0)}
      2 {:x (cols 0) :y (cols 1)}
      3 {:x (cols 0) :y (cols 1) :color (cols 2)}
      nil)))

(def ^:private inferred-layer-types
  "The registered layer type for each mark and stat
   `resolve/infer-layer-type` chooses."
  {[:point :identity]   :point
   [:bar :bin]          :histogram
   [:rect :count]       :bar
   [:line :identity]    :line
   [:boxplot :boxplot]  :boxplot})

(defn- infer-layer-type-key
  "The layer type the data chooses for a layer drawn at `mapping` --
   the choice `resolve/infer-layer-type` makes, named as a registered
   layer type. Nil where there is nothing to choose from (no data, or
   nothing on `:x` or `:y`) or the columns cannot be read; the layer then stays `:infer`,
   is drafted with no `:mark`, and `pj/draft->plan` reports it. An error
   Plotje reports about a column is thrown here.

   A value on `:x` or `:y` -- `{:x 5 :y 6}`, `{:y {:value 3}}` -- is
   read as the draft reads it, by `resolve-positional-values`: a
   column holding that value on every row. So the choice is the one the
   draft's columns give, as it was in 0.19.0, when the plan chose."
  [mapping data]
  (let [x (mapping-source (:x mapping))
        y (mapping-source (:y mapping))]
    (when (and data (or x y))
      (try
        (let [[mapping ds] (resolve-positional-values
                            (normalize-explicit-mappings mapping)
                            (coerce-dataset data)
                            false)
              x (:x mapping)
              y (:y mapping)
              cols (set (tc/column-names ds))
              ;; One column chooses the same type on either axis: read
              ;; on `:y` alone it is asked as if on `:x`, and `side-on`
              ;; then draws the choice on its side. (Asked on `:y`, a
              ;; lone column fell to a scatter with no `:x`, and the
              ;; plan failed its schema.)
              ;; A type written beside an axis goes with its column, so
              ;; the choice reads it as the plan does:
              ;; `{:x :cyl :x-type :categorical}` chooses bars, as a text
              ;; column does.
              v (cond
                  (and y (nil? x)) (cond-> {:x y}
                                     (:y-type mapping) (assoc :x-type (:y-type mapping)))
                  :else (cond-> {}
                          x (assoc :x x)
                          y (assoc :y y)
                          (and x (:x-type mapping)) (assoc :x-type (:x-type mapping))
                          (and y (:y-type mapping)) (assoc :y-type (:y-type mapping))))]
          (when (every? cols (keep v [:x :y]))
            (let [{:keys [x-type y-type x-temporal? y-temporal?]}
                  (resolve/infer-column-types ds v)
                  {:keys [mark stat]} (resolve/infer-layer-type
                                       v x-type y-type x-temporal? y-temporal?)]
              (inferred-layer-types [mark stat]))))
        ;; An error of Plotje's own about the columns -- an `:object`
        ;; column under `:strict` -- is the user's to read here: the
        ;; plan chooses no layer type, so left for it, the error
        ;; became one about a missing `:mark`.
        (catch clojure.lang.ExceptionInfo e (throw e))
        (catch Exception _ nil)))))

(defn- infer-layer?
  [layer]
  (= :infer (:layer-type layer)))

(defn- facet-named-columns
  "The axes a facet over columns names columns on, each with the columns
   it names there: `{:x [:a :b]}` for `{:x [:a :b]}`, and `{:x [:a :b]
   :y [:a :b]}` for a matrix. Empty for a facet over categories, whose
   columns name panels rather than what an axis draws."
  [node]
  (let [parts (if (and (map? node) (or (contains? node :col) (contains? node :row)))
                [(:col node) (:row node)]
                [node])]
    (reduce (fn [acc part]
              (if (and (map? part) (not (contains? part :column)))
                (reduce (fn [acc k]
                          (let [cols (get part k)]
                            (if (sequential? cols)
                              (update acc k (fnil into []) (remove nil? cols))
                              acc)))
                        acc [:x :y])
                acc))
            {} parts)))

(defn infer-default-mapping
  "A leaf with the columns it draws filled in where nothing names them,
   from data of 1-3 columns.

   - Where neither the leaf's mapping nor any layer names an `:x` or a
     `:y` column, the data's `default-mapping` is written under the
     leaf's own mapping, so a scale it already carries reads the
     default column.
   - The same where the first layer reads the leaf's data and names no
     column, and the leaf's mapping names none, whatever the layers
     after the first name. A layer added to a pose leaves the layers
     before it as they were drawn: on data of three columns
     `(-> data pj/lay-point)` colours by the third, and so do
     `(-> data pj/lay-point (pj/lay-smooth :a :b))` and
     `(-> data pj/lay-point (pj/lay-smooth :b :a))`, where the smooth
     keeps the columns it names and is drawn on the points' panel.
     `(-> data (pj/lay-point :a :b) pj/lay-smooth)` reads no colour,
     as `(-> data (pj/lay-point :a :b))` reads none.
   - Where a `:y` is named and no `:x` is, and a layer's type draws
     only from two columns (`layer-type/column-counts` lacks 1), the
     leaf's `:x` is the first column nothing names, so
     `(pj/lay-point data {:y :a})` draws `:a` against the column before
     it. A leaf with no layer, or whose layers can draw from one
     column, keeps `:y` alone and is drawn on its side -- see
     `side-on` -- so `(pj/pose data {:y :a})` draws the same on data of
     any width. A `:y` is never filled in: whether a layer needs one
     depends on its type, and `(pj/lay-bar data :x)` counts.

   An axis a facet over columns names columns on counts as named, and
   its columns as used: `{:col {:x [:a :b]} :row {:y [:a :b]}}` on data
   of three columns draws `:a` and `:b` and no colour, as
   `(pj/pose data {:x :a :y :b})` does.

   Returns the leaf unchanged otherwise, so it is idempotent."
  [leaf]
  (let [m (or (:mapping leaf) {})
        mappings (cons m (map #(or (:mapping %) {}) (:layers leaf)))
        facet-names (facet-named-columns (:facet leaf))
        named? (fn [k] (or (contains? facet-names k)
                           (some #(mapping-source (get % k)) mappings)))
        d (when (and (:data leaf) (nil? (:poses leaf)))
            (coerce-dataset (:data leaf)))
        default (when d (default-mapping d))
        names (fn [mapping k] (mapping-source (get mapping k)))
        ;; The first layer reads the leaf's data and names no column.
        ;; Alone it draws the default, and a layer added after it does
        ;; not change what it draws, whichever columns that layer names.
        default-beside? (fn []
                          (and (empty? facet-names)
                               (not (names m :x))
                               (not (names m :y))
                               (when-let [l (first (:layers leaf))]
                                 (and (nil? (:data l))
                                      (not (names (:mapping l) :x))
                                      (not (names (:mapping l) :y))))))]
    (cond
      (not default) leaf

      (or (and (not (named? :x)) (not (named? :y)))
          (default-beside?))
      (assoc leaf :mapping (merge-mappings default m))

      (and (not (named? :x)) (named? :y)
           (some #(not (contains? (layer-type/column-counts (:layer-type %)) 1))
                 (:layers leaf)))
      (let [used (into (set (keep #(when-not (map? %) %)
                                  (mapcat #(map mapping-source (vals %)) mappings)))
                       (mapcat val facet-names))
            free (first (remove used (tc/column-names d)))]
        (if free
          (assoc leaf :mapping (merge-mappings {:x free} m))
          leaf))

      :else leaf)))

(defn- keeps-from-side-on?
  "Whether a layer keeps its leaf from being drawn on its side: its
   layer type does not draw from one column, or it names an `:x`. An
   `:x` written `nil` names none (Rule S3), so `pj/elaborate`'s bar for
   a matrix cell `[nil :b]`, which carries `{:x nil}`, is drawn on its
   side as `(pj/lay-bar data {:y :b})` is."
  [layer]
  (not (and (keyword? (:layer-type layer))
            (contains? (layer-type/column-counts (:layer-type layer)) 1)
            (nil? (:x (:mapping layer))))))

(defn- drawn-on-side?
  "Whether `leaf` is drawn on its side (`side-on`): it names a column
   only on `:y` -- in its own mapping or in its layers' -- and each of
   its layers draws from one column and names no `:x`. A series counts
   as a column. Rule 2 asks this too (`layer-reads-aesthetic?`): on its
   side, a layer reads what is named on `:y`, and its stat computes the
   other axis."
  [leaf]
  (let [m (:mapping leaf)
        layers (:layers leaf)
        y (or (:y m) (some #(:y (:mapping %)) layers))]
    (boolean (and (some? y)
                  (nil? (:x m))
                  (seq layers)
                  (not-any? keeps-from-side-on? layers)))))

(defn- side-on
  "A leaf naming a column only on `:y` -- in its own mapping or in its
   layers' -- whose layers each draw from one column
   (`layer-type/column-counts` holds 1: histogram, density, rug, bar),
   drawn on its side: the column on `:x` and the coordinates flipped,
   so its distribution runs up the `:y` axis -- the margin beside a
   scatter. `(pj/pose data {:y :a})` with `pj/lay-histogram` and
   `(pj/lay-histogram pose {:y :a})` are one request. A leaf with a
   layer that names `:x`, or draws only from two columns, is left as it
   is (`keeps-from-side-on?`); a `:coord` other than `:flip` specified
   on such a leaf reports an error. (Read on `:y` alone, such a leaf
   drew nothing and failed with a NullPointerException.)"
  [leaf]
  (let [m (:mapping leaf)
        layers (:layers leaf)
        coord (get-in leaf [:opts :coord])
        y (or (:y m) (some #(:y (:mapping %)) layers))
        ;; The column's type moves with the column: `:y-type` written
        ;; beside a column on `:y` says how that column is read, and the
        ;; stat reads it as `:x-type` once the column is on `:x`. An
        ;; `:x-type` written beside it is left where it is, so a pose
        ;; that already draws keeps drawing.
        ;; An `:x` written `nil` names no column, and on its side the
        ;; column comes onto `:x`: kept, the `nil` cancelled it on a
        ;; layer whose column is on the pose's `:y`.
        on-x (fn [mapping]
               (cond-> mapping
                 (and (contains? mapping :x) (nil? (:x mapping)))
                 (dissoc :x)

                 (contains? mapping :y)
                 (-> (dissoc :y) (assoc :x (:y mapping)))

                 (and (contains? mapping :y-type) (not (contains? mapping :x-type)))
                 (-> (dissoc :y-type) (assoc :x-type (:y-type mapping)))))]
    (if (drawn-on-side? leaf)
      (do
        ;; On its side is the one way such a leaf is drawn, so `:flip`
        ;; specified says what is inferred, and any other coordinate
        ;; system has no drawing for a column that is on `:y` alone.
        (when-not (contains? #{nil :flip} coord)
          (throw (ex-info (str "This pose names " (pr-str (mapping-source y))
                               " on :y alone under layers that draw from one column,"
                               " so the pose is drawn on its side with the coordinates"
                               " flipped. :coord " (pr-str coord) " has no drawing for"
                               " a pose on its side. Name the column on :x, or leave :coord"
                               " unspecified.")
                          {:y (mapping-source y) :coord coord})))
        (-> leaf
            (cond-> (some? m) (assoc :mapping (on-x m)))
            (update :layers (fn [ls] (mapv #(cond-> % (:mapping %) (update :mapping on-x)) ls)))
            (assoc-in [:opts :coord] :flip)))
      leaf)))

(defn bare-template-error
  "The error for a pose, or a cell of one, that names columns and that
   no data and no layer reach: there is nothing to draw, and no data to
   choose a layer from. `pj/elaborate` and `pj/pose->draft` report it
   for a pose with no data anywhere, and the draft's own choices
   (`elaborate-leaf`) for such a cell beside cells that have data."
  [mapping caller]
  (ex-info (str "A pose with no data and no layers has nothing to draw: the mapping "
                (pr-str mapping)
                " is set, but no data reaches it. "
                "Attach data with pj/with-data, or add a layer with pj/lay-*, "
                "as in (pj/lay-point pose :x-column :y-column).")
           {:caller caller
            :pose-shape :bare-template
            :mapping mapping}))

(defn elaborate-leaf
  "A leaf with the draft's choices written in. `leaf` carries its full
   context -- a top-level leaf, or one `resolve-tree` resolved.

   - The row filter applied -- see `apply-where`.
   - Series pivoted -- see `pivot-leaf-series`.
   - The data's default mapping, where the leaf needs one -- see
     `infer-default-mapping`.
   - A leaf with a place and no layers draws one layer, of the type the
     data chooses.
   - A column the leaf's own mapping names is drawn by the layers that
     name no column on that axis, and by no other: where every layer
     names its own, as in
     `(-> data (pj/pose :a :b) (pj/lay-point :c :d))`, the leaf draws
     c-against-d alone and `report-unread-positions!` warns that
     `:a` and `:b` are not drawn (teaching: `pose_rules.clj`, \"Note on
     leaf-input with other columns\").
   - A layer holds the panel's columns it reads, where it names none
     or names one and its layer type needs two -- see
     `read-panel-columns`.
   - The layer `{:layer-type :infer}` this step puts on a leaf with a
     place and no layer takes the type the data chooses for the place
     it draws at.

   Idempotent: a second call finds nothing left to choose."
  [leaf]
  (let [leaf (-> leaf
                 apply-where
                 pivot-leaf-series
                 infer-default-mapping)
        own-mapping (select-keys (or (:mapping leaf) {}) [:x :y])
        own-place (position-mapping-key (:mapping leaf))
        layers (vec (or (:layers leaf) []))
        layers (cond
                 (seq layers) layers
                 ;; A cell that names columns, with no data and no layer
                 ;; reaching it: no data to choose a layer from, and
                 ;; nothing to draw -- as a pose with no data reports.
                 (and own-place (nil? (:data leaf)))
                 (throw (bare-template-error (:mapping leaf) "pj/pose->draft"))
                 own-place [{:layer-type :infer}]
                 :else [])
        leaf (read-panel-columns (assoc leaf :layers layers))
        place-mapping (fn [layer]
                        (let [k (or (layer-place leaf layer)
                                    (leaf-place leaf))]
                          (cond-> (merge-mappings (:mapping leaf) (:mapping layer))
                            (first k) (assoc :x (first k))
                            (second k) (assoc :y (second k)))))]
    (-> leaf
        (update :layers
                (fn [ls]
                  (mapv (fn [layer]
                          (if-let [t (and (infer-layer? layer)
                                          (infer-layer-type-key
                                           (place-mapping layer)
                                           (or (:data layer) (:data leaf))))]
                            (assoc layer :layer-type t)
                            layer))
                        ls)))
        side-on)))

(defn elaborate
  "`elaborate-leaf` on every leaf of a pose, each read with the context
   its ancestors give it, and each leaf's choices written back onto that
   leaf."
  ([pose] (binding [*where-warnings* (atom #{})] (elaborate pose {})))
  ([pose parent-ctx]
   (cond
     (:plotje/empty-cell pose) pose

     (leaf? pose)
     (let [;; An ancestor's layers are drawn in the cell and are not
           ;; the cell's own: what the cell's elaboration writes into
           ;; them is not kept, and the draft elaborates them again. So
           ;; a series one of them writes is pivoted with the cell's data
           ;; there, and never written onto the cell (`pivot-leaf-series`).
           anc-layers (mapv #(vary-meta % assoc ::ancestor true) (:layers parent-ctx))
           resolved {:data (or (:data pose) (:data parent-ctx))
                     ;; The coordinate system an ancestor specifies is
                     ;; the leaf's, where it specifies none: `side-on`
                     ;; reads it, and reports one it cannot draw.
                     :opts (cond-> (:opts pose)
                             (and (some? (:coord parent-ctx))
                                  (not (contains? (:opts pose) :coord)))
                             (assoc :coord (:coord parent-ctx)))
                     ;; The row filters above the leaf and its own, column
                     ;; by column: a cell's value for a column replaces its
                     ;; composite's, as a later `pj/pose` does.
                     :where (not-empty (merge (:where parent-ctx) (:where pose)))
                     :mapping (merge-mappings (:mapping parent-ctx) (:mapping pose))
                     :layers (into anc-layers (:layers pose))}
           done (binding [*quiet-ancestor-pivots* true]
                  (elaborate-leaf resolved))
           own-layers (subvec (:layers done) (count anc-layers))]
       ;; A cell whose filter leaves no rows draws a panel reading "no
       ;; data", as a facet's panel of no rows does, and does not vote
       ;; on a shared axis (`plan`, `:no-rows`).
       (do
         (cond-> (dissoc pose :where)
           ;; The filter is consumed, and kept as a record of which part
           ;; of the data the cell draws -- `infer-chrome` labels the
           ;; cells by it.
           (:where pose) (assoc :plotje/where (:where pose))

         ;; A filter above the leaf, merged with its own, narrowed the
         ;; data it draws, which `resolve-tree` would otherwise hand it
         ;; unfiltered.
           (or (:filtered? parent-ctx)
               (not (identical? (:data resolved) (:data done))))
           (assoc :data (:data done))

           ;; Data written here from what the cell inherited is still a
           ;; part of its ancestor's dataset; sharing reads this to tell
           ;; a split from cells handed over with data of their own.
           (and (nil? (:data pose))
                (or (:filtered? parent-ctx)
                    (not (identical? (:data resolved) (:data done)))))
           (assoc :plotje/part-of-parent-data true)

           ;; The columns a pivoted series read, which the pivoted data
           ;; no longer holds; sharing reads them (`series-columns`).
           (:plotje/series-columns done)
           (assoc :plotje/series-columns (:plotje/series-columns done))

           (not= (:mapping resolved) (:mapping done))
         ;; The elaborated mapping already holds the leaf's own keys over
         ;; its ancestors', with its choices -- a default mapping, a
         ;; pivoted series -- written in.
           (assoc :mapping (:mapping done))

           (not= own-layers (vec (or (:layers pose) [])))
           (assoc :layers own-layers)

           ;; A coordinate system the draft chose -- a column on `:y`
           ;; alone drawn on its side (`side-on`).
           (and (get-in done [:opts :coord])
                (not (get-in pose [:opts :coord]))
                ;; Not the one inherited: that stays on the ancestor.
                (not= (get-in done [:opts :coord]) (get-in resolved [:opts :coord])))
           (assoc-in [:opts :coord] (get-in done [:opts :coord])))))

     :else
     ;; A composite's row filter is not applied here: it travels down,
     ;; merged column by column with the filters below it, and each leaf
     ;; applies the result once to the data it draws.
     (let [ctx {:filtered? (boolean (or (:filtered? parent-ctx) (:where pose)))
                :data (or (:data pose) (:data parent-ctx))
                :where (merge (:where parent-ctx) (:where pose))
                :mapping (merge-mappings (:mapping parent-ctx) (:mapping pose))
                :layers (into (vec (:layers parent-ctx)) (:layers pose))
                :coord (if (contains? (:opts pose) :coord)
                         (get-in pose [:opts :coord])
                         (:coord parent-ctx))}]
       (-> pose
           (dissoc :where)
           (update :poses (fn [ps] (mapv #(elaborate % ctx) ps))))))))

;; ---- A layer left without a column its layer type draws from ----
;;
;; Asked once per draft layer, after its mapping is resolved and its
;; written values are columns: a layer that reads rows needs a column on
;; `:x`, and a `:y` column too unless its type draws from one column or
;; its stat computes `:y`. `resolve/resolve-draft-layer` asks the second
;; half again at plan time, for a draft built by hand. The two share
;; `stat/computes` and the set of marks drawn from written values, and
;; cannot share more, because only this site has the layer's call and
;; the pose's mapping to name.

(defn- one-column-layer-fns
  "The `lay-*` functions of the registered layer types that draw from
   one column, as a phrase."
  []
  (let [names (->> (layer-type/registered)
                   keys
                   (filter #(contains? (layer-type/column-counts %) 1))
                   (map #(str "pj/lay-" (name %)))
                   sort)]
    (if (next names)
      (str (str/join ", " (butlast names)) " or " (last names))
      (first names))))

(defn- layer-missing-columns
  "The axes on which a draft layer lacks a column its type draws from,
   as a vector of `:x` and `:y` -- empty where it has what it needs.
   `resolved` is the layer's mapping after `resolve-positional-values`,
   so a written value is already a column."
  [resolved layer-type-key]
  (let [mark (:mark resolved)
        x (:x resolved)
        y (:y resolved)
        counts (layer-type/column-counts layer-type-key)
        stat (:stat (resolve/infer-layer-type (select-keys resolved [:mark :stat :y])
                                              nil nil false false))
        y-free? (or (contains? counts 1)
                    (:x-only resolved)
                    (= :rug mark)
                    (:y (stat/computes (assoc resolved :stat stat))))]
    (cond
      (or (= :infer mark)
          (= :infer layer-type-key)
          (resolve/written-position-marks mark)) []
      (and (nil? x) (nil? y)) (if y-free? [:x] [:x :y])
      (nil? x) [:x]
      (and (nil? y) (not y-free?)) [:y]
      :else [])))

(defn- missing-columns-message
  [missing resolved d {:keys [layer-type-key layer-mapping leaf-mapping written columns
                              side-on-blockers series-columns]}]
  (let [fn-name (if (keyword? layer-type-key)
                  (str "pj/lay-" (name layer-type-key))
                  (str "A layer of mark " (pr-str (:mark resolved))))
        counts (layer-type/column-counts layer-type-key)
        ;; The columns of the data as the layer was given it: a written
        ;; value is a column of `d` by now, under a name nobody wrote.
        cols (vec (sort-by str (or columns (rowid/visible-names d))))
        col-set (set cols)
        draws (cond
                (= #{1} counts) "one column, on :x"
                (= #{1 2} counts) "one column on :x, or two on :x and :y"
                :else "two columns, one on :x and one on :y")
        ;; What the layer does have, each with where it was named.
        ;; A series on :x or :y is pivoted before this check, so the
        ;; layer names the value column the pivot invents. The message
        ;; names the series by the columns written, and describes the
        ;; fix in words where a form would print the invented column.
        series (into {} (keep (fn [k]
                                (when-let [cols (get series-columns k)]
                                  [k (series-title cols)])))
                     [:x :y])
        invented (conj (series-value-columns) default-series-label)
        named (for [k (concat [:x :y] (sort (disj defaults/column-keys :x :y)))
                    :let [v (get written k)]
                    :when (and (some? v)
                               (some? (get resolved k))
                               ;; Off `:x` and `:y`, only a column: a
                               ;; value read through the scale names
                               ;; none, though it may be spelled as one
                               ;; -- the default colour of a layer
                               ;; overlaid on others is its column's
                               ;; name (`overlay-labels`).
                               (or (#{:x :y} k)
                                   (and (not= :value (get-in written [:__source k]))
                                        (contains? col-set v)))
                               (not (and (seq series) (contains? invented v)
                                         (not (contains? series k)))))]
                (str k " " (if-let [t (get series k)]
                             (str "the series " t)
                             (pr-str v))
                     (cond (contains? (::from-panel (meta layer-mapping)) k)
                           " (the panel's column, named by another layer)"
                           (contains? layer-mapping k) ""
                           (contains? leaf-mapping k) " (from the pose)"
                           :else "")))
        x (when (:x resolved) (:x written))
        y (when (:y resolved) (:y written))
        from-panel? (seq (::from-panel (meta layer-mapping)))
        ;; How to write the fix: a call for a registered layer type, a
        ;; mapping for a layer whose type is a map.
        lay (fn [& args]
              (if (keyword? layer-type-key)
                (str "(" fn-name " pose " (str/join " " args) ")")
                (str "{" (str/join " " (map #(str %1 " " %2) [:x :y] args))
                     "} in its :mapping")))]
    (str fn-name " draws from " draws ", and this layer has no column on "
         (str/join " or " (map str missing)) ". "
         (cond
           (and (seq named) from-panel?) (str "It reads " (str/join ", " named) ". ")
           (seq named) (str "It names " (str/join ", " named) ". ")
           :else "It names no column. ")
         (cond
           (= [:x :y] missing)
           (str "Name both on the layer -- " (lay ":x-column" ":y-column")
                " -- or in the pose's mapping, which every layer of the pose reads.")

           ;; Series in pairs on the pose's mapping reach only a layer
           ;; reading both axes (`effective-series`), so the pose's
           ;; mapping is no place for this layer's column.
           (and (= [:x] missing)
                (resolve/series-columns (:x leaf-mapping))
                (resolve/series-columns (:y leaf-mapping)))
           (str "Name it on the layer -- " (lay ":x-column")
                ": the pose's mapping holds series in pairs, which reach only"
                " a layer reading both axes.")

           (and (= [:x] missing) (nil? y))
           (str "Name it on the layer -- " (lay ":x-column")
                " -- or in the pose's mapping, which every layer of the pose reads.")

           ;; The pose names a column on `:y` alone, which `side-on`
           ;; draws on its side -- unless another layer keeps it from.
           (and (= [:x] missing) (= #{1} counts)
                (seq side-on-blockers)
                (not-any? #{fn-name} side-on-blockers))
           (str "A column named on :y alone is drawn on its side where every"
                " layer draws from one column and names no :x of its own, and "
                (str/join ", " side-on-blockers)
                (if (next side-on-blockers) " do not" " does not")
                ", so this pose is not drawn on its side. Name this layer's"
                " column on :x -- " (lay (pr-str y)) " -- to draw it upright"
                " beside the other layers, or draw it on its side on a pose"
                " of its own"
                (when (keyword? layer-type-key)
                  (str ": (" fn-name " data {:y " (pr-str y) "})"))
                ".")

           (= [:x] missing)
           (str "Name the :x column on the layer -- " (lay ":x-column" (pr-str y))
                " -- or in the pose's mapping, which every layer of the pose reads.")

           ;; A value written on `:x`, with nothing on `:y`.
           (not (contains? col-set x))
           (str "Name the :y column, or write a :y value, on the layer -- "
                (if (keyword? layer-type-key)
                  (str "(" fn-name " pose {:x " (pr-str x) " :y ...})")
                  (str "{:x " (pr-str x) " :y ...} in its :mapping"))
                " -- or name the column in the pose's mapping.")

           (contains? series :x)
           (str "Name the :y column on the layer, after the series on :x, or"
                " in the pose's mapping. To draw the series alone, use a layer"
                " that draws from one column: " (one-column-layer-fns) ".")

           :else
           (str "Name the :y column on the layer -- " (lay (pr-str x) ":y-column")
                " -- or in the pose's mapping. To draw " (pr-str x)
                " alone, use a layer that draws from one column: "
                (one-column-layer-fns) "."))
         (when (and (nil? x) (nil? y) (nil? (default-mapping d)))
           (str " The data has " (count cols) " columns, so none is read by default."))
         (if (seq series)
           (str " Available columns besides the series: "
                (vec (remove invented cols)))
           (str " Available columns: " cols)))))

(defn- check-layer-columns!
  "Report a layer left without a column its layer type draws from.
   `ctx` carries the layer's mapping as written (`:written`, before its
   values became columns) and the columns of the data it was given
   (`:columns`), which are what the message names."
  [resolved d ctx]
  (when d
    (let [missing (layer-missing-columns resolved (:layer-type-key ctx))]
      (when (seq missing)
        (throw (ex-info (missing-columns-message missing resolved d ctx)
                        {:layer-type (:layer-type-key ctx)
                         :missing missing
                         :x (:x resolved)
                         :y (:y resolved)
                         :columns (vec (sort-by str (or (:columns ctx)
                                                        (rowid/visible-names d))))}))))))

(def ^:dynamic *blank-notes*
  "Bound to an atom by `compositor/composite-pose->draft` while it drafts
   the cells of an arrangement: `leaf->draft` collects there the Note for
   a cell that draws nothing, in place of printing it; the Note is
   printed where no cell draws."
  nil)

(defn leaf->draft
  "Emit a draft vector from a leaf pose. A draft has one entry per
   applicable layer; each entry is a flat map carrying the merged
   aesthetic mapping (pose < layer-type-info < layer), the layer's
   :stat/:position/:mark as first-class siblings, each aesthetic's
   resolved scale spec under its own key, and plot-level :coord
   stamped from :opts. The scales come from the mapping, which is
   where `pj/scale` writes them; only :coord is still an option.

   If the leaf's :opts carry :facet-col or :facet-row, the draft is
   multiplied over distinct facet values. Each variant carries a
   filtered :data plus :facet-col / :facet-row labels that plan.clj
   detects to build the facet grid.

   The leaf's :opts is passed through to plan/draft->plan; in
   particular the compositor uses :suppress-legend on grid cells.

   `elaborate-leaf` has written the type of each layer it can choose
   one for; a layer left `:infer` is drafted with no `:mark`, which
   `pj/draft->plan` reports.

   Data precedence: layer :data > leaf :data.

   :__panel-idx is the panel a draft entry belongs to, which plan.clj
   groups by. A leaf draws one panel -- its layers share it -- and
   faceting multiplies it, so the index is the facet variant."
  [leaf]
  (let [leaf         (elaborate-leaf leaf)
        leaf-mapping (or (:mapping leaf) {})
        ;; Tagged before anything splits it, so that a facet's subsets
        ;; carry where their rows came from rather than renumbering
        ;; from zero. See `impl/rowid`.
        leaf-data    (rowid/tag (coerce-dataset (:data leaf)))
        opts         (or (:opts leaf) {})
        coord-type   (:coord opts)
        ;; `elaborate-leaf` has written in the layer a leaf with a place
        ;; and no layers draws, and the one the pose's own place keeps
        ;; where no layer draws there. An entirely empty leaf emits
        ;; nothing, so plan produces a minimal placeholder.
        applicable   (or (:layers leaf) [])
        ;; The panel aesthetics are read here and stripped before
        ;; anything downstream sees the mapping: a panel is a
        ;; destination for a distinction, not something a mark draws.
        ;; `:opts` is the older spelling `pj/facet` used to write, kept
        ;; so a hand-built pose carrying it still faceted.
        facet-col    (or (mapping-source (:col leaf-mapping)) (:facet-col opts))
        facet-row    (or (mapping-source (:row leaf-mapping)) (:facet-row opts))
        col-domain   (panel-domain (:col leaf-mapping))
        row-domain   (panel-domain (:row leaf-mapping))
        leaf-mapping (dissoc leaf-mapping :col :row)
        variants     (facet-variants leaf-data facet-col facet-row col-domain row-domain)
        ;; The layers that keep a column on `:y` alone from being drawn
        ;; on its side, for `check-layer-columns!` to name.
        side-on-blockers (when (and (nil? (:x leaf-mapping))
                                    (or (some? (:y leaf-mapping))
                                        (some #(:y (:mapping %)) applicable)))
                           (vec (distinct
                                 (for [l applicable
                                       :when (keeps-from-side-on? l)]
                                   (if (keyword? (:layer-type l))
                                     (str "pj/lay-" (name (:layer-type l)))
                                     "a layer whose type is a map")))))
        ;; Said once per draft, and only where the leaf's own layers made
        ;; the split -- a faceted leaf has many panels and no disagreement
        ;; to report.
        _            (check-shared-panel! leaf)
        ;; A pose with data, no layer and no column named, on data too
        ;; wide for a default mapping, draws nothing. Said here, where
        ;; `(-> data pj/lay-point)` on the same data reports that no
        ;; column is read by default; without it the figure is blank
        ;; and nothing says why.
        ;; In an arrangement the compositor binds `*blank-notes*` and
        ;; prints the note only where no cell draws.
        _            (when (and leaf-data (empty? applicable))
                       (let [cols (rowid/visible-names leaf-data)
                             note (str "Note: this pose draws nothing. It names no column on :x"
                                       " or :y and has no layer, and its data has "
                                       (count cols) " columns, so none is read by default."
                                       " Name the columns to draw -- (pj/pose data :x-column"
                                       " :y-column) -- or add a layer that names them."
                                       " Available columns: "
                                       (vec (sort-by str cols)))]
                         (if *blank-notes*
                           (swap! *blank-notes* conj note)
                           (println note))))
        ;; What tells the overlaid layers apart, where they disagree
        ;; about a column and the writer has not said. Written as a
        ;; value read through the scale, which is the form that draws
        ;; one palette colour and earns a legend entry -- the same
        ;; route `{:color {:value "Model A" :scale true}}` takes.
        ov-labels    (overlay-labels leaf)
        rule-unread  (rule-columns-not-drawn leaf)
        ov-colors    (when ov-labels (default-color-layers leaf))
        ;; A key column named with `:as` titles the legend too, as the
        ;; writer's own title does.
        overlay-legend-titled? (or (legend-titled? leaf nil :color)
                                   (series-key-named? leaf))
        ;; The order the whole data holds a column's categories in,
        ;; which the panels of a facet cannot give: each holds some of
        ;; the rows. The plan orders a shared categorical axis by it
        ;; (`plan/order-categories`).
        whole        (when (next variants) (coerce-dataset leaf-data))
        ;; As the axis lists them: display labels
        ;; (`stat/format-category-column`), so a keyword category is
        ;; found by its label.
        ;; A layer's pivot of the leaf's data (`::leaf-pivot`) is the
        ;; whole of the rows it draws, as the leaf's data is for the
        ;; other layers.
        whole-of     (let [memo (atom {})]
                       (fn [layer]
                         (when whole
                           (if (::leaf-pivot layer)
                             (let [d (:data layer)
                                   k (System/identityHashCode d)]
                               (or (get @memo k)
                                   (let [ds (coerce-dataset d)]
                                     (swap! memo assoc k ds)
                                     ds)))
                             whole))))
        ;; Remembered by the dataset's identity and the column: a
        ;; dataset's own hash reads every value.
        by-data      (fn [f]
                       (let [memo (atom {})]
                         (fn [d col]
                           (let [k [(System/identityHashCode d) col]]
                             (if-let [e (find @memo k)]
                               (val e)
                               (let [v (f d col)]
                                 (swap! memo assoc k v)
                                 v))))))
        category-order (by-data
                        (fn [whole col]
                          (some->> (data-category-order whole [col])
                                   (map defaults/fmt-category-label)
                                   distinct
                                   vec)))
        ;; The same order for a legend, in the data's own values, which
        ;; is what `plan/collect-colors` and `plan/collect-shapes` hold.
        ;; Only for a column of the whole data read as it stands: a
        ;; layer bringing its own data, or a value written in place of
        ;; a column, has no rows here to take an order from.
        legend-order (by-data
                      (fn [whole col]
                        (when (and whole (resolve/column-ref? col)
                                   (contains? (set (tc/column-names whole)) col))
                          (data-category-order whole [col]))))
        ;; Where the axis reads the column as categories, by the one
        ;; function: the type written beside the axis, else the
        ;; column's own.
        categories-of (fn [whole resolved axis]
                        (let [col (get resolved axis)]
                          (when (and whole (resolve/column-ref? col)
                                     (contains? (set (tc/column-names whole)) col)
                                     (= :categorical (resolve/column-type whole resolved axis)))
                            (category-order whole col))))
        _            (doseq [l applicable]
                       (report-rows-in-no-panel! l variants))]
    (vec
     (for [[variant-idx variant] (map-indexed vector variants)
           [layer-idx layer] (map-indexed vector applicable)]
       (let [layer-type-info  (resolve-layer-type-info (:layer-type layer))
             ;; A rule's or a band's own columns that the panel does not
             ;; draw -- see `rule-columns-not-drawn`.
             unread-axes      (nth rule-unread layer-idx nil)
             layer-mapping    (cond-> (report-panel-aesthetic-on-layer
                                       (or (:mapping layer) {}))
                                unread-axes
                                (as-> m (apply dissoc m (mapcat (fn [a] [a ({:x :x-type :y :y-type} a)])
                                                                unread-axes)))
                                (rug-side-from-columns (or (:mark (:mapping layer))
                                                           (:mark layer-type-info))
                                                       (or (:mapping layer) {})
                                                       leaf-mapping)
                                (assoc :side :y)
                                (and (nth ov-colors layer-idx nil)
                                     (nth ov-labels layer-idx nil))
                                (assoc :color
                                       ;; The entries name the columns, so a
                                       ;; legend titled "color" says nothing
                                       ;; the reader cannot already see. A
                                       ;; title the writer set is left alone.
                                       (default-color (nth ov-labels layer-idx)
                                                      (if overlay-legend-titled?
                                                        true
                                                        {:label ""}))))
             layer-structural (select-keys layer [:stat :position :mark])
             ;; Explicit mappings are unwrapped before anything reads
             ;; the merged map, so every check and every later stage
             ;; sees a plain value with the writer's two choices
             ;; recorded beside it.
             resolved (normalize-explicit-mappings
                       (-> leaf-mapping
                           (merge-mappings layer-type-info)
                           (merge-mappings layer-mapping)
                           (merge-mappings layer-structural)))
             ;; A layer type that draws from one column and computes
             ;; what it draws on `:y` -- a histogram, a density -- reads
             ;; no `:y` column. One reaches it from the pose's mapping,
             ;; or from the panel's columns, beside layers that do read
             ;; it; kept in the draft layer it titled the count axis
             ;; with that column. A `:y` with no `:x` beside it is the
             ;; layer's one column, written on the other axis, and is
             ;; left for `check-layer-columns!` to name.
             resolved (if (and (:x-only resolved)
                               (some? (:x resolved))
                               (:y (stat/computes resolved)))
                        (dissoc resolved :y :y-type)
                        resolved)
             ;; A layer's pivot of the leaf's data (`::leaf-pivot`)
             ;; is the leaf's rows, read as the leaf's are.
             layer-own-data?  (and (some? (:data layer)) (not (::leaf-pivot layer)))
             written          resolved
             ;; The columns of the data as written a series on `:x` or
             ;; `:y` reads, where the layer draws one: the plan titles
             ;; the axis by them, and a message names the series by
             ;; them, never by the value column the pivot invented.
             axis-series-columns (fn [m]
                                   (into {}
                                         (for [axis [:x :y]
                                               :let [c (mapping-source (get m axis))
                                                     cols (when (some? c)
                                                            (series-columns leaf layer axis c))]
                                               :when (and cols (not= cols [c]))]
                                           [axis cols])))
             ;; A layer's own data is split by the facet as the leaf's
             ;; is, where it has the facet's column (`split-layer-data`).
             given-data       (rowid/tag (coerce-dataset (if-let [ld (:data layer)]
                                                           (split-layer-data ld variant)
                                                           (:data variant))))
             ;; An :x or :y given as a value becomes data before anything
             ;; else looks at the mapping, so every check and every later
             ;; stage sees the ordinary shape: columns named by a mapping.
             [resolved d] (resolve-positional-values
                           resolved
                           given-data
                           layer-own-data?)]
         (validate-columns resolved d
                           {:layer-mapping layer-mapping
                            :layer-type-info layer-type-info
                            :layer-type-key (:layer-type layer)
                            :layer-own-data? layer-own-data?
                            :available (when given-data (rowid/visible-names given-data))})
         (check-layer-columns! resolved d
                               {:layer-mapping (or (:mapping layer) {})
                                :leaf-mapping leaf-mapping
                                :written written
                                :series-columns (axis-series-columns written)
                                :side-on-blockers side-on-blockers
                                :columns (when given-data (rowid/visible-names given-data))
                                :layer-type-key (:layer-type layer)})
         (validate-column-only-aesthetics resolved d)
         (validate-unscaled-channel-options resolved opts)
         (-> resolved
             ;; A rule or a band is drawn once, from written values, so a
             ;; colour column has no row to colour it by. Kept, the
             ;; column drew a legend of colours nothing used. Inherited
             ;; from the pose it is meant for the other layers and is
             ;; dropped here without a word; written on the rule itself
             ;; it is marked for `plan`'s warning.
             (as-> r (let [c (:color r)]
                       (if (and (resolve/written-position-marks (:mark r))
                                (resolve/column-ref? c)
                                d (contains? (set (tc/column-names d)) c))
                         (cond-> (dissoc r :color :color-type)
                           (contains? layer-mapping :color)
                           (assoc :undrawn-rule-color [(:layer-type layer) c]))
                         r)))
             (assoc :data d
                    :__panel-idx variant-idx)
             (cond-> unread-axes
               (assoc :unread-rule-columns
                      [(:layer-type layer)
                       (mapv #(vector % (mapping-source (get (:mapping layer) %))) unread-axes)]))
             (merge (layer-scale-specs resolved))
             (cond->
              coord-type  (assoc :coord coord-type)
              ;; Marks this layer as one of a set overlaid on a panel
              ;; whose columns disagree, so the axis can name all of
              ;; them, whatever colours the layers are drawn in. Only
              ;; these: an annotation placed in drawing space leaves the
              ;; axis title alone.
              (and ov-labels (nth ov-labels layer-idx nil))
              (assoc :overlay-labelled true)
              (:x (axis-series-columns written))
              (assoc :__x-columns (:x (axis-series-columns written)))
              (:y (axis-series-columns written))
              (assoc :__y-columns (:y (axis-series-columns written)))
              ;; The category, and beside it the column it is a value
              ;; of, which the plan names where the panels do not fit.
              (:facet-col variant) (assoc :facet-col (:facet-col variant)
                                          :__facet-col-column facet-col)
              ;; A cell labelled on its own (`infer-strips`), drawn with
              ;; a strip as one panel of a facet is.
              (and (not (:facet-col variant)) (:plotje/strip-label opts))
              (assoc :facet-col (:plotje/strip-label opts))
              ;; A cell of a split written as row filters is a panel of
              ;; that split (`resolve/empty-facet-panel?`).
              (and (not layer-own-data?) (:plotje/where leaf))
              (assoc :__filtered true)
              ;; The diagonal of a scatter plot matrix (`facet-cell`).
              (and (not layer-own-data?) (:plotje/diagonal leaf))
              (assoc :__fit-y-to-x true)
              (:facet-row variant) (assoc :facet-row (:facet-row variant)
                                          :__facet-row-column facet-row)
              (and (not layer-own-data?) (categories-of (whole-of layer) resolved :x))
              (assoc :__x-order (categories-of (whole-of layer) resolved :x))
              (and (not layer-own-data?) (categories-of (whole-of layer) resolved :y))
              (assoc :__y-order (categories-of (whole-of layer) resolved :y))
              (and (not layer-own-data?) (legend-order (whole-of layer) (:color resolved)))
              (assoc :__color-order (legend-order (whole-of layer) (:color resolved)))
              (and (not layer-own-data?) (legend-order (whole-of layer) (:shape resolved)))
              (assoc :__shape-order (legend-order (whole-of layer) (:shape resolved))))
             (cond-> (= :infer (:mark resolved))
               (-> (dissoc :mark :stat)))))))))

;; ---- The step: `pj/elaborate` ----
;;
;; What a lean pose leaves out, written into it as `pj/lay-*` writes
;; it: the default mapping of data of one to three columns, and a layer
;; in every cell that no layer reaches, of the type the draft chooses
;; there. The draft's own choices (`elaborate-leaf`) stay, and decide
;; wherever the step leaves a pose as written.

(defn- columns-facet?
  "Whether `pose` holds a facet over columns -- a `:facet` naming columns
   on `:x` or `:y`, as `pj/matrix` writes one."
  [pose]
  (boolean (some (fn [x] (and (map? x) (or (contains? x :x) (contains? x :y))))
                 (tree-seq map? #(filter map? (vals %)) (or (:facet pose) {})))))

(defn- chosen-layer-type
  "The layer type the draft draws a layer naming no column with on the
   leaf `resolved` -- the type `elaborate-leaf` gives a leaf with a place
   and no layer -- or nil where it chooses none. A leaf with a place and
   no data has no type to choose and nothing to draw: the step reports
   it, as drawing does (`bare-template-error`)."
  [resolved]
  (when (and (nil? (:data resolved)) (position-mapping-key (:mapping resolved)))
    (throw (bare-template-error (:mapping resolved) "pj/elaborate")))
  (let [t (try (-> resolved
                   (assoc :layers [{:layer-type :infer}])
                   elaborate-leaf
                   :layers
                   first
                   :layer-type)
               ;; An error Plotje reports about a column is reported
               ;; here, as drawing reports it (`infer-layer-type-key`).
               (catch clojure.lang.ExceptionInfo e (throw e))
               (catch Throwable _ nil))]
    (when (and (keyword? t) (not= :infer t)) t)))

(defn- context-at
  "The node at `path` of `pose`, and what it gets from above merged with
   its own: data, row filter, mapping and coordinate system."
  [pose path]
  (loop [node pose
         path (seq path)
         ctx {}]
    (let [ctx {:data (or (:data node) (:data ctx))
               :where (not-empty (merge (:where ctx) (:where node)))
               :mapping (merge-mappings (:mapping ctx) (:mapping node))
               :coord (if (contains? (:opts node) :coord)
                        (get-in node [:opts :coord])
                        (:coord ctx))}]
      (if path
        (recur (nth (:poses node) (first path)) (next path) ctx)
        [node ctx]))))

(defn- resolved-cell
  "A leaf to choose a layer type on: the context of `node` with the
   mapping `m` and no layer."
  [node ctx m]
  {:data (:data ctx)
   :where (:where ctx)
   :opts (cond-> (:opts node)
           (and (some? (:coord ctx)) (not (contains? (:opts node) :coord)))
           (assoc :coord (:coord ctx)))
   :mapping m
   :layers []})

(defn- path-keys [path] (vec (interleave (repeat :poses) path)))

(defn- layers-along
  "The layers of every node from the root of the fitted pose `fitted`
   down to the node at `path`: `fit-layers` leaves a layer that reaches
   every cell on the composite it was written on."
  [fitted path]
  (loop [node fitted
         path (seq path)
         acc (vec (:layers fitted))]
    (if path
      (let [child (nth (:poses node) (first path))]
        (recur child (next path) (into acc (:layers child))))
      acc)))

(defn- leaf-paths [pose]
  (if (seq (:poses pose))
    (mapv :path (leaf-entries (dissoc pose :mapping) (or (:mapping pose) {}) {} []))
    [[]]))

(defn holds-series?
  "Whether a series is written on `leaf`'s mapping or on one of `layers`
   -- those that reach it. The draft pivots the series before it writes
   a default mapping, so the two writers of the default before the
   draft, `pj/infer-mapping` and `pj/elaborate`, read the default of
   such a leaf from a pivoted copy (`series-default-mapping`)."
  ([leaf] (holds-series? leaf (:layers leaf)))
  ([leaf layers]
   (boolean (or (seq (series-in (or (:mapping leaf) {})))
                (some #(seq (series-in (or (:mapping %) {}))) layers)))))

(declare quietly)

(defn series-default-mapping
  "The keys the draft adds to the mapping of `resolved` -- a leaf where
   a series is written, with its data, its mapping and the layers that
   reach it -- once the series is pivoted: `infer-default-mapping` on
   the pivoted leaf (`pivot-leaf-series`), as `elaborate-leaf` runs the
   two. Written on the leaf before the pivot, they draw the same: the
   keys are returned only where each names a column of the data as
   written, and where the leaf with them written pivots to the mapping
   and layers the draft draws, with no key left for the draft to add.
   Nil otherwise, and where the pivot reports an error, which the draft
   then reports. Prints nothing (`quietly`)."
  [resolved]
  (quietly
   (fn []
     (try
       (let [p (pivot-leaf-series resolved)
             q (infer-default-mapping p)
             added (apply dissoc (or (:mapping q) {}) (keys (or (:mapping p) {})))
             columns (when (:data resolved)
                       (set (tc/column-names (coerce-dataset (:data resolved)))))]
         (when (and (seq added)
                    columns
                    (every? (fn [v] (contains? columns (mapping-source v))) (vals added)))
           (let [p2 (pivot-leaf-series (update resolved :mapping #(merge-mappings added (or % {}))))]
             (when (and (= (:mapping p2) (:mapping q))
                        (= (mapv :mapping (:layers p2)) (mapv :mapping (:layers q)))
                        (= (:mapping (infer-default-mapping p2)) (:mapping p2)))
               added))))
       (catch Exception _ nil)))))

(defn- split-facets
  "`pose` with each facet over columns split into its cells, as the
   draft splits it before it fits the layers above to the cells
   (`expand-facet-nodes`), so a layer above is judged to reach a cell of
   a facet as it is drawn. As written where there is no such facet, where
   splitting reports an error (the draft then reports it), and where it
   would move another cell (a series faceted by its own key)."
  [pose]
  (if-not (some :facet (tree-seq #(seq (:poses %)) :poses pose))
    pose
    (let [s (try (expand-facet-nodes pose) (catch Exception _ nil))
          split-paths (when s (set (leaf-paths s)))]
      (if (and s
               (every? (fn [path]
                         (or (columns-facet? (get-in pose (path-keys path)))
                             (contains? split-paths path)))
                       (leaf-paths pose)))
        s
        pose))))

(defn- split-fitted
  "`pose` split as the draft splits it (`split-facets`), with the layers
   above fitted to the cells (`fit-layers`)."
  [pose]
  (let [s (split-facets pose)]
    (if (seq (:poses s)) (fit-layers s) s)))

(defn- with-default-mappings
  "`pose` with the default mapping of each leaf written on it: the keys
   `infer-default-mapping` adds for the leaf with the layers that reach
   it, and no other.

   Read as the draft reads it: after the layers above are fitted to the
   cells (`fit-layers`), so a cell that no layer reaches and that names
   no column is left empty, as drawn.

   In a composite the defaults are left as written where writing them
   would change which layers above reach any cell: a cell naming no
   column fits no layer naming none, and would fit one once it names
   two. The check runs over every cell for the write as made, since one
   cell's mapping changes where a layer above is drawn. The draft then
   writes the defaults left out.

   Where a series is written on the leaf or on a layer reaching it, the
   draft pivots the series before it writes a default; the keys are
   those it adds then (`series-default-mapping`)."
  [pose]
  (let [composite? (seq (:poses pose))
        fitted (fn [p] (if composite? (fit-layers p) p))
        reach (fn [f path] (mapv #(select-keys % [:layer-type :mapping]) (layers-along f path)))
        f0 (fitted pose)
        ;; The pose as the draft fits its layers: each facet over columns
        ;; split into its cells first (`split-facets`), where a cell
        ;; outside a facet keeps its path.
        s0 (let [s (split-facets pose)]
             (if (identical? s pose) f0 (split-fitted s)))
        written (reduce
                 (fn [acc path]
                   (let [[node ctx] (context-at pose path)
                         ;; A facet over columns is read as written, before
                         ;; the split; any other cell with the layers the
                         ;; draft fits to it.
                         g (if (columns-facet? node) f0 s0)
                         fnode (get-in g (path-keys path))
                         layers (vec (layers-along g path))
                         resolved {:data (:data ctx)
                                   :mapping (:mapping ctx)
                                   :layers layers
                                   :facet (:facet node)}
                         added (cond
                                 (or (:plotje/empty-cell node) (:plotje/empty-cell fnode))
                                 nil

                                 (holds-series? ctx layers)
                                 (series-default-mapping resolved)

                                 :else
                                 (apply dissoc
                                        (or (:mapping (infer-default-mapping resolved)) {})
                                        (keys (or (:mapping resolved) {}))))]
                     (cond-> acc (seq added) (assoc path added))))
                 {}
                 (leaf-paths pose))
        write (fn [p paths]
                (reduce (fn [p path]
                          (update-in p (conj (path-keys path) :mapping)
                                     #(merge-mappings (written path) (or % {}))))
                        p
                        paths))
        q (write pose (keys written))
        ;; Writing one cell's mapping can change which cells a layer
        ;; above reaches, so a write is checked over every cell, as made,
        ;; and over the cells of each facet as the draft splits it.
        keeps-reach? (fn [p] (let [cells0 (leaf-paths s0)
                                   f (split-fitted p)]
                               (and (= cells0 (leaf-paths f))
                                    (every? #(= (reach s0 %) (reach f %)) cells0))))]
    (cond
      (not (and composite? (seq written))) q
      (keeps-reach? q) q
      :else
      (let [f1 (fitted q)
            kept (filter #(= (reach f0 %) (reach f1 %)) (keys written))
            q2 (write pose kept)]
        (if (and (seq kept) (keeps-reach? q2)) q2 pose)))))

(defn- facet-cells-chosen
  "The cells of the facet over columns `node`, at `path` -- `ctx` is what
   reaches it from above -- that no layer reaches, each with the layer
   type it chooses. The facet is read as split in `split`, the pose split
   as the draft splits it (`split-facets`); `reached?` says whether a
   layer fitted to the whole of `split` reaches the cell at a path of it.

   `{:e facet :cells [panel mapping ...] :chosen [{:path :cell :type}]}`,
   `:e` the split facet with what reaches it merged in. Nil where every
   cell is reached; `::as-written` where some cell chooses no type, or
   the facet is not split -- the draft then chooses there."
  [node ctx path split reached?]
  (when (:data ctx)
    (let [f (get-in split (path-keys path))]
      (if-not (seq (:poses f))
        ::as-written
        (let [;; The split writes the panel's columns on the facet's own
              ;; mapping; what reaches it from above goes under them.
              e (assoc f
                       :mapping (merge-mappings (:mapping ctx) (:mapping f))
                       :data (or (:data f) (:data ctx)))
              entries (vec (for [en (leaf-entries (dissoc e :mapping) (or (:mapping e) {}) {} [])
                                 :when (not (:plotje/empty-cell (:leaf en)))]
                             en))
              unreached (vec (for [en entries
                                   :let [p (into path (:path en))]
                                   :when (not (reached? p))]
                               {:path p :cell (cell-panel-mapping en (:data e))}))]
          (when (seq unreached)
            (let [chosen (mapv #(assoc % :type (chosen-layer-type (resolved-cell node ctx (:cell %))))
                               unreached)]
              (if (every? :type chosen)
                {:e e
                 :cells (mapv #(cell-panel-mapping % (:data e)) entries)
                 :chosen chosen}
                ::as-written))))))))

(defn- facet-cells-filled
  "The layers to write on a facet over columns for its cells that no
   layer reaches and that choose a type not in `at-root` (written once,
   at the root of the arrangement): one layer per layer type those cells
   choose, naming no column, where the facet draws that layer in exactly
   the cells that chose its type (`cells-fitting-layer`). Otherwise one
   layer per such cell, naming the fewest of the cell's columns that keep
   it to that cell, a `nil` on an axis where the cell draws no column
   (`names-another-column?`). `::as-written` where some cell has no such
   naming -- the draft then chooses there, as it does today.

   `chosen` is what `facet-cells-chosen` returns."
  [{:keys [e cells chosen]} lay-layer at-root]
  (let [drawn-in (fn [layer]
                   (let [f (set (cells-fitting-layer e layer))]
                     (if (empty? f) (set cells) f)))
        namings (fn [c]
                  (cond-> []
                    (some? (:x c)) (conj {:x (:x c)})
                    (some? (:y c)) (conj {:y (:y c)})
                    (and (some? (:x c)) (some? (:y c))) (conj {:x (:x c) :y (:y c)})
                    (not (and (some? (:x c)) (some? (:y c)))) (conj (select-keys c [:x :y]))))
        chosen (remove (comp at-root :type) chosen)
        ls (vec (mapcat
                 (fn [t]
                   (let [mine (set (keep (fn [{:keys [cell type]}] (when (= t type) cell)) chosen))
                         l0 (lay-layer t nil)]
                     (if (= mine (drawn-in l0))
                       [l0]
                       (for [{:keys [cell]} chosen :when (mine cell)]
                         (or (some (fn [mp]
                                     (let [l (try (lay-layer t mp) (catch Throwable _ nil))]
                                       (when (and l (= #{cell} (drawn-in l))) l)))
                                   (namings cell))
                             ::none)))))
                 (distinct (map :type chosen))))]
    (if (some #{::none} ls) ::as-written ls)))

(defn- root-placed
  "For a composite split as the draft splits it, `split`, whose cells at
   `paths-by-type` (a map from layer type to the paths of the cells that
   chose it, cells of a facet over columns included) no layer reaches:
   the types whose one layer naming no column, written at the root, is
   drawn in exactly those cells (`layer-fits-cell?`, as `fit-layers`
   reads it), so `(-> arrangement pj/lay-point)` is how the step writes
   them."
  [split paths-by-type lay-layer]
  (let [m (or (:mapping split) {})
        entries (vec (leaf-entries (dissoc split :mapping) m {} []))]
    (set (for [[t paths] paths-by-type
               :let [l0 (lay-layer t nil)
                     fits (set (for [e entries
                                     :when (and (not (:plotje/empty-cell (:leaf e)))
                                                (layer-fits-cell? (cell-panel-mapping e (:data split)) l0))]
                                 (:path e)))]
               :when (= fits (set paths))]
           t))))

(declare write-choices*)

(defn- quietly
  "Call `f` with what it prints discarded, and with collections of its
   own for the warnings printed once per drawing: the step asks the
   draft's own choices (`elaborate-leaf`) what it would choose, and the
   draft then reads the layers the step writes and prints each message
   once. With the drawing's collections, a message the step met first
   would be recorded as printed and never shown."
  [f]
  (binding [*out* (java.io.StringWriter.)
            resolve/*type-warnings* (atom #{})
            *where-warnings* (atom #{})]
    (f)))

(defn write-choices
  "The step `pj/elaborate`: `pose` with what it leaves out for Plotje to
   choose written in, as the `pj/lay-*` functions write it, so the
   result draws the same plot and holds every layer it draws.

   - The default mapping of data of one to three columns, on each leaf
     where `infer-default-mapping` writes one: only the keys it adds.
   - A layer in every cell no layer reaches -- a leaf with a column on
     `:x` or `:y` that holds no layer and that no layer above it is
     drawn in -- of the type the draft chooses there, naming no column.
     In a composite, the layer is written at the root where one layer
     of that type naming no column is drawn in exactly the cells that
     chose the type, as `(-> arrangement pj/lay-point)` writes it, so a
     layer added later draws over it; otherwise on each such cell.
   - In a facet over columns, the cells no layer reaches choose a type
     each. Those cells take part in the placement at the root above;
     for a type not written there, the facet is given one layer per type
     they choose (`facet-cells-filled`).

   Which layers reach a cell is read as the draft reads it: each facet
   over columns split into its cells (`split-facets`), then the layers
   above fitted to them, so a layer at the root reaches a cell of a facet
   wherever it is drawn there.

   `lay-layer` is `(fn [layer-type mapping] layer)`, the layer the
   type's `pj/lay-*` function writes with that mapping. A pose that
   leaves nothing out comes back equal to itself; so does a pose with no
   data, which has no columns to choose a layer from. The draft's own
   choices stay for what the step leaves as written. It prints nothing
   (`quietly`): drawing the result prints what drawing the pose would."
  [pose lay-layer]
  (quietly #(write-choices* pose lay-layer)))

(defn- write-choices*
  [pose lay-layer]
  (let [q (with-default-mappings pose)
        ;; Which layers reach a cell is read as the draft reads it: each
        ;; facet over columns split into its cells, then the layers above
        ;; fitted to them.
        split (split-facets q)
        fitted (if (seq (:poses split)) (fit-layers split) split)
        split-paths (set (leaf-paths split))
        reached? (fn [path]
                   (boolean (or (not (contains? split-paths path))
                                (:plotje/empty-cell (get-in fitted (path-keys path)))
                                (seq (layers-along fitted path)))))
        actions (vec (for [path (leaf-paths q)
                           :let [[node ctx] (context-at q path)]
                           :when (not (:plotje/empty-cell node))]
                       (if (columns-facet? node)
                         (let [r (facet-cells-chosen node ctx path split reached?)]
                           (when (map? r) {:path path :facet r}))
                         (when (and (not (reached? path))
                                    (position-mapping-key (:mapping ctx)))
                           (when-let [t (chosen-layer-type (resolved-cell node ctx (:mapping ctx)))]
                             {:path path :type t})))))
        actions (filterv some? actions)
        ;; Each cell that chose a type, in the order of the cells: a cell
        ;; of the arrangement, or a cell of one of its facets.
        chosen (vec (mapcat (fn [{:keys [path type facet]}]
                              (if facet
                                (map #(select-keys % [:path :type]) (:chosen facet))
                                [{:path path :type type}]))
                            actions))
        at-root (if (and (seq (:poses q)) (seq chosen))
                  (root-placed split (update-vals (group-by :type chosen) #(mapv :path %)) lay-layer)
                  #{})
        root-types (filterv at-root (distinct (map :type chosen)))]
    (as-> q r
      (reduce (fn [r {:keys [path type facet]}]
                (cond
                  facet (let [ls (facet-cells-filled facet lay-layer at-root)]
                          (if (or (= ::as-written ls) (empty? ls))
                            r
                            (update-in r (conj (path-keys path) :layers) (fnil into []) ls)))
                  (at-root type) r
                  :else (assoc-in r (conj (path-keys path) :layers) [(lay-layer type nil)])))
              r
              actions)
      (if (seq root-types)
        (update r :layers (fnil into []) (mapv #(lay-layer % nil) root-types))
        r))))
