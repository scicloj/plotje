(def
 v1_l9
 (str
  "```clojure\norg.scicloj/plotje {:mvn/version \""
  (:version (read-string (slurp "version.edn")))
  "\"}\n```"))


(ns
 plotje-book.quickstart-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v5_l40
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)))


(deftest
 t6_l43
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v5_l40)))


(def
 v8_l57
 (->
  {:height [1 2 3 4 5], :weight [2 4 3 5 4]}
  (pj/lay-point :height :weight)))


(deftest
 t9_l60
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v8_l57)))


(def
 v11_l66
 (-> {:weight [1 2 3 4 5], :height [2 4 3 5 4]} pj/lay-point))


(deftest
 t12_l69
 (is
  ((fn
    [v]
    (and
     (= 5 (:points (pj/svg-summary v)))
     (= "weight" (:x-label (pj/plan v)))))
   v11_l66)))


(def
 v14_l83
 (->
  {"height" [1 2 3 4 5], "weight" [2 4 3 5 4]}
  (pj/lay-point "height" "weight")))


(deftest
 t15_l86
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v14_l83)))


(def
 v17_l92
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})))


(deftest
 t18_l95
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (some #{"setosa"} (:texts s))
      (some #{"sepal length"} (:texts s)))))
   v17_l92)))


(def
 v20_l106
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t21_l109
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)) (zero? (:points s)))))
   v20_l106)))


(def v23_l116 (-> (rdatasets/datasets-iris) (pj/lay-bar :species)))


(deftest
 t24_l119
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v23_l116)))


(def
 v26_l125
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t27_l129
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v26_l125)))


(def
 v29_l134
 (->
  {:day [1 2 3 4 5 6 7 8], :visits [3 5 4 7 6 8 7 9]}
  (pj/lay-line :day :visits)))


(deftest
 t30_l138
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:lines s)) (zero? (:points s)))))
   v29_l134)))


(def
 v32_l144
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t33_l147
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:lines s)))))
   v32_l144)))


(def
 v35_l160
 (-> (rdatasets/datasets-iris) (pj/pose :sepal-length :sepal-width)))


(deftest
 t36_l163
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v35_l160)))


(def v38_l167 (-> (rdatasets/datasets-iris) (pj/pose :species)))


(deftest
 t39_l170
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v38_l167)))


(def v41_l174 (-> (rdatasets/datasets-iris) (pj/pose :sepal-length)))


(deftest
 t42_l177
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v41_l174)))


(def
 v44_l189
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t45_l194
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v44_l189)))


(def
 v47_l202
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :petal-length :petal-width {:color :species})
  (pj/options
   {:title "Iris Petals",
    :x-label "Petal Length (cm)",
    :y-label "Petal Width (cm)"})))


(deftest
 t48_l208
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (some #{"Iris Petals"} (:texts s))
      (some #{"Petal Length (cm)"} (:texts s)))))
   v47_l202)))


(def
 v50_l218
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/facet :species)))


(deftest
 t51_l222
 (is ((fn [v] (= 3 (:panels (pj/svg-summary v)))) v50_l218)))


(def
 v53_l229
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-width]})))


(deftest
 t54_l234
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 300 (:points s)))))
   v53_l229)))


(def
 v56_l245
 (pj/arrange
  [(pj/lay-point
    (rdatasets/datasets-iris)
    :sepal-length
    :sepal-width
    {:color :species})
   (pj/lay-histogram
    (rdatasets/datasets-iris)
    :sepal-length
    {:color :species})]
  {:cols 2}))


(deftest
 t57_l249
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v56_l245)))


(def
 v59_l262
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  pj/plot))


(deftest
 t60_l266
 (is
  ((fn
    [v]
    (and
     (vector? v)
     (= :svg (first v))
     (= :kind/hiccup2 (:kindly/kind (meta v)))))
   v59_l262)))


(def
 v62_l278
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  pj/plot
  kind/pprint))


(deftest
 t63_l283
 (is ((fn [v] (and (vector? v) (= :svg (first v)))) v62_l278)))


(def
 v65_l290
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/save "/tmp/iris-scatter.svg")))


(deftest
 t66_l294
 (is ((fn [p] (and (instance? java.io.File p) (.exists p))) v65_l290)))
