(ns
 plotje-book.api-reference-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [tablecloth.api :as tc]
  [scicloj.plotje.api :as pj]
  [fastmath.random :as rng]
  [clojure.test :refer [deftest is]]))


(def
 v3_l28
 (def tiny {:x [1 2 3 4 5], :y [2 4 1 5 3], :group [:a :a :b :b :b]}))


(def
 v4_l32
 (def
  sales
  {:product [:widget :gadget :gizmo :doohickey],
   :revenue [120 340 210 95]}))


(def
 v5_l35
 (def
  measurements
  {:treatment ["A" "B" "C" "D"],
   :mean [10.0 15.0 12.0 18.0],
   :ci-lo [8.0 12.0 9.5 15.5],
   :ci-hi [12.0 18.0 14.5 20.5]}))


(def v7_l51 (kind/doc #'pj/pose))


(def
 v9_l55
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point))


(deftest
 t10_l59
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v9_l55)))


(def
 v12_l65
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length, :y :sepal-width})
  pj/lay-point))


(deftest
 t13_l69
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v12_l65)))


(def
 v15_l75
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t16_l80
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v15_l75)))


(def v18_l88 (pj/pose [1 4 1 5 6 2 3 3 3 2 4 5 1 2 3 4]))


(deftest
 t19_l90
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v18_l88)))


(def v20_l94 (kind/doc #'pj/with-data))


(def
 v22_l100
 (def
  scatter-template
  (-> (pj/pose nil {:x :x, :y :y, :color :group}) pj/lay-point)))


(def v23_l104 (-> scatter-template (pj/with-data tiny)))


(deftest
 t24_l107
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v23_l104)))


(def v26_l111 (kind/doc #'pj/lay))


(def
 v28_l119
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay :point)))


(deftest
 t29_l123
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v28_l119)))


(def v31_l134 (kind/doc #'pj/lay-point))


(def
 v32_l136
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})))


(deftest
 t33_l139
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s)))) v32_l136)))


(def v34_l142 (kind/doc #'pj/lay-line))


(def
 v35_l144
 (def
  wave
  {:x (range 30),
   :y
   (map (fn* [p1__81234#] (Math/sin (* p1__81234# 0.3))) (range 30))}))


(def v36_l147 (-> wave (pj/lay-line :x :y)))


(deftest
 t37_l150
 (is ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:lines s)))) v36_l147)))


(def v38_l153 (kind/doc #'pj/lay-histogram))


(def
 v39_l155
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t40_l158
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v39_l155)))


(def
 v42_l165
 (pj/lay-histogram
  (rdatasets/datasets-iris)
  {:x [:sepal-length :sepal-width], :bins 20}))


(deftest
 t43_l168
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v42_l165)))


(def v44_l172 (kind/doc #'pj/lay-bar))


(def v45_l174 (-> (rdatasets/datasets-iris) (pj/lay-bar :species)))


(deftest
 t46_l177
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v45_l174)))


(def
 v48_l182
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :stack, :color :species})))


(deftest
 t49_l185
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v48_l182)))


(def
 v51_l190
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :fill, :color :species})))


(deftest
 t52_l193
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v51_l190)))


(def v54_l199 (-> sales (pj/lay-bar :product :revenue)))


(deftest
 t55_l202
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v54_l199)))


(def v57_l208 (-> sales (pj/lay-bar :product :revenue {:stat :count})))


(deftest
 t58_l211
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v57_l208)))


(def
 v60_l218
 (->
  {:hour [9 10 11], :sales [3 5 4]}
  (pj/lay-bar :hour :sales {:x-type :categorical})))


(deftest
 t61_l221
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v60_l218)))


(def v63_l228 (-> sales (pj/lay-bar :revenue :product)))


(deftest
 t64_l231
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v63_l228)))


(def
 v66_l237
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar {:y :day, :color :smoker, :position :stack})))


(deftest
 t67_l240
 (is
  ((fn
    [v]
    (and
     (= 8 (:polygons (pj/svg-summary v)))
     (< 87 (-> v pj/plan :panels first :x-domain second))
     (re-find
      #"horizontal value bars are not supported"
      (try
       (pj/plan
        (pj/lay-bar
         {:n [1 2], :day ["a" "a"], :g ["p" "q"]}
         :n
         :day
         {:color :g, :position :stack}))
       ""
       (catch clojure.lang.ExceptionInfo e (ex-message e))))))
   v66_l237)))


(def
 v69_l266
 (-> sales (pj/lay-bar :product :revenue {:bar-width 0.4})))


(deftest
 t70_l269
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v69_l266)))


(def
 v72_l276
 (-> {:x [1 2 3 4 5], :y [10 20 15 30 25]} (pj/lay-bar :x :y)))


(deftest
 t73_l279
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v72_l276)))


(def
 v75_l286
 (->
  {:x [1 2 3 4 5], :y [10 20 15 30 25]}
  (pj/lay-bar :x :y {:bar-width 0.3})))


(deftest
 t76_l289
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v75_l286)))


(def
 v78_l294
 (->
  {:month
   (mapv
    (fn* [p1__81235#] (.toInstant p1__81235#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-01T00:00:00.000-00:00"
     #inst "2024-03-01T00:00:00.000-00:00"]),
   :revenue [120 180 150]}
  (pj/lay-bar :month :revenue)))


(deftest
 t79_l298
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v78_l294)))


(def v80_l301 (kind/doc #'pj/lay-smooth))


(def
 v82_l305
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t83_l309
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v82_l305)))


(def
 v84_l313
 (->
  (let
   [r (rng/rng :jdk 42) xs (vec (range 50))]
   {:x xs,
    :y
    (mapv
     (fn*
      [p1__81236#]
      (+
       (Math/sin (* p1__81236# 0.2))
       (* 0.3 (- (rng/drandom r) 0.5))))
     xs)})
  (pj/lay-point :x :y)
  (pj/lay-smooth {:bandwidth 0.2})))


(deftest
 t85_l322
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 50 (:points s)) (= 1 (:lines s)))))
   v84_l313)))


(def v86_l326 (kind/doc #'pj/lay-density))


(def
 v87_l328
 (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length)))


(deftest
 t88_l331
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v87_l328)))


(def v89_l334 (kind/doc #'pj/lay-area))


(def v90_l336 (-> wave (pj/lay-area :x :y)))


(deftest
 t91_l339
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v90_l336)))


(def
 v93_l344
 (->
  {:x (concat (range 10) (range 10) (range 10)),
   :y
   (concat
    [1 2 3 4 5 4 3 2 1 0]
    [2 2 2 3 3 3 2 2 2 2]
    [1 1 1 1 2 2 2 1 1 1]),
   :group (concat (repeat 10 "A") (repeat 10 "B") (repeat 10 "C"))}
  (pj/lay-area :x :y {:position :stack, :color :group})))


(deftest
 t94_l351
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v93_l344)))


(def v95_l354 (kind/doc #'pj/lay-text))


(def
 v96_l356
 (->
  {:x [1 2 3 4], :y [4 7 5 8], :name ["A" "B" "C" "D"]}
  (pj/lay-text :x :y {:text :name})))


(deftest
 t97_l359
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (every? (set (:texts s)) ["A" "B" "C" "D"])))
   v96_l356)))


(def v98_l362 (kind/doc #'pj/lay-label))


(def
 v99_l364
 (->
  {:x [1 2 3 4], :y [4 7 5 8], :name ["A" "B" "C" "D"]}
  (pj/lay-point :x :y {:size 5})
  (pj/lay-label {:text :name})))


(deftest
 t100_l368
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 4 (:points s))
      (every? (set (:texts s)) ["A" "B" "C" "D"]))))
   v99_l364)))


(def v101_l372 (kind/doc #'pj/lay-boxplot))


(def
 v102_l374
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t103_l377
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:polygons s)) (pos? (:lines s)))))
   v102_l374)))


(def v104_l381 (kind/doc #'pj/lay-violin))


(def
 v105_l383
 (-> (rdatasets/reshape2-tips) (pj/lay-violin :day :total-bill)))


(deftest
 t106_l386
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s))))
   v105_l383)))


(def v107_l389 (kind/doc #'pj/lay-errorbar))


(def
 v108_l391
 (->
  measurements
  (pj/lay-point :treatment :mean)
  (pj/lay-errorbar {:y-min :ci-lo, :y-max :ci-hi})))


(deftest
 t109_l395
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 12 (:lines s)))))
   v108_l391)))


(def v110_l399 (kind/doc #'pj/lay-lollipop))


(def v111_l401 (-> sales (pj/lay-lollipop :product :revenue)))


(deftest
 t112_l404
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 4 (:lines s)))))
   v111_l401)))


(def v113_l408 (kind/doc #'pj/lay-tile))


(def
 v114_l410
 (->
  (rdatasets/datasets-iris)
  (pj/lay-tile :sepal-length :sepal-width)))


(deftest
 t115_l413
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v114_l410)))


(def v116_l416 (kind/doc #'pj/lay-density-2d))


(def
 v117_l418
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density-2d :sepal-length :sepal-width)))


(deftest
 t118_l421
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v117_l418)))


(def v119_l424 (kind/doc #'pj/lay-contour))


(def
 v120_l426
 (->
  (rdatasets/datasets-iris)
  (pj/lay-contour :sepal-length :sepal-width)))


(deftest
 t121_l429
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:lines s)))) v120_l426)))


(def v122_l432 (kind/doc #'pj/lay-ridgeline))


(def
 v123_l434
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length)))


(deftest
 t124_l437
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v123_l434)))


(def v125_l440 (kind/doc #'pj/lay-rug))


(def
 v126_l442
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rug {:side :both})))


(deftest
 t127_l446
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 300 (:lines s)))) v126_l442)))


(def v128_l449 (kind/doc #'pj/lay-step))


(def v129_l451 (-> tiny (pj/lay-step :x :y) pj/lay-point))


(deftest
 t130_l455
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 5 (:points s)) (= 1 (:lines s)))))
   v129_l451)))


(def v131_l459 (kind/doc #'pj/lay-summary))


(def
 v132_l461
 (-> (rdatasets/datasets-iris) (pj/lay-summary :species :sepal-length)))


(deftest
 t133_l464
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (= 3 (:lines s)))))
   v132_l461)))


(def v134_l468 (kind/doc #'pj/lay-interval-h))


(def
 v135_l470
 (->
  {:start
   (mapv
    (fn* [p1__81237#] (.toInstant p1__81237#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-03-01T00:00:00.000-00:00"
     #inst "2024-05-01T00:00:00.000-00:00"]),
   :end
   (mapv
    (fn* [p1__81238#] (.toInstant p1__81238#))
    [#inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-06-01T00:00:00.000-00:00"
     #inst "2024-08-01T00:00:00.000-00:00"]),
   :task ["Design" "Build" "Test"]}
  (pj/lay-interval-h :start :task {:x-end :end})))


(deftest
 t136_l475
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s))))
   v135_l470)))


(def v137_l478 (kind/doc #'pj/lay-segment))


(def
 v138_l480
 (->
  {:x0 [1 2 4], :y0 [1 3 2], :x1 [3 3 5], :y1 [2 1 4]}
  (pj/lay-segment :x0 :y0 {:x-end :x1, :y-end :y1, :arrow :end})))


(deftest
 t139_l483
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:lines s)) (= 3 (:polygons s)))))
   v138_l480)))


(def
 v141_l548
 (try
  (->
   measurements
   (pj/lay-point :treatment :mean)
   (pj/lay-errorbar {:y-min 0.5, :y-max 1.5})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t142_l554
 (is
  ((fn
    [msg]
    (and
     (re-find #"lay-errorbar :y-min 0.5 is not a column" msg)
     (re-find #"one bound per row" msg)
     (re-find #"pj/lay-band-h" msg)))
   v141_l548)))


(def
 v144_l563
 (try
  (->
   measurements
   (pj/lay-point :treatment :mean)
   (pj/lay-errorbar {:y-min :ci-lo})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t145_l569
 (is
  ((fn
    [msg]
    (and
     (re-find #"requires :y-min and :y-max columns" msg)
     (re-find #"got :y-min alone" msg)))
   v144_l563)))


(def v146_l573 (kind/doc #'pj/lay-rule-v))


(def
 v147_l575
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-v {:x-intercept 6.0})))


(deftest
 t148_l579
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v147_l575)))


(def
 v150_l586
 (->
  {:date
   (mapv
    (fn* [p1__81239#] (.toInstant p1__81239#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-08-01T00:00:00.000-00:00"]),
   :value [3 5 9]}
  (pj/lay-line :date :value)
  (pj/lay-rule-v
   {:x-intercept (java.time.LocalDate/parse "2024-06-01"),
    :color "#c0392b"})))


(deftest
 t151_l592
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 2 (:lines s)))))
   v150_l586)))


(def v152_l596 (kind/doc #'pj/lay-rule-h))


(def
 v153_l598
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t154_l602
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v153_l598)))


(def v155_l606 (kind/doc #'pj/lay-band-v))


(def
 v156_l608
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5})))


(deftest
 t157_l612
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v156_l608)))


(def v158_l615 (kind/doc #'pj/lay-band-h))


(def
 v159_l617
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-h {:y-min 2.5, :y-max 3.5})))


(deftest
 t160_l621
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v159_l617)))


(def v162_l626 (kind/doc #'pj/coord))


(def
 v164_l630
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t165_l634
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s))))
   v164_l630)))


(def
 v167_l639
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :polar)))


(deftest
 t168_l643
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v167_l639)))


(def v169_l646 (kind/doc #'pj/scale))


(def
 v171_l650
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :x :log)))


(deftest
 t172_l654
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v171_l650)))


(def
 v174_l659
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :x {:domain [3 9]})))


(deftest
 t175_l663
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v174_l659)))


(def
 v177_l669
 (->
  {:user [:a :b :c], :n [10 100 1000]}
  (pj/lay-point :user :n {:size :n, :x-type :categorical})
  (pj/scale :size :log)))


(deftest
 t178_l673
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v177_l669)))


(def
 v180_l679
 (->
  {:user [:a :b :c], :n [10 100 1000]}
  (pj/lay-point :user :n {:size :n, :x-type :categorical})
  (pj/scale :size {:range [3 16], :by :area, :from-zero true})))


(deftest
 t181_l683
 (is
  ((fn
    [v]
    (=
     16.0
     (->>
      v
      pj/plan
      :size-legend
      :entries
      (map :magnitude)
      (apply max))))
   v180_l679)))


(def
 v183_l694
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:shape :species})
  (pj/scale
   :shape
   {:domain ["virginica" "versicolor" "setosa"],
    :values [:cross :plus :diamond]})))


(deftest
 t184_l699
 (is
  ((fn
    [v]
    (=
     [["virginica" :cross] ["versicolor" :plus] ["setosa" :diamond]]
     (mapv
      (juxt :label :shape)
      (:entries (:shape-legend (pj/plan v))))))
   v183_l694)))


(def v185_l705 (kind/doc #'pj/shape-symbols))


(def v186_l707 (pj/shape-symbols))


(deftest
 t187_l709
 (is ((fn [syms] (and (seq syms) (every? keyword? syms))) v186_l707)))


(def
 v189_l714
 (->
  (for [d (range 1 8)] {:day d, :v (mod d 3)})
  (pj/lay-point :day :v)
  (pj/scale
   :x
   {:type :linear,
    :breaks [1 2 3 4 5 6 7],
    :tick-labels ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]})))


(deftest
 t190_l720
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Sun"])))
   v189_l714)))


(def v192_l726 (kind/doc #'pj/facet))


(def
 v193_l728
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/facet :species)))


(deftest
 t194_l732
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (= 150 (:points s)))))
   v193_l728)))


(def
 v196_l739
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/facet :class {:cols 4})))


(deftest
 t197_l743
 (is
  ((fn
    [v]
    (and (= {:cols 4} (:layout v)) (= 7 (:panels (pj/svg-summary v)))))
   v196_l739)))


(def
 v199_l749
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-point :total-bill :tip {:color :sex})
  (pj/facet {:col :smoker, :row :sex})))


(deftest
 t200_l753
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:panels s)) (= 244 (:points s)))))
   v199_l749)))


(def v202_l759 (kind/doc #'pj/matrix))


(def
 v203_l761
 (pj/matrix
  (rdatasets/datasets-iris)
  [:sepal-length :sepal-width :petal-length]))


(deftest
 t204_l763
 (is
  ((fn
    [v]
    (and
     (= 9 (:panels (pj/svg-summary v)))
     (=
      v
      (pj/facet
       (rdatasets/datasets-iris)
       {:col {:x [:sepal-length :sepal-width :petal-length]},
        :row {:y [:sepal-length :sepal-width :petal-length]}}))))
   v203_l761)))


(def v206_l770 (kind/doc #'pj/arrange))


(def
 v207_l772
 (pj/arrange
  [(->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species}))
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :petal-length :petal-width {:color :species}))]
  {:cols 2, :height 250}))


(deftest
 t208_l778
 (is
  ((fn
    [v]
    (and
     (pj/pose? v)
     (= 2 (:panels (pj/svg-summary v)))
     (= [0.0 0.0 600.0 250.0] (:canvas (pj/frames v)))))
   v207_l772)))


(def
 v210_l792
 (->
  (rdatasets/datasets-iris)
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point {:color :species})
  (pj/lay-smooth :sepal-length :sepal-width)))


(deftest
 t211_l798
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 300 (:points s)) (= 1 (:lines s)))))
   v210_l792)))


(def v212_l803 (kind/doc #'pj/marginal))


(def
 v213_l805
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :top)))


(deftest
 t214_l809
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 150 (:points s)))))
   v213_l805)))


(def
 v216_l816
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :top :histogram {:size 0.3})))


(deftest
 t217_l820
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 150 (:points s)) (= 9 (:polygons s)))))
   v216_l816)))


(def
 v219_l828
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :right)))


(deftest
 t220_l832
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      panels
      (mapv
       (fn* [p1__81240#] (-> p1__81240# :plan :panels first))
       (:sub-plots (pj/plan v)))]
     (and
      (= 2 (:panels s))
      (= 150 (:points s))
      (= (:y-domain (first panels)) (:y-domain (second panels))))))
   v219_l828)))


(def v222_l847 (kind/doc #'pj/plot))


(def v224_l852 (-> tiny (pj/lay-point :x :y)))


(deftest
 t225_l855
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:points s)))) v224_l852)))


(def
 v227_l862
 (pj/plot {:height [150 160 170 175], :weight [50 60 72 78]}))


(deftest
 t228_l865
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 4 (:points s)))))
   v227_l862)))


(def v229_l869 (kind/doc #'pj/options))


(def
 v231_l873
 (->
  tiny
  (pj/lay-point :x :y)
  (pj/options
   {:width 400, :height 200, :title "Twice as wide as tall"})))


(deftest
 t232_l877
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (== 400 (:width s))
      (== 200 (:height s))
      (some #{"Twice as wide as tall"} (:texts s)))))
   v231_l873)))


(def v234_l884 (kind/doc #'pj/pose?))


(def v236_l888 (pj/pose? (-> tiny (pj/pose :x :y) pj/lay-point)))


(deftest t237_l892 (is (true? v236_l888)))


(def v238_l894 (kind/doc #'pj/plan?))


(def v240_l898 (pj/plan? (pj/plan (pj/lay-point tiny :x :y))))


(deftest t241_l900 (is (true? v240_l898)))


(def v242_l902 (kind/doc #'pj/leaf-plan?))


(def v244_l908 (pj/leaf-plan? (pj/plan (pj/lay-point tiny :x :y))))


(deftest
 t245_l910
 (is
  ((fn
    [v]
    (let
     [faceted (pj/plan (pj/facet (pj/lay-point tiny :x :y) :group))]
     (and
      (true? v)
      (pj/leaf-plan? faceted)
      (= 2 (count (:panels faceted))))))
   v244_l908)))


(def v246_l917 (kind/doc #'pj/composite-plan?))


(def
 v248_l923
 (pj/composite-plan?
  (pj/plan
   (pj/arrange [(pj/lay-point tiny :x :y) (pj/lay-point tiny :x :y)]))))


(deftest
 t249_l927
 (is
  ((fn
    [v]
    (let
     [over-columns
      (->
       (rdatasets/datasets-iris)
       (pj/pose {:x :sepal-length})
       (pj/facet {:y [:sepal-width :petal-width]}))]
     (and
      (true? v)
      (pj/composite-plan? (pj/plan over-columns))
      (pj/composite-draft? (pj/draft over-columns))
      (pj/composite-draft? (pj/pose->draft over-columns)))))
   v248_l923)))


(def v250_l938 (kind/doc #'pj/draft?))


(def v252_l943 (pj/draft? (pj/draft (pj/lay-point tiny :x :y))))


(deftest t253_l945 (is (true? v252_l943)))


(def v254_l947 (kind/doc #'pj/leaf-draft?))


(def v256_l952 (pj/leaf-draft? (pj/draft (pj/lay-point tiny :x :y))))


(deftest t257_l954 (is (true? v256_l952)))


(def v258_l956 (kind/doc #'pj/composite-draft?))


(def
 v260_l962
 (pj/composite-draft?
  (pj/draft
   (pj/arrange [(pj/lay-point tiny :x :y) (pj/lay-point tiny :x :y)]))))


(deftest t261_l966 (is (true? v260_l962)))


(def v262_l968 (kind/doc #'pj/plan-layer?))


(def
 v264_l972
 (pj/plan-layer?
  (first
   (:layers (first (:panels (pj/plan (pj/lay-point tiny :x :y))))))))


(deftest t265_l974 (is (true? v264_l972)))


(def v266_l976 (kind/doc #'pj/layer-type?))


(def v268_l980 (pj/layer-type? (pj/layer-type-lookup :point)))


(deftest t269_l982 (is (true? v268_l980)))


(def v270_l984 (kind/doc #'pj/membrane?))


(def v272_l989 (pj/membrane? (pj/membrane (pj/lay-point tiny :x :y))))


(deftest t273_l991 (is (true? v272_l989)))


(def v274_l993 (kind/doc #'pj/series-mapping?))


(def
 v276_l998
 [(pj/series-mapping? [:revenue :cost]) (pj/series-mapping? :revenue)])


(deftest t277_l1001 (is ((fn [v] (= [true false] v)) v276_l998)))


(def v278_l1003 (kind/doc #'pj/series-mapping))


(def
 v280_l1008
 (pj/series-mapping {:series [:revenue :cost], :as :measure}))


(deftest
 t281_l1010
 (is
  ((fn [m] (= {:cols [:revenue :cost], :as :measure} m)) v280_l1008)))


(def v283_l1014 (kind/doc #'pj/draft))


(def
 v285_l1021
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  pj/draft
  kind/pprint))


(deftest
 t286_l1027
 (is
  ((fn
    [d]
    (and
     (pj/leaf-draft? d)
     (= 1 (count (:layers d)))
     (= :point (:mark (first (:layers d))))))
   v285_l1021)))


(def v287_l1031 (kind/doc #'pj/plan))


(def v289_l1035 (def plan1 (-> tiny (pj/lay-point :x :y) pj/plan)))


(def v290_l1039 plan1)


(deftest
 t291_l1041
 (is
  ((fn [m] (and (= 600 (:width m)) (= "x" (:x-label m)))) v290_l1039)))


(def v292_l1044 (kind/doc #'pj/frames))


(def v294_l1050 (-> plan1 pj/frames kind/pprint))


(deftest
 t295_l1054
 (is
  ((fn
    [m]
    (and
     (= [0.0 0.0 600.0 400.0] (:canvas m))
     (= 1 (count (:panels m)))
     (true? (-> m :panels first :invertible?))
     (= 4 (count (-> m :panels first :frames :drawing-area)))))
   v294_l1050)))


(def
 v297_l1074
 (let
  [f
   (pj/frames
    (pj/arrange
     [(pj/lay-point tiny :x :y) (pj/lay-line tiny :x :y)]
     {:width 700, :height 300}))
   [_ _ cw ch]
   (:canvas f)
   boxes
   (mapv
    (fn* [p1__81241#] (-> p1__81241# :frames :panel-box))
    (:panels f))
   inside?
   (fn
    [[x y w h]]
    (and (>= x 0) (>= y 0) (<= (+ x w) cw) (<= (+ y h) ch)))]
  {:canvas (:canvas f),
   :panel-boxes boxes,
   :every-box-inside-the-canvas (every? inside? boxes),
   :panel-rectangle-keys
   (mapv
    (fn* [p1__81242#] (vec (keys (:frames p1__81242#))))
    (:panels f))}))


(deftest
 t298_l1089
 (is
  ((fn
    [m]
    (and
     (= [0.0 0.0 700.0 300.0] (:canvas m))
     (= 2 (count (:panel-boxes m)))
     (apply not= (map first (:panel-boxes m)))
     (true? (:every-box-inside-the-canvas m))
     (every?
      (fn* [p1__81243#] (= [:panel-box :drawing-area] p1__81243#))
      (:panel-rectangle-keys m))))
   v297_l1074)))


(def v300_l1103 (kind/doc #'pj/to-drawing))


(def v301_l1105 (pj/to-drawing (-> plan1 pj/frames :panels first) 2 5))


(deftest t302_l1111 (is ((fn [v] (= 2 (count v))) v301_l1105)))


(def v303_l1113 (kind/doc #'pj/to-data))


(def
 v305_l1117
 (pj/to-drawing
  (-> plan1 pj/frames :panels first)
  {:x [2 3], :y [5 6]}))


(deftest
 t306_l1123
 (is
  ((fn
    [ds]
    (and
     (= [:x :y] (vec (tc/column-names ds)))
     (= 2 (tc/row-count ds))))
   v305_l1117)))


(def
 v308_l1128
 (let
  [panel (-> plan1 pj/frames :panels first)]
  (->>
   (pj/to-drawing panel 2 5)
   (apply pj/to-data panel)
   (mapv (fn* [p1__81244#] (Math/round (double p1__81244#)))))))


(deftest t309_l1136 (is ((fn [v] (= [2 5] v)) v308_l1128)))


(def
 v311_l1143
 (let
  [panel
   (->
    {:species ["setosa" "versicolor" "virginica"],
     :count [12.0 19.0 8.0]}
    (pj/lay-bar :species :count)
    pj/frames
    :panels
    first)]
  {:in 1.5,
   :drawing-x (first (pj/to-drawing panel 1.5 10.0)),
   :back
   (first
    (pj/to-data panel (first (pj/to-drawing panel 1.5 10.0)) 10.0))}))


(deftest
 t312_l1152
 (is ((fn [m] (= "versicolor" (:back m))) v311_l1143)))


(def v313_l1154 (kind/doc #'pj/svg-summary))


(def
 v314_l1156
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  pj/svg-summary))


(deftest
 t315_l1160
 (is ((fn [m] (and (= 1 (:panels m)) (= 150 (:points m)))) v314_l1156)))


(def v316_l1163 (kind/doc #'pj/valid-pose?))


(def v317_l1165 (pj/valid-pose? (pj/lay-point tiny :x :y)))


(deftest t318_l1167 (is (true? v317_l1165)))


(def v319_l1169 (kind/doc #'pj/explain-pose))


(def v320_l1171 (pj/explain-pose (pj/lay-point tiny :x :y)))


(deftest t321_l1173 (is (nil? v320_l1171)))


(def v322_l1175 (kind/doc #'pj/valid-plan?))


(def v323_l1177 (pj/valid-plan? plan1))


(deftest t324_l1179 (is (true? v323_l1177)))


(def v325_l1181 (kind/doc #'pj/explain-plan))


(def v326_l1183 (pj/explain-plan plan1))


(deftest t327_l1185 (is (nil? v326_l1183)))


(def v329_l1202 (kind/doc #'pj/membrane))


(def
 v331_l1212
 (let
  [m (pj/membrane (pj/lay-point tiny :x :y))]
  {:membrane? (pj/membrane? m),
   :width (membrane.ui/width m),
   :height (membrane.ui/height m),
   :record-keys (sort (filter keyword? (keys m)))}))


(deftest
 t332_l1218
 (is
  ((fn
    [info]
    (and
     (:membrane? info)
     (= 600 (:width info))
     (= 400 (:height info))
     (= [:drawables :height :width] (:record-keys info))))
   v331_l1212)))


(def v333_l1224 (kind/doc #'pj/->pose))


(def v335_l1231 (pj/pose? (pj/->pose tiny)))


(deftest t336_l1233 (is (true? v335_l1231)))


(def v337_l1235 (kind/doc #'pj/infer-mapping))


(def
 v339_l1241
 (->
  {:height [150 160 170], :weight [50 60 72]}
  pj/->pose
  pj/infer-mapping
  :mapping))


(deftest
 t340_l1246
 (is ((fn [m] (= {:x :height, :y :weight} m)) v339_l1241)))


(def
 v342_l1253
 (let
  [built (pj/lay-point tiny :x :y)]
  [(:mapping built) (:mapping (pj/infer-mapping built))]))


(deftest
 t343_l1257
 (is
  ((fn
    [v]
    (and
     (= [nil nil] v)
     (= {:x :y} (:mapping (pj/infer-mapping (pj/pose tiny {:x :y}))))))
   v342_l1253)))


(def
 v345_l1265
 (-> tiny (pj/lay-point {:y :y}) pj/infer-mapping :mapping))


(deftest t346_l1270 (is ((fn [m] (= {:x :x} m)) v345_l1265)))


(def
 v348_l1275
 (-> tiny (pj/pose {:color :group}) pj/infer-mapping :mapping))


(deftest
 t349_l1280
 (is ((fn [m] (= {:x :x, :y :y, :color :group} m)) v348_l1275)))


(def v350_l1282 (kind/doc #'pj/pose->draft))


(def
 v352_l1288
 (pj/leaf-draft? (pj/pose->draft (pj/lay-point tiny :x :y))))


(deftest t353_l1291 (is (true? v352_l1288)))


(def v354_l1293 (kind/doc #'pj/plan->membrane))


(def v355_l1295 (def m1 (pj/plan->membrane plan1)))


(def v356_l1297 (pj/membrane? m1))


(deftest t357_l1299 (is (true? v356_l1297)))


(def v358_l1301 (kind/doc #'pj/valid-membrane?))


(def v359_l1303 (pj/valid-membrane? m1))


(deftest t360_l1305 (is (true? v359_l1303)))


(def v361_l1307 (kind/doc #'pj/explain-membrane))


(def v362_l1309 (pj/explain-membrane m1))


(deftest t363_l1311 (is (nil? v362_l1309)))


(def v364_l1313 (kind/doc #'pj/membrane->plot))


(def v365_l1315 (first (pj/membrane->plot m1 :svg {})))


(deftest t366_l1317 (is ((fn [v] (= :svg v)) v365_l1315)))


(def v367_l1319 (kind/doc #'pj/plan->plot))


(def v368_l1321 (first (pj/plan->plot plan1 :svg {})))


(deftest t369_l1323 (is ((fn [v] (= :svg v)) v368_l1321)))


(def v371_l1330 (kind/doc #'pj/draft->plan))


(def v372_l1332 (def draft1 (pj/draft (pj/lay-point tiny :x :y))))


(def v373_l1334 (pj/plan? (pj/draft->plan draft1)))


(deftest t374_l1336 (is (true? v373_l1334)))


(def v375_l1338 (kind/doc #'pj/draft->membrane))


(def v376_l1340 (pj/membrane? (pj/draft->membrane draft1)))


(deftest t377_l1342 (is (true? v376_l1340)))


(def v378_l1344 (kind/doc #'pj/draft->plot))


(def v379_l1346 (first (pj/draft->plot draft1 :svg {})))


(deftest t380_l1348 (is ((fn [v] (= :svg v)) v379_l1346)))


(def v382_l1352 (kind/doc #'pj/config))


(def v383_l1354 (pj/config))


(deftest t384_l1356 (is ((fn [m] (map? m)) v383_l1354)))


(def v385_l1358 (kind/doc #'pj/set-config!))


(def v386_l1360 (kind/doc #'pj/with-config))


(def
 v387_l1362
 (pj/with-config {:color-values :pastel1} (:color-values (pj/config))))


(deftest t388_l1365 (is ((fn [p] (= :pastel1 p)) v387_l1362)))


(def
 v390_l1372
 (pj/with-config
  {:theme {:bg "#1a1a2e"}}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   pj/plot)))


(deftest
 t391_l1377
 (is
  ((fn [v] (boolean (re-find #"rgb\(26,26,46\)" (str v)))) v390_l1372)))


(def v393_l1387 (kind/doc #'pj/config-key-docs))


(def v394_l1389 (count pj/config-key-docs))


(deftest t395_l1391 (is ((fn [n] (= 46 n)) v394_l1389)))


(def v396_l1393 (kind/doc #'pj/plot-option-docs))


(def v397_l1395 (count pj/plot-option-docs))


(deftest t398_l1397 (is ((fn [n] (= 16 n)) v397_l1395)))


(def v399_l1399 (kind/doc #'pj/layer-mapping-docs))


(def v400_l1401 (count pj/layer-mapping-docs))


(deftest t401_l1403 (is ((fn [n] (= 57 n)) v400_l1401)))


(def v403_l1409 (kind/doc #'pj/panel-aesthetic-docs))


(def v404_l1411 (keys pj/panel-aesthetic-docs))


(deftest
 t405_l1413
 (is ((fn [ks] (= #{:col :row} (set ks))) v404_l1411)))


(def v407_l1417 (kind/doc #'pj/aesthetic-roles))


(def
 v408_l1419
 (select-keys (pj/aesthetic-roles) [:x :color :group :col]))


(deftest
 t409_l1421
 (is
  ((fn
    [m]
    (=
     {:x :positional,
      :color :appearance,
      :group :grouping,
      :col :panel}
     m))
   v408_l1419)))


(def v411_l1429 (kind/doc #'pj/aesthetic-scales))


(def v412_l1431 (first pj/aesthetic-scales))


(deftest
 t413_l1433
 (is
  ((fn
    [m]
    (and
     (= :x (:aesthetic m))
     (= [:linear :log :categorical] (:types m))))
   v412_l1431)))


(def v415_l1439 (kind/doc #'pj/compound-key-aesthetics))


(def v416_l1441 (pj/compound-key-aesthetics))


(deftest
 t417_l1443
 (is ((fn [s] (= #{:group :col :row} s)) v416_l1441)))


(def v419_l1449 (kind/doc #'pj/dtype-column-types))


(def
 v420_l1451
 (->>
  pj/dtype-column-types
  (filter (fn* [p1__81245#] (= [:object] (:dtypes p1__81245#))))
  first))


(deftest
 t421_l1455
 (is
  ((fn
    [row]
    (=
     {:general-type nil,
      :dtypes [:object],
      :column-type :categorical,
      :warns true}
     row))
   v420_l1451)))


(def v423_l1463 (kind/doc #'pj/column-type))


(def
 v424_l1465
 (pj/column-type
  {:year [2020 2021 2023], :revenue [10 20 40]}
  {:x :year, :x-type :categorical}
  :x))


(deftest t425_l1469 (is ((fn [t] (= :categorical t)) v424_l1465)))


(def v427_l1474 (kind/doc #'pj/shape-palette))


(def v428_l1476 (pj/shape-palette))


(deftest
 t429_l1478
 (is
  ((fn [syms] (and (seq syms) (every? (set (pj/shape-symbols)) syms)))
   v428_l1476)))


(def v431_l1483 (kind/doc #'pj/layer-type-lookup))


(def v432_l1485 (pj/layer-type-lookup :smooth))


(deftest
 t433_l1487
 (is
  ((fn [m] (and (= :line (:mark m)) (= :loess (:stat m)))) v432_l1485)))


(def v434_l1490 (kind/doc #'pj/registered-layer-types))


(def v435_l1492 (count (pj/registered-layer-types)))


(deftest t436_l1494 (is ((fn [n] (= 26 n)) v435_l1492)))


(def v437_l1496 (first (pj/registered-layer-types)))


(deftest
 t438_l1498
 (is
  ((fn [[k m]] (and (keyword? k) (some? (:mark m)) (some? (:stat m))))
   v437_l1496)))


(def v440_l1506 (kind/doc #'pj/stat-doc))


(def v441_l1508 (pj/stat-doc :linear-model))


(deftest t442_l1510 (is ((fn [s] (string? s)) v441_l1508)))


(def v443_l1512 (kind/doc #'pj/mark-doc))


(def v444_l1514 (pj/mark-doc :point))


(deftest t445_l1516 (is ((fn [s] (string? s)) v444_l1514)))


(def v446_l1518 (kind/doc #'pj/position-doc))


(def v447_l1520 (pj/position-doc :dodge))


(deftest t448_l1522 (is ((fn [s] (string? s)) v447_l1520)))


(def v449_l1524 (kind/doc #'pj/scale-doc))


(def v450_l1526 (pj/scale-doc :linear))


(deftest t451_l1528 (is ((fn [s] (string? s)) v450_l1526)))


(def v452_l1530 (kind/doc #'pj/coord-doc))


(def v453_l1532 (pj/coord-doc :cartesian))


(deftest t454_l1534 (is ((fn [s] (string? s)) v453_l1532)))


(def v455_l1536 (kind/doc #'pj/membrane-mark-doc))


(def v456_l1538 (pj/membrane-mark-doc :point))


(deftest t457_l1540 (is ((fn [s] (string? s)) v456_l1538)))


(def v459_l1544 (kind/doc #'pj/save))


(def
 v461_l1548
 (let
  [path (str (java.io.File/createTempFile "plotje-example" ".svg"))]
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/save path {:title "Iris Export"}))
  (.contains (slurp path) "<svg")))


(deftest t462_l1554 (is (true? v461_l1548)))


(def
 v464_l1560
 (let
  [path (str (java.io.File/createTempFile "plotje-example" ".png"))]
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/save path))
  (with-open
   [in (java.io.FileInputStream. path)]
   (let
    [bs (byte-array 8)]
    (.read in bs)
    (mapv (fn* [p1__81246#] (bit-and p1__81246# 255)) (vec bs))))))


(deftest
 t465_l1569
 (is ((fn [bs] (= [137 80 78 71 13 10 26 10] bs)) v464_l1560)))


(def
 v467_l1574
 (let
  [path (str (java.io.File/createTempFile "plotje-example" ".out"))]
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/save path {:format :png}))
  (with-open
   [in (java.io.FileInputStream. path)]
   (let
    [bs (byte-array 4)]
    (.read in bs)
    (mapv (fn* [p1__81247#] (bit-and p1__81247# 255)) (vec bs))))))


(deftest t468_l1583 (is ((fn [bs] (= [137 80 78 71] bs)) v467_l1574)))


(def v470_l1596 (kind/doc #'pj/overlay))


(def
 v472_l1601
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort)
  (pj/lay-bar :tax :cohort)
  pj/overlay
  pj/svg-summary
  :panels))


(deftest t473_l1608 (is ((fn [n] (= 1 n)) v472_l1601)))


(def v474_l1610 (kind/doc #'pj/facet-grid))


(def
 v476_l1615
 (let
  [tips-pose (pj/lay-point (rdatasets/reshape2-tips) :total-bill :tip)]
  (=
   (pj/facet-grid tips-pose :smoker :sex)
   (pj/facet tips-pose {:col :smoker, :row :sex}))))


(deftest t477_l1619 (is (true? v476_l1615)))


(def v478_l1621 (kind/doc #'pj/cross))


(def
 v480_l1627
 (let
  [pairs
   (atom nil)
   printed
   (with-out-str
    (reset!
     pairs
     (pj/cross
      [:sepal-length :petal-length]
      [:sepal-width :petal-width])))]
  {:pairs (deref pairs),
   :warns-with-pj-matrix (some? (re-find #"pj/matrix" printed))}))


(deftest
 t481_l1634
 (is
  ((fn
    [m]
    (and
     (=
      [[:sepal-length :sepal-width]
       [:sepal-length :petal-width]
       [:petal-length :sepal-width]
       [:petal-length :petal-width]]
      (:pairs m))
     (:warns-with-pj-matrix m)))
   v480_l1627)))


(def
 v483_l1644
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:color :species})
  (pj/matrix
   [:sepal-length :petal-length]
   [:sepal-width :petal-width])))


(deftest
 t484_l1649
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:panels s)) (= 600 (:points s)))))
   v483_l1644)))


(def v485_l1653 (kind/doc #'pj/layer-option-docs))


(def v487_l1657 (identical? pj/layer-option-docs pj/layer-mapping-docs))


(deftest t488_l1659 (is (true? v487_l1657)))
