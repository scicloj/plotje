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


(def v7_l52 (kind/doc #'pj/pose))


(def
 v9_l56
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point))


(deftest
 t10_l60
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v9_l56)))


(def
 v12_l66
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length, :y :sepal-width})
  pj/lay-point))


(deftest
 t13_l70
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v12_l66)))


(def
 v15_l76
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t16_l81
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v15_l76)))


(def v18_l89 (pj/pose [1 4 1 5 6 2 3 3 3 2 4 5 1 2 3 4]))


(deftest
 t19_l91
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v18_l89)))


(def v20_l95 (kind/doc #'pj/with-data))


(def
 v22_l101
 (def
  scatter-template
  (-> (pj/pose nil {:x :x, :y :y, :color :group}) pj/lay-point)))


(def v23_l105 (-> scatter-template (pj/with-data tiny)))


(deftest
 t24_l108
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v23_l105)))


(def v26_l112 (kind/doc #'pj/lay))


(def
 v28_l120
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay :point)))


(deftest
 t29_l124
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v28_l120)))


(def v31_l135 (kind/doc #'pj/lay-point))


(def
 v32_l137
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})))


(deftest
 t33_l140
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s)))) v32_l137)))


(def v34_l143 (kind/doc #'pj/lay-line))


(def
 v35_l145
 (def
  wave
  {:x (range 30),
   :y
   (map (fn* [p1__86197#] (Math/sin (* p1__86197# 0.3))) (range 30))}))


(def v36_l148 (-> wave (pj/lay-line :x :y)))


(deftest
 t37_l151
 (is ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:lines s)))) v36_l148)))


(def v38_l154 (kind/doc #'pj/lay-histogram))


(def
 v39_l156
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t40_l159
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v39_l156)))


(def
 v42_l166
 (pj/lay-histogram
  (rdatasets/datasets-iris)
  {:x [:sepal-length :sepal-width], :bins 20}))


(deftest
 t43_l169
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v42_l166)))


(def v44_l173 (kind/doc #'pj/lay-bar))


(def v45_l175 (-> (rdatasets/datasets-iris) (pj/lay-bar :species)))


(deftest
 t46_l178
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v45_l175)))


(def
 v48_l183
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :stack, :color :species})))


(deftest
 t49_l186
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v48_l183)))


(def
 v51_l191
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :fill, :color :species})))


(deftest
 t52_l194
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v51_l191)))


(def v54_l200 (-> sales (pj/lay-bar :product :revenue)))


(deftest
 t55_l203
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v54_l200)))


(def v57_l209 (-> sales (pj/lay-bar :product :revenue {:stat :count})))


(deftest
 t58_l212
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v57_l209)))


(def
 v60_l219
 (->
  {:hour [9 10 11], :sales [3 5 4]}
  (pj/lay-bar :hour :sales {:x-type :categorical})))


(deftest
 t61_l222
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v60_l219)))


(def v63_l229 (-> sales (pj/lay-bar :revenue :product)))


(deftest
 t64_l232
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v63_l229)))


(def
 v66_l238
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar {:y :day, :color :smoker, :position :stack})))


(deftest
 t67_l241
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
   v66_l238)))


(def
 v69_l267
 (-> sales (pj/lay-bar :product :revenue {:bar-width 0.4})))


(deftest
 t70_l270
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s)))) v69_l267)))


(def
 v72_l277
 (-> {:x [1 2 3 4 5], :y [10 20 15 30 25]} (pj/lay-bar :x :y)))


(deftest
 t73_l280
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v72_l277)))


(def
 v75_l287
 (->
  {:x [1 2 3 4 5], :y [10 20 15 30 25]}
  (pj/lay-bar :x :y {:bar-width 0.3})))


(deftest
 t76_l290
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v75_l287)))


(def
 v78_l295
 (->
  {:month
   (mapv
    (fn* [p1__86198#] (.toInstant p1__86198#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-01T00:00:00.000-00:00"
     #inst "2024-03-01T00:00:00.000-00:00"]),
   :revenue [120 180 150]}
  (pj/lay-bar :month :revenue)))


(deftest
 t79_l299
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v78_l295)))


(def v80_l302 (kind/doc #'pj/lay-smooth))


(def
 v82_l306
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t83_l310
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v82_l306)))


(def
 v84_l314
 (->
  (let
   [r (rng/rng :jdk 42) xs (vec (range 50))]
   {:x xs,
    :y
    (mapv
     (fn*
      [p1__86199#]
      (+
       (Math/sin (* p1__86199# 0.2))
       (* 0.3 (- (rng/drandom r) 0.5))))
     xs)})
  (pj/lay-point :x :y)
  (pj/lay-smooth {:bandwidth 0.2})))


(deftest
 t85_l323
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 50 (:points s)) (= 1 (:lines s)))))
   v84_l314)))


(def v86_l327 (kind/doc #'pj/lay-density))


(def
 v87_l329
 (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length)))


(deftest
 t88_l332
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v87_l329)))


(def v89_l335 (kind/doc #'pj/lay-area))


(def v90_l337 (-> wave (pj/lay-area :x :y)))


(deftest
 t91_l340
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v90_l337)))


(def
 v93_l345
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
 t94_l352
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s)))) v93_l345)))


(def v95_l355 (kind/doc #'pj/lay-text))


(def
 v96_l357
 (->
  {:x [1 2 3 4], :y [4 7 5 8], :name ["A" "B" "C" "D"]}
  (pj/lay-text :x :y {:text :name})))


(deftest
 t97_l360
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (every? (set (:texts s)) ["A" "B" "C" "D"])))
   v96_l357)))


(def v98_l363 (kind/doc #'pj/lay-label))


(def
 v99_l365
 (->
  {:x [1 2 3 4], :y [4 7 5 8], :name ["A" "B" "C" "D"]}
  (pj/lay-point :x :y {:size 5})
  (pj/lay-label {:text :name})))


(deftest
 t100_l369
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 4 (:points s))
      (every? (set (:texts s)) ["A" "B" "C" "D"]))))
   v99_l365)))


(def v101_l373 (kind/doc #'pj/lay-boxplot))


(def
 v102_l375
 (-> (rdatasets/datasets-iris) (pj/lay-boxplot :species :sepal-width)))


(deftest
 t103_l378
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:polygons s)) (pos? (:lines s)))))
   v102_l375)))


(def v104_l382 (kind/doc #'pj/lay-violin))


(def
 v105_l384
 (-> (rdatasets/reshape2-tips) (pj/lay-violin :day :total-bill)))


(deftest
 t106_l387
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 4 (:polygons s))))
   v105_l384)))


(def v107_l390 (kind/doc #'pj/lay-errorbar))


(def
 v108_l392
 (->
  measurements
  (pj/lay-point :treatment :mean)
  (pj/lay-errorbar {:y-min :ci-lo, :y-max :ci-hi})))


(deftest
 t109_l396
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 12 (:lines s)))))
   v108_l392)))


(def v110_l400 (kind/doc #'pj/lay-lollipop))


(def v111_l402 (-> sales (pj/lay-lollipop :product :revenue)))


(deftest
 t112_l405
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 4 (:lines s)))))
   v111_l402)))


(def v113_l409 (kind/doc #'pj/lay-tile))


(def
 v114_l411
 (->
  (rdatasets/datasets-iris)
  (pj/lay-tile :sepal-length :sepal-width)))


(deftest
 t115_l414
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v114_l411)))


(def v116_l417 (kind/doc #'pj/lay-density-2d))


(def
 v117_l419
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density-2d :sepal-length :sepal-width)))


(deftest
 t118_l422
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v117_l419)))


(def v119_l425 (kind/doc #'pj/lay-contour))


(def
 v120_l427
 (->
  (rdatasets/datasets-iris)
  (pj/lay-contour :sepal-length :sepal-width)))


(deftest
 t121_l430
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:lines s)))) v120_l427)))


(def v122_l433 (kind/doc #'pj/lay-ridgeline))


(def
 v123_l435
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length)))


(deftest
 t124_l438
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v123_l435)))


(def v125_l441 (kind/doc #'pj/lay-rug))


(def
 v126_l443
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rug {:side :both})))


(deftest
 t127_l447
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 300 (:lines s)))) v126_l443)))


(def v128_l450 (kind/doc #'pj/lay-step))


(def v129_l452 (-> tiny (pj/lay-step :x :y) pj/lay-point))


(deftest
 t130_l456
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 5 (:points s)) (= 1 (:lines s)))))
   v129_l452)))


(def v131_l460 (kind/doc #'pj/lay-summary))


(def
 v132_l462
 (-> (rdatasets/datasets-iris) (pj/lay-summary :species :sepal-length)))


(deftest
 t133_l465
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (= 3 (:lines s)))))
   v132_l462)))


(def v134_l469 (kind/doc #'pj/lay-interval-h))


(def
 v135_l471
 (->
  {:start
   (mapv
    (fn* [p1__86200#] (.toInstant p1__86200#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-03-01T00:00:00.000-00:00"
     #inst "2024-05-01T00:00:00.000-00:00"]),
   :end
   (mapv
    (fn* [p1__86201#] (.toInstant p1__86201#))
    [#inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-06-01T00:00:00.000-00:00"
     #inst "2024-08-01T00:00:00.000-00:00"]),
   :task ["Design" "Build" "Test"]}
  (pj/lay-interval-h :start :task {:x-end :end})))


(deftest
 t136_l476
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s))))
   v135_l471)))


(def v137_l479 (kind/doc #'pj/lay-segment))


(def
 v138_l481
 (->
  {:x0 [1 2 4], :y0 [1 3 2], :x1 [3 3 5], :y1 [2 1 4]}
  (pj/lay-segment :x0 :y0 {:x-end :x1, :y-end :y1, :arrow :end})))


(deftest
 t139_l484
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:lines s)) (= 3 (:polygons s)))))
   v138_l481)))


(def
 v141_l549
 (try
  (->
   measurements
   (pj/lay-point :treatment :mean)
   (pj/lay-errorbar {:y-min 0.5, :y-max 1.5})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t142_l555
 (is
  ((fn
    [msg]
    (and
     (re-find #"lay-errorbar :y-min 0.5 is not a column" msg)
     (re-find #"one bound per row" msg)
     (re-find #"pj/lay-band-h" msg)))
   v141_l549)))


(def
 v144_l564
 (try
  (->
   measurements
   (pj/lay-point :treatment :mean)
   (pj/lay-errorbar {:y-min :ci-lo})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t145_l570
 (is
  ((fn
    [msg]
    (and
     (re-find #"requires :y-min and :y-max columns" msg)
     (re-find #"got :y-min alone" msg)))
   v144_l564)))


(def v146_l574 (kind/doc #'pj/lay-rule-v))


(def
 v147_l576
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-v {:x-intercept 6.0})))


(deftest
 t148_l580
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v147_l576)))


(def
 v150_l587
 (->
  {:date
   (mapv
    (fn* [p1__86202#] (.toInstant p1__86202#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-08-01T00:00:00.000-00:00"]),
   :value [3 5 9]}
  (pj/lay-line :date :value)
  (pj/lay-rule-v
   {:x-intercept (java.time.LocalDate/parse "2024-06-01"),
    :color "#c0392b"})))


(deftest
 t151_l593
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 2 (:lines s)))))
   v150_l587)))


(def v152_l597 (kind/doc #'pj/lay-rule-h))


(def
 v153_l599
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t154_l603
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v153_l599)))


(def v155_l607 (kind/doc #'pj/lay-band-v))


(def
 v156_l609
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5})))


(deftest
 t157_l613
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v156_l609)))


(def v158_l616 (kind/doc #'pj/lay-band-h))


(def
 v159_l618
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-h {:y-min 2.5, :y-max 3.5})))


(deftest
 t160_l622
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v159_l618)))


(def v162_l627 (kind/doc #'pj/coord))


(def
 v164_l631
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t165_l635
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:polygons s))))
   v164_l631)))


(def
 v167_l640
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :polar)))


(deftest
 t168_l644
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v167_l640)))


(def v169_l647 (kind/doc #'pj/scale))


(def
 v171_l651
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :x :log)))


(deftest
 t172_l655
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v171_l651)))


(def
 v174_l660
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :x {:domain [3 9]})))


(deftest
 t175_l664
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v174_l660)))


(def
 v177_l670
 (->
  {:user [:a :b :c], :n [10 100 1000]}
  (pj/lay-point :user :n {:size :n, :x-type :categorical})
  (pj/scale :size :log)))


(deftest
 t178_l674
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v177_l670)))


(def
 v180_l680
 (->
  {:user [:a :b :c], :n [10 100 1000]}
  (pj/lay-point :user :n {:size :n, :x-type :categorical})
  (pj/scale :size {:range [3 16], :by :area, :from-zero true})))


(deftest
 t181_l684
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
   v180_l680)))


(def
 v183_l695
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:shape :species})
  (pj/scale
   :shape
   {:domain ["virginica" "versicolor" "setosa"],
    :values [:cross :plus :diamond]})))


(deftest
 t184_l700
 (is
  ((fn
    [v]
    (=
     [["virginica" :cross] ["versicolor" :plus] ["setosa" :diamond]]
     (mapv
      (juxt :label :shape)
      (:entries (:shape-legend (pj/plan v))))))
   v183_l695)))


(def v185_l706 (kind/doc #'pj/shape-symbols))


(def v186_l708 (pj/shape-symbols))


(deftest
 t187_l710
 (is ((fn [syms] (and (seq syms) (every? keyword? syms))) v186_l708)))


(def
 v189_l715
 (->
  (for [d (range 1 8)] {:day d, :v (mod d 3)})
  (pj/lay-point :day :v)
  (pj/scale
   :x
   {:type :linear,
    :breaks [1 2 3 4 5 6 7],
    :tick-labels ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]})))


(deftest
 t190_l721
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Sun"])))
   v189_l715)))


(def v192_l727 (kind/doc #'pj/facet))


(def
 v193_l729
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/facet :species)))


(deftest
 t194_l733
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:panels s)) (= 150 (:points s)))))
   v193_l729)))


(def
 v196_l740
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/facet :class {:cols 4})))


(deftest
 t197_l744
 (is
  ((fn
    [v]
    (and (= {:cols 4} (:layout v)) (= 7 (:panels (pj/svg-summary v)))))
   v196_l740)))


(def
 v199_l750
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-point :total-bill :tip {:color :sex})
  (pj/facet {:col :smoker, :row :sex})))


(deftest
 t200_l754
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:panels s)) (= 244 (:points s)))))
   v199_l750)))


(def v202_l760 (kind/doc #'pj/matrix))


(def
 v203_l762
 (pj/matrix
  (rdatasets/datasets-iris)
  [:sepal-length :sepal-width :petal-length]))


(deftest
 t204_l764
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
   v203_l762)))


(def v206_l771 (kind/doc #'pj/arrange))


(def
 v207_l773
 (pj/arrange
  [(->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species}))
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :petal-length :petal-width {:color :species}))]
  {:cols 2, :height 250}))


(deftest
 t208_l779
 (is
  ((fn
    [v]
    (and
     (pj/pose? v)
     (= 2 (:panels (pj/svg-summary v)))
     (= [0.0 0.0 600.0 250.0] (:canvas (pj/frames v)))))
   v207_l773)))


(def
 v210_l793
 (->
  (rdatasets/datasets-iris)
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point {:color :species})
  (pj/lay-smooth :sepal-length :sepal-width)))


(deftest
 t211_l799
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 300 (:points s)) (= 1 (:lines s)))))
   v210_l793)))


(def v212_l804 (kind/doc #'pj/marginal))


(def
 v213_l806
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :top)))


(deftest
 t214_l810
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 150 (:points s)))))
   v213_l806)))


(def
 v216_l817
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :top :histogram {:size 0.3})))


(deftest
 t217_l821
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 150 (:points s)) (= 9 (:polygons s)))))
   v216_l817)))


(def
 v219_l829
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/marginal :right)))


(deftest
 t220_l833
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      panels
      (mapv
       (fn* [p1__86203#] (-> p1__86203# :plan :panels first))
       (:sub-plots (pj/plan v)))]
     (and
      (= 2 (:panels s))
      (= 150 (:points s))
      (= (:y-domain (first panels)) (:y-domain (second panels))))))
   v219_l829)))


(def v222_l848 (kind/doc #'pj/plot))


(def v224_l853 (-> tiny (pj/lay-point :x :y)))


(deftest
 t225_l856
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:points s)))) v224_l853)))


(def
 v227_l863
 (pj/plot {:height [150 160 170 175], :weight [50 60 72 78]}))


(deftest
 t228_l866
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 4 (:points s)))))
   v227_l863)))


(def v229_l870 (kind/doc #'pj/options))


(def
 v231_l874
 (->
  tiny
  (pj/lay-point :x :y)
  (pj/options
   {:width 400, :height 200, :title "Twice as wide as tall"})))


(deftest
 t232_l878
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (== 400 (:width s))
      (== 200 (:height s))
      (some #{"Twice as wide as tall"} (:texts s)))))
   v231_l874)))


(def v234_l885 (kind/doc #'pj/pose?))


(def v236_l889 (pj/pose? (-> tiny (pj/pose :x :y) pj/lay-point)))


(deftest t237_l893 (is (true? v236_l889)))


(def v238_l895 (kind/doc #'pj/plan?))


(def v240_l899 (pj/plan? (pj/plan (pj/lay-point tiny :x :y))))


(deftest t241_l901 (is (true? v240_l899)))


(def v242_l903 (kind/doc #'pj/leaf-plan?))


(def v244_l909 (pj/leaf-plan? (pj/plan (pj/lay-point tiny :x :y))))


(deftest
 t245_l911
 (is
  ((fn
    [v]
    (let
     [faceted (pj/plan (pj/facet (pj/lay-point tiny :x :y) :group))]
     (and
      (true? v)
      (pj/leaf-plan? faceted)
      (= 2 (count (:panels faceted))))))
   v244_l909)))


(def v246_l918 (kind/doc #'pj/composite-plan?))


(def
 v248_l924
 (pj/composite-plan?
  (pj/plan
   (pj/arrange [(pj/lay-point tiny :x :y) (pj/lay-point tiny :x :y)]))))


(deftest
 t249_l928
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
   v248_l924)))


(def v250_l939 (kind/doc #'pj/draft?))


(def v252_l944 (pj/draft? (pj/draft (pj/lay-point tiny :x :y))))


(deftest t253_l946 (is (true? v252_l944)))


(def v254_l948 (kind/doc #'pj/leaf-draft?))


(def v256_l953 (pj/leaf-draft? (pj/draft (pj/lay-point tiny :x :y))))


(deftest t257_l955 (is (true? v256_l953)))


(def v258_l957 (kind/doc #'pj/composite-draft?))


(def
 v260_l963
 (pj/composite-draft?
  (pj/draft
   (pj/arrange [(pj/lay-point tiny :x :y) (pj/lay-point tiny :x :y)]))))


(deftest t261_l967 (is (true? v260_l963)))


(def v262_l969 (kind/doc #'pj/plan-layer?))


(def
 v264_l973
 (pj/plan-layer?
  (first
   (:layers (first (:panels (pj/plan (pj/lay-point tiny :x :y))))))))


(deftest t265_l975 (is (true? v264_l973)))


(def v266_l977 (kind/doc #'pj/layer-type?))


(def v268_l981 (pj/layer-type? (pj/layer-type-lookup :point)))


(deftest t269_l983 (is (true? v268_l981)))


(def v270_l985 (kind/doc #'pj/membrane?))


(def v272_l990 (pj/membrane? (pj/membrane (pj/lay-point tiny :x :y))))


(deftest t273_l992 (is (true? v272_l990)))


(def v274_l994 (kind/doc #'pj/series-mapping?))


(def
 v276_l999
 [(pj/series-mapping? [:revenue :cost]) (pj/series-mapping? :revenue)])


(deftest t277_l1002 (is ((fn [v] (= [true false] v)) v276_l999)))


(def v278_l1004 (kind/doc #'pj/series-mapping))


(def
 v280_l1009
 (pj/series-mapping {:series [:revenue :cost], :as :measure}))


(deftest
 t281_l1011
 (is
  ((fn [m] (= {:cols [:revenue :cost], :as :measure} m)) v280_l1009)))


(def v283_l1015 (kind/doc #'pj/draft))


(def
 v285_l1022
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  pj/draft
  kind/pprint))


(deftest
 t286_l1028
 (is
  ((fn
    [d]
    (and
     (pj/leaf-draft? d)
     (= 1 (count (:layers d)))
     (= :point (:mark (first (:layers d))))))
   v285_l1022)))


(def v287_l1032 (kind/doc #'pj/plan))


(def v289_l1036 (def plan1 (-> tiny (pj/lay-point :x :y) pj/plan)))


(def v290_l1040 plan1)


(deftest
 t291_l1042
 (is
  ((fn [m] (and (= 600 (:width m)) (= "x" (:x-label m)))) v290_l1040)))


(def v292_l1045 (kind/doc #'pj/frames))


(def v294_l1051 (-> plan1 pj/frames kind/pprint))


(deftest
 t295_l1055
 (is
  ((fn
    [m]
    (and
     (= [0.0 0.0 600.0 400.0] (:canvas m))
     (= 1 (count (:panels m)))
     (true? (-> m :panels first :invertible?))
     (= 4 (count (-> m :panels first :frames :drawing-area)))))
   v294_l1051)))


(def
 v297_l1075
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
    (fn* [p1__86204#] (-> p1__86204# :frames :panel-box))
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
    (fn* [p1__86205#] (vec (keys (:frames p1__86205#))))
    (:panels f))}))


(deftest
 t298_l1090
 (is
  ((fn
    [m]
    (and
     (= [0.0 0.0 700.0 300.0] (:canvas m))
     (= 2 (count (:panel-boxes m)))
     (apply not= (map first (:panel-boxes m)))
     (true? (:every-box-inside-the-canvas m))
     (every?
      (fn* [p1__86206#] (= [:panel-box :drawing-area] p1__86206#))
      (:panel-rectangle-keys m))))
   v297_l1075)))


(def v300_l1104 (kind/doc #'pj/to-drawing))


(def v301_l1106 (pj/to-drawing (-> plan1 pj/frames :panels first) 2 5))


(deftest t302_l1112 (is ((fn [v] (= 2 (count v))) v301_l1106)))


(def v303_l1114 (kind/doc #'pj/to-data))


(def
 v305_l1118
 (pj/to-drawing
  (-> plan1 pj/frames :panels first)
  {:x [2 3], :y [5 6]}))


(deftest
 t306_l1124
 (is
  ((fn
    [ds]
    (and
     (= [:x :y] (vec (tc/column-names ds)))
     (= 2 (tc/row-count ds))))
   v305_l1118)))


(def
 v308_l1129
 (let
  [panel (-> plan1 pj/frames :panels first)]
  (->>
   (pj/to-drawing panel 2 5)
   (apply pj/to-data panel)
   (mapv (fn* [p1__86207#] (Math/round (double p1__86207#)))))))


(deftest t309_l1137 (is ((fn [v] (= [2 5] v)) v308_l1129)))


(def
 v311_l1144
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
 t312_l1153
 (is ((fn [m] (= "versicolor" (:back m))) v311_l1144)))


(def v313_l1155 (kind/doc #'pj/svg-summary))


(def
 v314_l1157
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  pj/svg-summary))


(deftest
 t315_l1161
 (is ((fn [m] (and (= 1 (:panels m)) (= 150 (:points m)))) v314_l1157)))


(def v316_l1164 (kind/doc #'pj/valid-pose?))


(def v317_l1166 (pj/valid-pose? (pj/lay-point tiny :x :y)))


(deftest t318_l1168 (is (true? v317_l1166)))


(def v319_l1170 (kind/doc #'pj/explain-pose))


(def v320_l1172 (pj/explain-pose (pj/lay-point tiny :x :y)))


(deftest t321_l1174 (is (nil? v320_l1172)))


(def v322_l1176 (kind/doc #'pj/valid-plan?))


(def v323_l1178 (pj/valid-plan? plan1))


(deftest t324_l1180 (is (true? v323_l1178)))


(def v325_l1182 (kind/doc #'pj/explain-plan))


(def v326_l1184 (pj/explain-plan plan1))


(deftest t327_l1186 (is (nil? v326_l1184)))


(def v329_l1203 (kind/doc #'pj/membrane))


(def
 v331_l1213
 (let
  [m (pj/membrane (pj/lay-point tiny :x :y))]
  {:membrane? (pj/membrane? m),
   :width (membrane.ui/width m),
   :height (membrane.ui/height m),
   :record-keys (sort (filter keyword? (keys m)))}))


(deftest
 t332_l1219
 (is
  ((fn
    [info]
    (and
     (:membrane? info)
     (= 600 (:width info))
     (= 400 (:height info))
     (= [:drawables :height :width] (:record-keys info))))
   v331_l1213)))


(def v333_l1225 (kind/doc #'pj/->pose))


(def v335_l1232 (pj/pose? (pj/->pose tiny)))


(deftest t336_l1234 (is (true? v335_l1232)))


(def v337_l1236 (kind/doc #'pj/infer-mapping))


(def
 v339_l1242
 (->
  {:height [150 160 170], :weight [50 60 72]}
  pj/->pose
  pj/infer-mapping
  :mapping))


(deftest
 t340_l1247
 (is
  ((fn
    [m]
    (and
     (= {:x :height, :y :weight} m)
     (=
      m
      (->
       {:height [150 160 170], :weight [50 60 72]}
       pj/->pose
       pj/elaborate
       :mapping))))
   v339_l1242)))


(def
 v342_l1259
 (let
  [built (pj/lay-point tiny :x :y)]
  [(:mapping built) (:mapping (pj/infer-mapping built))]))


(deftest
 t343_l1263
 (is
  ((fn
    [v]
    (and
     (= [nil nil] v)
     (= {:x :y} (:mapping (pj/infer-mapping (pj/pose tiny {:x :y}))))))
   v342_l1259)))


(def
 v345_l1271
 (-> tiny (pj/lay-point {:y :y}) pj/infer-mapping :mapping))


(deftest t346_l1276 (is ((fn [m] (= {:x :x} m)) v345_l1271)))


(def
 v348_l1281
 (-> tiny (pj/pose {:color :group}) pj/infer-mapping :mapping))


(deftest
 t349_l1286
 (is ((fn [m] (= {:x :x, :y :y, :color :group} m)) v348_l1281)))


(def v350_l1288 (kind/doc #'pj/elaborate))


(def v352_l1295 (-> tiny (pj/pose :x :y) pj/elaborate :layers))


(deftest
 t353_l1300
 (is ((fn [layers] (= [{:layer-type :point}] layers)) v352_l1295)))


(def
 v355_l1304
 (let [built (pj/lay-point tiny :x :y)] (= built (pj/elaborate built))))


(deftest t356_l1307 (is (true? v355_l1304)))


(def v357_l1309 (kind/doc #'pj/pose->draft))


(def
 v359_l1315
 (pj/leaf-draft? (pj/pose->draft (pj/lay-point tiny :x :y))))


(deftest t360_l1318 (is (true? v359_l1315)))


(def v361_l1320 (kind/doc #'pj/plan->membrane))


(def v362_l1322 (def m1 (pj/plan->membrane plan1)))


(def v363_l1324 (pj/membrane? m1))


(deftest t364_l1326 (is (true? v363_l1324)))


(def v365_l1328 (kind/doc #'pj/valid-membrane?))


(def v366_l1330 (pj/valid-membrane? m1))


(deftest t367_l1332 (is (true? v366_l1330)))


(def v368_l1334 (kind/doc #'pj/explain-membrane))


(def v369_l1336 (pj/explain-membrane m1))


(deftest t370_l1338 (is (nil? v369_l1336)))


(def v371_l1340 (kind/doc #'pj/membrane->plot))


(def v372_l1342 (first (pj/membrane->plot m1 :svg {})))


(deftest t373_l1344 (is ((fn [v] (= :svg v)) v372_l1342)))


(def v374_l1346 (kind/doc #'pj/plan->plot))


(def v375_l1348 (first (pj/plan->plot plan1 :svg {})))


(deftest t376_l1350 (is ((fn [v] (= :svg v)) v375_l1348)))


(def v378_l1357 (kind/doc #'pj/draft->plan))


(def v379_l1359 (def draft1 (pj/draft (pj/lay-point tiny :x :y))))


(def v380_l1361 (pj/plan? (pj/draft->plan draft1)))


(deftest t381_l1363 (is (true? v380_l1361)))


(def v382_l1365 (kind/doc #'pj/draft->membrane))


(def v383_l1367 (pj/membrane? (pj/draft->membrane draft1)))


(deftest t384_l1369 (is (true? v383_l1367)))


(def v385_l1371 (kind/doc #'pj/draft->plot))


(def v386_l1373 (first (pj/draft->plot draft1 :svg {})))


(deftest t387_l1375 (is ((fn [v] (= :svg v)) v386_l1373)))


(def v389_l1379 (kind/doc #'pj/config))


(def v390_l1381 (pj/config))


(deftest t391_l1383 (is ((fn [m] (map? m)) v390_l1381)))


(def v392_l1385 (kind/doc #'pj/set-config!))


(def v393_l1387 (kind/doc #'pj/with-config))


(def
 v394_l1389
 (pj/with-config {:color-values :pastel1} (:color-values (pj/config))))


(deftest t395_l1392 (is ((fn [p] (= :pastel1 p)) v394_l1389)))


(def
 v397_l1399
 (pj/with-config
  {:theme {:bg "#1a1a2e"}}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   pj/plot)))


(deftest
 t398_l1404
 (is
  ((fn [v] (boolean (re-find #"rgb\(26,26,46\)" (str v)))) v397_l1399)))


(def v400_l1414 (kind/doc #'pj/config-key-docs))


(def v401_l1416 (count pj/config-key-docs))


(deftest t402_l1418 (is ((fn [n] (= 46 n)) v401_l1416)))


(def v403_l1420 (kind/doc #'pj/plot-option-docs))


(def v404_l1422 (count pj/plot-option-docs))


(deftest t405_l1424 (is ((fn [n] (= 16 n)) v404_l1422)))


(def v406_l1426 (kind/doc #'pj/layer-mapping-docs))


(def v407_l1428 (count pj/layer-mapping-docs))


(deftest t408_l1430 (is ((fn [n] (= 57 n)) v407_l1428)))


(def v410_l1436 (kind/doc #'pj/panel-aesthetic-docs))


(def v411_l1438 (keys pj/panel-aesthetic-docs))


(deftest
 t412_l1440
 (is ((fn [ks] (= #{:col :row} (set ks))) v411_l1438)))


(def v414_l1444 (kind/doc #'pj/aesthetic-roles))


(def
 v415_l1446
 (select-keys (pj/aesthetic-roles) [:x :color :group :col]))


(deftest
 t416_l1448
 (is
  ((fn
    [m]
    (=
     {:x :positional,
      :color :appearance,
      :group :grouping,
      :col :panel}
     m))
   v415_l1446)))


(def v418_l1456 (kind/doc #'pj/aesthetic-scales))


(def v419_l1458 (first pj/aesthetic-scales))


(deftest
 t420_l1460
 (is
  ((fn
    [m]
    (and
     (= :x (:aesthetic m))
     (= [:linear :log :categorical] (:types m))))
   v419_l1458)))


(def v422_l1466 (kind/doc #'pj/compound-key-aesthetics))


(def v423_l1468 (pj/compound-key-aesthetics))


(deftest
 t424_l1470
 (is ((fn [s] (= #{:group :col :row} s)) v423_l1468)))


(def v426_l1477 (kind/doc #'pj/dtype-column-types))


(def
 v427_l1479
 (->>
  pj/dtype-column-types
  (filter (fn* [p1__86208#] (= [:object] (:dtypes p1__86208#))))
  first))


(deftest
 t428_l1483
 (is
  ((fn
    [row]
    (=
     {:general-type nil,
      :dtypes [:object],
      :column-type :categorical,
      :warns true}
     row))
   v427_l1479)))


(def v430_l1491 (kind/doc #'pj/column-type))


(def
 v431_l1493
 (pj/column-type
  {:year [2020 2021 2023], :revenue [10 20 40]}
  {:x :year, :x-type :categorical}
  :x))


(deftest t432_l1497 (is ((fn [t] (= :categorical t)) v431_l1493)))


(def v434_l1502 (kind/doc #'pj/shape-palette))


(def v435_l1504 (pj/shape-palette))


(deftest
 t436_l1506
 (is
  ((fn [syms] (and (seq syms) (every? (set (pj/shape-symbols)) syms)))
   v435_l1504)))


(def v438_l1511 (kind/doc #'pj/layer-type-lookup))


(def v439_l1513 (pj/layer-type-lookup :smooth))


(deftest
 t440_l1515
 (is
  ((fn [m] (and (= :line (:mark m)) (= :loess (:stat m)))) v439_l1513)))


(def v441_l1518 (kind/doc #'pj/registered-layer-types))


(def v442_l1520 (count (pj/registered-layer-types)))


(deftest t443_l1522 (is ((fn [n] (= 26 n)) v442_l1520)))


(def v444_l1524 (first (pj/registered-layer-types)))


(deftest
 t445_l1526
 (is
  ((fn [[k m]] (and (keyword? k) (some? (:mark m)) (some? (:stat m))))
   v444_l1524)))


(def v447_l1534 (kind/doc #'pj/stat-doc))


(def v448_l1536 (pj/stat-doc :linear-model))


(deftest t449_l1538 (is ((fn [s] (string? s)) v448_l1536)))


(def v450_l1540 (kind/doc #'pj/mark-doc))


(def v451_l1542 (pj/mark-doc :point))


(deftest t452_l1544 (is ((fn [s] (string? s)) v451_l1542)))


(def v453_l1546 (kind/doc #'pj/position-doc))


(def v454_l1548 (pj/position-doc :dodge))


(deftest t455_l1550 (is ((fn [s] (string? s)) v454_l1548)))


(def v456_l1552 (kind/doc #'pj/scale-doc))


(def v457_l1554 (pj/scale-doc :linear))


(deftest t458_l1556 (is ((fn [s] (string? s)) v457_l1554)))


(def v459_l1558 (kind/doc #'pj/coord-doc))


(def v460_l1560 (pj/coord-doc :cartesian))


(deftest t461_l1562 (is ((fn [s] (string? s)) v460_l1560)))


(def v462_l1564 (kind/doc #'pj/membrane-mark-doc))


(def v463_l1566 (pj/membrane-mark-doc :point))


(deftest t464_l1568 (is ((fn [s] (string? s)) v463_l1566)))


(def v466_l1572 (kind/doc #'pj/save))


(def
 v468_l1576
 (let
  [path (str (java.io.File/createTempFile "plotje-example" ".svg"))]
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/save path {:title "Iris Export"}))
  (.contains (slurp path) "<svg")))


(deftest t469_l1582 (is (true? v468_l1576)))


(def
 v471_l1588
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
    (mapv (fn* [p1__86209#] (bit-and p1__86209# 255)) (vec bs))))))


(deftest
 t472_l1597
 (is ((fn [bs] (= [137 80 78 71 13 10 26 10] bs)) v471_l1588)))


(def
 v474_l1602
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
    (mapv (fn* [p1__86210#] (bit-and p1__86210# 255)) (vec bs))))))


(deftest t475_l1611 (is ((fn [bs] (= [137 80 78 71] bs)) v474_l1602)))


(def v477_l1624 (kind/doc #'pj/overlay))


(def
 v479_l1629
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort)
  (pj/lay-bar :tax :cohort)
  pj/overlay
  pj/svg-summary
  :panels))


(deftest t480_l1636 (is ((fn [n] (= 1 n)) v479_l1629)))


(def v481_l1638 (kind/doc #'pj/facet-grid))


(def
 v483_l1643
 (let
  [tips-pose (pj/lay-point (rdatasets/reshape2-tips) :total-bill :tip)]
  (=
   (pj/facet-grid tips-pose :smoker :sex)
   (pj/facet tips-pose {:col :smoker, :row :sex}))))


(deftest t484_l1647 (is (true? v483_l1643)))


(def v485_l1649 (kind/doc #'pj/cross))


(def
 v487_l1655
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
 t488_l1662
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
   v487_l1655)))


(def
 v490_l1672
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:color :species})
  (pj/matrix
   [:sepal-length :petal-length]
   [:sepal-width :petal-width])))


(deftest
 t491_l1677
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:panels s)) (= 600 (:points s)))))
   v490_l1672)))


(def v492_l1681 (kind/doc #'pj/layer-option-docs))


(def v494_l1685 (identical? pj/layer-option-docs pj/layer-mapping-docs))


(deftest t495_l1687 (is (true? v494_l1685)))
