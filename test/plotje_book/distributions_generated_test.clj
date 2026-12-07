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
 v18_l107
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:color :species, :position :fill})))


(deftest
 t19_l110
 (is
  ((fn
    [v]
    (let
     [tops
      (reduce
       (fn [m {:keys [lo hi y1]}] (update m [lo hi] (fnil max 0) y1))
       {}
       (->>
        v
        pj/plan
        :panels
        first
        :layers
        first
        :groups
        (mapcat :bars)))]
     (every?
      (fn* [p1__11199#] (< (Math/abs (- 1.0 p1__11199#)) 1.0E-9))
      (vals tops))))
   v18_l107)))


(def
 v21_l130
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :petal-width)))


(deftest
 t22_l133
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v21_l130)))


(def
 v24_l140
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-histogram :total-bill)
  (pj/options
   {:title "Distribution of Total Bill", :x-label "Amount ($)"})))


(deftest
 t25_l145
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (some
       (fn* [p1__11200#] (= "Distribution of Total Bill" p1__11200#))
       (:texts s)))))
   v24_l140)))


(def
 v27_l157
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:normalize :density, :alpha 0.5})
  pj/lay-density))


(deftest
 t28_l161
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
   v27_l157)))


(def
 v30_l189
 (->
  {:x (mapcat (fn [i] (repeat (long (Math/pow 2 i)) i)) (range 10))}
  (pj/lay-histogram {:bins 10})
  (pj/scale :y :log)
  (pj/options {:title "Log Y on Histogram"})))


(deftest
 t31_l194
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
   v30_l189)))


(def
 v33_l211
 (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length)))


(deftest
 t34_l214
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
   v33_l211)))


(def
 v36_l236
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species})))


(deftest
 t37_l239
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
   v36_l236)))


(def
 v39_l287
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species, :trim true})))


(deftest
 t40_l290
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
   v39_l287)))


(def
 v42_l314
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:bandwidth 0.1})))


(deftest
 t43_l317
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
   v42_l314)))


(def
 v45_l340
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density
   :sepal-length
   {:color "lightblue", :stroke "black", :stroke-width 2})))


(deftest
 t47_l346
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
   v45_l340)))


(def
 v49_l367
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length)
  pj/lay-rug))


(deftest
 t50_l371
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      domain
      (fn*
       [p1__11202#]
       (-> p1__11202# pj/plan :panels first :x-domain))]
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
   v49_l367)))


(def
 v52_l400
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:jitter true})))


(deftest
 t53_l403
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      reach
      (-> v pj/plan :panels first :layers first :style :jitter)]
     (and
      (= 1 (:panels s))
      (= 150 (:points s))
      (= {:band 0.4} (:x reach))
      (< (Math/abs (- 0.04 (-> reach :y :data))) 1.0E-9))))
   v52_l400)))


(def
 v55_l432
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t57_l438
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
       (filter (fn* [p1__11203#] (= :boxplot (:mark p1__11203#))))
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
   v55_l432)))


(def
 v59_l466
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-boxplot :day :total-bill {:color :smoker})))


(deftest
 t61_l472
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
       (filter (fn* [p1__11204#] (= :boxplot (:mark p1__11204#))))
       first)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (pos? (:lines s))
      (= 2 (count (:color-categories box-layer))))))
   v59_l466)))


(def
 v63_l492
 (->
  (rdatasets/datasets-iris)
  (pj/lay-boxplot :species :sepal-width)
  (pj/coord :flip)))


(deftest
 t64_l496
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)) (pos? (:lines s)))))
   v63_l492)))


(def
 v66_l505
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :sepal-width :species)))


(deftest
 t67_l508
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 3 (:polygons s))
      (=
       ["setosa" "versicolor" "virginica"]
       (-> v pj/plan :panels first :y-ticks :labels)))))
   v66_l505)))


(def
 v69_l524
 (-> (rdatasets/reshape2-tips) (pj/lay-violin :day :total-bill)))


(deftest
 t70_l527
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
   v69_l524)))


(def
 v72_l554
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-violin :day :total-bill {:color :smoker})))


(deftest
 t74_l560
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
       (filter (fn* [p1__11205#] (= :violin (:mark p1__11205#))))
       first)]
     (and
      (= 1 (:panels s))
      (= 8 (:polygons s))
      (= 2 (count (:color-categories viol-layer))))))
   v72_l554)))


(def
 v76_l577
 (->
  (rdatasets/datasets-iris)
  (pj/lay-violin :species :petal-length)
  (pj/coord :flip)))


(deftest
 t77_l581
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v76_l577)))


(def
 v79_l588
 (-> (rdatasets/datasets-iris) (pj/lay-violin :petal-length :species)))


(deftest
 t80_l591
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v79_l588)))


(def
 v82_l602
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length)))


(deftest
 t83_l605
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
   v82_l602)))


(def
 v85_l622
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length {:color :species})))


(deftest
 t86_l625
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:polygons s)))))
   v85_l622)))


(def
 v88_l639
 (pj/lay-histogram
  (rdatasets/datasets-iris)
  {:x [:sepal-length :sepal-width :petal-length], :bins 20}))


(deftest
 t89_l643
 (is
  ((fn
    [v]
    (and
     (= 1 (:panels (pj/svg-summary v)))
     (=
      20
      (->>
       v
       pj/plan
       :panels
       first
       :layers
       first
       :groups
       (mapcat :bars)
       (map (juxt :lo :hi))
       distinct
       count))
     (=
      ["sepal length" "sepal width" "petal length"]
      (->> v pj/plan :legend :entries (mapv :label)))))
   v88_l639)))


(def
 v91_l668
 (->
  (rdatasets/datasets-iris)
  (pj/facet {:x [:sepal-length :sepal-width :petal-length]})
  (pj/lay-histogram)))


(deftest
 t92_l672
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (pos? (:polygons s)))))
   v91_l668)))


(def
 v94_l684
 (->
  (rdatasets/datasets-iris)
  (pj/facet {:x [:sepal-length :sepal-width :petal-length]})
  (pj/lay-density {:color :species})))


(deftest
 t95_l688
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
   v94_l684)))


(def
 v97_l709
 (pj/lay-boxplot
  (rdatasets/datasets-iris)
  {:x :species, :y [:sepal-length :sepal-width :petal-length]}))


(deftest
 t98_l713
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 9 (:polygons s)))))
   v97_l709)))
