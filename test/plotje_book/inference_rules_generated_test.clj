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
 v45_l325
 (def
  animals
  {:animal ["cat" "dog" "bird" "fish"], :count [12 8 15 5]}))


(def v46_l329 (def bar-pose (-> animals (pj/lay-bar :animal :count))))


(def v47_l333 bar-pose)


(deftest
 t48_l335
 (is
  ((fn
    [v]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= ["cat" "dog" "bird" "fish"] (:x-domain p))
      (true? (:categorical? (:x-ticks p))))))
   v47_l333)))


(def
 v50_l359
 (def
  temporal-pose
  (->
   {:date
    (mapv
     (fn* [p1__78953#] (.toInstant p1__78953#))
     [#inst "2024-01-01T00:00:00.000-00:00"
      #inst "2024-06-01T00:00:00.000-00:00"
      #inst "2024-12-01T00:00:00.000-00:00"]),
    :val [10 25 18]}
   (pj/lay-point :date :val))))


(def v51_l364 temporal-pose)


(deftest
 t52_l366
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
   v51_l364)))


(def
 v54_l393
 (pj/arrange
  [(->
    {:when
     (mapv
      (fn* [p1__78954#] (.toInstant p1__78954#))
      [#inst "2024-01-15T00:00:00.000-00:00"
       #inst "2024-01-15T06:00:00.000-00:00"]),
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Six hours"}))
   (->
    {:when
     (mapv
      (fn* [p1__78955#] (.toInstant p1__78955#))
      [#inst "2024-01-15T00:00:00.000-00:00"
       #inst "2024-01-18T00:00:00.000-00:00"]),
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Three days"}))
   (->
    {:when
     (mapv
      (fn* [p1__78956#] (.toInstant p1__78956#))
      [#inst "2015-01-15T00:00:00.000-00:00"
       #inst "2024-01-15T00:00:00.000-00:00"]),
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Nine years"}))]
  {:cols 1}))


(deftest
 t55_l405
 (is
  ((fn
    [v]
    (let
     [[six-hours three-days nine-years]
      (mapv
       (fn*
        [p1__78957#]
        (-> p1__78957# :plan :panels first :x-ticks :labels))
       (:sub-plots (pj/plan v)))]
     (and
      (every?
       (fn* [p1__78958#] (re-matches #"\d{2}:\d{2}" p1__78958#))
       six-hours)
      (every?
       (fn*
        [p1__78959#]
        (re-matches #"[A-Z][a-z]{2} \d{2}:\d{2}" p1__78959#))
       three-days)
      (every?
       (fn* [p1__78960#] (re-matches #"\d{4}" p1__78960#))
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
         (mapv
          (fn* [p1__78961#] (.toInstant p1__78961#))
          [#inst "2024-01-15T00:00:00.000-00:00"
           #inst "2024-02-24T00:00:00.000-00:00"]),
         :level [1 2]}
        (pj/lay-point :when :level)
        pj/plan
        :panels
        first
        :x-ticks
        :labels)))))
   v54_l393)))


(def
 v57_l453
 (def
  hour-bar-pose
  (->
   {:hour [9 10 11 12], :count [5 8 12 7]}
   (pj/lay-bar :hour :count {:x-type :categorical}))))


(def v58_l457 hour-bar-pose)


(deftest
 t59_l459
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
       (= ["9" "10" "11" "12"] (:labels ticks))))
     (let
      [gappy {:hour [9 10 12], :count [5 8 7]}]
      (and
       (=
        ["9" "10" "11" "12"]
        (->
         (pj/lay-bar gappy :hour :count)
         pj/plan
         :panels
         first
         :x-ticks
         :labels))
       (=
        ["9" "10" "12"]
        (->
         (pj/lay-bar gappy :hour :count {:x-type :categorical})
         pj/plan
         :panels
         first
         :x-domain))))))
   v58_l457)))


(def
 v61_l514
 (def
  colored-pose
  (->
   {:dose [1 2 3 4 5 6],
    :response [3 5 4 7 6 8],
    :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :dose :response {:color :g}))))


(def v62_l520 colored-pose)


(deftest
 t63_l522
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
   v62_l520)))


(def
 v65_l545
 (def
  fixed-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "#E74C3C"}))))


(def v66_l549 fixed-color-pose)


(deftest
 t67_l551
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
   v66_l549)))


(def
 v69_l579
 (-> small-sample (pj/lay-point :hours :score {:color "steelblue"})))


(deftest
 t70_l582
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v69_l579)))


(def
 v72_l622
 (def
  red-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "red"}))))


(def v73_l626 red-color-pose)


(deftest
 t74_l628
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
          [p1__78962#]
          (re-find
           #"not found in dataset.*not a color either"
           (message p1__78962#)))
         ["face" "fff" "E74C3C"])
        (re-find #"not found in dataset" (message :nosuch))
        (not (re-find #"not a color" (message :nosuch)))
        (= 2 (group-count by-string "red"))
        (= 1 (group-count by-string :red))
        (= 2 (group-count by-keyword :red))
        (= 1 (group-count by-keyword "red"))
        (= 2 (group-count by-string {:column "red"}))
        (= 1 (group-count by-string {:value "red"})))))))
   v73_l626)))


(def v76_l706 colored-pose)


(deftest
 t77_l708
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
   v76_l706)))


(def
 v79_l727
 (->
  {:dose [1 2 3],
   :response [4 5 6],
   :hex ["#EE7733" "#AA3377" "#000000"]}
  (pj/lay-point :dose :response {:color {:column :hex, :scale false}})))


(deftest
 t80_l730
 (is
  ((fn
    [fr]
    (let
     [layer (-> fr pj/plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= 3 (count (:colors (first (:groups layer))))))))
   v79_l727)))


(def
 v82_l751
 (def
  numeric-color-pose
  (->
   {:dose [1 2 3 4 5], :response [2 4 3 5 4], :val [10 20 30 40 50]}
   (pj/lay-point :dose :response {:color :val}))))


(def v83_l757 numeric-color-pose)


(deftest
 t84_l759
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
   v83_l757)))


(def
 v86_l782
 (def
  study-data
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}))


(def
 v88_l791
 (def
  study-continuous-pose
  (-> study-data (pj/lay-line :day :score {:color :subject}))))


(def v89_l795 study-continuous-pose)


(deftest
 t90_l797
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
   v89_l795)))


(def
 v92_l810
 (def
  study-categorical-pose
  (->
   study-data
   (pj/lay-line
    :day
    :score
    {:color :subject, :color-type :categorical}))))


(def v93_l815 study-categorical-pose)


(deftest
 t94_l817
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
   v93_l815)))


(def
 v96_l833
 (->
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}
  (pj/lay-line :day :score {:color :subject, :color-type :categorical})
  pj/lay-point
  (pj/options {:title "Scores by Subject (categorical override)"})))


(deftest
 t97_l841
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:points s)))))
   v96_l833)))


(def
 v99_l851
 (def
  grouped-data
  {:dose [1 2 3 4 5 6],
   :response [3 5 4 7 6 8],
   :g ["a" "a" "a" "b" "b" "b"]}))


(def
 v100_l856
 (def
  explicit-group-pose
  (-> grouped-data (pj/lay-point :dose :response {:group :g}))))


(def v101_l860 explicit-group-pose)


(deftest
 t102_l862
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan explicit-group-pose)
      layer
      (-> plan :panels first :layers first)]
     (and (= 2 (count (:groups layer))) (nil? (:legend plan)))))
   v101_l860)))


(def
 v104_l886
 (->
  grouped-data
  (pj/pose :dose :response)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t105_l891
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 1 (:lines s)))))
   v104_l886)))


(def
 v107_l897
 (->
  grouped-data
  (pj/pose :dose :response {:color :g})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t108_l902
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 2 (:lines s)))))
   v107_l897)))


(def v110_l948 (-> small-sample (pj/pose :hours :hours)))


(deftest
 t111_l951
 (is
  ((fn
    [v]
    (let
     [mark-of
      (fn [pose] (-> pose pj/plan :panels first :layers first :mark))
      dates
      {:t
       (mapv
        (fn* [p1__78963#] (.toInstant p1__78963#))
        [#inst "2024-01-01T00:00:00.000-00:00"
         #inst "2024-02-01T00:00:00.000-00:00"
         #inst "2024-03-01T00:00:00.000-00:00"]),
       :u
       (mapv
        (fn* [p1__78964#] (.toInstant p1__78964#))
        [#inst "2023-01-01T00:00:00.000-00:00"
         #inst "2023-02-01T00:00:00.000-00:00"
         #inst "2023-03-01T00:00:00.000-00:00"]),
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
   v110_l948)))


(def
 v113_l984
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])))


(deftest
 t114_l987
 (is
  ((fn
    [v]
    (=
     [[:bar] [:point] [:point] [:bar]]
     (mapv
      (fn*
       [p1__78965#]
       (mapv :mark (-> p1__78965# :plan :panels first :layers)))
      (:sub-plots (pj/plan v)))))
   v113_l984)))


(def v116_l999 (def hist-pose (-> small-sample (pj/pose :hours))))


(def v117_l1003 hist-pose)


(deftest
 t118_l1005
 (is
  ((fn
    [v]
    (let
     [layer (-> hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v117_l1003)))


(def
 v120_l1023
 (def
  temporal-hist-pose
  (->
   {:date
    (mapv
     (fn* [p1__78966#] (.toInstant p1__78966#))
     [#inst "2024-01-01T00:00:00.000-00:00"
      #inst "2024-02-01T00:00:00.000-00:00"
      #inst "2024-03-01T00:00:00.000-00:00"
      #inst "2024-04-01T00:00:00.000-00:00"
      #inst "2024-05-01T00:00:00.000-00:00"])}
   (pj/pose :date))))


(def v121_l1028 temporal-hist-pose)


(deftest
 t122_l1030
 (is
  ((fn
    [v]
    (let
     [layer
      (-> temporal-hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v121_l1028)))


(def v124_l1043 (def count-pose (-> animals (pj/pose :animal))))


(def v125_l1047 count-pose)


(deftest
 t126_l1049
 (is
  ((fn
    [v]
    (let
     [layer (-> count-pose pj/plan :panels first :layers first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= :rect (:mark layer)))))
   v125_l1047)))


(def
 v128_l1067
 (def count-pose-on-y (-> animals (pj/pose {:y :animal}))))


(def v129_l1071 count-pose-on-y)


(deftest
 t130_l1073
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
   v129_l1071)))


(def v132_l1096 (-> animals (pj/lay-point {:y :count})))


(deftest
 t133_l1099
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v)]
     (and
      (= "animal" (:x-label plan))
      (= "count" (:y-label plan))
      (= 4 (:points (pj/svg-summary v))))))
   v132_l1096)))


(def v135_l1110 (-> animals (pj/lay-bar {:y :animal})))


(deftest
 t136_l1113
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
   v135_l1110)))


(def
 v138_l1123
 (def num-num-pose (-> small-sample (pj/pose :hours :score))))


(def v139_l1126 num-num-pose)


(deftest
 t140_l1128
 (is
  ((fn
    [v]
    (let
     [layer (-> num-num-pose pj/plan :panels first :layers first)]
     (and
      (= 5 (:points (pj/svg-summary v)))
      (= :point (:mark layer)))))
   v139_l1126)))


(def
 v142_l1143
 (def
  ts-line-pose
  (->
   {:date
    (mapv
     (fn* [p1__78967#] (.toInstant p1__78967#))
     [#inst "2024-03-01T00:00:00.000-00:00"
      #inst "2024-01-01T00:00:00.000-00:00"
      #inst "2024-02-01T00:00:00.000-00:00"]),
    :val [18 10 25]}
   (pj/pose :date :val))))


(def v143_l1148 ts-line-pose)


(deftest
 t144_l1150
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
         (mapv
          (fn* [p1__78968#] (.toInstant p1__78968#))
          [#inst "2024-01-01T00:00:00.000-00:00"
           #inst "2024-02-01T00:00:00.000-00:00"
           #inst "2024-03-01T00:00:00.000-00:00"]),
         :val [10 25 18]}
        (pj/pose :date :val)
        pj/plot)))))
   v143_l1148)))


(def
 v146_l1170
 (def
  boxplot-pose
  (->
   {:species ["a" "a" "a" "b" "b" "b" "c" "c" "c"],
    :val [8 10 12 18 20 22 14 15 17]}
   (pj/pose :species :val))))


(def v147_l1175 boxplot-pose)


(deftest
 t148_l1177
 (is
  ((fn
    [v]
    (let
     [layer (-> boxplot-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:lines (pj/svg-summary v)))
      (= :boxplot (:mark layer))
      (= 3 (count (:boxes layer))))))
   v147_l1175)))


(def
 v150_l1192
 (def
  horizontal-boxplot-pose
  (->
   {:val [8 10 12 18 20 22 14 15 17],
    :species ["a" "a" "a" "b" "b" "b" "c" "c" "c"]}
   (pj/pose :val :species))))


(def v151_l1197 horizontal-boxplot-pose)


(deftest
 t152_l1199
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
   v151_l1197)))


(def v154_l1216 scatter-pose)


(deftest
 t155_l1218
 (is
  ((fn
    [_]
    (let
     [p (-> scatter-pose pj/plan :panels first)]
     (and
      (== 0.8 (first (:x-domain p)))
      (== 5.2 (second (:x-domain p))))))
   v154_l1216)))


(def v157_l1247 bar-pose)


(deftest
 t158_l1249
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (<= (first (:y-domain p)) 0)))
   v157_l1247)))


(deftest
 t159_l1257
 (is
  ((fn
    [_]
    (=
     [5 40]
     (->
      bar-pose
      (pj/scale :y {:domain [5 40]})
      pj/plan
      :panels
      first
      :y-domain)))
   v157_l1247)))


(deftest
 t160_l1267
 (is
  ((fn
    [_]
    (let
     [data
      {:day ["mon" "tue" "mon"], :n [1 2 3], :v [2 3 4]}
      lowest
      (fn
       [pose]
       (->
        pose
        (pj/scale :y :log)
        pj/plan
        :panels
        first
        :y-domain
        first))]
     (every?
      (fn [[pose smallest]] (< 0 (lowest pose) smallest))
      [[(pj/lay-bar data :day :v) 2]
       [(pj/lay-bar data :day) 1]
       [(pj/lay-histogram {:x [1 2 2 3 3 3 4 4 4 4]} {:bins 4}) 1]
       [(pj/lay-area data :n :v) 2]
       [(pj/lay-lollipop data :day :v) 2]])))
   v157_l1247)))


(def
 v162_l1291
 (def
  fill-pose
  (->
   {:x ["a" "a" "b" "b"], :g ["m" "n" "m" "n"]}
   (pj/lay-bar :x {:position :fill, :color :g}))))


(def v163_l1296 fill-pose)


(deftest
 t164_l1298
 (is
  ((fn
    [_]
    (let
     [d (:y-domain (-> fill-pose pj/plan :panels first))]
     (and (== 0.0 (first d)) (== 1.0 (second d)))))
   v163_l1296)))


(def v166_l1337 scatter-pose)


(deftest
 t167_l1339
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
   v166_l1337)))


(deftest
 t169_l1353
 (is
  ((fn
    [_]
    (let
     [panels
      (->
       {:a [1 2 3 1.5 2.5 3.5],
        :b [1 2 3 1 2 3],
        :g ["p" "p" "p" "q" "q" "q"]}
       (pj/lay-point :a :b)
       (pj/facet :g)
       pj/plan
       :panels)
      labels
      (mapv
       (fn* [p1__78969#] (-> p1__78969# :x-ticks :labels))
       panels)]
     (and
      (apply = labels)
      (some
       (fn* [p1__78970#] (re-find #"\." p1__78970#))
       (first labels)))))
   v166_l1337)))


(def
 v171_l1371
 (def
  log-scale-pose
  (->
   {:x [0.1 1.0 10.0 100.0 1000.0], :y [5 10 15 20 25]}
   (pj/lay-point :x :y)
   (pj/scale :x :log))))


(def v172_l1377 log-scale-pose)


(deftest
 t173_l1379
 (is
  ((fn
    [_]
    (let
     [p (-> log-scale-pose pj/plan :panels first)]
     (and
      (= [0.1 1.0 10.0 100.0 1000.0] (:values (:x-ticks p)))
      (= ["0.1" "1" "10" "100" "1000"] (:labels (:x-ticks p))))))
   v172_l1377)))


(def v175_l1394 bar-pose)


(deftest
 t176_l1396
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (= ["cat" "dog" "bird" "fish"] (:values (:x-ticks p)))))
   v175_l1394)))


(def
 v178_l1416
 (def
  iris-label-pose
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width))))


(def v179_l1420 iris-label-pose)


(deftest
 t180_l1422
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
   v179_l1420)))


(def v182_l1438 (def x-only-pose (-> small-sample (pj/pose :hours))))


(def v183_l1441 x-only-pose)


(deftest
 t184_l1443
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan x-only-pose)]
     (and (= "hours" (:x-label plan)) (= "count" (:y-label plan)))))
   v183_l1441)))


(def
 v186_l1451
 (def
  explicit-label-pose
  (->
   small-sample
   (pj/lay-point :hours :score)
   (pj/options {:x-label "Length (cm)", :y-label "Width (cm)"}))))


(def v187_l1456 explicit-label-pose)


(deftest
 t188_l1458
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan explicit-label-pose)]
     (and
      (= "Length (cm)" (:x-label plan))
      (= "Width (cm)" (:y-label plan)))))
   v187_l1456)))


(def v190_l1472 colored-pose)


(deftest
 t191_l1474
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan colored-pose))]
     (and (= :g (:title leg)) (= 2 (count (:entries leg))))))
   v190_l1472)))


(def v193_l1486 scatter-pose)


(deftest
 t194_l1488
 (is ((fn [_] (nil? (:legend (pj/plan scatter-pose)))) v193_l1486)))


(def v196_l1493 fixed-color-pose)


(deftest
 t197_l1495
 (is ((fn [_] (nil? (:legend (pj/plan fixed-color-pose)))) v196_l1493)))


(def
 v199_l1500
 (def
  continuous-color-pose
  (->
   {:x [1 2 3], :y [4 5 6], :val [10 20 30]}
   (pj/lay-point :x :y {:color :val}))))


(def v200_l1504 continuous-color-pose)


(deftest
 t201_l1506
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan continuous-color-pose))]
     (and (= :continuous (:type leg)) (= 20 (count (:stops leg))))))
   v200_l1504)))


(def
 v203_l1519
 (def
  size-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :s [10 20 30 40 50]}
   (pj/lay-point :x :y {:size :s}))))


(def v204_l1523 size-legend-pose)


(deftest
 t205_l1525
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
   v204_l1523)))


(def v207_l1546 scatter-pose)


(deftest
 t208_l1548
 (is
  ((fn [_] (nil? (:size-legend (pj/plan scatter-pose)))) v207_l1546)))


(def
 v210_l1557
 (def
  alpha-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :a [0.1 0.3 0.5 0.7 0.9]}
   (pj/lay-point :x :y {:alpha :a}))))


(def v211_l1561 alpha-legend-pose)


(deftest
 t212_l1563
 (is
  ((fn
    [_]
    (let
     [leg (:alpha-legend (pj/plan alpha-legend-pose))]
     (and
      (= :alpha (:type leg))
      (= :a (:title leg))
      (= 4 (count (:entries leg))))))
   v211_l1561)))


(deftest
 t214_l1572
 (is
  ((fn [_] (nil? (:alpha-legend (pj/plan scatter-pose)))) v211_l1561)))


(def
 v216_l1580
 (def
  shape-legend-pose
  (-> grouped-data (pj/lay-point :dose :response {:shape :g}))))


(def v217_l1584 shape-legend-pose)


(deftest
 t218_l1586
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
   v217_l1584)))


(def v220_l1608 scatter-pose)


(def
 v221_l1610
 (def
  full-layout-pose
  (->
   {:x [1 2 3 4 5 6], :y [3 5 4 7 6 8], :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :x :y {:color :g})
   (pj/options {:title "My Plot"}))))


(def v222_l1617 full-layout-pose)


(deftest
 t223_l1619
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
   v222_l1617)))


(def v225_l1642 scatter-pose)


(deftest
 t226_l1644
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
          (fn* [p1__78971#] (get-in p1__78971# [:plan :layout-type]))
          (:sub-plots plan)))))
      (:composite?
       (pj/plan
        (->
         iris
         (pj/lay-point :sepal-length :sepal-width)
         (pj/facet :species {:cols 2}))))
      (:composite?
       (pj/plan (pj/arrange [scatter-pose scatter-pose]))))))
   v225_l1642)))


(def
 v228_l1673
 (def normal-pose (-> animals (pj/lay-bar :animal :count))))


(def v229_l1677 normal-pose)


(def
 v230_l1679
 (def
  flip-pose
  (-> animals (pj/lay-bar :animal :count) (pj/coord :flip))))


(def v231_l1684 flip-pose)


(deftest
 t232_l1686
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
   v231_l1684)))


(def
 v234_l1707
 (def
  flipped-labels-pose
  (-> small-sample (pj/lay-point :hours :score) (pj/coord :flip))))


(def v235_l1712 flipped-labels-pose)


(deftest
 t236_l1714
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan flipped-labels-pose)]
     (and (= "score" (:x-label plan)) (= "hours" (:y-label plan)))))
   v235_l1712)))


(def
 v238_l1731
 (def
  multi-pose
  (->
   small-sample
   (pj/pose :hours :score)
   pj/lay-point
   (pj/lay-smooth {:stat :linear-model}))))


(def v239_l1737 multi-pose)


(deftest
 t240_l1739
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) p (-> multi-pose pj/plan :panels first)]
     (and
      (= 5 (:points s))
      (= 1 (:lines s))
      (= 2 (count (:layers p))))))
   v239_l1737)))


(def
 v242_l1758
 (def
  two-columns-pose
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length)
   (pj/lay-point {:y :sepal-width})
   (pj/lay-point {:y :petal-width}))))


(def v243_l1764 two-columns-pose)


(deftest
 t244_l1766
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
   v243_l1764)))


(def
 v246_l1778
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length)
  (pj/lay-point {:y :sepal-width, :color "#7f7f7f"})
  (pj/lay-point {:y :petal-width})))


(deftest
 t247_l1783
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
   v246_l1778)))


(def
 v249_l1801
 (kind/mermaid
  "\ngraph TD\n  POSE[\"pose + options\"]\n  POSE --> CT[\"Column types\"]\n  POSE --> AE[\"Aesthetics\"]\n  CT --> GR[\"Grouping\"]\n  AE --> GR\n  CT --> ME[\"Layer type\"]\n  GR --> STATS[\"Statistics\"]\n  ME --> STATS\n\n  STATS --> DOM[\"Domains\"]\n  DOM --> TK[\"Ticks\"]\n\n  POSE --> LBL[\"Axis labels\"]\n  AE --> LEG[\"Color legend\"]\n  AE --> SLEG[\"Size legend\"]\n  AE --> ALEG[\"Alpha legend\"]\n  AE --> SHLEG[\"Shape legend\"]\n\n  DOM --> LAYOUT[\"Layout\"]\n  LBL --> LAYOUT\n  LEG --> LAYOUT\n  SLEG --> LAYOUT\n  ALEG --> LAYOUT\n  SHLEG --> LAYOUT\n\n  DOM --> PLOT[\"Rendered plot\"]\n  TK --> PLOT\n  LBL --> PLOT\n  LEG --> PLOT\n  SLEG --> PLOT\n  ALEG --> PLOT\n  SHLEG --> PLOT\n  LAYOUT --> PLOT\n  STATS --> PLOT\n\n  style POSE fill:#e8f5e9\n  style PLOT fill:#fff3e0\n  style STATS fill:#e3f2fd\n  style DOM fill:#e3f2fd\n"))
