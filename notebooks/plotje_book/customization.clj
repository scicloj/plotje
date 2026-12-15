;; # Customization
;;
;; How to adjust the look of a plot: dimensions, labels, tick text,
;; mark styling, themes, and legend placement. Where a mark
;; goes, as opposed to how it looks, is
;; [Placing Marks](./plotje_book.placing_marks.html). What a scale is
;; and what each aesthetic's scale takes is
;; [Scales](./plotje_book.scales.html).
;;
;; Other appearance topics live in their natural homes:
;; column-to-aesthetic mapping in
;; [Core Concepts](./plotje_book.core_concepts.html#mappings-and-layers), reference
;; lines and bands in
;; [Core Concepts](./plotje_book.core_concepts.html#reference-lines-and-bands) (at
;; written values) and
;; [Timelines](./plotje_book.timelines.html#annotated-time-series) (temporal intercepts),
;; and tooltips/brushing in
;; [Interactivity](./plotje_book.interactivity.html#tooltips).

(ns plotje-book.customization
  (:require
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   ;; Clojure2d -- palette and gradient discovery
   [clojure2d.color :as c2d]))

;; ## Dimensions
;;
;; `:width` and `:height` set the size of the canvas in drawing units,
;; and a file written by `pj/save` has that size. The pages of this
;; book scale every plot to the width of the text column, so on these
;; pages `:width` and `:height` change the plot's proportions. Text and
;; marks keep their size in drawing units, so on a larger canvas they
;; take up less of the whole plot.

;; A canvas twice as wide as it is tall:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:width 800 :height 400}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 800 (:width s))
                                (= 400 (:height s)))))])

;; The same width at half the height. The points and the text keep
;; their size, and the panel is shorter:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:width 800 :height 200}))

(kind/test-last
 [(fn [v]
    (let [taller (-> (rdatasets/datasets-iris)
                     (pj/lay-point :sepal-length :sepal-width {:color :species})
                     (pj/options {:width 800 :height 400}))
          font-sizes (fn [fr] (set (re-seq #":font-size [0-9.]+" (str (pj/plot fr)))))
          s (pj/svg-summary v)]
      (and (= 150 (:points s))
           (= 800 (:width s))
           (= 200 (:height s))
           (= (:sizes s) (:sizes (pj/svg-summary taller)))
           (= (font-sizes v) (font-sizes taller))
           (< (:panel-height (pj/plan v)) (:panel-height (pj/plan taller))))))])

;; ## Titles and Labels

;; Override axis labels and add a title.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:title "Iris Sepal Measurements"
                 :x-label "Length (cm)"
                 :y-label "Width (cm)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (some #{"Iris Sepal Measurements"} (:texts s)))))])

;; Add a subtitle and caption for context.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:title "Iris Measurements"
                 :subtitle "Sepal dimensions across three species"
                 :caption "Source: Fisher's Iris dataset (1936)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                ;; the prose below lists every legend label
                                (= #{:color-label :fill-label :size-label
                                     :alpha-label :shape-label}
                                   (set (filter #(re-find #"-label$" (name %))
                                                (keys (dissoc pj/plot-option-docs
                                                              :x-label :y-label)))))
                                (some #{"Iris Measurements"} (:texts s))
                                (some (fn [t] (.contains ^String t "Sepal dimensions")) (:texts s)))))])

;; Legend titles default to the column name. Override with
;; `:color-label`, `:fill-label`, `:size-label`, `:alpha-label`, or
;; `:shape-label`.
;; Each is the outermost scope of the aesthetic's own `:label`, which
;; titles one mapping or one layer and wins where both are written --
;; [Scales](./plotje_book.scales.html#titling-a-scale) has that
;; spelling:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:color-label "Species (override)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (some #{"Species (override)"} (:texts s)))))])

;; The size legend title comes from `:size-label`:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:size :petal-length})
    (pj/options {:size-label "Petal length (override)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (some #{"Petal length (override)"} (:texts s)))))])

;; And `:alpha-label` overrides the alpha legend title:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:alpha :petal-length})
    (pj/options {:alpha-label "Petal length (override)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (some #{"Petal length (override)"} (:texts s)))))])

;; `:shape-label` overrides the shape legend title. Naming it also
;; splits a merged color-and-shape legend back into two, since asking
;; for a separate name is asking for a separate legend:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species :shape :species})
    (pj/options {:shape-label "Marker (override)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (+ (:points s) (:polygons s)))
                                (some #{"Marker (override)"} (:texts s)))))])

;; ### Color and fill
;;
;; Most marks expose `:color` as the encoding aesthetic -- scatter
;; dots, lines, bar interiors, area fills, violins, lollipops -- all
;; styled with `:color` and named via `:color-label` in the legend.
;; The separate `:fill` aesthetic is currently reserved for the heatmap
;; family: `lay-tile` (and the `:density-2d` output beneath
;; `lay-density-2d`) reads the encoded value as a continuous fill.
;; The tile's legend is titled with the name of the column the tile
;; fills from -- `z` here:

(-> {:x [1 2 3 1 2 3] :y [1 1 1 2 2 2] :z [10 20 30 40 50 60]}
    (pj/lay-tile :x :y {:fill :z}))

(kind/test-last [(fn [v] (let [texts (set (:texts (pj/svg-summary v)))]
                           (and (texts "z")
                                (not (texts "fill")))))])

;; `:fill-label` gives the legend a title of your own:

(-> {:x [1 2 3 1 2 3] :y [1 1 1 2 2 2] :z [10 20 30 40 50 60]}
    (pj/lay-tile :x :y {:fill :z})
    (pj/options {:fill-label "Score"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (some #{"Score"} (:texts s))
                                (pos? (:visible-tiles s)))))])

;; A fill's settings fall back to the color ones -- a tile with no
;; `:fill-range` is drawn in the `:color-range` gradient -- and the
;; title reads the same way, so where no `:fill-label` is given,
;; `:color-label` titles the tile's legend:

(-> {:x [1 2 3 1 2 3] :y [1 1 1 2 2 2] :z [10 20 30 40 50 60]}
    (pj/lay-tile :x :y {:fill :z})
    (pj/options {:color-label "Score"}))

(kind/test-last [(fn [v] (some #{"Score"} (:texts (pj/svg-summary v))))])

;; **Coming from ggplot2.** ggplot's `color=` (stroke) and `fill=`
;; (interior) split is partial in Plotje today. On filled marks like
;; `lay-bar` and `lay-area` the `:color` aesthetic paints the interior,
;; and on `lay-violin` and `lay-boxplot` it paints the interior and the
;; outline both; there is no separate stroke aesthetic, and `:fill` is
;; not accepted. `pj/lay-density` and `pj/lay-area` take a written
;; `:stroke` color for an outline along the top of the filled area (see
;; [Distributions](./plotje_book.distributions.html#density-with-fill-and-outline));
;; other layer types print a warning for it. A `lay-bar` styled with `{:color :species}`
;; produces one filled polygon per category:

(-> (rdatasets/datasets-iris)
    (pj/lay-bar :species {:color :species}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)
                               fills (disj (:colors s) "none")]
                           (and (= 3 (:polygons s))
                                ;; three distinct interior colors
                                (= 3 (count fills)))))])

;; ## Rotating tick labels

;; When a categorical x-axis has many categories, or long category
;; names, the tick labels run into each other and become hard to
;; read. Rotate them with `:x-tick-angle`, given in degrees. A positive
;; angle turns a label clockwise on screen, so a value of -45 is the
;; common diagonal that reads upward from left to right, keeping the
;; text legible while saving horizontal room. ggplot2 turns the other
;; way: its `element_text(angle = 45)` draws what -45 draws here.

(-> {:product (map #(str "Product " %) (range 12))
     :revenue [120 95 140 60 175 80 110 150 90 130 70 160]}
    (pj/lay-bar :product :revenue)
    (pj/options {:x-tick-angle -45}))

(kind/test-last [(fn [v] (and (= 12 (:polygons (pj/svg-summary v)))
                              (.contains ^String (pr-str (pj/plot v)) "rotate(-45")))])

;; Plotje reserves extra vertical space below the panel for the
;; angled labels, worked out from the angle and the length of the
;; longest label. When that automatic estimate
;; reserves too much or too little, set `:x-tick-label-pad` (in
;; drawing units) to control the reserved height directly:

(-> {:product (map #(str "Product " %) (range 12))
     :revenue [120 95 140 60 175 80 110 150 90 130 70 160]}
    (pj/lay-bar :product :revenue)
    (pj/options {:x-tick-angle -45
                 :x-tick-label-pad 90}))

(kind/test-last [(fn [v] (= 12 (:polygons (pj/svg-summary v))))])

;; A label rotated this way extends down and to the left of its
;; tick, and the plot widens its left margin as far as the first label
;; reaches, so that label stays on the canvas.
;;
;; `:y-tick-angle` turns the y-axis tick labels the same way. At 90 or
;; -90 each label runs along the axis, centred on its tick, which
;; leaves room for long category names beside a horizontal bar chart,
;; as long as each name fits the space between two ticks -- see
;; [Known Limitations](./plotje_book.known_limitations.html#layout-and-visuals):

(-> {:team ["Operations" "Research" "Customer support"]
     :headcount [42 17 29]}
    (pj/lay-bar :team :headcount)
    (pj/coord :flip)
    (pj/options {:y-tick-angle -90}))

(kind/test-last [(fn [v] (and (= 3 (:polygons (pj/svg-summary v)))
                              (.contains ^String (pr-str (pj/plot v)) "rotate(-90")))])

;; ## Grouping digits in large numbers

;; A count in the hundreds of thousands is hard to read as a run of
;; digits: a reader has to count places to tell 462389 from 46238.
;; `:thousands-separator` inserts a string between each group of three
;; digits, in numeric tick labels and in the text that
;; `pj/lay-text` and `pj/lay-label` take from a column.
;;
;; It is off by default. Numbers are left as they are unless you ask,
;; because grouping is wrong for a value that is an identifier rather
;; than a quantity -- a year axis would read 2,026.

(-> {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"]
     :tickets   [462389 181444 163294]}
    (pj/lay-bar :tickets :violation)
    (pj/lay-label :tickets :violation {:text :tickets :align-x :right})
    (pj/options {:thousands-separator ","}))

(kind/test-last
 [(fn [v]
    (let [texts (set (:texts (pj/svg-summary v)))]
      (and (contains? texts "462,389")
           (contains? texts "100,000"))))])

;; The separator is whatever string you pass, so conventions other than
;; the comma work too -- a space, or the point used across much of
;; Europe:

(-> {:violation ["Meter Expired" "Over Time Limit"]
     :tickets   [462389 181444]}
    (pj/lay-bar :tickets :violation)
    (pj/lay-label :tickets :violation {:text :tickets :align-x :right})
    (pj/options {:thousands-separator "."}))

(kind/test-last
 [(fn [v] (contains? (set (:texts (pj/svg-summary v))) "462.389"))])

;; Grouping widens the tick labels, and the space reserved for them
;; grows to match, so a grouped axis does not push its labels into the
;; panel. Here the same data drawn both ways gives a narrower panel once
;; the separators appear:

(let [panel-width (fn [opts]
                    (-> {:x [1 2 3] :y [1000000 2000000 3000000]}
                        (pj/lay-point :x :y)
                        (pj/options opts)
                        pj/plan
                        :panel-width))]
  {:ungrouped (panel-width {})
   :grouped (panel-width {:thousands-separator ","})})

(kind/test-last
 [(fn [m] (< (:grouped m) (:ungrouped m)))])

;; Only the digits to the left of the decimal point are grouped:

(-> {:x [1] :y [1] :amount [1234.56]}
    (pj/lay-label :x :y {:text :amount})
    (pj/options {:thousands-separator ","}))

(kind/test-last
 [(fn [v] (contains? (set (:texts (pj/svg-summary v))) "1,234.56"))])

;; Grouping applies to the numbers that measure something: tick labels on
;; a numeric axis, the text `pj/lay-text` and `pj/lay-label` take from a
;; column, and the values a size, alpha or gradient legend prints. Category names,
;; color and shape legend labels, and facet strip labels are left alone,
;; because those name a group rather than measure it.
;;
;; A year falls on either side of that, depending on how it is used.
;; Plotted on a numeric axis it is a quantity, so it groups:

(-> (for [y (range 2020 2031)] {:year y :revenue (* 1000 (- y 2019))})
    (pj/lay-point :year :revenue)
    (pj/options {:thousands-separator ","})
    pj/plan
    :panels
    first
    :x-ticks
    :labels)

(kind/test-last
 [(fn [labels] (= "2,020" (first labels)))])

;; Used as categories, the same years name four groups, so they are left
;; alone -- even with a grouped axis beside them:

(-> (for [y (range 2020 2024)] {:year y :revenue (* 1000 (- y 2019))})
    (pj/lay-bar :year :revenue {:x-type :categorical})
    (pj/options {:thousands-separator ","})
    pj/plan
    :panels
    first
    :x-ticks
    :labels)

(kind/test-last
 [(fn [labels] (= ["2020" "2021" "2022" "2023"] (vec labels)))])

;; A size legend groups its values, so it reads the same way as the axis
;; beside it, while the color legend's category names do not:

(->> (-> (for [i (range 8)] {:xx (double i) :yy (double i)
                             :volume (* 100000 (inc i)) :region (str "region " i)})
         (pj/lay-point :xx :yy {:size :volume :color :region})
         (pj/options {:thousands-separator ","})
         pj/svg-summary
         :texts)
     (filter #(re-find #"," %))
     distinct
     sort)

(kind/test-last
 [(fn [texts]
    (and (= ["100,000" "200,000" "300,000" "400,000" "500,000"
                  "600,000" "700,000" "800,000"]
                 (vec texts))
            ;; A gradient legend groups its numbers too.
            (some #{"40,000"}
                  (-> {:xx [1 2 3] :yy [1 2 3] :volume [1000 25000 99000]}
                      (pj/lay-point :xx :yy {:color :volume})
                      (pj/options {:thousands-separator ","})
                      pj/svg-summary
                      :texts))))])

;; ## Writing the decimal point

;; Some cultures write the decimal point as a comma: 1234,5 rather than
;; 1234.5. `:decimal-separator` names the string to draw in that place,
;; in the same text `:thousands-separator` groups. It is off by default
;; too. The two usually go together -- where the point groups the digits,
;; the comma separates the fraction, giving 1.234,5.

(-> {:region ["North" "South" "East"]
     :profit [1234.5 1500.25 2680.75]}
    (pj/lay-bar :profit :region)
    (pj/lay-label :profit :region {:text :profit :align-x :right})
    (pj/options {:thousands-separator "." :decimal-separator ","}))

;; Each bar is labelled with its own value, so 1.234,5 shows both
;; separators in one number. The ticks below land on round hundreds and
;; have no decimal part to write, so they show only the grouping.

(kind/test-last
 [(fn [v]
    (let [texts (set (:texts (pj/svg-summary v)))]
      (and (contains? texts "1.234,5")
           (contains? texts "2.680,75")
           (some (fn [t] (re-matches #"\d\.\d00" t)) texts))))])

;; ## Tick placement and text
;;
;; An axis scale carries the keys that place and word its tick
;; marks. What each of those keys means, and everything else a scale
;; does, is in [Scales](./plotje_book.scales.html). The recipe here is
;; the case where the axis is indexed by number and the labels should
;; be words.
;;
;; `:breaks` pins the values that get a tick, and `:tick-labels` gives each
;; one its text -- one label per break. This tile heatmap is indexed by
;; day number, 1 to 7, and its ticks read as days:

(-> (for [day (range 1 8) hour (range 0 24)]
      {:day day :hour hour :load (+ (* 0.3 (Math/sin (* 0.5 hour)))
                                    (* 0.2 (mod day 3)))})
    (pj/lay-tile :day :hour {:fill :load})
    (pj/scale :x {:breaks [1 2 3 4 5 6 7]
                  :tick-labels ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]})
    (pj/options {:title "Weekly Load by Hour"}))

(kind/test-last
 [(fn [v] (let [texts (set (:texts (pj/svg-summary v)))]
            (every? texts ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"])))])

;; Crowded tick labels have two other remedies: rotate them, which the
;; Rotating tick labels section above covers, or thin them to a chosen
;; count with `:n-ticks`, which
;; [Scales](./plotje_book.scales.html#where-the-ticks-go) covers. How
;; the digits within a tick label are written is set separately, in the
;; two sections on grouping digits and on the decimal point above.

;; ## Mark Styling

;; Pass `:alpha` and `:size` directly to layer functions.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species :alpha 0.5 :size 5}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 150 (:points s))
                                (contains? (:alphas s) 0.5)
                                (contains? (:sizes s) 5.0))))])

;; `:size` controls line thickness on line-based marks:

(-> {:x [1 2 3 4 5] :y [2 4 3 5 4]}
    (pj/lay-line :x :y {:size 3}))

(kind/test-last [(fn [v] (= 1 (:lines (pj/svg-summary v))))])

;; `:stroke-dash` draws a line dashed or dotted, so a projected or
;; reference series reads apart from measured data. Pass a named preset
;; or a raw `[dash gap]` pattern in drawing units.
;;
;; `:dashed`:

(-> {:x [1 2 3 4 5] :y [2 4 3 5 4]}
    (pj/lay-line :x :y {:stroke-dash :dashed}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:dashed-lines s))
                                (contains? (:dash-patterns s) "6.00 4.00"))))])

;; `:dotted` -- a shorter dash and gap:

(-> {:x [1 2 3 4 5] :y [2 4 3 5 4]}
    (pj/lay-line :x :y {:stroke-dash :dotted}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:dashed-lines s))
                                (contains? (:dash-patterns s) "1.00 3.00"))))])

;; `:solid` is the default -- an unbroken line, so no dash pattern:

(-> {:x [1 2 3 4 5] :y [2 4 3 5 4]}
    (pj/lay-line :x :y {:stroke-dash :solid}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:lines s))
                                (= 0 (:dashed-lines s)))))])

;; A raw `[dash gap]` vector sets the pattern directly, in drawing
;; units -- here a long dash and a short gap:

(-> {:x [1 2 3 4 5] :y [2 4 3 5 4]}
    (pj/lay-line :x :y {:stroke-dash [12 4]}))

(kind/test-last [(fn [v] (contains? (:dash-patterns (pj/svg-summary v)) "12.00 4.00"))])

;; `:stroke-dash` sets one pattern for the whole layer and does not read
;; a column, so a column name, or a preset other than `:solid`,
;; `:dashed` and `:dotted`, reports an error:

(try
  (-> {:x [1 2 3] :y [1 3 2] :g ["p" "q" "p"]}
      (pj/lay-line :x :y {:stroke-dash :g})
      pj/plan)
  (catch Exception e
    (ex-message e)))

(kind/test-last
 [(fn [m] (re-find #":stroke-dash is one dash pattern" m))])

;; Alpha works on bars and polygons too.

(-> (rdatasets/datasets-iris)
    (pj/lay-bar :species {:alpha 0.4}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 3 (:polygons s))
                                (contains? (:alphas s) 0.4))))])

;; ## Text Placement
;;
;; Where a text mark goes -- anchoring it to its point, shifting it by a
;; distance on the page, placing it at a value rather than a column, or
;; on the panel rather than in the data -- is the subject of
;; [Placing Marks](./plotje_book.placing_marks.html#anchoring-a-text-mark). The rest of this
;; chapter covers how text looks once it is placed.

;; ## Bold and Italic Text
;;
;; A label placed on top of the data has to be read against it. Where
;; `:align-x` and `:align-y` move the text, two further options change
;; how it is drawn:
;;
;; - `:font-weight` -- `:normal` or `:bold` (default `:normal`)
;; - `:font-style` -- `:normal` or `:italic` (default `:normal`)
;;
;; The two are independent, so a label can be both bold and italic. Both
;; apply to `pj/lay-text` and `pj/lay-label`, and to both output formats:
;; the SVG backend writes them as font attributes and the PNG backend
;; draws with the matching Java font style.
;;
;; Bold picks one label out of several. Here the peak is emphasized and
;; the two ordinary points are left plain:

(-> {:x [1 2 3] :y [2 3 1]}
    (pj/lay-point :x :y {:size 5 :color "#888888"})
    (pj/lay-text :x :y {:text :tag :align-x :center :align-y :bottom
                        :data {:x [1 3] :y [2 1] :tag ["steady" "dip"]}})
    (pj/lay-text :x :y {:text :tag :align-x :center :align-y :bottom
                        :font-weight :bold
                        :data {:x [2] :y [3] :tag ["peak"]}}))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)]
      (and (= 1 (:bold-texts s))
           (= 0 (:italic-texts s))
           (every? (set (:texts s)) ["steady" "dip" "peak"]))))])

;; Italic reads as an aside -- a remark about the data rather than a
;; value taken from it. On `pj/lay-label` it sits in the same background
;; box as any other label text:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species :alpha 0.5})
    (pj/lay-label {:text :note :font-style :italic
                   :data {:sepal-length [7.0] :sepal-width [4.2]
                          :note ["setosa sits apart"]}}))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)]
      (and (= 1 (:italic-texts s))
           (= 0 (:bold-texts s)))))])

;; ## Text on a Background Box
;;
;; Text placed over dense data competes with the marks underneath. A
;; background box separates the two: `:box` draws the text on a white
;; panel with rounded corners and a thin border.
;;
;; `pj/lay-label` is the same layer type with the box switched on, so
;; every option in this section applies to both. These two produce the
;; same plot:

(-> {:x [1] :y [1]}
    (pj/lay-label :x :y {:text :tag :data {:x [1] :y [1] :tag ["a boxed label"]}}))

(-> {:x [1] :y [1]}
    (pj/lay-text :x :y {:text :tag :box true
                        :data {:x [1] :y [1] :tag ["a boxed label"]}}))

(kind/test-last
 [(fn [v]
    (and (= 1 (:label-boxes (pj/svg-summary v)))
         ;; "the same plot" is meant literally -- the two render to the
         ;; same bytes, which is checkable because a clip-path id is
         ;; derived from its region rather than from a running counter
         (= (str (pj/plot v))
            (str (pj/plot (-> {:x [1] :y [1]}
                              (pj/lay-label :x :y {:text :tag
                                                   :data {:x [1] :y [1]
                                                          :tag ["a boxed label"]}})))))))])

;; Pass a map to shape the box. `:corner-radius` is how round the corners
;; are, in drawing units -- three labels at decreasing radius, the last
;; square.
;;
;; A box sits at its data point, so it would cover the very point it
;; labels. `:offset-x` moves each label clear of its point by a distance
;; on the page, in drawing units, whatever the `:x` axis holds -- see
;; [Placing Marks](./plotje_book.placing_marks.html#shifting-a-mark-by-a-distance-on-the-page):

(-> {:x [1 1 1] :y [3 2 1]}
    (pj/lay-point :x :y {:size 5 :color "#888888"})
    (pj/lay-label :x :y {:text :tag :box {:corner-radius 8}
                         :align-x :left :offset-x 12
                         :data {:x [1] :y [3] :tag ["corner-radius 8"]}})
    (pj/lay-label :x :y {:text :tag :align-x :left :offset-x 12
                         :data {:x [1] :y [2] :tag ["the default, 3"]}})
    (pj/lay-label :x :y {:text :tag :box {:corner-radius 0}
                         :align-x :left :offset-x 12
                         :data {:x [1] :y [1] :tag ["corner-radius 0"]}}))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)]
      (and (= 3 (:label-boxes s))
           (= 3 (:points s))
           (= [8.0 3.0 0.0]
              (->> (pj/plan v)
                   :panels
                   first
                   :layers
                   (filter #(= :text (:mark %)))
                   (mapv #(-> %
                              :style
                              :box
                              :corner-radius)))))))])

;; `{:box false}` on `pj/lay-label` leaves the text bare, the same as
;; calling `pj/lay-text`:

(-> {:x [1] :y [1]}
    (pj/lay-label :x :y {:text :tag :box false
                         :data {:x [1] :y [1] :tag ["bare text"]}}))

(kind/test-last
 [(fn [v]
    (and (zero? (:label-boxes (pj/svg-summary v)))
         (= (str (pj/plot v))
            (str (pj/plot (-> {:x [1] :y [1]}
                              (pj/lay-text :x :y {:text :tag
                                                  :data {:x [1] :y [1]
                                                         :tag ["bare text"]}})))))))])

;; ## Reference Line and Band Appearance
;;
;; Reference lines and bands are introduced in
;; [Core Concepts](./plotje_book.core_concepts.html#reference-lines-and-bands); on temporal
;; axes, intercepts can be `LocalDate` / `Instant` values -- see
;; [Timelines](./plotje_book.timelines.html#annotated-time-series). This section covers
;; the appearance defaults you can override.
;;
;; They take `:offset-x` and `:offset-y` like any other layer, so a
;; rule can sit a fixed distance from the value it marks -- a line
;; drawn just above a threshold rather than on it. They take `:in` too:
;; `{:in :drawing-area}` reads the intercept as drawing units from the
;; top left of the panel background rather than as a data value.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:alpha 0.4})
    (pj/lay-rule-h {:y-intercept 3.0 :color "#cc3311"})
    (pj/lay-rule-h {:y-intercept 3.0 :color "#4477aa" :offset-y -25}))

(kind/test-last
 [(fn [fr]
    ;; The two rules are ordinary layers on the panel, so the offset is
    ;; read off the layer beside the point layer that has none.
    (= [nil nil -25]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (mapv :offset-y))))])
;;
;; Shaded bands draw at a default opacity of 0.15:

(:band-opacity (pj/config))

(kind/test-last [(fn [v] (= 0.15 v))])

;; Pass `{:alpha ...}` on a band layer to override:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/lay-band-v {:x-min 5.5 :x-max 6.5})
    (pj/lay-band-h {:y-min 3.0 :y-max 3.5 :alpha 0.3}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 150 (:points s))))])

;; A band with no `:color` of its own is drawn in `:band-color`, mid
;; grey by default:

(:band-color (pj/config))

(kind/test-last [(fn [v] (= "#7F7F7F" v))])

;; Like `:rule-color`, it can be set for one plot in `pj/options`, or for
;; every plot in the configuration:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/lay-band-v {:x-min 5.5 :x-max 6.5})
    (pj/options {:band-color "#2a9d8f"}))

(kind/test-last [(fn [v] (let [band (->> (pj/plan v)
                                         :panels
                                         first
                                         :layers
                                         (filter #(= :band-v (:mark %)))
                                         first)]
                           ;; #2a9d8f is 42, 157, 143 out of 255
                           (= [(/ 42 255.0) (/ 157 255.0) (/ 143 255.0) 1.0]
                              (:color band))))])

;; An intercept and a band edge must be written values (numbers, or
;; temporal values on a time axis); a column name in their place
;; reports an error. So `pj/lay-rule-h` cannot read one intercept per
;; panel from a column, as ggplot2's
;; `geom_hline(data = means, aes(yintercept = m))` does, and a rule
;; added once appears at the same intercept on every panel of the
;; faceted pose.
;;
;; A line layer with data of its own draws a different reference value
;; in each panel. A facet divides a layer's own data by the facet's
;; column, where that data has the column, so two rows for each species
;; draw a line at that species' own height:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    pj/lay-point
    (pj/lay-line {:data {:species ["setosa" "setosa" "versicolor" "versicolor" "virginica" "virginica"]
                         :sepal-length [4.3 7.9 4.3 7.9 4.3 7.9]
                         :sepal-width [3.5 3.5 2.8 2.8 3.0 3.0]}
                  :color "#cc3311"})
    (pj/facet :species))

(kind/test-last [(fn [v] (and (= 3 (:lines (pj/svg-summary v)))
                              ;; one line in each panel, from the two rows of its species
                              (= [1 1 1]
                                 (->> v
                                      pj/plan
                                      :panels
                                      (mapv #(-> %
                                                 :layers
                                                 second
                                                 :groups
                                                 count))))))])

;; Reference lines accept `:stroke-dash` too, so a threshold or target
;; line can read as dashed or dotted rather than solid:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/lay-rule-v {:x-intercept 6.0 :color "gray" :stroke-dash :dashed}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 1 (:dashed-lines s))
                                (contains? (:dash-patterns s) "6.00 4.00")
                                ;; A column name as the intercept reports
                                ;; an error, as the paragraph above says.
                                (try (-> (rdatasets/datasets-iris)
                                         (pj/lay-point :sepal-length :sepal-width)
                                         (pj/lay-rule-h {:y-intercept :petal-width})
                                         pj/plan)
                                     false
                                     (catch Exception e
                                       (boolean (re-find #"requires a finite numeric or temporal :y-intercept"
                                                         (ex-message e))))))))])

;; A rule's width comes from `:size` and its opacity from `:alpha`, so a
;; broad faint line can sit behind the data rather than cutting across
;; it. The rule is written before the points here, so it is drawn under
;; them -- layers paint in the order they are added, and these are
;; layers:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    (pj/lay-rule-h {:y-intercept 3.0 :size 8 :alpha 0.3 :color "#cc3311"})
    (pj/lay-point {:color :species}))

(kind/test-last
 [(fn [fr]
    (let [layers (-> fr
                     pj/plan
                     :panels
                     first
                     :layers)]
      (and (= [:rule-h :point] (mapv :mark layers))
           (= 8 (:stroke-width (:style (first layers))))
           (= 0.3 (:opacity (:style (first layers)))))))])

;; ## Discovering Palettes and Gradients
;;
;; A `:color` or `:fill` scale spans a palette or a gradient, named with
;; the `:color-values` and `:color-range` plot options --
;; [Scales](./plotje_book.scales.html#the-colors-a-scale-spans) covers
;; what they do. This section is the catalogue of what there is to name.
;;
;; Plotje delegates color to the
;; [clojure2d](https://github.com/Clojure2D/clojure2d) library, which
;; bundles thousands of named palettes and gradients. Use
;; `clojure2d.color/find-palette` and `clojure2d.color/find-gradient`
;; to search by regex pattern.

;; Find palettes whose name contains "budapest".

(c2d/find-palette #"budapest")

(kind/test-last [(fn [v] (and (sequential? v) (some #{:grand-budapest-1} v)))])

;; Find palettes whose name contains "set".

(c2d/find-palette #"^:set")

(kind/test-last [(fn [v] (and (sequential? v) (some #{:set1} v)))])

;; Find gradients related to "viridis".

(c2d/find-gradient #"viridis")

(kind/test-last [(fn [v] (and (sequential? v) (some #{:viridis/viridis} v)))])

;; `c2d/palette` returns the colors for a given name.
;; Each color is a clojure2d `Vec4` (RGBA, 0-255 range).

(c2d/palette :grand-budapest-1)

(kind/test-last [(fn [v] (and (sequential? v) (pos? (count v))))])

;; ### Colorblind-friendly palettes
;;
;; For presentations and publications, consider palettes designed for
;; colorblind readers. Several good options are built in:
;;
;; - `:set2` -- muted qualitative, 8 colors
;; - `:dark2` -- dark qualitative, 8 colors
;; - `:khroma/okabeito` -- designed specifically for color vision deficiency
;; - `:tableau-10` -- Tableau default, high contrast

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:color-values :khroma/okabeito}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; ## Theme
;;
;; Customize background color, grid color, and font size.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:title "White Theme"
                 :theme {:bg "#FFFFFF" :grid "#EEEEEE" :font-size 10}}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 150 (:points s))))])

;; ## Legend Position
;;
;; Control where the legend appears: `:right` (default), `:bottom`,
;; `:top`, or `:none`.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:legend-position :bottom}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (< (:width s) 700))))])

;; Legend on top:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:legend-position :top}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; A gradient legend at the top or the bottom is drawn as a horizontal
;; bar, with its tick labels underneath:

(-> {:x [1 2 3 1 2 3] :y [1 1 1 2 2 2] :z [10 20 30 40 50 60]}
    (pj/lay-tile :x :y {:fill :z})
    (pj/options {:legend-position :bottom}))

(kind/test-last
 [(fn [v]
    (let [layout (:layout (pj/plan v))]
      ;; The legend takes a band of height below the panel and no
      ;; column beside it.
      (and (pos? (:legend-h layout))
           (zero? (:legend-w layout)))))])

;; No legend at all -- useful when the color encoding is documented
;; in the title or caption rather than a separate legend. The panel
;; takes the full width since no legend strip is reserved:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:legend-position :none}))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)
          plan (pj/plan (-> (rdatasets/datasets-iris)
                            (pj/lay-point :sepal-length :sepal-width {:color :species})
                            (pj/options {:legend-position :none})))]
      (and (= 150 (:points s))
           (zero? (get-in plan [:layout :legend-w])))))])

;; Legends that do not fit down the side of the plot continue in a
;; second column to the right. The four legends below fit in one column
;; on a plot 400 high, the default, and take two on a plot 300 high:

(-> {:a [1 2 3 4] :b [1 2 3 4] :c ["p" "q" "r" "s"]
     :z [1 2 3 4] :w [0.1 0.5 0.7 1] :h ["u" "v" "w" "x"]}
    (pj/lay-point :a :b {:color :c :size :z :alpha :w :shape :h})
    (pj/options {:height 300}))

(kind/test-last
 [(fn [v]
    (let [columns (fn [pose]
                    (->> pose
                         pj/plan
                         :layout
                         :legend-columns
                         (mapv #(mapv :kind (:legends %)))))]
      (and (= [[:color :size] [:alpha :shape]] (columns v))
           (= 1 (count (columns (pj/options v {:height 400})))))))])

;; ## Legend Text Size
;;
;; A legend printed small is hard to read on a slide or a poster.
;; `:legend-font-size` sets the font size of a legend's entries and
;; numbers, and the legend's title is drawn one unit larger. The
;; option reaches every legend of the plot -- color, size, alpha and
;; shape -- wherever `:legend-position` places the legend.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:legend-font-size 14}))

(kind/test-last
 [(fn [v]
    (let [legend-w (fn [pose] (get-in (pj/plan pose) [:layout :legend-w]))]
      ;; The layout measures legend text at the size the renderer
      ;; draws it, so larger text reserves a wider legend column.
      (and (= 150 (:points (pj/svg-summary v)))
           (> (legend-w v)
              (legend-w (pj/options v {:legend-font-size 10}))))))])

;; The default legend font size:

(:legend-font-size (pj/config))

(kind/test-last [(fn [n] (= 10 n))])

;; The other text of a plot has its own options: `:title-font-size`
;; for the plot title, `:label-font-size` for the axis titles,
;; `:strip-font-size` for the strip labels of a facet, and the theme's
;; `:font-size` for the tick labels.

;; ## See Also
;;
;; - [**Core Concepts**](./plotje_book.core_concepts.html) -- the mapping and aesthetic vocabulary used throughout this chapter
;; - [**Scales**](./plotje_book.scales.html) -- types, domains, ranges, and the scale spec each aesthetic reads
;; - [**Options and Scopes**](./plotje_book.options_and_scopes.html) -- where mappings, plot options, and configuration live
;; - [**Placing Marks**](./plotje_book.placing_marks.html) -- where a mark goes: anchoring, offsets, values for `:x` and `:y`, and `pj/frames`
;; - [**Interactivity**](./plotje_book.interactivity.html) -- tooltips and brush selection

;; ## What's Next
;;
;; - [**Placing Marks**](./plotje_book.placing_marks.html) -- where a mark goes, and in what units
;; - [**Faceting**](./plotje_book.faceting.html) -- divide a chart into panels by category, or give each of several columns a panel of its own
;; - [**API Reference**](./plotje_book.api_reference.html) -- complete function listing with docstrings
