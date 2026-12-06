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
 v12_l62
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:color :species, :position :stack})))


(deftest
 t13_l65
 (is
  ((fn
    [v]
    (let
     [bars
      (fn [pose] (-> pose pj/plan :panels first :layers first :groups))
      tops
      (reduce
       (fn [m {:keys [lo hi y1]}] (update m [lo hi] (fnil max 0) y1))
       {}
       (mapcat :bars (bars v)))
      plain
      (into
       {}
       (map (juxt (juxt :lo :hi) (comp double :count)))
       (:bars
        (first
         (bars
          (pj/lay-histogram
           (rdatasets/datasets-iris)
           :sepal-length)))))]
     (= plain tops)))
   v12_l62)))


(def
 v15_l89
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:color :species, :position :dodge})))


(deftest
 t16_l92
 (is
  ((fn
    [v]
    (=
     [0 1 2]
     (->>
      v
      pj/plan
      :panels
      first
      :layers
      first
      :groups
      (mapv :dodge-idx))))
   v15_l89)))


(def
 v18_l108
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :petal-width)))


(deftest
 t19_l111
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v18_l108)))


(def
 v21_l118
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-histogram :total-bill)
  (pj/options
   {:title "Distribution of Total Bill", :x-label "Amount ($)"})))


(deftest
 t22_l123
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (some
       (fn* [p1__11193#] (= "Distribution of Total Bill" p1__11193#))
       (:texts s)))))
   v21_l118)))


(def
 v24_l135
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:normalize :density, :alpha 0.5})
  pj/lay-density))


(deftest
 t25_l139
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      domain
      (fn*
       [p1__11194#]
       (-> p1__11194# pj/plan :panels first :x-domain))]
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
   v24_l135)))


(def
 v27_l167
 (->
  {:x (mapcat (fn [i] (repeat (long (Math/pow 2 i)) i)) (range 10))}
  (pj/lay-histogram {:bins 10})
  (pj/scale :y :log)
  (pj/options {:title "Log Y on Histogram"})))


(deftest
 t28_l172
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
   v27_l167)))


(def
 v30_l189
 (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length)))


(deftest
 t31_l192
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
   v30_l189)))


(def
 v33_l214
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species})))


(deftest
 t34_l217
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
   v33_l214)))


(def
 v36_l265
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species, :trim true})))


(deftest
 t37_l268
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
   v36_l265)))


(def
 v39_l292
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:bandwidth 0.1})))


(deftest
 t40_l295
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
   v39_l292)))


(def
 v42_l318
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density
   :sepal-length
   {:color "lightblue", :stroke "black", :stroke-width 2})))


(deftest
 t44_l324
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
   v42_l318)))


(def
 v46_l345
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length)
  pj/lay-rug))


(deftest
 t47_l349
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      domain
      (fn*
       [p1__11195#]
       (-> p1__11195# pj/plan :panels first :x-domain))]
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
   v46_l345)))


(def
 v49_l378
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:jitter true})))


(deftest
 t50_l381
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v49_l378)))


(def
 v52_l391
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-width :species {:jitter true})))


(deftest
 t53_l394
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
   v52_l391)))


(def
 v55_l418
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :cty :hwy {:jitter 3, :alpha 0.5})))


(deftest
 t56_l421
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
   v55_l418)))


(def
 v58_l438
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t60_l444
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
       (filter (fn* [p1__11196#] (= :boxplot (:mark p1__11196#))))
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
   v58_l438)))


(def
 v62_l472
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-boxplot :day :total-bill {:color :smoker})))


(deftest
 t64_l478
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
       (filter (fn* [p1__11197#] (= :boxplot (:mark p1__11197#))))
       first)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (pos? (:lines s))
      (= 2 (count (:color-categories box-layer))))))
   v62_l472)))


(def
 v66_l498
 (->
  (rdatasets/datasets-iris)
  (pj/lay-boxplot :species :sepal-width)
  (pj/coord :flip)))


(deftest
 t67_l502
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)) (pos? (:lines s)))))
   v66_l498)))


(def
 v69_l513
 (-> (rdatasets/reshape2-tips) (pj/lay-violin :day :total-bill)))


(deftest
 t70_l516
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
   v69_l513)))


(def
 v72_l543
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-violin :day :total-bill {:color :smoker})))


(deftest
 t74_l549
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
       (filter (fn* [p1__11198#] (= :violin (:mark p1__11198#))))
       first)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (= 2 (count (:color-categories viol-layer))))))
   v72_l543)))


(def
 v76_l566
 (->
  (rdatasets/datasets-iris)
  (pj/lay-violin :species :petal-length)
  (pj/coord :flip)))


(deftest
 t77_l570
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v76_l566)))


(def
 v79_l583
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length)))


(deftest
 t80_l586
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
   v79_l583)))


(def
 v82_l603
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length {:color :species})))


(deftest
 t83_l606
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v82_l603)))


(def
 v85_l617
 (pj/lay-histogram
  (rdatasets/datasets-iris)
  {:x [:sepal-length :sepal-width :petal-length]}))


(deftest
 t86_l620
 (is
  ((fn
    [v]
    (and
     (= 1 (:panels (pj/svg-summary v)))
     (=
      ["sepal length" "sepal width" "petal length"]
      (->> v pj/plan :legend :entries (mapv :label)))))
   v85_l617)))


(def
 v88_l632
 (->
  (rdatasets/datasets-iris)
  (pj/facet {:x [:sepal-length :sepal-width :petal-length]})
  (pj/lay-histogram)))


(deftest
 t89_l636
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (pos? (:polygons s)))))
   v88_l632)))


(def
 v91_l648
 (->
  (rdatasets/datasets-iris)
  (pj/facet {:x [:sepal-length :sepal-width :petal-length]})
  (pj/lay-density {:color :species})))


(deftest
 t92_l652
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
   v91_l648)))


(def
 v94_l673
 (pj/lay-boxplot
  (rdatasets/datasets-iris)
  {:x :species, :y [:sepal-length :sepal-width :petal-length]}))


(deftest
 t95_l677
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 9 (:polygons s)))))
   v94_l673)))
