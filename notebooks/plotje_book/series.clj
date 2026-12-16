;; # Series
;;
;; A table often carries one measure per column. Writing several of
;; those columns where one goes reads them as several series of one
;; layer: Plotje pivots them, invents a key column naming which measure
;; a row holds and a value column holding the number, and maps the key
;; column to `:color`. Because the measures are labelled, they can be
;; placed against each other by a position adjustment.
;;
;; The sections up to Examples teach the main ideas in order: what a
;; series is, what the pivot makes of the columns it reads, where a
;; series may be written, how the measures are placed against each
;; other, how a series on each axis is read in pairs, and how the layers
;; of one pose draw series of their own.

(ns plotje-book.series
  (:require
   [scicloj.plotje.api :as pj]
   [scicloj.kindly.v4.kind :as kind]
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   [tablecloth.api :as tc]
   [clojure.string :as str]))

;; ## The data

;; One row per quarter, one column per measure -- the wide shape a
;; series reads.

(def sales
  (tc/dataset {:quarter ["Q1" "Q2" "Q3" "Q4"]
               :revenue [120 150 140 190]
               :cost    [90 100 115 120]
               :tax     [18 24 21 30]
               :units   [12 15 14 19]}))

sales

;; The same measures split by region and outlet, for the examples that
;; divide the canvas as well as the band. A mark draws one shape per
;; row, so a pose reading this one without a panel or a group per region
;; would draw the two regions on top of each other.

(def sales-by-region
  (tc/dataset {:quarter ["Q1" "Q2" "Q3" "Q4" "Q1" "Q2" "Q3" "Q4"]
               :region  ["EU" "EU" "EU" "EU" "AS" "AS" "AS" "AS"]
               :outlet ["web" "web" "shop" "shop" "web" "web" "shop" "shop"]
               :revenue [120 150 140 190 90 120 160 210]
               :cost    [90 100 115 120 70 85 110 130]
               :tax     [18 24 21 30 14 19 26 34]
               :units   [12 15 14 19 9 12 16 21]}))

sales-by-region

;; ## Several measures on one panel

;; A bar divides its band between the series, so each quarter's band
;; holds one bar per measure.

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax]))

(kind/test-last [(fn [v] (= 1 (:panels (pj/svg-summary v))))])

;; ## A series is a layer per column

;; A series draws what one layer per column draws, except where
;; `:position :stack` or `:fill` places the columns against each other,
;; or a `:color` is written on the pose above a series written in a
;; `pj/lay-*` call -- the sections below show both cases. The three layers below share the pose's one panel, and each
;; takes a colour and a legend entry naming its column, as the measures
;; of the series do -- the two plots are equal, titles and legend
;; included:

(-> sales
    (pj/lay-line :quarter :revenue)
    (pj/lay-line :quarter :cost)
    (pj/lay-line :quarter :tax))

(kind/test-last
 [(fn [v] (= (pj/plot v)
             (pj/plot (pj/lay-line sales :quarter [:revenue :cost :tax]))))])

;; A layer naming no column, added to both plots, keeps the two plots
;; equal: the panel's columns on `:y` are the three measures in both,
;; and the points are drawn for each measure:

(-> sales
    (pj/lay-line :quarter :revenue)
    (pj/lay-line :quarter :cost)
    (pj/lay-line :quarter :tax)
    pj/lay-point)

(kind/test-last
 [(fn [v] (and (= 12 (:points (pj/svg-summary v)))
               (= (pj/plot v)
                  (pj/plot (-> sales
                               (pj/lay-line :quarter [:revenue :cost :tax])
                               pj/lay-point)))))])

;; The series is the shorter spelling, and the one that names the
;; measures as one group: a position adjustment can place them against
;; each other in a band, and a facet can split them by the key column,
;; as the sections below show.

;; ## The same plot from long data

;; A series is the wide-side spelling of something the long shape
;; already writes. Pivoting the measures into a key column and a value
;; column, then mapping the key column to `:color`, draws the same
;; marks:

(-> sales
    (tc/pivot->longer #{:revenue :cost :tax}
                      {:target-columns :series :value-column-name :value})
    (pj/lay-bar :quarter :value {:color :series :position :dodge}))

(kind/test-last
 [(fn [v] (let [series (pj/svg-summary (-> sales
                                           (pj/lay-bar :quarter [:revenue :cost :tax]
                                                       {:position :dodge})))
                long (pj/svg-summary v)]
            (and (= (dissoc long :texts) (dissoc series :texts))
                 (some #{"value"} (:texts long))
                 (some #{"revenue, cost, tax"} (:texts series)))))])

;; The titles differ. The long table's columns were named in the
;; `tc/pivot->longer` call, so `value` titles the axis and `series` the
;; legend. A series names no column of its own: its axis is titled by
;; the columns it reads, and its legend has no title, since the entries
;; already name the columns.
;;
;; The legend takes a title where one is specified, as any colour
;; legend does: the `:color-label` option, or a `:label` in the colour
;; scale.

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/options {:color-label "Measure"}))

(kind/test-last
 [(fn [v] (and (= "Measure" (:title (:legend (pj/plan v))))
               (= "Measure" (:title (:legend (pj/plan (-> sales
                                                          (pj/lay-line :quarter [:revenue :cost :tax])
                                                          (pj/scale :color {:label "Measure"}))))))
               (= "" (:title (:legend (pj/plan (pj/lay-line sales :quarter [:revenue :cost :tax])))))))])

;; An adjustment divides a band between labelled competitors, and the
;; pivot gives the measures their labels, so the adjustments below
;; apply to a series.

;; ## Naming the key column

;; A series can be written out as a map rather than a bare vector. The
;; reason to write it out is to name the key column the pivot invents,
;; which then titles the legend.

(-> sales
    (pj/lay-bar :quarter {:series [:revenue :cost :tax] :as :measure}
                {:position :dodge})
    (pj/options {:y-label "Euros"}))

(kind/test-last
 [(fn [v] (let [texts (set (:texts (pj/svg-summary v)))]
            (and (contains? texts "measure")
                 (contains? texts "Euros"))))])

;; ## The keys a series takes

;; A series written out takes three keys: `:series` for the columns it
;; reads, `:as` for the key column the pivot invents, and `:scale` for
;; the scale its value column is read through. Any other key reports an
;; error, so a misspelled `:as` is caught at the call that writes it
;; rather than leaving the legend untitled.

(try
  (-> sales
      (pj/lay-bar :quarter {:series [:revenue :cost] :label :measure}))
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (re-find #"unexpected key\(s\): \[:label\]" msg))])

;; ## Where a series is written

;; A series goes wherever a column goes. Written on the pose it
;; reaches every layer below it, which is what scope does for every
;; other mapping. Each layer that draws the series pivots the data it
;; reads into a key column and a value column, and draws those:

(-> sales
    (pj/pose :quarter [:revenue :cost])
    pj/lay-line
    pj/lay-point)

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 1 (:panels s)) (= 2 (:lines s)) (= 8 (:points s)))))])

;; A series written in a `lay-*` call is that layer's own mapping of the
;; axis, and takes the place of the pose's series on that axis, as a
;; column written in the layer does. Here
;; the points draw the pose's series and the line draws its own, each
;; layer pivoting the data for itself. The two series share the panel,
;; and each column takes a colour of its own:

(-> sales
    (pj/pose {:x :quarter :y [:revenue :cost]})
    pj/lay-point
    (pj/lay-line :quarter [:revenue :tax]))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 1 (:panels s))
                 (= 8 (:points s))
                 (= 2 (:lines s))
                 (= ["revenue" "cost" "tax"]
                    (mapv :label (:entries (:legend (pj/plan v))))))))])

;; Within the lay-* call a series goes wherever a column goes -- as an
;; argument, or written under `:x` or `:y` in a map. The two spellings
;; draw the same plot:

(-> sales
    (pj/lay-bar {:x :quarter :y [:revenue :cost :tax]}))

(kind/test-last
 [(fn [v] (= (pj/plot v)
             (pj/plot (-> sales
                          (pj/lay-bar :quarter [:revenue :cost :tax])))))])

;; A series goes where a column goes on an axis, so it can be written
;; on `:x` as readily as on `:y`. On `:x` the measures run along the
;; horizontal axis and the quarters go up the vertical one:

(-> sales
    (pj/lay-point {:series [:revenue :cost :tax]} :quarter))

(kind/test-last [(fn [v] (= 12 (:points (pj/svg-summary v))))])

;; The bare vector means on `:x` what it means on `:y`:

(-> sales
    (pj/lay-point [:revenue :cost :tax] :quarter))

(kind/test-last
 [(fn [v] (= (pj/plot v)
             (pj/plot (-> sales
                          (pj/lay-point {:series [:revenue :cost :tax]}
                                        :quarter)))))])

;; For bars, write the series on `:y` and turn the plot with
;; `pj/coord` as the Sideways example below does. A bar drawn from a
;; category on `:y` is supported less fully -- see
;; [Known Limitations](./plotje_book.known_limitations.html#marks).

;; ## Placing the measures against each other

;; `:identity` draws every series at the same place, so the bars
;; overlap. It is the one that differs from the bar's own default.
;; Three partly transparent bars drawn from zero make a third tone
;; wherever they cross, which reads as a stack -- the axis is what
;; tells the two apart, since here it reaches the largest measure and
;; under `:stack` below it reaches their total:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :identity}))

(kind/test-last
 ;; The axis reaches the largest measure (190) and stops short of the
 ;; largest total (338), which `:stack` reaches.
 [(fn [v] (let [top (fn [pose] (second (:y-domain (first (:panels (pj/plan pose))))))
                stacked (-> sales (pj/lay-bar :quarter [:revenue :cost :tax]
                                              {:position :stack}))]
            (and (not= (pj/plot v)
                       (pj/plot (-> sales (pj/lay-bar :quarter [:revenue :cost :tax]))))
                 (<= 190 (top v) 338)
                 (<= 338 (top stacked)))))])

;; `:dodge` gives each series a slot of the band, which is what a bar
;; does without being asked:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge}))

(kind/test-last
 [(fn [v] (= (pj/plot v)
             (pj/plot (-> sales (pj/lay-bar :quarter [:revenue :cost :tax])))))])

;; `:stack` piles the series, so the band's height is their total:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack}))

(kind/test-last [(fn [v] (= 1 (:panels (pj/svg-summary v))))])

;; `:fill` piles them and normalizes, so each band reads as shares
;; between zero and one:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :fill}))

(kind/test-last
 [(fn [v] (= [0.0 1.0] (mapv double (-> v
                                        pj/plan
                                        :panels
                                        first
                                        :y-domain))))])

;; ## The columns the pivot invents

;; The pivot drops the columns it reads and puts two columns in their
;; place: `:value` holds the number, and the key column holds which
;; measure a row came from. The key column is named `:series` unless
;; `:as` names it otherwise.

;; Where the data already carries a column of one of those names, the
;; pivot reports an error instead of overwriting the column:

(try
  (-> {:quarter ["Q1" "Q2"]
       :revenue [120 150]
       :cost    [90 100]
       :series  ["a" "b"]}
      (pj/lay-bar :quarter [:revenue :cost]))
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (and (re-find #"key column :series, and the data already has a :series column" msg)
                 (not (re-find #":value" msg))))])

;; `:as` gives the key column a name the data does not use. A data
;; column named `:value` has to be renamed in the data instead, since
;; `:as` does not reach the value column.

(-> {:quarter ["Q1" "Q2"]
     :revenue [120 150]
     :cost    [90 100]
     :series  ["a" "b"]}
    (pj/lay-bar :quarter {:series [:revenue :cost] :as :measure}))

(kind/test-last
 [(fn [v] (let [texts (set (:texts (pj/svg-summary v)))]
            (and (= 1 (:panels (pj/svg-summary v)))
                 (contains? texts "measure"))))])

;; ## A series on each axis

;; Two measures recorded at different times each have a time column of
;; their own. Below, `:reading-a` was taken at the times in `:time-a`,
;; and `:reading-b` at the times in `:time-b`. To draw both on one
;; panel, write a series on `:x` and another on `:y`. They are read in
;; pairs: the first `:x` column with the first `:y` column, the second
;; with the second, and so on. Each pair is one series of the layer,
;; labelled with both column names, and the pivot invents two value
;; columns, `:x-value` and `:y-value`, one for each axis. Each axis is
;; titled by the columns it reads.

(-> {:time-a    [0 1 2 3]
     :time-b    [0.5 1.5 2.5 3.5]
     :reading-a [2 3 5 4]
     :reading-b [1 2 2 3]}
    (pj/lay-line [:time-a :time-b] [:reading-a :reading-b]))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)
                texts (set (:texts s))]
            (and (= 1 (:panels s))
                 (= 2 (:lines s))
                 (contains? texts "time a / reading a")
                 (contains? texts "time b / reading b")
                 (contains? texts "time a, time b")
                 (contains? texts "reading a, reading b"))))])

;; Titles of your own are written with `:x-label` and `:y-label`:

(-> {:time-a    [0 1 2 3]
     :time-b    [0.5 1.5 2.5 3.5]
     :reading-a [2 3 5 4]
     :reading-b [1 2 2 3]}
    (pj/lay-line [:time-a :time-b] [:reading-a :reading-b])
    (pj/options {:x-label "Time (s)" :y-label "Reading"}))

(kind/test-last
 [(fn [v] (let [texts (set (:texts (pj/svg-summary v)))]
            (and (contains? texts "Time (s)")
                 (contains? texts "Reading")
                 (not (contains? texts "x value")))))])

;; The same pairs can be written in the pose's mapping, as
;; `{:x [...] :y [...]}`, and there `:as` names the key column -- here
;; `:sensor`, which titles the legend:

(-> {:time-a    [0 1 2 3]
     :time-b    [0.5 1.5 2.5 3.5]
     :reading-a [2 3 5 4]
     :reading-b [1 2 2 3]}
    (pj/pose {:x [:time-a :time-b]
              :y {:series [:reading-a :reading-b] :as :sensor}})
    pj/lay-line)

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)
                texts (set (:texts s))]
            (and (= 1 (:panels s))
                 (= 2 (:lines s))
                 (contains? texts "sensor")
                 (contains? texts "time a / reading a"))))])

;; The two series take as many columns each, since each `:x` column
;; needs a `:y` column to be paired with:

(try
  (-> {:time-a [0 1] :time-b [2 3] :reading-a [1 2] :reading-b [3 4]}
      (pj/lay-line [:time-a :time-b] [:reading-a :reading-b :time-a]))
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (re-find #"as many columns each" msg))])

;; Every `:x` column against every `:y` column is the product of the two
;; lists. It is useful where the columns share units, so that each pair
;; can be compared on one set of axes. A `for` over the two lists
;; returns the product as a sequence of pairs, `(apply map vector)`
;; turns the pairs into the list of `:x` columns and the list of `:y`
;; columns, and `apply` passes the two lists to the `lay-*` call. Here
;; the two lengths of an iris flower are drawn against its two widths,
;; all in centimetres:

(->> (for [x [:sepal-length :petal-length]
           y [:sepal-width :petal-width]]
       [x y])
     (apply map vector)
     (apply pj/lay-point (rdatasets/datasets-iris)))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 1 (:panels s))
                 ;; four pairs, each drawing all 150 rows
                 (= 600 (:points s))
                 (= ["sepal length / sepal width" "sepal length / petal width"
                     "petal length / sepal width" "petal length / petal width"]
                    (mapv :label (:entries (:legend (pj/plan v))))))))])

;; For a panel per pair in place of one panel, give the two lists to
;; `pj/matrix` as `(pj/matrix data xs ys)`: each column of `xs` is drawn
;; against each column of `ys` in a panel of its own. The scatter plot
;; matrix in
;; [Relationships](./plotje_book.relationships.html#scatter-plot-matrix-splom)
;; crosses one list of columns with itself.

;; ## A series on each of several layers

;; Each layer pivots its own data, so two layers of one pose may draw
;; two different series. Their columns share the panel's axis, and each
;; column takes a colour and a legend entry. A count of units drawn
;; beside amounts of money takes a small part of the axis, and Plotje
;; prints a Note saying so:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost])
    (pj/lay-line :quarter [:tax :units]))

(kind/test-last
 [(fn [v] (and (= ["revenue" "cost" "tax" "units"]
                  (mapv :label (:entries (:legend (pj/plan v)))))
               (= "revenue, cost, tax, units" (:y-label (pj/plan v)))
               (re-find #"Note: the :y axis holds"
                        (with-out-str (pj/plan v)))))])

;; To give each series a panel of its own, give each a pose and arrange
;; the poses:

(pj/arrange
 [(-> sales
      (pj/lay-bar :quarter [:revenue :cost] {:position :dodge}))
  (-> sales
      (pj/lay-line :quarter [:tax :units]))])

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; ## A series on a layer added to a composite pose

;; An arrangement, or a facet over columns, draws each column in a panel
;; of its own. A series written on a layer added to such a pose reaches
;; every panel at once: Plotje places it column by column, as it places
;; one layer per column, so each column of the series is drawn in the
;; panel that draws that column.

(-> (pj/arrange [(pj/pose sales :quarter :revenue)
                 (pj/pose sales :quarter :cost)])
    (pj/lay-line :quarter [:revenue :cost]))

(kind/test-last
 [(fn [v] (and (= {:panels 2 :lines 2}
                  (select-keys (pj/svg-summary v) [:panels :lines]))
               ;; placed as one layer per column is
               (= (pj/plot v)
                  (pj/plot (-> (pj/arrange [(pj/pose sales :quarter :revenue)
                                            (pj/pose sales :quarter :cost)])
                               (pj/lay-line :quarter :revenue)
                               (pj/lay-line :quarter :cost))))))])

;; A column of the series that no panel draws is drawn in every panel,
;; beside what that panel draws. Where a panel would draw that column
;; alone, drawing the pose reports an error naming it: the series
;; `[:revenue :tax]` on these panels leaves the panel of `:cost` with
;; `:tax` alone. The columns that land in one panel are drawn there as one series, each
;; in its own colour, and the legend the panels share lists the columns
;; in the order the series is written. Here each panel of the facet draws
;; its own measure, and `:tax` beside it:

(-> sales
    (pj/pose {:x :quarter})
    (pj/facet {:y [:revenue :cost]})
    (pj/lay-line :quarter [:revenue :cost :tax]))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= {:panels 2 :lines 4}
                    (select-keys s [:panels :lines]))
                 ;; one legend, in the order the series is written
                 (= ["revenue" "cost" "tax"]
                    (filterv #{"revenue" "cost" "tax"} (:texts s)))
                 ;; a panel left with :tax alone reports an error
                 (re-find #"names :tax on :y, in the series \[:revenue :tax\], and no panel draws it"
                          (try (-> sales
                                   (pj/pose {:x :quarter})
                                   (pj/facet {:y [:revenue :cost]})
                                   (pj/lay-line :quarter [:revenue :tax])
                                   pj/plan)
                               ""
                               (catch clojure.lang.ExceptionInfo e (ex-message e)))))))])

;; ## Examples

;; Each example below combines a series with one more thing -- another
;; mark, a scale, the key column in another role, panels, another
;; layer, a composite. The last group lists the series that report an
;; error, and the vectors that are not series at all.

;; ### Other marks

;; #### Lines and points

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax]))

(kind/test-last [(fn [v] (pos? (:lines (pj/svg-summary v))))])

(-> sales
    (pj/lay-point :quarter [:revenue :cost :tax]))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; #### Areas and steps

(-> sales
    (pj/lay-area :quarter [:revenue :cost :tax] {:position :stack}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

(-> sales
    (pj/lay-step :quarter [:revenue :cost]))

(kind/test-last [(fn [v] (pos? (:lines (pj/svg-summary v))))])

;; An area normalizes under `:fill` the way a bar does, so each
;; quarter reads as shares between zero and one:

(-> sales
    (pj/lay-area :quarter [:revenue :cost :tax] {:position :fill}))

(kind/test-last
 [(fn [v] (= [0.0 1.0] (mapv double (-> v
                                        pj/plan
                                        :panels
                                        first
                                        :y-domain))))])

;; #### Marks that take a series

;; Any mark drawing from a value column takes a series. The five above
;; are bars, lines, points, areas and steps; a lollipop is another:

(-> sales
    (pj/lay-lollipop :quarter [:revenue :cost]))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 8 (:points s))
                 (= 8 (:lines s)))))])

;; The pivot does not change what a mark's stat requires. A smooth
;; needs a numeric x column and reports when it is drawn, since the
;; quarter column is categorical whether the measures are pivoted or
;; not:

(try
  (pj/plot (-> sales (pj/lay-smooth :quarter [:revenue :cost])))
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (re-find #"requires a numeric column" msg))])

;; #### A stat over a series

;; A stat runs after the pivot, so it reads one series at a time. Each
;; measure of each quarter has a row per region in `sales-by-region`,
;; and `pj/lay-summary` draws the mean of those rows with a
;; standard-error bar around it -- one mean per quarter per measure:

(-> sales-by-region
    (pj/lay-summary :quarter [:revenue :cost]))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 8 (:points s))
                 (= 8 (:lines s)))))])

;; #### A series along a date axis

;; The pivot reshapes the measures and leaves the axis column as it
;; was, so a date axis stays a date axis. Two columns of the economics
;; dataset hold counts of people in thousands -- the population and the
;; number of them unemployed -- which a log scale brings onto one axis:

(-> (rdatasets/ggplot2-economics)
    (pj/lay-line :date {:series [:pop :unemploy] :scale {:type :log}}))

(kind/test-last
 [(fn [v] (and (= 2 (:lines (pj/svg-summary v)))
               (= :log (-> v
                           pj/plan
                           :panels
                           first
                           :y-scale
                           :type))))])

;; A stat needing a numeric axis column reported an error on the
;; quarters above, and runs on these dates, since a date is not a
;; category -- one smooth per measure:

(-> (rdatasets/ggplot2-economics)
    (pj/lay-smooth :date {:series [:pop :unemploy] :scale {:type :log}}))

(kind/test-last [(fn [v] (= 2 (:lines (pj/svg-summary v))))])

;; ### Scales and colours

;; #### A scale on the value axis

(-> sales
    (pj/lay-point :quarter {:series [:revenue :cost :tax]
                            :scale {:type :log}}))

(kind/test-last
 [(fn [v] (= :log (-> v
                      pj/plan
                      :panels
                      first
                      :y-scale
                      :type)))])

;; `pj/scale` on the axis the series is written on says the same thing,
;; so the scale can go in either place:

(-> sales
    (pj/lay-point :quarter [:revenue :cost :tax])
    (pj/scale :y {:type :log}))

(kind/test-last
 [(fn [v] (= (pj/plot v)
             (pj/plot (-> sales
                          (pj/lay-point :quarter
                                        {:series [:revenue :cost :tax]
                                         :scale {:type :log}})))))])

;; #### A domain on the value axis

(-> sales
    (pj/lay-point :quarter [:revenue :cost])
    (pj/scale :y {:domain [0 250]}))

(kind/test-last
 [(fn [v] (= [0 250] (-> v
                         pj/plan
                         :panels
                         first
                         :y-domain
                         vec)))])

;; #### Choosing the colours

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/scale :color {:values ["#377eb8" "#e6550d" "#4daf4a"]}))

(kind/test-last
 [(fn [v] (= #{"rgb(55,126,184)" "rgb(230,85,13)" "rgb(77,175,74)"}
             (disj (:colors (pj/svg-summary v)) "none")))])

;; A scale set on the pose carries down to every panel, so the same
;; three colours are used in each:

(-> sales-by-region
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/scale :color {:values ["#377eb8" "#e6550d" "#4daf4a"]})
    (pj/facet :region))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 2 (:panels s))
                 (= 6 (:lines s))
                 (= #{"rgb(55,126,184)" "rgb(230,85,13)" "rgb(77,175,74)"}
                    (disj (:colors s) "none")))))])

;; #### The order of the series

;; The order the measures are drawn in -- the legend's order, the order
;; of the slots in a dodged band, and the order a stack piles them --
;; is the order they are written in:

(-> sales
    (pj/lay-bar :quarter [:tax :revenue :cost] {:position :stack}))

(kind/test-last
 [(fn [v] (= ["tax" "revenue" "cost"]
             (mapv :label (:entries (:legend (pj/plan v))))))])

;; A `:domain` on the colour scale sets the order, since the key column
;; is the column the colour reads:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})
    (pj/scale :color {:domain [:tax :revenue :cost]}))

(kind/test-last
 [(fn [v] (= ["tax" "revenue" "cost"]
             (mapv :label (-> v
                              pj/plan
                              :panels
                              first
                              :layers
                              first
                              :groups))))])

;; ### Column names and missing values

;; #### Column names that look like numbers

;; A wide table often names its measures by year. `tc/pivot->longer`
;; reads a column name that looks like a number as one, so the key
;; column comes out holding numbers rather than text -- and the pivot
;; says that it holds column names, by writing `:color-type
;; :categorical` beside the colour it maps them to. Without it, the
;; colour would read the years as a quantity and draw one gradient over
;; the lot, with every measure in one colour and no legend entry naming
;; either year.

(-> {"country" ["a" "b" "c"]
     "2019"    [10 20 30]
     "2020"    [12 25 28]}
    (pj/lay-line "country" ["2019" "2020"]))

(kind/test-last
 [(fn [v] (= ["2019" "2020"]
             (mapv :label (:entries (:legend (pj/plan v))))))])

;; The pivot happens when the pose is drawn, so the `:color-type` it
;; writes is visible in the draft:

(-> {"country" ["a" "b" "c"]
     "2019"    [10 20 30]
     "2020"    [12 25 28]}
    (pj/lay-line "country" ["2019" "2020"])
    pj/draft
    :layers
    first
    (select-keys [:color :color-type])
    kind/pprint)

(kind/test-last
 [(fn [m] (= {:color :series :color-type :categorical} m))])

;; A series whose columns are named in words needs none of this, and
;; carries no `:color-type`. The dataset the pose holds is what
;; `tc/pivot->longer` returns either way : the key column keeps the
;; type Tablecloth gave it, and `:color-type` changes only how the
;; colour reads the key column.

;; #### A measure with no value

;; A cell left empty in the wide table has no value to pivot, so that
;; observation is not drawn. Two quarters and two measures are four
;; observations, and three are drawn:

(-> {:quarter ["Q1" "Q2"]
     :revenue [120 nil]
     :cost    [90 100]}
    (pj/lay-point :quarter [:revenue :cost]))

(kind/test-last [(fn [v] (= 3 (:points (pj/svg-summary v))))])

;; Plotje says how many went, naming the columns read as series:

(with-out-str
  (pj/plan (-> {:quarter ["Q1" "Q2"]
                :revenue [120 nil]
                :cost    [90 100]}
               (pj/lay-point :quarter [:revenue :cost]))))

(kind/test-last
 [(fn [s] (re-find #"Removed 1 row with a missing value among the columns read as series \(:revenue, :cost\)" s))])

;; The pivot is `tc/pivot->longer` with Tablecloth's own defaults, so
;; the dataset the pose carries is what Tablecloth gives for the same
;; columns, and a row with no value is not in it. Writing the data long
;; by hand reaches the same plot, and Plotje reports the same
;; observation at a later stage and in its own words:

(with-out-str
  (pj/plan (-> {:quarter ["Q1" "Q1" "Q2" "Q2"]
                :measure ["revenue" "cost" "revenue" "cost"]
                :value   [120 90 nil 100]}
               (pj/lay-point :quarter :value {:color :measure}))))

(kind/test-last [(fn [s] (re-find #"Removed 1 row" s))])

;; ### The key column elsewhere

;; #### Panels from the key column

;; Faceting a series by its key column draws one panel per measure:
;; each panel draws one column, is titled by that column, and has a
;; value axis of its own.

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/facet :series))

(kind/test-last
 [(fn [v] (let [panels (mapcat (comp :panels :plan) (:sub-plots (pj/plan v)))]
            (and (= 3 (:panels (pj/svg-summary v)))
                 (= 3 (count (distinct (map :y-domain panels)))))))])

;; Two other spellings draw the same plot: a facet over the three
;; columns, placed across with `:col`, and an arrangement of three
;; mappings, each naming `:quarter` and one of the columns.

(-> sales
    (pj/pose {:x :quarter})
    pj/lay-line
    (pj/facet {:col {:y [:revenue :cost :tax]}}))

(kind/test-last
 [(fn [v] (let [split (pj/plot (-> sales
                                   (pj/lay-line :quarter [:revenue :cost :tax])
                                   (pj/facet :series)))]
            (and (= split (pj/plot v))
                 (= split (pj/plot (-> sales
                                       (pj/arrange [{:x :quarter :y :revenue}
                                                    {:x :quarter :y :cost}
                                                    {:x :quarter :y :tax}])
                                       pj/lay-line))))))])

;; The panels have value axes of their own because they draw different
;; columns, and the series keeps the names of the columns it reads. A
;; table pivoted by hand with `tc/pivot->longer` and faceted by its key
;; column draws one column, `:value`, in every panel, so its panels
;; share one value axis.

(kind/test-last
 [(fn [_] (let [long-facet (-> sales
                               (tc/pivot->longer #{:revenue :cost :tax}
                                                 {:target-columns :series :value-column-name :value})
                               (pj/lay-line :quarter :value)
                               (pj/facet :series))]
            (= 1 (count (distinct (map :y-domain (:panels (pj/plan long-facet))))))))])

;; To read the measures against each other, share the value axis
;; between the columns with `:share-scales`:

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/facet :series)
    (pj/options {:share-scales {:y :all}}))

(kind/test-last
 [(fn [v] (let [panels (mapcat (comp :panels :plan) (:sub-plots (pj/plan v)))]
            (= 1 (count (distinct (map :y-domain panels))))))])

;; With `:as`, the facet names the key column by its new name:

(-> sales
    (pj/lay-line :quarter {:series [:revenue :cost :tax] :as :measure})
    (pj/facet :measure))

(kind/test-last [(fn [v] (= 3 (:panels (pj/svg-summary v))))])

;; #### The key column on the axis

;; Naming the key column on an axis draws the measures against each
;; other rather than along the quarters. The pivot runs before the axis
;; is read, so the column is there by the time the mark is drawn: one
;; box per measure, from every row that measure has.

(-> sales-by-region
    (pj/lay-boxplot :series [:revenue :cost :tax]))

(kind/test-last [(fn [v] (= 3 (:polygons (pj/svg-summary v))))])

;; A violin over the same three measures:

(-> sales-by-region
    (pj/lay-violin :series [:revenue :cost :tax]))

(kind/test-last [(fn [v] (= 3 (:polygons (pj/svg-summary v))))])

;; #### Another aesthetic from the key column

;; The layer that writes a series may map the key column again. Shape
;; beside colour separates the measures twice over, which survives
;; printing in one colour. Colour and shape share one legend, each entry
;; drawn in its colour and its shape:

(-> sales
    (pj/lay-point :quarter [:revenue :cost :tax] {:shape :series}))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            ;; twelve marks, and not all of them drawn the same way:
            ;; the default point is a rect and one measure now takes a
            ;; polygon instead.
            (and (= 8 (:points s))
                 (= 4 (:polygons s))
                 ;; one legend: the shapes are folded into the colour
                 ;; legend's entries.
                 (nil? (:shape-legend (pj/plan v)))
                 (every? :shape (:entries (:legend (pj/plan v)))))))])

;; `:tooltip` reads the key column as readily, so in the HTML
;; rendering of this page hovering a point says which measure it holds:

(-> sales
    (pj/lay-point :quarter [:revenue :cost :tax] {:tooltip :series}))

(kind/test-last
 [(fn [v] (and (true? (:tooltip (pj/plan v)))
               (= [[:revenue] [:cost] [:tax]]
                  (mapv (fn [group] (vec (distinct (:tooltips group))))
                        (-> v
                            pj/plan
                            :panels
                            first
                            :layers
                            first
                            :groups)))))])

;; `:size` and `:alpha` draw a magnitude, and a measure's name is not
;; one, so a series key on either reports an error:

(try
  (pj/plot (-> sales
               (pj/lay-point :quarter [:revenue :cost :tax]
                             {:size :series})))
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (and (re-find #":size needs a numerical column" msg)
                 ;; :alpha is the other half of the claim above, and
                 ;; reports the same way.
                 (re-find #":alpha needs a numerical column"
                          (try (do (pj/plot
                                    (-> sales
                                        (pj/lay-point :quarter
                                                      [:revenue :cost :tax]
                                                      {:alpha :series})))
                                   "")
                               (catch clojure.lang.ExceptionInfo e
                                 (ex-message e))))))])

;; ### Another column beside the series

;; #### Series and a grouping column

;; A grouping column keeps its own marks separate, so each measure is
;; drawn once per region: two measures across two regions give four
;; lines, coloured by measure.

(-> sales-by-region
    (pj/lay-line :quarter [:revenue :cost] {:group :region}))

(kind/test-last [(fn [v] (= 4 (:lines (pj/svg-summary v))))])

;; On a bar, a dodge gives every combination of the measure and the
;; grouping column a slot of its own, so each quarter draws four bars
;; -- but the grouping column draws no legend, so the two bars of one
;; measure share its colour and nothing says which region each is:

(-> sales-by-region
    (pj/lay-bar :quarter [:revenue :cost] {:group :region}))

(kind/test-last
 ;; Four groups in four slots, in two colours.
 [(fn [v] (let [groups (:groups (first (:layers (first (:panels (pj/plan v))))))]
            (and (= 4 (count groups))
                 (= 4 (count (distinct (map :dodge-idx groups))))
                 (= 2 (count (distinct (map :color groups)))))))])

;; Facet on the column instead, as the panel sections below do, so each
;; region's bars are labelled by a strip.

;; #### Colouring by another column

;; The pivot maps the key column to `:color`, which is what gives each
;; measure a colour of its own. Where the layer maps `:color` itself,
;; the pivot maps the key column to `:group` instead. The measures stay
;; separate marks, and the colour shows the region: still four lines,
;; two of them red and two blue.

(-> sales-by-region
    (pj/lay-line :quarter [:revenue :cost] {:color :region}))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 4 (:lines s))
                 ;; two colours over four lines: the colour tracks the
                 ;; region, not the measure, which is what separates
                 ;; this section from the one above it.
                 (= 2 (count (disj (:colors s) "none")))
                 (contains? (:colors s) "rgb(228,26,28)")
                 (contains? (:colors s) "rgb(55,126,184)")
                 (contains? (set (:texts s)) "region"))))])

;; The same layer in panels, one per outlet:

(-> sales-by-region
    (pj/lay-line :quarter [:revenue :cost] {:color :region})
    (pj/facet :outlet))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 2 (:panels s))
                 (= 8 (:lines s)))))])

;; A `:color` written on the pose does not reach the marks. The pivot
;; writes `:color` on the layer that writes the series, and a layer's
;; own mapping wins over the pose's, so the region separates nothing and
;; each line runs through both regions -- the same plot as one with no
;; `:color` on the pose at all. Write `:color` on the layer, as the two
;; examples above do:

(-> sales-by-region
    (pj/pose {:color :region})
    (pj/lay-line :quarter [:revenue :cost]))

(kind/test-last
 [(fn [v] (= (pj/plot v)
             (pj/plot (-> sales-by-region
                          (pj/lay-line :quarter [:revenue :cost])))))])

;; ### Panels and turned plots

;; #### Sideways

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
    (pj/coord :flip))

(kind/test-last [(fn [v] (= 1 (:panels (pj/svg-summary v))))])

;; #### Series in panels

(-> sales-by-region
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
    (pj/facet :region))

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

(-> sales-by-region
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})
    (pj/facet {:col :region :row :outlet}))

(kind/test-last [(fn [v] (= 4 (:panels (pj/svg-summary v))))])

;; #### Series in each panel, drawn as lines

;; Each region has all four quarters, so each panel draws a line per
;; measure across the whole axis. Faceting on region and outlet
;; together would leave two quarters per panel, so each line would
;; join only two points.

(-> sales-by-region
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/facet :region)
    (pj/options {:title "Measures by region"}))

(kind/test-last
 ;; Two panels; and every region-and-outlet pair in the data holds two
 ;; quarters, which is the two-point line the prose warns of.
 [(fn [v] (and (= 2 (:panels (pj/svg-summary v)))
               (every? #{2} (vals (frequencies
                                   (map vector
                                        (sales-by-region :region)
                                        (sales-by-region :outlet)))))))])

;; #### Dodged series, drawn sideways, in panels

(-> sales-by-region
    (pj/lay-bar :quarter [:revenue :cost] {:position :dodge})
    (pj/coord :flip)
    (pj/facet :region))

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; #### Shares, drawn sideways

;; Normalizing and turning the plot compose, so each quarter becomes a
;; bar of shares running left to right:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :fill})
    (pj/coord :flip))

(kind/test-last
 [(fn [v] (= [0.0 1.0] (mapv double (-> v
                                        pj/plan
                                        :panels
                                        first
                                        :x-domain))))])

;; #### A named series, scaled and in panels

;; The written-out form composes with the rest. Here the key column is
;; named, the value column is read through a log scale, the value axis
;; is relabelled, and the canvas is divided by region:

(-> sales-by-region
    (pj/lay-point :quarter {:series [:revenue :cost :tax]
                            :as :measure
                            :scale {:type :log}})
    (pj/facet :region)
    (pj/options {:y-label "Euros"}))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 2 (:panels s))
                 (= 24 (:points s))
                 (contains? (set (:texts s)) "measure")
                 (contains? (set (:texts s)) "Euros")
                 (= :log (-> v
                             pj/plan
                             :panels
                             first
                             :y-scale
                             :type)))))])

;; ### Other layers beside a series

;; #### A mark over the series of another layer

;; A second mark over the same measures is written as a second series
;; naming the same columns. Each layer draws its own series, in the
;; same colours, on the pose's one panel:

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/lay-point :quarter [:revenue :cost :tax]))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 1 (:panels s)) (= 12 (:points s)) (= 3 (:lines s)))))])

;; A layer naming no columns is given the panel's columns. Where the
;; panel has several columns on an axis -- here the series the line
;; layer writes -- the layer is given them as a series, pivots its own
;; data, and draws each column in that column's colour. So the twelve
;; points below come out in the three colours of the lines, the same
;; plot as the series written again on the point layer:

(-> sales
    (pj/lay-line :quarter [:revenue :cost :tax])
    (pj/lay-point))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)
                points (-> v
                           pj/plan
                           :panels
                           first
                           :layers
                           second)]
            (and (= 12 (:points s))
                 (= 3 (:lines s))
                 ;; the point layer is three groups, one per column
                 (= :point (:mark points))
                 (= 3 (count (:groups points)))
                 (= (pj/plot v)
                    (pj/plot (-> sales
                                 (pj/lay-line :quarter [:revenue :cost :tax])
                                 (pj/lay-point :quarter [:revenue :cost :tax])))))))])

;; The same holds for a layer naming its `:x` column and leaving `:y`
;; out, as `(pj/lay-point :quarter)` does. A layer that draws no series
;; reads its data as written, which has no `:value` or `:series` column,
;; so naming one of the columns a pivot makes is an error that suggests
;; leaving `:y` out of the layer, or writing the series on the layer
;; again:

(try
  (-> sales
      (pj/lay-line :quarter [:revenue :cost :tax])
      (pj/lay-point :quarter :value {:color :series}))
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [msg] (and (re-find #"names :value on :y, the value column" msg)
                 (re-find #"leave :y out of it -- \(pj/lay-point :quarter\)" msg)
                 (re-find #"write the series on it again: \(pj/lay-point :quarter \[:revenue :cost :tax\]\)" msg)))])

;; #### Series beside a layer on another column

;; A layer naming a column the pivot did not consume is drawn on the
;; series' panel, its column on the axis of the series' values. The
;; axis title lists the columns in the order the layers are written --
;; here the columns of the series, then the layer's column.
;; With no `:color` specified, the layer takes a colour and a legend
;; entry named after its column, beside the entries of the series:

(-> sales
    (pj/lay-bar :quarter [:revenue :cost] {:position :stack})
    (pj/lay-line :quarter :units))

(kind/test-last [(fn [v] (and (= 1 (:panels (pj/svg-summary v)))
                              (= "revenue, cost, units" (:y-label (pj/plan v)))
                              (= ["revenue" "cost" "units"]
                                 (mapv :label (:entries (:legend (pj/plan v)))))
                              (re-find #"Note: the :y axis holds :revenue .*:cost .*:units"
                                       (with-out-str (pj/plan v)))))])

;; A count of units and an amount of money do not belong on one axis,
;; and Plotje prints a Note that
;; `:units` takes a small part of the axis. Here the two belong in
;; panels of their own, arranged one above the other:

(pj/arrange [(pj/lay-bar sales :quarter [:revenue :cost] {:position :stack})
             (pj/lay-line sales :quarter :units)]
            {:cols 1})

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; #### A rule across every panel of a series

;; A layer naming no columns of its own is drawn on every panel.

(-> sales-by-region
    (pj/lay-bar :quarter [:revenue :cost] {:position :dodge})
    (pj/facet :region)
    (pj/lay-rule-h {:y-intercept 120}))

(kind/test-last
 ;; Two panels and a rule on each: the bars are polygons, so the two
 ;; lines are the rules.
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 2 (:panels s)) (= 2 (:lines s)))))])

;; ### Composites

;; #### Nested poses

;; `pj/arrange` places poses side by side. Each input is a pose, so a
;; series pose goes in a cell like any other.

(pj/arrange
 [(-> sales
      (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge}))
  (-> sales
      (pj/lay-line :quarter :units))])

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; A cell may be a composite itself, so an arranged pose can be
;; arranged again and the cell draws its own grid.

(pj/arrange
 [(pj/arrange
   [(-> sales
        (pj/lay-bar :quarter [:revenue :cost] {:position :dodge}))
    (-> sales
        (pj/lay-bar :quarter [:revenue :cost] {:position :stack}))]
   {:cols 1})
  (-> sales
      (pj/lay-line :quarter [:revenue :cost :tax]))])

(kind/test-last [(fn [v] (= 3 (:panels (pj/svg-summary v))))])

;; #### Sub-plots of faceted panels of series

(pj/arrange
 [(-> sales-by-region
      (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
      (pj/facet :region))
  (-> sales-by-region
      (pj/lay-line :quarter :units)
      (pj/facet :region))]
 {:width 900})

(kind/test-last [(fn [v] (= 4 (:panels (pj/svg-summary v))))])

;; #### Sub-plots read against one axis

(pj/arrange
 (vec (for [r ["EU" "AS"]]
        (-> sales-by-region
            (tc/select-rows (fn [row] (= r (:region row))))
            (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
            (pj/options {:title r}))))
 {:share-scales #{:y}
  :align-panels true})

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; #### A written-out composite of series

(pj/pose
 {:layout {:direction :vertical :weights [2 1]}
  :poses [(-> sales
              (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack}))
          (-> sales
              (pj/lay-line :quarter [:revenue :cost]))]})

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; #### Nested sub-plots

(pj/arrange
 [(pj/arrange
   [(-> sales
        (pj/lay-bar :quarter [:revenue :cost] {:position :dodge}))
    (-> sales
        (pj/lay-line :quarter [:revenue :cost]))]
   {:cols 1})
  (pj/arrange
   [(-> sales
        (pj/lay-area :quarter [:revenue :cost] {:position :stack}))
    (-> sales
        (pj/lay-point :quarter :units))]
   {:cols 1})]
 {:title "Measures four ways"})

(kind/test-last [(fn [v] (= 4 (:panels (pj/svg-summary v))))])

;; #### A titled grid of series

(pj/arrange
 (vec (for [pos [:identity :dodge :stack :fill]]
        (-> sales
            (pj/lay-bar :quarter [:revenue :cost :tax] {:position pos})
            (pj/options {:title (name pos)}))))
 {:cols 2})

(kind/test-last [(fn [v] (= 4 (:panels (pj/svg-summary v))))])

;; #### A grid of panels of series

;; A grid of panels of series is an arrangement of series poses, each
;; pose reading its own columns:

(pj/arrange
 [(-> sales (pj/lay-line :quarter [:revenue :cost]))
  (-> sales (pj/lay-line :quarter [:tax :units]))])

(kind/test-last [(fn [v] (= {:panels 2 :lines 4}
                            (select-keys (pj/svg-summary v) [:panels :lines])))])

;; `pj/facet` splits a series into panels by a column, as in
;; [Panels from the key column](#panels-from-the-key-column);
;; `pj/arrange` places series poses that read different columns, as
;; here.

;; ### Errors and look-alikes

;; #### Series that report an error

;; The sections above show the errors a writer meets most often. The
;; rest of the set, with the message each one gives:

(kind/table
 {:column-names ["written" "what it reports"]
  :row-vectors
  (mapv (fn [[written f]]
          [(kind/code written)
           (try (do (pj/plot (f)) "draws")
                (catch Throwable e (first (str/split (ex-message e) #"\. "))))])
        [["{:color [:revenue :cost :tax]}"
          #(-> sales (pj/lay-point :quarter :revenue {:color [:revenue :cost :tax]}))]
         ["{:series [:revenue]}"
          #(-> sales (pj/lay-bar :quarter {:series [:revenue]}))]
         ["[:revenue 42]"
          #(-> sales (pj/lay-bar :quarter {:series [:revenue 42]}))]
         ["[:revenue :nope]"
          #(-> sales (pj/lay-bar :quarter [:revenue :nope]))]
         ["a mapping already naming a consumed column"
          #(-> sales (pj/pose {:x :quarter :y [:revenue :cost :tax] :color :revenue})
               pj/lay-bar)]
         ["a pose carrying no data"
          #(-> (pj/pose) (pj/lay-bar :quarter [:revenue :cost]))]
         ["{:y-min [:cost :tax]}"
          #(-> sales (pj/lay-errorbar :quarter :revenue {:y-min [:cost :tax]}))]
         ["[:revenue :outlet]"
          #(-> sales-by-region (pj/lay-bar :quarter [:revenue :outlet]))]])})

(kind/test-last
 ;; The table renders the messages as strings, so the assertion reads
 ;; the calls again rather than reading the table.
 [(fn [t] (and (= 8 (count (:row-vectors t)))
               (every? (fn [f] (try (pj/plot (f)) false (catch Throwable _ true)))
                       [#(-> sales (pj/lay-point :quarter :revenue {:color [:revenue :cost :tax]}))
                        #(-> sales (pj/lay-bar :quarter {:series [:revenue]}))
                        #(-> sales (pj/lay-bar :quarter {:series [:revenue 42]}))
                        #(-> sales (pj/lay-bar :quarter [:revenue :nope]))
                        #(-> sales (pj/pose {:x :quarter :y [:revenue :cost :tax] :color :revenue})
                             pj/lay-bar)
                        #(-> (pj/pose) (pj/lay-bar :quarter [:revenue :cost]))
                        #(-> sales (pj/lay-errorbar :quarter :revenue
                                                    {:y-min [:cost :tax]}))
                        #(-> sales-by-region
                             (pj/lay-bar :quarter [:revenue :outlet]))])))])

;; #### What is not a series

;; A vector on `:group` is one compound key rather than several series.
;; Region combined with outlet gives four keys, so the line is drawn in
;; four pieces:

(-> sales-by-region
    (pj/lay-line :quarter :revenue {:group [:region :outlet]}))

(kind/test-last [(fn [v] (= 4 (:lines (pj/svg-summary v))))])

;; A vector whose elements are not column references is whatever the
;; aesthetic it is written on reads it as. A dash pattern is two
;; lengths, not two columns to pivot:

(-> sales
    (pj/lay-line :quarter :revenue {:stroke-dash [5 5]}))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 1 (:panels s))
                 (= 1 (count (:dash-patterns s))))))])

;; ## See Also
;;
;; - [Faceting](./plotje_book.faceting.html) -- panels from a column's
;;   values
;; - [Arranging Poses](./plotje_book.composition.html) -- `pj/arrange`
;;   and grids of poses
;; - [Layer Types](./plotje_book.layer_types.html#positions) -- the
;;   position adjustments
