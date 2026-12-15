;; # Quickstart
;;
;; A minimal introduction to Plotje

;; ## Setup
;;
;; Add Plotje to your `deps.edn`. Current release: [![Clojars Project](https://img.shields.io/clojars/v/org.scicloj/plotje.svg)](https://clojars.org/org.scicloj/plotje)

^{:kindly/hide-code true :kindly/kind :kind/md}
(str ;; The version is read from version.edn, the file build.clj reads,
     ;; so the install line names the release the build makes.
     "```clojure\norg.scicloj/plotje {:mvn/version \""
     (:version (read-string (slurp "version.edn")))
     "\"}\n```")

;; For this demo, you will also need:
;;
;; * [![Clojars Project](https://img.shields.io/clojars/v/org.scicloj/clay.svg)](https://clojars.org/org.scicloj/clay) - to visualize plots with [Clay](https://scicloj.github.io/clay). Follow Clay documentation for recommended usage. You may find the [videos](https://scicloj.github.io/clay/#videos) useful. It is recommended to set Clay up using the [Setup](https://scicloj.github.io/clay/#setup) for your specific IDE or editor.
;; * [![Clojars Project](https://img.shields.io/clojars/v/org.scicloj/metamorph.ml.svg)](https://clojars.org/org.scicloj/metamorph.ml) - for [the RDatasets collection](./plotje_book.datasets.html#the-rdatasets-collection)

;; Then require the API:

(ns plotje-book.quickstart
  (:require
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]))

;; Use [Clay](https://scicloj.github.io/clay/) or other
;; [Kindly](https://scicloj.github.io/kindly-noted/)-compatible tools
;; to visualize the examples below.

;; ## Your First Plot
;;
;; Load the classic [iris](https://en.wikipedia.org/wiki/Iris_flower_data_set) dataset and scatter two columns:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; - `rdatasets/datasets-iris` loads the classic iris dataset from
;; [the RDatasets collection](./plotje_book.datasets.html#the-rdatasets-collection)
;; as a [Tablecloth](https://scicloj.github.io/tablecloth/) dataset
;; with keyword column names.
;; - `pj/lay-point` shows each row as a dot (scatter plot).

;; ## Plain Data
;;
;; You do not need to load a CSV -- Plotje accepts plain Clojure
;; data and coerces it into a dataset internally.
;; A map of columns works directly:

(-> {:height [1 2 3 4 5] :weight [2 4 3 5 4]}
    (pj/lay-point :height :weight))

(kind/test-last [(fn [v] (= 5 (:points (pj/svg-summary v))))])

;; When the dataset has few columns, you can skip the column names --
;; Plotje infers them from the dataset shape. The first column goes on
;; the x axis and the second on the y axis, so here `:weight` is on x:

(-> {:weight [1 2 3 4 5] :height [2 4 3 5 4]}
    pj/lay-point)

(kind/test-last [(fn [v] (and (= 5 (:points (pj/svg-summary v)))
                              ;; column order, not column name, decides the axis
                              (= "weight" (:x-label (pj/plan v)))))])

;; Auto-inference covers datasets of one to three columns, and a third
;; column is mapped to color. With 4 or more columns
;; no column is read by default -- pass column names like
;; `(pj/lay-point data :height :weight)`.

;; See [**Core Concepts**](./plotje_book.core_concepts.html#input-formats) for more input formats.

;; String column names also work -- keywords are conventional but not
;; required:

(-> {"height" [1 2 3 4 5] "weight" [2 4 3 5 4]}
    (pj/lay-point "height" "weight"))

(kind/test-last [(fn [v] (= 5 (:points (pj/svg-summary v))))])

;; ## Color

;; Map a column to `:color` to color points by group.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (some #{"setosa"} (:texts s))
                                (some #{"sepal length"} (:texts s)))))])

;; ## More Chart Types
;;
;; Each `pj/lay-*` function adds a different chart type.
;;
;; **Histogram** -- pass a single column for automatic binning:

(-> (rdatasets/datasets-iris)
    (pj/lay-histogram :sepal-length))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (pos? (:polygons s))
                                (zero? (:points s)))))])

;; **Bar chart** -- count occurrences of a categorical column:

(-> (rdatasets/datasets-iris)
    (pj/lay-bar :species))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 3 (:polygons s)))))])

;; **Horizontal bars** -- flip with `pj/coord`:

(-> (rdatasets/datasets-iris)
    (pj/lay-bar :species)
    (pj/coord :flip))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (= 3 (:polygons s))))])

;; **Line chart** -- connect points in order:

(-> {:day [1 2 3 4 5 6 7 8]
     :visits [3 5 4 7 6 8 7 9]}
    (pj/lay-line :day :visits))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:lines s))
                                (zero? (:points s)))))])

;; **Boxplot** -- compare distributions across categories:

(-> (rdatasets/datasets-iris)
    (pj/lay-boxplot :species :sepal-width))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (pos? (:lines s)))))])

;; See the [**Layer Types**](./plotje_book.layer_types.html#layer-types) chapter for the full list of chart types.

;; ## Inference
;;
;; `pj/pose` declares which columns to plot without committing to a
;; chart type. When a pipeline ends at `pj/pose` (no `pj/lay-*`),
;; Plotje picks the chart type from what each column holds -- numbers,
;; categories or dates, which the book calls the column's Plotje column
;; type.
;; Two numerical columns produce a scatter plot:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; A single categorical column produces a bar chart:

(-> (rdatasets/datasets-iris)
    (pj/pose :species))

(kind/test-last [(fn [v] (= 3 (:polygons (pj/svg-summary v))))])

;; A single numerical column produces a histogram:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; See the [**Inference Rules**](./plotje_book.inference_rules.html) chapter for the full set of rules.

;; ## Multiple Layers
;;
;; Use `pj/pose` to set column mappings for a pose,
;; then add layers with `pj/lay-*`. All layers on this pose
;; inherit the pose's mappings. Here `(pj/lay-smooth {:stat :linear-model})`
;; sets the layer's stat (the computation applied before rendering)
;; to a linear model, adding a regression line per group:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width {:color :species})
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 3 (:lines s)))))])

;; ## Titles and Labels
;;
;; Use `pj/options` for the title and the axis labels:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :petal-length :petal-width {:color :species})
    (pj/options {:title "Iris Petals"
                 :x-label "Petal Length (cm)"
                 :y-label "Petal Width (cm)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (some #{"Iris Petals"} (:texts s))
                                (some #{"Petal Length (cm)"} (:texts s)))))])

;; ## Panels
;;
;; The layers of a pose share one panel. For a panel per category of a
;; column, facet the pose by that column:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/facet :species))

(kind/test-last [(fn [v] (= 3 (:panels (pj/svg-summary v))))])

;; For a panel per column, write the column the panels share on the pose,
;; add a layer that names no columns, and facet over the other columns.
;; The pose names no `:y` until the facet gives each panel one. Each
;; panel draws the layer on its own column:

(-> (rdatasets/datasets-iris)
    (pj/pose {:x :sepal-length})
    pj/lay-point
    (pj/facet {:y [:sepal-width :petal-width]}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 2 (:panels s))
                                (= 300 (:points s)))))])

;; The [**Faceting**](./plotje_book.faceting.html) chapter teaches both
;; kinds of facet.

;; ## Dashboards
;;
;; Combine multiple plots with `pj/arrange`:

(pj/arrange [(pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width {:color :species})
             (pj/lay-histogram (rdatasets/datasets-iris) :sepal-length {:color :species})]
            {:cols 2})

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; ## Getting the SVG
;;
;; The examples above auto-render in this notebook because
;; [Clay](https://scicloj.github.io/clay/) recognizes Plotje poses
;; and visualizes them. In an interactive workflow with Clay (or
;; another [Kindly](https://scicloj.github.io/kindly-noted/)-compatible
;; tool), you rarely need the SVG explicitly.
;;
;; When you do want it -- to inspect the hiccup or embed the plot
;; in a webpage -- call `pj/plot`:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    pj/plot)

(kind/test-last [(fn [v] (and (vector? v)
                              (= :svg (first v))
                              (= :kind/hiccup2 (:kindly/kind (meta v)))))])

;; The result is a [hiccup](https://github.com/weavejester/hiccup)
;; vector starting with `:svg` -- a Clojure data representation of
;; the SVG markup. `pj/plot` attaches Kindly metadata to the vector
;; marking it as hiccup (`:kind/hiccup2`), and Clay renders a value as
;; its metadata says, so the notebook shows a plot above. To see the
;; hiccup value itself rather than its rendering, wrap with
;; `kind/pprint`:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    pj/plot
    kind/pprint)

(kind/test-last [(fn [v] (and (vector? v) (= :svg (first v))))])

;; ## Export

;; Save a plot to SVG with `pj/save`. It writes the file and returns it as a
;; `java.io.File`:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/save "/tmp/iris-scatter.svg"))

(kind/test-last [(fn [p] (and (instance? java.io.File p) (.exists p)))])

;; For PNG output, `(pj/save pose "x.png")` writes a raster image via
;; the Java2D backend; see the
;; [**Cookbook**](./plotje_book.cookbook.html#saving-to-png) for other
;; export paths.

;; ## Coming from ggplot2
;;
;; Readers who know ggplot2 can look up the Plotje spelling of each
;; ggplot2 function in [ggplot2 Equivalents](./plotje_book.ggplot2_equivalents.html).

;; ## What's Next
;;
;; On a first read, follow these chapters of Foundations in order:
;; Datasets, Poses, Core Concepts, Panels and Specifying Aesthetics.
;; Together they teach what Plotje reads, what a pose is, how a mapping
;; and a layer combine, where panels come from, and how to write a
;; mapping. The rest of Foundations is reference to come back to when a
;; question needs the precise rule.
;;
;; - [**Datasets**](./plotje_book.datasets.html) -- what kinds of data Plotje accepts (Tablecloth datasets, maps of vectors, sequences of row maps)
;; - [**Poses**](./plotje_book.pose_model.html) -- the mental model behind composable plotting
;; - [**Core Concepts**](./plotje_book.core_concepts.html) -- data formats, marks, stats, color, grouping, coordinates
;; - [**Panels**](./plotje_book.panels.html) -- where panels come from, and which forms draw two things inside one panel or across panels
;; - [**Specifying Aesthetics**](./plotje_book.specifying_aesthetics.html) -- how to write what a mapping means, in full or in shorthand
;; - [**Relationships**](./plotje_book.relationships.html) -- scatter plots, regression, density, and SPLOM
;; - [**Cookbook**](./plotje_book.cookbook.html) -- recipes for common multi-layer plots
;; - [**Configuration**](./plotje_book.configuration.html) -- themes, backgrounds, palettes, and other plot-level defaults
;; - [**Gallery**](./plotje_book.gallery.html) -- many more chart variations with side-by-side code
