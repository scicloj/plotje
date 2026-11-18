(ns
 plotje-book.polar-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v2_l28
 (def
  wind
  {:direction ["N" "NE" "E" "SE" "S" "SW" "W" "NW"],
   :speed [12 8 15 10 7 13 9 11]}))


(def
 v4_l39
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/coord :polar)))


(deftest
 t5_l43
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      lengths
      ((rdatasets/datasets-iris) :sepal-length)]
     (and
      (= 1 (:panels s))
      (= 150 (:points s))
      (= [4.3 7.9] [(reduce min lengths) (reduce max lengths)])
      (let
       [[lo hi] (-> v pj/plan :panels first :x-domain)]
       (and (< lo 4.3 7.9 hi) (> (/ (- 7.9 4.3) (- hi lo)) 0.9))))))
   v4_l39)))


(def
 v7_l68
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :polar)))


(deftest
 t8_l72
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 3 (:polygons s))
      (= 0.0 (-> v pj/plan :panels first :y-domain first)))))
   v7_l68)))


(def v10_l88 (-> wind (pj/lay-bar :direction :speed) (pj/coord :polar)))


(deftest
 t11_l92
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (= 0.0 (-> v pj/plan :panels first :y-domain first)))))
   v10_l88)))


(def
 v13_l108
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :stack, :color :species})
  (pj/coord :polar)))


(deftest
 t14_l112
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (every? (set (:texts s)) ["Biscoe" "Dream" "Torgersen"]))))
   v13_l108)))


(def
 v16_l122
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length)
  (pj/coord :polar)))


(deftest
 t17_l126
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v16_l122)))


(def
 v19_l138
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/coord :polar)
  (pj/facet :species)
  (pj/options {:width 900, :height 340})))


(deftest
 t20_l144
 (is
  ((fn
    [v]
    (let
     [area
      (fn [fr] (-> fr pj/frames :panels first :frames :drawing-area))
      [_ _ w h]
      (area
       (->
        (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width {:color :species})
        (pj/coord :polar)
        (pj/facet :species)))
      [_ _ wide-w _]
      (area v)]
     (and
      (= 3 (:panels (pj/svg-summary v)))
      (= 150 (:points (pj/svg-summary v)))
      (< w h)
      (> wide-w w))))
   v19_l138)))


(def
 v22_l170
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/coord :polar)
  (pj/options
   {:title "Iris in Polar Space",
    :x-label "Sepal length (angle)",
    :y-label "Sepal width (radius)"})))


(deftest
 t23_l177
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (every?
       (set (:texts s))
       ["Iris in Polar Space"
        "Sepal length (angle)"
        "Sepal width (radius)"]))))
   v22_l170)))
