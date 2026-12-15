;; # Poses
;;
;; Plotje is a composable plotting library inspired by
;; Wilkinson's [Grammar of Graphics](https://link.springer.com/book/10.1007/0-387-28695-0)
;; and Julia's [AlgebraOfGraphics.jl](https://aog.makie.org/stable/).
;; Its operators are shaped by Clojure idioms -- threading, merge,
;; plain maps -- rather than a custom DSL.
;;
;; Plotje calls the value at the heart of each plot a **pose**.
;; The word is photographic: a pose is the arrangement you settle
;; into before the picture is taken. In Plotje, the same shape is
;; a Clojure value -- which columns become axes, which become
;; color, which chart-type layers sit on top -- that you build,
;; inspect, and recombine until you call `pj/plot` and capture it.
;;
;; This chapter introduces the pose value step by step. Each
;; section shows a rendered plot followed by the printed pose
;; value, so you can see both what the library produces and the
;; data structure underneath.

(ns plotje-book.pose-model
  (:require
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]))

;; ## A pose describes a plot
;;
;; You build a pose by threading data through functions such as
;; `pj/pose`, `pj/lay-point`, `pj/options`, `pj/scale`, `pj/coord` and
;; `pj/facet`. Each of these functions returns a pose, which the next
;; function takes. `pj/arrange` combines several poses into one. When
;; the pose is ready, `pj/plot` renders it. (`pj/plot` is one of a few output
;; functions that turn a finished pose into a rendered result; the
;; [Architecture](./plotje_book.architecture.html#pipeline-overview) chapter walks the
;; full pipeline behind it.)
;;
;; The simplest pose carries some data and picks columns. With no
;; explicit chart type, the library infers one from the column
;; types:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; Two numerical columns produced a scatter. And because a pose is
;; just data, you can inspect it with `kind/pprint`:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width)
    kind/pprint)

(kind/test-last [(fn [v] (and (seq (:data v))
                              (= :sepal-length (:x (:mapping v)))
                              ;; the prose says this pose has no :opts key
                              (not (contains? v :opts))))])

;; A pose is a plain Clojure map. The dataset lives under `:data`,
;; the column mapping under `:mapping`, chart-type layers under
;; `:layers` (empty here, since none was attached). Plot-level
;; options go under `:opts` once `pj/options` or `pj/coord` adds one,
;; so this pose has no `:opts` key.

;; ## Poses carry mappings
;;
;; An **aesthetic** is a property of a mark that can be mapped to a
;; data column or fixed to a written value. Most aesthetics are visual:
;; `:x` and `:y` (where the mark sits), `:color`, `:size`, `:alpha` and
;; `:shape`. Others decide which rows are drawn together (`:group`) or
;; which panel a row is drawn in (`:col`, `:row`) -- the
;; [Glossary](./plotje_book.glossary.html#aesthetic) lists them all.
;; A **mapping** says which column, or which written value, an
;; aesthetic takes. We mapped columns to `:x` and `:y` above. A pose
;; accepts mappings for other aesthetics too. Here `:species` is mapped
;; to `:color`:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width {:color :species}))

(kind/test-last [(fn [v] (= 150 (:points (pj/svg-summary v))))])

;; The printed pose shows the full mapping:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width {:color :species})
    kind/pprint)

(kind/test-last [(fn [v] (= :species (:color (:mapping v))))])

;; All three pairs -- `:x -> :sepal-length`, `:y -> :sepal-width`,
;; `:color -> :species` -- end up in the one `:mapping` map. Future
;; layers on this pose will inherit the whole set.

;; ## Poses carry layers
;;
;; A **layer** is a layer type placed on a pose. The layer type is a
;; chart-type recipe made of a mark (the shape drawn), a stat (the
;; computation applied before drawing) and a **position** (how marks
;; of different groups share space, such as bars stacked on one
;; another or dodged side by side). The pose says what to plot (its mapping
;; picks the columns); the layer says how it is drawn (points, a
;; smooth, error bars). Several layers attached to one pose share
;; its mapping and coordinate system, so a scatter and its
;; regression line are drawn as one picture. This split -- mapping for
;; what, layer for how -- runs through the rest of the library.
;; Written as a literal map, `pj/pose` accepts the
;; nested-map shape directly:

(def multi-layer
  (pj/pose
   {:mapping {:x :sepal-length :y :sepal-width :color :species}
    :layers [{:layer-type :point}
             {:layer-type :smooth :stat :linear-model}]
    :data (rdatasets/datasets-iris)}))

multi-layer

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 3 (:lines s)))))])

;; Printed, the mapping and the layers are visibly separate:

(kind/pprint multi-layer)

(kind/test-last [(fn [v] (and (= 2 (count (:layers v)))
                              (= :species (:color (:mapping v)))))])

;; The threaded form builds the same pose step by step: `pj/pose`
;; sets the mapping, then each `pj/lay-*` appends a layer.

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width {:color :species})
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 150 (:points s))
                                (= 3 (:lines s)))))])

;; Printed, the threaded form produces the same shape as the
;; explicit-map form shown earlier -- `:mapping` at the top,
;; `:layers` alongside it.

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width {:color :species})
    pj/lay-point
    (pj/lay-smooth {:stat :linear-model})
    kind/pprint)

(kind/test-last [(fn [v] (and (= 2 (count (:layers v)))
                              (= :species (get-in v [:mapping :color]))))])

;; ## Layer order is paint order
;;
;; On a leaf pose, layers paint in the order they are added: the first
;; `lay-*` call renders first, and each later one on top of it. When
;; layers overlap, the order of the layers decides which marks stay
;; visible -- so add the layer you want on top last.
;;
;; Two points at one spot. The large one is added first and the small
;; one second, so the small dot reads on top of the large one:

(-> {:height [1] :weight [1]}
    (pj/lay-point :height :weight {:size 30 :color "#a6cee3"})
    (pj/lay-point :height :weight {:size 12 :color "#1f78b4"}))

(kind/test-last
 [(fn [fr]
    (= [30 12]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (mapv (comp :radius :style)))))])

;; The same rule lets a value label sit on a bar: add the label after
;; the bar so it paints on top, and use `:align-x :right` so the label
;; sits inside the bar's end rather than past it. (Bars and `pj/coord`
;; are covered later; anchoring is in
;; [Placing Marks](./plotje_book.placing_marks.html#anchoring-a-text-mark),
;; and the
;; [Cookbook](./plotje_book.cookbook.html#value-labels-inside-bars)
;; has a value-labels recipe.)

(-> {:species ["setosa" "versicolor" "virginica"]
     :pct     [33.3 33.3 33.3]}
    (pj/lay-bar :species :pct {:color "#a6cee3"})
    (pj/lay-text :species :pct {:text :pct :align-x :right})
    (pj/coord :flip))

(kind/test-last
 [(fn [fr]
    (= [:rect :text]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (mapv :mark))))])

;; Swapping the two calls swaps which layer paints on top -- paint
;; order follows the order layers were added, not the layer type. Ask
;; for the text first and the bars are drawn over the labels:

(-> {:species ["setosa" "versicolor" "virginica"]
     :pct     [33.3 33.3 33.3]}
    (pj/lay-text :species :pct {:text :pct :align-x :right})
    (pj/lay-bar :species :pct {:color "#a6cee3"})
    (pj/coord :flip))

(kind/test-last
 [(fn [fr]
    (= [:text :rect]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (mapv :mark))))])

;; ## Inference fills the gaps
;;
;; When you omit a choice, Plotje infers it from the data.
;; One numerical column becomes a histogram:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length))

(kind/test-last [(fn [v] (pos? (:polygons (pj/svg-summary v))))])

;; The printed pose shows an empty `:layers` -- the histogram
;; layer is chosen when the pose is drawn, and is not stored on the
;; pose:

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length)
    kind/pprint)

(kind/test-last [(fn [v] (empty? (:layers v)))])

;; A layer added to this pose takes the place of the histogram, since
;; Plotje chooses a layer only for a pose that has none. `pj/elaborate`
;; writes the chosen layer into the pose, as `pj/lay-histogram` writes
;; it, so a layer added after it is drawn beside the histogram ([Core
;; Concepts](./plotje_book.core_concepts.html#keeping-the-chosen-layers)
;; shows both):

(-> (rdatasets/datasets-iris)
    (pj/pose :sepal-length)
    pj/elaborate
    :layers)

(kind/test-last [(fn [layers]
                   (and (= [{:layer-type :histogram}] layers)
                        ;; the elaborated pose draws the same plot
                        (= (pj/plot (pj/pose (rdatasets/datasets-iris) :sepal-length))
                           (pj/plot (pj/elaborate (pj/pose (rdatasets/datasets-iris) :sepal-length))))))])

;; **The inferred value fills in only when you have not specified
;; one yourself.** An explicit choice is always kept; inference
;; supplies only what you leave out. (How explicit choices override
;; inherited ones -- including the special case of an explicit
;; `nil` -- comes up once scope is in play; see
;; [Core Concepts](./plotje_book.core_concepts.html#override) and
;; [Pose Rule S3](./plotje_book.pose_rules.html#rule-s3-nil-in-a-mapping-cancels-an-inherited-value).)
;;
;; Inference covers marks (the shape shown, like points or bars),
;; stats (the computation before rendering, like binning), color
;; types, and grouping. See
;; [Inference Rules](./plotje_book.inference_rules.html) for the
;; full set.

;; ## Composite poses
;;
;; The poses we have built so far are **leaf** poses -- each has its
;; own data, mapping, and layers, and draws one panel, which all of its
;; layers share whatever columns they name (a facet multiplies the
;; panel). A **composite** pose is a plain map
;; that holds sub-poses under `:poses` and an optional `:layout`
;; describing how to tile them. Each sub-pose is a **cell** of the
;; composite. The functions that take a leaf pose, such as
;; `pj/lay-point` and `pj/options`, take a composite pose too. Here is
;; a two-panel composite written as an explicit map:

(def two-panel
  (pj/pose
   {:layout {:direction :horizontal}
    :poses [{:mapping {:x :sepal-length :y :sepal-width :color :species}
             :layers [{:layer-type :point}]}
            {:mapping {:x :petal-length :y :petal-width :color :species}
             :layers [{:layer-type :point}]}]
    :data (rdatasets/datasets-iris)}))

two-panel

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 2 (:panels s))
                                (= 300 (:points s)))))])

;; Printed, its structure is visible at once:

(kind/pprint two-panel)

(kind/test-last [(fn [v] (and (= 2 (count (:poses v)))
                              (= :horizontal (get-in v [:layout :direction]))))])

;; The outer `:data` is inherited by every sub-pose. `pj/arrange`
;; is the convenient way to build this shape from a list of already-
;; built poses:

(pj/arrange
 [(-> (rdatasets/datasets-iris)
      (pj/pose :sepal-length :sepal-width {:color :species})
      pj/lay-point)
  (-> (rdatasets/datasets-iris)
      (pj/pose :petal-length :petal-width {:color :species})
      pj/lay-point)])

(kind/test-last [(fn [v] (= 2 (:panels (pj/svg-summary v))))])

;; Printed, `pj/arrange` always wraps its cells in a top-level
;; vertical layout whose entries are horizontal rows -- a single
;; row of two cells shows up here as a vertical-of-horizontal
;; composite. The sub-poses are leaf maps of the explicit-map form
;; above, except that each leaf carries its own `:data`, because each
;; pose was built with its data:

(-> (pj/arrange
     [(-> (rdatasets/datasets-iris)
          (pj/pose :sepal-length :sepal-width {:color :species})
          pj/lay-point)
      (-> (rdatasets/datasets-iris)
          (pj/pose :petal-length :petal-width {:color :species})
          pj/lay-point)])
    kind/pprint)

(kind/test-last [(fn [v] (and (= :vertical (get-in v [:layout :direction]))
                              (= 1 (count (:poses v)))
                              (= 2 (count (:poses (first (:poses v)))))
                              (= :horizontal (get-in v [:poses 0 :layout :direction]))
                              ;; the root has no :data; each leaf carries its own
                              (nil? (:data v))
                              (every? (comp some? :data) (:poses (first (:poses v))))))])

;; Composites nest the same
;; shape inside `:poses`. The
;; [Arranging Poses](./plotje_book.composition.html) chapter covers
;; the multi-pose patterns in depth.

;; ## What's Next
;;
;; - [**Core Concepts**](./plotje_book.core_concepts.html) -- data formats, marks, stats, color, grouping, coordinates
;; - [**Panels**](./plotje_book.panels.html) -- where panels come from, and which forms draw two things inside one panel or across panels
;; - [**Specifying Aesthetics**](./plotje_book.specifying_aesthetics.html) -- how to write what a mapping means, in full or in shorthand
