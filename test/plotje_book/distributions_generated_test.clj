(ns
 plotje-book.distributions-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v3_l19
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t4_l22
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v3_l19)))


(def
 v6_l33
 (-> (rdatasets/datasets-iris) (pj/lay-histogram {:y :sepal-length})))


(deftest
 t7_l36
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot
      (->
       (rdatasets/datasets-iris)
       (pj/lay-histogram {:x :sepal-length})
       (pj/coord :flip)))))
   v6_l33)))


(def
 v9_l46
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:color :species})))


(deftest
 t10_l49
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v9_l46)))


(def
 v12_l58
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :petal-width)))


(deftest
 t13_l61
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v12_l58)))


(def
 v15_l68
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-histogram :total-bill)
  (pj/options
   {:title "Distribution of Total Bill", :x-label "Amount ($)"})))


(deftest
 t16_l73
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (some
       (fn* [p1__11199#] (= "Distribution of Total Bill" p1__11199#))
       (:texts s)))))
   v15_l68)))


(def
 v18_l85
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:normalize :density, :alpha 0.5})
  pj/lay-density))


(deftest
 t19_l89
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      domain
      (fn*
       [p1__11200#]
       (-> p1__11200# pj/plan :panels first :x-domain))]
     (and
      (= 1 (:panels s))
      (= 10 (:polygons s))
      (= [4.12 8.08] (domain v))
      (=
       (domain v)
       (domain
        (->
         (rdatasets/datasets-iris)
         (pj/lay-histogram
          :sepal-length
          {:normalize :density, :alpha 0.5})))))))
   v18_l85)))


(def
 v21_l117
 (->
  {:x (mapcat (fn [i] (repeat (long (Math/pow 2 i)) i)) (range 10))}
  (pj/lay-histogram {:bins 10})
  (pj/scale :y :log)
  (pj/options {:title "Log Y on Histogram"})))


(deftest
 t22_l122
 (is
  ((fn
    [v]
    (let
     [panel (-> v pj/plan :panels first) [lo hi] (:y-domain panel)]
     (and
      (= :log (:type (:y-scale panel)))
      (pos? lo)
      (< lo 1.0)
      (< 500.0 hi 2000.0))))
   v21_l117)))


(def
 v24_l139
 (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length)))


(deftest
 t25_l142
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      curve-xs
      (mapcat :xs (-> v pj/plan :panels first :layers first :groups))]
     (and
      (= 1 (:panels s))
      (= 1 (:polygons s))
      (= [4.12 8.08] (-> v pj/plan :panels first :x-domain))
      (= [4.3 7.9] [(apply min curve-xs) (apply max curve-xs)]))))
   v24_l139)))


(def
 v27_l164
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species})))


(deftest
 t28_l167
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      per-group
      (mapv
       (fn [g] [(apply min (:xs g)) (apply max (:xs g))])
       (-> v pj/plan :panels first :layers first :groups))]
     (and
      (= 1 (:panels s))
      (= 3 (:polygons s))
      (= [4.12 8.08] (-> v pj/plan :panels first :x-domain))
      (= [[4.3 7.9] [4.3 7.9] [4.3 7.9]] per-group)
      (let
       [ends
        (mapv
         (fn
          [g]
          (let
           [ys (:ys g) peak (reduce max ys)]
           [(:label g)
            (> (first ys) (* 0.1 peak))
            (> (last ys) (* 0.1 peak))]))
         (-> v pj/plan :panels first :layers first :groups))]
       (=
        [["setosa" true false]
         ["versicolor" false false]
         ["virginica" false true]]
        ends)))))
   v27_l164)))


(def
 v30_l215
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species, :trim true})))


(deftest
 t31_l218
 (is
  ((fn
    [v]
    (let
     [per-group
      (mapv
       (fn [g] [(apply min (:xs g)) (apply max (:xs g))])
       (-> v pj/plan :panels first :layers first :groups))]
     (and
      (= [[4.3 5.8] [4.9 7.0] [4.9 7.9]] per-group)
      (= [4.12 8.08] (-> v pj/plan :panels first :x-domain)))))
   v30_l215)))


(def
 v33_l242
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:bandwidth 0.1})))


(deftest
 t34_l245
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      peak
      (fn
       [pose]
       (apply
        max
        (:ys
         (first
          (-> pose pj/plan :panels first :layers first :groups)))))]
     (and
      (= 1 (:panels s))
      (= 1 (:polygons s))
      (>
       (peak v)
       (peak
        (->
         (rdatasets/datasets-iris)
         (pj/lay-density :sepal-length)))))))
   v33_l242)))


(def
 v36_l268
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density
   :sepal-length
   {:color "lightblue", :stroke "black", :stroke-width 2})))


(deftest
 t38_l274
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 1 (:polygons s))
      (= 1 (:lines s))
      (contains? (:colors s) "rgb(173,216,230)")
      (contains? (:colors s) "rgb(0,0,0)"))))
   v36_l268)))


(def
 v40_l295
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length)
  pj/lay-rug))


(deftest
 t41_l299
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      domain
      (fn*
       [p1__11201#]
       (-> p1__11201# pj/plan :panels first :x-domain))]
     (and
      (= 1 (:panels s))
      (= 1 (:polygons s))
      (= 150 (:lines s))
      (= [4.12 8.08] (domain v))
      (=
       (domain v)
       (domain
        (-> (rdatasets/datasets-iris) (pj/lay-rug :sepal-length))))
      (let
       [curve-xs
        (mapcat
         :xs
         (-> v pj/plan :panels first :layers first :groups))]
       (= [4.3 7.9] [(apply min curve-xs) (apply max curve-xs)])))))
   v40_l295)))


(def
 v43_l328
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:jitter true})))


(deftest
 t44_l331
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v43_l328)))


(def
 v46_l341
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-width :species {:jitter true})))


(deftest
 t47_l344
 (is
  ((fn
    [v]
    (let
     [data
      {:category (repeat 50 "a"), :value (repeat 50 1)}
      one-place?
      (fn
       [pose]
       (let
        [drawn
         (re-seq
          #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
          (pr-str (pj/plot pose)))]
        [(= 1 (count (distinct (map second drawn))))
         (= 1 (count (distinct (map last drawn))))]))
      upright
      (fn
       [jitter]
       (pj/lay-point data :category :value {:jitter jitter}))]
     (and
      (= 150 (:points (pj/svg-summary v)))
      (= [false true] (one-place? (upright true)))
      (=
       [true false]
       (one-place?
        (pj/lay-point data :value :category {:jitter true})))
      (= [true false] (one-place? (pj/coord (upright true) :flip)))
      (not= (pj/plot (upright true)) (pj/plot (upright 10)))
      (= (pj/plot (upright 0)) (pj/plot (upright false))))))
   v46_l341)))


(def
 v49_l368
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :cty :hwy {:jitter 3, :alpha 0.5})))


(deftest
 t50_l371
 (is
  ((fn
    [v]
    (let
     [cars
      (fn
       [jitter]
       (pj/plot
        (pj/lay-point
         (rdatasets/ggplot2-mpg)
         :cty
         :hwy
         {:jitter jitter})))
      strips
      (fn
       [jitter]
       (pj/plot
        (pj/lay-point
         (rdatasets/datasets-iris)
         :species
         :sepal-width
         {:jitter jitter})))]
     (and
      (= 234 (:points (pj/svg-summary v)))
      (= (cars true) (cars 5))
      (not= (cars 5) (cars 3))
      (not= (strips true) (strips 10)))))
   v49_l368)))


(def
 v52_l388
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t54_l394
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      boxes
      (->>
       (pj/plan v)
       :panels
       first
       :layers
       (filter (fn* [p1__11202#] (= :boxplot (:mark p1__11202#))))
       first
       :boxes)
      within-fences?
      (fn
       [{:keys [q1 q3 whisker-lo whisker-hi outliers]}]
       (let
        [iqr
         (- q3 q1)
         lo-fence
         (- q1 (* 1.5 iqr))
         hi-fence
         (+ q3 (* 1.5 iqr))]
        (and
         (>= whisker-lo lo-fence)
         (<= whisker-hi hi-fence)
         (every?
          (fn [o] (or (< o lo-fence) (> o hi-fence)))
          outliers))))]
     (and
      (= 1 (:panels s))
      (= 3 (:polygons s))
      (pos? (:lines s))
      (= 3 (count boxes))
      (every? within-fences? boxes))))
   v52_l388)))


(def
 v56_l422
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-boxplot :day :total-bill {:color :smoker})))


(deftest
 t58_l428
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      plan
      (pj/plan
       (->
        (rdatasets/reshape2-tips)
        (pj/lay-boxplot :day :total-bill {:color :smoker})))
      box-layer
      (->>
       plan
       :panels
       first
       :layers
       (filter (fn* [p1__11203#] (= :boxplot (:mark p1__11203#))))
       first)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (pos? (:lines s))
      (= 2 (count (:color-categories box-layer))))))
   v56_l422)))


(def
 v60_l448
 (->
  (rdatasets/datasets-iris)
  (pj/lay-boxplot :species :sepal-width)
  (pj/coord :flip)))


(deftest
 t61_l452
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)) (pos? (:lines s)))))
   v60_l448)))


(def
 v63_l463
 (-> (rdatasets/reshape2-tips) (pj/lay-violin :day :total-bill)))


(deftest
 t64_l466
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      bodies
      (-> v pj/plan :panels first :layers first :violins)
      col
      (:total-bill (rdatasets/reshape2-tips))
      lo
      (apply min col)
      hi
      (apply max col)]
     (and
      (= 1 (:panels s))
      (= 4 (:polygons s))
      (every?
       (fn
        [b]
        (and (>= (apply min (:ys b)) lo) (<= (apply max (:ys b)) hi)))
       bodies))))
   v63_l463)))


(def
 v66_l493
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-violin :day :total-bill {:color :smoker})))


(deftest
 t68_l499
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      plan
      (pj/plan
       (->
        (rdatasets/reshape2-tips)
        (pj/lay-violin :day :total-bill {:color :smoker})))
      viol-layer
      (->>
       plan
       :panels
       first
       :layers
       (filter (fn* [p1__11204#] (= :violin (:mark p1__11204#))))
       first)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (= 2 (count (:color-categories viol-layer))))))
   v66_l493)))


(def
 v70_l516
 (->
  (rdatasets/datasets-iris)
  (pj/lay-violin :species :petal-length)
  (pj/coord :flip)))


(deftest
 t71_l520
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v70_l516)))


(def
 v73_l533
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length)))


(deftest
 t74_l536
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) panel (-> v pj/plan :panels first)]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (= ["setosa" "versicolor" "virginica"] (vec (:y-domain panel)))
      (every? number? (:x-domain panel)))))
   v73_l533)))


(def
 v76_l553
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length {:color :species})))


(deftest
 t77_l556
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v76_l553)))


(def
 v79_l567
 (pj/lay-histogram
  (rdatasets/datasets-iris)
  {:x [:sepal-length :sepal-width :petal-length]}))


(deftest
 t80_l570
 (is
  ((fn
    [v]
    (and
     (= 1 (:panels (pj/svg-summary v)))
     (=
      ["sepal length" "sepal width" "petal length"]
      (->> v pj/plan :legend :entries (mapv :label)))))
   v79_l567)))


(def
 v82_l582
 (->
  (rdatasets/datasets-iris)
  (pj/facet {:x [:sepal-length :sepal-width :petal-length]})
  (pj/lay-histogram)))


(deftest
 t83_l586
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (pos? (:polygons s)))))
   v82_l582)))


(def
 v85_l598
 (->
  (rdatasets/datasets-iris)
  (pj/facet {:x [:sepal-length :sepal-width :petal-length]})
  (pj/lay-density {:color :species})))


(deftest
 t86_l602
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 3 (:panels s))
      (pos? (:polygons s))
      (=
       ["setosa" "versicolor" "virginica"]
       (->>
        (pj/lay-histogram
         (rdatasets/datasets-iris)
         {:x [:sepal-length :sepal-width :petal-length],
          :color :species})
        pj/plan
        :legend
        :entries
        (mapv :label))))))
   v85_l598)))


(def
 v88_l623
 (pj/lay-boxplot
  (rdatasets/datasets-iris)
  {:x :species, :y [:sepal-length :sepal-width :petal-length]}))


(deftest
 t89_l627
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 9 (:polygons s)))))
   v88_l623)))
