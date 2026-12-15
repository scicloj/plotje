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


(def v21_l165 (-> numerical (pj/lay-point :k :v)))


(deftest
 t22_l168
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (contains? (set (:labels ticks)) "2"))))
   v21_l165)))


(def v24_l181 (-> categorical (pj/lay-point :k :v)))


(deftest
 t25_l184
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["a" "b" "c" "d"] (vec (:labels ticks))))))
   v24_l181)))


(deftest
 t27_l196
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
   v24_l181)))


(def
 v29_l214
 (->
  numerical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 2, :y 1.5, :text "a value of 1.5"})))


(deftest
 t30_l218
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
   v29_l214)))


(def
 v32_l239
 (->
  categorical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 1.5, :y 25, :text "between a and b"})))


(deftest
 t33_l243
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
   v32_l239)))


(def v35_l264 (-> temporal (pj/lay-point :k :v)))


(deftest
 t36_l267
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
   v35_l264)))


(def
 v38_l282
 (def
  opening-times
  {:time (map (fn [hour] (java.time.LocalTime/of hour 0)) [9 12 15]),
   :visitors [12 30 25]}))


(def v39_l286 (pj/lay-point opening-times :time :visitors))


(deftest
 t40_l288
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
           (fn* [p1__77500#] (java.time.Duration/ofMinutes p1__77500#))
           [5 10 20]),
          :visitors [12 30 25]}
         :wait
         :visitors))))))
   v39_l286)))


(def v42_l309 (-> categorical (pj/lay-point :v :v {:color :k})))


(deftest
 t43_l312
 (is
  ((fn [v] (= 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v42_l309)))


(def v45_l319 (-> numerical (pj/lay-point :v :v {:color :k})))


(deftest
 t46_l322
 (is
  ((fn [v] (< 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v45_l319)))


(def
 v48_l332
 (->
  {:k ["a" "b" "c" "d"], :v [10 20 30 40], :warmth [7 30 12 21]}
  (pj/lay-bar :k :v {:color :warmth})))


(deftest
 t49_l335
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
   v48_l332)))


(def
 v51_l379
 (defn
  inferred-layer-type
  "The layer type Plotje chooses for a pose with no layer."
  [pose]
  (-> pose pj/elaborate :layers first :layer-type)))


(def
 v52_l388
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
 t53_l397
 (is
  ((fn
    [ds]
    (=
     [:histogram :histogram :bar :line :boxplot :boxplot :point]
     (vec (:layer-type ds))))
   v52_l388)))


(deftest
 t54_l401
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
   v52_l388)))


(def v56_l420 (pj/pose temporal :k :v))


(deftest
 t57_l422
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v56_l420)))


(def
 v59_l430
 (def
  readings
  {:batch ["a" "a" "a" "a" "b" "b" "b" "c" "c"],
   :reading [3 5 4 6 8 9 7 2 6]}))


(def v60_l434 (pj/pose readings :batch :reading))


(deftest
 t61_l436
 (is ((fn [v] (= :boxplot (inferred-layer-type v))) v60_l434)))


(def v63_l442 (pj/pose readings :batch))


(deftest
 t64_l444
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
   v63_l442)))


(deftest
 t66_l462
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
   v63_l442)))


(def
 v68_l485
 (try
  (-> numerical (pj/lay-boxplot :k :v) pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t69_l491
 (is ((fn [m] (re-find #"requires a categorical column" m)) v68_l485)))


(def v71_l498 (-> readings (pj/lay-boxplot :batch :reading)))


(deftest
 t72_l501
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v71_l498)))


(deftest
 t74_l513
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
        [p1__77501#]
        (re-find #"requires a categorical" (message p1__77501# :n :m)))
       [pj/lay-violin pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (nil? (message pj/lay-violin :m :c))
      (every?
       (fn*
        [p1__77502#]
        (re-find
         #"requires a categorical :x"
         (message p1__77502# :m :c)))
       [pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (every?
       (fn*
        [p1__77503#]
        (re-find #"requires a numeric column" (message p1__77503# :c)))
       [pj/lay-histogram pj/lay-density])
      (every?
       (fn*
        [p1__77504#]
        (re-find
         #"requires a numeric column"
         (message p1__77504# :c :m)))
       [pj/lay-smooth pj/lay-density-2d pj/lay-contour pj/lay-tile]))))
   v71_l498)))


(def
 v76_l540
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue {:x-type :categorical})))


(deftest
 t77_l543
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["2020" "2021" "2023"] (vec (:labels ticks))))))
   v76_l540)))


(def
 v79_l557
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue)))


(deftest
 t80_l560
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
   v79_l557)))


(def
 v82_l592
 (pj/pose
  {:cylinders [4 4 6 6 8 8], :mileage [30 28 22 21 16 15]}
  {:x :cylinders, :y :mileage, :x-type :categorical}))


(deftest
 t83_l595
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
   v82_l592)))


(def
 v85_l609
 (try
  (->
   {:species ["setosa" "versicolor"], :count [50 50]}
   (pj/lay-point :species :count {:x-type :numerical})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t86_l616
 (is
  ((fn [m] (re-find #"whose Plotje column type is categorical" m))
   v85_l609)))


(def
 v88_l627
 (->
  {:time [1700000000000 1700003600000 1700007200000 1700010800000],
   :level [3 5 4 6]}
  tc/dataset
  (tc/map-columns
   :time
   [:time]
   (fn* [p1__77505#] (java.time.Instant/ofEpochMilli p1__77505#)))
  (pj/lay-line :time :level)))


(deftest
 t89_l633
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (every?
       (fn* [p1__77506#] (re-matches #"\d\d:\d\d" p1__77506#))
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
   v88_l627)))


(def v91_l673 (-> numerical (pj/lay-point :k :v) (pj/scale :x :log)))


(deftest
 t92_l677
 (is
  ((fn [v] (= :log (-> v pj/plan :panels first :x-scale :type)))
   v91_l673)))


(def
 v94_l689
 (try
  (->
   numerical
   (pj/lay-point :k :v)
   (pj/scale :x :categorical)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t95_l697
 (is
  ((fn [m] (re-find #"set :x-type or :y-type to :categorical" m))
   v94_l689)))


(def
 v97_l703
 (try
  (-> categorical (pj/lay-point :k :v) (pj/scale :x :log) pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t98_l711
 (is ((fn [m] (re-find #"requires numeric data" m)) v97_l703)))


(def
 v100_l719
 (-> categorical (pj/lay-point :k :v) (pj/scale :x :linear)))


(deftest
 t101_l723
 (is
  ((fn
    [v]
    (=
     (pj/svg-summary v)
     (pj/svg-summary (-> categorical (pj/lay-point :k :v)))))
   v100_l719)))
