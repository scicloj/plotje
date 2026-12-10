;; # Gallery
;;
;; Reproducing examples from mainstream visualization galleries:
;;
;; - [R Graph Gallery](https://r-graph-gallery.com/)
;; - [Vega-Lite Examples](https://vega.github.io/vega-lite/examples/)
;; - [Python Graph Gallery](https://python-graph-gallery.com/)
;; - [ECharts Examples](https://echarts.apache.org/examples/)
;; - [D3 Graph Gallery](https://d3-graph-gallery.com/)
;;
;; Each example includes a source URL. Datasets come from
;; [RDatasets](https://vincentarelbundock.github.io/Rdatasets/) via
;; `scicloj.metamorph.ml.rdatasets`.

(ns plotje-book.gallery
  (:require
   [scicloj.plotje.api :as pj]
   [scicloj.kindly.v4.kind :as kind]
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   [tablecloth.api :as tc]
   [tech.v3.datatype.functional :as dfn]
   [fastmath.stats :as fstats]
   ;; Fastmath -- seeded random number generation
   [fastmath.random :as rng]))

;; ## Scatter

;; Colored scatter with LOESS smoothing -- one curve per vehicle class:

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy {:color :class})
    pj/lay-point
    pj/lay-smooth
    (pj/options {:title "Fuel Efficiency by Engine Size"
                 :x-label "Engine Displacement (L)"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ### Bubble chart
;; Source: [R Graph Gallery: Bubble Chart](https://r-graph-gallery.com/bubble-chart.html)

;; Mapping a third variable to point size produces a bubble chart.
;; Here, diamond depth controls bubble size. The diamonds dataset is
;; large, so this example and several of those below draw a random
;; sample of its rows, with a fixed seed so the picture is the same on
;; every run:

(-> (rdatasets/ggplot2-diamonds)
    (tc/random 500 {:seed 1 :repeat? false})
    (pj/pose :carat :price {:color :cut :size :depth})
    pj/lay-point
    (pj/options {:title "Diamond Price vs Carat (bubble)"
                 :x-label "Carat"
                 :y-label "Price (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 500 (:points s))))])

;; ### Scatter by category
;; Source: [R Graph Gallery: Scatter Plot](https://r-graph-gallery.com/scatterplot.html)

;; Categorical x-axis with points -- useful for comparing groups:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill {:color :sex})
    pj/lay-point
    (pj/options {:title "Total Bill by Day"
                 :x-label "Day"
                 :y-label "Total Bill (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 244 (:points s))))])

;; ## Distributions

;; ### Histogram
;; Source: [R Graph Gallery: Histogram](https://r-graph-gallery.com/histogram.html)

;; Basic histogram of diamond prices:

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :price)
    pj/lay-histogram
    (pj/options {:title "Distribution of Diamond Prices"
                 :x-label "Price (USD)"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; Colored histogram by cut quality:

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :price {:color :cut})
    pj/lay-histogram
    (pj/options {:title "Diamond Prices by Cut"
                 :x-label "Price (USD)"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (< 1 (:polygons s))))])

;; ### Density
;; Source: [R Graph Gallery: Density Plot](https://r-graph-gallery.com/density-plot.html)

;; Density curves of carat weight, one per cut, on one panel:

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :carat {:color :cut})
    pj/lay-density
    (pj/options {:title "Carat Distribution by Cut"
                 :x-label "Carat"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; Density with rug marks showing individual observations:

(-> (rdatasets/ggplot2-diamonds)
    (tc/random 500 {:seed 1 :repeat? false})
    (pj/pose :carat)
    pj/lay-density
    pj/lay-rug
    (pj/options {:title "Carat Distribution with Rug"
                 :x-label "Carat"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (pos? (:lines s)))))])

;; ### Boxplot
;; Source: [R Graph Gallery: Boxplot](https://r-graph-gallery.com/boxplot.html)

;; Boxplot of restaurant bills, one box per day:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill {:color :day})
    pj/lay-boxplot
    (pj/options {:title "Total Bill by Day"
                 :x-label "Day"
                 :y-label "Total Bill (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; Boxplot with the individual points drawn on the same panel:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-boxplot
    pj/lay-point
    (pj/options {:title "Total Bill by Day (box + points)"
                 :x-label "Day"
                 :y-label "Total Bill (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (pos? (:points s)))))])

;; ### Violin
;; Source: [R Graph Gallery: Violin Plot](https://r-graph-gallery.com/violin-plot.html)

;; Violin plots show the full distribution shape:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill {:color :day})
    pj/lay-violin
    (pj/options {:title "Total Bill by Day (violin)"
                 :x-label "Day"
                 :y-label "Total Bill (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; Violin with embedded boxplot for summary statistics:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill {:color :day})
    pj/lay-violin
    pj/lay-boxplot
    (pj/options {:title "Total Bill Distribution by Day"
                 :x-label "Day"
                 :y-label "Total Bill (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; ### Ridgeline
;; Source: [R Graph Gallery: Ridgeline Plot](https://r-graph-gallery.com/ridgeline-plot.html)

;; Ridgeline plots stack density curves vertically by category:

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :cut :price)
    pj/lay-ridgeline
    (pj/options {:title "Price Distribution by Cut (ridgeline)"
                 :x-label "Cut"
                 :y-label "Price (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; ## Ranking

;; ### Bar chart
;; Source: [R Graph Gallery: Barplot](https://r-graph-gallery.com/barplot.html)

;; Count of diamonds by cut quality:

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :cut)
    pj/lay-bar
    (pj/options {:title "Diamond Count by Cut"
                 :x-label "Cut"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 5 (:polygons s))))])

;; ### Horizontal bar
;; Source: [R Graph Gallery: Barplot](https://r-graph-gallery.com/barplot.html)

;; The same count, drawn across with `(pj/coord :flip)`. Naming the
;; column on `:y` alone draws the same bars with no `pj/coord`:
;; `(pj/lay-bar data {:y :cut})`.

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :cut)
    pj/lay-bar
    (pj/coord :flip)
    (pj/options {:title "Diamond Count by Cut (horizontal)"
                 :x-label "Cut"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 5 (:polygons s))))])

(kind/test-last
 ;; Naming the column on `:y` alone draws the same five bars.
 [(fn [v]
    (let [bars (fn [pose] (->> (pj/plot pose)
                               (tree-seq coll? seq)
                               (filter #(and (vector? %) (= :polygon (first %))))
                               set))]
      (= (bars v)
         (bars (-> (rdatasets/ggplot2-diamonds)
                   (pj/lay-bar {:y :cut})
                   (pj/options {:title "Diamond Count by Cut (horizontal)"
                                :x-label "Count"
                                :y-label "Cut"}))))))])

;; ### Lollipop
;; Source: [R Graph Gallery: Lollipop Plot](https://r-graph-gallery.com/lollipop-plot.html)

;; Each row of the mpg dataset is one car, and a model can have several
;; rows. Lollipop chart of the eight manufacturers with the most cars:

(def mpg-mfr-counts
  (-> (rdatasets/ggplot2-mpg)
      (tc/group-by [:manufacturer])
      (tc/aggregate {:count tc/row-count})
      (tc/order-by [:count] :desc)
      (tc/select-rows (range 8))))

(-> mpg-mfr-counts
    (pj/pose :manufacturer :count)
    pj/lay-lollipop
    (pj/options {:title "Top Manufacturers by Number of Cars"
                 :x-label "Manufacturer"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; Horizontal lollipop:

(-> mpg-mfr-counts
    (pj/pose :manufacturer :count)
    pj/lay-lollipop
    (pj/coord :flip)
    (pj/options {:title "Top Manufacturers (horizontal lollipop)"
                 :x-label "Manufacturer"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ## Evolution

;; ### Line chart
;; Source: [R Graph Gallery: Line Chart](https://r-graph-gallery.com/line-chart.html)

;; US unemployment over time from the economics dataset:

(-> (rdatasets/ggplot2-economics)
    (pj/pose :date :unemploy)
    pj/lay-line
    (pj/options {:title "US Unemployment Over Time"
                 :x-label "Date"
                 :y-label "Unemployed (thousands)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:lines s))))])

;; Multi-series line chart -- life expectancy for selected countries:

(-> (rdatasets/gapminder-gapminder)
    (tc/select-rows #(#{"Japan" "Brazil" "Germany" "Nigeria" "Australia"}
                      (:country %)))
    (pj/pose :year :life-exp {:color :country})
    pj/lay-line
    pj/lay-point
    (pj/options {:title "Life Expectancy Over Time"
                 :x-label "Year"
                 :y-label "Life Expectancy"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:lines s))
                                (pos? (:points s)))))])

;; ### Area chart
;; Source: [R Graph Gallery: Area Chart](https://r-graph-gallery.com/area-chart.html)

;; Filled area chart for unemployment:

(-> (rdatasets/ggplot2-economics)
    (pj/pose :date :unemploy)
    pj/lay-area
    (pj/options {:title "US Unemployment Over Time (area)"
                 :x-label "Date"
                 :y-label "Unemployed (thousands)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 1 (:polygons s))))])

;; ## Relationships

;; ### Heatmap (density2d)
;; Source: [R Graph Gallery: 2D Density Chart](https://r-graph-gallery.com/2d-density-chart.html)

;; Two-dimensional density estimate for diamond carat against price:

(-> (rdatasets/ggplot2-diamonds)
    (tc/random 2000 {:seed 1 :repeat? false})
    (pj/pose :carat :price)
    pj/lay-density-2d
    (pj/options {:title "Diamond Carat vs Price (density)"
                 :x-label "Carat"
                 :y-label "Price (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:visible-tiles s))))])

;; ### Scatter with regression
;; Source: [R Graph Gallery: Scatter Plot](https://r-graph-gallery.com/scatterplot.html)

;; A scatter plot with a linear regression line for each sex:

(-> (rdatasets/reshape2-tips)
    (pj/pose :total-bill :tip {:color :sex})
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model})
    (pj/options {:title "Tip vs Total Bill (with regression)"
                 :x-label "Total Bill (USD)"
                 :y-label "Tip (USD)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ### Contour
;; Source: [R Graph Gallery: 2D Density Chart](https://r-graph-gallery.com/2d-density-chart.html)

;; Contour lines of the density of all the iris flowers, over their
;; points colored by species:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    (pj/lay-point {:color :species})
    pj/lay-contour
    (pj/options {:title "Iris Sepal Dimensions (contour)"
                 :x-label "Sepal Length"
                 :y-label "Sepal Width"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ## Multi-Panel

;; ### Faceted scatter
;; Source: [R Graph Gallery: Scatter Plot](https://r-graph-gallery.com/scatterplot.html)

;; Scatter plot of engine size against highway MPG, faceted by drive type:

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy {:color :class})
    pj/lay-point
    (pj/facet :drv)
    (pj/options {:title "Highway MPG by Engine Size, faceted by Drive"
                 :x-label "Displacement"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 3 (:panels s))))])

;; Faceted histogram -- highway MPG distribution by drive type:

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :hwy)
    pj/lay-histogram
    (pj/facet :drv)
    (pj/options {:title "Highway MPG by Drive Type"
                 :x-label "Highway MPG"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 3 (:panels s))))])

;; ### SPLOM (scatter plot matrix)
;; Source: [R Graph Gallery: Correlogram](https://r-graph-gallery.com/correlogram.html)

;; Every pair of iris measurements on a 4x4 grid of panels. The panels
;; in a column share the `:x` axis and the panels in a row share the `:y`
;; axis. Panels off the diagonal draw scatter plots; panels on the
;; diagonal, where both axes name the same column, draw histograms --
;; each panel's layer type is inferred from its columns:

(-> (rdatasets/datasets-iris)
    (pj/pose {:color :species})
    (pj/matrix [:sepal-length :sepal-width :petal-length :petal-width])
    (pj/options {:title "Iris SPLOM"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 16 (:panels s))
                                (= (* 12 150) (:points s))
                                (pos? (:polygons s)))))])

;; ## Parts of a Whole

;; ### Stacked bar
;; Source: [R Graph Gallery: Stacked Barplot](https://r-graph-gallery.com/stacked-barplot.html)

;; Counts by day, stacked by sex:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day {:color :sex})
    (pj/lay-bar {:position :stack})
    (pj/options {:title "Tips by Day and Sex (stacked bar)"
                 :x-label "Day"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 8 (:polygons s)))))])

;; Proportional stacked bar (stacked fill):

(-> (rdatasets/reshape2-tips)
    (pj/pose :day {:color :sex})
    (pj/lay-bar {:position :fill})
    (pj/options {:title "Proportion by Day and Sex"
                 :x-label "Day"
                 :y-label "Proportion"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 8 (:polygons s)))))])

;; ### Stacked area
;; Source: [R Graph Gallery: Stacked Area Chart](https://r-graph-gallery.com/stacked-area-graph.html)

;; World population by continent over time:

(-> (rdatasets/gapminder-gapminder)
    (tc/group-by [:year :continent])
    (tc/aggregate {:pop (fn [ds] (dfn/sum (ds :pop)))})
    (tc/order-by [:year :continent])
    (pj/pose :year :pop {:color :continent})
    (pj/lay-area {:position :stack})
    (pj/options {:title "World Population by Continent"
                 :x-label "Year"
                 :y-label "Population"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 5 (:polygons s))))])

;; ## Polar

;; ### Rose chart
;; Source: [R Graph Gallery: Circular Barplot](https://r-graph-gallery.com/circular-barplot.html)

;; Bar chart in polar coordinates produces a rose (coxcomb) chart:

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :cut)
    pj/lay-bar
    (pj/coord :polar)
    (pj/options {:title "Diamond Cut (rose chart)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 5 (:polygons s))))])

;; ### Rose chart: tips by day
;; Source: [ECharts: Polar Bar](https://echarts.apache.org/examples/en/editor.html?c=bar-polar-stack)

(-> (rdatasets/reshape2-tips)
    (pj/pose :day)
    pj/lay-bar
    (pj/coord :polar)
    (pj/options {:title "Tips Count by Day (Rose)"}))

(kind/test-last [(fn [v] (= 4 (:polygons (pj/svg-summary v))))])

;; ### Rose chart: cars by class
;; Source: [ECharts: Nightingale Rose](https://echarts.apache.org/examples/en/editor.html?c=pie-roseType)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :class)
    pj/lay-bar
    (pj/coord :polar)
    (pj/options {:title "Car Count by Class (Rose)"}))

(kind/test-last [(fn [v] (= 7 (:polygons (pj/svg-summary v))))])

;; ### Polar value bar
;; Source: [ECharts: Polar Bar](https://echarts.apache.org/examples/en/editor.html?c=bar-polar-real-estate)

(-> {:day ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]
     :hours [8 7 6 9 5 3 4]}
    (pj/lay-bar :day :hours)
    (pj/coord :polar)
    (pj/options {:title "Weekly Working Hours (Polar)"}))

(kind/test-last [(fn [v] (= 7 (:polygons (pj/svg-summary v))))])

;; ---
;; ## Additional Examples from Visualization Galleries

;; ### Scatter with text labels
;; Source: [Vega-Lite: Text Scatterplot](https://vega.github.io/vega-lite/examples/text_scatterplot_colored.html)

(-> (rdatasets/datasets-mtcars)
    (pj/pose :wt :mpg)
    pj/lay-point
    (pj/lay-text {:text :rownames})
    (pj/options {:title "Motor Trend Cars"
                 :x-label "Weight (1000 lbs)"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (count (:texts s))))))])

;; ### Scatter with regression and confidence band
;; Source: [Vega-Lite: Scatter + Linear Regression](https://vega.github.io/vega-lite/examples/layer_point_line_regression.html)

(-> (rdatasets/datasets-mtcars)
    (pj/pose :wt :mpg)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model :confidence-band true})
    (pj/options {:title "Weight vs MPG with Linear Fit"
                 :x-label "Weight (1000 lbs)"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ### Grouped bar chart
;; Source: [Vega-Lite: Grouped Bar](https://vega.github.io/vega-lite/examples/bar_grouped.html)

;; Counts of tips by day, grouped (dodged) by gender:

(-> (rdatasets/reshape2-tips)
    (pj/lay-bar :day {:color :sex})
    (pj/options {:title "Tips by Day and Gender"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Log scale scatter
;; Source: [ECharts: Scatter Logarithmic](https://echarts.apache.org/examples/en/editor.html?c=scatter-logarithmic-regression)

;; The ggplot2 diamonds dataset is ~54k rows; rendered as SVG that
;; is a ~10MB document, slow to load. We use `{:format :bufimg}`
;; here for raster output -- sharp at the demonstrated zoom and
;; far lighter on the page.

(-> (rdatasets/ggplot2-diamonds)
    (pj/lay-point :carat :price {:alpha 0.1})
    (pj/scale :y :log)
    (pj/options {:title "Diamond Price by Carat (Log Scale)"
                 :x-label "Carat"
                 :y-label "Price (US dollars)"
                 :format :bufimg}))

(kind/test-last [(fn [v] (instance? java.awt.image.BufferedImage (pj/plot v)))])

;; ### Summary with error bars (mean +/- SE)
;; Source: [Vega-Lite: Error Bars with CI](https://vega.github.io/vega-lite/examples/layer_point_errorbar_ci.html)

(-> (rdatasets/reshape2-tips)
    (pj/lay-summary :day :total-bill {:color :sex})
    (pj/options {:title "Average Bill with Standard Error"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:points s))))])

;; ### Scatter with color and size (bubble)
;; Source: [D3 Graph Gallery: Bubble Chart](https://d3-graph-gallery.com/graph/bubble_basic.html)

(-> (rdatasets/gapminder-gapminder)
    (tc/select-rows #(= 2007 (:year %)))
    (pj/lay-point :gdp-percap :life-exp {:color :continent :size :pop})
    (pj/scale :x :log)
    (pj/options {:title "Gapminder 2007: Life Expectancy vs GDP"
                 :x-label "GDP per Capita (log)"
                 :y-label "Life Expectancy"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Multi-series line chart
;; Source: [Vega-Lite: Multi Series Line](https://vega.github.io/vega-lite/examples/line_color.html)

(-> (rdatasets/gapminder-gapminder)
    (tc/select-rows #(#{"Japan" "United States" "China" "India" "Brazil"} (:country %)))
    (pj/lay-line :year :life-exp {:color :country})
    (pj/options {:title "Life Expectancy Over Time"
                 :x-label "Year"
                 :y-label "Life Expectancy"}))

(kind/test-last [(fn [v] (pos? (:lines (pj/svg-summary v))))])

;; ### Step chart
;; Source: [Vega-Lite: Step Chart](https://vega.github.io/vega-lite/examples/line_step.html)

(-> (rdatasets/ggplot2-economics)
    (pj/lay-step :date :unemploy)
    (pj/options {:title "US Unemployment (Step)"
                 :x-label "Date"
                 :y-label "Unemployed (thousands)"}))

(kind/test-last [(fn [v] (pos? (:lines (pj/svg-summary v))))])

;; ### Density with rug marks
;; Source: [Python Graph Gallery: Density with Rug](https://python-graph-gallery.com/71-density-plot-with-shade-seaborn/)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length)
    pj/lay-density
    pj/lay-rug
    (pj/options {:title "Iris Sepal Length: Density + Rug"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Scatter with LOESS and confidence band
;; Source: [Python Graph Gallery: Scatter with Smoothing](https://python-graph-gallery.com/42-custom-linear-regression-fit-seaborn/)

(-> (rdatasets/reshape2-tips)
    (pj/pose :total-bill :tip {:color :smoker})
    pj/lay-point
    (pj/lay-smooth {:confidence-band true})
    (pj/options {:title "Tips: Bill vs Tip by Smoking Status"
                 :x-label "Total Bill ($)"
                 :y-label "Tip ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ### Faceted histogram
;; Source: [Vega-Lite: Faceted Histogram](https://vega.github.io/vega-lite/examples/trellis_bar_histogram.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-histogram :hwy {:color :drv})
    (pj/facet :drv)
    (pj/options {:title "Highway MPG by Drive Type"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 3 (:panels s))))])

;; ### Scatter with annotations
;; Source: [R Graph Gallery: Scatter with Reference Lines](https://r-graph-gallery.com/scatterplot.html)

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/lay-rule-h {:y-intercept 3.0})
    (pj/lay-rule-v {:x-intercept 6.0})
    (pj/lay-band-v {:x-min 5.0 :x-max 6.0 :alpha 0.1})
    (pj/options {:title "Iris with Reference Lines and Band"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (pos? (:lines s)))))])

;; ### Violin with boxplot
;; Source: [Python Graph Gallery: Violin with Box](https://python-graph-gallery.com/violin-plot/)

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-violin
    pj/lay-boxplot
    (pj/options {:title "Total Bill Distribution by Day"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (pos? (:polygons s))))])

;; ### Horizontal lollipop (ranked)
;; Source: [R Graph Gallery: Lollipop](https://r-graph-gallery.com/lollipop-plot.html)

;; The categories follow the order of the rows, so sorting the rows by
;; `:mpg` ranks the cars:

(-> (rdatasets/datasets-mtcars)
    (tc/order-by :mpg)
    (pj/lay-lollipop :rownames :mpg)
    (pj/coord :flip)
    (pj/options {:title "Cars Ranked by MPG"}))

(kind/test-last [(fn [v] (let [mtcars (rdatasets/datasets-mtcars)
                               by-name (zipmap (:rownames mtcars) (:mpg mtcars))
                               cars (-> v
                                        pj/plan
                                        :panels
                                        first
                                        :y-domain)]
                           (and (= 32 (:points (pj/svg-summary v)))
                                (= 32 (count cars))
                                (apply <= (map by-name cars)))))])

;; ### Stacked bar (proportional / fill)
;; Source: [Vega-Lite: Stacked Bar Normalized](https://vega.github.io/vega-lite/examples/stacked_bar_normalize.html)

;; Counts normalized to a proportion within each day:

(-> (rdatasets/reshape2-tips)
    (pj/lay-bar :day {:position :fill :color :sex})
    (pj/options {:title "Gender Proportion by Day (100% stacked)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Density-normalized histogram with density curve
;; Source: [Python Graph Gallery: Histogram + Density](https://python-graph-gallery.com/density-and-histogram-together/)

;; Both layers would be drawn in the default grey, so the density is
;; given a color of its own, partly transparent, to stand apart from the
;; bars:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length)
    (pj/lay-histogram {:normalize :density})
    (pj/lay-density {:color "steelblue" :alpha 0.4})
    (pj/options {:title "Sepal Length: Histogram + Density Curve"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Equal aspect ratio scatter
;; Source: [D3 Graph Gallery: scatter basic](https://d3-graph-gallery.com/graph/scatter_basic.html)
;; `(pj/coord :fixed)` draws one data unit at the same length on both
;; axes.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/coord :fixed)
    (pj/options {:title "Iris Sepals (Equal Aspect Ratio)"}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; ### Value bar chart (pre-computed heights)
;; Source: [ECharts: Basic Bar](https://echarts.apache.org/examples/en/editor.html?c=bar-simple)

(-> {:category ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]
     :value [120 200 150 80 70 110 130]}
    (pj/lay-bar :category :value)
    (pj/options {:title "Weekly Sales"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Colored density curves
;; Source: [Python Graph Gallery: Multiple Density](https://python-graph-gallery.com/density-plot/)

(-> (rdatasets/datasets-iris)
    (pj/lay-density :sepal-length {:color :species})
    (pj/options {:title "Sepal Length by Species"
                 :x-label "Sepal Length (cm)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Scatter with LOESS and confidence band by group
;; Source: [R Graph Gallery: Scatter with smoothing](https://r-graph-gallery.com/scatterplot.html)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width {:color :species})
    pj/lay-point
    (pj/lay-smooth {:confidence-band true})
    (pj/options {:title "Iris: Scatter + LOESS by Species"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 3 (:lines s)))))])

;; ### Errorbar chart
;; Source: [Vega-Lite: Layered Point + Error Bar](https://vega.github.io/vega-lite/examples/layer_point_errorbar_ci.html)

(-> (rdatasets/datasets-iris)
    (pj/lay-summary :species :sepal-length)
    (pj/options {:title "Mean Sepal Length +/- SE by Species"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Points with rug (marginal marks)
;; Source: [Python Graph Gallery: Rug Plot](https://python-graph-gallery.com/rug-plot/)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    pj/lay-point
    pj/lay-rug
    (pj/options {:title "Iris: Scatter with Rug Marks"}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; ---
;; ## Evolution Charts

;; ### Step chart with filled area
;; Source: [Vega-Lite: Step Chart](https://vega.github.io/vega-lite/examples/line_step.html)
;; Source: [ECharts: Step Area](https://echarts.apache.org/examples/en/editor.html?c=line-step)

;; Layering step and area fills the region below the steps. The area's
;; own edge runs in straight lines from one value to the next; with a
;; value for every month, the difference from the steps is too small to
;; see:

(-> (rdatasets/ggplot2-economics)
    (pj/pose :date :unemploy)
    pj/lay-step
    pj/lay-area
    (pj/options {:title "US Unemployment (Step Area)"
                 :x-label "Date"
                 :y-label "Unemployed (thousands)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:lines s))
                                (pos? (:polygons s)))))])

;; ### Area chart with line
;; Source: [ECharts: Basic Area](https://echarts.apache.org/examples/en/editor.html?c=area-basic)

;; Layering area and line gives a filled region with a sharp boundary:

(-> (rdatasets/ggplot2-economics)
    (pj/pose :date :psavert)
    pj/lay-area
    pj/lay-line
    (pj/options {:title "US Personal Savings Rate"
                 :x-label "Date"
                 :y-label "Savings Rate (%)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (pos? (:lines s)))))])

;; ### Multi-series line chart (Texas housing)
;; Source: [Vega-Lite: Multi Series Line](https://vega.github.io/vega-lite/examples/line_color.html)

(-> (rdatasets/ggplot2-txhousing)
    (tc/select-rows #(#{"Houston" "Dallas" "Austin" "San Antonio"} (:city %)))
    (pj/pose :date :median {:color :city})
    pj/lay-line
    (pj/options {:title "Texas Median Home Prices"
                 :x-label "Date"
                 :y-label "Median Price ($)"}))

(kind/test-last [(fn [v] (pos? (:lines (pj/svg-summary v))))])

;; ### Spaghetti plot (many series)
;; Source: [Python Graph Gallery: Spaghetti Plot](https://python-graph-gallery.com/125-small-multiples-for-line-chart/)

;; Each subject in the sleep study gets a line showing reaction time over
;; days. `:group` draws one line per subject in a single color, so the
;; eye follows the spread of the lines rather than any one subject:

(-> (rdatasets/lme4-sleepstudy)
    (pj/pose :days :reaction {:group :subject})
    pj/lay-line
    pj/lay-point
    (pj/options {:title "Sleep Deprivation: Reaction Time by Subject"
                 :x-label "Days of Sleep Deprivation"
                 :y-label "Reaction Time (ms)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 18 (:lines s))
                                (= 180 (:points s)))))])

;; ### Step chart of a single subject
;; Source: [D3 Graph Gallery: Step Chart](https://d3-graph-gallery.com/graph/line_basic.html)

(-> (rdatasets/lme4-sleepstudy)
    (tc/select-rows #(= "308" (str (:subject %))))
    (pj/pose :days :reaction)
    pj/lay-step
    pj/lay-point
    (pj/options {:title "Subject 308: Reaction Time (Step)"
                 :x-label "Days"
                 :y-label "Reaction Time (ms)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:lines s))
                                (pos? (:points s)))))])

;; ---
;; ## Scatter Variations

;; ### Old Faithful eruptions
;; Source: [R Graph Gallery: Basic Scatter](https://r-graph-gallery.com/scatterplot.html)

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions :waiting)
    pj/lay-point
    (pj/options {:title "Old Faithful Geyser"
                 :x-label "Eruption Duration (min)"
                 :y-label "Waiting Time (min)"}))

(kind/test-last [(fn [v] (= 272 (:points (pj/svg-summary v))))])

;; ### Scatter with LOESS on Old Faithful
;; Source: [Python Graph Gallery: Scatter with Smoothing](https://python-graph-gallery.com/42-custom-linear-regression-fit-seaborn/)

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions :waiting)
    pj/lay-point
    pj/lay-smooth
    (pj/options {:title "Old Faithful with LOESS"
                 :x-label "Eruption Duration (min)"
                 :y-label "Waiting Time (min)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 272 (:points s))
                                (pos? (:lines s)))))])

;; ### Scatter with alpha blending for overplotting
;; Source: [Vega-Lite: Scatter with Opacity](https://vega.github.io/vega-lite/examples/point_2d.html)

;; Transparency reveals density in overplotted regions. Same
;; ~54k-row dataset; raster output (`:format :bufimg`) keeps the
;; page weight reasonable.

(-> (rdatasets/ggplot2-diamonds)
    (pj/lay-point :carat :price {:alpha 0.05})
    (pj/options {:title "Diamond Price vs Carat (alpha = 0.05)"
                 :x-label "Carat"
                 :y-label "Price (US dollars)"
                 :format :bufimg}))

(kind/test-last [(fn [v] (instance? java.awt.image.BufferedImage (pj/plot v)))])

;; ### Scatter colored by continuous variable
;; Source: [D3 Graph Gallery: Scatter Color](https://d3-graph-gallery.com/graph/scatter_basic.html)

;; Color mapped to a continuous variable (horsepower):

(-> (rdatasets/datasets-mtcars)
    (pj/lay-point :wt :mpg {:color :hp})
    (pj/options {:title "Cars: Color by Horsepower"
                 :x-label "Weight (1000 lbs)"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (= 32 (:points (pj/svg-summary v))))])

;; ### Scatter with multiple aesthetics (color and size)
;; Source: [D3 Graph Gallery: Bubble Chart](https://d3-graph-gallery.com/graph/bubble_basic.html)

(-> (rdatasets/datasets-mtcars)
    (pj/lay-point :hp :mpg {:color :cyl :size :disp})
    (pj/options {:title "Cars: Color by Cylinders, Size by Displacement"
                 :x-label "Horsepower"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (= 32 (:points (pj/svg-summary v))))])

;; ### Bubble chart: Gapminder 2007
;; Source: [D3 Graph Gallery: Bubble](https://d3-graph-gallery.com/graph/bubble_basic.html)

(-> (tc/select-rows (rdatasets/gapminder-gapminder) #(= 2007 (:year %)))
    (pj/lay-point :gdp-percap :life-exp {:color :continent :size :pop :alpha 0.6})
    (pj/scale :x :log)
    (pj/options {:title "Gapminder 2007"
                 :x-label "GDP per Capita (log)"
                 :y-label "Life Expectancy"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Midwest demographics: scatter with size and transparency
;; Source: [Python Graph Gallery: Bubble](https://python-graph-gallery.com/bubble-plot/)

(-> (rdatasets/ggplot2-midwest)
    (pj/lay-point :percollege :percbelowpoverty {:color :state :size :poptotal :alpha 0.5})
    (pj/options {:title "Midwest: College Education vs Poverty"
                 :x-label "Percent College Educated"
                 :y-label "Percent Below Poverty"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Mammals: body weight against brain weight (log-log)
;; Source: [ECharts: Scatter Logarithmic](https://echarts.apache.org/examples/en/editor.html?c=scatter-logarithmic-regression)

(def msleep
  (tc/drop-missing (rdatasets/ggplot2-msleep) [:sleep-total :bodywt :brainwt :vore]))

(-> msleep
    (pj/lay-point :bodywt :brainwt {:color :vore})
    (pj/scale :x :log)
    (pj/scale :y :log)
    (pj/options {:title "Mammal Body vs Brain Weight (log-log)"
                 :x-label "Body Weight (kg, log)"
                 :y-label "Brain Weight (kg, log)"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Scatter with equal aspect ratio
;; Source: [Vega-Lite: Scatter with Fixed Aspect](https://vega.github.io/vega-lite/examples/point_2d.html)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :petal-length {:color :species})
    pj/lay-point
    (pj/coord :fixed)
    (pj/options {:title "Iris: Sepal vs Petal Length (1:1 Aspect)"
                 :x-label "Sepal Length"
                 :y-label "Petal Length"}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; ### Points with labels (top fuel-efficient cars)
;; Source: [Vega-Lite: Text Marks](https://vega.github.io/vega-lite/examples/text_scatterplot_colored.html)

;; `:align-x :center` with a negative `:offset-y` puts each label above
;; its point, so the label does not cover the point:

(-> (rdatasets/datasets-mtcars)
    (tc/order-by [:mpg] :desc)
    (tc/select-rows (range 5))
    (pj/pose :wt :mpg)
    pj/lay-point
    (pj/lay-label {:text :rownames :align-x :center :offset-y -16})
    (pj/options {:title "Top 5 Most Fuel Efficient Cars"
                 :x-label "Weight (1000 lbs)"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 5 (:points s))
                                (pos? (count (:texts s))))))])

;; ### Iris scatter with linear regression per species
;; Source: [R Graph Gallery: Scatter with Groups](https://r-graph-gallery.com/scatterplot.html)

(-> (rdatasets/datasets-iris)
    (pj/pose :petal-length :petal-width {:color :species})
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model})
    (pj/options {:title "Iris Petals with Linear Fit per Species"
                 :x-label "Petal Length"
                 :y-label "Petal Width"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 3 (:lines s)))))])

;; ### Linear regression with confidence band
;; Source: [Vega-Lite: Regression + CI](https://vega.github.io/vega-lite/examples/layer_point_line_regression.html)

(-> (rdatasets/datasets-mtcars)
    (pj/pose :wt :mpg)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model :confidence-band true})
    (pj/options {:title "Weight vs MPG with 95% Confidence Band"
                 :x-label "Weight (1000 lbs)"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 32 (:points s))
                                (pos? (:lines s))
                                (pos? (:polygons s)))))])

;; ### Multiple smoothers on one plot
;; Source: [R Graph Gallery: Multiple Smoothers](https://r-graph-gallery.com/scatterplot.html)

;; Linear regression and LOESS on the same axes:

(-> (rdatasets/datasets-mtcars)
    (pj/pose :wt :mpg)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model})
    pj/lay-smooth
    (pj/options {:title "Cars: Linear Model and LOESS Smoothers"
                 :x-label "Weight (1000 lbs)"
                 :y-label "Miles per Gallon"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 32 (:points s))
                                (>= (:lines s) 2))))])

;; ---
;; ## Distribution Variations

;; ### Old Faithful histogram with density curve
;; Source: [Python Graph Gallery: Histogram + Density](https://python-graph-gallery.com/density-and-histogram-together/)

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions)
    (pj/lay-histogram {:normalize :density :binwidth 0.25})
    (pj/lay-density {:color "steelblue" :alpha 0.4})
    (pj/options {:title "Old Faithful: Histogram + Density"
                 :x-label "Eruption Duration (min)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Density with rug on Old Faithful
;; Source: [Python Graph Gallery: Density + Rug](https://python-graph-gallery.com/71-density-plot-with-shade-seaborn/)

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions)
    pj/lay-density
    pj/lay-rug
    (pj/options {:title "Old Faithful: Density with Rug"
                 :x-label "Eruption Duration (min)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (pos? (:lines s)))))])

;; ### Diamond depth density
;; Source: [Vega-Lite: Density Plot](https://vega.github.io/vega-lite/examples/area_density.html)

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :depth)
    pj/lay-density
    (pj/options {:title "Distribution of Diamond Depth"
                 :x-label "Depth (%)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Diamond depth histogram with density
;; Source: [Python Graph Gallery: Histogram + Density](https://python-graph-gallery.com/density-and-histogram-together/)

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :depth)
    (pj/lay-histogram {:normalize :density})
    (pj/lay-density {:color "steelblue" :alpha 0.4})
    (pj/options {:title "Diamond Depth: Histogram + Density"
                 :x-label "Depth (%)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Colored density by species (petal width)
;; Source: [Python Graph Gallery: Multiple Density](https://python-graph-gallery.com/density-plot/)

(-> (rdatasets/datasets-iris)
    (pj/lay-density :petal-width {:color :species})
    (pj/options {:title "Iris Petal Width by Species"
                 :x-label "Petal Width (cm)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Colored density: mammal sleep
;; Source: [Python Graph Gallery: Density by Group](https://python-graph-gallery.com/density-plot/)

(-> msleep
    (pj/lay-density :sleep-total {:color :vore})
    (pj/options {:title "Sleep Duration by Diet Type"
                 :x-label "Total Sleep (hours)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Histogram with specific bin count
;; Source: [Vega-Lite: Histogram with Bins](https://vega.github.io/vega-lite/examples/bar_binned_data.html)

(-> (rdatasets/datasets-faithful)
    (pj/pose :waiting)
    (pj/lay-histogram {:bins 15})
    (pj/options {:title "Waiting Time Between Eruptions (15 bins)"
                 :x-label "Waiting Time (min)"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Simulated approximately-normal distribution
;; Source: [ECharts: Histogram](https://echarts.apache.org/examples/en/editor.html?c=bar-histogram)

(-> (let [r (rng/rng :jdk 7)]
      {:value (repeatedly 500 #(+ (* 2.0 (rng/drandom r))
                                  (* 2.0 (rng/drandom r))
                                  (* 2.0 (rng/drandom r))
                                  -3.0))})
    (pj/pose :value)
    (pj/lay-histogram {:bins 30 :normalize :density})
    (pj/lay-density {:color "steelblue" :alpha 0.4})
    (pj/options {:title "Simulated Distribution: Histogram + Density"
                 :x-label "Value"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Boxplot: highway mileage by class
;; Source: [R Graph Gallery: Boxplot](https://r-graph-gallery.com/boxplot.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :class :hwy {:color :class})
    pj/lay-boxplot
    (pj/options {:title "Highway MPG by Vehicle Class"
                 :x-label "Class"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Horizontal boxplot
;; Source: [Python Graph Gallery: Horizontal Box](https://python-graph-gallery.com/boxplot/)

(-> (rdatasets/datasets-iris)
    (pj/pose :species :sepal-length {:color :species})
    pj/lay-boxplot
    (pj/coord :flip)
    (pj/options {:title "Iris Sepal Length (Horizontal Box)"
                 :x-label "Species"
                 :y-label "Sepal Length (cm)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Grouped boxplot
;; Source: [Vega-Lite: 2D Box Plot](https://vega.github.io/vega-lite/examples/boxplot_2D_vertical.html)

;; Boxplots split by both day and sex:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill {:color :sex})
    pj/lay-boxplot
    (pj/options {:title "Total Bill by Day and Gender (Grouped Boxplot)"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Violin: iris sepal width
;; Source: [Python Graph Gallery: Violin](https://python-graph-gallery.com/violin-plot/)

(-> (rdatasets/datasets-iris)
    (pj/pose :species :sepal-width {:color :species})
    pj/lay-violin
    (pj/options {:title "Iris Sepal Width (Violin)"
                 :x-label "Species"
                 :y-label "Sepal Width (cm)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Horizontal violin
;; Source: [Python Graph Gallery: Horizontal Violin](https://python-graph-gallery.com/violin-plot/)

(-> (rdatasets/datasets-iris)
    (pj/pose :species :petal-width {:color :species})
    pj/lay-violin
    (pj/coord :flip)
    (pj/options {:title "Iris Petal Width (Horizontal Violin)"
                 :x-label "Species"
                 :y-label "Petal Width (cm)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Violin with points (raincloud-like)
;; Source: [Python Graph Gallery: Raincloud Plot](https://python-graph-gallery.com/raincloud-plot/)

;; Layering violin and points shows both distribution shape and
;; individual observations:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-violin
    pj/lay-point
    (pj/options {:title "Tips: Violin with Individual Points"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (= 244 (:points s)))))])

;; ### Triple layer: violin, boxplot and points
;; Source: [Python Graph Gallery: Violin + Box](https://python-graph-gallery.com/violin-plot/)

;; All three distribution representations combined:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-violin
    pj/lay-boxplot
    pj/lay-point
    (pj/options {:title "Tips: Violin + Boxplot + Points"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (pos? (:points s)))))])

;; ### Violin by smoker status
;; Source: [Python Graph Gallery: Violin by Group](https://python-graph-gallery.com/violin-plot/)

(-> (rdatasets/reshape2-tips)
    (pj/pose :smoker :total-bill {:color :smoker})
    pj/lay-violin
    (pj/options {:title "Total Bill by Smoking Status"
                 :x-label "Smoker"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Ridgeline: iris petal length
;; Source: [Python Graph Gallery: Ridgeline](https://python-graph-gallery.com/ridgeline-plot/)

(-> (rdatasets/datasets-iris)
    (pj/pose :species :petal-length)
    pj/lay-ridgeline
    (pj/options {:title "Iris Petal Length by Species (Ridgeline)"
                 :x-label "Species"
                 :y-label "Petal Length (cm)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Ridgeline: diamond price by color grade
;; Source: [Python Graph Gallery: Ridgeline by Category](https://python-graph-gallery.com/ridgeline-plot/)

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :color :price)
    pj/lay-ridgeline
    (pj/options {:title "Diamond Price by Color Grade (Ridgeline)"
                 :x-label "Color"
                 :y-label "Price ($)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Boxplot: airquality ozone by month
;; Source: [R Graph Gallery: Box by Group](https://r-graph-gallery.com/boxplot.html)

(def airquality
  (-> (rdatasets/datasets-airquality)
      (tc/drop-missing :ozone)
      (tc/add-column :month-name
                     (fn [ds] (map #(get {5 "May" 6 "Jun" 7 "Jul" 8 "Aug" 9 "Sep"} %)
                                   (ds :month))))))

(-> airquality
    (pj/pose :month-name :ozone {:color :month-name})
    pj/lay-boxplot
    (pj/options {:title "New York Ozone by Month"
                 :x-label "Month"
                 :y-label "Ozone (ppb)"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ---
;; ## Ranking Variations

;; ### Bar chart: cars per class
;; Source: [Vega-Lite: Simple Bar](https://vega.github.io/vega-lite/examples/bar.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :class)
    pj/lay-bar
    (pj/options {:title "Vehicle Count by Class"
                 :x-label "Class"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (= 7 (:polygons (pj/svg-summary v))))])

;; ### Grouped bar chart
;; Source: [Vega-Lite: Grouped Bar](https://vega.github.io/vega-lite/examples/bar_grouped.html)

;; Counts of tips by day, grouped (dodged) by gender:

(-> (rdatasets/reshape2-tips)
    (pj/lay-bar :day {:color :sex})
    (pj/options {:title "Tips Count by Day and Gender"
                 :x-label "Day"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Horizontal value bar chart
;; Source: [ECharts: Bar Horizontal](https://echarts.apache.org/examples/en/editor.html?c=bar-y-category)

(-> {:country ["US" "China" "Japan" "Germany" "UK" "India" "France"]
     :gdp [21.4 14.7 5.1 3.8 2.8 2.7 2.6]}
    (pj/lay-bar :gdp :country)
    (pj/options {:title "GDP by Country (2019)"
                 :x-label "GDP (Trillion $)"
                 :y-label "Country"}))

(kind/test-last [(fn [v] (= 7 (:polygons (pj/svg-summary v))))])

;; ### Diverging bar chart
;; Source: [Python Graph Gallery: Diverging Bar](https://python-graph-gallery.com/diverging-bar-chart/)

;; Value bars support negative values, creating a diverging pattern:

(-> {:metric ["Quality" "Speed" "Usability" "Reliability" "Support" "Price" "Design" "Docs"]
     :score [-30 -20 -10 5 15 25 35 45]}
    (pj/lay-bar :score :metric)
    (pj/lay-rule-v {:x-intercept 0})
    (pj/options {:title "Customer Satisfaction Scores"
                 :x-label "Net Score"
                 :y-label "Metric"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 8 (:polygons s))
                                (pos? (:lines s)))))])

;; ### Lollipop: mean highway mileage by manufacturer
;; Source: [R Graph Gallery: Lollipop](https://r-graph-gallery.com/lollipop-plot.html)

(-> (rdatasets/ggplot2-mpg)
    (tc/group-by [:manufacturer])
    (tc/aggregate {:mean-hwy (fn [ds] (dfn/mean (ds :hwy)))})
    (tc/order-by :mean-hwy)
    (pj/lay-lollipop :manufacturer :mean-hwy)
    (pj/coord :flip)
    (pj/options {:title "Mean Highway MPG by Manufacturer"
                 :x-label "Manufacturer"
                 :y-label "Mean Highway MPG"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 15 (:points s))
                                (pos? (:lines s)))))])

;; ### Lollipop: iris mean sepal length by species
;; Source: [D3 Graph Gallery: Lollipop](https://d3-graph-gallery.com/graph/lollipop_basic.html)

(-> (rdatasets/datasets-iris)
    (tc/group-by [:species])
    (tc/aggregate {:mean-sl (fn [ds] (fstats/mean (ds :sepal-length)))})
    (pj/lay-lollipop :species :mean-sl)
    (pj/coord :flip)
    (pj/options {:title "Mean Sepal Length by Species"
                 :x-label "Species"
                 :y-label "Mean Sepal Length (cm)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 3 (:points s))
                                (pos? (:lines s)))))])

;; ---
;; ## Heatmaps and 2D Density

;; ### 2D density tile on Old Faithful
;; Source: [R Graph Gallery: 2D Density](https://r-graph-gallery.com/2d-density-chart.html)

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions :waiting)
    pj/lay-density-2d
    (pj/options {:title "Old Faithful: 2D Density"
                 :x-label "Eruption Duration (min)"
                 :y-label "Waiting Time (min)"}))

(kind/test-last [(fn [v] (pos? (:visible-tiles (pj/svg-summary v))))])

;; ### Scatter with 2D density on Old Faithful
;; Source: [Python Graph Gallery: Scatter + 2D Density](https://python-graph-gallery.com/2d-density-plot-with-ggplot2/)

;; Layers are drawn in the order they are added. The tiles of the 2D
;; density are opaque, so the points are added after them, in white to
;; stand out from the dark tiles:

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions :waiting)
    pj/lay-density-2d
    (pj/lay-point {:color "white" :alpha 0.6})
    (pj/options {:title "Old Faithful: Scatter + Density"
                 :x-label "Eruption Duration (min)"
                 :y-label "Waiting Time (min)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 272 (:points s))
                                (pos? (:visible-tiles s)))))])

;; ### Contour plot on Old Faithful
;; Source: [D3 Graph Gallery: Contour](https://d3-graph-gallery.com/graph/density2d_contour.html)

(-> (rdatasets/datasets-faithful)
    (pj/pose :eruptions :waiting)
    pj/lay-point
    pj/lay-contour
    (pj/options {:title "Old Faithful: Scatter + Contour"
                 :x-label "Eruption Duration (min)"
                 :y-label "Waiting Time (min)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 272 (:points s))
                                (pos? (:lines s)))))])

;; ### Contour only (no scatter)
;; Source: [Vega-Lite: Density Contour](https://vega.github.io/vega-lite/examples/area_density_contour.html)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :petal-length)
    pj/lay-contour
    (pj/options {:title "Iris: Sepal vs Petal Length Contour"
                 :x-label "Sepal Length"
                 :y-label "Petal Length"}))

(kind/test-last [(fn [v] (pos? (:lines (pj/svg-summary v))))])

;; ### Pre-computed heatmap tile
;; Source: [ECharts: Heatmap](https://echarts.apache.org/examples/en/editor.html?c=heatmap-cartesian)

;; Using faithfuld which has pre-computed density on a grid:

(-> (rdatasets/ggplot2-faithfuld)
    (pj/pose :eruptions :waiting {:fill :density})
    pj/lay-tile
    (pj/options {:title "Old Faithful: Pre-computed Density Heatmap"
                 :x-label "Eruption Duration"
                 :y-label "Waiting Time"}))

(kind/test-last [(fn [v] (pos? (:visible-tiles (pj/svg-summary v))))])

;; ### 2D density on diamonds (scatter underneath)
;; Source: [Python Graph Gallery: 2D Density](https://python-graph-gallery.com/2d-density-plot-with-ggplot2/)

;; Here the points are added first, so the tiles cover most of them and
;; the points outside the tiles remain visible:

(-> (rdatasets/ggplot2-diamonds)
    (tc/random 3000 {:seed 1 :repeat? false})
    (pj/pose :carat :price)
    pj/lay-point
    pj/lay-density-2d
    (pj/options {:title "Diamonds: Scatter + 2D Density"
                 :x-label "Carat"
                 :y-label "Price ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:visible-tiles s)))))])

;; ### 2D density on mpg
;; Source: [Vega-Lite: Density Heatmap](https://vega.github.io/vega-lite/examples/rect_heatmap_weather.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy)
    pj/lay-density-2d
    (pj/options {:title "MPG: Displacement vs Highway (Density)"
                 :x-label "Displacement (L)"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (pos? (:visible-tiles (pj/svg-summary v))))])

;; ### Numeric tile heatmap
;; Source: [ECharts: Heatmap](https://echarts.apache.org/examples/en/editor.html?c=heatmap-cartesian)

(-> {:row (mapcat #(repeat 6 %) (range 6))
     :col (flatten (repeat 6 (range 6)))
     :value (map #(Math/sin (* % 0.5)) (range 36))}
    (pj/pose :col :row {:fill :value})
    pj/lay-tile
    (pj/options {:title "Synthetic Heatmap (sin wave)"
                 :x-label "Column"
                 :y-label "Row"}))

(kind/test-last [(fn [v] (pos? (:visible-tiles (pj/svg-summary v))))])

;; ---
;; ## Error Bars and Summaries

;; ### Mean with error bars (pre-computed)
;; Source: [Vega-Lite: Error Bar + Point](https://vega.github.io/vega-lite/examples/layer_point_errorbar_ci.html)

(-> (rdatasets/datasets-iris)
    (tc/group-by [:species])
    (tc/aggregate {:mean (fn [ds] (fstats/mean (ds :sepal-length)))
                   :y-min (fn [ds] (- (fstats/mean (ds :sepal-length))
                                      (fstats/stddev (ds :sepal-length))))
                   :y-max (fn [ds] (+ (fstats/mean (ds :sepal-length))
                                      (fstats/stddev (ds :sepal-length))))})
    (pj/lay-errorbar :species :mean {:y-min :y-min :y-max :y-max})
    (pj/lay-point :species :mean)
    (pj/options {:title "Mean Sepal Length +/- SD by Species"
                 :x-label "Species"
                 :y-label "Sepal Length (cm)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 3 (:points s))
                                (pos? (:lines s)))))])

;; ### Summary with error bars (built-in)
;; Source: [Vega-Lite: Error Bar Summary](https://vega.github.io/vega-lite/examples/layer_point_errorbar_ci.html)

(-> (rdatasets/reshape2-tips)
    (pj/lay-summary :day :tip {:color :sex})
    (pj/options {:title "Mean Tip +/- SE by Day and Gender"
                 :x-label "Day"
                 :y-label "Tip ($)"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ---
;; ## Multi-Variable

;; ### Two columns on one axis
;; Source: [Vega-Lite: Multi Series Line](https://vega.github.io/vega-lite/examples/line_color.html)

;; A vector of columns in the `:y` slot draws each column as a line on
;; one panel, with a color and a legend entry per column:

(-> (rdatasets/ggplot2-economics)
    (pj/lay-line :date [:psavert :uempmed])
    (pj/options {:title "Savings Rate and Unemployment Duration"}))

(kind/test-last [(fn [v] (and (= {:panels 1 :lines 2}
                                 (select-keys (pj/svg-summary v) [:panels :lines]))
                              (= ["psavert" "uempmed"]
                                 (mapv :label (:entries (:legend (pj/plan v)))))))])

;; ### Two y-variables side by side

;; Two different y columns, each in a panel of its own. `pj/arrange`
;; takes a mapping naming two columns as a cell, and the layer added
;; afterwards is drawn in every cell.

(-> (rdatasets/ggplot2-economics)
    (pj/arrange [{:x :date :y :unemploy}
                 {:x :date :y :uempmed}])
    pj/lay-line
    (pj/options {:title "Unemployment: Total vs Median Duration"}))

(kind/test-last [(fn [v] (= {:panels 2 :lines 2}
                            (select-keys (pj/svg-summary v) [:panels :lines])))])

;; ### Three columns side by side

(-> (rdatasets/ggplot2-economics)
    (pj/arrange [{:x :date :y :unemploy}
                 {:x :date :y :uempmed}
                 {:x :date :y :psavert}])
    pj/lay-line
    (pj/options {:title "US Economic Indicators"}))

(kind/test-last [(fn [v] (= {:panels 3 :lines 3}
                            (select-keys (pj/svg-summary v) [:panels :lines])))])

;; ### Scatter and line, one per panel

;; Highway MPG as a scatter and city MPG as a line, side by side. Each
;; pose carries its own layer type, and `pj/arrange` places the two poses
;; as cells, each drawn as a panel of its own.

(pj/arrange
 [(-> (rdatasets/ggplot2-mpg)
      (pj/lay-point :displ :hwy)
      (pj/options {:title "Highway"}))
  (-> (rdatasets/ggplot2-mpg)
      (pj/lay-line :displ :cty)
      (pj/options {:title "City"}))])

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ---
;; ## Annotations

;; ### Scatter with reference lines
;; Source: [R Graph Gallery: Annotation](https://r-graph-gallery.com/scatterplot.html)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    pj/lay-point
    (pj/lay-rule-h {:y-intercept 3.0})
    (pj/lay-rule-h {:y-intercept 4.0})
    (pj/lay-rule-v {:x-intercept 5.0})
    (pj/lay-rule-v {:x-intercept 7.0})
    (pj/options {:title "Iris: Scatter with Reference Lines"
                 :x-label "Sepal Length"
                 :y-label "Sepal Width"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (>= (:lines s) 4))))])

;; ### Scatter with highlight bands
;; Source: [Vega-Lite: Rect Annotation](https://vega.github.io/vega-lite/examples/layer_rect_extent.html)

(-> (rdatasets/datasets-mtcars)
    (pj/pose :wt :mpg)
    pj/lay-point
    (pj/lay-band-h {:y-min 20 :y-max 30})
    (pj/lay-band-v {:x-min 2.5 :x-max 3.5})
    (pj/options {:title "Cars: Scatter with Highlight Bands"
                 :x-label "Weight (1000 lbs)"
                 :y-label "MPG"}))

(kind/test-last [(fn [v] (= 32 (:points (pj/svg-summary v))))])

;; ### Area chart with threshold line
;; Source: [ECharts: Area with Mark Line](https://echarts.apache.org/examples/en/editor.html?c=area-basic)

(-> (rdatasets/ggplot2-economics)
    (pj/pose :date :unemploy)
    pj/lay-area
    (pj/lay-rule-h {:y-intercept 8000})
    (pj/options {:title "US Unemployment with 8000 Threshold"
                 :x-label "Date"
                 :y-label "Unemployed (thousands)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (pos? (:lines s)))))])

;; ### Line chart with threshold annotation
;; Source: [ECharts: Line with Mark](https://echarts.apache.org/examples/en/editor.html?c=line-marker)

(-> airquality
    (pj/lay-line :rownames :ozone)
    (pj/lay-rule-h {:y-intercept 60})
    (pj/options {:title "NYC Ozone with Threshold at 60 ppb"
                 :x-label "Observation"
                 :y-label "Ozone (ppb)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:lines s)))))])

;; ### Scatter with safe zone band
;; Source: [Vega-Lite: Rect Selection](https://vega.github.io/vega-lite/examples/selection_layer_bar_month.html)

(-> airquality
    (pj/pose :wind :ozone)
    pj/lay-point
    (pj/lay-band-h {:y-min 0 :y-max 40})
    (pj/options {:title "Ozone vs Wind: Safe Zone Highlighted"
                 :x-label "Wind Speed (mph)"
                 :y-label "Ozone (ppb)"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ---
;; ## Faceted Charts

;; ### Scatter faceted by class
;; Source: [Vega-Lite: Faceted Scatter](https://vega.github.io/vega-lite/examples/trellis_scatter.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy)
    pj/lay-point
    (pj/facet :class {:cols 4})
    (pj/options {:title "MPG: Faceted by Vehicle Class"
                 :x-label "Displacement"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Grid of categories: columns by drive, rows by year
;; Source: [Vega-Lite: Trellis Grid](https://vega.github.io/vega-lite/examples/trellis_barley.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy)
    pj/lay-point
    (pj/facet {:col :drv :row :year})
    (pj/options {:title "MPG: Drive Type x Model Year"
                 :x-label "Displacement"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (let [panels (:panels (pj/plan v))]
                           (and (= 6 (:panels (pj/svg-summary v)))
                                ;; drive across, year down
                                (= ["f" "4" "r"] (distinct (map :col-label panels)))
                                (= ["1999" "2008"] (distinct (map :row-label panels))))))])

;; ### Grid of categories: columns by drive, rows by class
;; Source: [Vega-Lite: Trellis Grid Multi](https://vega.github.io/vega-lite/examples/trellis_scatter.html)
;;
;; A combination with no cars gets a panel reading "no data":

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy)
    pj/lay-point
    (pj/facet {:col :drv :row :class})
    (pj/options {:title "MPG: Drive x Class"
                 :x-label "Displacement"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (pos? (:panels (pj/svg-summary v))))])

(kind/test-last
 ;; Of the 3 x 7 combinations, the ones with no rows are labelled.
 [(fn [v]
    (= (- 21 (-> (rdatasets/ggplot2-mpg)
                 (tc/unique-by [:drv :class])
                 tc/row-count))
       (count (filter #{"no data"} (:texts (pj/svg-summary v))))))])

;; ### Facet by rows
;; Source: [Vega-Lite: Column Facet](https://vega.github.io/vega-lite/examples/trellis_bar.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy)
    pj/lay-point
    (pj/facet {:row :drv})
    (pj/options {:title "MPG: Row Facets by Drive Type"
                 :x-label "Displacement"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (and (= 3 (:panels (pj/svg-summary v)))
                              ;; one column of panels, one row per drive
                              (= #{0} (set (map :col (:panels (pj/plan v)))))))])

;; ### Faceted density
;; Source: [Python Graph Gallery: Small Multiples Density](https://python-graph-gallery.com/125-small-multiples-for-line-chart/)

(-> (rdatasets/datasets-iris)
    (pj/pose :petal-length)
    pj/lay-density
    (pj/facet :species)
    (pj/options {:title "Petal Length Density by Species"
                 :x-label "Petal Length (cm)"
                 :y-label "Density"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Faceted boxplot
;; Source: [Vega-Lite: Faceted Boxplot](https://vega.github.io/vega-lite/examples/boxplot.html)

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-boxplot
    (pj/facet :sex)
    (pj/options {:title "Total Bill by Day, Faceted by Gender"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (= 2 (:panels s)))))])

;; ### Faceted violin
;; Source: [Python Graph Gallery: Faceted Violin](https://python-graph-gallery.com/violin-plot/)

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-violin
    (pj/facet :sex)
    (pj/options {:title "Total Bill Violin by Day, Faceted by Gender"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:polygons s))
                                (= 2 (:panels s)))))])

;; ### Faceted bar chart
;; Source: [Vega-Lite: Trellis Bar](https://vega.github.io/vega-lite/examples/trellis_bar.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :class)
    pj/lay-bar
    (pj/facet :year)
    (pj/options {:title "Vehicle Class Count by Model Year"
                 :x-tick-angle -45
                 :x-label "Class"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Faceted scatter with regression per panel
;; Source: [Vega-Lite: Faceted with Regression](https://vega.github.io/vega-lite/examples/trellis_scatter.html)

(-> (rdatasets/datasets-iris)
    (pj/pose :petal-length :petal-width)
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model})
    (pj/facet :species)
    (pj/options {:title "Iris Petals: Faceted Regression"
                 :x-label "Petal Length"
                 :y-label "Petal Width"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (= 3 (:lines s))
                                (= 3 (:panels s)))))])

;; ### Grid of categories with boxplot
;; Source: [Vega-Lite: Faceted Box](https://vega.github.io/vega-lite/examples/boxplot.html)

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    pj/lay-boxplot
    (pj/facet {:col :time :row :smoker})
    (pj/options {:title "Tips: Day x Time x Smoker"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (= 4 (:panels (pj/svg-summary v))))])

;; ### Faceted scatter (Gapminder by continent)
;; Source: [D3 Graph Gallery: Small Multiples](https://d3-graph-gallery.com/graph/small_multiple_basic.html)

(-> (tc/select-rows (rdatasets/gapminder-gapminder) #(= 2007 (:year %)))
    (pj/pose :gdp-percap :life-exp)
    pj/lay-point
    (pj/scale :x :log)
    (pj/facet :continent)
    (pj/options {:title "Gapminder 2007 by Continent"
                 :x-label "GDP per Capita (log)"
                 :y-label "Life Expectancy"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Faceted line and points (sleepstudy per subject)
;; Source: [Python Graph Gallery: Small Multiples](https://python-graph-gallery.com/125-small-multiples-for-line-chart/)

;; Eighteen subjects do not fit in one row, so `{:cols 6}` wraps the
;; panels into rows of six.

(-> (rdatasets/lme4-sleepstudy)
    (pj/pose :days :reaction)
    pj/lay-line
    pj/lay-point
    (pj/facet :subject {:cols 6})
    (pj/options {:title "Sleep Study: Each Subject"
                 :x-label "Days"
                 :y-label "Reaction Time (ms)"
                 :height 600}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 18 (:panels s))
                                (pos? (:lines s))
                                (= 180 (:points s))
                                ;; Wrapped into rows of six: three rows.
                                (= {:cols 6} (:layout v)))))])

;; ### Faceted scatter with LOESS (mpg by cylinder)
;; Source: [Vega-Lite: Faceted with Loess](https://vega.github.io/vega-lite/examples/trellis_scatter.html)

(-> (rdatasets/ggplot2-mpg)
    (pj/pose :displ :hwy)
    pj/lay-point
    pj/lay-smooth
    (pj/facet :cyl)
    (pj/options {:title "MPG: Scatter + LOESS by Cylinder Count"
                 :x-label "Displacement"
                 :y-label "Highway MPG"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ---
;; ## Scatter Plot Matrices

;; ### SPLOM (3 variables)
;; Source: [Vega-Lite: SPLOM](https://vega.github.io/vega-lite/examples/interactive_splom.html)

(-> (rdatasets/datasets-mtcars)
    (pj/matrix [:mpg :hp :wt])
    (pj/options {:title "Motor Trend Cars: 3x3 SPLOM"}))

(kind/test-last [(fn [v] (= 9 (:panels (pj/svg-summary v))))])

;; ### SPLOM (2 variables)
;; Source: [D3 Graph Gallery: SPLOM](https://d3-graph-gallery.com/graph/correlogram_basic.html)

(-> (rdatasets/datasets-mtcars)
    (pj/matrix [:mpg :wt])
    (pj/options {:title "MPG vs Weight: 2x2 SPLOM"}))

(kind/test-last [(fn [v] (= 4 (:panels (pj/svg-summary v))))])

;; ---
;; ## Scale Variations

;; ### Log scale scatter
;; Source: [ECharts: Scatter Logarithmic](https://echarts.apache.org/examples/en/editor.html?c=scatter-logarithmic-regression)

(-> (rdatasets/ggplot2-diamonds)
    (tc/random 2000 {:seed 1 :repeat? false})
    (pj/lay-point :carat :price {:alpha 0.15})
    (pj/scale :y :log)
    (pj/options {:title "Diamond Price (Log Scale)"
                 :x-label "Carat"
                 :y-label "Price ($, log)"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ### Log scale on one axis
;; Source: [Python Graph Gallery: Log Scale](https://python-graph-gallery.com/scatter-plot/)

(-> msleep
    (pj/lay-point :bodywt :sleep-total {:color :vore})
    (pj/scale :x :log)
    (pj/options {:title "Body Weight vs Sleep (log x-axis)"
                 :x-label "Body Weight (kg, log)"
                 :y-label "Total Sleep (hours)"}))

(kind/test-last [(fn [v] (pos? (:points (pj/svg-summary v))))])

;; ---
;; ## Part of Whole

;; ### Stacked bar (diamonds cut by color)
;; Source: [Vega-Lite: Stacked Bar](https://vega.github.io/vega-lite/examples/stacked_bar_weather.html)

(-> (rdatasets/ggplot2-diamonds)
    (pj/pose :cut {:color :color})
    (pj/lay-bar {:position :stack})
    (pj/options {:title "Diamonds by Cut and Color (Stacked)"
                 :x-label "Cut"
                 :y-label "Count"}))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; ### Bars with points

;; Bars of the mean bill for each day, with every bill drawn over them.
;; The bar layer reads a dataset of its own, the means computed with
;; Tablecloth, and the points read the pose's rows. `:jitter` spreads
;; the points across the band:

(-> (rdatasets/reshape2-tips)
    (pj/pose :day :total-bill)
    (pj/lay-bar {:data (-> (rdatasets/reshape2-tips)
                           (tc/group-by [:day])
                           (tc/aggregate {:total-bill #(/ (reduce + (:total-bill %))
                                                          (tc/row-count %))}))
                 :alpha 0.4})
    (pj/lay-point {:jitter true})
    (pj/options {:title "Tips: Mean Total Bill by Day, and Each Bill"
                 :x-label "Day"
                 :y-label "Total Bill ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)
                               n (tc/row-count (rdatasets/reshape2-tips))]
                           ;; a bar for each day, a point for each bill
                           (and (= 4 (:polygons s))
                                (= n (:points s)))))])

;; ---
;; ## Density-Based Views

;; Two density-based examples: a 2D density of iris measurements, and a
;; contour-plus-scatter of the diamonds data.

;; ### Iris density2d
;; Source: [Python Graph Gallery: 2D Density](https://python-graph-gallery.com/2d-density-plot-with-ggplot2/)

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    pj/lay-density-2d
    (pj/options {:title "Iris: 2D Density"
                 :x-label "Sepal Length"
                 :y-label "Sepal Width"}))

(kind/test-last [(fn [v] (pos? (:visible-tiles (pj/svg-summary v))))])

;; ### Diamonds contour with scatter
;; Source: [D3 Graph Gallery: Contour](https://d3-graph-gallery.com/graph/density2d_contour.html)

(-> (rdatasets/ggplot2-diamonds)
    (tc/random 1000 {:seed 1 :repeat? false})
    (pj/pose :carat :price)
    pj/lay-contour
    pj/lay-point
    (pj/options {:title "Diamonds: Contour + Scatter"
                 :x-label "Carat"
                 :y-label "Price ($)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (pos? (:points s))
                                (pos? (:lines s)))))])

;; ## Timelines

;; ### Gantt schedule by team
;; Source: [R Graph Gallery: Gantt Chart](https://r-graph-gallery.com/web-time-series-and-facetting.html)

;; Horizontal interval bars with one row per task, dates as bar
;; bounds, and color encoding the responsible team.

(-> {:task  ["Design" "Build" "Integration" "Testing" "Launch"]
     :start (mapv #(.toInstant %) [#inst "2024-01-01" #inst "2024-02-15"
                                   #inst "2024-04-01" #inst "2024-05-01"
                                   #inst "2024-06-01"])
     :end   (mapv #(.toInstant %) [#inst "2024-02-15" #inst "2024-04-15"
                                   #inst "2024-05-01" #inst "2024-06-01"
                                   #inst "2024-06-15"])
     :team  ["A" "B" "B" "C" "A"]}
    (pj/lay-interval-h :start :task {:x-end :end :color :team})
    (pj/options {:title "Project Schedule by Team"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 5 (:polygons s)))))])
