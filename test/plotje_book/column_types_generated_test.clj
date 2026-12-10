(ns
 plotje-book.column-types-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [tablecloth.api :as tc]
  [clojure.string :as str]
  [tablecloth.column.api :as tcc]
  [clojure.test :refer [deftest is]]))


(def v3_l47 (def numerical {:k [1 2 3 4], :v [10 20 30 40]}))


(def v4_l50 (def categorical {:k ["a" "b" "c" "d"], :v [10 20 30 40]}))


(def
 v5_l53
 (def
  temporal
  {:k
   [(java.time.LocalDate/parse "2026-01-15")
    (java.time.LocalDate/parse "2026-02-15")
    (java.time.LocalDate/parse "2026-03-15")
    (java.time.LocalDate/parse "2026-04-15")],
   :v [10 20 30 40]}))


(def
 v7_l63
 (def ratios {:k [(/ 1 3) (/ 2 3) (/ 4 3) (/ 5 3)], :v [10 20 30 40]}))


(def
 v9_l68
 (tc/dataset
  (for
   [[label d]
    [["numerical" numerical]
     ["categorical" categorical]
     ["temporal" temporal]
     ["ratios" ratios]]]
   {:dataset label, :datatype (tcc/typeof (:k (tc/dataset d)))})))


(deftest
 t10_l76
 (is
  ((fn
    [ds]
    (=
     [:int64 :string :packed-local-date :object]
     (vec (:datatype ds))))
   v9_l68)))


(def
 v12_l93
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
 t13_l102
 (is
  ((fn
    [ds]
    (and
     (= (count pj/dtype-column-types) (tc/row-count ds))
     (= "any other" (last (:datatypes ds)))))
   v12_l93)))


(def v15_l117 (-> ratios (pj/lay-point :k :v)))


(deftest
 t16_l120
 (is
  ((fn
    [v]
    (and
     (true? (:categorical? (-> v pj/plan :panels first :x-ticks)))
     (re-find
      #"\(tc/convert-types ds \{:k :float64\}\)"
      (with-out-str (pj/plan v)))))
   v15_l117)))


(def
 v18_l131
 (->
  ratios
  tc/dataset
  (tc/convert-types {:k :float64})
  (pj/lay-point :k :v)))


(deftest
 t19_l136
 (is
  ((fn
    [v]
    (false? (:categorical? (-> v pj/plan :panels first :x-ticks))))
   v18_l131)))


(def v21_l153 (-> numerical (pj/lay-point :k :v)))


(deftest
 t22_l156
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (contains? (set (:labels ticks)) "2"))))
   v21_l153)))


(def v24_l169 (-> categorical (pj/lay-point :k :v)))


(deftest
 t25_l172
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["a" "b" "c" "d"] (vec (:labels ticks))))))
   v24_l169)))


(deftest
 t27_l184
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
   v24_l169)))


(def
 v29_l201
 (->
  numerical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 2, :y 1.5, :text "a value of 1.5"})))


(deftest
 t30_l205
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
   v29_l201)))


(def
 v32_l226
 (->
  categorical
  (pj/lay-point :k :v)
  (pj/lay-text {:x 1.5, :y 25, :text "between a and b"})))


(deftest
 t33_l230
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
   v32_l226)))


(def v35_l251 (-> temporal (pj/lay-point :k :v)))


(deftest
 t36_l254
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
   v35_l251)))


(def
 v38_l269
 (def
  opening-times
  {:time (map (fn [hour] (java.time.LocalTime/of hour 0)) [9 12 15]),
   :visitors [12 30 25]}))


(def v39_l273 (pj/lay-point opening-times :time :visitors))


(deftest
 t40_l275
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
           (fn* [p1__83077#] (java.time.Duration/ofMinutes p1__83077#))
           [5 10 20]),
          :visitors [12 30 25]}
         :wait
         :visitors))))))
   v39_l273)))


(def v42_l296 (-> categorical (pj/lay-point :v :v {:color :k})))


(deftest
 t43_l299
 (is
  ((fn [v] (= 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v42_l296)))


(def v45_l306 (-> numerical (pj/lay-point :v :v {:color :k})))


(deftest
 t46_l309
 (is
  ((fn [v] (< 4 (count (disj (:colors (pj/svg-summary v)) "none"))))
   v45_l306)))


(def
 v48_l319
 (->
  {:k ["a" "b" "c" "d"], :v [10 20 30 40], :warmth [7 30 12 21]}
  (pj/lay-bar :k :v {:color :warmth})))


(deftest
 t49_l322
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
   v48_l319)))


(def
 v51_l366
 (defn
  inferred-mark
  "The mark a pose is drawn with when no layer type is named."
  [pose]
  (-> pose pj/plan :panels first :layers first :mark)))


(def
 v52_l377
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
 t53_l386
 (is
  ((fn
    [ds]
    (=
     [:bar :bar :rect :line :boxplot :boxplot :point]
     (vec (:mark ds))))
   v52_l377)))


(deftest
 t54_l390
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
   v52_l377)))


(def v56_l409 (pj/pose temporal :k :v))


(deftest
 t57_l411
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v56_l409)))


(def
 v59_l419
 (def
  readings
  {:batch ["a" "a" "a" "a" "b" "b" "b" "c" "c"],
   :reading [3 5 4 6 8 9 7 2 6]}))


(def v60_l423 (pj/pose readings :batch :reading))


(deftest
 t61_l425
 (is ((fn [v] (= :boxplot (inferred-mark v))) v60_l423)))


(def v63_l431 (pj/pose readings :batch))


(deftest
 t64_l433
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
   v63_l431)))


(deftest
 t66_l451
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
   v63_l431)))


(def
 v68_l474
 (try
  (-> numerical (pj/lay-boxplot :k :v) pj/plot)
  (catch Exception e (ex-message e))))


(deftest
 t69_l480
 (is ((fn [m] (re-find #"requires a categorical column" m)) v68_l474)))


(def v71_l487 (-> readings (pj/lay-boxplot :batch :reading)))


(deftest
 t72_l490
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v71_l487)))


(deftest
 t74_l502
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
        [p1__83078#]
        (re-find #"requires a categorical" (message p1__83078# :n :m)))
       [pj/lay-violin pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (nil? (message pj/lay-violin :m :c))
      (every?
       (fn*
        [p1__83079#]
        (re-find
         #"requires a categorical :x"
         (message p1__83079# :m :c)))
       [pj/lay-lollipop pj/lay-summary pj/lay-ridgeline])
      (every?
       (fn*
        [p1__83080#]
        (re-find #"requires a numeric column" (message p1__83080# :c)))
       [pj/lay-histogram pj/lay-density])
      (every?
       (fn*
        [p1__83081#]
        (re-find
         #"requires a numeric column"
         (message p1__83081# :c :m)))
       [pj/lay-smooth pj/lay-density-2d pj/lay-contour pj/lay-tile]))))
   v71_l487)))


(def
 v76_l528
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue {:x-type :categorical})))


(deftest
 t77_l531
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (true? (:categorical? ticks))
      (= ["2020" "2021" "2023"] (vec (:labels ticks))))))
   v76_l528)))


(def
 v79_l545
 (->
  {:year [2020 2021 2023], :revenue [10 20 40]}
  (pj/lay-bar :year :revenue)))


(deftest
 t80_l548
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
   v79_l545)))


(def
 v82_l585
 (try
  (->
   {:species ["setosa" "versicolor"], :count [50 50]}
   (pj/lay-point :species :count {:x-type :numerical})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t83_l592
 (is ((fn [m] (re-find #"which holds categorical values" m)) v82_l585)))


(def
 v85_l603
 (->
  {:time [1700000000000 1700003600000 1700007200000 1700010800000],
   :level [3 5 4 6]}
  tc/dataset
  (tc/map-columns
   :time
   [:time]
   (fn* [p1__83082#] (java.time.Instant/ofEpochMilli p1__83082#)))
  (pj/lay-line :time :level)))


(deftest
 t86_l609
 (is
  ((fn
    [v]
    (let
     [ticks (-> v pj/plan :panels first :x-ticks)]
     (and
      (false? (:categorical? ticks))
      (every?
       (fn* [p1__83083#] (re-matches #"\d\d:\d\d" p1__83083#))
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
   v85_l603)))


(def v88_l649 (-> numerical (pj/lay-point :k :v) (pj/scale :x :log)))


(deftest
 t89_l653
 (is
  ((fn [v] (= :log (-> v pj/plan :panels first :x-scale :type)))
   v88_l649)))


(def
 v91_l665
 (try
  (->
   numerical
   (pj/lay-point :k :v)
   (pj/scale :x :categorical)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t92_l673
 (is
  ((fn [m] (re-find #"set :x-type or :y-type to :categorical" m))
   v91_l665)))


(def
 v94_l679
 (try
  (-> categorical (pj/lay-point :k :v) (pj/scale :x :log) pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t95_l687
 (is ((fn [m] (re-find #"requires numeric data" m)) v94_l679)))


(def
 v97_l695
 (-> categorical (pj/lay-point :k :v) (pj/scale :x :linear)))


(deftest
 t98_l699
 (is
  ((fn
    [v]
    (=
     (pj/svg-summary v)
     (pj/svg-summary (-> categorical (pj/lay-point :k :v)))))
   v97_l695)))
