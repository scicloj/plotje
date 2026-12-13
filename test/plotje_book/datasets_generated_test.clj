(ns
 plotje-book.datasets-generated-test
 (:require
  [tablecloth.api :as tc]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [clojure.string :as str]
  [clojure.test :refer [deftest is]]))


(def
 v3_l50
 (->
  [{:month "Jan", :temperature 5}
   {:month "Feb", :temperature 7}
   {:month "Mar", :temperature 12}
   {:month "Apr", :temperature 16}]
  (pj/lay-line :month :temperature)
  pj/lay-point))


(deftest
 t4_l57
 (is ((fn [v] (= 4 (:points (pj/svg-summary v)))) v3_l50)))


(def
 v6_l78
 (tc/dataset {:height [1 2 3 4 5], :weight [10 20 15 30 25]}))


(deftest t7_l81 (is ((fn [ds] (= 5 (tc/row-count ds))) v6_l78)))


(def
 v9_l85
 (tc/dataset
  [{:name "Alice", :score 92}
   {:name "Bob", :score 85}
   {:name "Carol", :score 97}]))


(deftest t10_l89 (is ((fn [ds] (= 3 (tc/row-count ds))) v9_l85)))


(def
 v12_l93
 (tc/dataset
  [["Alice" 92] ["Bob" 85] ["Carol" 97]]
  {:column-names [:name :score]}))


(deftest t13_l98 (is ((fn [ds] (= 3 (tc/row-count ds))) v12_l93)))


(def
 v15_l102
 (tc/dataset
  "https://vincentarelbundock.github.io/Rdatasets/csv/datasets/iris.csv"
  {:key-fn keyword}))


(deftest t16_l105 (is ((fn [ds] (= 150 (tc/row-count ds))) v15_l102)))


(def
 v18_l121
 (->
  {:sepal-length [5.1 4.9 4.7 5.0], :sepal_width [3.5 3.0 3.2 3.6]}
  (pj/lay-point :sepal-length :sepal_width)))


(deftest
 t19_l125
 (is
  ((fn
    [v]
    (=
     ["sepal length" "sepal width"]
     ((juxt :x-label :y-label) (pj/plan v))))
   v18_l121)))


(def
 v21_l132
 (->
  {"sepal_length" [5.1 4.9 4.7 5.0],
   "Cost-Benefit Ratio" [3.5 3.0 3.2 3.6]}
  (pj/lay-point "sepal_length" "Cost-Benefit Ratio")))


(deftest
 t22_l136
 (is
  ((fn
    [v]
    (=
     ["sepal_length" "Cost-Benefit Ratio"]
     ((juxt :x-label :y-label) (pj/plan v))))
   v21_l132)))


(def v24_l145 (tc/dataset [[1 2] [3 4] [5 7]]))


(deftest
 t25_l147
 (is ((fn [ds] (= [0 1] (tc/column-names ds))) v24_l145)))


(def v27_l152 (-> (tc/dataset [[1 2] [3 4] [5 7]]) pj/pose))


(deftest
 t28_l155
 (is
  ((fn [v] (= ["0" "1"] ((juxt :x-label :y-label) (pj/plan v))))
   v27_l152)))


(def v30_l162 (-> (tc/dataset [[1 2] [3 4] [5 7]]) (pj/lay-point 0 1)))


(deftest
 t31_l165
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v30_l162)))


(def
 v33_l173
 (->
  (tc/dataset [[1 2] [3 4] [5 7]])
  (tc/rename-columns [:height :weight])
  (pj/lay-point :height :weight)))


(deftest
 t34_l177
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v33_l173)))


(def v36_l198 (rdatasets/datasets-iris))


(deftest
 t37_l200
 (is
  ((fn [ds] (and (tc/dataset? ds) (= 150 (tc/row-count ds))))
   v36_l198)))


(def
 v39_l208
 (->
  {:var
   [#'rdatasets/datasets-iris
    #'rdatasets/reshape2-tips
    #'rdatasets/ggplot2-mpg
    #'rdatasets/ggplot2-diamonds
    #'rdatasets/gapminder-gapminder
    #'rdatasets/datasets-mtcars]}
  tc/dataset
  (tc/map-columns
   :function
   :var
   (fn* [p1__82000#] (-> p1__82000# meta :name)))
  (tc/map-columns :dataset :var (fn* [p1__82001#] (p1__82001#)))
  (tc/map-columns :rows :dataset tc/row-count)
  (tc/map-columns
   :description
   :var
   (fn*
    [p1__82002#]
    (->
     p1__82002#
     meta
     :doc-link
     slurp
     str/split-lines
     first
     (str/replace "<!DOCTYPE html><html><head><title>R: " "")
     (str/replace "</title>" ""))))
  (tc/select-columns [:function :rows :description])))


(def v41_l242 (tc/head (rdatasets/datasets-iris) 3))


(deftest t42_l244 (is ((fn [ds] (= 3 (tc/row-count ds))) v41_l242)))


(def
 v44_l248
 (->
  (rdatasets/datasets-iris)
  (tc/select-rows
   (fn* [p1__82003#] (= "setosa" (:species p1__82003#))))))


(deftest t45_l251 (is ((fn [ds] (= 50 (tc/row-count ds))) v44_l248)))


(def
 v47_l255
 (->
  (rdatasets/datasets-iris)
  (tc/group-by [:species])
  (tc/aggregate
   {:mean-sl
    (fn [ds] (/ (reduce + (ds :sepal-length)) (tc/row-count ds)))})))


(deftest t48_l260 (is ((fn [ds] (= 3 (tc/row-count ds))) v47_l255)))


(def
 v50_l264
 (->
  (rdatasets/datasets-mtcars)
  (tc/order-by [:mpg] :desc)
  (tc/head 3)))


(deftest t51_l268 (is ((fn [ds] (= 3 (tc/row-count ds))) v50_l264)))


(def v53_l272 (tc/column-names (rdatasets/datasets-iris)))


(deftest t54_l274 (is ((fn [cols] (= 6 (count cols))) v53_l272)))


(def v56_l278 (tc/row-count (rdatasets/ggplot2-diamonds)))


(deftest t57_l280 (is ((fn [n] (= 53940 n)) v56_l278)))


(def
 v59_l290
 (-> {:height [1 2 3], :weight [4 5 6]} (pj/lay-point :height :weight)))


(deftest
 t60_l293
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v59_l290)))


(def
 v62_l297
 (->
  (tc/dataset {:height [1 2 3], :weight [4 5 6]})
  (pj/lay-point :height :weight)))


(deftest
 t63_l300
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v62_l297)))


(def
 v65_l312
 (def
  temps-wide
  (tc/dataset
   {:month ["Jan" "Feb" "Mar"],
    :tokyo [3 5 9],
    :paris [4 6 11],
    :nairobi [22 23 24]})))


(def v66_l319 temps-wide)


(deftest
 t67_l321
 (is ((fn [ds] (= 4 (count (tc/column-names ds)))) v66_l319)))


(def
 v69_l327
 (def
  temps-long
  (tc/pivot->longer
   temps-wide
   [:tokyo :paris :nairobi]
   {:target-columns :city, :value-column-name :temperature})))


(def v70_l332 temps-long)


(deftest
 t71_l334
 (is
  ((fn
    [ds]
    (and (= 3 (count (tc/column-names ds))) (= 9 (tc/row-count ds))))
   v70_l332)))


(def
 v73_l339
 (-> temps-long (pj/lay-line :month :temperature {:color :city})))


(deftest
 t74_l343
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:lines s)))))
   v73_l339)))


(def
 v76_l352
 (-> temps-wide (pj/lay-line :month [:tokyo :paris :nairobi])))


(deftest
 t77_l355
 (is
  ((fn
    [v]
    (and
     (=
      {:panels 1, :lines 3}
      (select-keys (pj/svg-summary v) [:panels :lines]))
     (=
      ["tokyo" "paris" "nairobi"]
      (->> v pj/plan :legend :entries (mapv :label)))))
   v76_l352)))
