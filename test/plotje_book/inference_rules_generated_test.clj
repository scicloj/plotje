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
      (= ["1" "2" "3" "4" "5"] (:labels (:x-ticks p)))
      (= 1 (count (:groups (first (:layers p)))))
      (= explicit-default-color (:color g)))))
   v5_l40)))


(def v8_l146 (-> {:values [1 2 3 4 5 6]} pj/lay-histogram))


(deftest
 t9_l149
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v8_l146)))


(def
 v11_l154
 (-> {:weight [1 2 3 4 5], :height [2 4 3 5 4]} pj/lay-point))


(deftest
 t12_l157
 (is
  ((fn
    [v]
    (and
     (= 5 (:points (pj/svg-summary v)))
     (= ["weight" "height"] ((juxt :x-label :y-label) (pj/plan v)))))
   v11_l154)))


(def
 v14_l163
 (->
  {:weight [1 2 3 4], :height [4 5 6 7], :site ["a" "a" "b" "b"]}
  pj/lay-point))


(deftest
 t15_l166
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
   v14_l163)))


(def
 v17_l179
 (def
  two-col-pose
  (pj/pose
   {:side [1.0 2.0 3.0 4.0 5.0], :area [1.0 4.0 9.0 16.0 25.0]})))


(def v18_l183 two-col-pose)


(deftest
 t19_l185
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v18_l183)))


(def
 v21_l190
 (->
  two-col-pose
  pj/infer-mapping
  (select-keys [:mapping :layers])
  kind/pprint))


(deftest
 t22_l195
 (is
  ((fn
    [pose]
    (and
     (= {:x :side, :y :area} (:mapping pose))
     (empty? (:layers pose))))
   v21_l190)))


(deftest
 t24_l201
 (is
  ((fn
    [_]
    (let
     [inferred (pj/infer-mapping two-col-pose)]
     (and
      (= inferred (pj/infer-mapping inferred))
      (= (pj/plot two-col-pose) (pj/plot inferred)))))
   v21_l190)))


(def
 v26_l215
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


(def v27_l221 (-> seedlings pj/lay-point (pj/lay-smooth :day :height)))


(deftest
 t28_l225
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
   v27_l221)))


(def v30_l234 (-> seedlings pj/lay-point (pj/lay-rug :day)))


(deftest
 t31_l238
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 12 (:points s))
      (= 12 (:lines s))
      (some #{"north"} (:texts s)))))
   v30_l234)))


(def v33_l249 (-> seedlings pj/lay-point (pj/lay-smooth :height :day)))


(deftest
 t34_l253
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
   v33_l249)))


(def v36_l263 (-> seedlings (pj/lay-point :day :height) pj/lay-smooth))


(deftest
 t37_l267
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
   v36_l263)))


(def
 v39_l288
 (try
  (-> (rdatasets/datasets-iris) pj/lay-point pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t40_l295
 (is
  ((fn
    [msg]
    (and
     (re-find #"this layer has no column on :x or :y" msg)
     (re-find #"Available columns:" msg)))
   v39_l288)))


(def
 v42_l301
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :petal-length :petal-width {:color :species})))


(deftest
 t43_l304
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v42_l301)))


(def
 v45_l322
 (def
  animals
  {:animal ["cat" "dog" "bird" "fish"], :count [12 8 15 5]}))


(def v46_l326 (def bar-pose (-> animals (pj/lay-bar :animal :count))))


(def v47_l330 bar-pose)


(deftest
 t48_l332
 (is
  ((fn
    [v]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= ["cat" "dog" "bird" "fish"] (:x-domain p))
      (true? (:categorical? (:x-ticks p))))))
   v47_l330)))


(def
 v50_l353
 (def
  temporal-pose
  (->
   {:date
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-06-01T00:00:00.000-00:00"
     #inst "2024-12-01T00:00:00.000-00:00"],
    :val [10 25 18]}
   (pj/lay-point :date :val))))


(def v51_l358 temporal-pose)


(deftest
 t52_l360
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
   v51_l358)))


(def
 v54_l387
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
 t55_l399
 (is
  ((fn
    [v]
    (let
     [[six-hours three-days nine-years]
      (mapv
       (fn*
        [p1__132481#]
        (-> p1__132481# :plan :panels first :x-ticks :labels))
       (:sub-plots (pj/plan v)))]
     (and
      (every?
       (fn* [p1__132482#] (re-matches #"\d{2}:\d{2}" p1__132482#))
       six-hours)
      (every?
       (fn*
        [p1__132483#]
        (re-matches #"[A-Z][a-z]{2} \d{2}:\d{2}" p1__132483#))
       three-days)
      (every?
       (fn* [p1__132484#] (re-matches #"\d{4}" p1__132484#))
       nine-years)
      (= 9 (count nine-years))
      (=
       ["Jan 2024"
        "Mar 2024"
        "May 2024"
        "Jul 2024"
        "Sep 2024"
        "Nov 2024"]
       (-> temporal-pose pj/plan :panels first :x-ticks :labels))
      (=
       ["Jan-15" "Jan-22" "Jan-29" "Feb-05" "Feb-12" "Feb-19"]
       (->
        {:when
         [#inst "2024-01-15T00:00:00.000-00:00"
          #inst "2024-02-24T00:00:00.000-00:00"],
         :level [1 2]}
        (pj/lay-point :when :level)
        pj/plan
        :panels
        first
        :x-ticks
        :labels)))))
   v54_l387)))


(def
 v57_l447
 (def
  hour-bar-pose
  (->
   {:hour [9 10 11 12], :count [5 8 12 7]}
   (pj/lay-bar :hour :count {:x-type :categorical}))))


(def v58_l451 hour-bar-pose)


(deftest
 t59_l453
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
       (=
        ["8.5" "9.0" "9.5" "10.0" "10.5" "11.0" "11.5" "12.0" "12.5"]
        (:labels ticks))))))
   v58_l451)))


(def
 v61_l491
 (def
  colored-pose
  (->
   {:dose [1 2 3 4 5 6],
    :response [3 5 4 7 6 8],
    :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :dose :response {:color :g}))))


(def v62_l497 colored-pose)


(deftest
 t63_l499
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
   v62_l497)))


(def
 v65_l522
 (def
  fixed-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "#E74C3C"}))))


(def v66_l526 fixed-color-pose)


(deftest
 t67_l528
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
   v66_l526)))


(def
 v69_l556
 (-> small-sample (pj/lay-point :hours :score {:color "steelblue"})))


(deftest
 t70_l559
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v69_l556)))


(def
 v72_l599
 (def
  red-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "red"}))))


(def v73_l603 red-color-pose)


(deftest
 t74_l605
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan red-color-pose)
      c
      (:color (first (:groups (-> plan :panels first :layers first))))]
     (and
      (nil? (:legend plan))
      (> (first c) 0.9)
      (let
       [color-of
        (fn
         [color]
         (->
          small-sample
          (pj/lay-point :hours :score {:color color})
          pj/plan
          :panels
          first
          :layers
          first
          :groups
          first
          :color))
        message
        (fn
         [color]
         (try (color-of color) (catch Exception e (ex-message e))))
        group-count
        (fn
         [data color]
         (->
          data
          (pj/lay-point
           {:x (first (keys data)),
            :y (second (keys data)),
            :color color})
          pj/plan
          :panels
          first
          :layers
          first
          :groups
          count))
        by-string
        (array-map "a" [1 2] "b" [1 2] "red" ["p" "q"])
        by-keyword
        (array-map :a [1 2] :b [1 2] :red ["p" "q"])]
       (and
        (=
         [1.0 0.0 0.0 1.0]
         (color-of "#F00")
         (color-of "red")
         (color-of :red))
        (every?
         (fn*
          [p1__132485#]
          (re-find
           #"not found in dataset.*not a color either"
           (message p1__132485#)))
         ["beef" "fff" "E74C3C"])
        (re-find #"not found in dataset" (message :nosuch))
        (not (re-find #"not a color" (message :nosuch)))
        (= 2 (group-count by-string "red"))
        (= 1 (group-count by-string :red))
        (= 2 (group-count by-keyword :red))
        (= 1 (group-count by-keyword "red"))
        (= 2 (group-count by-string {:column "red"}))
        (= 1 (group-count by-string {:value "red"})))))))
   v73_l603)))


(def v76_l683 colored-pose)


(deftest
 t77_l685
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
   v76_l683)))


(def
 v79_l704
 (->
  {:dose [1 2 3],
   :response [4 5 6],
   :hex ["#EE7733" "#AA3377" "#000000"]}
  (pj/lay-point :dose :response {:color {:column :hex, :scale false}})))


(deftest
 t80_l707
 (is
  ((fn
    [fr]
    (let
     [layer (-> fr pj/plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= 3 (count (:colors (first (:groups layer))))))))
   v79_l704)))


(def
 v82_l728
 (def
  numeric-color-pose
  (->
   {:dose [1 2 3 4 5], :response [2 4 3 5 4], :val [10 20 30 40 50]}
   (pj/lay-point :dose :response {:color :val}))))


(def v83_l734 numeric-color-pose)


(deftest
 t84_l736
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
   v83_l734)))


(def
 v86_l759
 (def
  study-data
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}))


(def
 v88_l768
 (def
  study-continuous-pose
  (-> study-data (pj/lay-line :day :score {:color :subject}))))


(def v89_l772 study-continuous-pose)


(deftest
 t90_l774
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
   v89_l772)))


(def
 v92_l787
 (def
  study-categorical-pose
  (->
   study-data
   (pj/lay-line
    :day
    :score
    {:color :subject, :color-type :categorical}))))


(def v93_l792 study-categorical-pose)


(deftest
 t94_l794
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
   v93_l792)))


(def
 v96_l810
 (->
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}
  (pj/lay-line :day :score {:color :subject, :color-type :categorical})
  pj/lay-point
  (pj/options {:title "Scores by Subject (categorical override)"})))


(deftest
 t97_l818
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:points s)))))
   v96_l810)))


(def
 v99_l828
 (def
  grouped-data
  {:dose [1 2 3 4 5 6],
   :response [3 5 4 7 6 8],
   :g ["a" "a" "a" "b" "b" "b"]}))


(def
 v100_l833
 (def
  explicit-group-pose
  (-> grouped-data (pj/lay-point :dose :response {:group :g}))))


(def v101_l837 explicit-group-pose)


(deftest
 t102_l839
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan explicit-group-pose)
      layer
      (-> plan :panels first :layers first)]
     (and (= 2 (count (:groups layer))) (nil? (:legend plan)))))
   v101_l837)))


(def
 v104_l863
 (->
  grouped-data
  (pj/pose :dose :response)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t105_l868
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 1 (:lines s)))))
   v104_l863)))


(def
 v107_l874
 (->
  grouped-data
  (pj/pose :dose :response {:color :g})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t108_l879
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 2 (:lines s)))))
   v107_l874)))


(def v110_l925 (-> small-sample (pj/pose :hours :hours)))


(deftest
 t111_l928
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
   v110_l925)))


(def
 v113_l961
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])))


(deftest
 t114_l964
 (is
  ((fn
    [v]
    (=
     [[:bar] [:point] [:point] [:bar]]
     (mapv
      (fn*
       [p1__132486#]
       (mapv :mark (-> p1__132486# :plan :panels first :layers)))
      (:sub-plots (pj/plan v)))))
   v113_l961)))


(def v116_l976 (def hist-pose (-> small-sample (pj/pose :hours))))


(def v117_l980 hist-pose)


(deftest
 t118_l982
 (is
  ((fn
    [v]
    (let
     [layer (-> hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v117_l980)))


(def
 v120_l1000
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


(def v121_l1005 temporal-hist-pose)


(deftest
 t122_l1007
 (is
  ((fn
    [v]
    (let
     [layer
      (-> temporal-hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v121_l1005)))


(def v124_l1020 (def count-pose (-> animals (pj/pose :animal))))


(def v125_l1024 count-pose)


(deftest
 t126_l1026
 (is
  ((fn
    [v]
    (let
     [layer (-> count-pose pj/plan :panels first :layers first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= :rect (:mark layer)))))
   v125_l1024)))


(def
 v128_l1044
 (def count-pose-on-y (-> animals (pj/pose {:y :animal}))))


(def v129_l1048 count-pose-on-y)


(deftest
 t130_l1050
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
   v129_l1048)))


(def v132_l1073 (-> animals (pj/lay-point {:y :count})))


(deftest
 t133_l1076
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v)]
     (and
      (= "animal" (:x-label plan))
      (= "count" (:y-label plan))
      (= 4 (:points (pj/svg-summary v))))))
   v132_l1073)))


(def v135_l1087 (-> animals (pj/lay-bar {:y :animal})))


(deftest
 t136_l1090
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
   v135_l1087)))


(def
 v138_l1100
 (def num-num-pose (-> small-sample (pj/pose :hours :score))))


(def v139_l1103 num-num-pose)


(deftest
 t140_l1105
 (is
  ((fn
    [v]
    (let
     [layer (-> num-num-pose pj/plan :panels first :layers first)]
     (and
      (= 5 (:points (pj/svg-summary v)))
      (= :point (:mark layer)))))
   v139_l1103)))


(def
 v142_l1120
 (def
  ts-line-pose
  (->
   {:date
    [#inst "2024-03-01T00:00:00.000-00:00"
     #inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-01T00:00:00.000-00:00"],
    :val [18 10 25]}
   (pj/pose :date :val))))


(def v143_l1125 ts-line-pose)


(deftest
 t144_l1127
 (is
  ((fn
    [v]
    (let
     [layer (-> ts-line-pose pj/plan :panels first :layers first)]
     (and
      (= 1 (:lines (pj/svg-summary v)))
      (= :line (:mark layer))
      (=
       (pj/plot v)
       (->
        {:date
         [#inst "2024-01-01T00:00:00.000-00:00"
          #inst "2024-02-01T00:00:00.000-00:00"
          #inst "2024-03-01T00:00:00.000-00:00"],
         :val [10 25 18]}
        (pj/pose :date :val)
        pj/plot)))))
   v143_l1125)))


(def
 v146_l1147
 (def
  boxplot-pose
  (->
   {:species ["a" "a" "a" "b" "b" "b" "c" "c" "c"],
    :val [8 10 12 18 20 22 14 15 17]}
   (pj/pose :species :val))))


(def v147_l1152 boxplot-pose)


(deftest
 t148_l1154
 (is
  ((fn
    [v]
    (let
     [layer (-> boxplot-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:lines (pj/svg-summary v)))
      (= :boxplot (:mark layer))
      (= 3 (count (:boxes layer))))))
   v147_l1152)))


(def
 v150_l1169
 (def
  horizontal-boxplot-pose
  (->
   {:val [8 10 12 18 20 22 14 15 17],
    :species ["a" "a" "a" "b" "b" "b" "c" "c" "c"]}
   (pj/pose :val :species))))


(def v151_l1174 horizontal-boxplot-pose)


(deftest
 t152_l1176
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
   v151_l1174)))


(def v154_l1193 scatter-pose)


(deftest
 t155_l1195
 (is
  ((fn
    [_]
    (let
     [p (-> scatter-pose pj/plan :panels first)]
     (and
      (== 0.8 (first (:x-domain p)))
      (== 5.2 (second (:x-domain p))))))
   v154_l1193)))


(def v157_l1219 bar-pose)


(deftest
 t158_l1221
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (<= (first (:y-domain p)) 0)))
   v157_l1219)))


(def
 v160_l1231
 (def
  fill-pose
  (->
   {:x ["a" "a" "b" "b"], :g ["m" "n" "m" "n"]}
   (pj/lay-bar :x {:position :fill, :color :g}))))


(def v161_l1236 fill-pose)


(deftest
 t162_l1238
 (is
  ((fn
    [_]
    (let
     [d (:y-domain (-> fill-pose pj/plan :panels first))]
     (and (== 0.0 (first d)) (== 1.0 (second d)))))
   v161_l1236)))


(def v164_l1275 scatter-pose)


(deftest
 t165_l1277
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
   v164_l1275)))


(def
 v167_l1293
 (def
  log-scale-pose
  (->
   {:x [0.1 1.0 10.0 100.0 1000.0], :y [5 10 15 20 25]}
   (pj/lay-point :x :y)
   (pj/scale :x :log))))


(def v168_l1299 log-scale-pose)


(deftest
 t169_l1301
 (is
  ((fn
    [_]
    (let
     [p (-> log-scale-pose pj/plan :panels first)]
     (and
      (= [0.1 1.0 10.0 100.0 1000.0] (:values (:x-ticks p)))
      (= ["0.1" "1" "10" "100" "1000"] (:labels (:x-ticks p))))))
   v168_l1299)))


(def v171_l1316 bar-pose)


(deftest
 t172_l1318
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (= ["cat" "dog" "bird" "fish"] (:values (:x-ticks p)))))
   v171_l1316)))


(def
 v174_l1338
 (def
  iris-label-pose
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width))))


(def v175_l1342 iris-label-pose)


(deftest
 t176_l1344
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan iris-label-pose)]
     (and
      (= "sepal length" (:x-label plan))
      (= "sepal width" (:y-label plan))
      (=
       ["cost-benefit" "unit_price"]
       (->
        {"cost-benefit" [1 2], "unit_price" [3 4]}
        (pj/lay-point "cost-benefit" "unit_price")
        pj/plan
        ((juxt :x-label :y-label)))))))
   v175_l1342)))


(def v178_l1360 (def x-only-pose (-> small-sample (pj/pose :hours))))


(def v179_l1363 x-only-pose)


(deftest
 t180_l1365
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan x-only-pose)]
     (and (= "hours" (:x-label plan)) (= "count" (:y-label plan)))))
   v179_l1363)))


(def
 v182_l1373
 (def
  explicit-label-pose
  (->
   small-sample
   (pj/lay-point :hours :score)
   (pj/options {:x-label "Length (cm)", :y-label "Width (cm)"}))))


(def v183_l1378 explicit-label-pose)


(deftest
 t184_l1380
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan explicit-label-pose)]
     (and
      (= "Length (cm)" (:x-label plan))
      (= "Width (cm)" (:y-label plan)))))
   v183_l1378)))


(def v186_l1394 colored-pose)


(deftest
 t187_l1396
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan colored-pose))]
     (and (= :g (:title leg)) (= 2 (count (:entries leg))))))
   v186_l1394)))


(def v189_l1408 scatter-pose)


(deftest
 t190_l1410
 (is ((fn [_] (nil? (:legend (pj/plan scatter-pose)))) v189_l1408)))


(def v192_l1415 fixed-color-pose)


(deftest
 t193_l1417
 (is ((fn [_] (nil? (:legend (pj/plan fixed-color-pose)))) v192_l1415)))


(def
 v195_l1422
 (def
  continuous-color-pose
  (->
   {:x [1 2 3], :y [4 5 6], :val [10 20 30]}
   (pj/lay-point :x :y {:color :val}))))


(def v196_l1426 continuous-color-pose)


(deftest
 t197_l1428
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan continuous-color-pose))]
     (and (= :continuous (:type leg)) (= 20 (count (:stops leg))))))
   v196_l1426)))


(def
 v199_l1441
 (def
  size-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :s [10 20 30 40 50]}
   (pj/lay-point :x :y {:size :s}))))


(def v200_l1445 size-legend-pose)


(deftest
 t201_l1447
 (is
  ((fn
    [_]
    (let
     [leg (:size-legend (pj/plan size-legend-pose))]
     (and
      (= :size (:type leg))
      (= :s (:title leg))
      (= 5 (count (:entries leg)))
      (=
       (:sizes (pj/svg-summary size-legend-pose))
       (set (map :magnitude (:entries leg))))
      (=
       2
       (->
        {:x [1 2], :y [1 2], :s [1 2]}
        (pj/lay-point :x :y {:size :s})
        pj/plan
        :size-legend
        :entries
        count)))))
   v200_l1445)))


(def v203_l1468 scatter-pose)


(deftest
 t204_l1470
 (is
  ((fn [_] (nil? (:size-legend (pj/plan scatter-pose)))) v203_l1468)))


(def
 v206_l1479
 (def
  alpha-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :a [0.1 0.3 0.5 0.7 0.9]}
   (pj/lay-point :x :y {:alpha :a}))))


(def v207_l1483 alpha-legend-pose)


(deftest
 t208_l1485
 (is
  ((fn
    [_]
    (let
     [leg (:alpha-legend (pj/plan alpha-legend-pose))]
     (and
      (= :alpha (:type leg))
      (= :a (:title leg))
      (= 4 (count (:entries leg))))))
   v207_l1483)))


(deftest
 t210_l1494
 (is
  ((fn [_] (nil? (:alpha-legend (pj/plan scatter-pose)))) v207_l1483)))


(def
 v212_l1502
 (def
  shape-legend-pose
  (-> grouped-data (pj/lay-point :dose :response {:shape :g}))))


(def v213_l1506 shape-legend-pose)


(deftest
 t214_l1508
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan shape-legend-pose)]
     (and
      (= ["a" "b"] (mapv :label (:entries (:shape-legend plan))))
      (nil? (:legend plan))
      (let
       [both
        (->
         grouped-data
         (pj/lay-point :dose :response {:shape :g, :color :g})
         pj/plan)]
       (and (some? (:legend both)) (nil? (:shape-legend both)))))))
   v213_l1506)))


(def v216_l1530 scatter-pose)


(def
 v217_l1532
 (def
  full-layout-pose
  (->
   {:x [1 2 3 4 5 6], :y [3 5 4 7 6 8], :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :x :y {:color :g})
   (pj/options {:title "My Plot"}))))


(def v218_l1539 full-layout-pose)


(deftest
 t219_l1541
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
   v218_l1539)))


(def v221_l1564 scatter-pose)


(deftest
 t222_l1566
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
          (fn* [p1__132487#] (get-in p1__132487# [:plan :layout-type]))
          (:sub-plots plan)))))
      (:composite?
       (pj/plan
        (->
         iris
         (pj/lay-point :sepal-length :sepal-width)
         (pj/facet :species {:cols 2}))))
      (:composite?
       (pj/plan (pj/arrange [scatter-pose scatter-pose]))))))
   v221_l1564)))


(def
 v224_l1595
 (def normal-pose (-> animals (pj/lay-bar :animal :count))))


(def v225_l1599 normal-pose)


(def
 v226_l1601
 (def
  flip-pose
  (-> animals (pj/lay-bar :animal :count) (pj/coord :flip))))


(def v227_l1606 flip-pose)


(deftest
 t228_l1608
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
   v227_l1606)))


(def
 v230_l1629
 (def
  flipped-labels-pose
  (-> small-sample (pj/lay-point :hours :score) (pj/coord :flip))))


(def v231_l1634 flipped-labels-pose)


(deftest
 t232_l1636
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan flipped-labels-pose)]
     (and (= "score" (:x-label plan)) (= "hours" (:y-label plan)))))
   v231_l1634)))


(def
 v234_l1653
 (def
  multi-pose
  (->
   small-sample
   (pj/pose :hours :score)
   pj/lay-point
   (pj/lay-smooth {:stat :linear-model}))))


(def v235_l1659 multi-pose)


(deftest
 t236_l1661
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) p (-> multi-pose pj/plan :panels first)]
     (and
      (= 5 (:points s))
      (= 1 (:lines s))
      (= 2 (count (:layers p))))))
   v235_l1659)))


(def
 v238_l1680
 (def
  two-columns-pose
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length)
   (pj/lay-point {:y :sepal-width})
   (pj/lay-point {:y :petal-width}))))


(def v239_l1686 two-columns-pose)


(deftest
 t240_l1688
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
   v239_l1686)))


(def
 v242_l1700
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length)
  (pj/lay-point {:y :sepal-width, :color "#7f7f7f"})
  (pj/lay-point {:y :petal-width})))


(deftest
 t243_l1705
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
   v242_l1700)))


(def
 v245_l1723
 (kind/mermaid
  "\ngraph TD\n  POSE[\"pose + options\"]\n  POSE --> CT[\"Column types\"]\n  POSE --> AE[\"Aesthetics\"]\n  CT --> GR[\"Grouping\"]\n  AE --> GR\n  CT --> ME[\"Layer type\"]\n  GR --> STATS[\"Statistics\"]\n  ME --> STATS\n\n  STATS --> DOM[\"Domains\"]\n  DOM --> TK[\"Ticks\"]\n\n  POSE --> LBL[\"Axis labels\"]\n  AE --> LEG[\"Color legend\"]\n  AE --> SLEG[\"Size legend\"]\n  AE --> ALEG[\"Alpha legend\"]\n  AE --> SHLEG[\"Shape legend\"]\n\n  DOM --> LAYOUT[\"Layout\"]\n  LBL --> LAYOUT\n  LEG --> LAYOUT\n  SLEG --> LAYOUT\n  ALEG --> LAYOUT\n  SHLEG --> LAYOUT\n\n  DOM --> PLOT[\"Rendered plot\"]\n  TK --> PLOT\n  LBL --> PLOT\n  LEG --> PLOT\n  SLEG --> PLOT\n  ALEG --> PLOT\n  SHLEG --> PLOT\n  LAYOUT --> PLOT\n  STATS --> PLOT\n\n  style POSE fill:#e8f5e9\n  style PLOT fill:#fff3e0\n  style STATS fill:#e3f2fd\n  style DOM fill:#e3f2fd\n"))
