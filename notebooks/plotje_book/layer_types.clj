;; # Layer Types

;; A **layer type** is the bundle that determines how data becomes a
;; visual element. It combines three concepts:
;;
;; - **mark** -- what shape to show (points, bars, lines, ...)
;; - **stat** -- what computation to apply first (pass through, bin, count, regress, ...)
;; - **position** -- how overlapping groups share space (identity, dodge, stack, fill)
;;
;; Layer functions (`pj/lay-point`, `pj/lay-histogram`, `pj/lay-bar`,
;; `(pj/lay-smooth {:stat :linear-model})`, and the others) each add a layer
;; with the corresponding layer type. When no layer is added,
;; Plotje infers a layer type from the Plotje column types.
;;
;; All built-in layer types are registered in a data registry. The
;; tables below are generated from that registry -- they stay in
;; sync with the code.
;;
;; On a first read through the book you can skim or skip this chapter,
;; and return when you need to look up what a layer type draws and computes.

(ns plotje-book.layer-types
  (:require
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]
   ;; Layer-type registry -- for inspecting layer-type data
   [scicloj.plotje.layer-type :as layer-type]
   ;; String utilities
   [clojure.string :as str]))

;; ## Reading the Registry
;;
;; The tables below are generated directly from the layer-type
;; registry, so they track whatever is currently registered. Two
;; small helpers query the registry: `used-by` returns the
;; comma-separated list of layer types whose given field equals a
;; value, and `distinct-in-order` returns each distinct field value
;; in the order layer types were registered. Both are used to
;; populate the Mark, Stat, and Position tables further down.

(defn used-by
  "Sorted comma-separated layer-type names whose `field` equals `value`."
  [field value]
  (->> (layer-type/registered)
       (filter (fn [[_ m]] (= value (or (get m field) :identity))))
       (map (comp name key))
       sort
       (str/join ", ")))

(defn distinct-in-order
  "Distinct values of `field` across layer types, in first-seen order."
  [field]
  (let [seen (volatile! #{})]
    (reduce (fn [acc k]
              (let [v (get (layer-type/lookup k) field)]
                (if (@seen v) acc
                    (do (vswap! seen conj v) (conj acc v)))))
            [] layer-type/layer-type-order)))

;; ## Layer Types
;;
;; Each row is a registered layer type showing its mark, stat, position,
;; and the layer settings it presets. Two layer types can share a mark and
;; differ only in the stat or the presets: `:histogram` is the
;; `:bar` mark with a binning stat, and `:label` is the `:text` mark with
;; a background box preset. `:bar` registers no stat of its own: the
;; columns it is given decide it. A bar drawn from one column counts the
;; categories, which is the `:count` stat, and a bar given a second column
;; takes its heights as they stand, which is `:identity`.

(kind/table
 {:column-names ["Layer type" "Mark" "Stat" "Position" "Columns" "Presets"]
  :row-maps
  (for [k layer-type/layer-type-order
        :let [m (layer-type/lookup k)]]
    {"Layer type" (kind/code (pr-str k))
     "Mark" (kind/code (pr-str (:mark m)))
     "Stat" (if-let [st (:stat m)] (kind/code (pr-str st)) "from the columns")
     "Position" (kind/code (pr-str (or (:position m) :identity)))
     "Columns" (kind/code (pr-str (layer-type/column-counts k)))
     "Presets" (if-let [d (:defaults m)] (kind/code (pr-str d)) "")})})

(kind/test-last
 [(fn [t]
    (let [sales {:city ["Paris" "Rome" "Oslo"] :units [3 5 2]}]
      (and (= 26 (count (:row-maps t)))
           ;; :bar is the one layer type with no stat registered, and the
           ;; stat it takes follows its columns.
           (= [:bar] (remove #(:stat (layer-type/lookup %)) layer-type/layer-type-order))
           (= (pj/plot (pj/lay-bar sales :city))
              (pj/plot (pj/lay-bar sales :city {:stat :count})))
           (= (pj/plot (pj/lay-bar sales :city :units))
              (pj/plot (pj/lay-bar sales :city :units {:stat :identity}))))))])

;; ### Columns a layer type draws from
;;
;; The "Columns" entry is the layer type's `:column-counts`: the set of
;; numbers of columns it draws from. `#{1}` draws from an x column
;; alone, as a histogram does; `#{2}` draws from an x column and a y
;; column, as a scatter does; `#{1 2}` draws from either, as a bar does --
;; it counts the categories of one column, and takes a second column as
;; the heights of its bars:

(layer-type/column-counts :bar)

(kind/test-last
 [(fn [cc]
    (let [columns (fn [pose] (mapv (juxt :x :y) (:layers (pj/draft pose))))
          data {:a [1 2 3] :b [4 5 6] :c [7 8 9]}]
      (and (= #{1 2} cc)
           ;; Backs the third bullet below: the line is given :a, the
           ;; rug is given no :y.
           (= [[:a :b] [:a :c]]
              (columns (-> data
                           (pj/lay-point :a :b)
                           (pj/lay-line {:y :c}))))
           (= [[:a :b] [:c nil]]
              (columns (-> data
                           (pj/lay-point :a :b)
                           (pj/lay-rug {:x :c}))))
           ;; Backs the second bullet: a numerical column on :y alone
           ;; is drawn as a histogram turned on its side.
           (= [:histogram :flip]
              ((juxt :layer-type :coord)
               (first (:layers (pj/draft (pj/pose data {:y :a})))))))))])

;; Among the places that read it:
;;
;; - A layer added to a composite, or after a facet crossing two lists
;;   of columns, is drawn in the panels it fits. The number of columns
;;   the layer type draws from is one of the two things that decide
;;   whether a panel fits the layer; [Rule
;;   LP2](./plotje_book.pose_rules.html#rule-lp2-on-a-composite-a-lay--naming-columns-is-drawn-in-every-cell-that-fits-it)
;;   in Pose Rules states both. Where no panel fits, the layer is drawn
;;   in every panel. The
;;   [scatter plot matrix](./plotje_book.relationships.html#scatter-plot-matrix-splom)
;;   is the case where the panels differ: a point layer is drawn off the
;;   diagonal, and the diagonal keeps its histograms.
;; - A pose that names a column on `:y` alone, with no `:x`, is drawn
;;   with a layer type that draws from one column, turned on its side
;;   -- a numerical column gives a horizontal histogram.
;; - A layer that names one column is given the panel's column on the
;;   other axis only where its layer type cannot draw from one column:
;;   after `(pj/lay-point data :a :b)`, `(pj/lay-line {:y :c})` draws
;;   `:c` against `:a`, and `(pj/lay-rug {:x :c})` draws `:c` alone.
;;
;; A layer type registered without `:column-counts` draws from two
;; columns, or from one where it is registered `:x-only true`.

;; A layer type carries one more field the table leaves out, because
;; only one built-in layer type has it. `:varies` names the appearance
;; aesthetics its mark varies from row to row, and the quantity it draws
;; each as. `:point` is the one that has it: it draws `:size` as a
;; radius and `:alpha` as an opacity. The plan reads this to decide
;; whether a column mapped to an aesthetic is drawn at all:

(:varies (layer-type/lookup :point))

(kind/test-last
 [(fn [m] (= {:size :radius :alpha :opacity} m))])

;; Every other mark draws one size and one opacity for the whole layer,
;; so a column mapped to those aesthetics changes nothing, and Plotje
;; warns. See
;; [Extensibility](./plotje_book.extensibility.html#drawing-an-aesthetic-the-layer-type-declares-it-varies)
;; for declaring `:varies` on a layer type of your own.

;; `:text` and `:label` share a mark, a stat, and a position; the
;; "Presets" column shows that a label starts with its box switched
;; on:

(mapv #(select-keys (layer-type/lookup %) [:mark :stat :defaults])
      [:text :label])

(kind/test-last
 [(fn [rows]
    (= [{:mark :text :stat :identity}
        {:mark :text :stat :identity :defaults {:box true}}]
       rows))])

;; The "Position" column shows each layer-type's registered default.
;; A few marks (`:bar`, `:lollipop`, `:boxplot`,
;; `:violin`) carry no registered default and the table therefore
;; lists `:identity` for them, but they apply `:dodge` when the plot
;; is planned, if a categorical color or group splits the data into
;; multiple sub-bars per category. So a colored
;; `(pj/lay-bar data :cohort {:color :site})` produces dodged bars
;; even though the table shows `:identity` for `:bar`. To force a
;; different layout, write `:position` in the layer's mapping.

(kind/test-last
 [(fn [_]
    (let [data {:cohort ["a" "a" "a" "a" "b" "b" "b" "b"]
                :score [1 2 3 4 5 6 7 9]
                :site ["m" "m" "n" "n" "m" "m" "n" "n"]}]
      ;; With nothing written, each of the four is planned as a dodge.
      (every? (fn [lay]
                (= :dodge (-> (lay data :cohort :score {:color :site})
                              pj/plan
                              :panels
                              first
                              :layers
                              first
                              :position)))
              [pj/lay-bar pj/lay-lollipop pj/lay-boxplot pj/lay-violin])))])

;; ## Marks
;;
;; A **mark** is the visual shape shown for each data point or
;; group. Several layer types may share the same mark -- for
;; instance, `tile` and `density-2d` both produce tiles, and `line`
;; and `smooth` both produce lines.

(kind/table
 {:column-names ["Mark" "Shape" "Used by"]
  :row-maps
  (for [mk (distinct-in-order :mark)]
    {"Mark" (kind/code (pr-str mk))
     "Shape" (pj/mark-doc mk)
     "Used by" (used-by :mark mk)})})

(kind/test-last
 [(fn [t]
    (and (= 22 (count (:row-maps t)))
         ;; The two pairs the prose above names.
         (= :tile (:mark (layer-type/lookup :tile)) (:mark (layer-type/lookup :density-2d)))
         (= :line (:mark (layer-type/lookup :line)) (:mark (layer-type/lookup :smooth)))))])

;; ## Stats
;;
;; A **stat** (statistical transform) processes raw data before
;; rendering. Each stat takes data-space inputs and produces the
;; geometry that its mark will show. The table lists the stats the layer
;; types register; `:count`, which `:bar` takes for a single column, is
;; the last row.

(kind/table
 {:column-names ["Stat" "What it computes" "Used by"]
  :row-maps
  (for [st (-> (distinct-in-order :stat)
               (->> (filterv some?))
               (conj :count))]
    {"Stat" (kind/code (pr-str st))
     "What it computes" (pj/stat-doc st)
     "Used by" (if (= :count st) "bar" (used-by :stat st))})})

(kind/test-last
 [(fn [t]
    (and (apply distinct? (map #(get % "Stat") (:row-maps t)))
         (not-any? #{"(no description)"} (map #(get % "What it computes") (:row-maps t)))
         (every? seq (map #(get % "Used by") (:row-maps t)))))])

;; ## Positions
;;
;; A **position** adjustment determines how groups share a categorical
;; axis slot. Position runs between stat computation and rendering.

(kind/table
 {:column-names ["Position" "What it does" "Used by"]
  :row-maps
  (for [pos [:identity :dodge :stack :fill]]
    {"Position" (kind/code (pr-str pos))
     "What it does" (pj/position-doc pos)
     "Used by" (used-by :position pos)})})

(kind/test-last
 [(fn [t]
    (pos? (count (:row-maps t))))])

;; You can override the default position by writing `:position` in
;; the layer's mapping.
;; When multiple layers are drawn with `:position :dodge`, they are
;; coordinated together. An error bar is not dodged unless its layer says
;; so, so write `:position :dodge` on the error bars to center each one
;; on its bar:

(-> {:cohort ["a" "a" "b" "b"]
     :site ["north" "south" "north" "south"]
     :score [3 4 5 6]
     :low [2 3 4 5]
     :high [4 5 6 7]}
    (pj/pose :cohort :score {:color :site})
    pj/lay-bar
    (pj/lay-errorbar {:y-min :low :y-max :high :position :dodge}))

(kind/test-last
 [(fn [v]
    (let [;; The points of every polygon and polyline, as [x y] pairs.
          outlines (fn [pose]
                     (->> (pj/plot pose)
                          (tree-seq coll? seq)
                          (filter map?)
                          (keep :points)
                          (filter string?)
                          (map (fn [s] (mapv #(mapv parse-double (str/split % #","))
                                             (str/split s #" "))))))
          bar-centers (fn [pose]
                        (->> (outlines pose)
                             (filter #(= 5 (count %)))
                             (map (fn [corners]
                                    (let [xs (map first corners)]
                                      (/ (+ (apply min xs) (apply max xs)) 2))))
                             sort))
          error-bar-xs (fn [pose]
                         (->> (outlines pose)
                              (filter #(and (= 2 (count %))
                                            (= (ffirst %) (first (second %)))))
                              (map ffirst)
                              sort))
          aligned? (fn [pose]
                     (let [centers (bar-centers pose)
                           xs (error-bar-xs pose)]
                       (and (= 4 (count centers) (count xs))
                            (every? #(< (abs %) 0.1) (map - centers xs)))))]
      (and (aligned? v)
           ;; Without :position on the error bars, they are not.
           (not (aligned? (update-in v [:layers 1] dissoc :position))))))])

;; A summary, text and labels are dodged the same way when their layer
;; says so: the labels below sit over each site's place within its day.

(-> {:day ["mon" "tue" "mon" "tue"] :site ["p" "p" "q" "q"] :count [3 5 4 2]}
    (pj/lay-text :day :count {:text :site :color :site :position :dodge}))

(kind/test-last
 [(fn [v]
    (not= (pj/plot v)
          (pj/plot (pj/lay-text {:day ["mon" "tue" "mon" "tue"] :site ["p" "p" "q" "q"] :count [3 5 4 2]}
                                :day :count {:text :site :color :site}))))])

;; Bars standing at numerical `:x` values take `:stack`, `:dodge` and
;; `:fill` at each value. Without a `:position` the groups at one value
;; overlap; stacked, they pile up:

(-> {:hour [9 10 11 9 10 11] :sales [3 5 2 1 2 4] :shop ["a" "a" "a" "b" "b" "b"]}
    (pj/lay-bar :hour :sales {:color :shop :position :stack}))

(kind/test-last
 [(fn [v]
    ;; The tallest stack is 5 plus 2, at hour 10.
    (= 7.0
       (->> v
            pj/plan
            :panels
            first
            :layers
            first
            :groups
            (mapcat :bars)
            (map :y1)
            (reduce max))))])

;; A layer type that draws no dodge, stack or fill, such as `pj/lay-rug`
;; or `pj/lay-tile`, does not accept `:position`: it warns, and under
;; `:strict` it reports an error.

(with-out-str
  (pj/lay-rug {:value [1 2 3]} :value {:position :dodge}))

(kind/test-last
 [(fn [out]
    (and (re-find #"pj/lay-rug does not recognize \[:position\]" out)
         ;; the other example the prose names
         (re-find #"pj/lay-tile does not recognize \[:position\]"
                  (with-out-str
                    (pj/lay-tile {:a [1 2] :b [3 4]} :a :b {:position :dodge})))))])

;; ## A Layer's Mapping
;;
;; The mapping passed to a `pj/lay-*` function takes that layer's
;; aesthetics and its layer settings: statistical parameters, the
;; position adjustment, the layer's own data.
;;
;; ### Keys every layer type accepts

(kind/table
 {:column-names ["Key" "Description"]
  :row-maps
  (for [k layer-type/universal-mapping-keys]
    {"Key" (kind/code (pr-str k))
     "Description" (get layer-type/layer-mapping-docs k)})})

(kind/test-last
 [(fn [t] (pos? (count (:row-maps t))))])

;; ### Layer-type-specific keys
;;
;; Each built-in layer type also accepts keys of its own, beyond the keys
;; every layer type accepts:

(kind/table
 {:column-names ["Layer type" "Additional keys"]
  :row-maps
  (for [k layer-type/layer-type-order
        :let [m (layer-type/lookup k)
              accepts (:accepts m)]
        :when (seq accepts)]
    {"Layer type" (kind/code (pr-str k))
     "Additional keys" accepts})})

(kind/test-last
 [(fn [t] (= (count layer-type/layer-type-order) (count (:row-maps t))))])

;; ### All keys of a layer's mapping

(kind/table
 {:column-names ["Key" "Description"]
  :row-maps
  (for [[k desc] (sort-by key layer-type/layer-mapping-docs)]
    {"Key" (kind/code (pr-str k))
     "Description" desc})})

(kind/test-last
 [(fn [t]
    (let [documented (set (keys layer-type/layer-mapping-docs))
          in-use (into (set layer-type/universal-mapping-keys)
                       (mapcat :accepts (vals (layer-type/registered))))]
      (and (= (count documented) (count (:row-maps t)))
           (empty? (remove documented in-use))
           (empty? (remove in-use documented)))))])

;; ## What's Next
;;
;; - [**Glossary**](./plotje_book.glossary.html) -- the last chapter of
;;   Foundations, a reference of terms to look up when you meet them
;; - [**Relationships**](./plotje_book.relationships.html) -- see point, line, and regression layer types in action
;; - [**Distributions**](./plotje_book.distributions.html) -- histograms, density, boxplots, violins
;; - [**Customization**](./plotje_book.customization.html) -- colors, palettes, themes, and per-layer styling
