(ns
 plotje-book.options-and-scopes-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v3_l44
 (defn
  strip-data
  [pose]
  (cond->
   (dissoc pose :data)
   (:layers pose)
   (update
    :layers
    (partial mapv (fn* [p1__131343#] (dissoc p1__131343# :data))))
   (:poses pose)
   (update :poses (partial mapv strip-data)))))


(def
 v4_l49
 (defn
  pose-summary
  "Print pose structure without :data (for readability)."
  [pose]
  (kind/pprint (strip-data pose))))


(def
 v6_l86
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :loess, :bandwidth 0.5})
  pose-summary))


(deftest
 t7_l91
 (is
  ((fn
    [m]
    (and
     (= :loess (get-in m [:layers 0 :stat]))
     (= {:bandwidth 0.5} (get-in m [:layers 0 :mapping]))
     (let
      [layer
       (->
        (rdatasets/datasets-iris)
        (pj/pose :sepal-length :sepal-width)
        (pj/lay-point {:data (rdatasets/datasets-iris)})
        :layers
        first)]
      (and
       (contains? layer :data)
       (not (contains? (:mapping layer) :data))))))
   v6_l86)))


(def
 v9_l107
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})))


(deftest
 t10_l111
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v9_l107)))


(def
 v12_l115
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})
  pose-summary))


(deftest
 t13_l120
 (is
  ((fn [m] (= :species (get-in m [:layers 0 :mapping :color])))
   v12_l115)))


(def
 v15_l207
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:title "Iris"})
  (pj/coord :flip)))


(deftest
 t16_l213
 (is ((fn [v] (some #{"Iris"} (:texts (pj/svg-summary v)))) v15_l207)))


(def
 v18_l217
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:title "Iris"})
  (pj/coord :flip)
  pose-summary))


(deftest
 t19_l224
 (is
  ((fn
    [m]
    (and
     (= "Iris" (get-in m [:opts :title]))
     (= :flip (get-in m [:opts :coord]))
     (let
      [cell
       (->
        (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width))
       sub-plans
       (fn [pose] (mapv :plan (:sub-plots (pj/plan pose))))
       reports-error?
       (fn
        [aesthetic scale-type]
        (try
         (pj/scale cell aesthetic scale-type)
         false
         (catch Exception _ true)))]
      (and
       (=
        [["XX" nil 450] ["own" nil 450]]
        (mapv
         (juxt :x-label :title (comp long :width))
         (sub-plans
          (->
           [cell (pj/options cell {:x-label "own"})]
           pj/arrange
           (pj/options {:x-label "XX", :title "T", :width 900})))))
       (not-any?
        (fn* [p1__131344#] (reports-error? p1__131344# :log))
        [:x :y :size :alpha :fill :color])
       (every?
        (fn* [p1__131345#] (reports-error? p1__131345# :categorical))
        [:size :alpha :fill :color])
       (not (reports-error? :shape :categorical))
       (every?
        (fn* [p1__131346#] (reports-error? :shape p1__131346#))
        [:linear :log])
       (every?
        (fn* [p1__131347#] (reports-error? :group p1__131347#))
        [:linear :log :categorical])))))
   v18_l217)))


(def v21_l321 (select-keys (pj/config) [:width :height :margin]))


(deftest
 t22_l323
 (is
  ((fn
    [m]
    (and
     (number? (:width m))
     (number? (:height m))
     (number? (:margin m))
     (let
      [wide
       (->
        (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width)
        (pj/options {:width 503}))]
      (pj/with-config
       {:width 502}
       (and
        (= 503 (:width (pj/plan wide)))
        (= 502 (:width (pj/config))))))))
   v21_l321)))


(def
 v24_l342
 (def
  demo
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length :sepal-width)
   (pj/lay-point {:color :species})
   (pj/options {:title "Iris measurements"})
   (pj/coord :flip))))


(def v26_l353 demo)


(deftest
 t27_l355
 (is
  ((fn [v] (some #{"Iris measurements"} (:texts (pj/svg-summary v))))
   v26_l353)))


(def v29_l359 (pose-summary demo))


(deftest
 t30_l361
 (is
  ((fn
    [m]
    (and
     (= :species (get-in m [:layers 0 :mapping :color]))
     (= "Iris measurements" (get-in m [:opts :title]))
     (= :flip (get-in m [:opts :coord]))))
   v29_l359)))
