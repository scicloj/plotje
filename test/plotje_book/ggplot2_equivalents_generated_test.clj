(ns
 plotje-book.ggplot2-equivalents-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [tablecloth.api :as tc]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v3_l48
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model, :confidence-band true})))


(deftest
 t4_l53
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (= 1 (:lines s))
      (= 1 (:polygons s))
      (zero?
       (:polygons
        (pj/svg-summary
         (->
          (rdatasets/datasets-iris)
          (pj/pose :sepal-length :sepal-width)
          pj/lay-point
          (pj/lay-smooth {:stat :linear-model})))))
      (every?
       (set
        (:texts
         (pj/svg-summary
          (->
           (rdatasets/datasets-iris)
           (pj/pose :sepal-length :sepal-width)
           pj/lay-point
           (pj/lay-point :petal-length :petal-width)))))
       ["sepal length, petal length"
        "sepal width, petal width"
        "sepal length / sepal width"
        "petal length / petal width"])
      (let
       [series
        (pj/svg-summary
         (pj/lay-line
          {:year [2020 2021 2022], :north [3 5 4], :south [4 2 6]}
          :year
          [:north :south]))]
       (and
        (= 2 (:lines series))
        (every? (set (:texts series)) ["north" "south"])))
      (=
       (pj/pose (rdatasets/datasets-iris) :sepal-length :sepal-width)
       (pj/pose
        (rdatasets/datasets-iris)
        {:x :sepal-length, :y :sepal-width})))))
   v3_l48)))


(def
 v6_l97
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/lay-smooth
   {:stat :linear-model,
    :data
    (tc/select-rows
     (rdatasets/datasets-iris)
     (fn* [p1__113481#] (= "setosa" (:species p1__113481#))))})
  (pj/facet :species)))


(deftest
 t7_l105
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (= 150 (:points s)) (= 3 (:lines s)))))
   v6_l97)))


(def
 v9_l144
 (-> (rdatasets/ggplot2-mpg) (pj/lay-bar :class {:color :drv})))


(def
 v10_l147
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-bar :class {:color :drv, :position :stack})))


(deftest
 t11_l150
 (is
  ((fn
    [v]
    (and
     (= :stack (-> v pj/plan :panels first :layers first :position))
     (=
      :dodge
      (->
       (rdatasets/ggplot2-mpg)
       (pj/lay-bar :class {:color :drv})
       pj/plan
       :panels
       first
       :layers
       first
       :position))
     (let
      [mpg
       (rdatasets/ggplot2-mpg)
       iris
       (rdatasets/datasets-iris)
       summary
       (fn*
        [p1__113482#]
        (select-keys
         (pj/svg-summary p1__113482#)
         [:points :lines :polygons]))]
      (and
       (some
        #{"setosa"}
        (:texts
         (pj/svg-summary
          (->
           iris
           (pj/pose :sepal-length :sepal-width {:color :species})
           pj/lay-point))))
       (some
        #{"setosa"}
        (:texts
         (pj/svg-summary
          (->
           iris
           (pj/pose :sepal-length :sepal-width)
           (pj/lay-point {:color :species})))))
       (not
        (some
         #{"setosa"}
         (:texts
          (pj/svg-summary
           (pj/lay-point
            iris
            :sepal-length
            :sepal-width
            {:color "red"})))))
       (=
        {:points 4, :lines 1, :polygons 0}
        (summary
         (->
          {:year [2020 2021 2022 2023], :sales [3 5 4 6]}
          (pj/pose :year :sales)
          pj/lay-line
          pj/lay-point)))
       (=
        3
        (:polygons
         (pj/svg-summary
          (pj/lay-bar
           {:product ["a" "b" "c"], :revenue [3 5 4]}
           :product
           :revenue))))
       (pos?
        (:polygons
         (pj/svg-summary (pj/lay-histogram iris :sepal-length))))
       (pos?
        (:polygons (pj/svg-summary (pj/lay-boxplot mpg :drv :hwy))))
       (pos?
        (:polygons (pj/svg-summary (pj/lay-violin mpg :drv :hwy))))
       (=
        {:points 3, :lines 9, :polygons 0}
        (summary
         (->
          {:condition ["A" "B" "C"],
           :mean [10.0 15.0 12.0],
           :lo [8.0 12.0 9.5],
           :hi [12.0 18.0 14.5]}
          (pj/lay-point :condition :mean)
          (pj/lay-errorbar {:y-min :lo, :y-max :hi}))))
       (=
        {:points 3, :lines 3, :polygons 0}
        (summary (pj/lay-summary iris :species :sepal-length)))
       (=
        1
        (:lines
         (pj/svg-summary
          (->
           iris
           (pj/lay-point :sepal-length :sepal-width)
           (pj/lay-rule-h {:y-intercept 3})))))
       (every?
        (set
         (:texts
          (pj/svg-summary
           (pj/lay-text
            {:a [1 2 3], :b [3 1 2], :name ["p" "q" "r"]}
            :a
            :b
            {:text :name}))))
        ["p" "q" "r"])
       (pos?
        (:tiles
         (pj/svg-summary
          (pj/lay-tile
           {:a ["x" "x" "y" "y"], :b ["u" "v" "u" "v"], :z [1 2 3 4]}
           :a
           :b
           {:fill :z}))))
       (=
        3
        (:polygons
         (pj/svg-summary
          (pj/lay-ridgeline iris :species :sepal-length))))))))
   v10_l147)))


(def
 v13_l214
 (->
  {:population [1000 5000 50000 200000 1000000 5000000],
   :area [2 8 30 120 500 2100]}
  (pj/lay-point :population :area)
  (pj/scale :x :log)
  (pj/scale :y {:domain [2500 0]})))


(deftest
 t14_l220
 (is
  ((fn
    [v]
    (let
     [panel (-> v pj/plan :panels first)]
     (and
      (= 6 (:points (pj/svg-summary v)))
      (= :log (-> panel :x-scale :type))
      (= [2500.0 0.0] (mapv double (:y-domain panel))))))
   v13_l214)))


(def
 v16_l235
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :y {:include 0})))


(deftest
 t17_l239
 (is
  ((fn
    [v]
    (and
     (= 0.0 (-> v pj/plan :panels first :y-domain first))
     (=
      #{"rgb(231,76,60)" "rgb(52,152,219)" "rgb(46,204,113)"}
      (disj
       (:colors
        (pj/svg-summary
         (->
          (rdatasets/datasets-iris)
          (pj/lay-point :sepal-length :sepal-width {:color :species})
          (pj/scale
           :color
           {:values ["#E74C3C" "#3498DB" "#2ECC71"]}))))
       "none"))))
   v16_l235)))


(def
 v19_l273
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :y {:domain [3 3.5]})))


(deftest
 t20_l277
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (= 1 (:clips s))
      (=
       [3.0 3.5]
       (mapv double (-> v pj/plan :panels first :y-domain)))
      (=
       74
       (tc/row-count
        (tc/select-rows
         (rdatasets/datasets-iris)
         (fn* [p1__113483#] (<= 3 (:sepal-width p1__113483#) 3.5)))))
      (= 150 (:points (pj/svg-summary (pj/coord v :flip))))
      (= 150 (:points (pj/svg-summary (pj/coord v :fixed)))))))
   v19_l273)))


(def
 v22_l315
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/facet {:col :drv, :row :cyl})
  (pj/scale :row {:domain [4 5 6 8]})))


(deftest
 t23_l320
 (is
  ((fn
    [v]
    (let
     [mpg (rdatasets/ggplot2-mpg)]
     (and
      (=
       (* (count (distinct (mpg :drv))) (count (distinct (mpg :cyl))))
       (:panels (pj/svg-summary v)))
      (= [4 6 8 5] (vec (distinct (mpg :cyl))))
      (= ["4" "5" "6" "8"] (take-last 4 (:texts (pj/svg-summary v))))
      (=
       2
       (:panels
        (pj/svg-summary
         (->
          mpg
          (pj/pose :displ)
          (pj/facet {:y [:hwy :cty]})
          pj/lay-point))))
      (=
       2
       (:panels
        (pj/svg-summary
         (pj/arrange
          [(pj/lay-point mpg :displ :hwy)
           (pj/lay-point mpg :displ :cty)]))))
      (=
       4
       (:panels
        (pj/svg-summary
         (pj/matrix
          (rdatasets/datasets-iris)
          [:sepal-length :petal-length])))))))
   v22_l315)))


(def
 v25_l359
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:title "Iris Sepal Measurements",
    :x-label "Length (cm)",
    :y-label "Width (cm)",
    :color-label "Species"})))


(deftest
 t26_l366
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every?
      texts
      ["Iris Sepal Measurements"
       "Length (cm)"
       "Width (cm)"
       "Species"])))
   v25_l359)))


(def
 v28_l386
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/scale :x :sqrt)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t29_l394
 (is
  ((fn
    [m]
    (and
     (re-find #"Supported for :x: \[:categorical :linear :log\]" m)
     (=
      1
      (:dashed-lines
       (pj/svg-summary
        (pj/lay-line
         {:quarter [1 2 3 4], :revenue [3 5 4 6]}
         :quarter
         :revenue
         {:stroke-dash [5 5]}))))))
   v28_l386)))
