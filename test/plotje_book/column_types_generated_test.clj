(ns
 plotje-book.column-types-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [tablecloth.api :as tc]
  [clojure.string :as str]
  [tablecloth.column.api :as tcc]
  [clojure.test :refer [deftest is]]))


(def v3_l54 (def numerical {:k [1 2 3 4], :v [10 20 30 40]}))


(def v4_l57 (def categorical {:k ["a" "b" "c" "d"], :v [10 20 30 40]}))


(def
 v5_l60
 (def
  temporal
  {:k
   [(java.time.LocalDate/parse "2026-01-15")
    (java.time.LocalDate/parse "2026-02-15")
    (java.time.LocalDate/parse "2026-03-15")
    (java.time.LocalDate/parse "2026-04-15")],
   :v [10 20 30 40]}))


(def
 v7_l70
 (def ratios {:k [(/ 1 3) (/ 2 3) (/ 4 3) (/ 5 3)], :v [10 20 30 40]}))


(def
 v9_l76
 (tc/dataset
  (for
   [[label d]
    [["numerical" numerical]
     ["categorical" categorical]
     ["temporal" temporal]
     ["ratios" ratios]]]
   {:dataset label, :datatype (tcc/typeof (:k (tc/dataset d)))})))


(deftest
 t10_l84
 (is
  ((fn
    [ds]
    (=
     [:int64 :string :packed-local-date :object]
     (vec (:datatype ds))))
   v9_l76)))


(def
 v12_l104
 (tc/dataset
  (for
   [{:keys [general-type dtypes column-type warns]}
    pj/dtype-column-types]
   {:general-type (or general-type "none"),
    :datatypes
    (if
     (= :other dtypes)
     "any other"
     (str/join ", " (map name dtypes))),
    :column-type column-type,
    :warns warns})))


(deftest
 t13_l113
 (is
  ((fn
    [ds]
    (and
     (= (count pj/dtype-column-types) (tc/row-count ds))
     (= "any other" (last (:datatypes ds)))))
   v12_l104)))


(def v15_l129 (-> ratios (pj/lay-point :k :v)))


(deftest
 t16_l132
 (is
  ((fn
    [v]
    (and
     (true? (:categorical? (-> v pj/plan :panels first :x-ticks)))
     (re-find
      #"\(tc/convert-types ds \{:k :float64\}\)"
      (with-out-str (pj/plan v)))))
   v15_l129)))


(def
 v18_l143
 (->
  ratios
  tc/dataset
  (tc/convert-types {:k :float64})
  (pj/lay-point :k :v)))


(deftest
 t19_l148
 (is
  ((fn
    [v]
    (false? (:categorical? (-> v pj/plan :panels first :x-ticks))))
   v18_l143)))


(def
 v21_l170
 (->
  {:x [1 2 3 4], :v [10 20 30 40], :k [1 "b" 2 "d"]}
  (pj/lay-point :x :v {:shape :k})))


(deftest
 t22_l173
 (is
  ((fn
    [v]
    (and
     (= 4 (-> v pj/plan :shape-legend :entries count))
     (= "" (with-out-str (pj/plan v)))
     (= "" (with-out-str (pj/plan (pj/facet v :k))))
     (= "" (with-out-str (pj/plan (pj/lay-text v :x :v {:text :k}))))
     (=
      4
      (->
       (pj/with-config
        {:strict true}
        (pj/plan
         (pj/lay-point
          {:x [1 2 3 4], :v [10 20 30 40], :k [1 "b" 2 "d"]}
          :x
          :v
          {:group :k})))
       :panels
       first
       :layers
       first
       :groups
       count))))
   v21_l170)))


(def
 v24_l202
 (tc/dataset
  (for
   [[label values]
    [["every value nil" [nil nil nil]]
     ["every value NaN" [##NaN ##NaN ##NaN]]
     ["no rows" []]]]
   {:column label,
    :datatype (tcc/typeof (:a (tc/dataset {:a values}))),
    :column-type (pj/column-type {:a values} {:x :a} :x)})))


(deftest
 t25_l210
 (is
  ((fn
    [ds]
    (and
     (= [:boolean :boolean :boolean] (vec (:datatype ds)))
     (=
      [:categorical :categorical :categorical]
      (vec (:column-type ds)))))
   v24_l202)))


(def
 v27_l220
 (->
  {:a [nil nil nil]}
  tc/dataset
  (tc/convert-types {:a :float64})
  (pj/column-type {:x :a} :x)))


(deftest t28_l225 (is ((fn [t] (= :numerical t)) v27_l220)))


(def v30_l234 (-> numerical (pj/lay-point :k :v)))


(deftest
 t31_l237
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (contains? (set (:labels ticks)) "2"))))
   v30_l234)))


(def v33_l250 (-> categorical (pj/lay-point :k :v)))


(deftest
 t34_l253
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["a" "b" "c" "d"] (vec (:labels ticks))))))
   v33_l250)))


(deftest
 t36_l265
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
   v33_l250)))


(def
 v38_l283
 (->
  numerical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 2, :y 1.5, :text "a value of 1.5"})))


(deftest
 t39_l287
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
   v38_l283)))


(def
 v41_l308
 (->
  categorical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 1.5, :y 25, :text "between a and b"})))


(deftest
 t42_l312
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
   v41_l308)))


(def v44_l333 (-> temporal (pj/lay-point :k :v)))


(deftest
 t45_l336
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
   v44_l333)))


(def
 v47_l351
 (def
  opening-times
  {:time (map (fn [hour] (java.time.LocalTime/of hour 0)) [9 12 15]),
   :visitors [12 30 25]}))


(def v48_l355 (pj/lay-point opening-times :time :visitors))


(deftest
 t49_l357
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
           (fn* [p1__11193#] (java.time.Duration/ofMinutes p1__11193#))
           [5 10 20]),
          :visitors [12 30 25]}
         :wait
         :visitors))))))
   v48_l355)))


(def v51_l378 (-> categorical (pj/lay-point :v :v {:color :k})))


(deftest
 t52_l381
 (is
  ((fn [v] (= 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v51_l378)))


(def v54_l388 (-> numerical (pj/lay-point :v :v {:color :k})))


(deftest
 t55_l391
 (is
  ((fn [v] (< 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v54_l388)))


(def
 v57_l401
 (->
  {:k ["a" "b" "c" "d"], :v [10 20 30 40], :warmth [7 30 12 21]}
  (pj/lay-bar :k :v {:color :warmth})))


(deftest
 t58_l404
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
   v57_l401)))


(def
 v60_l448
 (defn
  inferred-layer-type
  "The layer type Plotje chooses for a pose with no layer."
  [pose]
  (-> pose pj/elaborate :layers first :layer-type)))


(def
 v61_l457
 (tc/dataset
  [{:x-column "numerical",
    :y-column "none",
    :layer-type (inferred-layer-type (pj/pose numerical :k))}
   {:x-column "temporal",
    :y-column "none",
    :layer-type (inferred-layer-type (pj/pose temporal :k))}
   {:x-column "categorical",
    :y-column "none",
    :layer-type (inferred-layer-type (pj/pose categorical :k))}
   {:x-column "temporal",
    :y-column "numerical",
    :layer-type (inferred-layer-type (pj/pose temporal :k :v))}
   {:x-column "categorical",
    :y-column "numerical",
    :layer-type (inferred-layer-type (pj/pose categorical :k :v))}
   {:x-column "numerical",
    :y-column "categorical",
    :layer-type (inferred-layer-type (pj/pose categorical :v :k))}
   {:x-column "numerical",
    :y-column "numerical",
    :layer-type (inferred-layer-type (pj/pose numerical :k :v))}]))


(deftest
 t62_l466
 (is
  ((fn
    [ds]
    (=
     [:histogram :histogram :bar :line :boxplot :boxplot :point]
     (vec (:layer-type ds))))
   v61_l457)))


(deftest
 t63_l470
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
   v61_l457)))


(def v65_l489 (pj/pose temporal :k :v))


(deftest
 t66_l491
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v65_l489)))


(def
 v68_l499
 (def
  readings
  {:batch ["a" "a" "a" "a" "b" "b" "b" "c" "c"],
   :reading [3 5 4 6 8 9 7 2 6]}))


(def v69_l503 (pj/pose readings :batch :reading))


(deftest
 t70_l505
 (is ((fn [v] (= :boxplot (inferred-layer-type v))) v69_l503)))


(def v72_l511 (pj/pose readings :batch))


(deftest
 t73_l513
 (is
  ((fn
    [v]
    (and
     (= :bar (inferred-layer-type v))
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
   v72_l511)))


(deftest
 t75_l531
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
      layer-type
      (fn [x y] (inferred-layer-type (pj/pose table x y)))]
     (and
      (= [:boxplot :boxplot] [(layer-type :c :t) (layer-type :t :c)])
      (=
       [:point :point :point :point]
       [(layer-type :n :m)
        (layer-type :c :d)
        (layer-type :t :u)
        (layer-type :n :t)]))))
   v72_l511)))


(def
 v77_l554
 (try
  (-> numerical (pj/lay-boxplot :k :v) pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t78_l560
 (is ((fn [m] (re-find #"requires a categorical column" m)) v77_l554)))


(def v80_l567 (-> readings (pj/lay-boxplot :batch :reading)))


(deftest
 t81_l570
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v80_l567)))


(deftest
 t83_l582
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
        [p1__11194#]
        (re-find #"requires a categorical" (message p1__11194# :n :m)))
       [pj/lay-violin pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (nil? (message pj/lay-violin :m :c))
      (every?
       (fn*
        [p1__11195#]
        (re-find
         #"requires a categorical :x"
         (message p1__11195# :m :c)))
       [pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (every?
       (fn*
        [p1__11196#]
        (re-find #"requires a numeric column" (message p1__11196# :c)))
       [pj/lay-histogram pj/lay-density])
      (every?
       (fn*
        [p1__11197#]
        (re-find
         #"requires a numeric column"
         (message p1__11197# :c :m)))
       [pj/lay-smooth pj/lay-density-2d pj/lay-contour pj/lay-tile]))))
   v80_l567)))


(def
 v85_l611
 (try
  (->
   {:month [1 2 3], :north [4 6 5], :south [nil nil nil]}
   (pj/lay-line :month [:north :south])
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t86_l618
 (is
  ((fn
    [m]
    (and
     (re-find #"reads columns of different Plotje column types" m)
     (re-find #"\(tc/convert-types ds \{:south :float64\}\)" m)))
   v85_l611)))


(def
 v88_l628
 (->
  {:order [1 2 3],
   :planned
   [(java.time.LocalDate/parse "2024-01-01")
    (java.time.LocalDate/parse "2024-02-01")
    (java.time.LocalDate/parse "2024-03-01")],
   :shipped
   [(java.time.Instant/parse "2024-01-15T00:00:00Z")
    (java.time.Instant/parse "2024-02-15T00:00:00Z")
    (java.time.Instant/parse "2024-03-15T00:00:00Z")]}
  (pj/lay-point :order [:planned :shipped])))


(deftest
 t89_l637
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v)]
     (and
      (=
       [:packed-local-date :packed-instant]
       (mapv
        (fn*
         [p1__11198#]
         (tcc/typeof (p1__11198# (tc/dataset (:data v)))))
        [:planned :shipped]))
      (false? (-> plan :panels first :y-ticks :categorical?))
      (= 2 (-> plan :legend :entries count)))))
   v88_l628)))


(def
 v91_l660
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue {:x-type :categorical})))


(deftest
 t92_l663
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["2020" "2021" "2023"] (vec (:labels ticks))))))
   v91_l660)))


(def
 v94_l677
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue)))


(deftest
 t95_l680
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
   v94_l677)))


(def
 v97_l712
 (pj/pose
  {:cylinders [4 4 6 6 8 8], :mileage [30 28 22 21 16 15]}
  {:x :cylinders, :y :mileage, :x-type :categorical}))


(deftest
 t98_l715
 (is
  ((fn
    [v]
    (and
     (= :boxplot (inferred-layer-type v))
     (=
      :point
      (inferred-layer-type
       (pj/pose
        {:cylinders [4 4 6 6 8 8], :mileage [30 28 22 21 16 15]}
        :cylinders
        :mileage)))))
   v97_l712)))


(def
 v100_l729
 (try
  (->
   {:species ["setosa" "versicolor"], :count [50 50]}
   (pj/lay-point :species :count {:x-type :numerical})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t101_l736
 (is
  ((fn [m] (re-find #"whose Plotje column type is categorical" m))
   v100_l729)))


(def
 v103_l747
 (->
  {:time [1700000000000 1700003600000 1700007200000 1700010800000],
   :level [3 5 4 6]}
  tc/dataset
  (tc/map-columns
   :time
   [:time]
   (fn* [p1__11199#] (java.time.Instant/ofEpochMilli p1__11199#)))
  (pj/lay-line :time :level)))


(deftest
 t104_l753
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (every?
       (fn* [p1__11200#] (re-matches #"\d\d:\d\d" p1__11200#))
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
         (re-find
          #"whose Plotje column type is numerical"
          (ex-message e))))))))
   v103_l747)))


(def v106_l780 (-> ratios (pj/lay-point :k :v {:x-type :categorical})))


(deftest
 t107_l783
 (is
  ((fn
    [v]
    (and
     (=
      ["1/3" "2/3" "4/3" "5/3"]
      (-> v pj/plan :panels first :x-ticks :labels vec))
     (= "" (with-out-str (pj/plan v)))
     (some? (pj/with-config {:strict true} (pj/plan v)))))
   v106_l780)))


(def v109_l820 (-> numerical (pj/lay-point :k :v) (pj/scale :x :log)))


(deftest
 t110_l824
 (is
  ((fn [v] (= :log (-> v pj/plan :panels first :x-scale :type)))
   v109_l820)))


(def
 v112_l836
 (try
  (->
   numerical
   (pj/lay-point :k :v)
   (pj/scale :x :categorical)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t113_l844
 (is
  ((fn [m] (re-find #"set :x-type or :y-type to :categorical" m))
   v112_l836)))


(def
 v115_l850
 (try
  (-> categorical (pj/lay-point :k :v) (pj/scale :x :log) pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t116_l858
 (is ((fn [m] (re-find #"requires a numerical column" m)) v115_l850)))


(def
 v118_l866
 (-> categorical (pj/lay-point :k :v) (pj/scale :x :linear)))


(deftest
 t119_l870
 (is
  ((fn
    [v]
    (=
     (pj/svg-summary v)
     (pj/svg-summary (-> categorical (pj/lay-point :k :v)))))
   v118_l866)))
