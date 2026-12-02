(ns
 plotje-book.edge-cases-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [tablecloth.api :as tc]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [fastmath.random :as rng]
  [java-time.api :as jt]
  [tech.v3.datatype.datetime :as dt-dt]
  [tech.v3.datatype :as dtype]
  [clojure.test :refer [deftest is]]))


(def
 v3_l31
 (def with-missing {:x [1 2 nil 4 5 nil 7], :y [3 nil 5 6 nil 8 9]}))


(def v4_l35 (-> with-missing (pj/lay-point :x :y)))


(deftest
 t5_l38
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:points s)))))
   v4_l35)))


(def
 v7_l47
 (def
  with-infinity
  {:x [1 2 3 4 5],
   :y
   [10.0 Double/POSITIVE_INFINITY 30.0 Double/NEGATIVE_INFINITY 50.0]}))


(def v8_l51 (-> with-infinity (pj/lay-point :x :y)))


(deftest
 t9_l54
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 3 (:points s))
      (not (clojure.string/includes? (str v) "NaN")))))
   v8_l51)))


(def v11_l62 (-> {:x [3], :y [7]} (pj/lay-point :x :y)))


(deftest
 t12_l65
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 1 (:points s)))))
   v11_l62)))


(def
 v14_l74
 (->
  {:x [1 10], :y [5 50]}
  (pj/lay-point :x :y)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t15_l78
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:points s)) (zero? (:lines s)))))
   v14_l74)))


(def
 v17_l86
 (->
  {:x [1 5 10], :y [5 25 50]}
  (pj/lay-point :x :y)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t18_l90
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (= 1 (:lines s)))))
   v17_l86)))


(def v20_l98 (-> {:x [5 5 5 5 5], :y [1 2 3 4 5]} (pj/lay-point :x :y)))


(deftest
 t21_l101
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 5 (:points s)))))
   v20_l98)))


(def
 v23_l109
 (-> {:x [1 2 3 4 5], :y [3 3 3 3 3]} (pj/lay-point :x :y)))


(deftest
 t24_l112
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 5 (:points s)))))
   v23_l109)))


(def
 v26_l121
 (-> {:x [-5 -3 0 3 5], :y [-2 4 0 -4 2]} (pj/lay-point :x :y)))


(deftest
 t27_l124
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 5 (:points s)))))
   v26_l121)))


(def
 v29_l130
 (->
  {:x [1000000.0 2000000.0 3000000.0], :y [1.0E9 2.0E9 3.0E9]}
  (pj/lay-point :x :y)))


(deftest
 t30_l133
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:points s)))))
   v29_l130)))


(def
 v32_l139
 (->
  {:x [0.001 0.002 0.003], :y [1.0E-4 2.0E-4 3.0E-4]}
  (pj/lay-point :x :y)))


(deftest
 t33_l142
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 3 (:points s)))))
   v32_l139)))


(def
 v35_l150
 (def
  large-data
  (let
   [r (rng/rng :jdk 42)]
   {:x (repeatedly 1000 (fn* [] (rng/drandom r))),
    :y (repeatedly 1000 (fn* [] (rng/drandom r))),
    :group (repeatedly 1000 (fn* [] ([:a :b :c] (rng/irandom r 3))))})))


(def v36_l156 (-> large-data (pj/lay-point :x :y {:color :group})))


(deftest
 t37_l159
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 1000 (:points s)))))
   v36_l156)))


(def
 v39_l167
 (->
  (let
   [r (rng/rng :jdk 99)]
   {:category
    (map
     (fn* [p1__115921#] (keyword (str "cat-" p1__115921#)))
     (range 12)),
    :value (repeatedly 12 (fn* [] (+ 10 (rng/irandom r 90))))})
  (pj/lay-bar :category :value)))


(deftest
 t40_l172
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 12 (:polygons s)))))
   v39_l167)))


(def
 v42_l180
 (->
  (rdatasets/datasets-iris)
  (tc/map-columns :sepal-ratio [:sepal-length :sepal-width] /)
  (pj/lay-point :sepal-length :sepal-ratio {:color :species})
  (pj/options {:title "Sepal Length/Width Ratio"})))


(deftest
 t43_l185
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 150 (:points s)))))
   v42_l180)))


(def
 v45_l193
 (->
  (rdatasets/datasets-iris)
  (tc/select-rows
   (fn* [p1__115922#] (= "setosa" (p1__115922# :species))))
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :linear-model})
  (pj/options {:title "Setosa Only"})))


(deftest
 t46_l199
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 50 (:points s)) (= 1 (:lines s)))))
   v45_l193)))


(def
 v48_l209
 (->
  {:category ["a" "b" "c"], :count [10 20 15]}
  (pj/lay-bar :category :count {:position :stack})))


(deftest
 t49_l213
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v48_l209)))


(def
 v51_l220
 (->
  {:x ["a" "b" "a"], :g ["g1" "g1" "g2"]}
  (pj/lay-bar :x {:color :g})))


(deftest
 t52_l224
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v51_l220)))


(def
 v54_l231
 (->
  {:x ["a" "a" "b" "b" "b"], :g ["g1" "g2" "g1" "g1" "g1"]}
  (pj/lay-bar :x {:position :fill, :color :g})))


(deftest
 t55_l235
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v54_l231)))


(def
 v57_l241
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:dx 0.1, :dy -0.05})))


(deftest
 t58_l244
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v57_l241)))


(def
 v60_l251
 (->
  {:x [1 2 3], :y [2 4 5]}
  (pj/lay-point :x :y)
  (pj/lay-smooth {:stat :linear-model, :confidence-band true})))


(deftest
 t61_l255
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (= 1 (:lines s)))))
   v60_l251)))


(def
 v63_l263
 (->
  (let
   [r (rng/rng :jdk 55)]
   {:x (range 10), :y (repeatedly 10 (fn* [] (rng/irandom r 20)))})
  (pj/lay-area :x :y {:position :stack})))


(deftest
 t64_l268
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v63_l263)))


(def
 v66_l274
 (->
  {:x [1 10 100 1000 10000], :y [2 20 200 2000 20000]}
  (pj/lay-point :x :y)
  (pj/scale :x :log)
  (pj/scale :y :log)))


(deftest
 t67_l280
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 5 (:points s)) (= 1 (:panels s)))))
   v66_l274)))


(def
 v69_l286
 (->
  {:x [0.001 0.01 0.1 1 10 100], :y [1 2 3 4 5 6]}
  (pj/lay-point :x :y)
  (pj/scale :x :log)))


(deftest
 t70_l291
 (is ((fn [v] (= 6 (:points (pj/svg-summary v)))) v69_l286)))


(def
 v72_l298
 (->
  {:x [0 -1 1 10 100], :y [1 2 3 4 5]}
  (pj/lay-point :x :y)
  (pj/scale :x :log)))


(deftest
 t73_l302
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v72_l298)))


(def
 v75_l309
 (->
  {:x [1 2 3], :y [4 5 6], :c [5 5 5]}
  (pj/lay-point :x :y {:color :c})))


(deftest
 t76_l312
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v75_l309)))


(def
 v78_l316
 (->
  {:x (range 20),
   :y (map (fn* [p1__115923#] (- p1__115923# 10)) (range 20)),
   :val (map (fn* [p1__115924#] (- p1__115924# 10.0)) (range 20))}
  (pj/lay-point :x :y {:color :val})
  (pj/options {:color-range :diverging, :color-midpoint 0})))


(deftest
 t79_l322
 (is ((fn [v] (= 20 (:points (pj/svg-summary v)))) v78_l316)))


(def
 v81_l326
 (->
  {:date [(jt/local-date 2025 1 1) (jt/local-date 2025 1 2)],
   :val [10 20]}
  (pj/lay-point :date :val)))


(deftest
 t82_l331
 (is ((fn [v] (= 2 (:points (pj/svg-summary v)))) v81_l326)))


(def
 v84_l338
 (->
  {:time
   (dt-dt/plus-temporal-amount
    (dtype/const-reader (jt/local-date-time 2025 3 15 8 0) 24)
    (map (fn* [p1__115925#] (* (long p1__115925#) 15)) (range 24))
    :minutes),
   :value
   (map
    (fn* [p1__115926#] (+ 18.0 (* 4.0 (Math/sin (* p1__115926# 0.3)))))
    (range 24))}
  (pj/lay-line :time :value)
  pj/lay-point))


(deftest
 t85_l345
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 24 (:points s))
      (= 1 (:lines s))
      (some
       (fn* [p1__115927#] (re-find #"^\d\d:\d\d$" p1__115927#))
       (:texts s)))))
   v84_l338)))


(def
 v87_l356
 (->
  {:time
   (dt-dt/plus-temporal-amount
    (dtype/const-reader (jt/instant 1750003200000) 12)
    (range 12)
    :hours),
   :temp
   (map
    (fn* [p1__115928#] (+ 20.0 (* 5.0 (Math/sin (* p1__115928# 0.5)))))
    (range 12))}
  (pj/lay-line :time :temp)
  pj/lay-point))


(deftest
 t88_l363
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 12 (:points s))
      (= 1 (:lines s))
      (some
       (fn* [p1__115929#] (re-find #":\d\d" p1__115929#))
       (:texts s)))))
   v87_l356)))


(def
 v90_l372
 (->
  {:date
   (dt-dt/plus-temporal-amount
    (dtype/const-reader (jt/local-date 2020 1 1) 20)
    (map (fn* [p1__115930#] (* (long p1__115930#) 120)) (range 20))
    :days),
   :value
   (map
    (fn* [p1__115931#] (+ 100 (* 50 (Math/sin (* p1__115931# 0.4)))))
    (range 20))}
  (pj/lay-line :date :value)
  pj/lay-point))


(deftest
 t91_l379
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 20 (:points s))
      (= 1 (:lines s))
      (some
       (fn* [p1__115932#] (re-find #"^20\d\d$" p1__115932#))
       (:texts s)))))
   v90_l372)))


(def
 v93_l386
 (->
  (let
   [r (rng/rng :jdk 12)]
   {:cat (map (fn* [p1__115933#] (str "cat-" p1__115933#)) (range 12)),
    :val (repeatedly 12 (fn* [] (rng/irandom r 100)))})
  (pj/lay-bar :cat :val)
  (pj/coord :polar)))


(deftest
 t94_l392
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v93_l386)))


(def
 v96_l400
 (->
  {:x [1 10 100 1000], :y [2 4 8 16]}
  (pj/lay-point :x :y)
  (pj/scale :x :log)
  (pj/coord :flip)))


(deftest
 t97_l405
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v) panel (first (:panels plan))]
     (and
      (= 4 (:points (pj/svg-summary v)))
      (= :flip (:coord panel))
      (= {:type :log} (:y-scale panel))
      (= {:type :linear} (:x-scale panel)))))
   v96_l400)))


(def
 v99_l418
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/scale :y {:domain [0 6]})))


(deftest
 t100_l422
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v) panel (first (:panels plan))]
     (= [0 6] (:y-domain panel))))
   v99_l418)))


(def
 v102_l436
 (->
  {:x [1 2 3], :y [1 2 3], :n [0 5 10]}
  (pj/lay-point :x :y {:size :n})
  (pj/scale :size {:from-zero true})))


(deftest
 t103_l440
 (is ((fn [v] (= 2 (count (:sizes (pj/svg-summary v))))) v102_l436)))


(def
 v105_l453
 (->
  {:x [1 2 3], :y [1 2 3], :n [-5 5 10]}
  (pj/lay-point :x :y {:size :n})
  (pj/scale :size {:from-zero true})))


(deftest
 t106_l457
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 3 (:points s))
      (= [5.656854249492381 8.0] (vec (:sizes s))))))
   v105_l453)))


(def
 v108_l473
 (->
  {:x [1 2 3], :y [1 2 3], :n [5 5 5]}
  (pj/lay-point :x :y {:size :n})))


(deftest
 t109_l476
 (is
  ((fn [v] (= [6.242640687119286] (vec (:sizes (pj/svg-summary v)))))
   v108_l473)))


(def
 v111_l484
 (->
  {:x [1 2 3], :y [1 2 3], :n [1 5 10]}
  (pj/lay-point :x :y {:size :n})
  (pj/scale :size {:range [8 2]})))


(deftest
 t112_l488
 (is
  ((fn
    [v]
    (let
     [ms (->> v pj/plan :size-legend :entries (mapv :magnitude))]
     (and (= 2.0 (last ms)) (apply > ms))))
   v111_l484)))


(def
 v114_l501
 (->
  {:x (range 100), :y (range 0 10 0.1)}
  (pj/lay-point :x :y)
  (pj/coord :fixed)))


(deftest
 t115_l505
 (is ((fn [v] (= 100 (:points (pj/svg-summary v)))) v114_l501)))


(def
 v117_l516
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:color :species})
  (pj/facet
   {:col {:x [:sepal-length :sepal-width :petal-length]},
    :row {:y [:sepal-length :sepal-width :petal-length]}})))


(deftest
 t118_l521
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      texts
      (:texts s)
      col-label?
      (fn* [p1__115934#] (re-find #"sepal|petal" p1__115934#))]
     (and
      (= 9 (:panels s))
      (=
       {"sepal length" 2, "sepal width" 2, "petal length" 2}
       (frequencies (filter col-label? texts)))
      (=
       3
       (count
        (filter
         (fn*
          [p1__115935#]
          (=
           [:bar]
           (mapv
            :mark
            (:layers (first (:panels (:plan p1__115935#)))))))
         (:sub-plots (pj/plan v))))))))
   v117_l516)))


(def
 v120_l536
 (try
  (-> {:x [1 2 3], :y [4 5 6]} (pj/lay-point :nonexistent :y) pj/plot)
  (catch Exception e (ex-message e))))


(deftest t121_l543 (is ((fn [m] (string? m)) v120_l536)))


(def
 v123_l547
 (try
  (->
   {:x [1 2 3], :y [4 5 6]}
   (pj/lay-point :x :y {:color :bogus})
   pj/plot)
  (catch Exception e (ex-message e))))


(deftest t124_l554 (is ((fn [m] (string? m)) v123_l547)))


(def
 v126_l565
 (try
  (->
   (tc/dataset {:fitted [1 2 3], :residual [1 2 3]})
   (pj/lay-point :fitted :residual)
   (pj/lay-text
    {:data (tc/dataset {:x [1 2 3], :y [1 2 3], :text [:a :b :c]})})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t127_l575
 (is
  ((fn
    [m]
    (and
     (string? m)
     (re-find #"lay-text" m)
     (re-find #"absent from this layer's :data" m)
     (re-find #"on the layer call" m)))
   v126_l565)))


(def
 v129_l584
 (try
  (->
   {:x [1 2 3], :y [4 5 6]}
   (pj/lay-line :x :y)
   (pj/coord :polar)
   pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t130_l592
 (is ((fn [m] (re-find #"not supported with polar" m)) v129_l584)))


(def
 v132_l596
 (try
  (->
   {:x [1 2 3]}
   (pj/pose :x)
   (pj/lay {:mark :boxplot, :stat :bin})
   pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t133_l604
 (is ((fn [m] (re-find #"must contain :boxes" m)) v132_l596)))


(def
 v135_l616
 (try
  (->
   (rdatasets/ggplot2-mpg)
   (pj/arrange [{:x :displ, :y :hwy} {:x :displ, :y :cty}])
   (pj/lay-point :cty :hwy)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t136_l624
 (is
  ((fn
    [m]
    (and
     (re-find
      #"pj/lay-point names :cty on :x, and no panel draws it"
      m)
     (re-find #"pj/arrange" m)))
   v135_l616)))


(def
 v138_l632
 (try
  (-> {:x [1 2 3], :y [4 5 6]} (pj/lay-histogram :x :y))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t139_l638
 (is
  ((fn
    [m]
    (re-find #"lay-histogram draws from one column, and was given" m))
   v138_l632)))


(def
 v141_l645
 (pj/lay-histogram (rdatasets/datasets-iris) {:y :sepal-length}))


(deftest
 t142_l647
 (is
  ((fn
    [v]
    (and
     (= :flip (:coord (first (:panels (pj/plan v)))))
     (=
      [:rect]
      (->>
       (pj/lay-bar {:x ["a" "b"], :y [1 2]} :x :y)
       pj/plan
       :panels
       first
       :layers
       (mapv :mark)))))
   v141_l645)))
