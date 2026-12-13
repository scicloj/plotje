(ns
 plotje-book.troubleshooting-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.kindly.v4.kind :as kind]
  [tablecloth.api :as tc]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def v3_l29 (tc/column-names (rdatasets/datasets-iris)))


(deftest t4_l31 (is ((fn [v] (some #{:sepal-length} v)) v3_l29)))


(def
 v6_l37
 (try
  (->
   (tc/dataset {"sepal_length" [5.0 6.0], "sepal_width" [3.0 3.5]})
   (pj/pose :sepal_length :sepal_width)
   pj/lay-point
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t7_l44
 (is ((fn [msg] (re-find #"Column :sepal_\w+.*not found" msg)) v6_l37)))


(def
 v9_l55
 (try
  (->
   (tc/dataset {"sepal length" [5.0 6.0], "sepal width" [3.0 3.5]})
   (pj/pose :sepal-length :sepal-width)
   pj/lay-point
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t10_l62
 (is ((fn [msg] (re-find #"Column :sepal-\w+.*not found" msg)) v9_l55)))


(def
 v12_l86
 (-> (rdatasets/datasets-iris) (pj/pose :species :sepal-width)))


(deftest
 t13_l89
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v12_l86)))


(def
 v15_l93
 (-> (rdatasets/datasets-iris) (pj/lay-point :species :sepal-width)))


(deftest
 t16_l96
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v15_l93)))


(def
 v18_l104
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t19_l108
 (is ((fn [v] (zero? (:points (pj/svg-summary v)))) v18_l104)))


(def
 v21_l117
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/elaborate
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t22_l122
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v21_l117)))


(def
 v24_l140
 (def
  subject-scores
  {:day [1 2 3 4 1 2 3 4 1 2 3 4],
   :score [3 5 4 6 6 7 5 8 8 9 7 10],
   :subject [1 1 1 1 2 2 2 2 3 3 3 3]}))


(def
 v26_l151
 (-> subject-scores (pj/lay-line :day :score {:color :subject})))


(deftest
 t27_l154
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:lines s)) (contains? (:colors s) "rgb(51,51,51)"))))
   v26_l151)))


(def
 v29_l164
 (->
  subject-scores
  (pj/lay-line
   :day
   :score
   {:color :subject, :color-type :categorical})))


(deftest
 t30_l167
 (is ((fn [v] (= 3 (:lines (pj/svg-summary v)))) v29_l164)))


(def
 v32_l190
 (try
  (->
   {:hour [9 9 10 10 11 11], :value [1 2 3 4 5 6]}
   (pj/lay-boxplot :hour :value)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t33_l196
 (is
  ((fn [msg] (re-find #"requires a categorical column" msg)) v32_l190)))


(def
 v35_l203
 (->
  {:hour [9 9 10 10 11 11], :value [1 2 3 4 5 6]}
  (pj/lay-boxplot :hour :value {:x-type :categorical})))


(deftest
 t36_l206
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v35_l203)))


(def
 v38_l229
 (try
  (->
   {:cohort [2020 2021 2022], :n [3 5 4]}
   (pj/lay-bar :cohort :n {:x-type :categorical})
   (pj/lay-text {:x 2021, :y 5.5, :text "the 2021 cohort"})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t39_l236
 (is
  ((fn
    [msg]
    (and
     (re-find #"got 2021 for :x" msg)
     (re-find #"past the ends of this axis" msg)
     (re-find #"\[\"2020\" \"2021\" \"2022\"\]" msg)))
   v38_l229)))


(def
 v41_l245
 (->
  {:cohort [2020 2021 2022], :n [3 5 4]}
  (pj/lay-bar :cohort :n {:x-type :categorical, :color "#a6cee3"})
  (pj/lay-text
   {:x {:value "2021"},
    :y 4.5,
    :align-x :center,
    :text "on the band"})))


(deftest
 t42_l250
 (is
  ((fn
    [fr]
    (=
     ["2020" "2021" "2022"]
     (->> fr pj/plan :panels first :x-domain)))
   v41_l245)))


(def
 v44_l274
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct)
  (pj/lay-text
   :species
   :pct
   {:text :pct, :align-x :center, :offset-y -6})))


(deftest
 t45_l278
 (is
  ((fn
    [fr]
    (=
     [nil -6]
     (->> fr pj/plan :panels first :layers (mapv :offset-y))))
   v44_l274)))


(def
 v47_l294
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct {:color "#a6cee3"})
  (pj/lay-text :species :pct {:text :pct, :align-x :right})
  (pj/coord :flip)))


(deftest
 t48_l299
 (is
  ((fn
    [fr]
    (=
     :right
     (->>
      fr
      pj/plan
      :panels
      first
      :layers
      (filter (fn* [p1__85712#] (= :text (:mark p1__85712#))))
      first
      :style
      :align-x)))
   v47_l294)))


(def
 v50_l330
 (with-out-str
  (->
   (rdatasets/ggplot2-diamonds)
   (pj/lay-point :carat :price {:scale-y :log})
   pj/plan)))


(deftest
 t51_l335
 (is
  ((fn [out] (re-find #"does not recognize.*:scale-y" out)) v50_l330)))


(def
 v53_l340
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/lay-point :carat :price {:alpha 0.1})
  (pj/scale :y :log)))


(deftest
 t54_l344
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v53_l340)))


(def
 v56_l373
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-histogram :sepal-length :sepal-width)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t57_l379
 (is
  ((fn
    [msg]
    (re-find
     #"draws from one column, and was given :sepal-length on :x and :sepal-width on :y"
     msg))
   v56_l373)))


(def
 v59_l384
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t60_l387
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v59_l384)))


(def
 v62_l397
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-bar :species)
   (pj/scale :x :log)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t63_l404
 (is
  ((fn
    [msg]
    (re-find
     #"Log scale on :x requires numeric data, but column :species is non-numeric"
     msg))
   v62_l397)))


(def
 v65_l421
 (try
  (->
   {:x [1 2 3 4 5], :y [2 4 3 5 4]}
   (pj/lay-line :x :y)
   (pj/coord :polar)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t66_l428
 (is
  ((fn [msg] (re-find #"not supported with polar coordinates" msg))
   v65_l421)))


(def
 v68_l434
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day)
  pj/lay-bar
  (pj/coord :polar)))


(deftest
 t69_l439
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v68_l434)))


(def
 v71_l468
 (with-out-str
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/options {:tooltip true})
   (pj/plot {:format :bufimg}))))


(deftest
 t72_l474
 (is
  ((fn
    [out]
    (and
     (re-find #":tooltip asked for" out)
     (re-find #":bufimg format draws no interaction" out)
     (re-find #"The formats that do: :svg" out)
     (re-find
      #"a saved SVG file carries no hover script"
      (with-out-str
       (pj/save
        (pj/options
         (pj/lay-point {:a [1 2], :b [1 2]} :a :b)
         {:tooltip true})
        (str
         (java.io.File/createTempFile "plotje-trouble" ".svg")))))))
   v71_l468)))


(def
 v74_l488
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:tooltip true})))


(deftest
 t75_l492
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (re-find #"data-tooltip" (str (pj/plot v)))))
   v74_l488)))


(def
 v77_l510
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length :sepal-width)
   (pj/lay-point {:facet-col :species})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t78_l517
 (is
  ((fn
    [msg]
    (and
     (re-find #"panel aesthetic" msg)
     (re-find #"read from a pose's mapping" msg)))
   v77_l510)))


(def
 v80_l526
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/facet :species)))


(deftest
 t81_l530
 (is ((fn [v] (= 3 (:panels (pj/svg-summary v)))) v80_l526)))


(def
 v83_l537
 (->
  (pj/arrange
   [(pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
    (pj/lay-point
     (rdatasets/datasets-iris)
     :petal-length
     :petal-width)])
  (pj/facet :species)))


(deftest
 t84_l541
 (is ((fn [v] (= 6 (:panels (pj/svg-summary v)))) v83_l537)))


(def
 v86_l554
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-text {:x 6.5, :y 3.5, :text "mean"})))


(deftest
 t87_l558
 (is ((fn [v] (some #{"mean"} (:texts (pj/svg-summary v)))) v86_l554)))


(def
 v89_l566
 (->
  {:team ["North" "South" "East" "West" "Central"],
   :spend [12 19 15 24 31],
   :revenue [30 45 38 62 74]}
  (pj/lay-point :spend :revenue)
  (pj/lay-text {:x 33, :y :revenue, :text :team})))


(deftest
 t90_l572
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 5 (:points s))
      (every?
       (set (:texts s))
       ["North" "South" "East" "West" "Central"]))))
   v89_l566)))


(deftest
 t92_l585
 (is
  ((fn
    [_]
    (let
     [drawn
      (fn
       [mapping]
       (->>
        (pj/lay-text
         {:spend [1 2], :revenue [3 4], "team" ["North" "South"]}
         :spend
         :revenue
         mapping)
        pj/svg-summary
        :texts
        (filter #{"South" "note" "North"})))]
     (and
      (= ["North" "South"] (drawn {:text "team"}))
      (= ["note" "note"] (drawn {:text "note"})))))
   v89_l566)))


(def v94_l612 (-> (tc/dataset [[1 2] [3 4] [5 7]]) (pj/lay-point 0 1)))


(deftest
 t95_l615
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v94_l612)))


(def
 v97_l624
 (->
  (tc/dataset [[1 2] [3 4] [5 7]])
  (tc/rename-columns [:x :y])
  (pj/lay-point :x :y)))


(deftest
 t98_l628
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v97_l624)))


(def
 v100_l646
 (try
  (->
   (rdatasets/datasets-iris)
   pj/pose
   (pj/lay-point {:y :sepal-width})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t101_l653
 (is
  ((fn
    [msg]
    (and
     (re-find #"pj/lay-point draws from two columns" msg)
     (re-find #"no column on :x" msg)
     (re-find #"It names :y :sepal-width" msg)
     (re-find #"Available columns" msg)))
   v100_l646)))


(def
 v103_l662
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  (pj/lay-point {:y :sepal-width})))


(deftest
 t104_l666
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v103_l662)))


(def
 v106_l681
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :petal-width)
   (pj/facet {:y [:sepal-width :petal-length]})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t107_l688
 (is
  ((fn
    [msg]
    (and
     (re-find #"names :petal-width on :y, and no panel draws it" msg)
     (re-find #":sepal-width and :petal-length on :y" msg)))
   v106_l681)))


(def
 v109_l695
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-length :petal-width]})))


(deftest
 t110_l700
 (is
  ((fn
    [v]
    (=
     {:panels 3, :points 450}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v109_l695)))


(def
 v112_l707
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/lay-point {:y :petal-width})
  (pj/facet {:y [:sepal-width :petal-length]})))


(deftest
 t113_l713
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 600}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v112_l707)))


(def
 v115_l725
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort {:color "#377eb8"})
  (pj/lay-bar :tax :cohort {:color "#e6550d"})))


(deftest
 t116_l729
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (=
       #{"rgb(55,126,184)" "rgb(230,85,13)"}
       (disj (:colors s) "none")))))
   v115_l725)))


(def
 v118_l740
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort {:color "#377eb8"})
  (pj/lay-bar :tax :cohort {:color "#e6550d"})
  (pj/facet {:x [:growth :tax]})))


(deftest
 t119_l745
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 6 (:polygons s))
      (=
       #{"rgb(55,126,184)" "rgb(230,85,13)"}
       (disj (:colors s) "none")))))
   v118_l740)))


(def
 v121_l765
 (->
  (pj/arrange
   [(pj/lay-bar
     {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
     :growth
     :cohort
     {:color "#377eb8"})])
  (pj/arrange
   [(pj/lay-bar
     {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
     :tax
     :cohort
     {:color "#e6550d"})])))


(deftest
 t122_l770
 (is
  ((fn
    [v]
    (let
     [d
      {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
      marks
      (fn
       [pose]
       (mapv
        (fn*
         [p1__85713#]
         (mapv :mark (-> p1__85713# :plan :panels first :layers)))
        (-> pose pj/plan :sub-plots)))]
     (and
      (= 2 (:panels (pj/svg-summary v)))
      (= [[:rect] [:rect]] (marks v))
      (=
       [[:rect :rect]]
       (marks
        (->
         (pj/arrange [(pj/lay-bar d :growth :cohort)])
         (pj/lay-bar :tax :cohort)))))))
   v121_l765)))


(def
 v124_l802
 (def
  template
  (-> (pj/pose nil {:x :x, :y :y, :color :group}) pj/lay-point)))


(def
 v125_l806
 (try
  (-> template (pj/with-data {:x [1 2 3], :y [4 5 6]}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t126_l811
 (is
  ((fn [msg] (re-find #"\[:group\] not present in the dataset" msg))
   v125_l806)))


(def
 v128_l818
 (->
  (pj/pose nil {:x :x, :y :y})
  pj/lay-point
  (pj/with-data {:x [1 2 3], :y [4 5 6]})))


(deftest
 t129_l822
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v128_l818)))


(def
 v131_l838
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (pj/lay-bar :category :value)
  (pj/coord :flip)))


(deftest
 t132_l844
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v131_l838)))


(def
 v134_l850
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (tc/dataset)
  (tc/order-by [:value] :asc)
  (pj/lay-bar :category :value)
  (pj/coord :flip)))


(deftest
 t135_l858
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v134_l850)))


(def
 v137_l867
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (pj/lay-bar :category :value)
  (pj/coord :flip)
  (pj/scale :x {:domain ["C" "B" "A"]})))


(deftest
 t138_l874
 (is
  ((fn
    [v]
    (and
     (= 3 (:polygons (pj/svg-summary v)))
     (= ["C" "B" "A"] (-> v pj/plan :panels first :y-domain))))
   v137_l867)))


(def
 v140_l896
 (->
  {:x [1 2 3 4 5 6], :y [1 1 1 1 1 1], :n [1 4 9 16 25 36]}
  (pj/lay-point :x :y {:size :n})))


(deftest
 t141_l899
 (is
  ((fn
    [fr]
    (let
     [radii
      (fn* [p1__85714#] (sort (:sizes (pj/svg-summary p1__85714#))))
      now
      (radii fr)
      before
      (radii (-> fr (pj/scale :size {:by :linear})))]
     (and
      (= (first now) (first before))
      (= (last now) (last before))
      (every?
       (fn [[a b]] (> a b))
       (map vector (butlast (rest now)) (butlast (rest before)))))))
   v140_l896)))


(def
 v143_l915
 (->
  {:x [1 2 3 4 5 6], :y [1 1 1 1 1 1], :n [1 4 9 16 25 36]}
  (pj/lay-point :x :y {:size :n})
  (pj/scale :size {:by :linear})))


(deftest
 t144_l919
 (is ((fn [v] (= 6 (:points (pj/svg-summary v)))) v143_l915)))


(def
 v146_l932
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/lay-band-h {:y-min 3.0, :y-max 3.0}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t147_l938
 (is
  ((fn
    [msg]
    (and
     (re-find #"requires :y-min < :y-max" msg)
     (re-find #"lay-rule-h" msg)))
   v146_l932)))


(def
 v149_l945
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t150_l949
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v149_l945)))


(def
 v152_l963
 (with-out-str (pj/with-config {:annotation-stroke "firebrick"} nil)))


(deftest
 t153_l966
 (is
  ((fn
    [msg]
    (and
     (re-find #"does not recognize configuration key" msg)
     (re-find #":annotation-stroke was renamed to :rule-color" msg)))
   v152_l963)))


(def
 v155_l976
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})
  (pj/options {:rule-color "firebrick"})))


(deftest
 t156_l981
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v155_l976)))


(def
 v158_l998
 (with-out-str
  (->
   {:team ["red" "green" "blue"], :score [3 5 4]}
   (pj/lay-bar :team :score)
   (pj/lay-text
    {:x {:value "red"}, :y 3, :nudge-x 0.5, :text "note"}))))


(deftest
 t159_l1003
 (is
  ((fn
    [out]
    (and
     (re-find #":nudge-x was renamed to :dx" out)
     (re-find #"Write :dx" out)))
   v158_l998)))


(def
 v161_l1010
 (->
  {:team ["red" "green" "blue"], :score [3 5 4]}
  (pj/lay-bar :team :score {:color "#a6cee3"})
  (pj/lay-text
   {:x {:value "red"},
    :y 3,
    :align-x :center,
    :dx 0.5,
    :offset-y -10,
    :text "half a band"})))


(deftest
 t162_l1015
 (is
  ((fn
    [fr]
    (let
     [under-the-old-name
      (atom nil)
      _
      (with-out-str
       (reset!
        under-the-old-name
        (->
         {:team ["red" "green" "blue"], :score [3 5 4]}
         (pj/lay-bar :team :score {:color "#a6cee3"})
         (pj/lay-text
          {:x {:value "red"},
           :y 3,
           :align-x :center,
           :nudge-x 0.5,
           :offset-y -10,
           :text "half a band"}))))]
     (and
      (= (pj/plot fr) (pj/plot (deref under-the-old-name)))
      (not=
       (pj/plot fr)
       (pj/plot
        (->
         {:team ["red" "green" "blue"], :score [3 5 4]}
         (pj/lay-bar :team :score {:color "#a6cee3"})
         (pj/lay-text
          {:x {:value "red"},
           :y 3,
           :align-x :center,
           :offset-y -10,
           :text "half a band"})))))))
   v161_l1010)))


(def
 v164_l1062
 (->
  {:x [1 2 3], :y [2 4 3], :r [1 2 3]}
  (pj/pose :x :y)
  (pj/lay-line {:size 2})
  (pj/lay-point {:size :r})))


(deftest
 t165_l1067
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (pos? (:lines s)))))
   v164_l1062)))


(def
 v167_l1085
 (def
  points-data
  {:dose [1 1 2 2 3 3],
   :response [10 15 20 25 30 35],
   :batch ["A" "B" "A" "B" "A" "B"]}))


(def
 v168_l1088
 (->
  points-data
  (pj/lay-point :dose :response {:color :batch, :position :dodge})))


(deftest
 t169_l1091
 (is
  ((fn
    [v]
    (let
     [point-xs
      (fn
       [pose]
       (->
        pose
        pj/plan
        :panels
        first
        :layers
        first
        :groups
        (->> (mapcat :xs) sort vec)))]
     (=
      (point-xs v)
      (point-xs
       (->
        points-data
        (pj/lay-point :dose :response {:color :batch}))))))
   v168_l1088)))


(def
 v171_l1113
 (->
  points-data
  (pj/lay-point
   :dose
   :response
   {:color :batch, :position :dodge, :x-type :categorical})))


(deftest
 t172_l1116
 (is
  ((fn
    [v]
    (not=
     (pj/plot v)
     (pj/plot
      (->
       points-data
       (pj/lay-point
        :dose
        :response
        {:color :batch, :x-type :categorical})))))
   v171_l1113)))


(def
 v174_l1133
 (try
  (->
   {:x ["a" "b" "c"], :y ["a" "b" "c"], :v [1 2 3]}
   (pj/lay-tile :x :y)
   pj/plan)
  (catch Throwable t (ex-message t))))


(deftest
 t175_l1139
 (is
  ((fn [msg] (re-find #"requires a numeric column for :x" msg))
   v174_l1133)))


(def
 v177_l1146
 (->
  (for
   [[i day]
    (map-indexed vector ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"])
    hour
    (range 0 24)]
   {:day day,
    :hour hour,
    :v (+ (* 0.3 (Math/sin (* 0.5 hour))) (* 0.2 (mod i 3)))})
  (pj/lay-tile :day :hour {:fill :v})))


(deftest
 t178_l1152
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Sun"])))
   v177_l1146)))


(def
 v180_l1167
 (try
  (->
   {:group [], :measurement []}
   (pj/lay-boxplot :group :measurement)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t181_l1173
 (is
  ((fn
    [msg]
    (re-find
     #"requires a numeric column for :y, but :measurement has no rows"
     msg))
   v180_l1167)))


(def
 v183_l1180
 (try
  (->
   {:group [nil nil], :measurement [nil nil]}
   (pj/lay-boxplot :group :measurement)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t184_l1186
 (is
  ((fn [msg] (re-find #":measurement has no values" msg)) v183_l1180)))


(def
 v186_l1205
 (try
  (-> {:x [1 2], :y [1 2]} (pj/lay-text :x :y {:text :nope}) pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t187_l1211
 (is ((fn [msg] (re-find #"not a label either" msg)) v186_l1205)))


(def
 v189_l1228
 (try
  (->
   {:height [1 2 3], :weight [1 2 3]}
   (pj/lay-point :height :weight)
   (pj/scale :y {:domain [0]})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t190_l1235
 (is
  ((fn [msg] (re-find #"not a pair of two finite numbers" msg))
   v189_l1228)))


(def
 v192_l1252
 (with-out-str
  (pj/save
   (pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
   (str (java.io.File/createTempFile "plotje-book" ".jpg")))))


(deftest
 t193_l1256
 (is
  ((fn
    [out]
    (re-find #"extension \.jpg, which is neither \.svg nor \.png" out))
   v192_l1252)))


(def
 v195_l1337
 (try
  (pj/lay-point
   (rdatasets/datasets-iris)
   [[:sepal-length :sepal-width] [:petal-length :petal-width]])
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t196_l1342
 (is
  ((fn
    [msg]
    (and
     (re-find #"was given pairs of columns" msg)
     (re-find #"pj/arrange" msg)
     (re-find #"pj/matrix data xs ys" msg)))
   v195_l1337)))


(def
 v198_l1350
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/lay-point :displ :year)))


(deftest
 t199_l1354
 (is
  ((fn
    [v]
    (let
     [[lo hi]
      (-> v pj/plan :panels first :y-domain)
      printed
      (with-out-str (pj/plan v))
      hwy
      (:hwy (rdatasets/ggplot2-mpg))]
     (and
      (< lo 50)
      (> hi 2000)
      (< (* 20 (- (reduce max hwy) (reduce min hwy))) (- hi lo))
      (re-find
       #"Note: the :y axis holds :hwy \(12 to 44\), :year \(1999 to 2008\)"
       printed)
      (re-find #"\(pj/facet pose \{:y \[:hwy :year\]\}\)" printed)
      (=
       ""
       (with-out-str
        (->
         (rdatasets/ggplot2-mpg)
         (pj/lay-point :displ :hwy)
         (pj/lay-point :displ :year)))))))
   v198_l1350)))


(def
 v201_l1386
 (pj/with-config
  {:theme {:bg "#1a1a2e"}}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   pj/plot)))


(deftest
 t202_l1391
 (is
  ((fn
    [svg]
    (->>
     svg
     (tree-seq coll? seq)
     (filter map?)
     (some (fn* [p1__85715#] (= "rgb(26,26,46)" (:fill p1__85715#))))))
   v201_l1386)))


(def
 v204_l1409
 (->
  (pj/arrange
   [(->
     (rdatasets/ggplot2-mpg)
     (pj/pose :displ :hwy {:where {:drv "f"}})
     pj/lay-point)
    (->
     (rdatasets/ggplot2-mpg)
     (pj/pose :displ :hwy {:where {:drv "4"}})
     pj/lay-point)])
  (pj/lay-smooth :displ :hwy)))


(deftest
 t205_l1417
 (is
  ((fn
    [v]
    (and
     (=
      {:panels 2, :lines 2, :points 209}
      (select-keys (pj/svg-summary v) [:panels :lines :points]))
     (= "" (with-out-str (pj/plan v)))
     (=
      [[:line :point] [:line :point]]
      (mapv
       (fn*
        [p1__85716#]
        (mapv :mark (-> p1__85716# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))))
   v204_l1409)))


(def
 v207_l1441
 (->
  (pj/arrange
   [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
    (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
  (pj/arrange [(pj/lay-histogram (rdatasets/ggplot2-mpg) :displ)])))


(deftest
 t208_l1445
 (is
  ((fn
    [v]
    (and
     (=
      [[:point] [:point] [:bar]]
      (mapv
       (fn*
        [p1__85717#]
        (mapv :mark (-> p1__85717# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      2
      (count
       (re-seq
        #"axis reads in two units"
        (with-out-str
         (->
          (pj/arrange
           [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
            (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
          (pj/lay-histogram :displ)
          pj/plan)))))
     (=
      [[:bar :point] [:bar :point]]
      (mapv
       (fn*
        [p1__85718#]
        (mapv :mark (-> p1__85718# :plan :panels first :layers)))
       (->
        (pj/arrange
         [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
          (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
        (pj/lay-histogram :displ)
        pj/plan
        :sub-plots)))))
   v207_l1441)))


(def
 v210_l1497
 (->
  {:day
   [#inst "2024-01-01T00:00:00.000-00:00"
    #inst "2024-02-01T00:00:00.000-00:00"
    #inst "2024-03-01T00:00:00.000-00:00"],
   :sales [3 5 4]}
  tc/dataset
  (tc/map-columns
   :day
   [:day]
   (fn* [p1__85719#] (.toInstant p1__85719#)))
  (pj/lay-line :day :sales)))


(deftest
 t211_l1503
 (is
  ((fn
    [v]
    (and
     (false? (-> v pj/plan :panels first :x-ticks :categorical?))
     (= "" (with-out-str (pj/plan v)))
     (re-find
      #"convert them to Instant"
      (with-out-str
       (pj/plan
        (pj/lay-line
         {:day
          [#inst "2024-01-01T00:00:00.000-00:00"
           #inst "2024-02-01T00:00:00.000-00:00"
           #inst "2024-03-01T00:00:00.000-00:00"],
          :sales [3 5 4]}
         :day
         :sales))))))
   v210_l1497)))


(def
 v213_l1534
 (->
  {:quarter ["Q1" "Q2" "Q3" "Q4"],
   :revenue [120 150 140 190],
   :cost [90 100 115 120]}
  (pj/lay-line :quarter [:revenue :cost])
  pj/lay-point))


(deftest
 t214_l1540
 (is
  ((fn
    [v]
    (and
     (=
      {:points 8, :lines 2}
      (select-keys (pj/svg-summary v) [:points :lines]))
     (re-find
      #"leave :y out of it"
      (try
       (->
        {:quarter ["Q1" "Q2" "Q3" "Q4"],
         :revenue [120 150 140 190],
         :cost [90 100 115 120]}
        (pj/lay-line :quarter [:revenue :cost])
        (pj/lay-point {:y :value})
        pj/plan)
       ""
       (catch clojure.lang.ExceptionInfo e (ex-message e))))))
   v213_l1534)))
