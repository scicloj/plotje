;; # Inference Rules
;;
;; Plotje infers many parameters automatically so you can write
;; less and get reasonable defaults. This notebook walks each rule
;; with a worked example: a small pose, the rendered plot, and a
;; description of what was inferred.
;;
;; This chapter is a reference: each rule with its default and its
;; override. For the conceptual overview, read [Poses](./plotje_book.pose_model.html)
;; and [Core Concepts](./plotje_book.core_concepts.html) first. On a
;; first read through the book you can skim or skip it, and return
;; when you need a specific default. The examples use small inline
;; datasets so the relationships are easy to read at a glance.

(ns plotje-book.inference-rules
  (:require
   ;; Tablecloth -- dataset manipulation
   [tablecloth.api :as tc]
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]))

;; ## A Worked Example
;;
;; Before the rule-by-rule tour, here is what "inference" looks
;; like in practice: a five-point scatter where Plotje filled in
;; almost everything for us.

(def small-sample
  {:hours [1.0 2.0 3.0 4.0 5.0]
   :score [2.1 4.3 3.0 5.2 4.8]})

(def scatter-pose
  (-> small-sample
      (pj/lay-point :hours :score)))

scatter-pose

(kind/test-last
 [(fn [v]
    (let [plan (pj/plan scatter-pose)
          p (-> plan
                :panels
                first)
          g (first (:groups (first (:layers p))))
          ;; Render with an explicit :color set to the configured
          ;; default; the rendered RGBA must match what we get with
          ;; no :color (where inference picks the same default).
          ;; This avoids reaching into the private hex->rgba helper.
          default-hex (:default-color (pj/config))
          explicit-default-color (-> {:x [1] :y [1]}
                                     (pj/lay-point :x :y {:color default-hex})
                                     pj/plan
                                     :panels
                                     first
                                     :layers
                                     first
                                     :groups
                                     first
                                     :color)]
      (and (= 5 (:points (pj/svg-summary v)))
           (= "#333" (:default-color (pj/config)))
           (= :single (:layout-type plan))
           (= 1 (count (:panels plan)))
           (= "hours" (:x-label plan))
           (= "score" (:y-label plan))
           (nil? (:legend plan))
           (zero? (get-in plan [:layout :legend-w]))
           (= :linear (get-in p [:x-scale :type]))
           (= ["1" "2" "3" "4" "5"] (:labels (:x-ticks p)))
           (= 1 (count (:groups (first (:layers p)))))
           (= explicit-default-color (:color g)))))])

;; Plotje inferred:
;;
;; - The x-axis label `"hours"` and y-axis label `"score"`, taken
;;   from the column keywords
;; - A linear scale on each axis, since both columns are numeric
;; - The data extent `[1.0, 5.0]` widened to `[0.8, 5.2]` -- a 5%
;;   padding so the extreme points do not sit on the panel edge
;; - Whole-number ticks on the x-axis, `1, 2, 3, 4, 5`, since every
;;   value of `:hours` is a whole number
;; - No legend, since no color mapping was given
;; - A single point group rendered in the default color (dark gray,
;;   `#333`)
;;
;; Each of those decisions is its own inference rule, with a default
;; and an explicit override.

;; ## Overrides at a Glance
;;
;; Every inference rule has an explicit override. The table below
;; lists them, and the sections below take them up in turn.
;;
;; | What is inferred | Default | Override |
;; |:-----------------|:--------|:---------|
;; | Column selection | one column fills x; two fill x, y; three fill x, y, color | explicit column args in `pj/pose` or `pj/lay-*` |
;; | Plotje column type | tech.ml.dataset column dtype | `:x-type`, `:y-type`, `:color-type` in a pose's or a layer's mapping |
;; | Aesthetic classification | the data decides: a name it carries is a column, anything else is a value | `{:color {:column "red"}}` / `{:color {:value "red"}}` |
;; | Grouping | categorical color column | `:group` aesthetic |
;; | Layer type (mark + stat) | Plotje column types (see Layer Type section) | `pj/lay-point`, `pj/lay-histogram`, and the others |
;; | Domain extent | the data's extent plus 5% padding | `(pj/scale pose :x {:domain [0 10]})` |
;; | Domain reach | the axis spans what the data covers | `(pj/scale pose :y {:include 0})` |
;; | Domain zero-anchor | bar/stacked charts include zero | `(pj/scale pose :y {:domain [5 20]})` |
;; | Fill domain | `[0.0, 1.0]` for fill position | `(pj/scale pose :y {:domain [0 2]})` |
;; | Tick values | round intervals (linear), powers of 10 (log) | `(pj/scale pose :x {:breaks [1 2 3]})` |
;; | Tick labels | number formatting, calendar formatting | `(pj/scale pose :x {:breaks [...] :tick-labels [...]})` |
;; | Axis labels | column name, or every column drawn on the axis; underscores and hyphens in a keyword become spaces | `(pj/options {:x-label "Custom"})` |
;; | Color legend | categorical = discrete, numerical = continuous, none = no legend, except layers naming different columns, which get an entry each | `:color` on the layer or the pose |
;; | Size legend | about five graduated circles (count varies with range) when `:size` maps to numerical column | `:size` mapping controls presence |
;; | Alpha legend | about five graduated opacity squares (count varies with range) when `:alpha` maps to numerical column | `:alpha` mapping controls presence |
;; | Shape legend | one symbol per category when `:shape` maps to a column | `:shape` mapping controls presence |
;; | Layout padding | adjusts for title, labels, legend | `:width`, `:height` in options |
;; | Layout type | single panel, facet grid, or a composite for a facet over columns and for `pj/arrange` | `pj/facet`, `pj/arrange`, `pj/matrix` |
;; | Coordinate system | `:cartesian` | `(pj/coord :flip)`, `(pj/coord :polar)`, `(pj/coord :fixed)` |
;;
;; The sections follow roughly the order in which a pose is resolved
;; into a plot -- column selection,
;; Plotje column types, aesthetics, grouping, layer type, domains, ticks,
;; labels, legends, layout, coord flip -- with two cross-cutting
;; closing sections on how the rules combine in multi-layer plots
;; and a diagram of the full resolution flow.

;; ## Column Selection
;;
;; When column names are omitted, Plotje infers them from
;; the dataset shape:
;;
;; | Number of columns | Inferred mapping |
;; |:------------------|:-----------------|
;; | 1 | first column becomes x |
;; | 2 | first becomes x, second becomes y |
;; | 3 | first becomes x, second becomes y, third becomes color |
;; | 4+ | no inference -- see the note below |
;;
;; The same rule applies whether you start with `pj/lay-*` on raw
;; data or `pj/pose` on raw data. Both read the first 1-3 columns
;; of the dataset in the order they appear and build the mapping
;; from there.
;;
;; One column:

(-> {:values [1 2 3 4 5 6]}
    pj/lay-histogram)

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; Two columns -- the first, `:weight`, goes on the x axis and the
;; second, `:height`, on the y axis:

(-> {:weight [1 2 3 4 5] :height [2 4 3 5 4]}
    pj/lay-point)

(kind/test-last [(fn [v] (and (= 5 (:points (pj/svg-summary v)))
                              (= ["weight" "height"]
                                 ((juxt :x-label :y-label) (pj/plan v)))))])

;; Three columns -- the third, `:site`, becomes `:color`:

(-> {:weight [1 2 3 4] :height [4 5 6 7] :site ["a" "a" "b" "b"]}
    pj/lay-point)

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 4 (:points s))
                                (some #{"a"} (:texts s))
                                (= {:x :weight :y :height :color :site}
                                   (:mapping (pj/infer-mapping v))))))])

;; ### The mapping is inferred when the pose is drawn
;;
;; A pose built from raw data with no column named -- by `pj/pose` or
;; by a `pj/lay-*` call -- carries no mapping. The column-selection
;; rule runs when the pose is drawn, and layer type inference (covered
;; below) then supplies the mark.

(def two-col-pose
  (pj/pose {:side [1.0 2.0 3.0 4.0 5.0]
            :area [1.0 4.0 9.0 16.0 25.0]}))

two-col-pose

(kind/test-last [(fn [v] (= 5 (:points (pj/svg-summary v))))])

;; `pj/infer-mapping` writes the default as the drawing functions do,
;; and shows the mapping the rule chooses:

(-> two-col-pose
    pj/infer-mapping
    (select-keys [:mapping :layers])
    kind/pprint)

(kind/test-last [(fn [pose] (and (= {:x :side :y :area} (:mapping pose))
                                 (empty? (:layers pose))))])

;; The inferred pose is one the reader could have written. Inferring
;; from it again changes nothing, and it draws what the lean pose -- the
;; pose as written, leaving its layer and default mapping for Plotje to
;; choose -- draws:

(kind/test-last [(fn [_] (let [inferred (pj/infer-mapping two-col-pose)]
                           (and (= inferred (pj/infer-mapping inferred))
                                (= (pj/plot two-col-pose) (pj/plot inferred)))))])

;; ### A later layer on a pose whose columns are read by default
;;
;; A layer added to a pose leaves the layers before it as they were
;; drawn. Below, the points come first and name no column, so they read
;; the first three columns of the data. The trend line names the two
;; columns the points are already drawn at. The default also maps the
;; third column, `:bed`, to `:color`. Every layer of the pose reads
;; that mapping, the trend line among them, so the points are colored
;; by bed and there is one trend line per bed:

(def seedlings
  {:day [1 2 3 4 5 6 1 2 3 4 5 6]
   :height [2.0 3.1 3.9 5.2 6.1 6.8 1.5 2.1 2.4 3.3 3.6 4.4]
   :bed ["north" "north" "north" "north" "north" "north"
         "south" "south" "south" "south" "south" "south"]})

(-> seedlings
    pj/lay-point
    (pj/lay-smooth :day :height))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 12 (:points s))
                                (= 2 (:lines s))
                                (some #{"north"} (:texts s))
                                (= :bed (:color (:mapping (pj/infer-mapping v)))))))])

;; A later layer naming one of the two columns leaves the points as
;; they were drawn too. Here a rug marks each `:day` along the x axis:

(-> seedlings
    pj/lay-point
    (pj/lay-rug :day))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 12 (:points s))
                                (= 12 (:lines s))
                                (some #{"north"} (:texts s)))))])

;; A later layer naming other columns leaves the points where they were
;; too: the trend line below names `:height` and `:day` the other way
;; round, and the points stay at `:day` against `:height`, colored by
;; bed. The trend line is drawn on the same panel, so each axis is
;; titled by both of the columns drawn on it:

(-> seedlings
    pj/lay-point
    (pj/lay-smooth :height :day))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)
                               [points line] (:layers (pj/draft v))]
                           (and (= 12 (:points s))
                                (some #{"north"} (:texts s))
                                (= [:day :height :bed] ((juxt :x :y :color) points))
                                (= [:height :day] ((juxt :x :y) line)))))])

;; Where the first layer names its columns, no column is read by
;; default, and a layer added after it names no color either:

(-> seedlings
    (pj/lay-point :day :height)
    pj/lay-smooth)

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 12 (:points s))
                                (= 1 (:lines s))
                                (not (some #{"north"} (:texts s)))
                                (nil? (:mapping (pj/infer-mapping v))))))])

;; ### 4+ columns
;;
;; With four or more columns there is no unambiguous default, so
;; no column is read from the data. `(pj/lay-point data)` and
;; `(pj/pose data)` both build a pose with the data attached and no
;; column named, and a later step may name the columns:
;; `(pj/pose pose :col-a :col-b)` after either call, or
;; `(pj/lay-point pose :col-a :col-b)` after `(pj/pose data)`. After
;; `(pj/lay-point data)`, a second layer naming the columns also gives
;; the first layer its columns (Rule LP6 in
;; [Pose Rules](./plotje_book.pose_rules.html)), so the points are
;; drawn twice. A pose
;; drawn while a layer still has no column reports an error that names
;; the layer and lists the columns of the data:

(try
  (-> (rdatasets/datasets-iris)
      pj/lay-point
      pj/plan)
  (catch Exception e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (and (re-find #"this layer has no column on :x or :y" msg)
                 (re-find #"Available columns:" msg)))])

;; When you provide explicit columns, inference is skipped:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :petal-length :petal-width {:color :species}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; ## Plotje Column Types
;;
;; Once columns are selected, the next step is determining the Plotje
;; column type of each column -- **numerical**, **categorical**, or
;; **temporal**.
;; This determines the scale type, domain, tick style, and the
;; default mark.
;;
;; The Plotje column type is read from the tech.ml.dataset column dtype
;; -- the element type tech.ml.dataset gives the column -- and from no
;; value of it. A column whose tech.ml.dataset column dtype is an
;; integer, floating-point or `:decimal` dtype is numerical. A column of
;; `LocalDate`, `LocalDateTime`, `Instant` or `ZonedDateTime` values is
;; temporal, which is numerical with calendar-aware ticks. Every other
;; tech.ml.dataset column dtype is categorical, `:object` included -- so
;; a column of Clojure ratios is categorical although its values are
;; numbers.
;; [Column Types](./plotje_book.column_types.html#how-the-tech.ml.dataset-column-dtype-decides-the-plotje-column-type)
;; prints the Plotje column type of every tech.ml.dataset column dtype,
;; from `pj/dtype-column-types`.
;;
;; A categorical column produces a band scale with string domain values.
;; Compare:

(def animals
  {:animal ["cat" "dog" "bird" "fish"]
   :count [12 8 15 5]})

(def bar-pose
  (-> animals
      (pj/lay-bar :animal :count)))

bar-pose

(kind/test-last
 [(fn [v]
    (let [p (-> bar-pose
                pj/plan
                :panels
                first)]
      (and (= 4 (:polygons (pj/svg-summary v)))
           (= ["cat" "dog" "bird" "fish"] (:x-domain p))
           (true? (:categorical? (:x-ticks p))))))])

;; The x-axis lays out the four animal names in order of appearance
;; -- strings, treated as a categorical band scale. The y-axis starts
;; at zero because this is a bar chart.

;; ### Temporal columns
;;
;; A temporal column is converted to epoch-milliseconds -- one number
;; per value -- before any scale is built. Clojure's `#inst` reader
;; literal gives `java.util.Date` values, which tech.ml.dataset stores
;; with the tech.ml.dataset column dtype `:object`, drawn as categories; the examples here
;; convert them to `Instant` as they are written, as
;; [Change Over Time](./plotje_book.change_over_time.html#dates-on-the-x-axis)
;; shows.

(def temporal-pose
  (-> {:date (mapv #(.toInstant %) [#inst "2024-01-01" #inst "2024-06-01" #inst "2024-12-01"])
       :val [10 25 18]}
      (pj/lay-point :date :val)))

temporal-pose

(kind/test-last
 [(fn [v]
    (let [p (-> v
                pj/plan
                :panels
                first)]
      (and (= {:type :linear} (:x-scale p))
           (= 2 (count (:x-domain p)))
           (every? number? (:x-domain p))
           (= 6 (count (:values (:x-ticks p))))
           (= 6 (count (:labels (:x-ticks p))))
           (= "Jan 2024" (first (:labels (:x-ticks p)))))))])

;; The axis reads as dates. The plan underneath it holds none: the
;; scale is an ordinary `:linear` one, the domain is a pair of
;; epoch-millisecond numbers, and only the tick labels are
;; calendar-aware. This is what the type table above means by
;; "numerical, with calendar-aware ticks" -- it describes the scaling,
;; not the display.

;; A tick is labelled at the granularity of the calendar unit it steps
;; by, and no finer: ticks a year apart carry the year alone, and ticks
;; a month apart carry the month, with the year beside it once the axis
;; covers about a year -- the point past which the month alone stops
;; saying which one. The same two-point layer over three spans gives
;; clock time, weekday and hour, and year:

(pj/arrange
 [(-> {:when (mapv #(.toInstant %) [#inst "2024-01-15T00:00" #inst "2024-01-15T06:00"]) :level [1 2]}
      (pj/lay-point :when :level)
      (pj/options {:title "Six hours"}))
  (-> {:when (mapv #(.toInstant %) [#inst "2024-01-15" #inst "2024-01-18"]) :level [1 2]}
      (pj/lay-point :when :level)
      (pj/options {:title "Three days"}))
  (-> {:when (mapv #(.toInstant %) [#inst "2015-01-15" #inst "2024-01-15"]) :level [1 2]}
      (pj/lay-point :when :level)
      (pj/options {:title "Nine years"}))]
 {:cols 1 :height 700})

(kind/test-last
 [(fn [v]
    (let [[six-hours three-days nine-years]
          (mapv #(-> %
                     :plan
                     :panels
                     first
                     :x-ticks
                     :labels)
                (:sub-plots (pj/plan v)))]
      (and (every? #(re-matches #"\d{2}:\d{2}" %) six-hours)
           (every? #(re-matches #"[A-Z][a-z]{2} \d{2}:\d{2}" %) three-days)
           (every? #(re-matches #"\d{4}" %) nine-years)
           ;; backs "one tick per year" in the prose below
           (= 9 (count nine-years))
           ;; backs the twelve-month and the weekly axis in the prose below
           (= ["Jan 2024" "Mar 2024" "May 2024" "Jul 2024" "Sep 2024" "Nov 2024"]
              (-> temporal-pose
                  pj/plan
                  :panels
                  first
                  :x-ticks
                  :labels))
           (= ["Jan-15" "Jan-22" "Jan-29" "Feb-05" "Feb-12" "Feb-19"]
              (-> {:when (mapv #(.toInstant %) [#inst "2024-01-15" #inst "2024-02-24"]) :level [1 2]}
                  (pj/lay-point :when :level)
                  pj/plan
                  :panels
                  first
                  :x-ticks
                  :labels)))))])

;; The tick values sit on the calendar as well as the labels do, at
;; every resolution. The step is a round number of years, months,
;; weeks, days, hours, minutes or seconds, and each tick lands on a
;; multiple of that step counted from the calendar rather than from the
;; first value: the nine-year axis above carries one tick per year, and
;; the twelve-month axis at the top of this section carries one every
;; two months, beginning in January. A weekly axis lands on Mondays.

;; ### Overriding inferred types with `:x-type` / `:y-type`
;;
;; Sometimes a numeric column holds categories -- for example,
;; hours of the day, years, or subject IDs. Inference treats a column
;; of numbers as numerical, but you may want discrete categorical
;; bands. Write `:x-type :categorical` (or `:y-type`) in the pose's or
;; the layer's mapping to override:

(def hour-bar-pose
  (-> {:hour [9 10 11 12] :count [5 8 12 7]}
      (pj/lay-bar :hour :count {:x-type :categorical})))

hour-bar-pose

(kind/test-last
 [(fn [v]
    (and (= 4 (:polygons (pj/svg-summary v)))
         (= ["9" "10" "11" "12"]
            (-> hour-bar-pose
                pj/plan
                :panels
                first
                :x-domain))
         ;; Without the override: four bars on a numerical axis, ticked
         ;; once per hour.
         (let [plain (pj/lay-bar {:hour [9 10 11 12] :count [5 8 12 7]} :hour :count)
               ticks (-> plain
                         pj/plan
                         :panels
                         first
                         :x-ticks)]
           (and (= 4 (:polygons (pj/svg-summary plain)))
                (false? (:categorical? ticks))
                (= ["9" "10" "11" "12"]
                   (:labels ticks))))
         ;; With hour 11 missing: a gap at 11 on the numerical axis, and
         ;; three adjacent bands with the override.
         (let [gappy {:hour [9 10 12] :count [5 8 7]}]
           (and (= ["9" "10" "11" "12"]
                   (-> (pj/lay-bar gappy :hour :count)
                       pj/plan
                       :panels
                       first
                       :x-ticks
                       :labels))
                (= ["9" "10" "12"]
                   (-> (pj/lay-bar gappy :hour :count {:x-type :categorical})
                       pj/plan
                       :panels
                       first
                       :x-domain))))))])

;; Four bars at discrete hour bands. Without the override the bars are
;; drawn along a numerical axis, where an hour missing from the data
;; leaves a gap at its place; with the override, the column is read as
;; categorical (values cast to strings for display), and each hour in
;; the data gets a band of its own, side by side. The same override
;; exists for `:y-type` and for `:color-type` (see the Grouping section
;; below for a `:color-type` example).

;; ## Aesthetic Resolution
;;
;; The `:color` parameter does different things depending on
;; what you pass: a column reference or a written value. Other
;; aesthetics, such as `:size` and `:shape`, are read in the same two
;; ways.

;; ### Column reference -- colored by palette

(def colored-pose
  (-> {:dose [1 2 3 4 5 6]
       :response [3 5 4 7 6 8]
       :g ["a" "a" "a" "b" "b" "b"]}
      (pj/lay-point :dose :response {:color :g})))

colored-pose

(kind/test-last
 [(fn [v]
    (let [plan (pj/plan colored-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 6 (:points (pj/svg-summary v)))
           (= 2 (count (:groups layer)))
           (some? (:legend plan))
           (= 100 (get-in plan [:layout :legend-w])))))])

;; The categorical column `:g` splits the data into two groups, each
;; with its own color drawn from the palette. A legend appears on the
;; right (100 drawing units wide) and the panel shrinks to make room.
;;
;; [Categorical color implies grouping](#categorical-color-implies-grouping)
;; below explains why a categorical color column creates groups while a
;; numeric color column does not.

;; ### Fixed color string -- single color, no legend

(def fixed-color-pose
  (-> small-sample
      (pj/lay-point :hours :score {:color "#E74C3C"})))

fixed-color-pose

(kind/test-last
 [(fn [v]
    (let [plan (pj/plan fixed-color-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)
          c (:color (first (:groups layer)))]
      (and (= 5 (:points (pj/svg-summary v)))
           (nil? (:legend plan))
           (zero? (get-in plan [:layout :legend-w]))
           (= 1 (count (:groups layer)))
           (= [(/ 231.0 255.0)
               (/ 76.0 255.0)
               (/ 60.0 255.0)
               1.0]
              c))))])

;; A written hex string maps every point to that single color: no
;; grouping, no legend, no legend strip. The hex was parsed into the
;; RGBA tuple `[0.906 0.298 0.235 1.0]`.

;; ### Named colors and string disambiguation
;;
;; CSS color names like `"red"` and `"steelblue"` also work as
;; fixed colors:

(-> small-sample
    (pj/lay-point :hours :score {:color "steelblue"}))

(kind/test-last [(fn [v] (= 5 (:points (pj/svg-summary v))))])

;; `:color` also accepts column names (like `"species"` or
;; `:species`), so `"red"` could mean the column `red` or the color
;; red.
;;
;; The rule is: **check the dataset first**. If the value names a
;; column of the layer's data, it is a column reference. Otherwise it
;; is read as a color, if it names one.
;;
;; Here is the full resolution order for a `:color` value:
;;
;; 1. If it names a dataset column, it is a column reference (grouping)
;; 2. If it starts with `#` and parses as hex, it is that color
;;    (`"#E74C3C"`, `"#F00"`)
;; 3. If it is a CSS color name, it is that color -- as a string
;;    (`"red"`, `"steelblue"`) or as a keyword (`:red`, `:steelblue`)
;; 4. Otherwise, error. For a string the error names both readings,
;;    since a hex code written without its `#` arrives that way. For a
;;    keyword the error names only the missing column: a keyword naming a
;;    color would have been drawn at step 3, so the only reading left
;;    to name is the column.
;;
;; A keyword and a string go through the same two checks, in the same
;; order. Matching is strict: `:species` finds a keyword-named column
;; and `"species"` finds a string-named one. The errors for the two
;; differ in how much they say.
;;
;; Hex without its `#` is **not** a color. Clojure2D reads a bare `abc`
;; as `#aabbcc`, which would make `"face"` and `"fff"` colors -- far
;; likelier mistyped column names. Write the `#`.
;;
;; In practice, ambiguity is rare. Column names like `"species"` or
;; `"temperature"` are not valid CSS colors, and color names like
;; `"red"` are unlikely column names. When true ambiguity exists, say
;; which you mean: `{:color {:column "red"}}` reads the column and
;; `{:color {:value "red"}}` draws the color.

;; `"red"` is a fixed color when the dataset has no `red` column:

(def red-color-pose
  (-> small-sample
      (pj/lay-point :hours :score {:color "red"})))

red-color-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan red-color-pose)
          c (:color (first (:groups (-> plan
                                        :panels
                                        first
                                        :layers
                                        first))))]
      (and (nil? (:legend plan))
           (> (first c) 0.9)
           ;; The resolution order above, on data without and with a
           ;; `red` column.
           (let [color-of (fn [color]
                            (-> small-sample
                                (pj/lay-point :hours :score {:color color})
                                pj/plan
                                :panels
                                first
                                :layers
                                first
                                :groups
                                first
                                :color))
                 message (fn [color]
                           (try (color-of color)
                                (catch Exception e (ex-message e))))
                 group-count (fn [data color]
                               (-> data
                                   (pj/lay-point {:x (first (keys data))
                                                  :y (second (keys data))
                                                  :color color})
                                   pj/plan
                                   :panels
                                   first
                                   :layers
                                   first
                                   :groups
                                   count))
                 by-string (array-map "a" [1 2] "b" [1 2] "red" ["p" "q"])
                 by-keyword (array-map :a [1 2] :b [1 2] :red ["p" "q"])]
             (and (= [1.0 0.0 0.0 1.0] (color-of "#F00") (color-of "red") (color-of :red))
                  (every? #(re-find #"not found in dataset.*not a color either" (message %))
                          ["face" "fff" "E74C3C"])
                  (re-find #"not found in dataset" (message :nosuch))
                  (not (re-find #"not a color" (message :nosuch)))
                  (= 2 (group-count by-string "red"))
                  (= 1 (group-count by-string :red))
                  (= 2 (group-count by-keyword :red))
                  (= 1 (group-count by-keyword "red"))
                  (= 2 (group-count by-string {:column "red"}))
                  (= 1 (group-count by-string {:value "red"})))))))])

;; No legend, points drawn red -- treated as a fixed color, not a
;; column.

;; ### No color -- default gray

;; The Worked Example at the top of the chapter shows this case:
;; with no `:color` mapping, all points render in the default dark
;; gray (`#333`) and no legend appears.

;; ## Grouping
;;
;; The colored examples above all rest on the same concept:
;; **grouping** controls how data is split into independent subsets.
;; Each group gets its own visual elements -- its own set of points,
;; its own regression line, its own density curve, its own bar in a
;; dodged layout.
;;
;; Grouping can be **derived** (from a categorical `:color` mapping)
;; or **explicit** (via the `:group` aesthetic).

;; ### Categorical color implies grouping
;;
;; When `:color` maps to a categorical column (as with `colored-pose`
;; above), the data is split into one group per category. Each group
;; gets a distinct palette color and a legend entry:

colored-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan colored-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 2 (count (:groups layer)))
           (= ["a" "b"] (mapv :label (:groups layer)))
           (some? (:legend plan)))))])

;; Two groups, two legend entries -- one per category in `:g`.

;; This is the column read through its scale. A column drawn as it
;; stands -- `{:color {:column :hex :scale false}}` -- holds colors
;; rather than data, so no categories come out of it and the rows are
;; not split:

(-> {:dose [1 2 3] :response [4 5 6] :hex ["#EE7733" "#AA3377" "#000000"]}
    (pj/lay-point :dose :response {:color {:column :hex :scale false}}))

(kind/test-last
 [(fn [fr]
    (let [layer (-> fr
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 1 (count (:groups layer)))
           (= 3 (count (:colors (first (:groups layer))))))))])

;; One group, and three colors on it -- one per row. See
;; [Specifying Aesthetics](./plotje_book.specifying_aesthetics.html#a-drawn-column-does-not-group).

;; ### Numeric color does not create groups
;;
;; When `:color` maps to a numerical column, data is NOT split.
;; Instead, each mark drawn once per row takes its own color from a
;; continuous gradient. There is one group, and the legend is continuous
;; with 20 pre-computed color stops.

(def numeric-color-pose
  (-> {:dose [1 2 3 4 5]
       :response [2 4 3 5 4]
       :val [10 20 30 40 50]}
      (pj/lay-point :dose :response {:color :val})))

numeric-color-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan numeric-color-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 1 (count (:groups layer)))
           (= :continuous (:type (:legend plan)))
           (= 20 (count (:stops (:legend plan)))))))])

;; A single group with a continuous legend of 20 color stops -- the
;; color is a visual encoding, not a grouping variable.

;; ### Overriding color type with `:color-type`
;;
;; Sometimes a numeric column holds categorical identifiers -- for
;; example, subject IDs in a repeated-measures study. Inference
;; treats numeric columns as continuous, but you want discrete
;; groups. Setting `:color-type :categorical` overrides this so
;; the column is treated as categorical despite its numeric
;; tech.ml.dataset column dtype.

(def study-data
  {:subject [1 1 1 2 2 2 3 3 3]
   :day     [1 2 3 1 2 3 1 2 3]
   :score   [5 7 6 3 4 5 8 9 7]})

;; Without override -- one group. A line is drawn once per group, so
;; it takes one color and does not follow the column as a gradient,
;; though the legend shows one; Plotje prints a warning saying so:

(def study-continuous-pose
  (-> study-data
      (pj/lay-line :day :score {:color :subject})))

study-continuous-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan study-continuous-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 1 (count (:groups layer)))
           (= :continuous (:type (:legend plan))))))])

;; With `:color-type :categorical` -- three groups, one per subject:

(def study-categorical-pose
  (-> study-data
      (pj/lay-line :day :score {:color :subject
                                :color-type :categorical})))

study-categorical-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan study-categorical-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 3 (count (:groups layer)))
           (= 3 (count (:entries (:legend plan)))))))])

;; The same data, the same columns -- but `:color-type :categorical`
;; changes inference from "one gradient" to "three distinct groups."
;; This affects grouping, line splitting, legend style, and palette
;; assignment. The rendered plots differ:

(-> {:subject [1 1 1 2 2 2 3 3 3]
     :day     [1 2 3 1 2 3 1 2 3]
     :score   [5 7 6 3 4 5 8 9 7]}
    (pj/lay-line :day :score {:color :subject
                              :color-type :categorical})
    pj/lay-point
    (pj/options {:title "Scores by Subject (categorical override)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:lines s))
                                (pos? (:points s)))))])

;; ### Explicit grouping with `:group`
;;
;; The `:group` aesthetic splits data into groups without
;; assigning distinct colors or creating a legend. This is useful
;; when you want per-group statistics but uniform appearance.

(def grouped-data
  {:dose [1 2 3 4 5 6]
   :response [3 5 4 7 6 8]
   :g ["a" "a" "a" "b" "b" "b"]})

(def explicit-group-pose
  (-> grouped-data
      (pj/lay-point :dose :response {:group :g})))

explicit-group-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan explicit-group-pose)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 2 (count (:groups layer)))
           (nil? (:legend plan)))))])

;; Two groups, but no legend and no color differentiation.
;; Use `:group` when you need separate statistical fits but
;; want a uniform visual style.

;; ### What grouping affects
;;
;; Grouping determines how statistical transformations operate.
;; Without grouping, `(pj/lay-smooth {:stat :linear-model})` fits one
;; regression line through all the data. With grouping, it fits one
;; line per group.

;; One regression line -- no grouping:

(-> grouped-data
    (pj/pose :dose :response)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 6 (:points s))
                                (= 1 (:lines s)))))])

;; Two regression lines -- grouped by color:

(-> grouped-data
    (pj/pose :dose :response {:color :g})
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 6 (:points s))
                                (= 2 (:lines s)))))])

;; The same applies to other statistics: density curves, LOESS
;; smoothers, boxplots, and dodge/stack positioning all operate
;; per group.

;; ## Layer Type
;;
;; When you use `pj/pose` without an explicit `pj/lay-*` call,
;; Plotje infers the **layer type** -- a mark + stat bundle --
;; from the Plotje column types of the referenced columns.
;;
;; ### Single-column cases
;;
;; | Plotje column type | Inferred | Mark + stat |
;; |:------------|:---------|:------------|
;; | numerical | histogram | `:bar` + `:bin` |
;; | temporal | histogram (over epoch-ms, with calendar-aware ticks) | `:bar` + `:bin` |
;; | categorical | bar chart of category counts | `:rect` + `:count` |
;;
;; ### Two-column cases
;;
;; | x type | y type | Inferred | Mark + stat |
;; |:-------|:-------|:---------|:------------|
;; | numerical | numerical | scatter | `:point` + `:identity` |
;; | temporal | numerical | time-series line | `:line` + `:identity` |
;; | categorical | numerical | boxplot (vertical) | `:boxplot` + `:boxplot` |
;; | numerical | categorical | boxplot (horizontal) | `:boxplot` + `:boxplot` |
;; | the same column on both axes | | what the column draws alone: a histogram for a numerical or temporal column, a bar chart of counts for a categorical column | as in the single-column table |
;; | any other pair | | scatter (fallback) | `:point` + `:identity` |
;;
;; A temporal column is read as a numerical column here, so a
;; categorical column against a temporal column is a boxplot too, and
;; two temporal columns, or a numerical column on `:x` against a
;; temporal one on `:y`, are a scatter. The pair that falls back to a
;; scatter is two categorical columns. It is rarer in practice, and
;; giving it a dedicated inference is deferred. You can always override with
;; an explicit `pj/lay-*` call; the inferred layer type is only a
;; default.
;;
;; When you use `pj/lay-point`, `pj/lay-histogram` or another layer function, the layer
;; type's stat takes precedence -- column-type inference is bypassed.
;;
;; One numerical column named on both axes draws its histogram:

(-> small-sample
    (pj/pose :hours :hours))

(kind/test-last
 [(fn [v]
    (let [mark-of (fn [pose] (-> pose
                                 pj/plan
                                 :panels
                                 first
                                 :layers
                                 first
                                 :mark))
          dates {:t (mapv #(.toInstant %) [#inst "2024-01-01" #inst "2024-02-01" #inst "2024-03-01"])
                 :u (mapv #(.toInstant %) [#inst "2023-01-01" #inst "2023-02-01" #inst "2023-03-01"])
                 :c ["a" "b" "a"]
                 :k ["p" "q" "q"]}]
      (and (= :bar (mark-of v))
           (= :rect (mark-of (pj/pose animals :animal :animal)))
           ;; Explicit layers keep their own stat.
           (= 5 (:points (pj/svg-summary (pj/lay-point small-sample :hours :hours))))
           (= :rect (mark-of (pj/lay-bar animals :animal :animal)))
           ;; The fallback table above.
           (= :boxplot (mark-of (pj/pose dates :t :c)))
           (= :boxplot (mark-of (pj/pose dates :c :t)))
           (= :point (mark-of (pj/pose dates :c :k)))
           (= :point (mark-of (pj/pose dates :t :u))))))])

;; An explicit `pj/lay-point` with one column on both axes still draws
;; the points, and `pj/lay-bar` with one categorical column on both
;; axes counts that column.

;; Under a facet over columns, as in `pj/matrix`, each panel that no
;; layer draws takes the layer type inferred from its own columns. So
;; the diagonal of a scatter plot matrix, where a column meets itself,
;; draws that column's histogram, and the other panels draw scatters:

(-> (rdatasets/datasets-iris)
    (pj/matrix [:sepal-length :sepal-width]))

(kind/test-last
 [(fn [v]
    (= [[:bar] [:point] [:point] [:bar]]
       (mapv #(mapv :mark (-> %
                              :plan
                              :panels
                              first
                              :layers))
             (:sub-plots (pj/plan v)))))])

;; `pj/elaborate` writes these choices into the pose, as the `pj/lay-*`
;; functions write them: one histogram layer and one point layer, each
;; drawn in the cells for which Plotje chose that layer type.

(-> (rdatasets/datasets-iris)
    (pj/matrix [:sepal-length :sepal-width])
    pj/elaborate
    :layers)

(kind/test-last
 [(fn [layers]
    (= [{:layer-type :histogram} {:layer-type :point}] layers))])

;; A layer added to the matrix without `pj/elaborate` takes the place of
;; the chosen layers in the panels it is drawn in. A layer added after `pj/elaborate`
;; is drawn on the same panels as the chosen layers ([Core
;; Concepts](./plotje_book.core_concepts.html#keeping-the-chosen-layers)
;; shows this on a single pose). So a scatter plot matrix of numerical
;; columns with regression lines is written as `pj/elaborate` followed
;; by the smooth, which draws from two columns and so is drawn only in
;; the panels off the diagonal. Writing `pj/lay-point` in place of `pj/elaborate` --
;; the spelling a ggplot2 user knows from `geom_point() + geom_smooth()`
;; -- draws the same plot: the points are drawn in the panels off the
;; diagonal, and Plotje still chooses histograms for the panels on the
;; diagonal.

(-> (rdatasets/datasets-iris)
    (pj/matrix [:sepal-length :sepal-width])
    pj/elaborate
    (pj/lay-smooth {:stat :linear-model}))

(kind/test-last
 [(fn [v]
    (and (= {:panels 4 :lines 2}
            (select-keys (pj/svg-summary v) [:panels :lines]))
         ;; the spelling with pj/lay-point draws the same plot
         (= (pj/plot v)
            (pj/plot (-> (rdatasets/datasets-iris)
                         (pj/matrix [:sepal-length :sepal-width])
                         pj/lay-point
                         (pj/lay-smooth {:stat :linear-model}))))))])
;;
;; A single numerical column produces a histogram:

(def hist-pose
  (-> small-sample
      (pj/pose :hours)))

hist-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> hist-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (pos? (:polygons (pj/svg-summary v)))
           (= :bar (:mark layer)))))])

;; The inferred layer is a histogram -- a `:bar` mark fed by the
;; `:bin` stat, so the data is binned into rectangles before
;; rendering.

;; A single temporal column also becomes a histogram, binned over
;; epoch-milliseconds with calendar-aware tick labels:

(def temporal-hist-pose
  (-> {:date (mapv #(.toInstant %) [#inst "2024-01-01" #inst "2024-02-01" #inst "2024-03-01"
                                    #inst "2024-04-01" #inst "2024-05-01"])}
      (pj/pose :date)))

temporal-hist-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> temporal-hist-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (pos? (:polygons (pj/svg-summary v)))
           (= :bar (:mark layer)))))])

;; A single categorical column produces a bar chart of counts:

(def count-pose
  (-> animals
      (pj/pose :animal)))

count-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> count-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 4 (:polygons (pj/svg-summary v)))
           (= :rect (:mark layer)))))])

;; The inferred layer uses a `:rect` mark fed by the `:count` stat,
;; which tallied each of the 4 categories.

;; A single column written on `:y` rather than `:x` gets the same layer,
;; drawn on its side: the categories run up the y axis and the counts
;; along the x axis.

(def count-pose-on-y
  (-> animals
      (pj/pose {:y :animal})))

count-pose-on-y

(kind/test-last
 [(fn [v]
    (let [plan (pj/plan count-pose-on-y)
          layer (-> plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 4 (:polygons (pj/svg-summary v)))
           (= :rect (:mark layer))
           (= "animal" (:y-label plan)))))])

;; A layer written with `pj/lay-*` on such a pose is drawn on its side
;; too, where its layer type draws from one column -- a histogram, a
;; density, a rug or a bar. A layer type that draws only from two
;; columns, such as a scatter, needs an `:x`: on data of two or three
;; columns it takes the first column nothing names, so
;; `(pj/lay-point animals {:y :count})` draws `:count` against
;; `:animal`, and on wider data it reports an error naming the missing
;; `:x`. The
;; [Layer Types](./plotje_book.layer_types.html#columns-a-layer-type-draws-from)
;; chapter lists how many columns each layer type draws from.

(-> animals
    (pj/lay-point {:y :count}))

(kind/test-last
 [(fn [v]
    (let [plan (pj/plan v)]
      (and (= "animal" (:x-label plan))
           (= "count" (:y-label plan))
           (= 4 (:points (pj/svg-summary v))))))])

;; The column can be named on the layer in place of the pose. Where
;; every layer of the pose draws from one column and none names an
;; `:x`, the pose is drawn on its side, as `count-pose-on-y` above is:

(-> animals
    (pj/lay-bar {:y :animal}))

(kind/test-last
 [(fn [v]
    (let [plan (pj/plan v)]
      (and (= "animal" (:y-label plan))
           (= (:polygons (pj/svg-summary count-pose-on-y))
              (:polygons (pj/svg-summary v))))))])

;; Two numerical columns produce a scatter (the chapter's opening
;; `scatter-pose` is such a pose):

(def num-num-pose
  (-> small-sample (pj/pose :hours :score)))

num-num-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> num-num-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 5 (:points (pj/svg-summary v)))
           (= :point (:mark layer)))))])

;; A temporal x with a numerical y infers a time-series line. The line
;; joins the points in order of their dates, so the rows need not be
;; sorted first:

(def ts-line-pose
  (-> {:date (mapv #(.toInstant %) [#inst "2024-03-01" #inst "2024-01-01" #inst "2024-02-01"])
       :val  [18 10 25]}
      (pj/pose :date :val)))

ts-line-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> ts-line-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (= 1 (:lines (pj/svg-summary v)))
           (= :line (:mark layer))
           ;; The same plot as from sorted rows.
           (= (pj/plot v)
              (-> {:date (mapv #(.toInstant %) [#inst "2024-01-01" #inst "2024-02-01" #inst "2024-03-01"])
                   :val  [10 25 18]}
                  (pj/pose :date :val)
                  pj/plot)))))])

;; A categorical x with a numerical y infers a boxplot -- the default
;; for summarizing a distribution across groups:

(def boxplot-pose
  (-> {:species ["a" "a" "a" "b" "b" "b" "c" "c" "c"]
       :val     [8  10  12  18  20  22  14  15  17]}
      (pj/pose :species :val)))

boxplot-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> boxplot-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (pos? (:lines (pj/svg-summary v)))
           (= :boxplot (:mark layer))
           (= 3 (count (:boxes layer))))))])

;; A numerical x with a categorical y infers a horizontal boxplot --
;; the same summary laid out with the category axis on y:

(def horizontal-boxplot-pose
  (-> {:val     [8  10  12  18  20  22  14  15  17]
       :species ["a" "a" "a" "b" "b" "b" "c" "c" "c"]}
      (pj/pose :val :species)))

horizontal-boxplot-pose

(kind/test-last
 [(fn [v]
    (let [layer (-> horizontal-boxplot-pose
                    pj/plan
                    :panels
                    first
                    :layers
                    first)]
      (and (pos? (:lines (pj/svg-summary v)))
           (= :boxplot (:mark layer))
           (= 3 (count (:boxes layer))))))])

;; ## Domains
;;
;; Numerical domains extend 5% beyond the data's extent so points
;; aren't clipped at the edges.

scatter-pose

(kind/test-last
 [(fn [_]
    (let [p (-> scatter-pose
                pj/plan
                :panels
                first)]
      (and (== 0.8 (first (:x-domain p)))
           (== 5.2 (second (:x-domain p))))))])

;; The x-domain is `[0.8, 5.2]` -- the data's extent `[1.0, 5.0]` plus
;; 0.2 padding on each side (5% of the data's span, 4.0).
;;
;; The domain follows the data, so an axis reaches zero only where the
;; data does. Two settings say otherwise: `:include` names a value the
;; axis has to reach, which is how zero gets onto it, and `:domain`
;; replaces the extent outright. Scales works through
;; [the first](./plotje_book.scales.html#making-an-axis-reach-a-value)
;; and [the second](./plotje_book.scales.html#on-an-axis-a-view-window).
;;
;; Special domain rules apply in certain contexts:
;;
;; Bar charts include zero on the value axis unless a `:domain` is
;; written for it -- for these vertical bars, that is the y-domain. A
;; logarithmic axis has no zero, so there every mark measured from zero
;; -- a bar, a histogram, an area, a lollipop -- starts at the bottom of
;; the panel, just below the smallest value the layer draws, as
;; [Log-Scale Histogram](./plotje_book.distributions.html#log-scale-histogram)
;; shows:

bar-pose

(kind/test-last
 [(fn [_]
    (let [p (-> bar-pose
                pj/plan
                :panels
                first)]
      (<= (first (:y-domain p)) 0)))])

(kind/test-last
 [(fn [_]
    ;; a written domain is kept, zero or not
    (= [5 40] (-> bar-pose
                  (pj/scale :y {:domain [5 40]})
                  pj/plan
                  :panels
                  first
                  :y-domain)))])

(kind/test-last
 [(fn [_]
    ;; On a log axis, each mark measured from zero starts below its
    ;; smallest value and above zero: a value bar, a counting bar, a
    ;; histogram, an area and a lollipop.
    (let [data {:day ["mon" "tue" "mon"] :n [1 2 3] :v [2 3 4]}
          lowest (fn [pose]
                   (-> pose
                       (pj/scale :y :log)
                       pj/plan
                       :panels
                       first
                       :y-domain
                       first))]
      (every? (fn [[pose smallest]]
                (< 0 (lowest pose) smallest))
              [[(pj/lay-bar data :day :v) 2]
               [(pj/lay-bar data :day) 1]
               [(pj/lay-histogram {:x [1 2 2 3 3 3 4 4 4 4]} {:bins 4}) 1]
               [(pj/lay-area data :n :v) 2]
               [(pj/lay-lollipop data :day :v) 2]])))])

;; Percentage-filled layers normalize the y-domain to `[0.0, 1.0]`:

(def fill-pose
  (-> {:x ["a" "a" "b" "b"]
       :g ["m" "n" "m" "n"]}
      (pj/lay-bar :x {:position :fill :color :g})))

fill-pose

(kind/test-last
 [(fn [_]
    (let [d (:y-domain (-> fill-pose
                           pj/plan
                           :panels
                           first))]
      (and (== 0.0 (first d))
           (== 1.0 (second d)))))])

;; The y-domain is exactly `[0.0, 1.0]` -- each category sums to 100%.

;; Multi-layer plots merge domains across layers -- see
;; "Multi-Layer Plots" below.

;; ## Ticks
;;
;; Once domains are computed, Plotje selects "nice" round tick
;; values. The logic depends on the scale type:
;;
;; - **Linear** -- ticks at round intervals (1, 2, 5, 10, 20, ...).
;;   Where every value the axis reads is a whole number, so are the
;;   ticks: a column of 0, 1, 2 and 3 is ticked 0, 1, 2, 3 rather than at
;;   the halves the interval rule would otherwise reach for on so short a
;;   span. A bar along a numerical axis counts at the value it stands
;;   at, not at its two edges, so the bars at hours 9 to 12 above are
;;   ticked once per hour. Panels that share an axis, in a facet or an
;;   arrangement, are ticked alike: at whole numbers only where every
;;   panel sharing the axis holds whole numbers
;; - **Log** -- 1-2-5 nice numbers: powers of 10 when at least three
;;   of them fall inside the domain, otherwise intermediates at 1-2-5
;;   or 1-2-3-5 multiples per decade
;; - **Categorical** -- tick at each category, in order of appearance
;; - **Temporal** -- calendar-aware snapping (year, month, day, hour)
;;   with adaptive formatting
;;
;; Linear ticks for the scatter example. Its `:x` is 1, 2, 3, 4, 5 and
;; its `:y` runs 2.1 to 5.2, so the two axes are ticked differently
;; from one another on almost the same span:

scatter-pose

(kind/test-last
 [(fn [_]
    (let [p (-> scatter-pose
                pj/plan
                :panels
                first)]
      (and (= [1.0 2.0 3.0 4.0 5.0] (:values (:x-ticks p)))
           (= ["1" "2" "3" "4" "5"] (:labels (:x-ticks p)))
           (= ["2.0" "2.5" "3.0" "3.5" "4.0" "4.5" "5.0"]
              (:labels (:y-ticks p))))))])

;; Five whole ticks along x, where the values are whole; seven ticks at
;; half intervals along y, where they are not.

(kind/test-last
 ;; Panels sharing an axis are ticked alike: one panel of whole numbers
 ;; beside one of fractions gives both the same ticks.
 [(fn [_]
    (let [panels (-> {:a [1 2 3 1.5 2.5 3.5] :b [1 2 3 1 2 3] :g ["p" "p" "p" "q" "q" "q"]}
                     (pj/lay-point :a :b)
                     (pj/facet :g)
                     pj/plan
                     :panels)
          labels (mapv #(-> %
                            :x-ticks
                            :labels)
                       panels)]
      (and (apply = labels)
           (some #(re-find #"\." %) (first labels)))))])
;;
;; Log ticks for a multi-decade range:

(def log-scale-pose
  (-> {:x [0.1 1.0 10.0 100.0 1000.0]
       :y [5 10 15 20 25]}
      (pj/lay-point :x :y)
      (pj/scale :x :log)))

log-scale-pose

(kind/test-last
 [(fn [_]
    (let [p (-> log-scale-pose
                pj/plan
                :panels
                first)]
      (and (= [0.1 1.0 10.0 100.0 1000.0] (:values (:x-ticks p)))
           (= ["0.1" "1" "10" "100" "1000"] (:labels (:x-ticks p))))))])

;; Five ticks at exact powers of 10 -- no irrational intermediates.
;; Whole numbers display without decimals, sub-1 values use minimal
;; decimal places.

;; Categorical ticks match domain order:

bar-pose

(kind/test-last
 [(fn [_]
    (let [p (-> bar-pose
                pj/plan
                :panels
                first)]
      (= ["cat" "dog" "bird" "fish"] (:values (:x-ticks p)))))])

;; All of this is what Plotje selects on its own. An axis scale also
;; takes `:breaks`, `:tick-labels`, `:n-ticks` and `:tick-spacing`,
;; which name the ticks rather than leaving them to the generator --
;; `:breaks` takes dates on a temporal axis. All four are worked
;; through in
;; [Scales](./plotje_book.scales.html#where-the-ticks-go).

;; ## Axis Labels
;;
;; Labels come from column names. In a keyword, underscores and hyphens
;; become spaces; a string is used as written.

(def iris-label-pose
  (-> (rdatasets/datasets-iris)
      (pj/lay-point :sepal-length :sepal-width)))

iris-label-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan iris-label-pose)]
      (and (= "sepal length" (:x-label plan))
           (= "sepal width" (:y-label plan))
           (= ["cost-benefit" "unit_price"]
              (-> {"cost-benefit" [1 2] "unit_price" [3 4]}
                  (pj/lay-point "cost-benefit" "unit_price")
                  pj/plan
                  ((juxt :x-label :y-label)))))))])

;; When only one column is specified, the y-axis shows computed
;; counts. There is no column on `:y` to name, so the y-label names
;; what the layer computes, `count` -- or `density` for a density
;; layer. `{:y-label ""}` in `pj/options` removes it:

(def x-only-pose
  (-> small-sample (pj/pose :hours)))

x-only-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan x-only-pose)]
      (and (= "hours" (:x-label plan))
           (= "count" (:y-label plan)))))])

;; Explicit labels override inference:

(def explicit-label-pose
  (-> small-sample
      (pj/lay-point :hours :score)
      (pj/options {:x-label "Length (cm)" :y-label "Width (cm)"})))

explicit-label-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan explicit-label-pose)]
      (and (= "Length (cm)" (:x-label plan))
           (= "Width (cm)" (:y-label plan)))))])

;; ## Legends
;;
;; A legend appears when a column is mapped to color, size, alpha or
;; shape. The color legend comes first, and the other three have a
;; section each below.
;;
;; A categorical color mapping produces a discrete legend with one entry per category:

colored-pose

(kind/test-last
 [(fn [_]
    (let [leg (:legend (pj/plan colored-pose))]
      (and (= :g (:title leg))
           (= 2 (count (:entries leg))))))])

;; The legend's title is the column name; each entry has a `:label`
;; and a palette color.
;;
;; No color mapping, on a pose whose layers draw the same columns, means
;; no legend:

scatter-pose

(kind/test-last
 [(fn [_] (nil? (:legend (pj/plan scatter-pose))))])

;; A fixed color string also suppresses the legend:

fixed-color-pose

(kind/test-last
 [(fn [_] (nil? (:legend (pj/plan fixed-color-pose))))])

;; A numeric color mapping produces a continuous legend (gradient bar):

(def continuous-color-pose
  (-> {:x [1 2 3] :y [4 5 6] :val [10 20 30]}
      (pj/lay-point :x :y {:color :val})))

continuous-color-pose

(kind/test-last
 [(fn [_]
    (let [leg (:legend (pj/plan continuous-color-pose))]
      (and (= :continuous (:type leg))
           (= 20 (count (:stops leg))))))])

;; ### Size Legend
;;
;; When `:size` maps to a numerical column, a size legend shows
;; graduated circles spanning the data range. Each circle is drawn
;; from the same scale as the marks, so the one beside a value is the
;; size a mark of that value is drawn at.

(def size-legend-pose
  (-> {:x [1 2 3 4 5] :y [1 2 3 4 5] :s [10 20 30 40 50]}
      (pj/lay-point :x :y {:size :s})))

size-legend-pose

(kind/test-last
 [(fn [_]
    (let [leg (:size-legend (pj/plan size-legend-pose))]
      (and (= :size (:type leg))
           (= :s (:title leg))
           (= 5 (count (:entries leg)))
           ;; Each circle is drawn at the size of the mark of that value.
           (= (:sizes (pj/svg-summary size-legend-pose))
              (set (map :magnitude (:entries leg))))
           ;; Another range gives another number of entries.
           (= 2 (-> {:x [1 2] :y [1 2] :s [1 2]}
                    (pj/lay-point :x :y {:size :s})
                    pj/plan
                    :size-legend
                    :entries
                    count)))))])

;; The legend has 5 entries, each pairing a value with a circle of
;; the corresponding radius. The number of entries depends on the range
;; of the column. No size mapping means no size legend:

scatter-pose

(kind/test-last
 [(fn [_] (nil? (:size-legend (pj/plan scatter-pose))))])

;; ### Alpha Legend
;;
;; When `:alpha` maps to a numerical column, an alpha legend shows
;; graduated opacity squares -- about five nice 1/2/5 breaks; the
;; exact count depends on the range (here `[0.1, 0.9]` yields four).

(def alpha-legend-pose
  (-> {:x [1 2 3 4 5] :y [1 2 3 4 5] :a [0.1 0.3 0.5 0.7 0.9]}
      (pj/lay-point :x :y {:alpha :a})))

alpha-legend-pose

(kind/test-last
 [(fn [_]
    (let [leg (:alpha-legend (pj/plan alpha-legend-pose))]
      (and (= :alpha (:type leg))
           (= :a (:title leg))
           (= 4 (count (:entries leg))))))])

;; As with size, a plot with no alpha mapping has no alpha legend.

(kind/test-last
 [(fn [_] (nil? (:alpha-legend (pj/plan scatter-pose))))])

;; ### Shape Legend
;;
;; When `:shape` maps to a column, a shape legend shows one symbol per
;; category:

(def shape-legend-pose
  (-> grouped-data
      (pj/lay-point :dose :response {:shape :g})))

shape-legend-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan shape-legend-pose)]
      (and (= ["a" "b"] (mapv :label (:entries (:shape-legend plan))))
           (nil? (:legend plan))
           ;; One column on both aesthetics gives one legend.
           (let [both (-> grouped-data
                          (pj/lay-point :dose :response {:shape :g :color :g})
                          pj/plan)]
             (and (some? (:legend both))
                  (nil? (:shape-legend both)))))))])

;; Where `:color` and `:shape` map the same column, one legend shows
;; both.

;; ## Layout
;;
;; Layout padding adjusts based on what elements are present --
;; titles, axis labels, and legends each reserve their own space.
;;
;; Compare a bare plot to one with title, labels, and legend:

scatter-pose

(def full-layout-pose
  (-> {:x [1 2 3 4 5 6]
       :y [3 5 4 7 6 8]
       :g ["a" "a" "a" "b" "b" "b"]}
      (pj/lay-point :x :y {:color :g})
      (pj/options {:title "My Plot"})))

full-layout-pose

(kind/test-last
 [(fn [_]
    (let [bare (pj/plan scatter-pose)
          full (pj/plan full-layout-pose)]
      (and (zero? (get-in bare [:layout :title-pad]))
           (pos? (get-in full [:layout :title-pad]))
           (zero? (get-in bare [:layout :legend-w]))
           (= 100 (get-in full [:layout :legend-w])))))])

;; The bare plot reserves no space for a title and no legend strip.
;; The full plot adds padding above for the title and 100 drawing
;; units on the right for the legend.

;; Layout type is also inferred from the pose structure:
;;
;; - A single panel is `:single`, also where its layers name different
;;   columns
;; - A faceted pose -- one mapping `:col` or `:row` -- is `:facet-grid`
;; - A facet over columns, a facet over categories wrapped into rows
;;   with `{:cols n}`, and a pose built with `pj/arrange` are planned
;;   as a composite: the plan holds one sub-plot per cell, and
;;   each sub-plot has a layout type of its own

scatter-pose

(kind/test-last
 [(fn [_] (let [iris (rdatasets/datasets-iris)]
            (and (= :single (:layout-type (pj/plan scatter-pose)))
                 (= :facet-grid (:layout-type (pj/plan (-> iris
                                                           (pj/lay-point :sepal-length :sepal-width)
                                                           (pj/facet :species)))))
                 (= :single (:layout-type (pj/plan (-> iris
                                                       (pj/lay-point :sepal-length :sepal-width)
                                                       (pj/lay-point :petal-length :petal-width)))))
                 ;; A facet over columns plans as a composite, each
                 ;; sub-plot a single panel.
                 (let [plan (pj/plan (-> iris
                                         (pj/lay-point :sepal-length :sepal-width)
                                         (pj/facet {:y [:sepal-width :petal-width]})))]
                   (and (:composite? plan)
                        (= [:single :single]
                           (mapv #(get-in % [:plan :layout-type]) (:sub-plots plan)))))
                 ;; So does a facet wrapped into rows, and an arrangement.
                 (:composite? (pj/plan (-> iris
                                           (pj/lay-point :sepal-length :sepal-width)
                                           (pj/facet :species {:cols 2}))))
                 (:composite? (pj/plan (pj/arrange [scatter-pose scatter-pose]))))))])

;; ## Coordinate Flipping
;;
;; `(pj/coord pose :flip)` swaps the visual axes. The data stays the
;; same -- the categorical band that was on x ends up on y, with
;; ticks and labels following along.

(def normal-pose
  (-> animals
      (pj/lay-bar :animal :count)))

normal-pose

(def flip-pose
  (-> animals
      (pj/lay-bar :animal :count)
      (pj/coord :flip)))

flip-pose

(kind/test-last
 [(fn [v]
    (let [np (-> normal-pose
                 pj/plan
                 :panels
                 first)
          fp (-> flip-pose
                 pj/plan
                 :panels
                 first)]
      (and (= 4 (:polygons (pj/svg-summary v)))
           (true? (:categorical? (:x-ticks np)))
           (not (:categorical? (:y-ticks np)))
           (not (:categorical? (:x-ticks fp)))
           (true? (:categorical? (:y-ticks fp))))))])

;; The categorical axis moved from x to y.
;;
;; Labels are also swapped -- the x-label and y-label follow their
;; visual axis, not the data axis:

(def flipped-labels-pose
  (-> small-sample
      (pj/lay-point :hours :score)
      (pj/coord :flip)))

flipped-labels-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan flipped-labels-pose)]
      (and (= "score" (:x-label plan))
           (= "hours" (:y-label plan)))))])

;; After flipping, the visual x-axis shows "score" and the visual
;; y-axis shows "hours" -- labels track the visual axes.
;;
;; Polar coordinates (`(pj/coord pose :polar)`) are covered separately --
;; see the [Polar Coordinates](./plotje_book.polar.html) chapter
;; for rose charts, radial bars, and related plots.

;; ## Multi-Layer Plots
;;
;; When multiple layers share a panel, their domains are merged:

(def multi-pose
  (-> small-sample
      (pj/pose :hours :score)
      pj/lay-point
      (pj/lay-smooth {:stat :linear-model})))

multi-pose

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)
          p (-> multi-pose
                pj/plan
                :panels
                first)]
      (and (= 5 (:points s))
           (= 1 (:lines s))
           (= 2 (count (:layers p))))))])

;; Two layers -- one `:point`, one `:line` -- sharing the same domain.
;; The line carries the regression curve as a polyline.
;;
;; When the layers of a pose name different columns, each axis is
;; titled by every column drawn on it, and each layer with no `:color`
;; specified takes a color and a legend entry naming its columns. Here
;; both layers draw `:sepal-length` on `:x`, and each names its own `:y`:

(def two-columns-pose
  (-> (rdatasets/datasets-iris)
      (pj/pose :sepal-length)
      (pj/lay-point {:y :sepal-width})
      (pj/lay-point {:y :petal-width})))

two-columns-pose

(kind/test-last
 [(fn [_]
    (let [plan (pj/plan two-columns-pose)]
      (and (= ["sepal width" "petal width"]
              (mapv :label (:entries (:legend plan))))
           (= "sepal length" (:x-label plan))
           (= "sepal width, petal width" (:y-label plan)))))])

;; A layer that specifies a color keeps that color and has no legend
;; entry, and no layer takes a color by default on a panel where a
;; layer is colored by a column.

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length)
    (pj/lay-point {:y :sepal-width :color "#7f7f7f"})
    (pj/lay-point {:y :petal-width}))

(kind/test-last
 [(fn [v]
    (let [by-column (-> (rdatasets/datasets-iris)
                        (pj/pose :sepal-length)
                        (pj/lay-point {:y :sepal-width :color :species})
                        (pj/lay-point {:y :petal-width}))]
      (and (= ["petal width"]
              (mapv :label (:entries (:legend (pj/plan v)))))
           ;; Coloured by a column: the legend holds the species only.
           (= ["setosa" "versicolor" "virginica"]
              (mapv :label (:entries (:legend (pj/plan by-column))))))))])

;; ## Resolution Overview
;;
;; The diagram below sketches how the rules above combine -- which
;; inferences feed which others on the way from a pose to a rendered
;; plot:

^:kindly/hide-code
(kind/mermaid "
graph TD
  POSE[\"pose + options\"]
  POSE --> CT[\"Column types\"]
  POSE --> AE[\"Aesthetics\"]
  CT --> GR[\"Grouping\"]
  AE --> GR
  CT --> ME[\"Layer type\"]
  GR --> STATS[\"Statistics\"]
  ME --> STATS

  STATS --> DOM[\"Domains\"]
  DOM --> TK[\"Ticks\"]

  POSE --> LBL[\"Axis labels\"]
  AE --> LEG[\"Color legend\"]
  AE --> SLEG[\"Size legend\"]
  AE --> ALEG[\"Alpha legend\"]
  AE --> SHLEG[\"Shape legend\"]

  DOM --> LAYOUT[\"Layout\"]
  LBL --> LAYOUT
  LEG --> LAYOUT
  SLEG --> LAYOUT
  ALEG --> LAYOUT
  SHLEG --> LAYOUT

  DOM --> PLOT[\"Rendered plot\"]
  TK --> PLOT
  LBL --> PLOT
  LEG --> PLOT
  SLEG --> PLOT
  ALEG --> PLOT
  SHLEG --> PLOT
  LAYOUT --> PLOT
  STATS --> PLOT

  style POSE fill:#e8f5e9
  style PLOT fill:#fff3e0
  style STATS fill:#e3f2fd
  style DOM fill:#e3f2fd
")

;; Plotje column types and aesthetic classification are the starting points:
;; grouping, the layer type, the statistics, the domains and the legends
;; all depend on them. Statistics and
;; domains together set the geometry; labels, legends, and layout fill
;; the plot around the panels.

;; ## What's Next
;;
;; - [**Layer Types**](./plotje_book.layer_types.html) -- the full registry of marks, stats, and positions that inference selects from
;; - [**Relationships**](./plotje_book.relationships.html) --
;;   inference applied to scatter, regression, and SPLOM
