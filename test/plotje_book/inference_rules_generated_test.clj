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
 t24_l203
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
 v26_l217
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


(def v27_l223 (-> seedlings pj/lay-point (pj/lay-smooth :day :height)))


(deftest
 t28_l227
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
   v27_l223)))


(def v30_l236 (-> seedlings pj/lay-point (pj/lay-rug :day)))


(deftest
 t31_l240
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 12 (:points s))
      (= 12 (:lines s))
      (some #{"north"} (:texts s)))))
   v30_l236)))


(def v33_l251 (-> seedlings pj/lay-point (pj/lay-smooth :height :day)))


(deftest
 t34_l255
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
   v33_l251)))


(def v36_l265 (-> seedlings (pj/lay-point :day :height) pj/lay-smooth))


(deftest
 t37_l269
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
   v36_l265)))


(def
 v39_l290
 (try
  (-> (rdatasets/datasets-iris) pj/lay-point pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t40_l297
 (is
  ((fn
    [msg]
    (and
     (re-find #"this layer has no column on :x or :y" msg)
     (re-find #"Available columns:" msg)))
   v39_l290)))


(def
 v42_l303
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :petal-length :petal-width {:color :species})))


(deftest
 t43_l306
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v42_l303)))


(def
 v45_l332
 (def
  animals
  {:animal ["cat" "dog" "bird" "fish"], :count [12 8 15 5]}))


(def v46_l336 (def bar-pose (-> animals (pj/lay-bar :animal :count))))


(def v47_l340 bar-pose)


(deftest
 t48_l342
 (is
  ((fn
    [v]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= ["cat" "dog" "bird" "fish"] (:x-domain p))
      (true? (:categorical? (:x-ticks p))))))
   v47_l340)))


(def
 v50_l366
 (def
  temporal-pose
  (->
   {:date
    (mapv
     (fn* [p1__77491#] (.toInstant p1__77491#))
     [#inst "2024-01-01T00:00:00.000-00:00"
      #inst "2024-06-01T00:00:00.000-00:00"
      #inst "2024-12-01T00:00:00.000-00:00"]),
    :val [10 25 18]}
   (pj/lay-point :date :val))))


(def v51_l371 temporal-pose)


(deftest
 t52_l373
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
   v51_l371)))


(def
 v54_l400
 (pj/arrange
  [(->
    {:when
     (mapv
      (fn* [p1__77492#] (.toInstant p1__77492#))
      [#inst "2024-01-15T00:00:00.000-00:00"
       #inst "2024-01-15T06:00:00.000-00:00"]),
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Six hours"}))
   (->
    {:when
     (mapv
      (fn* [p1__77493#] (.toInstant p1__77493#))
      [#inst "2024-01-15T00:00:00.000-00:00"
       #inst "2024-01-18T00:00:00.000-00:00"]),
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Three days"}))
   (->
    {:when
     (mapv
      (fn* [p1__77494#] (.toInstant p1__77494#))
      [#inst "2015-01-15T00:00:00.000-00:00"
       #inst "2024-01-15T00:00:00.000-00:00"]),
     :level [1 2]}
    (pj/lay-point :when :level)
    (pj/options {:title "Nine years"}))]
  {:cols 1, :height 700}))


(deftest
 t55_l412
 (is
  ((fn
    [v]
    (let
     [[six-hours three-days nine-years]
      (mapv
       (fn*
        [p1__77495#]
        (-> p1__77495# :plan :panels first :x-ticks :labels))
       (:sub-plots (pj/plan v)))]
     (and
      (every?
       (fn* [p1__77496#] (re-matches #"\d{2}:\d{2}" p1__77496#))
       six-hours)
      (every?
       (fn*
        [p1__77497#]
        (re-matches #"[A-Z][a-z]{2} \d{2}:\d{2}" p1__77497#))
       three-days)
      (every?
       (fn* [p1__77498#] (re-matches #"\d{4}" p1__77498#))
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
          (fn* [p1__77499#] (.toInstant p1__77499#))
          [#inst "2024-01-15T00:00:00.000-00:00"
           #inst "2024-02-24T00:00:00.000-00:00"]),
         :level [1 2]}
        (pj/lay-point :when :level)
        pj/plan
        :panels
        first
        :x-ticks
        :labels)))))
   v54_l400)))


(def
 v57_l460
 (def
  hour-bar-pose
  (->
   {:hour [9 10 11 12], :count [5 8 12 7]}
   (pj/lay-bar :hour :count {:x-type :categorical}))))


(def v58_l464 hour-bar-pose)


(deftest
 t59_l466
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
   v58_l464)))


(def
 v61_l521
 (def
  colored-pose
  (->
   {:dose [1 2 3 4 5 6],
    :response [3 5 4 7 6 8],
    :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :dose :response {:color :g}))))


(def v62_l527 colored-pose)


(deftest
 t63_l529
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
   v62_l527)))


(def
 v65_l552
 (def
  fixed-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "#E74C3C"}))))


(def v66_l556 fixed-color-pose)


(deftest
 t67_l558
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
   v66_l556)))


(def
 v69_l586
 (-> small-sample (pj/lay-point :hours :score {:color "steelblue"})))


(deftest
 t70_l589
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v69_l586)))


(def
 v72_l629
 (def
  red-color-pose
  (-> small-sample (pj/lay-point :hours :score {:color "red"}))))


(def v73_l633 red-color-pose)


(deftest
 t74_l635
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
          [p1__77500#]
          (re-find
           #"not found in dataset.*not a color either"
           (message p1__77500#)))
         ["face" "fff" "E74C3C"])
        (re-find #"not found in dataset" (message :nosuch))
        (not (re-find #"not a color" (message :nosuch)))
        (= 2 (group-count by-string "red"))
        (= 1 (group-count by-string :red))
        (= 2 (group-count by-keyword :red))
        (= 1 (group-count by-keyword "red"))
        (= 2 (group-count by-string {:column "red"}))
        (= 1 (group-count by-string {:value "red"})))))))
   v73_l633)))


(def v76_l713 colored-pose)


(deftest
 t77_l715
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
   v76_l713)))


(def
 v79_l734
 (->
  {:dose [1 2 3],
   :response [4 5 6],
   :hex ["#EE7733" "#AA3377" "#000000"]}
  (pj/lay-point :dose :response {:color {:column :hex, :scale false}})))


(deftest
 t80_l737
 (is
  ((fn
    [fr]
    (let
     [layer (-> fr pj/plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= 3 (count (:colors (first (:groups layer))))))))
   v79_l734)))


(def
 v82_l758
 (def
  numeric-color-pose
  (->
   {:dose [1 2 3 4 5], :response [2 4 3 5 4], :val [10 20 30 40 50]}
   (pj/lay-point :dose :response {:color :val}))))


(def v83_l764 numeric-color-pose)


(deftest
 t84_l766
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
   v83_l764)))


(def
 v86_l790
 (def
  study-data
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}))


(def
 v88_l799
 (def
  study-continuous-pose
  (-> study-data (pj/lay-line :day :score {:color :subject}))))


(def v89_l803 study-continuous-pose)


(deftest
 t90_l805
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
   v89_l803)))


(def
 v92_l818
 (def
  study-categorical-pose
  (->
   study-data
   (pj/lay-line
    :day
    :score
    {:color :subject, :color-type :categorical}))))


(def v93_l823 study-categorical-pose)


(deftest
 t94_l825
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
   v93_l823)))


(def
 v96_l841
 (->
  {:subject [1 1 1 2 2 2 3 3 3],
   :day [1 2 3 1 2 3 1 2 3],
   :score [5 7 6 3 4 5 8 9 7]}
  (pj/lay-line :day :score {:color :subject, :color-type :categorical})
  pj/lay-point
  (pj/options {:title "Scores by Subject (categorical override)"})))


(deftest
 t97_l849
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:points s)))))
   v96_l841)))


(def
 v99_l859
 (def
  grouped-data
  {:dose [1 2 3 4 5 6],
   :response [3 5 4 7 6 8],
   :g ["a" "a" "a" "b" "b" "b"]}))


(def
 v100_l864
 (def
  explicit-group-pose
  (-> grouped-data (pj/lay-point :dose :response {:group :g}))))


(def v101_l868 explicit-group-pose)


(deftest
 t102_l870
 (is
  ((fn
    [_]
    (let
     [plan
      (pj/plan explicit-group-pose)
      layer
      (-> plan :panels first :layers first)]
     (and (= 2 (count (:groups layer))) (nil? (:legend plan)))))
   v101_l868)))


(def
 v104_l894
 (->
  grouped-data
  (pj/pose :dose :response)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t105_l899
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 1 (:lines s)))))
   v104_l894)))


(def
 v107_l905
 (->
  grouped-data
  (pj/pose :dose :response {:color :g})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t108_l910
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 6 (:points s)) (= 2 (:lines s)))))
   v107_l905)))


(def v110_l956 (-> small-sample (pj/pose :hours :hours)))


(deftest
 t111_l959
 (is
  ((fn
    [v]
    (let
     [mark-of
      (fn [pose] (-> pose pj/plan :panels first :layers first :mark))
      dates
      {:t
       (mapv
        (fn* [p1__77501#] (.toInstant p1__77501#))
        [#inst "2024-01-01T00:00:00.000-00:00"
         #inst "2024-02-01T00:00:00.000-00:00"
         #inst "2024-03-01T00:00:00.000-00:00"]),
       :u
       (mapv
        (fn* [p1__77502#] (.toInstant p1__77502#))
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
   v110_l956)))


(def
 v113_l992
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])))


(deftest
 t114_l995
 (is
  ((fn
    [v]
    (=
     [[:bar] [:point] [:point] [:bar]]
     (mapv
      (fn*
       [p1__77503#]
       (mapv :mark (-> p1__77503# :plan :panels first :layers)))
      (:sub-plots (pj/plan v)))))
   v113_l992)))


(def
 v116_l1009
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])
  pj/elaborate
  :layers))


(deftest
 t117_l1014
 (is
  ((fn
    [layers]
    (= [{:layer-type :histogram} {:layer-type :point}] layers))
   v116_l1009)))


(def
 v119_l1031
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])
  pj/elaborate
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t120_l1036
 (is
  ((fn
    [v]
    (and
     (=
      {:panels 4, :lines 2}
      (select-keys (pj/svg-summary v) [:panels :lines]))
     (=
      (pj/plot v)
      (pj/plot
       (->
        (rdatasets/datasets-iris)
        (pj/matrix [:sepal-length :sepal-width])
        pj/lay-point
        (pj/lay-smooth {:stat :linear-model}))))))
   v119_l1031)))


(def v122_l1049 (def hist-pose (-> small-sample (pj/pose :hours))))


(def v123_l1053 hist-pose)


(deftest
 t124_l1055
 (is
  ((fn
    [v]
    (let
     [layer (-> hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v123_l1053)))


(def
 v126_l1073
 (def
  temporal-hist-pose
  (->
   {:date
    (mapv
     (fn* [p1__77504#] (.toInstant p1__77504#))
     [#inst "2024-01-01T00:00:00.000-00:00"
      #inst "2024-02-01T00:00:00.000-00:00"
      #inst "2024-03-01T00:00:00.000-00:00"
      #inst "2024-04-01T00:00:00.000-00:00"
      #inst "2024-05-01T00:00:00.000-00:00"])}
   (pj/pose :date))))


(def v127_l1078 temporal-hist-pose)


(deftest
 t128_l1080
 (is
  ((fn
    [v]
    (let
     [layer
      (-> temporal-hist-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:polygons (pj/svg-summary v)))
      (= :bar (:mark layer)))))
   v127_l1078)))


(def v130_l1093 (def count-pose (-> animals (pj/pose :animal))))


(def v131_l1097 count-pose)


(deftest
 t132_l1099
 (is
  ((fn
    [v]
    (let
     [layer (-> count-pose pj/plan :panels first :layers first)]
     (and
      (= 4 (:polygons (pj/svg-summary v)))
      (= :rect (:mark layer)))))
   v131_l1097)))


(def
 v134_l1117
 (def count-pose-on-y (-> animals (pj/pose {:y :animal}))))


(def v135_l1121 count-pose-on-y)


(deftest
 t136_l1123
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
   v135_l1121)))


(def v138_l1146 (-> animals (pj/lay-point {:y :count})))


(deftest
 t139_l1149
 (is
  ((fn
    [v]
    (let
     [plan (pj/plan v)]
     (and
      (= "animal" (:x-label plan))
      (= "count" (:y-label plan))
      (= 4 (:points (pj/svg-summary v))))))
   v138_l1146)))


(def v141_l1160 (-> animals (pj/lay-bar {:y :animal})))


(deftest
 t142_l1163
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
   v141_l1160)))


(def
 v144_l1173
 (def num-num-pose (-> small-sample (pj/pose :hours :score))))


(def v145_l1176 num-num-pose)


(deftest
 t146_l1178
 (is
  ((fn
    [v]
    (let
     [layer (-> num-num-pose pj/plan :panels first :layers first)]
     (and
      (= 5 (:points (pj/svg-summary v)))
      (= :point (:mark layer)))))
   v145_l1176)))


(def
 v148_l1193
 (def
  ts-line-pose
  (->
   {:date
    (mapv
     (fn* [p1__77505#] (.toInstant p1__77505#))
     [#inst "2024-03-01T00:00:00.000-00:00"
      #inst "2024-01-01T00:00:00.000-00:00"
      #inst "2024-02-01T00:00:00.000-00:00"]),
    :val [18 10 25]}
   (pj/pose :date :val))))


(def v149_l1198 ts-line-pose)


(deftest
 t150_l1200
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
          (fn* [p1__77506#] (.toInstant p1__77506#))
          [#inst "2024-01-01T00:00:00.000-00:00"
           #inst "2024-02-01T00:00:00.000-00:00"
           #inst "2024-03-01T00:00:00.000-00:00"]),
         :val [10 25 18]}
        (pj/pose :date :val)
        pj/plot)))))
   v149_l1198)))


(def
 v152_l1220
 (def
  boxplot-pose
  (->
   {:species ["a" "a" "a" "b" "b" "b" "c" "c" "c"],
    :val [8 10 12 18 20 22 14 15 17]}
   (pj/pose :species :val))))


(def v153_l1225 boxplot-pose)


(deftest
 t154_l1227
 (is
  ((fn
    [v]
    (let
     [layer (-> boxplot-pose pj/plan :panels first :layers first)]
     (and
      (pos? (:lines (pj/svg-summary v)))
      (= :boxplot (:mark layer))
      (= 3 (count (:boxes layer))))))
   v153_l1225)))


(def
 v156_l1242
 (def
  horizontal-boxplot-pose
  (->
   {:val [8 10 12 18 20 22 14 15 17],
    :species ["a" "a" "a" "b" "b" "b" "c" "c" "c"]}
   (pj/pose :val :species))))


(def v157_l1247 horizontal-boxplot-pose)


(deftest
 t158_l1249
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
   v157_l1247)))


(def v160_l1266 scatter-pose)


(deftest
 t161_l1268
 (is
  ((fn
    [_]
    (let
     [p (-> scatter-pose pj/plan :panels first)]
     (and
      (== 0.8 (first (:x-domain p)))
      (== 5.2 (second (:x-domain p))))))
   v160_l1266)))


(def v163_l1297 bar-pose)


(deftest
 t164_l1299
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (<= (first (:y-domain p)) 0)))
   v163_l1297)))


(deftest
 t165_l1307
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
   v163_l1297)))


(deftest
 t166_l1317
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
   v163_l1297)))


(def
 v168_l1341
 (def
  fill-pose
  (->
   {:x ["a" "a" "b" "b"], :g ["m" "n" "m" "n"]}
   (pj/lay-bar :x {:position :fill, :color :g}))))


(def v169_l1346 fill-pose)


(deftest
 t170_l1348
 (is
  ((fn
    [_]
    (let
     [d (:y-domain (-> fill-pose pj/plan :panels first))]
     (and (== 0.0 (first d)) (== 1.0 (second d)))))
   v169_l1346)))


(def v172_l1387 scatter-pose)


(deftest
 t173_l1389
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
   v172_l1387)))


(deftest
 t175_l1403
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
       (fn* [p1__77507#] (-> p1__77507# :x-ticks :labels))
       panels)]
     (and
      (apply = labels)
      (some
       (fn* [p1__77508#] (re-find #"\." p1__77508#))
       (first labels)))))
   v172_l1387)))


(def
 v177_l1421
 (def
  log-scale-pose
  (->
   {:x [0.1 1.0 10.0 100.0 1000.0], :y [5 10 15 20 25]}
   (pj/lay-point :x :y)
   (pj/scale :x :log))))


(def v178_l1427 log-scale-pose)


(deftest
 t179_l1429
 (is
  ((fn
    [_]
    (let
     [p (-> log-scale-pose pj/plan :panels first)]
     (and
      (= [0.1 1.0 10.0 100.0 1000.0] (:values (:x-ticks p)))
      (= ["0.1" "1" "10" "100" "1000"] (:labels (:x-ticks p))))))
   v178_l1427)))


(def v181_l1444 bar-pose)


(deftest
 t182_l1446
 (is
  ((fn
    [_]
    (let
     [p (-> bar-pose pj/plan :panels first)]
     (= ["cat" "dog" "bird" "fish"] (:values (:x-ticks p)))))
   v181_l1444)))


(def
 v184_l1466
 (def
  iris-label-pose
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width))))


(def v185_l1470 iris-label-pose)


(deftest
 t186_l1472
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
   v185_l1470)))


(def v188_l1488 (def x-only-pose (-> small-sample (pj/pose :hours))))


(def v189_l1491 x-only-pose)


(deftest
 t190_l1493
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan x-only-pose)]
     (and (= "hours" (:x-label plan)) (= "count" (:y-label plan)))))
   v189_l1491)))


(def
 v192_l1501
 (def
  explicit-label-pose
  (->
   small-sample
   (pj/lay-point :hours :score)
   (pj/options {:x-label "Length (cm)", :y-label "Width (cm)"}))))


(def v193_l1506 explicit-label-pose)


(deftest
 t194_l1508
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan explicit-label-pose)]
     (and
      (= "Length (cm)" (:x-label plan))
      (= "Width (cm)" (:y-label plan)))))
   v193_l1506)))


(def v196_l1522 colored-pose)


(deftest
 t197_l1524
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan colored-pose))]
     (and (= :g (:title leg)) (= 2 (count (:entries leg))))))
   v196_l1522)))


(def v199_l1536 scatter-pose)


(deftest
 t200_l1538
 (is ((fn [_] (nil? (:legend (pj/plan scatter-pose)))) v199_l1536)))


(def v202_l1543 fixed-color-pose)


(deftest
 t203_l1545
 (is ((fn [_] (nil? (:legend (pj/plan fixed-color-pose)))) v202_l1543)))


(def
 v205_l1550
 (def
  continuous-color-pose
  (->
   {:x [1 2 3], :y [4 5 6], :val [10 20 30]}
   (pj/lay-point :x :y {:color :val}))))


(def v206_l1554 continuous-color-pose)


(deftest
 t207_l1556
 (is
  ((fn
    [_]
    (let
     [leg (:legend (pj/plan continuous-color-pose))]
     (and (= :continuous (:type leg)) (= 20 (count (:stops leg))))))
   v206_l1554)))


(def
 v209_l1569
 (def
  size-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :s [10 20 30 40 50]}
   (pj/lay-point :x :y {:size :s}))))


(def v210_l1573 size-legend-pose)


(deftest
 t211_l1575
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
   v210_l1573)))


(def v213_l1596 scatter-pose)


(deftest
 t214_l1598
 (is
  ((fn [_] (nil? (:size-legend (pj/plan scatter-pose)))) v213_l1596)))


(def
 v216_l1607
 (def
  alpha-legend-pose
  (->
   {:x [1 2 3 4 5], :y [1 2 3 4 5], :a [0.1 0.3 0.5 0.7 0.9]}
   (pj/lay-point :x :y {:alpha :a}))))


(def v217_l1611 alpha-legend-pose)


(deftest
 t218_l1613
 (is
  ((fn
    [_]
    (let
     [leg (:alpha-legend (pj/plan alpha-legend-pose))]
     (and
      (= :alpha (:type leg))
      (= :a (:title leg))
      (= 4 (count (:entries leg))))))
   v217_l1611)))


(deftest
 t220_l1622
 (is
  ((fn [_] (nil? (:alpha-legend (pj/plan scatter-pose)))) v217_l1611)))


(def
 v222_l1630
 (def
  shape-legend-pose
  (-> grouped-data (pj/lay-point :dose :response {:shape :g}))))


(def v223_l1634 shape-legend-pose)


(deftest
 t224_l1636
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
   v223_l1634)))


(def v226_l1658 scatter-pose)


(def
 v227_l1660
 (def
  full-layout-pose
  (->
   {:x [1 2 3 4 5 6], :y [3 5 4 7 6 8], :g ["a" "a" "a" "b" "b" "b"]}
   (pj/lay-point :x :y {:color :g})
   (pj/options {:title "My Plot"}))))


(def v228_l1667 full-layout-pose)


(deftest
 t229_l1669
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
   v228_l1667)))


(def v231_l1692 scatter-pose)


(deftest
 t232_l1694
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
          (fn* [p1__77509#] (get-in p1__77509# [:plan :layout-type]))
          (:sub-plots plan)))))
      (:composite?
       (pj/plan
        (->
         iris
         (pj/lay-point :sepal-length :sepal-width)
         (pj/facet :species {:cols 2}))))
      (:composite?
       (pj/plan (pj/arrange [scatter-pose scatter-pose]))))))
   v231_l1692)))


(def
 v234_l1723
 (def normal-pose (-> animals (pj/lay-bar :animal :count))))


(def v235_l1727 normal-pose)


(def
 v236_l1729
 (def
  flip-pose
  (-> animals (pj/lay-bar :animal :count) (pj/coord :flip))))


(def v237_l1734 flip-pose)


(deftest
 t238_l1736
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
   v237_l1734)))


(def
 v240_l1757
 (def
  flipped-labels-pose
  (-> small-sample (pj/lay-point :hours :score) (pj/coord :flip))))


(def v241_l1762 flipped-labels-pose)


(deftest
 t242_l1764
 (is
  ((fn
    [_]
    (let
     [plan (pj/plan flipped-labels-pose)]
     (and (= "score" (:x-label plan)) (= "hours" (:y-label plan)))))
   v241_l1762)))


(def
 v244_l1781
 (def
  multi-pose
  (->
   small-sample
   (pj/pose :hours :score)
   pj/lay-point
   (pj/lay-smooth {:stat :linear-model}))))


(def v245_l1787 multi-pose)


(deftest
 t246_l1789
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) p (-> multi-pose pj/plan :panels first)]
     (and
      (= 5 (:points s))
      (= 1 (:lines s))
      (= 2 (count (:layers p))))))
   v245_l1787)))


(def
 v248_l1808
 (def
  two-columns-pose
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length)
   (pj/lay-point {:y :sepal-width})
   (pj/lay-point {:y :petal-width}))))


(def v249_l1814 two-columns-pose)


(deftest
 t250_l1816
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
   v249_l1814)))


(def
 v252_l1828
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length)
  (pj/lay-point {:y :sepal-width, :color "#7f7f7f"})
  (pj/lay-point {:y :petal-width})))


(deftest
 t253_l1833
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
   v252_l1828)))


(def
 v255_l1851
 (kind/mermaid
  "\ngraph TD\n  POSE[\"pose + options\"]\n  POSE --> CT[\"Column types\"]\n  POSE --> AE[\"Aesthetics\"]\n  CT --> GR[\"Grouping\"]\n  AE --> GR\n  CT --> ME[\"Layer type\"]\n  GR --> STATS[\"Statistics\"]\n  ME --> STATS\n\n  STATS --> DOM[\"Domains\"]\n  DOM --> TK[\"Ticks\"]\n\n  POSE --> LBL[\"Axis labels\"]\n  AE --> LEG[\"Color legend\"]\n  AE --> SLEG[\"Size legend\"]\n  AE --> ALEG[\"Alpha legend\"]\n  AE --> SHLEG[\"Shape legend\"]\n\n  DOM --> LAYOUT[\"Layout\"]\n  LBL --> LAYOUT\n  LEG --> LAYOUT\n  SLEG --> LAYOUT\n  ALEG --> LAYOUT\n  SHLEG --> LAYOUT\n\n  DOM --> PLOT[\"Rendered plot\"]\n  TK --> PLOT\n  LBL --> PLOT\n  LEG --> PLOT\n  SLEG --> PLOT\n  ALEG --> PLOT\n  SHLEG --> PLOT\n  LAYOUT --> PLOT\n  STATS --> PLOT\n\n  style POSE fill:#e8f5e9\n  style PLOT fill:#fff3e0\n  style STATS fill:#e3f2fd\n  style DOM fill:#e3f2fd\n"))
