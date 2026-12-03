;; # Polar Coordinates

;; For [polar coordinates](https://en.wikipedia.org/wiki/Polar_coordinate_system),
;; `(pj/coord :polar)` maps x to angle and y to radius. Bars become
;; arc-interpolated wedges (rose charts), and scatter points wrap onto
;; a polar plane. The x domain is wrapped once round the circle,
;; clockwise from 12 o'clock, so the two ends of the domain meet at the
;; top. Supported marks today are `:point`, `:bar`, `:rect`,
;; `:text`, and `:rug`; other marks report an error. The `:x` title
;; below the panel names the column drawn as the angle, and its tick
;; labels stand around the circle, one at each spoke of the grid. The
;; `:y` title beside the panel names the column drawn as the radius,
;; and its tick labels stand at the left edge, each level with the top
;; of its circle of the grid. Legends render
;; as they would on Cartesian coordinates -- a `:color` mapping produces a
;; normal legend that can be repositioned via `:legend-position` (see
;; [Customization](./plotje_book.customization.html#legend-position)).

(ns plotje-book.polar
  (:require
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]))

(def wind {:direction ["N" "NE" "E" "SE" "S" "SW" "W" "NW"]
           :speed [12 8 15 10 7 13 9 11]})

;; ## Polar Scatter
;;
;; The same scatter plot, wrapped onto a polar plane. x maps to angle
;; (clockwise from 12 o'clock), y maps to radius (center = low end of
;; the y axis, edge = high end). Iris's `:sepal-length`, 4.3 to 7.9, is wrapped
;; round the whole circle, so the three species, which differ in sepal
;; length, sit in different directions from the center.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/coord :polar))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)
                               lengths ((rdatasets/datasets-iris) :sepal-length)]
                           (and (= 1 (:panels s))
                                (= 150 (:points s))
                                (= [4.3 7.9]
                                   [(reduce min lengths) (reduce max lengths)])
                                ;; The angle spans the x domain, which holds
                                ;; the data with the usual padding, so the
                                ;; points reach most of the way round.
                                (let [[lo hi] (-> v
                                                  pj/plan
                                                  :panels
                                                  first
                                                  :x-domain)]
                                  (and (< lo 4.3 7.9 hi)
                                       (> (/ (- 7.9 4.3) (- hi lo)) 0.9))))))])

;; ## Rose Chart (Coxcomb Diagram)
;;
;; A bar chart in polar coordinates produces a
;; [rose chart](https://en.wikipedia.org/wiki/Coxcomb_diagram). The
;; radius axis starts at zero, so a wedge's length from the center is in
;; proportion to its count, and its area grows with the square of the
;; count. Bars are arc-interpolated for smooth curved edges.

(-> (rdatasets/datasets-iris)
    (pj/lay-bar :species)
    (pj/coord :polar))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 3 (:polygons s))
                                (= 0.0 (-> v
                                           pj/plan
                                           :panels
                                           first
                                           :y-domain
                                           first)))))])

;; ## Wind Rose
;;
;; A bar chart with a y column (value bars) in polar makes a wind
;; rose -- each direction gets a wedge whose length is in proportion to
;; the wind speed.

(-> wind
    (pj/lay-bar :direction :speed)
    (pj/coord :polar))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (= 8 (:polygons s))
                                (= 0.0 (-> v
                                           pj/plan
                                           :panels
                                           first
                                           :y-domain
                                           first)))))])

;; ## Polar Stacked Bar
;;
;; Stacked bars in polar show how the count in each wedge divides among
;; the species. The islands are named around the circle, and the legend
;; names the species each color stands for.

(-> (rdatasets/palmerpenguins-penguins)
    (pj/lay-bar :island {:position :stack :color :species})
    (pj/coord :polar))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (pos? (:polygons s))
                                (every? (set (:texts s)) ["Biscoe" "Dream" "Torgersen"]))))])

;; ## Polar Histogram
;;
;; A histogram in polar wraps bins around the circle. Useful for
;; circular distributions, such as time of day or compass bearing.

(-> (rdatasets/datasets-iris)
    (pj/lay-histogram :sepal-length)
    (pj/coord :polar))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (pos? (:polygons s)))))])

;; ## Facets on Polar Coordinates
;;
;; `pj/facet` splits a polar plot into panels as it does a Cartesian
;; one, and each panel draws its own circle. The circle fits the shorter
;; side of its panel's drawing area, so three panels side by side on the
;; default canvas are tall and narrow and draw small circles. A wider,
;; shorter canvas gives each circle more room:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/coord :polar)
    (pj/facet :species)
    (pj/options {:width 900 :height 340}))

(kind/test-last
 [(fn [v]
    (let [area (fn [fr] (-> fr
                            pj/frames
                            :panels
                            first
                            :frames
                            :drawing-area))
          [_ _ w h] (area (-> (rdatasets/datasets-iris)
                              (pj/lay-point :sepal-length :sepal-width {:color :species})
                              (pj/coord :polar)
                              (pj/facet :species)))
          [_ _ wide-w _] (area v)]
      (and (= 3 (:panels (pj/svg-summary v)))
           (= 150 (:points (pj/svg-summary v)))
           ;; On the default canvas each drawing area is taller than wide.
           (< w h)
           ;; The wider canvas widens each drawing area.
           (> wide-w w))))])

;; ## Explicit Labels with Polar
;;
;; The axis titles name the angle's column and the radius's column, as
;; on Cartesian coordinates. `pj/options` replaces them, and sets a
;; title, as it does on Cartesian coordinates:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/coord :polar)
    (pj/options {:title "Iris in Polar Space"
                 :x-label "Sepal length (angle)"
                 :y-label "Sepal width (radius)"}))

(kind/test-last [(fn [v] (let [s (pj/svg-summary v)]
                           (and (= 1 (:panels s))
                                (every? (set (:texts s))
                                        ["Iris in Polar Space"
                                         "Sepal length (angle)"
                                         "Sepal width (radius)"]))))])

;; ## See Also
;;
;; - [**Core Concepts**](./plotje_book.core_concepts.html) -- coordinate systems and scale types

;; ## What's Next
;;
;; - [**Interactivity**](./plotje_book.interactivity.html) -- tooltips and brush selection
;; - [**Cookbook**](./plotje_book.cookbook.html) -- recipes for common multi-layer plots
;; - [**Customization**](./plotje_book.customization.html) -- colors, themes, and mark styling
