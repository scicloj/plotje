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


(def
 v32_l215
 (def
  opening-times
  {:time (map (fn [hour] (java.time.LocalTime/of hour 0)) [9 12 15]),
   :visitors [12 30 25]}))


(def v33_l219 (pj/lay-point opening-times :time :visitors))


(deftest
 t34_l221
 (is
  ((fn
    [v]
    (and
     (=
      ["09:00" "12:00" "15:00"]
      (-> v pj/plan :panels first :x-ticks :labels))
     (re-find #"holds LocalTime" (with-out-str (pj/plan v)))
     (re-find
      #"holds Duration"
      (with-out-str
       (pj/plan
        (pj/lay-point
         {:wait
          (map
           (fn* [p1__82565#] (java.time.Duration/ofMinutes p1__82565#))
           [5 10 20]),
          :visitors [12 30 25]}
         :wait
         :visitors))))))
   v33_l219)))


(def v36_l242 (-> categorical (pj/lay-point :v :v {:color :k})))


(deftest
 t37_l245
 (is
  ((fn [v] (= 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v36_l242)))


(def v39_l252 (-> numerical (pj/lay-point :v :v {:color :k})))


(deftest
 t40_l255
 (is
  ((fn [v] (< 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v39_l252)))


(def
 v42_l265
 (->
  {:k ["a" "b" "c" "d"], :v [10 20 30 40], :warmth [7 30 12 21]}
  (pj/lay-bar :k :v {:color :warmth})))


(deftest
 t43_l268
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
   v42_l265)))


(def
 v45_l312
 (defn
  inferred-mark
  "The mark a pose is drawn with when no layer type is named."
  [pose]
  (-> pose pj/plan :panels first :layers first :mark)))


(def
 v46_l323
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
 t47_l332
 (is
  ((fn
    [ds]
    (=
     [:bar :bar :rect :line :boxplot :boxplot :point]
     (vec (:mark ds))))
   v46_l323)))


(deftest
 t48_l336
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
   v46_l323)))


(def v50_l355 (pj/pose temporal :k :v))


(deftest
 t51_l357
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v50_l355)))


(def
 v53_l365
 (def
  readings
  {:batch ["a" "a" "a" "a" "b" "b" "b" "c" "c"],
   :reading [3 5 4 6 8 9 7 2 6]}))


(def v54_l369 (pj/pose readings :batch :reading))


(deftest
 t55_l371
 (is ((fn [v] (= :boxplot (inferred-mark v))) v54_l369)))


(def v57_l377 (pj/pose readings :batch))


(deftest
 t58_l379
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
   v57_l377)))


(deftest
 t60_l397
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
   v57_l377)))


(def
 v62_l420
 (try
  (-> numerical (pj/lay-boxplot :k :v) pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t63_l426
 (is ((fn [m] (re-find #"requires a categorical column" m)) v62_l420)))


(def v65_l433 (-> readings (pj/lay-boxplot :batch :reading)))


(deftest
 t66_l436
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v65_l433)))


(deftest
 t68_l448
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
        [p1__82566#]
        (re-find #"requires a categorical" (message p1__82566# :n :m)))
       [pj/lay-violin pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (nil? (message pj/lay-violin :m :c))
      (every?
       (fn*
        [p1__82567#]
        (re-find
         #"requires a categorical :x"
         (message p1__82567# :m :c)))
       [pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (every?
       (fn*
        [p1__82568#]
        (re-find #"requires a numeric column" (message p1__82568# :c)))
       [pj/lay-histogram pj/lay-density])
      (every?
       (fn*
        [p1__82569#]
        (re-find
         #"requires a numeric column"
         (message p1__82569# :c :m)))
       [pj/lay-smooth pj/lay-density-2d pj/lay-contour pj/lay-tile]))))
   v65_l433)))


(def
 v70_l474
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue {:x-type :categorical})))


(deftest
 t71_l477
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["2020" "2021" "2023"] (vec (:labels ticks))))))
   v70_l474)))


(def
 v73_l491
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue)))


(deftest
 t74_l494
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
      (= ["2020" "2021" "2022" "2023"] (vec (:labels ticks)))
      (= 1 (groups {:color :year}))
      (= 4 (groups {:color :year, :color-type :categorical})))))
   v73_l491)))


(def
 v76_l531
 (try
  (->
   {:species ["setosa" "versicolor"], :count [50 50]}
   (pj/lay-point :species :count {:x-type :numerical})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t77_l538
 (is ((fn [m] (re-find #"which holds categorical values" m)) v76_l531)))


(def
 v79_l549
 (->
  {:time [1700000000000 1700003600000 1700007200000 1700010800000],
   :level [3 5 4 6]}
  tc/dataset
  (tc/map-columns
   :time
   [:time]
   (fn* [p1__82570#] (java.time.Instant/ofEpochMilli p1__82570#)))
  (pj/lay-line :time :level)))


(deftest
 t80_l555
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (every?
       (fn* [p1__82571#] (re-matches #"\d\d:\d\d" p1__82571#))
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
   v79_l549)))


(def v82_l595 (-> numerical (pj/lay-point :k :v) (pj/scale :x :log)))


(deftest
 t83_l599
 (is
  ((fn [v] (= :log (-> v pj/plan :panels first :x-scale :type)))
   v82_l595)))


(def
 v85_l611
 (try
  (->
   numerical
   (pj/lay-point :k :v)
   (pj/scale :x :categorical)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t86_l619
 (is
  ((fn [m] (re-find #"set :x-type or :y-type to :categorical" m))
   v85_l611)))


(def
 v88_l625
 (try
  (-> categorical (pj/lay-point :k :v) (pj/scale :x :log) pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t89_l633
 (is ((fn [m] (re-find #"requires numeric data" m)) v88_l625)))


(def
 v91_l641
 (-> categorical (pj/lay-point :k :v) (pj/scale :x :linear)))


(deftest
 t92_l645
 (is
  ((fn
    [v]
    (=
     (pj/svg-summary v)
     (pj/svg-summary (-> categorical (pj/lay-point :k :v)))))
   v91_l641)))
