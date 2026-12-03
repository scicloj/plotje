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
   (map (fn* [p1__78833#] (Math/sin (* p1__78833# 0.3))) (range 30))}))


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
 v42_l164
 (pj/lay-histogram
  (rdatasets/datasets-iris)
  {:x [:sepal-length :sepal-width]}))


(deftest
 t43_l166
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v42_l164)))


(def v44_l170 (kind/doc #'pj/lay-bar))


(def v45_l172 (-> (rdatasets/datasets-iris) (pj/lay-bar :species)))


(deftest
 t46_l175
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v45_l172)))


(def
 v48_l180
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :stack, :color :species})))


(deftest
 t49_l183
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v48_l180)))


(def
 v51_l188
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :fill, :color :species})))


(deftest
 t52_l191
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v51_l188)))


(def v54_l197 (-> sales (pj/lay-bar :product :revenue)))


(deftest
 t55_l200
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v54_l197)))


(def v57_l206 (-> sales (pj/lay-bar :product :revenue {:stat :count})))


(deftest
 t58_l209
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v57_l206)))


(def
 v60_l216
 (->
  {:hour [9 10 11], :sales [3 5 4]}
  (pj/lay-bar :hour :sales {:x-type :categorical})))


(deftest
 t61_l219
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v60_l216)))


(def v63_l226 (-> sales (pj/lay-bar :revenue :product)))


(deftest
 t64_l229
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v63_l226)))


(def
 v66_l235
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar {:y :day, :color :smoker, :position :stack})))


(deftest
 t67_l238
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
   v66_l235)))


(def
 v69_l264
 (-> sales (pj/lay-bar :product :revenue {:bar-width 0.4})))


(deftest
 t70_l267
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v69_l264)))


(def
 v72_l274
 (-> {:x [1 2 3 4 5], :y [10 20 15 30 25]} (pj/lay-bar :x :y)))


(deftest
 t73_l277
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v72_l274)))


(def
 v75_l284
 (->
  {:x [1 2 3 4 5], :y [10 20 15 30 25]}
  (pj/lay-bar :x :y {:bar-width 0.3})))


(deftest
 t76_l287
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v75_l284)))


(def
 v78_l292
 (->
  {:month
   [#inst "2024-01-01T00:00:00.000-00:00"
    #inst "2024-02-01T00:00:00.000-00:00"
    #inst "2024-03-01T00:00:00.000-00:00"],
   :revenue [120 180 150]}
  (pj/lay-bar :month :revenue)))


(deftest
 t79_l296
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v78_l292)))


(def v80_l299 (kind/doc #'pj/lay-smooth))


(def
 v82_l303
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t83_l307
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v82_l303)))


(def
 v84_l311
 (->
  (let
   [r (rng/rng :jdk 42) xs (vec (range 50))]
   {:x xs,
    :y
    (mapv
     (fn*
      [p1__78834#]
      (+
       (Math/sin (* p1__78834# 0.2))
       (* 0.3 (- (rng/drandom r) 0.5))))
     xs)})
  (pj/lay-point :x :y)
  (pj/lay-smooth {:bandwidth 0.2})))


(deftest
 t85_l320
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 50 (:points s)) (= 1 (:lines s)))))
   v84_l311)))


(def v86_l324 (kind/doc #'pj/lay-density))


(def
 v87_l326
 (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length)))


(deftest
 t88_l329
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v87_l326)))


(def v89_l332 (kind/doc #'pj/lay-area))


(def v90_l334 (-> wave (pj/lay-area :x :y)))


(deftest
 t91_l337
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v90_l334)))


(def
 v93_l342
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
 t94_l349
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v93_l342)))


(def v95_l352 (kind/doc #'pj/lay-text))


(def
 v96_l354
 (->
  {:x [1 2 3 4], :y [4 7 5 8], :name ["A" "B" "C" "D"]}
  (pj/lay-text :x :y {:text :name})))


(deftest
 t97_l357
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (every? (set (:texts s)) ["A" "B" "C" "D"])))
   v96_l354)))


(def v98_l360 (kind/doc #'pj/lay-label))


(def
 v99_l362
 (->
  {:x [1 2 3 4], :y [4 7 5 8], :name ["A" "B" "C" "D"]}
  (pj/lay-point :x :y {:size 5})
  (pj/lay-label {:text :name})))


(deftest
 t100_l366
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 4 (:points s))
      (every? (set (:texts s)) ["A" "B" "C" "D"]))))
   v99_l362)))


(def v101_l370 (kind/doc #'pj/lay-boxplot))


(def
 v102_l372
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t103_l375
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:polygons s)) (pos? (:lines s)))))
   v102_l372)))


(def v104_l379 (kind/doc #'pj/lay-violin))


(def
 v105_l381
 (-> (rdatasets/reshape2-tips) (pj/lay-violin :day :total-bill)))


(deftest
 t106_l384
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s))))
   v105_l381)))


(def v107_l387 (kind/doc #'pj/lay-errorbar))


(def
 v108_l389
 (->
  measurements
  (pj/lay-point :treatment :mean)
  (pj/lay-errorbar {:y-min :ci-lo, :y-max :ci-hi})))


(deftest
 t109_l393
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 12 (:lines s)))))
   v108_l389)))


(def v110_l397 (kind/doc #'pj/lay-lollipop))


(def v111_l399 (-> sales (pj/lay-lollipop :product :revenue)))


(deftest
 t112_l402
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 4 (:lines s)))))
   v111_l399)))


(def v113_l406 (kind/doc #'pj/lay-tile))


(def
 v114_l408
 (->
  (rdatasets/datasets-iris)
  (pj/lay-tile :sepal-length :sepal-width)))


(deftest
 t115_l411
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v114_l408)))


(def v116_l414 (kind/doc #'pj/lay-density-2d))


(def
 v117_l416
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density-2d :sepal-length :sepal-width)))


(deftest
 t118_l419
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v117_l416)))


(def v119_l422 (kind/doc #'pj/lay-contour))


(def
 v120_l424
 (->
  (rdatasets/datasets-iris)
  (pj/lay-contour :sepal-length :sepal-width)))


(deftest
 t121_l427
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:lines s)))) v120_l424)))


(def v122_l430 (kind/doc #'pj/lay-ridgeline))


(def
 v123_l432
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length)))


(deftest
 t124_l435
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v123_l432)))


(def v125_l438 (kind/doc #'pj/lay-rug))


(def
 v126_l440
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rug {:side :both})))


(deftest
 t127_l444
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 300 (:lines s)))) v126_l440)))


(def v128_l447 (kind/doc #'pj/lay-step))


(def v129_l449 (-> tiny (pj/lay-step :x :y) pj/lay-point))


(deftest
 t130_l453
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 5 (:points s)) (= 1 (:lines s)))))
   v129_l449)))


(def v131_l457 (kind/doc #'pj/lay-summary))


(def
 v132_l459
 (-> (rdatasets/datasets-iris) (pj/lay-summary :species :sepal-length)))


(deftest
 t133_l462
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (= 3 (:lines s)))))
   v132_l459)))


(def v134_l466 (kind/doc #'pj/lay-interval-h))


(def
 v135_l468
 (->
  {:start
   [#inst "2024-01-01T00:00:00.000-00:00"
    #inst "2024-03-01T00:00:00.000-00:00"
    #inst "2024-05-01T00:00:00.000-00:00"],
   :end
   [#inst "2024-04-01T00:00:00.000-00:00"
    #inst "2024-06-01T00:00:00.000-00:00"
    #inst "2024-08-01T00:00:00.000-00:00"],
   :task ["Design" "Build" "Test"]}
  (pj/lay-interval-h :start :task {:x-end :end})))


(deftest
 t136_l473
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s))))
   v135_l468)))


(def v137_l476 (kind/doc #'pj/lay-segment))


(def
 v138_l478
 (->
  {:x0 [1 2 4], :y0 [1 3 2], :x1 [3 3 5], :y1 [2 1 4]}
  (pj/lay-segment :x0 :y0 {:x-end :x1, :y-end :y1, :arrow :end})))


(deftest
 t139_l481
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:lines s)) (= 3 (:polygons s)))))
   v138_l478)))


(def
 v141_l546
 (try
  (->
   measurements
   (pj/lay-point :treatment :mean)
   (pj/lay-errorbar {:y-min 0.5, :y-max 1.5})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t142_l552
 (is
  ((fn
    [msg]
    (and
     (re-find #"lay-errorbar :y-min 0.5 is not a column" msg)
     (re-find #"one bound per row" msg)
     (re-find #"pj/lay-band-h" msg)))
   v141_l546)))


(def
 v144_l561
 (try
  (->
   measurements
   (pj/lay-point :treatment :mean)
   (pj/lay-errorbar {:y-min :ci-lo})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t145_l567
 (is
  ((fn
    [msg]
    (and
     (re-find #"requires :y-min and :y-max columns" msg)
     (re-find #"got :y-min alone" msg)))
   v144_l561)))


(def v146_l571 (kind/doc #'pj/lay-rule-v))


(def
 v147_l573
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-v {:x-intercept 6.0})))


(deftest
 t148_l577
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v147_l573)))


(def
 v150_l584
 (->
  {:date
   [#inst "2024-01-01T00:00:00.000-00:00"
    #inst "2024-04-01T00:00:00.000-00:00"
    #inst "2024-08-01T00:00:00.000-00:00"],
   :value [3 5 9]}
  (pj/lay-line :date :value)
  (pj/lay-rule-v
   {:x-intercept (java.time.LocalDate/parse "2024-06-01"),
    :color "#c0392b"})))


(deftest
 t151_l590
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 2 (:lines s)))))
   v150_l584)))


(def v152_l594 (kind/doc #'pj/lay-rule-h))


(def
 v153_l596
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t154_l600
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v153_l596)))


(def v155_l604 (kind/doc #'pj/lay-band-v))


(def
 v156_l606
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5})))


(deftest
 t157_l610
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v156_l606)))


(def v158_l613 (kind/doc #'pj/lay-band-h))


(def
 v159_l615
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-h {:y-min 2.5, :y-max 3.5})))


(deftest
 t160_l619
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v159_l615)))


(def v162_l624 (kind/doc #'pj/coord))


(def
 v164_l628
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t165_l632
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s))))
   v164_l628)))


(def
 v167_l637
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :polar)))


(deftest
 t168_l641
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v167_l637)))


(def v169_l644 (kind/doc #'pj/scale))


(def
 v171_l648
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :x :log)))


(deftest
 t172_l652
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v171_l648)))


(def
 v174_l657
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :x {:domain [3 9]})))


(deftest
 t175_l661
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v174_l657)))


(def
 v177_l667
 (->
  {:user [:a :b :c], :n [10 100 1000]}
  (pj/lay-point :user :n {:size :n, :x-type :categorical})
  (pj/scale :size :log)))


(deftest
 t178_l671
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v177_l667)))


(def
 v180_l677
 (->
  {:user [:a :b :c], :n [10 100 1000]}
  (pj/lay-point :user :n {:size :n, :x-type :categorical})
  (pj/scale :size {:range [3 16], :by :area, :from-zero true})))


(deftest
 t181_l681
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
   v180_l677)))


(def
 v183_l692
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:shape :species})
  (pj/scale
   :shape
   {:domain ["virginica" "versicolor" "setosa"],
    :values [:cross :plus :diamond]})))


(deftest
 t184_l697
 (is
  ((fn
    [v]
    (=
     [["virginica" :cross] ["versicolor" :plus] ["setosa" :diamond]]
     (mapv
      (juxt :label :shape)
      (:entries (:shape-legend (pj/plan v))))))
   v183_l692)))


(def v185_l703 (kind/doc #'pj/shape-symbols))


(def v186_l705 (pj/shape-symbols))


(deftest
 t187_l707
 (is ((fn [syms] (and (seq syms) (every? keyword? syms))) v186_l705)))


(def
 v189_l712
 (->
  (for [d (range 1 8)] {:day d, :v (mod d 3)})
  (pj/lay-point :day :v)
  (pj/scale
   :x
   {:type :linear,
    :breaks [1 2 3 4 5 6 7],
    :tick-labels ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]})))


(deftest
 t190_l718
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Sun"])))
   v189_l712)))


(def v192_l724 (kind/doc #'pj/facet))


(def
 v193_l726
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/facet :species)))


(deftest
 t194_l730
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (= 150 (:points s)))))
   v193_l726)))


(def
 v196_l737
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/facet :class {:cols 4})))


(deftest
 t197_l741
 (is
  ((fn
    [v]
    (and (= {:cols 4} (:layout v)) (= 7 (:panels (pj/svg-summary v)))))
   v196_l737)))


(def
 v199_l747
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-point :total-bill :tip {:color :sex})
  (pj/facet {:col :smoker, :row :sex})))


(deftest
 t200_l751
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:panels s)) (= 244 (:points s)))))
   v199_l747)))


(def v202_l757 (kind/doc #'pj/matrix))


(def
 v203_l759
 (pj/matrix
  (rdatasets/datasets-iris)
  [:sepal-length :sepal-width :petal-length]))


(deftest
 t204_l761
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
   v203_l759)))


(def v206_l768 (kind/doc #'pj/arrange))


(def
 v207_l770
 (pj/arrange
  [(->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species}))
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :petal-length :petal-width {:color :species}))]
  {:cols 2, :height 250}))


(deftest
 t208_l776
 (is
  ((fn
    [v]
    (and
     (pj/pose? v)
     (= 2 (:panels (pj/svg-summary v)))
     (= [0.0 0.0 600.0 250.0] (:canvas (pj/frames v)))))
   v207_l770)))


(def
 v210_l790
 (->
  (rdatasets/datasets-iris)
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point {:color :species})
  (pj/lay-smooth :sepal-length :sepal-width)))


(deftest
 t211_l796
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 300 (:points s)) (= 1 (:lines s)))))
   v210_l790)))


(def v212_l801 (kind/doc #'pj/marginal))


(def
 v213_l803
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :top)))


(deftest
 t214_l807
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 150 (:points s)))))
   v213_l803)))


(def
 v216_l814
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :top :histogram {:size 0.3})))


(deftest
 t217_l818
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 150 (:points s)) (= 9 (:polygons s)))))
   v216_l814)))


(def
 v219_l826
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :right)))


(deftest
 t220_l830
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      panels
      (mapv
       (fn* [p1__78835#] (-> p1__78835# :plan :panels first))
       (:sub-plots (pj/plan v)))]
     (and
      (= 2 (:panels s))
      (= 150 (:points s))
      (= (:y-domain (first panels)) (:y-domain (second panels))))))
   v219_l826)))


(def v222_l845 (kind/doc #'pj/plot))


(def v224_l850 (-> tiny (pj/lay-point :x :y)))


(deftest
 t225_l853
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:points s)))) v224_l850)))


(def
 v227_l860
 (pj/plot {:height [150 160 170 175], :weight [50 60 72 78]}))


(deftest
 t228_l863
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 4 (:points s)))))
   v227_l860)))


(def v229_l867 (kind/doc #'pj/options))


(def
 v231_l871
 (->
  tiny
  (pj/lay-point :x :y)
  (pj/options
   {:width 400, :height 200, :title "Twice as wide as tall"})))


(deftest
 t232_l875
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (== 400 (:width s))
      (== 200 (:height s))
      (some #{"Twice as wide as tall"} (:texts s)))))
   v231_l871)))


(def v234_l882 (kind/doc #'pj/pose?))


(def v236_l886 (pj/pose? (-> tiny (pj/pose :x :y) pj/lay-point)))


(deftest t237_l890 (is (true? v236_l886)))


(def v238_l892 (kind/doc #'pj/plan?))


(def v240_l896 (pj/plan? (pj/plan (pj/lay-point tiny :x :y))))


(deftest t241_l898 (is (true? v240_l896)))


(def v242_l900 (kind/doc #'pj/leaf-plan?))


(def v244_l906 (pj/leaf-plan? (pj/plan (pj/lay-point tiny :x :y))))


(deftest
 t245_l908
 (is
  ((fn
    [v]
    (let
     [faceted (pj/plan (pj/facet (pj/lay-point tiny :x :y) :group))]
     (and
      (true? v)
      (pj/leaf-plan? faceted)
      (= 2 (count (:panels faceted))))))
   v244_l906)))


(def v246_l915 (kind/doc #'pj/composite-plan?))


(def
 v248_l921
 (pj/composite-plan?
  (pj/plan
   (pj/arrange [(pj/lay-point tiny :x :y) (pj/lay-point tiny :x :y)]))))


(deftest
 t249_l925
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
   v248_l921)))


(def v250_l936 (kind/doc #'pj/draft?))


(def v252_l941 (pj/draft? (pj/draft (pj/lay-point tiny :x :y))))


(deftest t253_l943 (is (true? v252_l941)))


(def v254_l945 (kind/doc #'pj/leaf-draft?))


(def v256_l950 (pj/leaf-draft? (pj/draft (pj/lay-point tiny :x :y))))


(deftest t257_l952 (is (true? v256_l950)))


(def v258_l954 (kind/doc #'pj/composite-draft?))


(def
 v260_l960
 (pj/composite-draft?
  (pj/draft
   (pj/arrange [(pj/lay-point tiny :x :y) (pj/lay-point tiny :x :y)]))))


(deftest t261_l964 (is (true? v260_l960)))


(def v262_l966 (kind/doc #'pj/plan-layer?))


(def
 v264_l970
 (pj/plan-layer?
  (first
   (:layers (first (:panels (pj/plan (pj/lay-point tiny :x :y))))))))


(deftest t265_l972 (is (true? v264_l970)))


(def v266_l974 (kind/doc #'pj/layer-type?))


(def v268_l978 (pj/layer-type? (pj/layer-type-lookup :point)))


(deftest t269_l980 (is (true? v268_l978)))


(def v270_l982 (kind/doc #'pj/membrane?))


(def v272_l987 (pj/membrane? (pj/membrane (pj/lay-point tiny :x :y))))


(deftest t273_l989 (is (true? v272_l987)))


(def v274_l991 (kind/doc #'pj/series-mapping?))


(def
 v276_l996
 [(pj/series-mapping? [:revenue :cost]) (pj/series-mapping? :revenue)])


(deftest t277_l999 (is ((fn [v] (= [true false] v)) v276_l996)))


(def v278_l1001 (kind/doc #'pj/series-mapping))


(def
 v280_l1006
 (pj/series-mapping {:series [:revenue :cost], :as :measure}))


(deftest
 t281_l1008
 (is
  ((fn [m] (= {:cols [:revenue :cost], :as :measure} m)) v280_l1006)))


(def v283_l1012 (kind/doc #'pj/draft))


(def
 v285_l1019
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  pj/draft
  kind/pprint))


(deftest
 t286_l1025
 (is
  ((fn
    [d]
    (and
     (pj/leaf-draft? d)
     (= 1 (count (:layers d)))
     (= :point (:mark (first (:layers d))))))
   v285_l1019)))


(def v287_l1029 (kind/doc #'pj/plan))


(def v289_l1033 (def plan1 (-> tiny (pj/lay-point :x :y) pj/plan)))


(def v290_l1037 plan1)


(deftest
 t291_l1039
 (is
  ((fn [m] (and (= 600 (:width m)) (= "x" (:x-label m)))) v290_l1037)))


(def v292_l1042 (kind/doc #'pj/frames))


(def v294_l1048 (-> plan1 pj/frames kind/pprint))


(deftest
 t295_l1052
 (is
  ((fn
    [m]
    (and
     (= [0.0 0.0 600.0 400.0] (:canvas m))
     (= 1 (count (:panels m)))
     (true? (-> m :panels first :invertible?))
     (= 4 (count (-> m :panels first :frames :drawing-area)))))
   v294_l1048)))


(def
 v297_l1072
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
    (fn* [p1__78836#] (-> p1__78836# :frames :panel-box))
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
    (fn* [p1__78837#] (vec (keys (:frames p1__78837#))))
    (:panels f))}))


(deftest
 t298_l1087
 (is
  ((fn
    [m]
    (and
     (= [0.0 0.0 700.0 300.0] (:canvas m))
     (= 2 (count (:panel-boxes m)))
     (apply not= (map first (:panel-boxes m)))
     (true? (:every-box-inside-the-canvas m))
     (every?
      (fn* [p1__78838#] (= [:panel-box :drawing-area] p1__78838#))
      (:panel-rectangle-keys m))))
   v297_l1072)))


(def v300_l1101 (kind/doc #'pj/to-drawing))


(def v301_l1103 (pj/to-drawing (-> plan1 pj/frames :panels first) 2 5))


(deftest t302_l1109 (is ((fn [v] (= 2 (count v))) v301_l1103)))


(def v303_l1111 (kind/doc #'pj/to-data))


(def
 v305_l1115
 (pj/to-drawing
  (-> plan1 pj/frames :panels first)
  {:x [2 3], :y [5 6]}))


(deftest
 t306_l1121
 (is
  ((fn
    [ds]
    (and
     (= [:x :y] (vec (tc/column-names ds)))
     (= 2 (tc/row-count ds))))
   v305_l1115)))


(def
 v308_l1126
 (let
  [panel (-> plan1 pj/frames :panels first)]
  (->>
   (pj/to-drawing panel 2 5)
   (apply pj/to-data panel)
   (mapv (fn* [p1__78839#] (Math/round (double p1__78839#)))))))


(deftest t309_l1134 (is ((fn [v] (= [2 5] v)) v308_l1126)))


(def
 v311_l1141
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
 t312_l1150
 (is ((fn [m] (= "versicolor" (:back m))) v311_l1141)))


(def v313_l1152 (kind/doc #'pj/svg-summary))


(def
 v314_l1154
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  pj/svg-summary))


(deftest
 t315_l1158
 (is ((fn [m] (and (= 1 (:panels m)) (= 150 (:points m)))) v314_l1154)))


(def v316_l1161 (kind/doc #'pj/valid-pose?))


(def v317_l1163 (pj/valid-pose? (pj/lay-point tiny :x :y)))


(deftest t318_l1165 (is (true? v317_l1163)))


(def v319_l1167 (kind/doc #'pj/explain-pose))


(def v320_l1169 (pj/explain-pose (pj/lay-point tiny :x :y)))


(deftest t321_l1171 (is (nil? v320_l1169)))


(def v322_l1173 (kind/doc #'pj/valid-plan?))


(def v323_l1175 (pj/valid-plan? plan1))


(deftest t324_l1177 (is (true? v323_l1175)))


(def v325_l1179 (kind/doc #'pj/explain-plan))


(def v326_l1181 (pj/explain-plan plan1))


(deftest t327_l1183 (is (nil? v326_l1181)))


(def v329_l1200 (kind/doc #'pj/membrane))


(def
 v331_l1210
 (let
  [m (pj/membrane (pj/lay-point tiny :x :y))]
  {:membrane? (pj/membrane? m),
   :width (membrane.ui/width m),
   :height (membrane.ui/height m),
   :record-keys (sort (filter keyword? (keys m)))}))


(deftest
 t332_l1216
 (is
  ((fn
    [info]
    (and
     (:membrane? info)
     (= 600 (:width info))
     (= 400 (:height info))
     (= [:drawables :height :width] (:record-keys info))))
   v331_l1210)))


(def v333_l1222 (kind/doc #'pj/->pose))


(def v335_l1229 (pj/pose? (pj/->pose tiny)))


(deftest t336_l1231 (is (true? v335_l1229)))


(def v337_l1233 (kind/doc #'pj/infer-mapping))


(def
 v339_l1239
 (->
  {:height [150 160 170], :weight [50 60 72]}
  pj/->pose
  pj/infer-mapping
  :mapping))


(deftest
 t340_l1244
 (is ((fn [m] (= {:x :height, :y :weight} m)) v339_l1239)))


(def
 v342_l1251
 (let
  [built (pj/lay-point tiny :x :y)]
  [(:mapping built) (:mapping (pj/infer-mapping built))]))


(deftest
 t343_l1255
 (is
  ((fn
    [v]
    (and
     (= [nil nil] v)
     (= {:x :y} (:mapping (pj/infer-mapping (pj/pose tiny {:x :y}))))))
   v342_l1251)))


(def
 v345_l1263
 (-> tiny (pj/lay-point {:y :y}) pj/infer-mapping :mapping))


(deftest t346_l1268 (is ((fn [m] (= {:x :x} m)) v345_l1263)))


(def
 v348_l1273
 (-> tiny (pj/pose {:color :group}) pj/infer-mapping :mapping))


(deftest
 t349_l1278
 (is ((fn [m] (= {:x :x, :y :y, :color :group} m)) v348_l1273)))


(def v350_l1280 (kind/doc #'pj/pose->draft))


(def
 v352_l1286
 (pj/leaf-draft? (pj/pose->draft (pj/lay-point tiny :x :y))))


(deftest t353_l1289 (is (true? v352_l1286)))


(def v354_l1291 (kind/doc #'pj/plan->membrane))


(def v355_l1293 (def m1 (pj/plan->membrane plan1)))


(def v356_l1295 (pj/membrane? m1))


(deftest t357_l1297 (is (true? v356_l1295)))


(def v358_l1299 (kind/doc #'pj/valid-membrane?))


(def v359_l1301 (pj/valid-membrane? m1))


(deftest t360_l1303 (is (true? v359_l1301)))


(def v361_l1305 (kind/doc #'pj/explain-membrane))


(def v362_l1307 (pj/explain-membrane m1))


(deftest t363_l1309 (is (nil? v362_l1307)))


(def v364_l1311 (kind/doc #'pj/membrane->plot))


(def v365_l1313 (first (pj/membrane->plot m1 :svg {})))


(deftest t366_l1315 (is ((fn [v] (= :svg v)) v365_l1313)))


(def v367_l1317 (kind/doc #'pj/plan->plot))


(def v368_l1319 (first (pj/plan->plot plan1 :svg {})))


(deftest t369_l1321 (is ((fn [v] (= :svg v)) v368_l1319)))


(def v371_l1328 (kind/doc #'pj/draft->plan))


(def v372_l1330 (def draft1 (pj/draft (pj/lay-point tiny :x :y))))


(def v373_l1332 (pj/plan? (pj/draft->plan draft1)))


(deftest t374_l1334 (is (true? v373_l1332)))


(def v375_l1336 (kind/doc #'pj/draft->membrane))


(def v376_l1338 (pj/membrane? (pj/draft->membrane draft1)))


(deftest t377_l1340 (is (true? v376_l1338)))


(def v378_l1342 (kind/doc #'pj/draft->plot))


(def v379_l1344 (first (pj/draft->plot draft1 :svg {})))


(deftest t380_l1346 (is ((fn [v] (= :svg v)) v379_l1344)))


(def v382_l1350 (kind/doc #'pj/config))


(def v383_l1352 (pj/config))


(deftest t384_l1354 (is ((fn [m] (map? m)) v383_l1352)))


(def v385_l1356 (kind/doc #'pj/set-config!))


(def v386_l1358 (kind/doc #'pj/with-config))


(def
 v387_l1360
 (pj/with-config {:color-values :pastel1} (:color-values (pj/config))))


(deftest t388_l1363 (is ((fn [p] (= :pastel1 p)) v387_l1360)))


(def
 v390_l1370
 (pj/with-config
  {:theme {:bg "#1a1a2e"}}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   pj/plot)))


(deftest
 t391_l1375
 (is
  ((fn [v] (boolean (re-find #"rgb\(26,26,46\)" (str v)))) v390_l1370)))


(def v393_l1385 (kind/doc #'pj/config-key-docs))


(def v394_l1387 (count pj/config-key-docs))


(deftest t395_l1389 (is ((fn [n] (= 46 n)) v394_l1387)))


(def v396_l1391 (kind/doc #'pj/plot-option-docs))


(def v397_l1393 (count pj/plot-option-docs))


(deftest t398_l1395 (is ((fn [n] (= 16 n)) v397_l1393)))


(def v399_l1397 (kind/doc #'pj/layer-mapping-docs))


(def v400_l1399 (count pj/layer-mapping-docs))


(deftest t401_l1401 (is ((fn [n] (= 57 n)) v400_l1399)))


(def v403_l1407 (kind/doc #'pj/panel-aesthetic-docs))


(def v404_l1409 (keys pj/panel-aesthetic-docs))


(deftest
 t405_l1411
 (is ((fn [ks] (= #{:col :row} (set ks))) v404_l1409)))


(def v407_l1415 (kind/doc #'pj/aesthetic-roles))


(def
 v408_l1417
 (select-keys (pj/aesthetic-roles) [:x :color :group :col]))


(deftest
 t409_l1419
 (is
  ((fn
    [m]
    (=
     {:x :positional,
      :color :appearance,
      :group :grouping,
      :col :panel}
     m))
   v408_l1417)))


(def v411_l1427 (kind/doc #'pj/aesthetic-scales))


(def v412_l1429 (first pj/aesthetic-scales))


(deftest
 t413_l1431
 (is
  ((fn
    [m]
    (and
     (= :x (:aesthetic m))
     (= [:linear :log :categorical] (:types m))))
   v412_l1429)))


(def v415_l1437 (kind/doc #'pj/compound-key-aesthetics))


(def v416_l1439 (pj/compound-key-aesthetics))


(deftest
 t417_l1441
 (is ((fn [s] (= #{:group :col :row} s)) v416_l1439)))


(def v419_l1446 (kind/doc #'pj/shape-palette))


(def v420_l1448 (pj/shape-palette))


(deftest
 t421_l1450
 (is
  ((fn [syms] (and (seq syms) (every? (set (pj/shape-symbols)) syms)))
   v420_l1448)))


(def v423_l1455 (kind/doc #'pj/layer-type-lookup))


(def v424_l1457 (pj/layer-type-lookup :smooth))


(deftest
 t425_l1459
 (is
  ((fn [m] (and (= :line (:mark m)) (= :loess (:stat m)))) v424_l1457)))


(def v426_l1462 (kind/doc #'pj/registered-layer-types))


(def v427_l1464 (count (pj/registered-layer-types)))


(deftest t428_l1466 (is ((fn [n] (= 26 n)) v427_l1464)))


(def v429_l1468 (first (pj/registered-layer-types)))


(deftest
 t430_l1470
 (is
  ((fn [[k m]] (and (keyword? k) (some? (:mark m)) (some? (:stat m))))
   v429_l1468)))


(def v432_l1478 (kind/doc #'pj/stat-doc))


(def v433_l1480 (pj/stat-doc :linear-model))


(deftest t434_l1482 (is ((fn [s] (string? s)) v433_l1480)))


(def v435_l1484 (kind/doc #'pj/mark-doc))


(def v436_l1486 (pj/mark-doc :point))


(deftest t437_l1488 (is ((fn [s] (string? s)) v436_l1486)))


(def v438_l1490 (kind/doc #'pj/position-doc))


(def v439_l1492 (pj/position-doc :dodge))


(deftest t440_l1494 (is ((fn [s] (string? s)) v439_l1492)))


(def v441_l1496 (kind/doc #'pj/scale-doc))


(def v442_l1498 (pj/scale-doc :linear))


(deftest t443_l1500 (is ((fn [s] (string? s)) v442_l1498)))


(def v444_l1502 (kind/doc #'pj/coord-doc))


(def v445_l1504 (pj/coord-doc :cartesian))


(deftest t446_l1506 (is ((fn [s] (string? s)) v445_l1504)))


(def v447_l1508 (kind/doc #'pj/membrane-mark-doc))


(def v448_l1510 (pj/membrane-mark-doc :point))


(deftest t449_l1512 (is ((fn [s] (string? s)) v448_l1510)))


(def v451_l1516 (kind/doc #'pj/save))


(def
 v453_l1520
 (let
  [path (str (java.io.File/createTempFile "plotje-example" ".svg"))]
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/save path {:title "Iris Export"}))
  (.contains (slurp path) "<svg")))


(deftest t454_l1526 (is (true? v453_l1520)))


(def
 v456_l1532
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
    (mapv (fn* [p1__78840#] (bit-and p1__78840# 255)) (vec bs))))))


(deftest
 t457_l1541
 (is ((fn [bs] (= [137 80 78 71 13 10 26 10] bs)) v456_l1532)))


(def
 v459_l1546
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
    (mapv (fn* [p1__78841#] (bit-and p1__78841# 255)) (vec bs))))))


(deftest t460_l1555 (is ((fn [bs] (= [137 80 78 71] bs)) v459_l1546)))


(def v462_l1568 (kind/doc #'pj/overlay))


(def
 v464_l1573
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort)
  (pj/lay-bar :tax :cohort)
  pj/overlay
  pj/svg-summary
  :panels))


(deftest t465_l1580 (is ((fn [n] (= 1 n)) v464_l1573)))


(def v466_l1582 (kind/doc #'pj/facet-grid))


(def
 v468_l1587
 (let
  [tips-pose (pj/lay-point (rdatasets/reshape2-tips) :total-bill :tip)]
  (=
   (pj/facet-grid tips-pose :smoker :sex)
   (pj/facet tips-pose {:col :smoker, :row :sex}))))


(deftest t469_l1591 (is (true? v468_l1587)))


(def v470_l1593 (kind/doc #'pj/cross))


(def
 v472_l1599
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
 t473_l1606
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
   v472_l1599)))


(def
 v475_l1616
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:color :species})
  (pj/matrix
   [:sepal-length :petal-length]
   [:sepal-width :petal-width])))


(deftest
 t476_l1621
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:panels s)) (= 600 (:points s)))))
   v475_l1616)))


(def v477_l1625 (kind/doc #'pj/layer-option-docs))


(def v479_l1629 (identical? pj/layer-option-docs pj/layer-mapping-docs))


(deftest t480_l1631 (is (true? v479_l1629)))
