(ns
 plotje-book.architecture-generated-test
 (:require
  [clojure.string :as str]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.plotje.api :as pj]
  [scicloj.plotje.impl.pose :as pose]
  [scicloj.plotje.impl.plan :as plan]
  [clojure.test :refer [deftest is]]))


(def
 v3_l35
 (kind/mermaid
  "\ngraph LR\n  X[\"Raw data\"] -->|pj/->pose| B[\"Pose\"]\n  B -->|pj/options pj/lay-* ...| B\n  B -->|pj/elaborate| E[\"Elaborated pose\"]\n  E -->|pj/pose->draft| D[\"Draft\"]\n  D -->|pj/draft->plan| P[\"Plan\"]\n  P -->|pj/plan->membrane| M[\"Membrane\"]\n  M -->|pj/membrane->plot| F[\"Plot\"]\n  style X fill:#eee,stroke-dasharray:3 3\n  style B fill:#d1c4e9\n  style E fill:#d1c4e9\n  style D fill:#e8f5e9\n  style P fill:#fff3e0\n  style M fill:#e3f2fd\n  style F fill:#fce4ec\n"))


(def
 v5_l179
 (def
  trace-pose
  (->
   (rdatasets/datasets-iris)
   (pj/pose :petal-length :petal-width {:color :species})
   pj/lay-point
   (pj/lay-smooth {:stat :linear-model}))))


(def v7_l187 trace-pose)


(deftest
 t8_l189
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v7_l187)))


(def v10_l197 (kind/pprint trace-pose))


(deftest
 t11_l199
 (is
  ((fn
    [v]
    (and
     (pj/pose? v)
     (=
      [:petal-length :petal-width :species]
      [(:x (:mapping v)) (:y (:mapping v)) (:color (:mapping v))])
     (= 2 (count (:layers v)))
     (= [:point :smooth] (mapv :layer-type (:layers v)))))
   v10_l197)))


(def v13_l217 (= trace-pose (pj/elaborate trace-pose)))


(deftest t14_l219 (is (true? v13_l217)))


(def
 v16_l224
 (->
  (rdatasets/datasets-iris)
  (pj/pose :petal-length :petal-width {:color :species})
  pj/elaborate
  :layers))


(deftest
 t17_l229
 (is
  ((fn
    [layers]
    (let
     [lean
      (pj/pose
       (rdatasets/datasets-iris)
       :petal-length
       :petal-width
       {:color :species})]
     (and
      (= [{:layer-type :point}] layers)
      (=
       (pj/svg-summary lean)
       (->
        lean
        pj/pose->draft
        pj/draft->plan
        (pj/plan->plot :svg {})
        pj/svg-summary)
       (pj/svg-summary (pj/elaborate lean))))))
   v16_l224)))


(def v19_l270 (def trace-draft (pj/pose->draft trace-pose)))


(def v20_l273 (kind/pprint trace-draft))


(deftest
 t21_l275
 (is
  ((fn
    [d]
    (and
     (pj/leaf-draft? d)
     (= 2 (count (:layers d)))
     (let
      [layers (:layers d)]
      (and
       (= [:point :line] (mapv :mark layers))
       (every?
        (fn* [p1__93572#] (= :petal-length (:x p1__93572#)))
        layers)
       (every?
        (fn* [p1__93573#] (= :petal-width (:y p1__93573#)))
        layers)
       (every?
        (fn* [p1__93574#] (= :species (:color p1__93574#)))
        layers)))
     (= {} (:opts d))))
   v20_l273)))


(def v23_l292 (def trace-plan (pj/draft->plan trace-draft)))


(def v25_l299 (kind/pprint trace-plan))


(deftest
 t26_l301
 (is
  ((fn
    [v]
    (and
     (pj/leaf-plan? v)
     (= 1 (count (:panels v)))
     (some? (:total-width v))
     (some? (:total-height v))
     (= 3 (count (get-in v [:legend :entries])))
     (let
      [layers (:layers (first (:panels v)))]
      (and
       (= [:point :line] (mapv :mark layers))
       (= 3 (count (:groups (first layers))))
       (= 3 (count (:groups (second layers))))))))
   v25_l299)))


(def v28_l313 (pj/valid-plan? trace-plan))


(deftest t29_l315 (is (true? v28_l313)))


(def v31_l324 (def trace-membrane (pj/plan->membrane trace-plan)))


(def
 v33_l331
 (select-keys trace-membrane [:width :height :plotje/title]))


(deftest
 t34_l333
 (is
  ((fn
    [m]
    (and
     (= #{:width :height} (set (keys m)))
     (== (:total-width trace-plan) (:width m))
     (== (:total-height trace-plan) (:height m))))
   v33_l331)))


(def
 v36_l340
 (->>
  trace-membrane
  :drawables
  (mapv (fn* [p1__93575#] (.getSimpleName (class p1__93575#))))))


(deftest
 t37_l344
 (is
  ((fn [names] (and (seq names) (every? #{"Translate"} names)))
   v36_l340)))


(def
 v39_l366
 (def trace-plot (pj/membrane->plot trace-membrane :svg {})))


(def v41_l373 (pj/svg-summary trace-plot))


(deftest
 t42_l375
 (is
  ((fn
    [s]
    (and
     (vector? trace-plot)
     (= :svg (first trace-plot))
     (= 1 (:panels s))
     (= 150 (:points s))
     (= 3 (:lines s))))
   v41_l373)))


(def v44_l383 (kind/hiccup trace-plot))


(deftest
 t45_l385
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v44_l383)))


(def
 v47_l429
 (kind/mermaid
  "\ngraph LR\n  X[\"Raw data\"] --> B[\"Pose\"] --> E[\"Elaborated pose\"] --> D[\"Draft\"] --> P[\"Plan\"] --> M[\"Membrane\"] --> F[\"Plot\"]\n  X -.->|pj/pose| B\n  X -.->|pj/draft| D\n  X -.->|pj/plan| P\n  X -.->|pj/membrane| M\n  X -.->|pj/plot| F\n  style X fill:#eee,stroke-dasharray:3 3\n  style B fill:#d1c4e9\n  style E fill:#d1c4e9\n  style D fill:#e8f5e9\n  style P fill:#fff3e0\n  style M fill:#e3f2fd\n  style F fill:#fce4ec\n"))


(def
 v49_l566
 (let
  [pose-with-opts
   (->
    trace-pose
    (pj/options
     {:title "Iris Petals", :x-label "Petal length", :width 700}))
   via-plan
   (pj/plan pose-with-opts)
   via-arrows
   (->
    pose-with-opts
    pj/->pose
    pj/elaborate
    pj/pose->draft
    pj/draft->plan)]
  {:title-match (= (:title via-plan) (:title via-arrows)),
   :x-label-match (= (:x-label via-plan) (:x-label via-arrows)),
   :width-match (= (:width via-plan) (:width via-arrows)),
   :title (:title via-plan),
   :x-label (:x-label via-plan),
   :width (:width via-plan)}))


(deftest
 t50_l583
 (is
  ((fn
    [m]
    (and
     (:title-match m)
     (:x-label-match m)
     (:width-match m)
     (= "Iris Petals" (:title m))
     (= "Petal length" (:x-label m))
     (= 700 (:width m))))
   v49_l566)))


(def
 v52_l610
 (pj/pose {:x [1 2 3 4 5], :y [2 4 3 5 4], :g [:a :a :b :b :b]}))


(deftest
 t53_l614
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 5 (:points s))
      (=
       2
       (count
        (filter
         (fn* [p1__93576#] (.startsWith p1__93576# "rgb"))
         (:colors s)))))))
   v52_l610)))


(def
 v55_l685
 (->>
  (->
   {:a [1 2 3 4], :b [2 4 3 5], :c ["u" "u" "v" "v"]}
   pj/->pose
   pj/lay-point
   (pj/lay-smooth :a :b)
   pj/pose->draft)
  :layers
  (mapv
   (fn* [p1__93577#] (select-keys p1__93577# [:mark :x :y :color])))))


(deftest
 t56_l693
 (is
  ((fn
    [layers]
    (=
     [{:mark :point, :x :a, :y :b, :color :c}
      {:mark :line, :x :a, :y :b, :color :c}]
     layers))
   v55_l685)))


(def
 v58_l709
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :class :hwy)
  pj/elaborate
  :layers))


(deftest
 t59_l714
 (is
  ((fn
    [layers]
    (and
     (= [{:layer-type :boxplot}] layers)
     (=
      (-> (rdatasets/ggplot2-mpg) (pj/pose :class :hwy) pj/lay-boxplot)
      (->
       (rdatasets/ggplot2-mpg)
       (pj/pose :class :hwy)
       pj/elaborate))))
   v58_l709)))


(def
 v61_l727
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :class :hwy)
  pj/elaborate
  pj/lay-point))


(deftest
 t62_l732
 (is
  ((fn
    [v]
    (=
     {:polygons 7, :points 253}
     (select-keys (pj/svg-summary v) [:polygons :points])))
   v61_l727)))


(def
 v64_l764
 (def
  composite-pose
  (->
   (rdatasets/datasets-iris)
   (pj/arrange
    [{:x :petal-length, :y :petal-width}
     {:x :sepal-length, :y :sepal-width}])
   (pj/pose {:color :species}))))


(def v65_l770 composite-pose)


(deftest
 t66_l772
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 300 (:points s)))))
   v65_l770)))


(def v68_l780 (-> composite-pose pj/draft kind/pprint))


(deftest
 t69_l784
 (is
  ((fn [d] (and (pj/composite-draft? d) (= 2 (count (:sub-drafts d)))))
   v68_l780)))


(def
 v71_l795
 (-> composite-pose pj/draft :sub-drafts first (update :draft count)))


(deftest
 t72_l801
 (is
  ((fn
    [sub-draft]
    (and
     (= #{:path :draft :opts :rect} (set (keys sub-draft)))
     (= [0 0] (:path sub-draft))
     (= 1 (:draft sub-draft))
     (true? (-> sub-draft :opts :suppress-color-legend))))
   v71_l795)))


(def v74_l823 (pj/plan composite-pose))


(deftest
 t75_l825
 (is
  ((fn [p] (and (pj/composite-plan? p) (= 2 (count (:sub-plots p)))))
   v74_l823)))


(def
 v77_l831
 (-> composite-pose pj/plan :sub-plots first :plan pj/leaf-plan?))


(deftest t78_l838 (is (true? v77_l831)))


(def
 v80_l845
 (->
  composite-pose
  pj/membrane
  (select-keys [:width :height :plotje/title])))


(deftest
 t81_l849
 (is
  ((fn [m] (and (number? (:width m)) (number? (:height m)))) v80_l845)))


(def
 v82_l852
 (->>
  composite-pose
  pj/membrane
  :drawables
  (mapv (fn* [p1__93578#] (.getSimpleName (class p1__93578#))))))


(deftest
 t83_l857
 (is ((fn [names] (every? #{"Translate"} names)) v82_l852)))


(def v85_l862 (-> composite-pose pj/plot pj/svg-summary))


(deftest
 t86_l866
 (is ((fn [s] (and (= 2 (:panels s)) (= 300 (:points s)))) v85_l862)))


(def
 v88_l895
 (def
  north
  {:week ["w1" "w1" "w2" "w2"],
   :age ["adults" "children" "adults" "children"],
   :visits [30 20 25 15]}))


(def
 v89_l900
 (def
  south
  {:week ["w1" "w1" "w2" "w2"],
   :age ["adults" "children" "adults" "children"],
   :visits [60 45 50 40]}))


(def
 v90_l905
 (def
  arranged-clinics
  (pj/arrange
   [(pj/lay-bar north :week :visits {:color :age, :position :stack})
    (pj/lay-bar south :week :visits {:color :age, :position :stack})]
   {:share-scales #{:y}})))


(def v91_l910 arranged-clinics)


(deftest
 t92_l912
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v91_l910)))


(def
 v93_l914
 (def
  faceted-clinics
  (->
   {:clinic
    ["north" "north" "north" "north" "south" "south" "south" "south"],
    :week ["w1" "w1" "w2" "w2" "w1" "w1" "w2" "w2"],
    :age
    ["adults"
     "children"
     "adults"
     "children"
     "adults"
     "children"
     "adults"
     "children"],
    :visits [30 20 25 15 60 45 50 40]}
   (pj/lay-bar :week :visits {:color :age, :position :stack})
   (pj/facet :clinic))))


(def v94_l923 faceted-clinics)


(deftest
 t95_l925
 (is
  ((fn
    [v]
    (and
     (pj/composite-plan? (pj/plan arranged-clinics))
     (not (pj/composite-plan? (pj/plan v)))
     (= 2 (count (:panels (pj/plan v))))))
   v94_l923)))


(def v97_l939 (->> arranged-clinics pj/draft :sub-drafts (mapv :share)))


(deftest
 t98_l944
 (is
  ((fn [shares] (= [{:y {:group 0}} {:y {:group 0}}] shares))
   v97_l939)))


(def
 v100_l963
 (->>
  arranged-clinics
  pj/draft
  :sub-drafts
  (mapv
   (fn
    [sub-draft]
    (plan/draft->extents (:draft sub-draft) (:opts sub-draft))))))


(deftest
 t101_l969
 (is
  ((fn [extents] (= [[0.0 50.0] [0.0 105.0]] (mapv :y extents)))
   v100_l963)))


(def
 v103_l980
 (->>
  arranged-clinics
  pj/plan
  :sub-plots
  (mapv (fn [sub-plot] (:y-scale-domain (:opts sub-plot))))))


(deftest
 t104_l985
 (is ((fn [domains] (= [[0.0 105.0] [0.0 105.0]] domains)) v103_l980)))


(def
 v106_l990
 (->>
  arranged-clinics
  pj/plan
  :sub-plots
  (mapv
   (fn [sub-plot] (:y-domain (first (:panels (:plan sub-plot))))))))


(deftest
 t107_l995
 (is
  ((fn
    [domains]
    (and (apply = domains) (< 105.0 (second (first domains)))))
   v106_l990)))


(def v109_l1015 (->> faceted-clinics pj/plan :panels (mapv :y-domain)))


(deftest
 t110_l1020
 (is
  ((fn
    [domains]
    (=
     domains
     (mapv
      (fn [sub-plot] (:y-domain (first (:panels (:plan sub-plot)))))
      (:sub-plots (pj/plan arranged-clinics)))))
   v109_l1015)))


(def
 v112_l1039
 (def
  weekly-visits
  {:week [1 2 3 4], :adults [30 25 28 35], :children [20 15 18 22]}))


(def
 v113_l1044
 (def
  series-by-key
  (->
   weekly-visits
   (pj/lay-line :week [:adults :children])
   (pj/facet :series))))


(def v114_l1049 series-by-key)


(deftest
 t115_l1051
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v114_l1049)))


(def
 v117_l1057
 (-> series-by-key pose/expand-facet-nodes (dissoc :data) kind/pprint))


(deftest
 t118_l1062
 (is
  ((fn
    [expanded]
    (and
     (= {:x :week} (:mapping expanded))
     (=
      [{:y :adults} {:y :children}]
      (mapv :mapping (mapcat :poses (:poses expanded))))))
   v117_l1057)))


(def v120_l1074 (->> series-by-key pj/draft :sub-drafts (mapv :share)))


(deftest
 t121_l1079
 (is
  ((fn [shares] (= [{:x {:group 0}} {:x {:group 0}}] shares))
   v120_l1074)))


(def
 v123_l1108
 (kind/table
  {:column-names
   ["Mistake" "Reported by" "First sentence of the message"],
   :row-vectors
   (for
    [[mistake build]
     [["A second column given to pj/lay-histogram"
       (fn* [] (pj/lay-histogram weekly-visits :adults :children))]
      ["Pairs of columns given to pj/pose"
       (fn*
        []
        (pj/pose weekly-visits [[:week :adults] [:week :children]]))]
      ["A key pj/facet's map does not accept"
       (fn*
        []
        (->
         weekly-visits
         (pj/lay-point :week :adults)
         (pj/facet {:y [:adults :children], :z [:week]})))]
      ["A column the data lacks"
       (fn* [] (pj/lay-point weekly-visits :week :teens))]
      ["A layer left without a column, on data of four columns"
       (fn*
        []
        (pj/lay-point (assoc weekly-visits :seniors [5 6 7 8])))]
      ["A category and a number on one axis"
       (fn*
        []
        (->
         north
         (pj/lay-point :visits :week)
         (pj/lay-point :age :week)))]
      ["A layer naming a column no cell has, on a facet over columns or an arrangement"
       (fn*
        []
        (->
         weekly-visits
         (pj/pose {:x :week})
         (pj/lay-point {:y :week})
         (pj/facet {:y [:adults :children]})))]
      ["A bar of two categorical columns"
       (fn* [] (pj/lay-bar north :week :age))]
      ["A mark polar coordinates cannot draw"
       (fn*
        []
        (->
         weekly-visits
         (pj/lay-line :week :adults)
         (pj/coord :polar)))]
      ["Panels too small for the canvas"
       (fn*
        []
        (->
         north
         (pj/lay-point :week :visits)
         (pj/facet :age)
         (pj/options {:width 60})))]]]
    (let
     [report
      (fn
       [step f]
       (try
        (f)
        nil
        (catch
         Exception
         e
         [mistake
          step
          (first (str/split (ex-message e) #"(?<=\.) "))])))
      pose
      (try (build) (catch Exception _ nil))]
     (or
      (report "the call" build)
      (report "pj/elaborate" (fn* [] (pj/elaborate pose)))
      (report
       "pj/pose->draft"
       (fn* [] (-> pose pj/elaborate pj/pose->draft)))
      (report
       "pj/draft->plan"
       (fn*
        []
        (-> pose pj/elaborate pj/pose->draft pj/draft->plan))))))}))


(deftest
 t124_l1160
 (is
  ((fn
    [table]
    (=
     (concat
      (repeat 3 "the call")
      (repeat 3 "pj/pose->draft")
      ["pj/elaborate"]
      (repeat 3 "pj/draft->plan"))
     (map second (:row-vectors table))))
   v123_l1108)))
