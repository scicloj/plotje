(ns
 plotje-book.inference-rules-generated-test
 (:require
  [tablecloth.api :as tc]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [clojure.test :refer [deftest is]]))


(def
 v3_l32
 (def
  small-sample
  {:hours [1.0 2.0 3.0 4.0 5.0], :score [2.1 4.3 3.0 5.2 4.8]}))


(def
 v4_l36
 (def scatter-pose (-> small-sample (pj/lay-point :hours :score))))


(def v5_l40 scatter-pose)


(deftest
 t6_l42
 (is
  ((fn
    [v]
    (let
     [plan
      (pj/plan scatter-pose)
      p
      (-> plan :panels first)
      g
      (first (:groups (first (:layers p))))
      default-hex
      (:default-color (pj/config))
      explicit-default-color
      (->
       {:x [1], :y [1]}
       (pj/lay-point :x :y {:color default-hex})
       pj/plan
       :panels
       first
       :layers
       first
       :groups
       first
       :color)]
     (and
      (= 5 (:points (pj/svg-summary v)))
      (= "#333" (:default-color (pj/config)))
      (= :single (:layout-type plan))
      (= 1 (count (:panels plan)))
      (= "hours" (:x-label plan))
      (= "score" (:y-label plan))
      (nil? (:legend plan))
      (zero? (get-in plan [:layout :legend-w]))
      (= :linear (get-in p [:x-scale :type]))
      (= 1 (count (:groups (first (:layers p)))))
      (= explicit-default-color (:color g)))))
   v5_l40)))


(def v8_l144 (-> {:values [1 2 3 4 5 6]} pj/lay-histogram))


(deftest
 t9_l147
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v8_l144)))


(def
 v11_l152
 (-> {:weight [1 2 3 4 5], :height [2 4 3 5 4]} pj/lay-point))


(deftest
 t12_l155
 (is
  ((fn
    [v]
    (and
     (= 5 (:points (pj/svg-summary v)))
     (= ["weight" "height"] ((juxt :x-label :y-label) (pj/plan v)))))
   v11_l152)))


(def
 v14_l161
 (->
  {:weight [1 2 3 4], :height [4 5 6 7], :site ["a" "a" "b" "b"]}
  pj/lay-point))


(deftest
 t15_l164
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 4 (:points s))
      (some #{"a"} (:texts s))
      (=
       {:x :weight, :y :height, :color :site}
       (:mapping (pj/infer-mapping v))))))
   v14_l161)))


(def
 v17_l177
 (def
  two-col-pose
  (pj/pose
   {:side [1.0 2.0 3.0 4.0 5.0], :area [1.0 4.0 9.0 16.0 25.0]})))


(def v18_l181 two-col-pose)


(deftest
 t19_l183
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v18_l181)))


(def
 v21_l188
 (->
  two-col-pose
  pj/infer-mapping
  (select-keys [:mapping :layers])
  kind/pprint))


(deftest
 t22_l193
 (is
  ((fn
    [pose]
    (and
     (= {:x :side, :y :area} (:mapping pose))
     (empty? (:layers pose))))
   v21_l188)))


(deftest
 t24_l199
 (is
  ((fn
    [_]
    (let
     [inferred (pj/infer-mapping two-col-pose)]
     (and
      (= inferred (pj/infer-mapping inferred))
      (= (pj/plot two-col-pose) (pj/plot inferred)))))
   v21_l188)))


(def
 v26_l213
 (def
  seedlings
  {:day [1 2 3 4 5 6 1 2 3 4 5 6],
   :height [2.0 3.1 3.9 5.2 6.1 6.8 1.5 2.1 2.4 3.3 3.6 4.4],
   :bed
   ["north"
    "north"
    "north"
    "north"
    "north"
    "north"
    "south"
    "south"
    "south"
    "south"
    "south"
    "south"]}))


(def v27_l219 (-> seedlings pj/lay-point (pj/lay-smooth :day :height)))


(deftest
 t28_l223
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 12 (:points s))
      (= 2 (:lines s))
      (some #{"north"} (:texts s))
      (= :bed (:color (:mapping (pj/infer-mapping v)))))))
   v27_l219)))


(def v30_l232 (-> seedlings pj/lay-point (pj/lay-rug :day)))


(deftest
 t31_l236
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 12 (:points s))
      (= 12 (:lines s))
      (some #{"north"} (:texts s)))))
   v30_l232)))


(def v33_l247 (-> seedlings pj/lay-point (pj/lay-smooth :height :day)))


(deftest
 t34_l251
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) [points line] (:layers (pj/draft v))]
     (and
      (= 12 (:points s))
      (some #{"north"} (:texts s))
      (= [:day :height :bed] ((juxt :x :y :color) points))
      (= [:height :day] ((juxt :x :y) line)))))
   v33_l247)))


(def v36_l261 (-> seedlings (pj/lay-point :day :height) pj/lay-smooth))


(deftest
 t37_l265
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 12 (:points s))
      (= 1 (:lines s))
      (not (some #{"north"} (:texts s)))
      (nil? (:mapping (pj/infer-mapping v))))))
   v36_l261)))


(def
 v39_l286
 (try
  (-> (rdatasets/datasets-iris) pj/lay-point pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t40_l293
 (is
  ((fn
    [msg]
    (and
     (re-find #"this layer has no column on :x or :y" msg)
     (re-find #"Available columns:" msg)))
   v39_l286)))


(def
 v42_l299
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :petal-length :petal-width {:color :species})))


(deftest
 t43_l302
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v42_l299)))


(def
 v45_l320
 (def
  animals
  {:animal ["cat" "dog" "bird" "fish"], :count [12 8 15 5]}))


(def v46_l324 (def bar-pose (-> animals (pj/lay-bar :animal :count))))


(def v47_l328 bar-pose)


(deftest
 t48_l330
 (is
  ((fn
    [v]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= ["cat" "dog" "bird" "fish"] (:x-domain p))
      (true? (:categorical? (:x-ticks p))))))
   v47_l328)))


(def
 v50_l351
 (def
  temporal-pose
  (->
   {:date
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-06-01T00:00:00.000-00:00"
     #inst "2024-12-01T00:00:00.000-00:00"],
    :val [10 25 18]}
   (pj/lay-point :date :val))))


(def v51_l356 temporal-pose)


(deftest
 t52_l358
 (is
  ((fn
    [v]
    (let
     [p (-> v pj/plan :panels first)]
     (and
      (= {:type :linear} (:x-scale p))
      (= 2 (count (:x-domain p)))
      (every? number? (:x-domain p))
      (= 6 (count (:values (:x-ticks p))))
      (= 6 (count (:labels (:x-ticks p))))
      (= "Jan 2024" (first (:labels (:x-ticks p)))))))
   v51_l356)))


(def
 v54_l385
 (pj/arrange
  [(->
    {:when
     [#inst "2024-01-15T00:00:00.000-00:00"
      #inst "2024-01-15T06:00:00.000-00:00"],
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Six hours"}))
   (->
    {:when
     [#inst "2024-01-15T00:00:00.000-00:00"
      #inst "2024-01-18T00:00:00.000-00:00"],
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Three days"}))
   (->
    {:when
     [#inst "2015-01-15T00:00:00.000-00:00"
      #inst "2024-01-15T00:00:00.000-00:00"],
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Nine years"}))]
  {:cols 1}))


(deftest
 t55_l397
 (is
  ((fn
    [v]
    (let
     [[six-hours three-days nine-years]
      (mapv
       (fn*
        [p1__106012#]
        (-> p1__106012# :plan :panels first :x-ticks :labels))
       (:sub-plots (pj/plan v)))]
     (and
      (every?
       (fn* [p1__106013#] (re-matches #"\d{2}:\d{2}" p1__106013#))
       six-hours)
      (every?
       (fn*
        [p1__106014#]
        (re-matches #"[A-Z][a-z]{2} \d{2}:\d{2}" p1__106014#))
       three-days)
      (every?
       (fn* [p1__106015#] (re-matches #"\d{4}" p1__106015#))
       nine-years)
      (= 9 (count nine-years)))))
   v54_l385)))


(def
 v57_l429
 (def
  hour-bar-pose
  (->
   {:hour [9 10 11 12], :count [5 8 12 7]}
   (pj/lay-bar :hour :count {:x-type :categorical}))))


(def v58_l433 hour-bar-pose)


(deftest
 t59_l435
 (is
  ((fn
    [v]
    (and
     (= 4 (:polygons (pj/svg-summary v)))
     (=
      ["9" "10" "11" "12"]
      (-> hour-bar-pose pj/plan :panels first :x-domain))
     (let
      [plain
       (pj/lay-bar
        {:hour [9 10 11 12], :count [5 8 12 7]}
        :hour
        :count)
       ticks
       (-> plain pj/plan :panels first :x-ticks)]
      (and
       (= 4 (:polygons (pj/svg-summary plain)))
       (false? (:categorical? ticks))
       (not= ["9" "10" "11" "12"] (:labels ticks))))))
   v58_l433)))


(def
 v61_l472
 (def
  colored-pose
  (->
   {:dose [1 2 3 4 5 6],
    :response [3 5 4 7 6 8],
    :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :dose :response {:color :g}))))


(def v62_l478 colored-pose)


(deftest
 t63_l480
 (is
  ((fn
    [v]
    (let
     [plan
      (pj/plan colored-pose)
      layer
      (-> plan :panels first :layers first)]
     (and
      (= 6 (:points (pj/svg-summary v)))
      (= 2 (count (:groups layer)))
      (some? (:legend plan))
      (= 100 (get-in plan [:layout :legend-w])))))
   v62_l478)))


(def
 v65_l503
 (def
  fixed-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "#E74C3C"}))))


(def v66_l507 fixed-color-pose)


(deftest
 t67_l509
 (is
  ((fn
    [v]
    (let
     [plan
      (pj/plan fixed-color-pose)
      layer
      (-> plan :panels first :layers first)
      c
      (:color (first (:groups layer)))]
     (and
      (= 5 (:points (pj/svg-summary v)))
      (nil? (:legend plan))
      (zero? (get-in plan [:layout :legend-w]))
      (= 1 (count (:groups layer)))
      (= [(/ 231.0 255.0) (/ 76.0 255.0) (/ 60.0 255.0) 1.0] c))))
   v66_l507)))


(def
 v69_l537
 (-> small-sample (pj/lay-point :hours :score {:color "steelblue"})))


(deftest
 t70_l540
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v69_l537)))


(def
 v72_l580
 (def
  red-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "red"}))))


(def v73_l584 red-color-pose)


(deftest
 t74_l586
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan red-color-pose)
      c
      (:color (first (:groups (-> plan :panels first :layers first))))]
     (and (nil? (:legend plan)) (> (first c) 0.9))))
   v73_l584)))


(def v76_l623 colored-pose)


(deftest
 t77_l625
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan colored-pose)
      layer
      (-> plan :panels first :layers first)]
     (and
      (= 2 (count (:groups layer)))
      (= ["a" "b"] (mapv :label (:groups layer)))
      (some? (:legend plan)))))
   v76_l623)))


(def
 v79_l644
 (->
  {:dose [1 2 3],
   :response [4 5 6],
   :hex ["#EE7733" "#AA3377" "#000000"]}
  (pj/lay-point :dose :response {:color {:column :hex, :scale false}})))


(deftest
 t80_l647
 (is
  ((fn
    [fr]
    (let
     [layer (-> fr pj/plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= 3 (count (:colors (first (:groups layer))))))))
   v79_l644)))


(def
 v82_l668
 (def
  numeric-color-pose
  (->
   {:dose [1 2 3 4 5], :response [2 4 3 5 4], :val [10 20 30 40 50]}
   (pj/lay-point :dose :response {:color :val}))))


(def v83_l674 numeric-color-pose)


(deftest
 t84_l676
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan numeric-color-pose)
      layer
      (-> plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= :continuous (:type (:legend plan)))
      (= 20 (count (:stops (:legend plan)))))))
   v83_l674)))


(def
 v86_l699
 (def
  study-data
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}))


(def
 v88_l708
 (def
  study-continuous-pose
  (-> study-data (pj/lay-line :day :score {:color :subject}))))


(def v89_l712 study-continuous-pose)


(deftest
 t90_l714
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan study-continuous-pose)
      layer
      (-> plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= :continuous (:type (:legend plan))))))
   v89_l712)))


(def
 v92_l727
 (def
  study-categorical-pose
  (->
   study-data
   (pj/lay-line
    :day
    :score
    {:color :subject, :color-type :categorical}))))


(def v93_l732 study-categorical-pose)


(deftest
 t94_l734
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan study-categorical-pose)
      layer
      (-> plan :panels first :layers first)]
     (and
      (= 3 (count (:groups layer)))
      (= 3 (count (:entries (:legend plan)))))))
   v93_l732)))


(def
 v96_l750
 (->
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}
  (pj/lay-line :day :score {:color :subject, :color-type :categorical})
  pj/lay-point
  (pj/options {:title "Scores by Subject (categorical override)"})))


(deftest
 t97_l758
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:points s)))))
   v96_l750)))


(def
 v99_l768
 (def
  grouped-data
  {:dose [1 2 3 4 5 6],
   :response [3 5 4 7 6 8],
   :g ["a" "a" "a" "b" "b" "b"]}))


(def
 v100_l773
 (def
  explicit-group-pose
  (-> grouped-data (pj/lay-point :dose :response {:group :g}))))


(def v101_l777 explicit-group-pose)


(deftest
 t102_l779
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan explicit-group-pose)
      layer
      (-> plan :panels first :layers first)]
     (and (= 2 (count (:groups layer))) (nil? (:legend plan)))))
   v101_l777)))


(def
 v104_l803
 (->
  grouped-data
  (pj/pose :dose :response)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t105_l808
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 1 (:lines s)))))
   v104_l803)))


(def
 v107_l814
 (->
  grouped-data
  (pj/pose :dose :response {:color :g})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t108_l819
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 2 (:lines s)))))
   v107_l814)))


(def v110_l865 (-> small-sample (pj/pose :hours :hours)))


(deftest
 t111_l868
 (is
  ((fn
    [v]
    (let
     [mark-of
      (fn [pose] (-> pose pj/plan :panels first :layers first :mark))
      dates
      {:t
       [#inst "2024-01-01T00:00:00.000-00:00"
        #inst "2024-02-01T00:00:00.000-00:00"
        #inst "2024-03-01T00:00:00.000-00:00"],
       :u
       [#inst "2023-01-01T00:00:00.000-00:00"
        #inst "2023-02-01T00:00:00.000-00:00"
        #inst "2023-03-01T00:00:00.000-00:00"],
       :c ["a" "b" "a"],
       :k ["p" "q" "q"]}]
     (and
      (= :bar (mark-of v))
      (= :rect (mark-of (pj/pose animals :animal :animal)))
      (=
       5
       (:points
        (pj/svg-summary (pj/lay-point small-sample :hours :hours))))
      (= :rect (mark-of (pj/lay-bar animals :animal :animal)))
      (= :boxplot (mark-of (pj/pose dates :t :c)))
      (= :boxplot (mark-of (pj/pose dates :c :t)))
      (= :point (mark-of (pj/pose dates :c :k)))
      (= :point (mark-of (pj/pose dates :t :u))))))
   v110_l865)))


(def
 v113_l901
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])))


(deftest
 t114_l904
 (is
  ((fn
    [v]
    (=
     [[:bar] [:point] [:point] [:bar]]
     (mapv
      (fn*
       [p1__106016#]
       (mapv :mark (-> p1__106016# :plan :panels first :layers)))
      (:sub-plots (pj/plan v)))))
   v113_l901)))


(def v116_l916 (def hist-pose (-> small-sample (pj/pose :hours))))


(def v117_l920 hist-pose)


(deftest
 t118_l922
 (is
  ((fn
    [v]
    (let
     [layer (-> hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v117_l920)))


(def
 v120_l940
 (def
  temporal-hist-pose
  (->
   {:date
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-01T00:00:00.000-00:00"
     #inst "2024-03-01T00:00:00.000-00:00"
     #inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-05-01T00:00:00.000-00:00"]}
   (pj/pose :date))))


(def v121_l945 temporal-hist-pose)


(deftest
 t122_l947
 (is
  ((fn
    [v]
    (let
     [layer
      (-> temporal-hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v121_l945)))


(def v124_l960 (def count-pose (-> animals (pj/pose :animal))))


(def v125_l964 count-pose)


(deftest
 t126_l966
 (is
  ((fn
    [v]
    (let
     [layer (-> count-pose pj/plan :panels first :layers first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= :rect (:mark layer)))))
   v125_l964)))


(def
 v128_l984
 (def count-pose-on-y (-> animals (pj/pose {:y :animal}))))


(def v129_l988 count-pose-on-y)


(deftest
 t130_l990
 (is
  ((fn
    [v]
    (let
     [plan
      (pj/plan count-pose-on-y)
      layer
      (-> plan :panels first :layers first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= :rect (:mark layer))
      (= "animal" (:y-label plan)))))
   v129_l988)))


(def v132_l1013 (-> animals (pj/lay-point {:y :count})))


(deftest
 t133_l1016
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v)]
     (and
      (= "animal" (:x-label plan))
      (= "count" (:y-label plan))
      (= 4 (:points (pj/svg-summary v))))))
   v132_l1013)))


(def v135_l1027 (-> animals (pj/lay-bar {:y :animal})))


(deftest
 t136_l1030
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v)]
     (and
      (= "animal" (:y-label plan))
      (=
       (:polygons (pj/svg-summary count-pose-on-y))
       (:polygons (pj/svg-summary v))))))
   v135_l1027)))


(def
 v138_l1040
 (def num-num-pose (-> small-sample (pj/pose :hours :score))))


(def v139_l1043 num-num-pose)


(deftest
 t140_l1045
 (is
  ((fn
    [v]
    (let
     [layer (-> num-num-pose pj/plan :panels first :layers first)]
     (and
      (= 5 (:points (pj/svg-summary v)))
      (= :point (:mark layer)))))
   v139_l1043)))


(def
 v142_l1059
 (def
  ts-line-pose
  (->
   {:date
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-01T00:00:00.000-00:00"
     #inst "2024-03-01T00:00:00.000-00:00"],
    :val [10 25 18]}
   (pj/pose :date :val))))


(def v143_l1064 ts-line-pose)


(deftest
 t144_l1066
 (is
  ((fn
    [v]
    (let
     [layer (-> ts-line-pose pj/plan :panels first :layers first)]
     (and (= 1 (:lines (pj/svg-summary v))) (= :line (:mark layer)))))
   v143_l1064)))


(def
 v146_l1080
 (def
  boxplot-pose
  (->
   {:species ["a" "a" "a" "b" "b" "b" "c" "c" "c"],
    :val [8 10 12 18 20 22 14 15 17]}
   (pj/pose :species :val))))


(def v147_l1085 boxplot-pose)


(deftest
 t148_l1087
 (is
  ((fn
    [v]
    (let
     [layer (-> boxplot-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:lines (pj/svg-summary v)))
      (= :boxplot (:mark layer))
      (= 3 (count (:boxes layer))))))
   v147_l1085)))


(def
 v150_l1102
 (def
  horizontal-boxplot-pose
  (->
   {:val [8 10 12 18 20 22 14 15 17],
    :species ["a" "a" "a" "b" "b" "b" "c" "c" "c"]}
   (pj/pose :val :species))))


(def v151_l1107 horizontal-boxplot-pose)


(deftest
 t152_l1109
 (is
  ((fn
    [v]
    (let
     [layer
      (-> horizontal-boxplot-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:lines (pj/svg-summary v)))
      (= :boxplot (:mark layer))
      (= 3 (count (:boxes layer))))))
   v151_l1107)))


(def v154_l1126 scatter-pose)


(deftest
 t155_l1128
 (is
  ((fn
    [_]
    (let
     [p (-> scatter-pose pj/plan :panels first)]
     (and
      (== 0.8 (first (:x-domain p)))
      (== 5.2 (second (:x-domain p))))))
   v154_l1126)))


(def v157_l1152 bar-pose)


(deftest
 t158_l1154
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (<= (first (:y-domain p)) 0)))
   v157_l1152)))


(def
 v160_l1164
 (def
  fill-pose
  (->
   {:x ["a" "a" "b" "b"], :g ["m" "n" "m" "n"]}
   (pj/lay-bar :x {:position :fill, :color :g}))))


(def v161_l1169 fill-pose)


(deftest
 t162_l1171
 (is
  ((fn
    [_]
    (let
     [d (:y-domain (-> fill-pose pj/plan :panels first))]
     (and (== 0.0 (first d)) (== 1.0 (second d)))))
   v161_l1169)))


(def v164_l1206 scatter-pose)


(deftest
 t165_l1208
 (is
  ((fn
    [_]
    (let
     [p (-> scatter-pose pj/plan :panels first)]
     (and
      (= [1.0 2.0 3.0 4.0 5.0] (:values (:x-ticks p)))
      (= ["1" "2" "3" "4" "5"] (:labels (:x-ticks p)))
      (=
       ["2.0" "2.5" "3.0" "3.5" "4.0" "4.5" "5.0"]
       (:labels (:y-ticks p))))))
   v164_l1206)))


(def
 v167_l1224
 (def
  log-scale-pose
  (->
   {:x [0.1 1.0 10.0 100.0 1000.0], :y [5 10 15 20 25]}
   (pj/lay-point :x :y)
   (pj/scale :x :log))))


(def v168_l1230 log-scale-pose)


(deftest
 t169_l1232
 (is
  ((fn
    [_]
    (let
     [p (-> log-scale-pose pj/plan :panels first)]
     (and
      (= [0.1 1.0 10.0 100.0 1000.0] (:values (:x-ticks p)))
      (= ["0.1" "1" "10" "100" "1000"] (:labels (:x-ticks p))))))
   v168_l1230)))


(def v171_l1247 bar-pose)


(deftest
 t172_l1249
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (= ["cat" "dog" "bird" "fish"] (:values (:x-ticks p)))))
   v171_l1247)))


(def
 v174_l1268
 (def
  iris-label-pose
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width))))


(def v175_l1272 iris-label-pose)


(deftest
 t176_l1274
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan iris-label-pose)]
     (and
      (= "sepal length" (:x-label plan))
      (= "sepal width" (:y-label plan)))))
   v175_l1272)))


(def v178_l1285 (def x-only-pose (-> small-sample (pj/pose :hours))))


(def v179_l1288 x-only-pose)


(deftest
 t180_l1290
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan x-only-pose)]
     (and (= "hours" (:x-label plan)) (= "count" (:y-label plan)))))
   v179_l1288)))


(def
 v182_l1298
 (def
  explicit-label-pose
  (->
   small-sample
   (pj/lay-point :hours :score)
   (pj/options {:x-label "Length (cm)", :y-label "Width (cm)"}))))


(def v183_l1303 explicit-label-pose)


(deftest
 t184_l1305
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan explicit-label-pose)]
     (and
      (= "Length (cm)" (:x-label plan))
      (= "Width (cm)" (:y-label plan)))))
   v183_l1303)))


(def v186_l1317 colored-pose)


(deftest
 t187_l1319
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan colored-pose))]
     (and (= :g (:title leg)) (= 2 (count (:entries leg))))))
   v186_l1317)))


(def v189_l1331 scatter-pose)


(deftest
 t190_l1333
 (is ((fn [_] (nil? (:legend (pj/plan scatter-pose)))) v189_l1331)))


(def v192_l1338 fixed-color-pose)


(deftest
 t193_l1340
 (is ((fn [_] (nil? (:legend (pj/plan fixed-color-pose)))) v192_l1338)))


(def
 v195_l1345
 (def
  continuous-color-pose
  (->
   {:x [1 2 3], :y [4 5 6], :val [10 20 30]}
   (pj/lay-point :x :y {:color :val}))))


(def v196_l1349 continuous-color-pose)


(deftest
 t197_l1351
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan continuous-color-pose))]
     (and (= :continuous (:type leg)) (= 20 (count (:stops leg))))))
   v196_l1349)))


(def
 v199_l1364
 (def
  size-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :s [10 20 30 40 50]}
   (pj/lay-point :x :y {:size :s}))))


(def v200_l1368 size-legend-pose)


(deftest
 t201_l1370
 (is
  ((fn
    [_]
    (let
     [leg (:size-legend (pj/plan size-legend-pose))]
     (and
      (= :size (:type leg))
      (= :s (:title leg))
      (= 5 (count (:entries leg))))))
   v200_l1368)))


(def v203_l1380 scatter-pose)


(deftest
 t204_l1382
 (is
  ((fn [_] (nil? (:size-legend (pj/plan scatter-pose)))) v203_l1380)))


(def
 v206_l1391
 (def
  alpha-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :a [0.1 0.3 0.5 0.7 0.9]}
   (pj/lay-point :x :y {:alpha :a}))))


(def v207_l1395 alpha-legend-pose)


(deftest
 t208_l1397
 (is
  ((fn
    [_]
    (let
     [leg (:alpha-legend (pj/plan alpha-legend-pose))]
     (and
      (= :alpha (:type leg))
      (= :a (:title leg))
      (= 4 (count (:entries leg))))))
   v207_l1395)))


(deftest
 t210_l1406
 (is
  ((fn [_] (nil? (:alpha-legend (pj/plan scatter-pose)))) v207_l1395)))


(def v212_l1416 scatter-pose)


(def
 v213_l1418
 (def
  full-layout-pose
  (->
   {:x [1 2 3 4 5 6], :y [3 5 4 7 6 8], :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :x :y {:color :g})
   (pj/options {:title "My Plot"}))))


(def v214_l1425 full-layout-pose)


(deftest
 t215_l1427
 (is
  ((fn
    [_]
    (let
     [bare (pj/plan scatter-pose) full (pj/plan full-layout-pose)]
     (and
      (zero? (get-in bare [:layout :title-pad]))
      (pos? (get-in full [:layout :title-pad]))
      (zero? (get-in bare [:layout :legend-w]))
      (= 100 (get-in full [:layout :legend-w])))))
   v214_l1425)))


(def v217_l1450 scatter-pose)


(deftest
 t218_l1452
 (is
  ((fn
    [_]
    (let
     [iris (rdatasets/datasets-iris)]
     (and
      (= :single (:layout-type (pj/plan scatter-pose)))
      (=
       :facet-grid
       (:layout-type
        (pj/plan
         (->
          iris
          (pj/lay-point :sepal-length :sepal-width)
          (pj/facet :species)))))
      (=
       :single
       (:layout-type
        (pj/plan
         (->
          iris
          (pj/lay-point :sepal-length :sepal-width)
          (pj/lay-point :petal-length :petal-width)))))
      (let
       [plan
        (pj/plan
         (->
          iris
          (pj/lay-point :sepal-length :sepal-width)
          (pj/facet {:y [:sepal-width :petal-width]})))]
       (and
        (:composite? plan)
        (=
         [:single :single]
         (mapv
          (fn* [p1__106017#] (get-in p1__106017# [:plan :layout-type]))
          (:sub-plots plan))))))))
   v217_l1450)))


(def
 v220_l1476
 (def normal-pose (-> animals (pj/lay-bar :animal :count))))


(def v221_l1480 normal-pose)


(def
 v222_l1482
 (def
  flip-pose
  (-> animals (pj/lay-bar :animal :count) (pj/coord :flip))))


(def v223_l1487 flip-pose)


(deftest
 t224_l1489
 (is
  ((fn
    [v]
    (let
     [np
      (-> normal-pose pj/plan :panels first)
      fp
      (-> flip-pose pj/plan :panels first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (true? (:categorical? (:x-ticks np)))
      (not (:categorical? (:y-ticks np)))
      (not (:categorical? (:x-ticks fp)))
      (true? (:categorical? (:y-ticks fp))))))
   v223_l1487)))


(def
 v226_l1510
 (def
  flipped-labels-pose
  (-> small-sample (pj/lay-point :hours :score) (pj/coord :flip))))


(def v227_l1515 flipped-labels-pose)


(deftest
 t228_l1517
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan flipped-labels-pose)]
     (and (= "score" (:x-label plan)) (= "hours" (:y-label plan)))))
   v227_l1515)))


(def
 v230_l1534
 (def
  multi-pose
  (->
   small-sample
   (pj/pose :hours :score)
   pj/lay-point
   (pj/lay-smooth {:stat :linear-model}))))


(def v231_l1540 multi-pose)


(deftest
 t232_l1542
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) p (-> multi-pose pj/plan :panels first)]
     (and
      (= 5 (:points s))
      (= 1 (:lines s))
      (= 2 (count (:layers p))))))
   v231_l1540)))


(def
 v234_l1561
 (def
  two-columns-pose
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length)
   (pj/lay-point {:y :sepal-width})
   (pj/lay-point {:y :petal-width}))))


(def v235_l1567 two-columns-pose)


(deftest
 t236_l1569
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan two-columns-pose)]
     (and
      (=
       ["sepal width" "petal width"]
       (mapv :label (:entries (:legend plan))))
      (= "sepal length" (:x-label plan))
      (= "sepal width, petal width" (:y-label plan)))))
   v235_l1567)))


(def
 v238_l1581
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length)
  (pj/lay-point {:y :sepal-width, :color "#7f7f7f"})
  (pj/lay-point {:y :petal-width})))


(deftest
 t239_l1586
 (is
  ((fn
    [v]
    (let
     [by-column
      (->
       (rdatasets/datasets-iris)
       (pj/pose :sepal-length)
       (pj/lay-point {:y :sepal-width, :color :species})
       (pj/lay-point {:y :petal-width}))]
     (and
      (=
       ["petal width"]
       (mapv :label (:entries (:legend (pj/plan v)))))
      (=
       ["setosa" "versicolor" "virginica"]
       (mapv :label (:entries (:legend (pj/plan by-column))))))))
   v238_l1581)))


(def
 v241_l1604
 (kind/mermaid
  "\ngraph TD\n  POSE[\"pose + options\"]\n  POSE --> CT[\"Column types\"]\n  POSE --> AE[\"Aesthetics\"]\n  CT --> GR[\"Grouping\"]\n  AE --> GR\n  CT --> ME[\"Layer type\"]\n  GR --> STATS[\"Statistics\"]\n  ME --> STATS\n\n  STATS --> DOM[\"Domains\"]\n  DOM --> TK[\"Ticks\"]\n\n  POSE --> LBL[\"Axis labels\"]\n  AE --> LEG[\"Color legend\"]\n  AE --> SLEG[\"Size legend\"]\n  AE --> ALEG[\"Alpha legend\"]\n\n  DOM --> LAYOUT[\"Layout\"]\n  LBL --> LAYOUT\n  LEG --> LAYOUT\n  SLEG --> LAYOUT\n  ALEG --> LAYOUT\n\n  DOM --> PLOT[\"Rendered plot\"]\n  TK --> PLOT\n  LBL --> PLOT\n  LEG --> PLOT\n  SLEG --> PLOT\n  ALEG --> PLOT\n  LAYOUT --> PLOT\n  STATS --> PLOT\n\n  style POSE fill:#e8f5e9\n  style PLOT fill:#fff3e0\n  style STATS fill:#e3f2fd\n  style DOM fill:#e3f2fd\n"))
