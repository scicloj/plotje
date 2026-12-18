;; # Column Types
;;
;; Every column Plotje reads has a Plotje column type. The Plotje column
;; type decides the shape of the axis the column is drawn against, how
;; the ticks are labelled, whether a color mapping splits the data into
;; groups, and which layer types accept the column.
;;
;; There are three Plotje column types, and a column has exactly one:
;;
;; | The column usually holds | Its Plotje column type |
;; |:-----------------|:---------|
;; | numbers | numerical |
;; | anything else that is not a date -- strings, keywords, booleans | categorical |
;; | dates and timestamps | temporal |
;;
;; These are the usual cases. The exact rule follows the column's
;; tech.ml.dataset column dtype, as the next paragraphs show, and some
;; numbers and dates -- ratios, Clojure `BigInt` values, `#inst` dates --
;; are given a tech.ml.dataset column dtype that draws as categories.
;;
;; Plotje does not work the Plotje column type out from scratch. Every
;; column of a dataset already carries a tech.ml.dataset column dtype --
;; tech.ml.dataset is the library Tablecloth is built on -- and the
;; tech.ml.dataset column dtype decides the Plotje column type; no value
;; of the column is read. Plain Clojure data gets its tech.ml.dataset
;; column dtypes on the way in, since Plotje coerces it to a dataset
;; with Tablecloth first;
;; [Datasets](./plotje_book.datasets.html#datasets-and-plotje) is the
;; background on that.
;;
;; The last section compares the Plotje column type with a scale's type,
;; a separate setting that shares the word `:categorical`.
;;
;; On a first read through the book you can skim or skip this chapter,
;; and return when an axis or a legend treats a column differently than
;; you expected.

(ns plotje-book.column-types
  (:require
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]
   ;; Tablecloth -- dataset manipulation
   [tablecloth.api :as tc]
   ;; Clojure's string functions
   [clojure.string :as str]
   ;; Tablecloth -- column-level operations
   [tablecloth.column.api :as tcc]))

;; The three datasets below differ only in what their `:k` column
;; holds.

(def numerical
  {:k [1 2 3 4] :v [10 20 30 40]})

(def categorical
  {:k ["a" "b" "c" "d"] :v [10 20 30 40]})

(def temporal
  {:k [(java.time.LocalDate/parse "2026-01-15")
       (java.time.LocalDate/parse "2026-02-15")
       (java.time.LocalDate/parse "2026-03-15")
       (java.time.LocalDate/parse "2026-04-15")]
   :v [10 20 30 40]})

;; A fourth dataset holds ratios, for which tech.ml.dataset has no
;; column dtype of its own.

(def ratios
  {:k [(/ 1 3) (/ 2 3) (/ 4 3) (/ 5 3)] :v [10 20 30 40]})

;; Each `:k` column has a tech.ml.dataset column dtype, which
;; `tcc/typeof` reads:

(tc/dataset
 (for [[label d] [["numerical" numerical]
                  ["categorical" categorical]
                  ["temporal" temporal]
                  ["ratios" ratios]]]
   {:dataset label
    :datatype (tcc/typeof (:k (tc/dataset d)))}))

(kind/test-last
 [(fn [ds] (= [:int64 :string :packed-local-date :object]
              (vec (:datatype ds))))])

;; ## How the tech.ml.dataset column dtype decides the Plotje column type
;;
;; Tablecloth sorts tech.ml.dataset column dtypes into Tablecloth column
;; types -- numerical, datetime, textual and logical -- and the
;; Tablecloth column type gives the Plotje column type: numerical stays
;; numerical, datetime becomes temporal, and textual and logical become
;; categorical. Plotje adds rows of its own. A time of day and a length
;; of time are datetimes that name no day on a calendar, so their Plotje
;; column type is categorical, with a warning. `:decimal`, which belongs to no Tablecloth column type, is
;; numerical. `:object`, the tech.ml.dataset column dtype of a column
;; whose values share no other tech.ml.dataset column dtype, is
;; categorical, with a warning. Every other tech.ml.dataset column dtype is categorical.
;; `pj/dtype-column-types` publishes the table, and the rows below are
;; printed from it -- the `:general-type` column is the Tablecloth
;; column type:

(tc/dataset
 (for [{:keys [general-type dtypes column-type warns]} pj/dtype-column-types]
   {:general-type (or general-type "none")
    :datatypes (if (= :other dtypes)
                 "any other"
                 (str/join ", " (map name dtypes)))
    :column-type column-type
    :warns warns}))

(kind/test-last
 [(fn [ds] (and (= (count pj/dtype-column-types) (tc/row-count ds))
                (= "any other" (last (:datatypes ds)))))])

;; Every part of Plotje that needs a column's Plotje column type calls
;; `pj/column-type`, which answers from this table, or from a Plotje
;; column type written beside the aesthetic, as
;; [Overriding the inferred Plotje column type](./plotje_book.column_types.html#overriding-the-inferred-plotje-column-type)
;; describes. Since no value is read, a column has the same Plotje
;; column type in every subset of the dataset, including a subset with
;; no rows.

;; Ratios are numbers, but their tech.ml.dataset column dtype is
;; `:object`, which says nothing about the values it holds. The column is drawn as
;; categories, and Plotje prints a warning that names the conversion:

(-> ratios
    (pj/lay-point :k :v))

(kind/test-last
 [(fn [v] (and (true? (:categorical? (-> v
                                         pj/plan
                                         :panels
                                         first
                                         :x-ticks)))
               (re-find #"\(tc/convert-types ds \{:k :float64\}\)"
                        (with-out-str (pj/plan v)))))])

;; Converted to `:float64`, the ratios are drawn as a quantity:

(-> ratios
    tc/dataset
    (tc/convert-types {:k :float64})
    (pj/lay-point :k :v))

(kind/test-last
 [(fn [v] (false? (:categorical? (-> v
                                     pj/plan
                                     :panels
                                     first
                                     :x-ticks))))])

;; Dates written with Clojure's `#inst` literal are `:object` too, and
;; [Change Over Time](./plotje_book.change_over_time.html#dates-on-the-x-axis)
;; converts them to `Instant`.

;; ### Columns read without a Plotje column type
;;
;; The warning about an `:object` column is printed where Plotje reads
;; the column's Plotje column type (`pj/column-type`). Some readers of a
;; column never read the Plotje column type:
;; `:shape` gives each value its own symbol, `:group` splits the rows by
;; value, `:text` writes each value as a label, and a facet draws a
;; panel per value. Each of them uses the values as names, whatever the
;; column's Plotje column type, so an `:object` column mapped to one of
;; them draws with no warning:

(-> {:x [1 2 3 4] :v [10 20 30 40] :k [1 "b" 2 "d"]}
    (pj/lay-point :x :v {:shape :k}))

(kind/test-last
 [(fn [v] (and (= 4 (-> v
                        pj/plan
                        :shape-legend
                        :entries
                        count))
               (= "" (with-out-str (pj/plan v)))
               ;; A facet, a group and a label on the same column print
               ;; nothing either, and none is an error under :strict.
               (= "" (with-out-str (pj/plan (pj/facet v :k))))
               (= "" (with-out-str (pj/plan (pj/lay-text v :x :v {:text :k}))))
               (= 4 (-> (pj/with-config {:strict true}
                          (pj/plan (pj/lay-point {:x [1 2 3 4] :v [10 20 30 40] :k [1 "b" 2 "d"]}
                                                 :x :v {:group :k})))
                        :panels
                        first
                        :layers
                        first
                        :groups
                        count))))])

;; ### Columns with no values
;;
;; A column can hold no values: the dataset has no rows, or every row of
;; the column is missing -- `nil`, or `##NaN` among numbers.
;; tech.ml.dataset gives such a column the tech.ml.dataset column dtype
;; `:boolean`, whatever it was meant to hold, so its Plotje column type is
;; categorical:

(tc/dataset
 (for [[label values] [["every value nil" [nil nil nil]]
                       ["every value NaN" [##NaN ##NaN ##NaN]]
                       ["no rows" []]]]
   {:column label
    :datatype (tcc/typeof (:a (tc/dataset {:a values})))
    :column-type (pj/column-type {:a values} {:x :a} :x)}))

(kind/test-last
 [(fn [ds] (and (= [:boolean :boolean :boolean] (vec (:datatype ds)))
                (= [:categorical :categorical :categorical] (vec (:column-type ds)))))])

;; Beside a column of numbers, as in a series, such a column reports an
;; error
;; ([The Plotje column type of a series](./plotje_book.column_types.html#the-plotje-column-type-of-a-series)).
;; Converting the column to the tech.ml.dataset column dtype it was
;; meant to hold gives it that Plotje column type:

(-> {:a [nil nil nil]}
    tc/dataset
    (tc/convert-types {:a :float64})
    (pj/column-type {:x :a} :x))

(kind/test-last
 [(fn [t] (= :numerical t))])

;; ## What the Plotje column type decides about the axis

;; A numerical column gives an axis that runs continuously between the
;; smallest and largest value, with padding at each end so the outermost
;; marks are not drawn on the panel edge:

(-> numerical
    (pj/lay-point :k :v))

(kind/test-last
 [(fn [v] (let [ticks (-> v
                          pj/plan
                          :panels
                          first
                          :x-ticks)]
            (and (false? (:categorical? ticks))
                 (contains? (set (:labels ticks)) "2"))))])

;; A categorical column gives one band per distinct value, in the order
;; the values first appear, so the axis carries exactly as many bands as
;; there are categories:

(-> categorical
    (pj/lay-point :k :v))

(kind/test-last
 [(fn [v] (let [ticks (-> v
                          pj/plan
                          :panels
                          first
                          :x-ticks)]
            (and (true? (:categorical? ticks))
                 (= ["a" "b" "c" "d"] (vec (:labels ticks))))))])

;; Where layers carry different data, the first layer's categories come
;; first, then the next layer's new ones.

(kind/test-last
 [(fn [_]
    (= ["c" "a" "b"]
       (-> {:k ["b" "a"] :v [1 2]}
           (pj/pose :k :v)
           (pj/lay-point {:data {:k ["c" "a"] :v [3 4]}})
           pj/lay-point
           pj/plan
           :panels
           first
           :x-domain)))])

;; The Plotje column type also decides how a number written for that
;; axis is read. On a numerical axis a number is a value, and the axis
;; widens to reach one that falls outside the data -- the note below is
;; written at 1.5 on an axis whose values run from 10 to 40, so the axis
;; grows down to it:

(-> numerical
    (pj/lay-point :k :v)
    (pj/lay-text {:x 2 :y 1.5 :text "a value of 1.5"}))

(kind/test-last
 [(fn [v]
    (let [with    (-> v
                      pj/plan
                      :panels
                      first
                      :y-domain)
          without (-> numerical
                      (pj/lay-point :k :v)
                      pj/plan
                      :panels
                      first
                      :y-domain)]
      (and (< (first with) (first without))
           (< (first with) 1.5))))])

;; On a categorical axis there is nothing to widen -- the bands are the
;; whole axis -- so a number is read as a place among them, counted from
;; one. The note below is written at 1.5 and lands between the first band
;; and the second, adding no band of its own:

(-> categorical
    (pj/lay-point :k :v)
    (pj/lay-text {:x 1.5 :y 25 :text "between a and b"}))

(kind/test-last
 [(fn [v]
    (let [panel (-> v
                    pj/frames
                    :panels
                    first)
          at (fn [c] (first (pj/to-drawing panel c 25)))]
      (and (= ["a" "b" "c" "d"] (-> v
                                    pj/plan
                                    :panels
                                    first
                                    :x-domain))
           (< (abs (- (at 1.5) (/ (+ (at "a") (at "b")) 2.0))) 1e-9))))])

;; [Placing Marks](./plotje_book.placing_marks.html#mapping-a-categorical-axis)
;; covers what a categorical axis answers in both directions.

;; A temporal column runs continuously like a numerical one, but its
;; ticks land on calendar dates and are labelled as dates rather than
;; as the numbers underneath:

(-> temporal
    (pj/lay-point :k :v))

(kind/test-last
 [(fn [v] (let [ticks (-> v
                          pj/plan
                          :panels
                          first
                          :x-ticks)]
            (and (false? (:categorical? ticks))
                 (some (fn [l] (re-find #"^[A-Z][a-z]{2}-\d\d$" l))
                       (:labels ticks)))))])

;; A `LocalTime` -- a time of day with no date -- and a `Duration` name
;; no day on a calendar, so a column of either is drawn as
;; categories, after a warning that says what the values are and how
;; to convert them:

(def opening-times
  {:time (map (fn [hour] (java.time.LocalTime/of hour 0)) [9 12 15])
   :visitors [12 30 25]})

(pj/lay-point opening-times :time :visitors)

(kind/test-last
 [(fn [v]
    (and (= ["09:00" "12:00" "15:00"]
            (-> v
                pj/plan
                :panels
                first
                :x-ticks
                :labels))
         (re-find #"holds LocalTime" (with-out-str (pj/plan v)))
         (re-find #"holds Duration"
                  (with-out-str
                    (pj/plan (pj/lay-point {:wait (map #(java.time.Duration/ofMinutes %) [5 10 20])
                                            :visitors [12 30 25]}
                                           :wait :visitors))))))])

;; ## What the Plotje column type decides about color

;; The same three columns, mapped to `:color` instead of to `:x`.
;; A categorical column draws one palette color per distinct value:

(-> categorical
    (pj/lay-point :v :v {:color :k}))

(kind/test-last
 [(fn [v] (= 4 (count (disj (:colors (pj/svg-summary v)) "none"))))])

;; A numerical column shades each row from a gradient, so the plot
;; carries many more colors than it has rows -- the gradient bar in the
;; legend is drawn from a stack of them:

(-> numerical
    (pj/lay-point :v :v {:color :k}))

(kind/test-last
 [(fn [v] (< 4 (count (disj (:colors (pj/svg-summary v)) "none"))))])

;; A gradient is not only for points. Any mark that draws one shape per
;; row is shaded by the column mapped to `:color`, each shape taking the
;; color of the row it stands for. The bars below are as tall as `:v`
;; and colored by `:warmth`, so the height and the color say different
;; things -- the second bar is half the height of the fourth and lighter
;; than it:

(-> {:k ["a" "b" "c" "d"] :v [10 20 30 40] :warmth [7 30 12 21]}
    (pj/lay-bar :k :v {:color :warmth}))

(kind/test-last
 [(fn [v] (let [colors (-> v
                           pj/plan
                           :panels
                           first
                           :layers
                           first
                           :groups
                           first
                           :colors)
                lightness (fn [c] (reduce + (take 3 c)))]
            (and (= 4 (:polygons (pj/svg-summary v)))
                 (= 4 (count (distinct colors)))
                 ;; The second bar is lighter than the fourth, which is
                 ;; twice its height: the color follows :warmth, not :v.
                 (> (lightness (nth colors 1))
                    (lightness (nth colors 3))))))])

;; A mark that draws one shape from many rows cannot do this.
;; `pj/lay-line` connects the rows in order with a single stroke, a
;; histogram bar counts the rows that fall in its bin, and a boxplot
;; summarizes a whole category. Each of these marks covers rows of
;; different colors and can only be drawn in one color, so Plotje draws
;; the mark in the default color and prints a warning: the legend still
;; shows the gradient, and the mark does not follow it.
;; `:color-type :categorical` gives each value its own color instead.
;; [Troubleshooting](./plotje_book.troubleshooting.html#numeric-ids-treated-as-continuous-color)
;; covers a numeric identifier that was meant as a category.

;; Beyond the colors themselves, a categorical mapping divides the rows
;; into groups, and every layer computes itself once per group. A
;; numerical mapping does not.
;; [Inference Rules](./plotje_book.inference_rules.html#categorical-color-implies-grouping)
;; works through that difference.

;; ## What the Plotje column type decides about the layer type
;;
;; A pose with no `pj/lay-*` call still draws something, once its
;; mapping names a column or its data has at most three columns. The
;; Plotje column types choose the layer type, which is a mark together with the
;; statistic computed before that mark is drawn. Every combination of
;; the three types is settled by the same rules, and the three datasets
;; above cover them:

(defn inferred-layer-type
  "The layer type Plotje chooses for a pose with no layer."
  [pose]
  (-> pose
      pj/elaborate
      :layers
      first
      :layer-type))

(tc/dataset
 [{:x-column "numerical"   :y-column "none"        :layer-type (inferred-layer-type (pj/pose numerical :k))}
  {:x-column "temporal"    :y-column "none"        :layer-type (inferred-layer-type (pj/pose temporal :k))}
  {:x-column "categorical" :y-column "none"        :layer-type (inferred-layer-type (pj/pose categorical :k))}
  {:x-column "temporal"    :y-column "numerical"   :layer-type (inferred-layer-type (pj/pose temporal :k :v))}
  {:x-column "categorical" :y-column "numerical"   :layer-type (inferred-layer-type (pj/pose categorical :k :v))}
  {:x-column "numerical"   :y-column "categorical" :layer-type (inferred-layer-type (pj/pose categorical :v :k))}
  {:x-column "numerical"   :y-column "numerical"   :layer-type (inferred-layer-type (pj/pose numerical :k :v))}])

(kind/test-last
 [(fn [ds] (= [:histogram :histogram :bar :line :boxplot :boxplot :point]
              (vec (:layer-type ds))))])

(kind/test-last
 [(fn [_]
    ;; four columns and no mapping: no column is read, nothing is drawn
    (and (= 0 (-> {:a [1 2] :b [1 2] :c [1 2] :d [1 2]}
                  pj/pose
                  pj/svg-summary
                  :panels))
         (= 1 (-> {:a [1 2] :b [1 2] :c [1 2]}
                  pj/pose
                  pj/svg-summary
                  :panels))))])

;; With one column, a categorical one is counted and anything else is
;; binned. A temporal column is binned like a numerical one, since it is
;; not categorical.
;;
;; With two, a temporal x against a numerical y is a time series, drawn
;; as a line:

(pj/pose temporal :k :v)

(kind/test-last
 [(fn [v] (= 1 (:lines (pj/svg-summary v))))])

;; A categorical column against a numerical one is summarised as a
;; boxplot, whichever of the two axes the categories are on. The
;; datasets above hold one row per category, which makes a box with
;; nothing in it, so this section uses one with repeats:

(def readings
  {:batch   ["a" "a" "a" "a" "b" "b" "b" "c" "c"]
   :reading [3 5 4 6 8 9 7 2 6]})

(pj/pose readings :batch :reading)

(kind/test-last
 [(fn [v] (= :boxplot (inferred-layer-type v)))])

;; The same column alone is counted instead, one bar per batch, as tall
;; as the number of rows that batch holds -- four, three and two:

(pj/pose readings :batch)

(kind/test-last
 [(fn [v] (and (= :bar (inferred-layer-type v))
               (= 3 (:polygons (pj/svg-summary v)))
               (= [4 3 2] (->> (pj/plan v)
                               :panels
                               first
                               :layers
                               first
                               :groups
                               first
                               :counts
                               (mapv :count)))))])

;; A categorical column against a temporal one is summarised as a
;; boxplot too. Two numerical columns are a scatter, and so is every
;; combination not named above: two categorical columns, two temporal
;; ones, and a numerical x against a temporal y.

(kind/test-last
 [(fn [_]
    (let [table {:n [1 2 3 4]
                 :m [2 4 3 5]
                 :c ["a" "b" "a" "b"]
                 :d ["p" "p" "q" "q"]
                 :t (:k temporal)
                 :u (reverse (:k temporal))}
          layer-type (fn [x y] (inferred-layer-type (pj/pose table x y)))]
      (and (= [:boxplot :boxplot] [(layer-type :c :t) (layer-type :t :c)])
           (= [:point :point :point :point]
              [(layer-type :n :m) (layer-type :c :d) (layer-type :t :u) (layer-type :n :t)]))))])

;; Naming a layer type with `pj/lay-*` settles the question instead, and
;; the Plotje column types then decide only what that layer type does
;; with the column.

;; ## Which layer types accept the column

;; Some layer types need a categorical axis. `pj/lay-boxplot` draws one
;; box per category, so on a numerical column it reports the mismatch
;; rather than drawing nothing:

(try
  (-> numerical
      (pj/lay-boxplot :k :v)
      pj/plot)
  (catch Exception e (ex-message e)))

(kind/test-last
 [(fn [m] (re-find #"requires a categorical column" m))])

;; On a categorical column it draws one box per category. The
;; `readings` data above has several rows per batch, so the boxes have
;; something in them:

(-> readings
    (pj/lay-boxplot :batch :reading))

(kind/test-last
 [(fn [v] (= 3 (:polygons (pj/svg-summary v))))])

;; A violin needs a categorical column on either axis too, and
;; `pj/lay-lollipop`, `pj/lay-summary` and `pj/lay-ridgeline` need one on
;; `:x`. Other layer types need the opposite: `pj/lay-histogram` bins
;; numbers, and has nothing to bin on a categorical column.
;; `pj/lay-density`, `pj/lay-smooth`, `pj/lay-density-2d`,
;; `pj/lay-contour`, and a `pj/lay-tile` that counts rows need numerical
;; or temporal columns as well. The error names the column and what the
;; layer type needs.

(kind/test-last
 [(fn [_]
    (let [table {:n [1 2 3 4 5 6]
                 :m [2 4 3 5 4 6]
                 :c ["a" "a" "a" "b" "b" "b"]}
          message (fn [lay & args]
                    (try (pj/plot (apply lay table args))
                         nil
                         (catch clojure.lang.ExceptionInfo e (ex-message e))))]
      (and (every? #(re-find #"requires a categorical" (message % :n :m))
                   [pj/lay-violin pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
           (nil? (message pj/lay-violin :m :c))
           (every? #(re-find #"requires a categorical :x" (message % :m :c))
                   [pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
           (every? #(re-find #"requires a numeric column" (message % :c))
                   [pj/lay-histogram pj/lay-density])
           (every? #(re-find #"requires a numeric column" (message % :c :m))
                   [pj/lay-smooth pj/lay-density-2d pj/lay-contour pj/lay-tile]))))])

;; ## The Plotje column type of a series
;;
;; A series names several columns on one aesthetic -- `{:y [:north
;; :south]}` -- and draws them on one axis. The columns therefore share
;; one Plotje column type, which is the Plotje column type of the
;; series. Columns of different Plotje column types report an error, as
;; two layers drawing those columns on one axis would. A column with no
;; values is categorical, so beside a column of numbers it reports the
;; same error, which names the conversion:

(try
  (-> {:month [1 2 3] :north [4 6 5] :south [nil nil nil]}
      (pj/lay-line :month [:north :south])
      pj/plan)
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [m] (and (re-find #"reads columns of different Plotje column types" m)
               (re-find #"\(tc/convert-types ds \{:south :float64\}\)" m)))])

;; Columns of different tech.ml.dataset column dtypes draw as one series
;; where the dtypes give one Plotje column type. A column of `LocalDate`
;; values and a column of `Instant` values are both temporal, so the
;; planned and the shipping dates of three orders draw as one series of
;; dates:

(-> {:order [1 2 3]
     :planned [(java.time.LocalDate/parse "2024-01-01")
               (java.time.LocalDate/parse "2024-02-01")
               (java.time.LocalDate/parse "2024-03-01")]
     :shipped [(java.time.Instant/parse "2024-01-15T00:00:00Z")
               (java.time.Instant/parse "2024-02-15T00:00:00Z")
               (java.time.Instant/parse "2024-03-15T00:00:00Z")]}
    (pj/lay-point :order [:planned :shipped]))

(kind/test-last
 [(fn [v] (let [plan (pj/plan v)]
            (and (= [:packed-local-date :packed-instant]
                    (mapv #(tcc/typeof (% (tc/dataset (:data v))))
                          [:planned :shipped]))
                 (false? (-> plan
                             :panels
                             first
                             :y-ticks
                             :categorical?))
                 (= 2 (-> plan
                          :legend
                          :entries
                          count)))))])

;; ## Overriding the inferred Plotje column type

;; The Plotje column type is read from the tech.ml.dataset column dtype,
;; and that tech.ml.dataset column dtype does not always match what the
;; values stand for. A year, a postcode and a region code are numbers
;; that name something rather than measure it. `:x-type`, `:y-type` and `:color-type`
;; override the inference for one axis or one mapping:

(-> {:year [2020 2021 2023] :revenue [10 20 40]}
    (pj/lay-bar :year :revenue {:x-type :categorical}))

(kind/test-last
 [(fn [v] (let [ticks (-> v
                          pj/plan
                          :panels
                          first
                          :x-ticks)]
            (and (true? (:categorical? ticks))
                 (= ["2020" "2021" "2023"] (vec (:labels ticks))))))])

;; Each year in the data is a category with a band of its own, side by
;; side. Without the override the same call reads `:year` as a quantity
;; and places each bar at its value along a continuous axis, so the
;; year missing from the data leaves a gap at 2022:

(-> {:year [2020 2021 2023] :revenue [10 20 40]}
    (pj/lay-bar :year :revenue))

(kind/test-last
 [(fn [v]
    (let [ticks (-> v
                    pj/plan
                    :panels
                    first
                    :x-ticks)
          groups (fn [mapping]
                   (-> {:year [2020 2021 2022 2023] :revenue [10 20 30 40]}
                       (pj/lay-point :year :revenue mapping)
                       pj/plan
                       :panels
                       first
                       :layers
                       first
                       :groups
                       count))]
      (and (false? (:categorical? ticks))
           (= ["2020" "2021" "2022" "2023"] (vec (:labels ticks)))
           ;; The same override on :color: one group shaded from a
           ;; gradient without it, one group per year with it.
           (= 1 (groups {:color :year}))
           (= 4 (groups {:color :year :color-type :categorical})))))])

;; The override changes the Plotje column type, and so changes
;; everything the Plotje column type decides -- the axis becomes bands, a color mapping on the same
;; column splits rather than shades, the layer types that need a
;; categorical axis start accepting it, and a pose with no layer is
;; given its layer from the new Plotje column type. Read as numbers,
;; `:cylinders` against `:mileage` is a scatter; written categorical,
;; it is boxplots:

(pj/pose {:cylinders [4 4 6 6 8 8] :mileage [30 28 22 21 16 15]}
         {:x :cylinders :y :mileage :x-type :categorical})

(kind/test-last
 [(fn [v] (and (= :boxplot (inferred-layer-type v))
               (= :point (inferred-layer-type
                          (pj/pose {:cylinders [4 4 6 6 8 8] :mileage [30 28 22 21 16 15]}
                                   :cylinders :mileage)))))])

;; ### Only :categorical can be asked of a column holding something else
;;
;; Every value can be the name of a group, whatever the column holds, so
;; `:categorical` is always available. The other direction has nothing
;; to read: there is no number in "setosa" and no instant either.
;; `:numerical` and `:temporal` are accepted where they name the
;; column's own Plotje column type, and report an error where they do not:

(try
  (-> {:species ["setosa" "versicolor"] :count [50 50]}
      (pj/lay-point :species :count {:x-type :numerical})
      pj/plan)
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [m] (re-find #"whose Plotje column type is categorical" m))])

;; ### Numbers that stand for instants
;;
;; Many logs and web services write a moment in time as a number: the
;; milliseconds since the start of 1970. A column of such numbers is
;; numerical, and asking for `:x-type :temporal` on it reports an error,
;; as the section above describes. Converting the numbers to instants
;; in the data gives a temporal column, drawn against a time axis:

(-> {:time [1700000000000 1700003600000 1700007200000 1700010800000]
     :level [3 5 4 6]}
    tc/dataset
    (tc/map-columns :time [:time] #(java.time.Instant/ofEpochMilli %))
    (pj/lay-line :time :level))

(kind/test-last
 [(fn [v]
    (let [ticks (-> v
                    pj/plan
                    :panels
                    first
                    :x-ticks)]
      (and (false? (:categorical? ticks))
           (every? #(re-matches #"\d\d:\d\d" %) (:labels ticks))
           ;; Asking for :temporal on the numbers themselves reports an error.
           (try (-> {:time [1700000000000 1700003600000] :level [3 5]}
                    (pj/lay-line :time :level {:x-type :temporal})
                    pj/plan)
                false
                (catch clojure.lang.ExceptionInfo e
                  (boolean (re-find #"whose Plotje column type is numerical" (ex-message e))))))))])

;; ### A written :categorical turns the warning off
;;
;; A column whose tech.ml.dataset column dtype warns -- `:object`, a time
;; of day, a length of time -- is drawn as categories, and the warning
;; names a conversion for the case where the values were meant as
;; something else. Where categories are what the values are meant to be,
;; `:categorical` written beside the aesthetic says so, and no warning is
;; printed. The ratios from the start of the chapter draw as four
;; categories:

(-> ratios
    (pj/lay-point :k :v {:x-type :categorical}))

(kind/test-last
 [(fn [v] (and (= ["1/3" "2/3" "4/3" "5/3"]
                  (-> v
                      pj/plan
                      :panels
                      first
                      :x-ticks
                      :labels
                      vec))
               (= "" (with-out-str (pj/plan v)))
               ;; Under :strict, which makes the warning an error, the
               ;; written type draws too.
               (some? (pj/with-config {:strict true} (pj/plan v)))))])

;; ## The Plotje column type and the scale's type
;;
;; Two settings are written with the word `:categorical`, and they are
;; not the same setting.
;;
;; | Setting | Written as | Values | Says |
;; |:--|:--|:--|:--|
;; | Plotje column type | `:x-type`, `:y-type`, `:color-type`, in the mapping | `:categorical`, `:numerical`, `:temporal` | what kind of data the column holds |
;; | Scale type | `:type` in a scale spec, or the bare keyword given to `pj/scale` | `:linear`, `:log`, `:categorical` | how a numeric domain is spaced |
;;
;; They meet at the domain. The Plotje column type decides what the domain
;; is -- a list of distinct categories, or an interval of numbers -- and
;; a domain of categories gives a scale that places categories. The
;; scale's own `:type` chooses between `:linear` and `:log`, which is a
;; choice only an interval of numbers offers.
;;
;; So the Plotje column type decides whether the scale places categories, and
;; the scale's type decides how a numeric scale is spaced. Naming
;; `:categorical` as a scale type cannot make a column categorical.
;;
;; On a numeric column the scale's type chooses between `:linear` and
;; `:log`. The four values of `:k` are spaced by ratio here:

(-> numerical
    (pj/lay-point :k :v)
    (pj/scale :x :log))

(kind/test-last
 [(fn [v] (= :log (-> v
                      pj/plan
                      :panels
                      first
                      :x-scale
                      :type)))])

;; Setting a `:categorical` scale on that same column reports an error,
;; and the message names the setting that would make the axis
;; categorical instead:

(try
  (-> numerical
      (pj/lay-point :k :v)
      (pj/scale :x :categorical)
      pj/plan)
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [m] (re-find #"set :x-type or :y-type to :categorical" m))])

;; In the other direction, `:log` on a categorical column reports an
;; error, since the column has nothing to take a logarithm of:

(try
  (-> categorical
      (pj/lay-point :k :v)
      (pj/scale :x :log)
      pj/plan)
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [m] (re-find #"requires a numerical column" m))])

;; A `:linear` written on a categorical column is not read at all. The
;; scale places categories because the domain holds categories, so the
;; call below draws exactly what the same call without the scale
;; draws.

(-> categorical
    (pj/lay-point :k :v)
    (pj/scale :x :linear))

(kind/test-last
 [(fn [v] (= (pj/svg-summary v)
             (pj/svg-summary (-> categorical (pj/lay-point :k :v)))))])

;; A temporal column is spaced linearly, over the instants underneath
;; its dates, and its ticks are labelled as calendar dates. The axis
;; section above draws a temporal axis.

;; ## See Also
;;
;; - [Datasets](./plotje_book.datasets.html#datasets-and-plotje) -- where
;;   a column's tech.ml.dataset column dtype comes from, and what a dataset is
;; - [Core Concepts](./plotje_book.core_concepts.html#mappings-and-layers)
;;   -- what a mapping is, and how a column reaches an aesthetic
;; - [Inference Rules](./plotje_book.inference_rules.html#plotje-column-types) --
;;   how the Plotje column types, once read, choose the scales, the grouping
;;   and the layer type
;; - [Layer Types](./plotje_book.layer_types.html) -- the mark, stat and
;;   position of each layer type, and the keys it accepts
