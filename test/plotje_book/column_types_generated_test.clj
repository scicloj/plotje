(ns
 plotje-book.column-types-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [tablecloth.api :as tc]
  [tablecloth.column.api :as tcc]
  [clojure.test :refer [deftest is]]))


(def v3_l45 (def numerical {:k [1 2 3 4], :v [10 20 30 40]}))


(def v4_l48 (def categorical {:k ["a" "b" "c" "d"], :v [10 20 30 40]}))


(def
 v5_l51
 (def
  temporal
  {:k
   [(java.time.LocalDate/parse "2026-01-15")
    (java.time.LocalDate/parse "2026-02-15")
    (java.time.LocalDate/parse "2026-03-15")
    (java.time.LocalDate/parse "2026-04-15")],
   :v [10 20 30 40]}))


(def
 v7_l61
 (def ratios {:k [(/ 1 3) (/ 2 3) (/ 4 3) (/ 5 3)], :v [10 20 30 40]}))


(def
 v9_l67
 (tc/dataset
  (for
   [[label d]
    [["numerical" numerical]
     ["categorical" categorical]
     ["temporal" temporal]
     ["ratios" ratios]]]
   {:dataset label, :datatype (tcc/typeof (:k (tc/dataset d)))})))


(deftest
 t10_l75
 (is
  ((fn
    [ds]
    (=
     [:int64 :string :packed-local-date :object]
     (vec (:datatype ds))))
   v9_l67)))


(def v12_l83 (-> ratios (pj/lay-point :k :v)))


(deftest
 t13_l86
 (is
  ((fn
    [v]
    (false? (:categorical? (-> v pj/plan :panels first :x-ticks))))
   v12_l83)))


(def v15_l99 (-> numerical (pj/lay-point :k :v)))


(deftest
 t16_l102
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (contains? (set (:labels ticks)) "2"))))
   v15_l99)))


(def v18_l115 (-> categorical (pj/lay-point :k :v)))


(deftest
 t19_l118
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["a" "b" "c" "d"] (vec (:labels ticks))))))
   v18_l115)))


(deftest
 t21_l130
 (is
  ((fn
    [_]
    (=
     ["c" "a" "b"]
     (->
      {:k ["b" "a"], :v [1 2]}
      (pj/pose :k :v)
      (pj/lay-point {:data {:k ["c" "a"], :v [3 4]}})
      pj/lay-point
      pj/plan
      :panels
      first
      :x-domain)))
   v18_l115)))


(def
 v23_l147
 (->
  numerical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 2, :y 1.5, :text "a value of 1.5"})))


(deftest
 t24_l151
 (is
  ((fn
    [v]
    (let
     [with
      (-> v pj/plan :panels first :y-domain)
      without
      (->
       numerical
       (pj/lay-point :k :v)
       pj/plan
       :panels
       first
       :y-domain)]
     (and (< (first with) (first without)) (< (first with) 1.5))))
   v23_l147)))


(def
 v26_l172
 (->
  categorical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 1.5, :y 25, :text "between a and b"})))


(deftest
 t27_l176
 (is
  ((fn
    [v]
    (let
     [panel
      (-> v pj/frames :panels first)
      at
      (fn [c] (first (pj/to-drawing panel c 25)))]
     (and
      (= ["a" "b" "c" "d"] (-> v pj/plan :panels first :x-domain))
      (< (abs (- (at 1.5) (/ (+ (at "a") (at "b")) 2.0))) 1.0E-9))))
   v26_l172)))


(def v29_l197 (-> temporal (pj/lay-point :k :v)))


(deftest
 t30_l200
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (some
       (fn [l] (re-find #"^[A-Z][a-z]{2}-\d\d$" l))
       (:labels ticks)))))
   v29_l197)))


(def v32_l215 (-> categorical (pj/lay-point :v :v {:color :k})))


(deftest
 t33_l218
 (is
  ((fn [v] (= 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v32_l215)))


(def v35_l225 (-> numerical (pj/lay-point :v :v {:color :k})))


(deftest
 t36_l228
 (is
  ((fn [v] (< 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v35_l225)))


(def
 v38_l238
 (->
  {:k ["a" "b" "c" "d"], :v [10 20 30 40], :warmth [7 30 12 21]}
  (pj/lay-bar :k :v {:color :warmth})))


(deftest
 t39_l241
 (is
  ((fn
    [v]
    (let
     [colors
      (-> v pj/plan :panels first :layers first :groups first :colors)
      lightness
      (fn [c] (reduce + (take 3 c)))]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= 4 (count (distinct colors)))
      (> (lightness (nth colors 1)) (lightness (nth colors 3))))))
   v38_l238)))


(def
 v41_l285
 (defn
  inferred-mark
  "The mark a pose is drawn with when no layer type is named."
  [pose]
  (-> pose pj/plan :panels first :layers first :mark)))


(def
 v42_l296
 (tc/dataset
  [{:x-column "numerical",
    :y-column "none",
    :mark (inferred-mark (pj/pose numerical :k))}
   {:x-column "temporal",
    :y-column "none",
    :mark (inferred-mark (pj/pose temporal :k))}
   {:x-column "categorical",
    :y-column "none",
    :mark (inferred-mark (pj/pose categorical :k))}
   {:x-column "temporal",
    :y-column "numerical",
    :mark (inferred-mark (pj/pose temporal :k :v))}
   {:x-column "categorical",
    :y-column "numerical",
    :mark (inferred-mark (pj/pose categorical :k :v))}
   {:x-column "numerical",
    :y-column "categorical",
    :mark (inferred-mark (pj/pose categorical :v :k))}
   {:x-column "numerical",
    :y-column "numerical",
    :mark (inferred-mark (pj/pose numerical :k :v))}]))


(deftest
 t43_l305
 (is
  ((fn
    [ds]
    (=
     [:bar :bar :rect :line :boxplot :boxplot :point]
     (vec (:mark ds))))
   v42_l296)))


(deftest
 t44_l309
 (is
  ((fn
    [_]
    (and
     (=
      0
      (->
       {:a [1 2], :b [1 2], :c [1 2], :d [1 2]}
       pj/pose
       pj/svg-summary
       :panels))
     (=
      1
      (->
       {:a [1 2], :b [1 2], :c [1 2]}
       pj/pose
       pj/svg-summary
       :panels))))
   v42_l296)))


(def v46_l328 (pj/pose temporal :k :v))


(deftest
 t47_l330
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v46_l328)))


(def
 v49_l338
 (def
  readings
  {:batch ["a" "a" "a" "a" "b" "b" "b" "c" "c"],
   :reading [3 5 4 6 8 9 7 2 6]}))


(def v50_l342 (pj/pose readings :batch :reading))


(deftest
 t51_l344
 (is ((fn [v] (= :boxplot (inferred-mark v))) v50_l342)))


(def v53_l350 (pj/pose readings :batch))


(deftest
 t54_l352
 (is
  ((fn
    [v]
    (and
     (= :rect (inferred-mark v))
     (= 3 (:polygons (pj/svg-summary v)))
     (=
      [4 3 2]
      (->>
       (pj/plan v)
       :panels
       first
       :layers
       first
       :groups
       first
       :counts
       (mapv :count)))))
   v53_l350)))


(deftest
 t56_l370
 (is
  ((fn
    [_]
    (let
     [table
      {:n [1 2 3 4],
       :m [2 4 3 5],
       :c ["a" "b" "a" "b"],
       :d ["p" "p" "q" "q"],
       :t (:k temporal),
       :u (reverse (:k temporal))}
      mark
      (fn [x y] (inferred-mark (pj/pose table x y)))]
     (and
      (= [:boxplot :boxplot] [(mark :c :t) (mark :t :c)])
      (=
       [:point :point :point :point]
       [(mark :n :m) (mark :c :d) (mark :t :u) (mark :n :t)]))))
   v53_l350)))


(def
 v58_l393
 (try
  (-> numerical (pj/lay-boxplot :k :v) pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t59_l399
 (is ((fn [m] (re-find #"requires a categorical column" m)) v58_l393)))


(def v61_l406 (-> readings (pj/lay-boxplot :batch :reading)))


(deftest
 t62_l409
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v61_l406)))


(deftest
 t64_l421
 (is
  ((fn
    [_]
    (let
     [table
      {:n [1 2 3 4 5 6],
       :m [2 4 3 5 4 6],
       :c ["a" "a" "a" "b" "b" "b"]}
      message
      (fn
       [lay & args]
       (try
        (pj/plot (apply lay table args))
        nil
        (catch clojure.lang.ExceptionInfo e (ex-message e))))]
     (and
      (every?
       (fn*
        [p1__11196#]
        (re-find #"requires a categorical" (message p1__11196# :n :m)))
       [pj/lay-violin pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (nil? (message pj/lay-violin :m :c))
      (every?
       (fn*
        [p1__11197#]
        (re-find
         #"requires a categorical :x"
         (message p1__11197# :m :c)))
       [pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (every?
       (fn*
        [p1__11198#]
        (re-find #"requires a numeric column" (message p1__11198# :c)))
       [pj/lay-histogram pj/lay-density])
      (every?
       (fn*
        [p1__11199#]
        (re-find
         #"requires a numeric column"
         (message p1__11199# :c :m)))
       [pj/lay-smooth pj/lay-density-2d pj/lay-contour pj/lay-tile]))))
   v61_l406)))


(def
 v66_l447
 (->
  {:year [2020 2021 2022 2023], :revenue [10 20 30 40]}
  (pj/lay-bar :year :revenue {:x-type :categorical})))


(deftest
 t67_l450
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["2020" "2021" "2022" "2023"] (vec (:labels ticks))))))
   v66_l447)))


(def
 v69_l463
 (->
  {:year [2020 2021 2022 2023], :revenue [10 20 30 40]}
  (pj/lay-bar :year :revenue)))


(deftest
 t70_l466
 (is
  ((fn
    [v]
    (let
     [ticks
      (-> v pj/plan :panels first :x-ticks)
      groups
      (fn
       [mapping]
       (->
        {:year [2020 2021 2022 2023], :revenue [10 20 30 40]}
        (pj/lay-point :year :revenue mapping)
        pj/plan
        :panels
        first
        :layers
        first
        :groups
        count))]
     (and
      (false? (:categorical? ticks))
      (contains? (set (:labels ticks)) "2020.5")
      (= 1 (groups {:color :year}))
      (= 4 (groups {:color :year, :color-type :categorical})))))
   v69_l463)))


(def
 v72_l503
 (try
  (->
   {:species ["setosa" "versicolor"], :count [50 50]}
   (pj/lay-point :species :count {:x-type :numerical})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t73_l510
 (is ((fn [m] (re-find #"which holds categorical values" m)) v72_l503)))


(def
 v75_l521
 (->
  {:time [1700000000000 1700003600000 1700007200000 1700010800000],
   :level [3 5 4 6]}
  tc/dataset
  (tc/map-columns
   :time
   [:time]
   (fn* [p1__11200#] (java.time.Instant/ofEpochMilli p1__11200#)))
  (pj/lay-line :time :level)))


(deftest
 t76_l527
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (every?
       (fn* [p1__11201#] (re-matches #"\d\d:\d\d" p1__11201#))
       (:labels ticks))
      (try
       (->
        {:time [1700000000000 1700003600000], :level [3 5]}
        (pj/lay-line :time :level {:x-type :temporal})
        pj/plan)
       false
       (catch
        clojure.lang.ExceptionInfo
        e
        (boolean
         (re-find #"which holds numerical values" (ex-message e))))))))
   v75_l521)))


(def v78_l567 (-> numerical (pj/lay-point :k :v) (pj/scale :x :log)))


(deftest
 t79_l571
 (is
  ((fn [v] (= :log (-> v pj/plan :panels first :x-scale :type)))
   v78_l567)))


(def
 v81_l583
 (try
  (->
   numerical
   (pj/lay-point :k :v)
   (pj/scale :x :categorical)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t82_l591
 (is
  ((fn [m] (re-find #"set :x-type or :y-type to :categorical" m))
   v81_l583)))


(def
 v84_l597
 (try
  (-> categorical (pj/lay-point :k :v) (pj/scale :x :log) pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t85_l605
 (is ((fn [m] (re-find #"requires numeric data" m)) v84_l597)))


(def
 v87_l613
 (-> categorical (pj/lay-point :k :v) (pj/scale :x :linear)))


(deftest
 t88_l617
 (is
  ((fn
    [v]
    (=
     (pj/svg-summary v)
     (pj/svg-summary (-> categorical (pj/lay-point :k :v)))))
   v87_l613)))
