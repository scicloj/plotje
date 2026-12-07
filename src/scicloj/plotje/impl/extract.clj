(ns scicloj.plotje.impl.extract
  "Extract data-space geometry from resolved draft layers and stat results.
   Produces layer descriptor maps -- plain Clojure maps with mark type,
   style, and groups of data-space coordinates."
  (:require [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.pose :as pose]
            [scicloj.plotje.impl.resolve :as resolve]
            [scicloj.plotje.impl.scale :as scale]
            [clojure.string :as str]
            [tech.v3.datatype.functional :as dfn]
            [tablecloth.api :as tc]
            [tech.v3.datatype :as dtype]))

(defn smallest-drawn-fill
  "The smallest fill value the tiles of `stat` actually carry, or nil
   where it has none."
  [stat]
  (let [ts (:tiles stat)]
    (when (and (tc/dataset? ts) (pos? (tc/row-count ts)) (ts :fill))
      (dfn/reduce-min (ts :fill)))))

(defn fill-domain
  "The `[lo hi]` a fill scale is read against -- by the marks, in this
   namespace, and by the legend, in `plan/build-fill-legend`. One
   function because they are one question, and answering it twice let
   the bar describe a scale the tiles were not drawn through.

   A stat reports its range floored at zero: `[0 max-count]` for a
   two-dimensional bin, `[0 max-density]` for a density grid. That is
   what a linear count legend should span -- a count starts at none.

   A log scale has no reading for zero, and the floor is a convention
   rather than a value any tile carries: an empty bin is not drawn at
   all, so the smallest tile a count heatmap draws is one. So on a log
   scale the low end is read from the tiles instead. Read from the
   floor, the generator offered every decade from 1e-300 and the
   legend carried three hundred labels printed over each other.

   A `:domain` written on the scale still wins, through
   `scale/numeric-color-domain`, and is checked the same way."
  [stat spec scale-type]
  (let [[lo hi] (:fill-range stat)
        drawn (when (= :log scale-type) (smallest-drawn-fill stat))
        lo (if (and drawn (pos? (double drawn))) drawn lo)
        [d-lo d-hi] (or (scale/numeric-color-domain spec lo hi) [lo hi])]
    (when (and (= :log scale-type) d-lo (not (pos? (double d-lo))))
      (throw (ex-info (str "A log :fill scale has no reading for " (pr-str d-lo)
                           ", and this fill spans [" d-lo ", " d-hi "]. A count"
                           " or a density is measured from none, and none has"
                           " no place on a log scale. Use a linear :fill scale,"
                           " or give the scale a :domain starting above zero.")
                      {:aesthetic :fill :domain [d-lo d-hi] :scale-type scale-type})))
    [d-lo d-hi]))

;; ---- Color Resolution (data-space) ----

(defn resolve-color
  "Resolve a color value to [r g b a]. Handles column values, fixed colors, and defaults.

   A fixed color wins over a group's palette color. The two cannot
   conflict: `:color` is one key, so a literal there means there is no
   color column, and any group color present came from `:group` instead.
   Grouping by one column while drawing every group in one color is a
   common case: many pale lines behind a few named ones. It needs the
   fixed color to survive the grouping.

   Takes the resolved draft layer rather than its `:fixed-color`,
   because the layer answers a second question too: whether its color
   column is drawn as it stands. `resolve/resolve-aesthetics` decides
   that once for the column, so what arrives here is a group value that
   already *is* a color and needs no palette."
  [all-colors color-val draft-layer cfg]
  (let [fixed-color (:fixed-color draft-layer)]
    (cond
      ;; A drawn color arrives as whatever was written -- `"red"`,
      ;; `"#FF0000"` or `:steelblue` -- and only an RGBA vector is
      ;; already in the form the plan carries. The keyword case reaches
      ;; here now that the data decides which values name columns;
      ;; before, a keyword was a column reference and nothing else.
      fixed-color (if (vector? fixed-color) fixed-color (defaults/hex->rgba fixed-color))
      (and (:color-drawn? draft-layer) (some? color-val))
      (defaults/hex->rgba color-val)
      ;; A group value is a colour only where the layer names a colour
      ;; column. `:group` on its own splits the marks and the split
      ;; value rides in this slot -- it labels the group and keys the
      ;; dodge -- but it contributes no category to the palette and no
      ;; legend row, and sending it to the palette anyway drew every
      ;; group in the first colour.
      (and (some? color-val) (resolve/scaled-color-column? draft-layer))
      (defaults/color-for
       all-colors color-val
       (defaults/scale-setting
        :color :values (:color-scale draft-layer) cfg))
      :else (defaults/hex->rgba (:default-color cfg)))))

(defn fill-spec
  "The scale spec a mark drawn in a fill reads: the `:fill` spec over
   the `:color` one, key by key.

   A tile reads `:color` as a synonym for `:fill`, so a gradient, a
   domain or a midpoint written either way has to reach it, and a
   `:fill` spec naming only one of them leaves the rest to `:color`.
   A key neither spec names is answered by the plot options, through
   `fill-setting`."
  [draft-layer]
  (merge (:color-scale draft-layer) (:fill-scale draft-layer)))

(defn- fill-setting*
  "One walk of the places a fill setting can be written, answering
   `[value from-spec?]`.

   Scope decides first: a scale spec is written on a mapping, a layer
   or a pose, and a plot option is written outside all three, so both
   specs are read before either option. Within one scope `:fill` wins,
   being the aesthetic the mark draws. A spec wins by naming the key at
   all, as it does in `defaults/scale-setting`.

   The provenance comes out of the same walk as the value, so a legend
   asking where the setting came from gets the answer the marks were
   drawn from."
  [k draft-layer cfg]
  (let [spec (fill-spec draft-layer)]
    (if (= :spec (defaults/scale-setting-source spec k))
      [(get spec k) true]
      (let [v (defaults/scale-setting :fill k nil cfg)]
        [(if (some? v) v (defaults/scale-setting :color k nil cfg))
         false]))))

(defn fill-setting
  "A scale setting for a mark drawn in a fill: what a `:fill` scale spec
   says, and failing that a `:color` one, the `:fill` plot option, and
   the `:color` plot option, in that order."
  [k draft-layer cfg]
  (first (fill-setting* k draft-layer cfg)))

(defn fill-setting-from-spec?
  "True when `fill-setting` answers `k` from a scale spec rather than
   from a plot option. Render-time configuration is the outermost scope
   of a colour range, so it repaints a legend built from an option and
   leaves one built from a spec alone; this is how the legend knows
   which it has."
  [k draft-layer cfg]
  (second (fill-setting* k draft-layer cfg)))

(def dash-presets
  "Named stroke-dash presets, resolved to a `[dash gap]` pixel pattern.
   `:solid` means no dash (returns nil)."
  {:solid  nil
   :dashed [6 4]
   :dotted [1 3]})

(defn resolve-dash
  "Resolve a `:stroke-dash` value to a `[dash gap ...]` vector or nil.
   Accepts a named preset (`:solid`/`:dashed`/`:dotted`), a raw
   `[dash gap ...]` vector of positive numbers (passed through), or nil
   (no dash). Anything else reports an error: a column name such as
   `:g` was looked up among the presets, found nothing, and drew a
   solid line with no message, while an area's `:stroke` naming a
   column reports an error."
  [stroke-dash]
  (cond
    (nil? stroke-dash) nil
    (contains? dash-presets stroke-dash) (get dash-presets stroke-dash)
    (and (sequential? stroke-dash) (seq stroke-dash)
         (every? #(and (number? %) (pos? %)) stroke-dash)) (vec stroke-dash)
    :else (throw (ex-info (str ":stroke-dash is one dash pattern for the whole layer -- "
                               (str/join ", " (map pr-str (sort (keys dash-presets))))
                               ", or a vector of positive numbers such as [6 4] -- and "
                               (pr-str stroke-dash) " is not one. It does not read a column.")
                          {:stroke-dash stroke-dash
                           :accepted (vec (sort (keys dash-presets)))}))))

(defn- apply-shift
  "Apply a layer's `:dx`/`:dy` shift to its groups.
   The shift moves a mark by a constant amount in the axis's own
   units -- orthogonal to position adjustment (dodge/stack). Handles
   three group shapes:
     - polyline groups with :xs/:ys (and optional :ymins/:ymaxs)
     - line-segment groups with :x1/:y1/:x2/:y2 (from :lm regression)
     - segment groups with :x-ends/:y-ends beside :xs/:ys
     - any group with any subset of the above

   Previously, `:lm` and `:loess` listed the shift in their `:accepts`
   but the segment-style groups they produced were silently untouched
   because only :xs/:ys were updated.

   On a numeric or temporal axis this is a data-space shift, applied
   here, directly to the values. On a categorical axis the coordinates
   are still category labels at this stage -- a band is placed later,
   from the panel's domain order, once every layer's categories are
   known -- so a number cannot be added to them yet. Left on the layer
   as `:dx`/`:dy` instead, that shift is read once the render step
   resolves each label to its place among the categories
   (`render.panel/layer-ctx`), and added there in the same
   one-category-is-one-unit place `scale/forward` already reads for a
   bare number on x or y of a categorical axis."
  [layer {:keys [dx dy x-type y-type]}]
  (let [x-cat? (= x-type :categorical)
        y-cat? (= y-type :categorical)
        nx (when (and dx (not x-cat?)) (double dx))
        ny (when (and dy (not y-cat?)) (double dy))]
    (cond-> layer
      (and dx x-cat?) (assoc :dx (double dx))
      (and dy y-cat?) (assoc :dy (double dy))
      (or nx ny)
      (update :groups
              (fn [gs]
                (mapv (fn [g]
                        (cond-> g
                          (and nx (:xs g))    (update :xs dfn/+ nx)
                          ;; A segment moves whole: its ends with its starts.
                          (and nx (:x-ends g)) (update :x-ends dfn/+ nx)
                          (and ny (:y-ends g)) (update :y-ends dfn/+ ny)
                          (and ny (:ys g))    (update :ys dfn/+ ny)
                          (and ny (:ymins g)) (update :ymins dfn/+ ny)
                          (and ny (:ymaxs g)) (update :ymaxs dfn/+ ny)
                          (and nx (:x1 g))    (update :x1 + nx)
                          (and ny (:y1 g))    (update :y1 + ny)
                          (and nx (:x2 g))    (update :x2 + nx)
                          (and ny (:y2 g))    (update :y2 + ny)))
                      gs))))))

(defn- default-position
  "Default position for marks that normally dodge.
   When :color is the column the categorical axis draws, dodge is
   suppressed -- that band already contains exactly one color group, so
   dodging shrinks and offsets the mark unnecessarily. The categorical
   axis is :x for an upright mark and :y for one drawn horizontally, so
   a color column equal to either axis is the same case; comparing
   against :x alone left every horizontal bar, boxplot and violin
   narrowed to a share of its band."
  [draft-layer]
  (let [color (:color draft-layer)]
    (or (:position draft-layer)
        (if (and color (or (= color (:x draft-layer))
                           (= color (:y draft-layer))))
          :identity
          :dodge))))

(defn- check-stat
  "Assert that stat result contains expected key for the given mark.
   Raises a clear error instead of letting nil propagate to the renderer."
  [stat expected-key mark]
  (when-not (contains? stat expected-key)
    (throw (ex-info (str "Stat result for :" (name mark)
                         " mark must contain :" (name expected-key)
                         ", got keys: " (pr-str (keys stat)))
                    {:mark mark :expected expected-key :stat-keys (keys stat)}))))

(defn- color-extent
  "The lowest and highest value the color gradient is read against, as
   `[lo hi]`, or nil where the layer carries no numeric color.

   The plot's own extent where the plan carried one, so every panel and
   every layer of a plot is drawn against the same gradient and the bar
   beside them explains all of them. This layer's own values otherwise
   -- which is what every layer used to read, so in a facet each panel
   spanned the whole gradient whatever interval its values covered."
  [draft-layer stat]
  (or (:color-extent draft-layer)
      (let [bufs (keep :color-values (:points stat))]
        (when (seq bufs)
          (let [buf (dtype/concat-buffers bufs)]
            [(dfn/reduce-min buf) (dfn/reduce-max buf)])))))

(defn- per-row-colors
  "One color per row for a group whose color varies within it, or nil
   where the group draws one color throughout.

   A numeric color column is a gradient: each value is normalized against
   the extent the whole plot is read against and handed to the scale's
   gradient function. `:point` and `:interval-h` have read this buffer
   since the gradient existed; every other mark drew its group color and
   ignored it, so a bar with a numeric color column was one flat color
   per group while the legend showed a gradient.

   Written here once because the marks that draw one element per row all
   ask the same question, and answering it in each extractor is how the
   two paths that already existed came to disagree."
  [draft-layer color-values per-row? c-min c-max cfg]
  (when (and per-row? color-values)
    (cond
      ;; A column drawn as it stands already holds colors, one per row,
      ;; written as `"red"`, `"#FF0000"` or `:steelblue`. It is not read
      ;; through a scale and it does not group, so every row's own value
      ;; is what its mark is drawn in.
      (:color-drawn? draft-layer)
      (mapv defaults/hex->rgba color-values)

      (= :numerical (:color-type draft-layer))
      (let [spec (:color-scale draft-layer)
            scale-type (or (:type spec) :linear)
            midpoint (defaults/scale-setting :color :midpoint spec cfg)
            grad-fn (defaults/scale-gradient-fn :color spec cfg)]
        (mapv (fn [v]
                (grad-fn (defaults/normalize-continuous
                          scale-type v (or c-min 0) (or c-max 1) midpoint)))
              color-values)))))

(defn- extract-xy-groups
  "Extract groups from stat :points, resolving colors. Common to most mark types.
   Options:
     :with-range? -- include :ymins/:ymaxs (errorbar, pointrange)
     :with-labels? -- include :labels from :labels key (text, label marks)"
  [draft-layer stat all-colors cfg & {:keys [with-range? with-labels? per-row-color?]}]
  (let [;; Opt-in, because a `:colors` buffer on a group whose renderer
        ;; reads only `(:color group)` is worse than none: the mark draws
        ;; one color while `warn-monochrome-numeric-color!` reads the
        ;; buffer as evidence that it drew a gradient, and says nothing.
        ;; A mark passing this flag is a mark whose renderer reads the
        ;; buffer -- an area and a step draw one path from many rows and
        ;; do not.
        numeric-color? (= (:color-type draft-layer) :numerical)
        [lo hi] (when numeric-color? (color-extent draft-layer stat))
        [c-min c-max] (scale/numeric-color-domain (:color-scale draft-layer) lo hi)
        groups (vec
                (for [{:keys [color xs ys ymins ymaxs labels color-values]} (:points stat)]
                  (cond-> {:color (resolve-color all-colors color draft-layer cfg)
                           :xs xs :ys ys}
                    (some? color) (assoc :label (defaults/fmt-category-label color))
                    (per-row-colors draft-layer color-values per-row-color? c-min c-max cfg)
                    (assoc :colors (per-row-colors draft-layer color-values
                                                   per-row-color? c-min c-max cfg))
                    (and with-range? ymins) (assoc :ymins ymins)
                    (and with-range? ymaxs) (assoc :ymaxs ymaxs)
                    ;; Text drawn from a data column is the one label kind that
                    ;; reports a measured quantity, so it honors
                    ;; :thousands-separator; category names, legend entries and
                    ;; facet strips stay as they are.
                    (and with-labels? labels)
                    (assoc :labels (mapv #(defaults/fmt-value-label
                                           % (defaults/number-separators cfg))
                                         labels)))))]
    ;; Both bounds, not either: a mark drawn between two values needs
    ;; the pair. Asking only about `:ymins` let `{:y-min :lo}` alone
    ;; through, and the renderer died reaching for the upper bound --
    ;; `Cannot invoke "clojure.lang.IFn.invoke(Object)" because
    ;; "this.ymaxs" is null`, naming neither the option nor the mark.
    (when (and with-range? (seq groups)
               (or (not-any? :ymins groups) (not-any? :ymaxs groups)))
      (throw (ex-info (str "errorbar/pointrange requires :y-min and :y-max columns, and got "
                           (let [lo (some :ymins groups) hi (some :ymaxs groups)]
                             (cond (and lo (not hi)) ":y-min alone. "
                                   (and hi (not lo)) ":y-max alone. "
                                   :else "neither. "))
                           ;; The form is a whole call: a data or pose
                           ;; argument first, then this layer's columns.
                           "Name both in the layer's mapping: (pj/lay-"
                           (name (or (:layer-type draft-layer) :errorbar)) " data "
                           (pr-str (:x draft-layer)) " " (pr-str (:y draft-layer))
                           " {:y-min :lo-column :y-max :hi-column}).")
                      {:mark (:mark draft-layer)})))
    (when (and with-labels? (seq groups)
               (not-any? :labels groups))
      (let [given (:text draft-layer)]
        (throw (ex-info (str "text/label mark requires a :text column. "
                             (if (some? given)
                               ;; Reached with :text already written, which the
                               ;; old message told the reader to go and write.
                               ;; A column reference is a keyword or a string,
                               ;; so an integer column name -- what a dataset
                               ;; built without column names gets -- is read as
                               ;; neither a column nor a label.
                               (str (pr-str given) " was given for :text and named no column that "
                                    "could be read. A column reference is a keyword or a string; "
                                    "rename the column, or select it into one that is.")
                               (str "Name it in the layer's mapping: (pj/lay-"
                                    (name (or (:layer-type draft-layer) :text)) " data "
                                    (pr-str (:x draft-layer)) " " (pr-str (:y draft-layer))
                                    " {:text :label-column}).")))
                        {:mark (:mark draft-layer) :text given}))))
    groups))

;; ---- Geometry Extraction (stat -> layer descriptors) ----

(defn stamp-group-keys
  "Put each drawn group's `:group-key` on it, read from the stat
   points the groups were built from.

   A group's `:label` is the colour column's value, which is what a
   legend prints; where the grouping unites several columns the key
   that separated the rows is the whole tuple, and only the stat
   knows it. Stamped here rather than in each `extract-layer` method
   because there are several of those and they build their groups
   differently -- a key added to one of them and not the rest is how a
   dodge came to read the label in the first place.

   Stamped only where the collection and the stat points line up one
   for one, which is the case the groups were built from; a mark whose
   stat emits something else keeps what it had."
  [plan-layer stat]
  (let [points (:points stat)
        stamp (fn [coll]
                (if (and (seq points) (= (count coll) (count points)))
                  (mapv (fn [g p]
                          (if (contains? p :group-key)
                            (assoc g :group-key (:group-key p))
                            g))
                        coll points)
                  coll))]
    (cond-> plan-layer
      (seq (:groups plan-layer)) (update :groups stamp)
      (seq (:boxes plan-layer)) (update :boxes stamp)
      (seq (:violins plan-layer)) (update :violins stamp))))

(defmulti extract-layer
  "Extract data-space geometry from a resolved draft layer and its stat result.
   Returns a layer descriptor map."
  (fn [draft-layer stat all-colors cfg] (:mark draft-layer)))

;; ---- Doc methods (dispatching on [mark-key :doc]) ----

(defmethod extract-layer [:point :doc] [_ _ _ _] "Filled circle")
(defmethod extract-layer [:line :doc] [_ _ _ _] "Connected path")
(defmethod extract-layer [:step :doc] [_ _ _ _] "Horizontal-then-vertical path")
(defmethod extract-layer [:bar :doc] [_ _ _ _] "Vertical rectangles (binned)")
(defmethod extract-layer [:rect :doc] [_ _ _ _] "Positioned rectangles")
(defmethod extract-layer [:area :doc] [_ _ _ _] "Filled region under a curve")
(defmethod extract-layer [:tile :doc] [_ _ _ _] "Grid of colored cells")
(defmethod extract-layer [:contour :doc] [_ _ _ _] "Iso-value polylines")
(defmethod extract-layer [:boxplot :doc] [_ _ _ _] "Box-and-whisker")
(defmethod extract-layer [:violin :doc] [_ _ _ _] "Mirrored density shape")
(defmethod extract-layer [:ridgeline :doc] [_ _ _ _] "Stacked density curves")
(defmethod extract-layer [:pointrange :doc] [_ _ _ _] "Point with error bar")
(defmethod extract-layer [:errorbar :doc] [_ _ _ _] "Vertical error bar")
(defmethod extract-layer [:lollipop :doc] [_ _ _ _] "Stem with dot")
(defmethod extract-layer [:text :doc] [_ _ _ _] "Data-driven label, optionally on a background box")
(defmethod extract-layer [:rug :doc] [_ _ _ _] "Axis-margin tick marks")
(defmethod extract-layer [:interval-h :doc] [_ _ _ _] "Horizontal bars from x to x-end at categorical y")
(defmethod extract-layer [:segment :doc] [_ _ _ _] "Straight lines from (x, y) to (x-end, y-end)")
(defmethod extract-layer [:rule-h :doc] [_ _ _ _] "Horizontal reference line at a written y")
(defmethod extract-layer [:rule-v :doc] [_ _ _ _] "Vertical reference line at a written x")
(defmethod extract-layer [:band-h :doc] [_ _ _ _] "Horizontal shaded band between two written y values")
(defmethod extract-layer [:band-v :doc] [_ _ _ _] "Vertical shaded band between two written x values")
(def tooltip-drawing-marks
  "The marks that put hover text on the layer they extract: the methods
   below that carry the stat's `:tooltips` -- `:point` and `:interval-h`,
   which carry `:fixed-tooltip` as well, and `:segment`. Named here so a
   message can list them; whether a plot drew any tooltip is read from
   the plan rather than from this set, so an extension that attaches one
   is counted without being added here."
  [:interval-h :point :segment])

(defmethod extract-layer :point [draft-layer stat all-colors cfg]
  (let [numeric-color? (= (:color-type draft-layer) :numerical)
        [lo hi] (when numeric-color? (color-extent draft-layer stat))
        ;; A `:domain` on the scale spec replaces what the data covers.
        [c-min c-max] (scale/numeric-color-domain (:color-scale draft-layer) lo hi)]
    (-> {:mark :point
         :fixed-tooltip (:fixed-tooltip draft-layer)
         :size-scale (:size-scale draft-layer)
         :alpha-scale (:alpha-scale draft-layer)
         ;; A column told not to scale holds radii and opacities
         ;; already, so the renderer reads them straight rather than
         ;; normalizing them into its output range.
         :size-drawn? (:size-drawn? draft-layer)
         :alpha-drawn? (:alpha-drawn? draft-layer)
         :style (cond-> {:opacity (or (:fixed-alpha draft-layer) (:point-opacity cfg))
                         :radius (or (:fixed-size draft-layer) (:point-radius cfg))}
                  ;; One symbol for the whole layer, beside the fixed
                  ;; radius and opacity it sits with. A per-row `:shapes`
                  ;; buffer still wins where there is one.
                  (:fixed-shape draft-layer) (assoc :shape (:fixed-shape draft-layer))
                  (:jitter draft-layer) (assoc :jitter (:jitter stat))
                  (and (:point-stroke cfg)
                       (not= (:point-stroke cfg) "none"))
                  (assoc :stroke (:point-stroke cfg)
                         :stroke-width (or (:point-stroke-width cfg) 0)))
         :groups (vec
                  (for [{:keys [color xs ys sizes alphas shapes row-indices color-values
                                tooltips]} (:points stat)]
                    (cond-> {:color (resolve-color all-colors color draft-layer cfg)
                             :xs xs :ys ys}
                      (some? color) (assoc :label (defaults/fmt-category-label color))
                      (per-row-colors draft-layer color-values true c-min c-max cfg)
                      (assoc :colors (per-row-colors draft-layer color-values
                                                     true c-min c-max cfg))
                      sizes (assoc :sizes sizes)
                      alphas (assoc :alphas alphas)
                      shapes (assoc :shapes (vec shapes))
                      tooltips (assoc :tooltips tooltips)
                      row-indices (assoc :row-indices row-indices))))}
        (cond-> (:position draft-layer) (assoc :position (:position draft-layer)))
        (apply-shift draft-layer))))

(defmethod extract-layer :bar [draft-layer stat all-colors cfg]
  (check-stat stat :bins :bar)
  ;; Every group is counted on the same bin edges (`compute-stat :bin`),
  ;; so `:stack`, `:fill` and `:dodge` find the bars of one bin by its
  ;; edges (`position/stack-bin-layer`).
  (cond-> {:mark :bar
           :style {:opacity (or (:fixed-alpha draft-layer) (:bar-opacity cfg))}
           :groups (vec
                    (for [{:keys [color bin-maps] :as bd} (:bins stat)]
                      (cond-> {:color (resolve-color all-colors color draft-layer cfg)
                               :bars (vec (for [{:keys [min max count]} bin-maps]
                                            {:lo min :hi max :count count}))}
                        (some? color) (assoc :label (defaults/fmt-category-label color))
                        (contains? bd :group-key) (assoc :group-key (:group-key bd)))))}
    (:position draft-layer) (assoc :position (:position draft-layer))))

(defmethod extract-layer :line [draft-layer stat all-colors cfg]
  (-> (cond-> {:mark :line
               :style (cond-> {:stroke-width (or (:fixed-size draft-layer) (:line-width cfg))
                               :opacity (or (:fixed-alpha draft-layer) 1.0)}
                        (resolve-dash (:stroke-dash draft-layer))
                        (assoc :dash (resolve-dash (:stroke-dash draft-layer))))
               :groups (vec
                        (concat
                         ;; Regression lines
                         (when-let [lines (:lines stat)]
                           (for [{:keys [color x1 y1 x2 y2]} lines]
                             {:color (resolve-color all-colors color draft-layer cfg)
                              :label (defaults/fmt-category-label color)
                              :x1 x1 :y1 y1 :x2 x2 :y2 y2}))
                         ;; Polylines
                         (when-let [pts (:points stat)]
                           (for [{:keys [color xs ys]} pts]
                             {:color (resolve-color all-colors color draft-layer cfg)
                              :label (defaults/fmt-category-label color)
                              :xs xs :ys ys}))))}
        ;; Confidence ribbons from :lm {:confidence-band true}
        (:ribbons stat)
        (assoc :ribbons (vec
                         (for [{:keys [color xs ymins ymaxs]} (:ribbons stat)]
                           {:color (resolve-color all-colors color draft-layer cfg)
                            :xs xs :ymins ymins :ymaxs ymaxs})))
        (:position draft-layer)
        (assoc :position (:position draft-layer)))
      (apply-shift draft-layer)))

(defmethod extract-layer :step [draft-layer stat all-colors cfg]
  ;; `:position` is carried as `:area` carries it, so a stacked step
  ;; stacks. Without it the layer reached `apply-positions` with no
  ;; position, was grouped as `:identity`, and drew its raw values --
  ;; the chapter's Stacked Step example was three unstacked lines.
  (cond-> {:mark :step
           :style (cond-> {:stroke-width (or (:fixed-size draft-layer) (:line-width cfg))
                           :opacity (or (:fixed-alpha draft-layer) 1.0)}
                    (resolve-dash (:stroke-dash draft-layer))
                    (assoc :dash (resolve-dash (:stroke-dash draft-layer))))
           :groups (extract-xy-groups draft-layer stat all-colors cfg)}
    (:position draft-layer) (assoc :position (:position draft-layer))))

(defmethod extract-layer :rect [draft-layer stat all-colors cfg]
  (if (:bars stat)
    ;; Categorical bars (from :count stat) -- :count stat already validated
    {:mark :rect
     :style (cond-> {:opacity (or (:fixed-alpha draft-layer) (:bar-opacity cfg))}
              (:bar-width draft-layer) (assoc :bar-width (:bar-width draft-layer)))
     :position (default-position draft-layer)
     :categories (vec (:categories stat))
     :groups (vec
              (for [{:keys [color counts]} (:bars stat)]
                {:color (resolve-color all-colors color draft-layer cfg)
                 :label (defaults/fmt-category-label color)
                 :counts (vec counts)}))}
    ;; Value bars (from :identity stat) -- need a categorical axis for band
    ;; layout, on x (vertical bars) or y (horizontal bars). When the
    ;; categorical axis is y, the orientation is flipped (mirrors boxplot).
    (let [x-cat? (= (:x-type draft-layer) :categorical)
          y-cat? (= (:y-type draft-layer) :categorical)
          flipped? (and y-cat? (not x-cat?))]
      (if-not (or x-cat? y-cat?)
        ;; Numeric/temporal-position bars: neither axis is categorical, so each
        ;; bar sits at its x with a width from the stat (:bar-width). Emit the
        ;; histogram :bar mark -- it draws rectangles from explicit x-edges --
        ;; instead of the categorical band layout.
        (let [w (double (or (:bar-width stat) 1.0))
              half (/ w 2.0)]
          ;; A written `:position` stacks, fills or dodges the bars at
          ;; one place, as on a histogram (`position/stack-bin-layer`).
          (cond->
           {:mark :bar
            :style {:opacity (or (:fixed-alpha draft-layer) (:bar-opacity cfg))}
            :groups (vec
                     (let [numeric-color? (= (:color-type draft-layer) :numerical)
                           [lo hi] (when numeric-color? (color-extent draft-layer stat))
                           [c-min c-max] (scale/numeric-color-domain
                                          (:color-scale draft-layer) lo hi)]
                       (for [{:keys [color xs ys color-values]} (:points stat)]
                        ;; A bar at a numeric position stands for one row, so
                        ;; it can wear that row's color. The bin bars a
                        ;; histogram emits stand for many and carry none, and
                        ;; the renderer falls back to the group's color there.
                         (let [cs (per-row-colors draft-layer color-values
                                                  true c-min c-max cfg)]
                           {:color (resolve-color all-colors color draft-layer cfg)
                            :bars (vec (map-indexed
                                        (fn [i [x y]]
                                          (let [xd (double x)]
                                            (cond-> {:lo (- xd half) :hi (+ xd half) :count y}
                                              cs (assoc :color (nth cs i)))))
                                        (map vector xs ys)))}))))}
            (:position draft-layer) (assoc :position (:position draft-layer))))
        ;; Categorical value bars -- band layout, on x (vertical bars) or y
        ;; (horizontal bars). When the categorical axis is y, the orientation
        ;; is flipped (mirrors boxplot).
        (do
          ;; Horizontal value bars (categorical y) stack/fill along x, but the
          ;; stacking machinery accumulates on the y-axis. Until that is made
          ;; orientation-aware, route this case through coord :flip (which lays
          ;; the bars out vertically, then flips), where stacking works.
          (when (and flipped? (#{:stack :fill} (:position draft-layer)))
            (throw (ex-info (str "Stacked/filled horizontal value bars are not supported directly yet. "
                                 ;; A series on :x names the value column
                                 ;; its pivot invents, which a form
                                 ;; written here would print.
                                 (if-let [t (pose/pivoted-series-title
                                             (:x draft-layer)
                                             (get-in draft-layer [:__scale :x]))]
                                   (str "Write the layer with " (pr-str (:y draft-layer))
                                        " first and the series " t " second, which puts"
                                        " the category on :x, and add (pj/coord :flip).")
                                   (str "Put the category on :x and use (pj/coord :flip): "
                                        "(-> data (pj/lay-bar " (pr-str (:y draft-layer)) " " (pr-str (:x draft-layer))
                                        " {:position " (pr-str (:position draft-layer)) " ...}) (pj/coord :flip)).")))
                            {:mark :rect :position (:position draft-layer)
                             :x (:x draft-layer) :y (:y draft-layer)})))
          {:mark :rect
           ;; A bar in a category band takes its width as a fraction of
           ;; that band. The numeric-position branch above reads the same
           ;; option in data units, the only unit an axis with no band has.
           :style (cond-> {:opacity (or (:fixed-alpha draft-layer) (:bar-opacity cfg))}
                    (:bar-width draft-layer) (assoc :bar-width (:bar-width draft-layer)))
           :position (default-position draft-layer)
           :groups (vec
                    (let [numeric-color? (= (:color-type draft-layer) :numerical)
                          [lo hi] (when numeric-color? (color-extent draft-layer stat))
                          [c-min c-max] (scale/numeric-color-domain
                                         (:color-scale draft-layer) lo hi)]
                      (for [{:keys [color xs ys color-values]} (:points stat)]
                        (cond-> {:color (resolve-color all-colors color draft-layer cfg)
                                 :label (defaults/fmt-category-label color)
                                 ;; Canonical slots: category on :xs, numeric value on :ys.
                                 ;; The renderer bands :xs (on the auto-swapped band scale)
                                 ;; and measures :ys, so this draws correctly either way.
                                 :xs (if flipped? ys xs)
                                 :ys (if flipped? xs ys)}
                          (per-row-colors draft-layer color-values true c-min c-max cfg)
                          (assoc :colors (per-row-colors draft-layer color-values
                                                         true c-min c-max cfg))))))})))))

(def ^:private align-x-values
  "Horizontal anchor values: which part of the text lands on the data point."
  #{:left :center :right})

(def ^:private align-y-values
  "Vertical anchor values: which part of the text lands on the data point.
   Data-oriented -- :top means the top edge of the text sits at the point
   (text extends downward), :bottom the bottom edge (text extends upward)."
  #{:bottom :center :top})

(defn- resolve-align
  "Resolve and validate the text anchor for a :text/:label draft layer.
   Defaults :align-x to :left and :align-y to :center, preserving the
   placement text marks had before anchoring existed."
  [draft-layer]
  (let [ax (or (:align-x draft-layer) :left)
        ay (or (:align-y draft-layer) :center)]
    (when-not (align-x-values ax)
      (throw (ex-info (str ":align-x must be one of " (sort align-x-values)
                           ", got: " (pr-str ax))
                      {:align-x ax})))
    (when-not (align-y-values ay)
      (throw (ex-info (str ":align-y must be one of " (sort align-y-values)
                           ", got: " (pr-str ay))
                      {:align-y ay})))
    {:align-x ax :align-y ay}))

(def ^:private font-weight-values
  "Text weight values. Java2D distinguishes bold from not-bold and nothing
   finer, so the numeric CSS weights are not accepted."
  #{:normal :bold})

(def ^:private font-style-values
  "Text slant values. CSS :oblique is not accepted: SVG would slant it but
   java.awt.Font has no oblique style (only PLAIN, BOLD, ITALIC), so the
   PNG backend would draw it upright -- the same plot would differ by
   output format."
  #{:normal :italic})

(defn- resolve-font
  "Resolve and validate the weight and slant for a :text/:label draft layer.
   Both default to :normal, preserving the plain text drawn before font
   styling existed."
  [draft-layer]
  (let [w (or (:font-weight draft-layer) :normal)
        s (or (:font-style draft-layer) :normal)]
    (when-not (font-weight-values w)
      (throw (ex-info (str ":font-weight must be one of " (sort font-weight-values)
                           ", got: " (pr-str w))
                      {:font-weight w})))
    (when-not (font-style-values s)
      (throw (ex-info (str ":font-style must be one of " (sort font-style-values)
                           ", got: " (pr-str s))
                      {:font-style s})))
    {:font-weight w :font-style s}))

(def ^:private default-box
  "Properties of the background box behind text, as ggplot2's geom_label
   draws it: a rounded panel, radius in pixels."
  {:corner-radius 3.0})

(def ^:private box-properties
  "Box properties a `:box` map may set. Anything else is a typo -- silently
   ignoring it would draw the default box and give no hint why."
  #{:corner-radius})

(defn- resolve-box
  "Normalize the `:box` option to nil (no box) or a map of box properties.
   `true` takes the defaults, a map overrides them, and false or absent
   means no box -- which is what a bare `pj/lay-text` layer gets."
  [draft-layer]
  (let [b (:box draft-layer)]
    (cond
      (or (nil? b) (false? b)) nil
      (true? b) default-box
      (map? b)
      (let [unknown (remove box-properties (keys b))
            r (get b :corner-radius (:corner-radius default-box))]
        (when (seq unknown)
          (throw (ex-info (str ":box accepts only " (sort box-properties)
                               ", got: " (pr-str (vec unknown)))
                          {:unknown-box-properties (vec unknown)})))
        (when-not (and (number? r) (not (neg? (double r))))
          (throw (ex-info (str ":box :corner-radius must be a non-negative number, got: "
                               (pr-str r))
                          {:corner-radius r})))
        (assoc default-box :corner-radius (double r)))
      :else
      (throw (ex-info (str ":box must be true, false, or a map of box properties, got: "
                           (pr-str b))
                      {:box b})))))

(defmethod extract-layer :text [draft-layer stat all-colors cfg]
  (-> {:mark :text
       :style (cond-> (merge {:font-size (or (:font-size draft-layer) 10)
                              :box (resolve-box draft-layer)
                              :opacity (or (:fixed-alpha draft-layer) 1.0)}
                             (resolve-align draft-layer)
                             (resolve-font draft-layer))
                ;; Resolved by the stat (`stat/resolve-jitter`) as on a
                ;; point, so a label written with the point's `:jitter`
                ;; follows it (`render.mark/jitterer`).
                (:jitter draft-layer) (assoc :jitter (:jitter stat)))
       :groups (extract-xy-groups draft-layer stat all-colors cfg
                                  :with-labels? true :per-row-color? true)}
      ;; A written `:dodge` reaches the plan layer, as on the error bar:
      ;; dropped here, `{:position :dodge}` on a text layer of its own was
      ;; accepted and drew every label at the band centre. Only `:dodge`:
      ;; the renderer has no stacked layout for labels, and carrying
      ;; `:stack` drew some of them and failed on uneven groups.
      (cond-> (= :dodge (:position draft-layer)) (assoc :position :dodge))
      (apply-shift draft-layer)))

(defmethod extract-layer :area [draft-layer stat all-colors cfg]
  (let [stroke (:stroke draft-layer)
        dash (resolve-dash (:stroke-dash draft-layer))]
    (cond-> {:mark :area
             :style (cond-> {:opacity (or (:fixed-alpha draft-layer) 0.5)}
                      ;; Optional outline on the top curve (opt-in via :stroke).
                      stroke (assoc :stroke-color
                                    (cond
                                      (vector? stroke) stroke
                                      (defaults/names-a-color? stroke) (defaults/hex->rgba stroke)
                                      ;; A column name reached the renderer
                                      ;; and crashed there, naming nothing.
                                      :else (throw (ex-info (str "An area's :stroke is one written colour, such as \"black\" or \"#333333\", and "
                                                                 (pr-str stroke) " is not one. The outline is drawn in a single colour; it does not read a column.")
                                                            {:stroke stroke})))
                                    :stroke-width (or (:stroke-width draft-layer)
                                                      (:line-width cfg)))
                      dash (assoc :dash dash))
             :groups (extract-xy-groups draft-layer stat all-colors cfg)}
      (:position draft-layer) (assoc :position (:position draft-layer)))))

(defmethod extract-layer :errorbar [draft-layer stat all-colors cfg]
  (-> {:mark :errorbar
       :style {:stroke-width (or (:fixed-size draft-layer) 1.5)
               :cap-width (or (:cap-width draft-layer) 6)
               :opacity (or (:fixed-alpha draft-layer) 1.0)}
       :groups (extract-xy-groups draft-layer stat all-colors cfg
                                  :with-range? true :per-row-color? true)}
      (cond-> (:position draft-layer) (assoc :position (:position draft-layer)))
      (apply-shift draft-layer)))

(defmethod extract-layer :lollipop [draft-layer stat all-colors cfg]
  {:mark :lollipop
   :style {:radius (or (:fixed-size draft-layer) (:point-radius cfg))
           :stroke-width 1.5
           :opacity (or (:fixed-alpha draft-layer) 1.0)}
   :position (default-position draft-layer)
   :groups (extract-xy-groups draft-layer stat all-colors cfg :per-row-color? true)})

(defmethod extract-layer :boxplot [draft-layer stat all-colors cfg]
  (check-stat stat :boxes :boxplot)
  (let [color-cats (:color-categories stat)]
    {:mark :boxplot
     :style {:box-width (or (:box-width draft-layer) 0.6)
             :stroke-width (or (:fixed-size draft-layer) 1.5)
             :opacity (or (:fixed-alpha draft-layer) 1.0)}
     :position (default-position draft-layer)
     :color-categories color-cats
     :boxes (vec
             (for [b (:boxes stat)]
               (cond-> {:category (:category b)
                        :color (resolve-color all-colors (:color b) draft-layer cfg)
                        :median (:median b) :q1 (:q1 b) :q3 (:q3 b)
                        :whisker-lo (:whisker-lo b) :whisker-hi (:whisker-hi b)}
                 (:color b) (assoc :color-category (:color b))
                 (seq (:outliers b)) (assoc :outliers (:outliers b)))))}))

(defmethod extract-layer :violin [draft-layer stat all-colors cfg]
  (check-stat stat :violins :violin)
  (let [color-cats (:color-categories stat)]
    {:mark :violin
     :style {:opacity (or (:fixed-alpha draft-layer) 0.7)
             :stroke-width (or (:fixed-size draft-layer) 1.0)}
     :position (default-position draft-layer)
     :color-categories color-cats
     :violins (vec
               (for [v (:violins stat)]
                 (cond-> {:category (:category v)
                          :color (resolve-color all-colors (:color v) draft-layer cfg)
                          :ys (:ys v)
                          :densities (:densities v)}
                   (:color v) (assoc :color-category (:color v)))))}))

(defmethod extract-layer :tile [draft-layer stat all-colors cfg]
  (let [;; Accept :color as a synonym for :fill on tiles -- users coming
        ;; from the other marks reach for :color by default. If both are
        ;; set, :fill wins (explicit).
        ;; A categorical :color is not a synonym: it colours each cell
        ;; from its group's palette entry, below.
        fill-col (or (:fill draft-layer)
                     (when (let [c (:color draft-layer)]
                             (and c (or (keyword? c) (string? c))
                                  (= :numerical (:color-type draft-layer))))
                       (:color draft-layer)))
        category-colors (when (and (not fill-col)
                                   (= :categorical (:color-type draft-layer)))
                          (vec (mapcat (fn [g]
                                         (repeat (count (:xs g))
                                                 (resolve-color all-colors (:color g)
                                                                draft-layer cfg)))
                                       (:points stat))))
        grad-fn (defaults/resolve-gradient-fn (fill-setting :range draft-layer cfg))
        midpoint (fill-setting :midpoint draft-layer cfg)
        ;; The :fill spec over the :color one, key by key, since a tile
        ;; reads :color as a synonym for :fill.
        spec (fill-spec draft-layer)
        fill-scale-type (or (:type spec) :linear)
        ;; Two paths: bin2d/kde2d stat produces :tiles as a dataset;
        ;; identity stat with :fill uses point groups
        tiles (if (and (:tiles stat)
                       (or (and (tc/dataset? (:tiles stat)) (pos? (tc/row-count (:tiles stat))))
                           (and (not (tc/dataset? (:tiles stat))) (seq (:tiles stat)))))
                ;; bin2d/kde2d path -- :tiles is a dataset with :x-lo :x-hi :y-lo :y-hi :fill
                (let [tile-ds (:tiles stat)
                      [f-lo f-hi] (fill-domain stat spec fill-scale-type)
                      ;; Derive :color column from :fill using gradient function
                      with-color (tc/add-column tile-ds :color
                                                (fn [ds]
                                                  (mapv (fn [f]
                                                          (grad-fn (defaults/normalize-continuous
                                                                    fill-scale-type
                                                                    f f-lo f-hi midpoint)))
                                                        (ds :fill))))]
                  (vec (tc/rows (tc/select-columns with-color
                                                   [:x-lo :x-hi :y-lo :y-hi :color])
                                :as-maps)))
                ;; identity path -- derive tile bounds from point coordinates
                (let [data (:data draft-layer)
                      ;; Read through each group's places in the data, so
                      ;; the values come in the order the bounds below do --
                      ;; group by group, without the rows the stat dropped.
                      ;; Not its row indices: those number the rows of the
                      ;; pose's dataset, before a facet split them.
                      fill-vals (when fill-col
                                  (dtype/indexed-buffer
                                   (vec (mapcat :data-positions (:points stat)))
                                   (data fill-col)))
                      [f-lo f-hi] (scale/numeric-color-domain
                                   spec
                                   (when (seq fill-vals) (dfn/reduce-min fill-vals))
                                   (when (seq fill-vals) (dfn/reduce-max fill-vals)))
                      all-x-vals (vec (mapcat :xs (:points stat)))
                      all-y-vals (vec (mapcat :ys (:points stat)))
                      x-cat? (= (:x-type draft-layer) :categorical)
                      y-cat? (= (:y-type draft-layer) :categorical)
                      pt-ds (tc/dataset {:x all-x-vals :y all-y-vals})
                      ;; On a numeric axis a tile spans half the smallest
                      ;; step either side of its value -- the half-step
                      ;; the stat widened the domain by, read from it so
                      ;; the tiles and the axis agree. On a categorical
                      ;; axis the value is a category, which has no number
                      ;; until the panel's scale places it, so the tile
                      ;; keeps the category and `render.mark` spans it
                      ;; there, from half a place below to half above.
                      with-bounds (cond-> pt-ds
                                    (not x-cat?)
                                    (as-> ds (let [[lo hi] (scale/tile-edges
                                                            (ds :x)
                                                            (or (:tile-half-x stat) {:half 0.5}))]
                                               (-> ds
                                                   (tc/add-column :x-lo lo)
                                                   (tc/add-column :x-hi hi))))
                                    (not y-cat?)
                                    (as-> ds (let [[lo hi] (scale/tile-edges
                                                            (ds :y)
                                                            (or (:tile-half-y stat) {:half 0.5}))]
                                               (-> ds
                                                   (tc/add-column :y-lo lo)
                                                   (tc/add-column :y-hi hi)))))
                      ;; Derive color column
                      with-color (tc/add-column with-bounds :color
                                                (fn [ds]
                                                  (cond
                                                    category-colors
                                                    category-colors

                                                    fill-vals
                                                    (mapv (fn [f]
                                                            (grad-fn (defaults/normalize-continuous
                                                                      fill-scale-type
                                                                      f (or f-lo 0) (or f-hi 1) midpoint)))
                                                          fill-vals)

                                                    :else
                                                    (vec (repeat (tc/row-count ds)
                                                                 (grad-fn 0.5))))))]
                  (vec (tc/rows (tc/select-columns with-color
                                                   (concat (if x-cat? [:x] [:x-lo :x-hi])
                                                           (if y-cat? [:y] [:y-lo :y-hi])
                                                           [:color]))
                                :as-maps))))]
    {:mark :tile
     :style {:opacity (or (:fixed-alpha draft-layer) 1.0)}
     :fill-scale (:fill-scale draft-layer)
     :color-scale (:color-scale draft-layer)
     :tiles tiles}))

(defn- marching-squares-segments
  "Apply marching squares to a density grid for a given threshold.
   Returns a sequence of line segments [[x1 y1] [x2 y2]] in data coordinates.
   Grid is nxn with densities[i*n+j] at cell (i,j)."
  [^doubles densities n-grid threshold x-lo y-lo x-step y-step]
  (let [grid-val (fn [i j]
                   (if (and (< i n-grid) (< j n-grid) (>= i 0) (>= j 0))
                     (aget densities (+ (* i n-grid) j))
                     0.0))
        interp (fn [v1 v2 p1 p2]
                 ;; Linear interpolation between two points based on
                 ;; threshold, on an edge where the density rises or falls.
                 ;; Where v1 and v2 are nearly equal the crossing is taken
                 ;; at the midpoint, and t is clamped to [0,1].
                 (let [dv (- v2 v1)
                       t (if (< (Math/abs (double dv)) 1e-15)
                           0.5
                           (/ (- threshold v1) dv))
                       t (max 0.0 (min 1.0 t))]
                   (+ p1 (* t (- p2 p1)))))]
    (loop [i 0 segments (transient [])]
      (if (>= i (dec n-grid))
        (persistent! segments)
        (let [segs (loop [j 0 segs segments]
                     (if (>= j (dec n-grid))
                       segs
                       ;; Four corners of the cell: TL(i,j) TR(i+1,j) BR(i+1,j+1) BL(i,j+1)
                       (let [tl (grid-val i j)
                             tr (grid-val (inc i) j)
                             br (grid-val (inc i) (inc j))
                             bl (grid-val i (inc j))
                             ;; Corner coordinates in data space (cell center positions)
                             x0 (+ x-lo (* (+ i 0.5) x-step))
                             x1 (+ x-lo (* (+ i 1.5) x-step))
                             y0 (+ y-lo (* (+ j 0.5) y-step))
                             y1 (+ y-lo (* (+ j 1.5) y-step))
                             ;; Cell index (4 bits: TL TR BR BL)
                             idx (bit-or (if (>= tl threshold) 8 0)
                                         (if (>= tr threshold) 4 0)
                                         (if (>= br threshold) 2 0)
                                         (if (>= bl threshold) 1 0))
                             ;; Edge midpoints with interpolation
                             top [(interp tl tr x0 x1) y0]
                             right [x1 (interp tr br y0 y1)]
                             bottom [(interp bl br x0 x1) y1]
                             left [x0 (interp tl bl y0 y1)]]
                         (recur (inc j)
                                (case (int idx)
                                  (0 15) segs
                                  (1 14) (conj! segs [left bottom])
                                  (2 13) (conj! segs [bottom right])
                                  (3 12) (conj! segs [left right])
                                  (4 11) (conj! segs [top right])
                                  ;; Cases 5 and 10 are saddle points -- the
                                  ;; level curve has two valid topologies.
                                  ;; Pick by comparing the cell-center value
                                  ;; (average of the 4 corners) to the
                                  ;; threshold: if the center is above, the
                                  ;; two "above" corners connect through the
                                  ;; center and the curve encloses each
                                  ;; "below" corner separately. Otherwise the
                                  ;; roles flip.
                                  5 (let [avg (/ (+ tl tr br bl) 4.0)]
                                      (if (>= avg threshold)
                                        ;; Center above: curves isolate TL and BR (below corners)
                                        (-> segs (conj! [left top]) (conj! [bottom right]))
                                        ;; Center below: curves isolate TR and BL (above corners)
                                        (-> segs (conj! [top right]) (conj! [left bottom]))))
                                  (6 9) (conj! segs [top bottom])
                                  (7 8) (conj! segs [left top])
                                  10 (let [avg (/ (+ tl tr br bl) 4.0)]
                                       (if (>= avg threshold)
                                         ;; Center above: curves isolate TR and BL (below corners)
                                         (-> segs (conj! [top right]) (conj! [left bottom]))
                                         ;; Center below: curves isolate TL and BR (above corners)
                                         (-> segs (conj! [left top]) (conj! [bottom right]))))
                                  segs)))))]
          (recur (inc i) segs))))))

(defn- join-segments
  "Join line segments into polylines by connecting shared endpoints.
   Segments are [[x1 y1] [x2 y2]] pairs. Uses tolerance-based matching
   for floating-point coordinates. Returns a sequence of polylines,
   each a vector of [x y] points."
  [segments]
  (if (empty? segments)
    []
    (let [;; Round coords to 6 decimal places for matching
          round6 (fn [v] (/ (Math/round (* v 1e6)) 1e6))
          snap (fn [[x y]] [(round6 x) (round6 y)])
          ;; Build adjacency: endpoint -> list of (other-endpoint, segment-index)
          adj (reduce
               (fn [m [idx [p1 p2]]]
                 (let [k1 (snap p1) k2 (snap p2)]
                   (-> m
                       (update k1 (fnil conj []) {:other p2 :other-key k2 :idx idx})
                       (update k2 (fnil conj []) {:other p1 :other-key k1 :idx idx}))))
               {}
               (map-indexed vector segments))
          ;; Walk chains greedily
          used (boolean-array (count segments))]
      (loop [remaining (range (count segments))
             polylines []]
        (let [start-idx (first (drop-while #(aget used %) remaining))]
          (if (nil? start-idx)
            polylines
            (do
              (aset used start-idx true)
              (let [[p1 p2] (nth segments start-idx)
                    ;; Walk forward from p2
                    forward
                    (loop [chain [p2]
                           cur-key (snap p2)]
                      (let [neighbors (get adj cur-key [])
                            next-seg (first (filter #(not (aget used (:idx %))) neighbors))]
                        (if next-seg
                          (do
                            (aset used (:idx next-seg) true)
                            (recur (conj chain (:other next-seg))
                                   (:other-key next-seg)))
                          chain)))
                    ;; Walk backward from p1
                    backward
                    (loop [chain []
                           cur-key (snap p1)]
                      (let [neighbors (get adj cur-key [])
                            next-seg (first (filter #(not (aget used (:idx %))) neighbors))]
                        (if next-seg
                          (do
                            (aset used (:idx next-seg) true)
                            (recur (conj chain (:other next-seg))
                                   (:other-key next-seg)))
                          chain)))
                    polyline (vec (concat (rseq backward) [p1] forward))]
                (recur remaining (conj polylines polyline))))))))))

(defmethod extract-layer :contour [draft-layer stat all-colors cfg]
  (let [{:keys [grid fill-range]} stat]
    (if (nil? grid)
      {:mark :contour :levels [] :style {:stroke-width 1.5 :opacity 0.8}}
      (let [{:keys [densities n-grid x-lo x-hi y-lo y-hi x-step y-step max-d log-x? log-y?]} grid
            ;; A grid on a log axis is in base-10 logarithms
            ;; (`stat/compute-stat :density-2d`); the contour points and
            ;; the domains are read back as data values.
            back-x (if log-x? #(Math/pow 10.0 (double %)) identity)
            back-y (if log-y? #(Math/pow 10.0 (double %)) identity)
            n-levels (or (:levels draft-layer) 5)
            max-d (if (and max-d (Double/isFinite max-d) (pos? max-d)) max-d 1.0)
            ;; Threshold levels evenly spaced from 5% to 95% of max density.
            ;; ggplot2 uses a similar approach via pretty() over the density
            ;; range. Starting at 5% (not 0%) avoids noise contours at the
            ;; very edge of the density falloff.
            thresholds (vec (for [i (range n-levels)]
                              (let [frac (+ 0.05 (* 0.9 (/ (double i) (max 1 (dec n-levels)))))]
                                (* max-d frac))))
            ;; A level's colour is read as the legend reads it
            ;; (`plan/build-fill-fallback-legend`): the :color spec's
            ;; range, midpoint and type, over the domain `fill-domain`
            ;; answers. Read from the threshold's share of the densest
            ;; cell instead, the lines ignored a midpoint, a domain and
            ;; a log type that moved the legend bar.
            spec (:color-scale draft-layer)
            scale-type (or (:type spec) :linear)
            [f-lo f-hi] (fill-domain stat spec scale-type)
            midpoint (defaults/scale-setting :color :midpoint spec cfg)
            grad-fn (defaults/resolve-gradient-fn
                     (defaults/scale-setting :color :range spec cfg))
            levels (vec (for [threshold thresholds
                              :let [t (/ threshold max-d)
                                    segments (marching-squares-segments
                                              densities n-grid threshold
                                              x-lo y-lo x-step y-step)
                                    polylines (cond->> (join-segments segments)
                                                (or log-x? log-y?)
                                                (mapv (fn [pl] (mapv (fn [[px py]] [(back-x px) (back-y py)]) pl))))]
                              :when (seq polylines)]
                          {:threshold threshold
                           :t t
                           :color (grad-fn (defaults/normalize-continuous
                                            scale-type threshold f-lo f-hi midpoint))
                           :polylines (vec polylines)}))]
        {:mark :contour
         :levels levels
         :style {:stroke-width (or (:fixed-size draft-layer) 1.5)
                 :opacity (or (:fixed-alpha draft-layer) 0.8)}
         :x-domain [(back-x x-lo) (back-x x-hi)]
         :y-domain [(back-y y-lo) (back-y y-hi)]}))))

(defmethod extract-layer :ridgeline [draft-layer stat all-colors cfg]
  (check-stat stat :violins :ridgeline)
  (let [violins (:violins stat)
        categories (:categories stat)]
    {:mark :ridgeline
     :style {:opacity (or (:fixed-alpha draft-layer) 0.7)}
     :ridges (vec (for [v violins]
                    (cond-> {:category (:category v)
                             :color (resolve-color all-colors (:color v) draft-layer cfg)
                             :ys (:ys v)
                             :densities (:densities v)}
                      (:color v) (assoc :color-category (:color v)))))
     :categories (vec categories)}))

(defmethod extract-layer :rug [draft-layer stat all-colors cfg]
  {:mark :rug
   :style {:length (or (:length draft-layer) 6)
           :stroke-width (or (:fixed-size draft-layer) 1.0)
           :opacity (or (:fixed-alpha draft-layer) 0.5)}
   :side (or (:side draft-layer) :x)
   :groups (extract-xy-groups draft-layer stat all-colors cfg :per-row-color? true)})

(defmethod extract-layer :pointrange [draft-layer stat all-colors cfg]
  ;; The renderer dodges a point-range on a band; the written `:position`
  ;; has to reach it, as on the error bar. Without it
  ;; `(pj/lay-summary d :g :v {:color :k :position :dodge})` drew every
  ;; group at the band centre with no message.
  (cond-> {:mark :pointrange
           :style {:radius (or (:fixed-size draft-layer) 3.5)
                   :stroke-width 1.5
                   :opacity (or (:fixed-alpha draft-layer) 1.0)}
           :groups (extract-xy-groups draft-layer stat all-colors cfg
                                      :with-range? true :per-row-color? true)}
    ;; Only `:dodge`, as on the text mark: a stacked point would move
    ;; away from its range, which is not stacked.
    (= :dodge (:position draft-layer)) (assoc :position :dodge)))

(defmethod extract-layer :interval-h [draft-layer stat all-colors cfg]
  (let [numeric-color? (= (:color-type draft-layer) :numerical)
        [lo hi] (when numeric-color? (color-extent draft-layer stat))
        [c-min c-max] (scale/numeric-color-domain (:color-scale draft-layer) lo hi)
        groups (vec
                (for [{:keys [color xs ys x-ends color-values row-indices tooltips]} (:points stat)]
                  (cond-> {:color (resolve-color all-colors color draft-layer cfg)
                           :xs xs :ys ys :x-ends x-ends}
                    tooltips (assoc :tooltips tooltips)
                    row-indices (assoc :row-indices row-indices)
                    (some? color) (assoc :label (defaults/fmt-category-label color))
                    (per-row-colors draft-layer color-values true c-min c-max cfg)
                    (assoc :colors (per-row-colors draft-layer color-values
                                                   true c-min c-max cfg)))))]
    (when (and (seq groups) (not-any? :x-ends groups))
      (throw (ex-info (str "lay-interval-h requires an :x-end column. "
                           "Name it in the layer's mapping: "
                           "(pj/lay-interval-h data :start :task {:x-end :end}).")
                      {:mark :interval-h})))
    {:mark :interval-h
     :fixed-tooltip (:fixed-tooltip draft-layer)
     :style {:opacity (or (:fixed-alpha draft-layer) 0.85)
             :interval-thickness (or (:interval-thickness draft-layer) 0.7)}
     :x-temporal? (boolean (:x-temporal? draft-layer))
     :groups groups}))

(defn- segment-arrow
  "The ends of a segment that carry an arrow head, as a set drawn from
   `#{:start :end}`, from the layer's `:arrow` option."
  [arrow]
  (case arrow
    (nil false) #{}
    (true :end) #{:end}
    :start #{:start}
    :both #{:start :end}
    (throw (ex-info (str "lay-segment :arrow " (pr-str arrow) " is not one of"
                         " :end, :start, :both, true or false. It says which"
                         " ends of a segment carry an arrow head.")
                    {:mark :segment :arrow arrow}))))

(defmethod extract-layer :segment [draft-layer stat all-colors cfg]
  (when (and (nil? (:x-end draft-layer)) (nil? (:y-end draft-layer)))
    (println (str "Warning: lay-segment was given neither :x-end nor :y-end,"
                  " so each segment ends where it starts and nothing is drawn."
                  " Write :x-end, :y-end or both, as a column or a value.")))
  (let [numeric-color? (= (:color-type draft-layer) :numerical)
        [lo hi] (when numeric-color? (color-extent draft-layer stat))
        [c-min c-max] (scale/numeric-color-domain (:color-scale draft-layer) lo hi)
        dash (resolve-dash (:stroke-dash draft-layer))
        groups (vec
                (for [{:keys [color xs ys x-ends y-ends color-values row-indices tooltips]} (:points stat)
                      :let [colors (per-row-colors draft-layer color-values
                                                   true c-min c-max cfg)]]
                  ;; An end left out is the start's own value, so a
                  ;; segment given only `:y-end` is vertical and one
                  ;; given only `:x-end` is horizontal.
                  (cond-> {:color (resolve-color all-colors color draft-layer cfg)
                           :xs xs :ys ys
                           :x-ends (or x-ends xs)
                           :y-ends (or y-ends ys)}
                    tooltips (assoc :tooltips tooltips)
                    row-indices (assoc :row-indices row-indices)
                    (some? color) (assoc :label (defaults/fmt-category-label color))
                    colors (assoc :colors colors))))]
    (-> {:mark :segment
         ;; Thinner than a line by default: a stem plot draws one segment
         ;; per row, often a hundred or more side by side.
         :style (cond-> {:stroke-width (or (:fixed-size draft-layer) 1.0)
                         :opacity (or (:fixed-alpha draft-layer) 1.0)
                         :arrow (segment-arrow (:arrow draft-layer))}
                  dash (assoc :dash dash))
         :groups groups}
        (apply-shift draft-layer))))

;; ---- Rules and bands ----
;;
;; The four marks whose geometry is written on the layer rather than
;; read from its rows. `stat/written-extent` has already given the panel
;; the extent they cover; here the written values go onto the plan layer
;; for the renderer to draw, beside a resolved color -- the way
;; `:boxplot` carries its `:boxes` and `:tile` carries its `:tiles`.

(defn- written-color
  "The color a rule or a band draws in: what the layer's `:color` names,
   and `fallback` where it names no color.

   These marks draw one line or one box and have no rows, so `:color` is
   read as the color it names whether or not the data carries a column
   of that name -- the shorthand's usual tie-breaker has nothing to
   break here. A column mapped to `:color` says how to tell rows apart,
   and so says nothing about a rule."
  [draft-layer fallback]
  (let [c (or (:fixed-color draft-layer) (:color draft-layer))]
    (if (defaults/names-a-color? c)
      (defaults/hex->rgba c)
      fallback)))

(defn- rule-style
  "A rule's stroke: the layer's `:size` as the width and its `:alpha` as
   the opacity, each falling back to what a reference line has always
   been drawn with, plus a dash pattern where one was named."
  [draft-layer]
  (let [dash (resolve-dash (:stroke-dash draft-layer))]
    (cond-> {:stroke-width (or (:fixed-size draft-layer) 1.5)
             :opacity (or (:fixed-alpha draft-layer) 1.0)}
      dash (assoc :dash dash))))

(defn- band-style
  "A band's fill opacity: the layer's `:alpha`, and the `:band-opacity`
   configuration default otherwise."
  [draft-layer cfg]
  {:opacity (or (:fixed-alpha draft-layer) (:band-opacity cfg))})

(defmethod extract-layer :rule-h [draft-layer _stat _all-colors cfg]
  {:mark :rule-h
   :style (rule-style draft-layer)
   :color (written-color draft-layer (defaults/hex->rgba (:rule-color cfg)))
   :y-intercept (:y-intercept draft-layer)})

(defmethod extract-layer :rule-v [draft-layer _stat _all-colors cfg]
  {:mark :rule-v
   :style (rule-style draft-layer)
   :color (written-color draft-layer (defaults/hex->rgba (:rule-color cfg)))
   :x-intercept (:x-intercept draft-layer)})

(defmethod extract-layer :band-h [draft-layer _stat _all-colors cfg]
  {:mark :band-h
   :style (band-style draft-layer cfg)
   ;; `:band-color`, mid grey by default -- the `:rule-color` default
   ;; belongs to the lines.
   :color (written-color draft-layer (defaults/hex->rgba (:band-color cfg)))
   :y-min (:y-min draft-layer)
   :y-max (:y-max draft-layer)})

(defmethod extract-layer :band-v [draft-layer _stat _all-colors cfg]
  {:mark :band-v
   :style (band-style draft-layer cfg)
   ;; `:band-color`, mid grey by default -- the `:rule-color` default
   ;; belongs to the lines.
   :color (written-color draft-layer (defaults/hex->rgba (:band-color cfg)))
   :x-min (:x-min draft-layer)
   :x-max (:x-max draft-layer)})

(defmethod extract-layer :default [draft-layer _stat _all-colors _cfg]
  (let [mark (:mark draft-layer)
        registered (sort (filter keyword?
                                 (remove #(or (vector? %) (= :default %))
                                         (keys (methods extract-layer)))))]
    (throw (ex-info (str "Unknown mark: " (pr-str mark)
                         ". Supported marks: " (vec registered))
                    {:mark mark :supported (vec registered)}))))
