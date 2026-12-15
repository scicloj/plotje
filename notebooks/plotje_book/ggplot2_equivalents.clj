;; # ggplot2 Equivalents
;;
;; A reader who knows [ggplot2](https://ggplot2.tidyverse.org/) arrives
;; with a plot already in mind and a function name for each part of
;; it. The question is what that function is called in Plotje, and the
;; answers are taught across several chapters, each in the context of
;; its own topic. This chapter collects them: each row gives a ggplot2
;; spelling, the Plotje spelling, and the section of the book that
;; teaches it. Rows with no Plotje spelling are listed at the end.
;;
;; The examples use the iris and mpg datasets from the
;; [RDatasets collection](./plotje_book.datasets.html#the-rdatasets-collection).

(ns plotje-book.ggplot2-equivalents
  (:require
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   ;; Tablecloth -- dataset manipulation
   [tablecloth.api :as tc]
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]))

;; ## Mappings and layers
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `ggplot(df, aes(x = a, y = b))` | `(pj/pose df :a :b)`, or `(pj/pose df {:x :a :y :b})` | [Core Concepts](./plotje_book.core_concepts.html#mappings-and-layers) |
;; | `+ geom_point()` | `pj/lay-point` | [Core Concepts](./plotje_book.core_concepts.html#mappings-and-layers) |
;; | `+ geom_smooth(method = "lm")` | `(pj/lay-smooth {:stat :linear-model :confidence-band true})`; without `:confidence-band` the line is drawn alone, as `se = FALSE` draws it | [Relationships](./plotje_book.relationships.html#regression-with-confidence-ribbon) |
;; | `+ geom_jitter()` | `(pj/lay-point {:jitter true})`; every axis moves by up to 0.4 of its resolution, the smallest gap between two distinct values or one step on a categorical axis, as in ggplot2 | [Placing Marks](./plotje_book.placing_marks.html#jitter-moving-marks-apart-by-a-random-amount) |
;; | `position_jitter(width = 0.2, height = 0)` | `{:jitter {:x 0.2}}`; a number in the map is in the axis's units, as `width` and `height` are, and an aesthetic the map leaves out does not move | [Placing Marks](./plotje_book.placing_marks.html#jitter-moving-marks-apart-by-a-random-amount) |
;; | `+ geom_point(data = df2)` | `(pj/lay-point {:data df2})` | [Core Concepts](./plotje_book.core_concepts.html#layer-level-data) |
;; | `+ geom_point(aes(x = c, y = d))`, a layer on other columns | `(pj/lay-point :c :d)`, drawn on the same panel, each axis titled by both columns | [Panels](./plotje_book.panels.html#the-panel-of-a-leaf-pose) |
;; | `pivot_longer()` then `aes(color = name)` | `(pj/lay-line df :year [:north :south])`, a series | [Series](./plotje_book.series.html#a-series-is-a-layer-per-column) |
;;
;; Where the layers of a panel draw different columns and no layer is
;; colored by a column, Plotje gives each layer a color and a legend
;; entry naming its columns; ggplot2 draws both layers in one color with
;; no legend.
;;
;; ggplot2's `geom_smooth()` draws a 95% confidence ribbon around the
;; line unless `se = FALSE` is given. Plotje draws the ribbon when
;; `:confidence-band true` is given, at the same 95% level. A pose with a
;; point layer and a linear-model smooth with its ribbon, the Plotje
;; spelling of `ggplot(iris, aes(Sepal.Length, Sepal.Width)) +
;; geom_point() + geom_smooth(method = "lm")`:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model :confidence-band true}))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)]
      (and (= 150 (:points s))
           (= 1 (:lines s))
           ;; the ribbon is one filled polygon
           (= 1 (:polygons s))
           ;; and without :confidence-band the line is drawn alone
           (zero? (:polygons (pj/svg-summary
                              (-> (rdatasets/datasets-iris)
                                  (pj/pose :sepal-length :sepal-width)
                                  pj/lay-point
                                  (pj/lay-smooth {:stat :linear-model})))))
           ;; two point layers on other columns: each axis is titled by
           ;; both columns, and each layer has a legend entry
           (every? (set (:texts (pj/svg-summary
                                 (-> (rdatasets/datasets-iris)
                                     (pj/pose :sepal-length :sepal-width)
                                     pj/lay-point
                                     (pj/lay-point :petal-length :petal-width)))))
                   ["sepal length, petal length"
                    "sepal width, petal width"
                    "sepal length / sepal width"
                    "petal length / petal width"])
           ;; the series row: two lines, a legend entry per column
           (let [series (pj/svg-summary
                         (pj/lay-line {:year [2020 2021 2022]
                                       :north [3 5 4]
                                       :south [4 2 6]}
                                      :year [:north :south]))]
             (and (= 2 (:lines series))
                  (every? (set (:texts series)) ["north" "south"])))
           ;; the two spellings of the pose's mapping build the same pose
           (= (pj/pose (rdatasets/datasets-iris) :sepal-length :sepal-width)
              (pj/pose (rdatasets/datasets-iris) {:x :sepal-length :y :sepal-width})))))])

;; Under a facet, ggplot2 and Plotje both divide a layer's own data
;; among the panels by the facet column, as they divide the plot's data,
;; where the layer's data has that column. The panels come from the
;; pose's data: a row of a layer's own data whose facet value the pose's
;; data does not hold is removed, with a warning naming the layer, where
;; ggplot2 4.0.0 adds a panel for that value. Here the regression fitted to the setosa rows is
;; drawn in the setosa panel alone, as ggplot2 4.0.0 draws
;; `geom_smooth(data = setosa)`:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model
                    :data (tc/select-rows (rdatasets/datasets-iris)
                                          #(= "setosa" (:species %)))})
    (pj/facet :species))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)]
      (and (= 3 (:panels s))
           (= 150 (:points s))
           ;; the setosa line, in the setosa panel
           (= 1 (:lines s)))))])

;; ## Layer types and positions
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `aes(colour = species)` in `ggplot()` | `(pj/pose df {:color :species})` | [Core Concepts](./plotje_book.core_concepts.html#scope) |
;; | `aes(colour = species)` in a geom | `(pj/lay-point {:color :species})` | [Core Concepts](./plotje_book.core_concepts.html#layer-level-mapping) |
;; | `geom_point(colour = "red")` | `(pj/lay-point {:color "red"})`; where the data has a column named `"red"`, that column is mapped instead | [Core Concepts](./plotje_book.core_concepts.html#color-and-grouping) |
;; | `geom_line() + geom_point()` | `(-> df (pj/pose :year :sales) pj/lay-line pj/lay-point)` | [Core Concepts](./plotje_book.core_concepts.html#mappings-and-layers) |
;; | `geom_bar()`, bars of counts | `(pj/lay-bar df :class)` | [Ranking](./plotje_book.ranking.html#count-bars) |
;; | `geom_col()`, bars of values | `(pj/lay-bar df :product :revenue)`, with one row per bar | [Ranking](./plotje_book.ranking.html#value-bars) |
;; | `geom_bar(aes(fill = drv))`, stacked | `(pj/lay-bar df :class {:color :drv :position :stack})`; without `:position` the bars are dodged | [Ranking](./plotje_book.ranking.html#stacked) |
;; | `geom_histogram()` | `pj/lay-histogram` | [Distributions](./plotje_book.distributions.html#histogram) |
;; | `geom_boxplot()` | `pj/lay-boxplot` | [Distributions](./plotje_book.distributions.html#boxplot) |
;; | `geom_violin()` | `pj/lay-violin` | [Distributions](./plotje_book.distributions.html#violin-plot) |
;; | `geom_errorbar(aes(ymin = lo, ymax = hi))` | `(pj/lay-errorbar {:y-min :lo :y-max :hi})` | [Cookbook](./plotje_book.cookbook.html#points-with-error-bars) |
;; | `stat_summary(fun.data = mean_se)` | `pj/lay-summary` | [Cookbook](./plotje_book.cookbook.html#summary-mean---se-with-raw-data) |
;; | `geom_hline(yintercept = 3)` | `(pj/lay-rule-h {:y-intercept 3})` | [Cookbook](./plotje_book.cookbook.html#reference-lines-and-bands) |
;; | `geom_text(aes(label = name))` | `(pj/lay-text {:text :name})` | [Cookbook](./plotje_book.cookbook.html#labeled-scatter) |
;; | `geom_tile(aes(fill = z))` | `(pj/lay-tile df :a :b {:fill :z})` | [Relationships](./plotje_book.relationships.html#heatmap-pre-computed) |
;; | `ggridges::geom_density_ridges()` | `(pj/lay-ridgeline df :species :sepal-length)`, the category column first -- the reverse of ggridges' `aes(x = value, y = group)` | [Distributions](./plotje_book.distributions.html#ridgeline-plot) |
;;
;; ggplot2's `geom_bar()` stacks the bars of a filled group; Plotje's
;; `pj/lay-bar` dodges them, side by side, unless `:position :stack` is
;; given. The same counts of `mpg`'s classes by drive, dodged and then
;; stacked:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-bar :class {:color :drv}))

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-bar :class {:color :drv :position :stack}))

(kind/test-last
 [(fn [v]
    (and (= :stack (-> v
                       pj/plan
                       :panels
                       first
                       :layers
                       first
                       :position))
         (= :dodge (-> (rdatasets/ggplot2-mpg)
                       (pj/lay-bar :class {:color :drv})
                       pj/plan
                       :panels
                       first
                       :layers
                       first
                       :position))
         ;; every other row of the table, spelled as written there
         (let [mpg (rdatasets/ggplot2-mpg)
               iris (rdatasets/datasets-iris)
               summary #(select-keys (pj/svg-summary %) [:points :lines :polygons])]
           (and (some #{"setosa"} (:texts (pj/svg-summary (-> iris
                                                              (pj/pose :sepal-length :sepal-width {:color :species})
                                                              pj/lay-point))))
                (some #{"setosa"} (:texts (pj/svg-summary (-> iris
                                                              (pj/pose :sepal-length :sepal-width)
                                                              (pj/lay-point {:color :species})))))
                ;; a written colour on data with no "red" column: no legend
                (not (some #{"setosa"} (:texts (pj/svg-summary (pj/lay-point iris :sepal-length :sepal-width {:color "red"})))))
                (= {:points 4 :lines 1 :polygons 0}
                   (summary (-> {:year [2020 2021 2022 2023] :sales [3 5 4 6]}
                                (pj/pose :year :sales)
                                pj/lay-line
                                pj/lay-point)))
                (= 3 (:polygons (pj/svg-summary (pj/lay-bar {:product ["a" "b" "c"] :revenue [3 5 4]} :product :revenue))))
                (pos? (:polygons (pj/svg-summary (pj/lay-histogram iris :sepal-length))))
                (pos? (:polygons (pj/svg-summary (pj/lay-boxplot mpg :drv :hwy))))
                (pos? (:polygons (pj/svg-summary (pj/lay-violin mpg :drv :hwy))))
                (= {:points 3 :lines 9 :polygons 0}
                   (summary (-> {:condition ["A" "B" "C"] :mean [10.0 15.0 12.0] :lo [8.0 12.0 9.5] :hi [12.0 18.0 14.5]}
                                (pj/lay-point :condition :mean)
                                (pj/lay-errorbar {:y-min :lo :y-max :hi}))))
                (= {:points 3 :lines 3 :polygons 0}
                   (summary (pj/lay-summary iris :species :sepal-length)))
                (= 1 (:lines (pj/svg-summary (-> iris
                                                 (pj/lay-point :sepal-length :sepal-width)
                                                 (pj/lay-rule-h {:y-intercept 3})))))
                (every? (set (:texts (pj/svg-summary (pj/lay-text {:a [1 2 3] :b [3 1 2] :name ["p" "q" "r"]} :a :b {:text :name}))))
                        ["p" "q" "r"])
                (pos? (:tiles (pj/svg-summary (pj/lay-tile {:a ["x" "x" "y" "y"] :b ["u" "v" "u" "v"] :z [1 2 3 4]} :a :b {:fill :z}))))
                (= 3 (:polygons (pj/svg-summary (pj/lay-ridgeline iris :species :sepal-length))))))))])

;; ## Scales
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `+ scale_x_log10()` | `(pj/scale :x :log)` | [Core Concepts](./plotje_book.core_concepts.html#coordinates-and-scales), [Scales](./plotje_book.scales.html#type) |
;; | `+ scale_x_reverse()` | `(pj/scale :x {:domain [high low]})`, a `:domain` written high to low; the axis ends at the two values written, where ggplot2 reverses the data's own extent | [Scales](./plotje_book.scales.html#making-an-axis-reach-a-value) |
;; | `+ expand_limits(y = 0)` | `(pj/scale :y {:include 0})` | [Scales](./plotje_book.scales.html#making-an-axis-reach-a-value) |
;; | `+ scale_color_manual(values = ...)` | `(pj/scale :color {:values [...]})` | [Scales](./plotje_book.scales.html#the-colors-a-scale-spans) |
;;
;; A log axis and a reversed axis on one plot -- the population on a
;; log scale, the area written from high to low:

(-> {:population [1000 5000 50000 200000 1000000 5000000]
     :area [2 8 30 120 500 2100]}
    (pj/lay-point :population :area)
    (pj/scale :x :log)
    (pj/scale :y {:domain [2500 0]}))

(kind/test-last
 [(fn [v]
    (let [panel (-> v
                    pj/plan
                    :panels
                    first)]
      (and (= 6 (:points (pj/svg-summary v)))
           (= :log (-> panel
                       :x-scale
                       :type))
           ;; the domain is kept in the order written
           (= [2500.0 0.0] (mapv double (:y-domain panel))))))])

;; `:include` makes an axis reach a value the data does not:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/scale :y {:include 0}))

(kind/test-last
 [(fn [v]
    (and (= 0.0 (-> v
                    pj/plan
                    :panels
                    first
                    :y-domain
                    first))
         ;; the scale_color_manual row: three written colors are drawn
         (= #{"rgb(231,76,60)" "rgb(52,152,219)" "rgb(46,204,113)"}
            (disj (:colors (pj/svg-summary
                            (-> (rdatasets/datasets-iris)
                                (pj/lay-point :sepal-length :sepal-width {:color :species})
                                (pj/scale :color {:values ["#E74C3C" "#3498DB" "#2ECC71"]}))))
                  "none"))))])

;; ## Coordinates
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `+ coord_flip()` | `(pj/coord :flip)` | [Core Concepts](./plotje_book.core_concepts.html#coordinates-and-scales) |
;; | `+ coord_fixed()` | `(pj/coord :fixed)` | [Core Concepts](./plotje_book.core_concepts.html#coordinates-and-scales) |
;; | `+ coord_polar()` | `(pj/coord :polar)` | [Polar](./plotje_book.polar.html) |
;; | `+ coord_cartesian(ylim = c(3, 3.5), expand = FALSE)` | `(pj/scale :y {:domain [3 3.5]})`; the panel ends at the two values written, with no padding | [Scales](./plotje_book.scales.html#on-an-axis-a-view-window) |
;;
;; ggplot2 has two ways to narrow an axis. `coord_cartesian(ylim =)`
;; narrows the view and keeps every row, while the scale limits
;; `scale_y_continuous(limits =)` drop the rows outside them -- measured
;; with ggplot2 4.0.0 on iris narrowed to sepal widths from 3 to 3.5,
;; `coord_cartesian` keeps all 150 rows and the scale limits keep 74. A
;; `:domain` on an axis behaves as `coord_cartesian` does, though it is
;; written on the scale. All 150 rows are drawn and clipped at the
;; panel edge:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/scale :y {:domain [3 3.5]}))

(kind/test-last
 [(fn [v]
    (let [s (pj/svg-summary v)]
      (and (= 150 (:points s))
           (= 1 (:clips s))
           ;; the axis ends at the values written
           (= [3.0 3.5] (mapv double (-> v
                                         pj/plan
                                         :panels
                                         first
                                         :y-domain)))
           ;; the scale-limits count quoted from ggplot2: the rows with a
           ;; sepal width from 3 to 3.5
           (= 74 (tc/row-count (tc/select-rows (rdatasets/datasets-iris)
                                               #(<= 3 (:sepal-width %) 3.5))))
           ;; the other two coordinates in the table draw as well
           (= 150 (:points (pj/svg-summary (pj/coord v :flip))))
           (= 150 (:points (pj/svg-summary (pj/coord v :fixed)))))))])

;; ## Facets and arrangements
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `+ facet_wrap(~ drv)` | `(pj/facet pose :drv)`, which draws its panels in one row | [Faceting](./plotje_book.faceting.html#coming-from-ggplot2) |
;; | `+ facet_wrap(~ class, ncol = 4)` | `(pj/facet pose :class {:cols 4})` | [Wrapping the panels into rows](./plotje_book.faceting.html#wrapping-the-panels-into-rows) |
;; | `+ facet_grid(cyl ~ drv)` | `(pj/facet pose {:col :drv :row :cyl})`, with `(pj/scale :row {:domain [4 5 6 8]})` for ggplot2's sorted rows | [Faceting](./plotje_book.faceting.html#coming-from-ggplot2) |
;; | `pivot_longer()` then `facet_wrap(~ name, ncol = 1, scales = "free_y")` | `(pj/facet pose {:y [:hwy :cty]})`, one panel per column, stacked in the order written | [A Panel per Column](./plotje_book.faceting.html#a-panel-per-column) |
;; | patchwork's <code>p1 &#124; p2</code> | `(pj/arrange [p1 p2])`; where both map the same column they share one legend, as with `plot_layout(guides = "collect")` | [Arranging Poses](./plotje_book.composition.html#side-by-side-via-pjarrange) |
;; | `GGally::ggpairs(df, columns = cols)` | `(pj/matrix df cols)` | [Relationships](./plotje_book.relationships.html#scatter-plot-matrix-splom) |
;; | a regression added to every scatter of a matrix | `(-> (pj/matrix df cols) pj/elaborate (pj/lay-smooth {:stat :linear-model}))`; without `pj/elaborate` the smooth takes the place of the points | [Relationships](./plotje_book.relationships.html#scatter-plot-matrix-splom) |
;;
;; Faceting's own table covers the faceting options -- free scales,
;; strip labels, margins -- in more detail.
;;
;; A grid of categories, the Plotje spelling of `facet_grid(cyl ~ drv)`.
;; Plotje draws the categories of a row or column in the order the data
;; holds them, and mpg holds the cylinder counts as 4, 6, 8, 5. ggplot2
;; sorts them, so a `:domain` on the `:row` scale gives ggplot2's order:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-point :displ :hwy)
    (pj/facet {:col :drv :row :cyl})
    (pj/scale :row {:domain [4 5 6 8]}))

(kind/test-last
 [(fn [v]
    (let [mpg (rdatasets/ggplot2-mpg)]
      (and (= (* (count (distinct (mpg :drv)))
                 (count (distinct (mpg :cyl))))
              (:panels (pj/svg-summary v)))
           ;; the data's own order of cylinder counts
           (= [4 6 8 5] (vec (distinct (mpg :cyl))))
           ;; the row strips, last among the texts, in the order of the domain
           (= ["4" "5" "6" "8"] (take-last 4 (:texts (pj/svg-summary v))))
           ;; the pivot_longer row: one panel per column
           (= 2 (:panels (pj/svg-summary
                          (-> mpg
                              (pj/pose :displ)
                              (pj/facet {:y [:hwy :cty]})
                              pj/lay-point))))
           ;; the arrangement and the matrix in the table draw too
           (= 2 (:panels (pj/svg-summary
                          (pj/arrange [(pj/lay-point mpg :displ :hwy)
                                       (pj/lay-point mpg :displ :cty)]))))
           (= 4 (:panels (pj/svg-summary
                          (pj/matrix (rdatasets/datasets-iris)
                                     [:sepal-length :petal-length])))))))])

;; ## Labels and options
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `+ labs(title = ..., x = ..., y = ...)` | `(pj/options {:title ... :x-label ... :y-label ...})` | [Customization](./plotje_book.customization.html#titles-and-labels) |
;; | `+ labs(subtitle = ..., caption = ...)` | `(pj/options {:subtitle ... :caption ...})` | [Customization](./plotje_book.customization.html#titles-and-labels) |
;; | `+ labs(color = ...)` | `(pj/options {:color-label ...})` | [Customization](./plotje_book.customization.html#titles-and-labels) |
;; | `+ theme(legend.position = "none")` | `(pj/options {:legend-position :none})` | [Customization](./plotje_book.customization.html#legend-position) |
;; | `ggsave("plot.png")` | `(pj/save pose "plot.png")` | [Cookbook](./plotje_book.cookbook.html#saving-to-png) |
;; | `theme_set(...)` | `pj/set-config!` | [Configuration](./plotje_book.configuration.html#global-overrides-with-set-config) |
;;
;; [Options and Scopes](./plotje_book.options_and_scopes.html#coming-from-ggplot2)
;; says which of Plotje's categories -- mapping, layer, plot option,
;; configuration -- each ggplot2 construct falls in.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:title "Iris Sepal Measurements"
                 :x-label "Length (cm)"
                 :y-label "Width (cm)"
                 :color-label "Species"}))

(kind/test-last
 [(fn [v]
    (let [texts (set (:texts (pj/svg-summary v)))]
      (every? texts ["Iris Sepal Measurements" "Length (cm)" "Width (cm)" "Species"])))])

;; ## Not available
;;
;; Some ggplot2 features have no Plotje spelling in this release:
;;
;; | ggplot2 | Plotje | Taught in |
;; |:--|:--|:--|
;; | `after_stat()` inside `aes()` | not available in general; two common uses have a spelling of their own: `{:stat :count}` on a label layer labels bars with their counts, and `{:normalize :density}` draws a histogram's density | [Known Limitations](./plotje_book.known_limitations.html#ggplot2-features-not-yet-implemented) |
;; | `aes(linetype = ...)` | not available; `{:stroke-dash [5 5]}` on a line layer dashes the whole layer, and no column varies the dashes | [Known Limitations](./plotje_book.known_limitations.html#ggplot2-features-not-yet-implemented) |
;; | `scale_x_sqrt()` | not available; the axis types are `:linear`, `:log` and `:categorical` | [Known Limitations](./plotje_book.known_limitations.html#ggplot2-features-not-yet-implemented) |
;; | `position_jitterdodge()` | not available; `{:jitter true :position :dodge}` dodges the groups, but each point is jittered across more than its group's share of the band, so neighbouring groups overlap and points of an outer group can fall outside the panel | |
;; | `facet_grid(scales = "free_y")`, one `:y` per row of panels | not available; `{:share-scales #{:x}}` fits `:y` to each panel instead | [Faceting](./plotje_book.faceting.html#coming-from-ggplot2) |
;;
;; A square-root axis reports an error that lists the types an axis
;; accepts:

(try
  (-> (rdatasets/datasets-iris)
      (pj/lay-point :sepal-length :sepal-width)
      (pj/scale :x :sqrt)
      pj/plan)
  (catch clojure.lang.ExceptionInfo e
    (ex-message e)))

(kind/test-last
 [(fn [m]
    (and (re-find #"Supported for :x: \[:categorical :linear :log\]" m)
         ;; the linetype row: a written dash draws one dashed line
         (= 1 (:dashed-lines (pj/svg-summary
                              (pj/lay-line {:quarter [1 2 3 4] :revenue [3 5 4 6]}
                                           :quarter :revenue {:stroke-dash [5 5]}))))))])

;; ## See Also
;;
;; - [Options and Scopes](./plotje_book.options_and_scopes.html#coming-from-ggplot2) --
;;   which category each ggplot2 construct falls in.
;; - [Faceting](./plotje_book.faceting.html#coming-from-ggplot2) --
;;   the faceting functions and options, one row each.
;; - [Specifying Aesthetics](./plotje_book.specifying_aesthetics.html#appendix-source-and-scale-in-ggplot2) --
;;   `aes()` inside and outside, and the identity scales.
;; - [Known Limitations](./plotje_book.known_limitations.html) --
;;   the known gaps, with workarounds.
