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
 v12_l87
 (-> (rdatasets/datasets-iris) (pj/pose :species :sepal-width)))


(deftest
 t13_l90
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v12_l87)))


(def
 v15_l94
 (-> (rdatasets/datasets-iris) (pj/lay-point :species :sepal-width)))


(deftest
 t16_l97
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v15_l94)))


(def
 v18_l105
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t19_l109
 (is ((fn [v] (zero? (:points (pj/svg-summary v)))) v18_l105)))


(def
 v21_l118
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/elaborate
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t22_l123
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v21_l118)))


(def
 v24_l141
 (def
  subject-scores
  {:day [1 2 3 4 1 2 3 4 1 2 3 4],
   :score [3 5 4 6 6 7 5 8 8 9 7 10],
   :subject [1 1 1 1 2 2 2 2 3 3 3 3]}))


(def
 v26_l152
 (-> subject-scores (pj/lay-line :day :score {:color :subject})))


(deftest
 t27_l155
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:lines s)) (contains? (:colors s) "rgb(51,51,51)"))))
   v26_l152)))


(def
 v29_l165
 (->
  subject-scores
  (pj/lay-line
   :day
   :score
   {:color :subject, :color-type :categorical})))


(deftest
 t30_l168
 (is ((fn [v] (= 3 (:lines (pj/svg-summary v)))) v29_l165)))


(def
 v32_l193
 (try
  (->
   {:hour [9 9 10 10 11 11], :value [1 2 3 4 5 6]}
   (pj/lay-boxplot :hour :value)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t33_l199
 (is
  ((fn [msg] (re-find #"requires a categorical column" msg)) v32_l193)))


(def
 v35_l206
 (->
  {:hour [9 9 10 10 11 11], :value [1 2 3 4 5 6]}
  (pj/lay-boxplot :hour :value {:x-type :categorical})))


(deftest
 t36_l209
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v35_l206)))


(def
 v38_l233
 (try
  (->
   {:cohort [2020 2021 2022], :n [3 5 4]}
   (pj/lay-bar :cohort :n {:x-type :categorical})
   (pj/lay-text {:x 2021, :y 5.5, :text "the 2021 cohort"})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t39_l240
 (is
  ((fn
    [msg]
    (and
     (re-find #"got 2021 for :x" msg)
     (re-find #"past the ends of this axis" msg)
     (re-find #"\[\"2020\" \"2021\" \"2022\"\]" msg)))
   v38_l233)))


(def
 v41_l249
 (->
  {:cohort [2020 2021 2022], :n [3 5 4]}
  (pj/lay-bar :cohort :n {:x-type :categorical, :color "#a6cee3"})
  (pj/lay-text
   {:x {:value "2021"},
    :y 4.5,
    :align-x :center,
    :text "on the band"})))


(deftest
 t42_l254
 (is
  ((fn
    [fr]
    (=
     ["2020" "2021" "2022"]
     (->> fr pj/plan :panels first :x-domain)))
   v41_l249)))


(def
 v44_l278
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct)
  (pj/lay-text
   :species
   :pct
   {:text :pct, :align-x :center, :offset-y -6})))


(deftest
 t45_l282
 (is
  ((fn
    [fr]
    (=
     [nil -6]
     (->> fr pj/plan :panels first :layers (mapv :offset-y))))
   v44_l278)))


(def
 v47_l298
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct {:color "#a6cee3"})
  (pj/lay-text :species :pct {:text :pct, :align-x :right})
  (pj/coord :flip)))


(deftest
 t48_l303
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
      (filter (fn* [p1__90459#] (= :text (:mark p1__90459#))))
      first
      :style
      :align-x)))
   v47_l298)))


(def
 v50_l334
 (with-out-str
  (->
   (rdatasets/ggplot2-diamonds)
   (pj/lay-point :carat :price {:scale-y :log})
   pj/plan)))


(deftest
 t51_l339
 (is
  ((fn [out] (re-find #"does not recognize.*:scale-y" out)) v50_l334)))


(def
 v53_l344
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/lay-point :carat :price {:alpha 0.1})
  (pj/scale :y :log)))


(deftest
 t54_l348
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v53_l344)))


(def
 v56_l377
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-histogram :sepal-length :sepal-width)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t57_l383
 (is
  ((fn
    [msg]
    (re-find
     #"draws from one column, and was given :sepal-length on :x and :sepal-width on :y"
     msg))
   v56_l377)))


(def
 v59_l388
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t60_l391
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v59_l388)))


(def
 v62_l402
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-bar :species)
   (pj/scale :x :log)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t63_l409
 (is
  ((fn
    [msg]
    (re-find
     #"Log scale on :x requires a numerical column, but the Plotje column type of :species is categorical"
     msg))
   v62_l402)))


(def
 v65_l426
 (try
  (->
   {:x [1 2 3 4 5], :y [2 4 3 5 4]}
   (pj/lay-line :x :y)
   (pj/coord :polar)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t66_l433
 (is
  ((fn [msg] (re-find #"not supported with polar coordinates" msg))
   v65_l426)))


(def
 v68_l439
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day)
  pj/lay-bar
  (pj/coord :polar)))


(deftest
 t69_l444
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v68_l439)))


(def
 v71_l473
 (with-out-str
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/options {:tooltip true})
   (pj/plot {:format :bufimg}))))


(deftest
 t72_l479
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
   v71_l473)))


(def
 v74_l493
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:tooltip true})))


(deftest
 t75_l497
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (re-find #"data-tooltip" (str (pj/plot v)))))
   v74_l493)))


(def
 v77_l515
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length :sepal-width)
   (pj/lay-point {:facet-col :species})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t78_l522
 (is
  ((fn
    [msg]
    (and
     (re-find #"panel aesthetic" msg)
     (re-find #"read from a pose's mapping" msg)))
   v77_l515)))


(def
 v80_l531
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/facet :species)))


(deftest
 t81_l535
 (is ((fn [v] (= 3 (:panels (pj/svg-summary v)))) v80_l531)))


(def
 v83_l542
 (->
  (pj/arrange
   [(pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
    (pj/lay-point
     (rdatasets/datasets-iris)
     :petal-length
     :petal-width)])
  (pj/facet :species)))


(deftest
 t84_l546
 (is ((fn [v] (= 6 (:panels (pj/svg-summary v)))) v83_l542)))


(def
 v86_l559
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-text {:x 6.5, :y 3.5, :text "mean"})))


(deftest
 t87_l563
 (is ((fn [v] (some #{"mean"} (:texts (pj/svg-summary v)))) v86_l559)))


(def
 v89_l571
 (->
  {:team ["North" "South" "East" "West" "Central"],
   :spend [12 19 15 24 31],
   :revenue [30 45 38 62 74]}
  (pj/lay-point :spend :revenue)
  (pj/lay-text {:x 33, :y :revenue, :text :team})))


(deftest
 t90_l577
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
   v89_l571)))


(deftest
 t92_l590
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
   v89_l571)))


(def v94_l617 (-> (tc/dataset [[1 2] [3 4] [5 7]]) (pj/lay-point 0 1)))


(deftest
 t95_l620
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v94_l617)))


(def
 v97_l629
 (->
  (tc/dataset [[1 2] [3 4] [5 7]])
  (tc/rename-columns [:x :y])
  (pj/lay-point :x :y)))


(deftest
 t98_l633
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v97_l629)))


(def
 v100_l651
 (try
  (->
   (rdatasets/datasets-iris)
   pj/pose
   (pj/lay-point {:y :sepal-width})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t101_l658
 (is
  ((fn
    [msg]
    (and
     (re-find #"pj/lay-point draws from two columns" msg)
     (re-find #"no column on :x" msg)
     (re-find #"It names :y :sepal-width" msg)
     (re-find #"Available columns" msg)))
   v100_l651)))


(def
 v103_l667
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  (pj/lay-point {:y :sepal-width})))


(deftest
 t104_l671
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v103_l667)))


(def
 v106_l686
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :petal-width)
   (pj/facet {:y [:sepal-width :petal-length]})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t107_l693
 (is
  ((fn
    [msg]
    (and
     (re-find #"names :petal-width on :y, and no panel draws it" msg)
     (re-find #":sepal-width and :petal-length on :y" msg)))
   v106_l686)))


(def
 v109_l700
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-length :petal-width]})))


(deftest
 t110_l705
 (is
  ((fn
    [v]
    (=
     {:panels 3, :points 450}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v109_l700)))


(def
 v112_l712
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/lay-point {:y :petal-width})
  (pj/facet {:y [:sepal-width :petal-length]})))


(deftest
 t113_l718
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 600}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v112_l712)))


(def
 v115_l730
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort {:color "#377eb8"})
  (pj/lay-bar :tax :cohort {:color "#e6550d"})))


(deftest
 t116_l734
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
   v115_l730)))


(def
 v118_l745
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort {:color "#377eb8"})
  (pj/lay-bar :tax :cohort {:color "#e6550d"})
  (pj/facet {:x [:growth :tax]})))


(deftest
 t119_l750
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
   v118_l745)))


(def
 v121_l770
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
 t122_l775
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
         [p1__90460#]
         (mapv :mark (-> p1__90460# :plan :panels first :layers)))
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
   v121_l770)))


(def
 v124_l807
 (def
  template
  (-> (pj/pose nil {:x :x, :y :y, :color :group}) pj/lay-point)))


(def
 v125_l811
 (try
  (-> template (pj/with-data {:x [1 2 3], :y [4 5 6]}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t126_l816
 (is
  ((fn [msg] (re-find #"\[:group\] not present in the dataset" msg))
   v125_l811)))


(def
 v128_l823
 (->
  (pj/pose nil {:x :x, :y :y})
  pj/lay-point
  (pj/with-data {:x [1 2 3], :y [4 5 6]})))


(deftest
 t129_l827
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v128_l823)))


(def
 v131_l843
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (pj/lay-bar :category :value)
  (pj/coord :flip)))


(deftest
 t132_l849
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v131_l843)))


(def
 v134_l855
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (tc/dataset)
  (tc/order-by [:value] :asc)
  (pj/lay-bar :category :value)
  (pj/coord :flip)))


(deftest
 t135_l863
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v134_l855)))


(def
 v137_l872
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (pj/lay-bar :category :value)
  (pj/coord :flip)
  (pj/scale :x {:domain ["C" "B" "A"]})))


(deftest
 t138_l879
 (is
  ((fn
    [v]
    (and
     (= 3 (:polygons (pj/svg-summary v)))
     (= ["C" "B" "A"] (-> v pj/plan :panels first :y-domain))))
   v137_l872)))


(def
 v140_l901
 (->
  {:x [1 2 3 4 5 6], :y [1 1 1 1 1 1], :n [1 4 9 16 25 36]}
  (pj/lay-point :x :y {:size :n})))


(deftest
 t141_l904
 (is
  ((fn
    [fr]
    (let
     [radii
      (fn* [p1__90461#] (sort (:sizes (pj/svg-summary p1__90461#))))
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
   v140_l901)))


(def
 v143_l920
 (->
  {:x [1 2 3 4 5 6], :y [1 1 1 1 1 1], :n [1 4 9 16 25 36]}
  (pj/lay-point :x :y {:size :n})
  (pj/scale :size {:by :linear})))


(deftest
 t144_l924
 (is ((fn [v] (= 6 (:points (pj/svg-summary v)))) v143_l920)))


(def
 v146_l937
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/lay-band-h {:y-min 3.0, :y-max 3.0}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t147_l943
 (is
  ((fn
    [msg]
    (and
     (re-find #"requires :y-min < :y-max" msg)
     (re-find #"lay-rule-h" msg)))
   v146_l937)))


(def
 v149_l950
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t150_l954
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v149_l950)))


(def
 v152_l968
 (with-out-str (pj/with-config {:annotation-stroke "firebrick"} nil)))


(deftest
 t153_l971
 (is
  ((fn
    [msg]
    (and
     (re-find #"does not recognize configuration key" msg)
     (re-find #":annotation-stroke was renamed to :rule-color" msg)))
   v152_l968)))


(def
 v155_l981
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})
  (pj/options {:rule-color "firebrick"})))


(deftest
 t156_l986
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v155_l981)))


(def
 v158_l1003
 (with-out-str
  (->
   {:team ["red" "green" "blue"], :score [3 5 4]}
   (pj/lay-bar :team :score)
   (pj/lay-text
    {:x {:value "red"}, :y 3, :nudge-x 0.5, :text "note"}))))


(deftest
 t159_l1008
 (is
  ((fn
    [out]
    (and
     (re-find #":nudge-x was renamed to :dx" out)
     (re-find #"Write :dx" out)))
   v158_l1003)))


(def
 v161_l1015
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
 t162_l1020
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
   v161_l1015)))


(def
 v164_l1067
 (->
  {:x [1 2 3], :y [2 4 3], :r [1 2 3]}
  (pj/pose :x :y)
  (pj/lay-line {:size 2})
  (pj/lay-point {:size :r})))


(deftest
 t165_l1072
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (pos? (:lines s)))))
   v164_l1067)))


(def
 v167_l1090
 (def
  points-data
  {:dose [1 1 2 2 3 3],
   :response [10 15 20 25 30 35],
   :batch ["A" "B" "A" "B" "A" "B"]}))


(def
 v168_l1093
 (->
  points-data
  (pj/lay-point :dose :response {:color :batch, :position :dodge})))


(deftest
 t169_l1096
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
   v168_l1093)))


(def
 v171_l1118
 (->
  points-data
  (pj/lay-point
   :dose
   :response
   {:color :batch, :position :dodge, :x-type :categorical})))


(deftest
 t172_l1121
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
   v171_l1118)))


(def
 v174_l1138
 (try
  (->
   {:x ["a" "b" "c"], :y ["a" "b" "c"], :v [1 2 3]}
   (pj/lay-tile :x :y)
   pj/plan)
  (catch Throwable t (ex-message t))))


(deftest
 t175_l1144
 (is
  ((fn [msg] (re-find #"requires a numeric column for :x" msg))
   v174_l1138)))


(def
 v177_l1151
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
 t178_l1157
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Sun"])))
   v177_l1151)))


(def
 v180_l1173
 (try
  (->
   {:group [], :measurement []}
   (pj/lay-boxplot :group :measurement)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t181_l1179
 (is
  ((fn
    [msg]
    (re-find
     #"requires a numeric column for :y, but :measurement has no rows"
     msg))
   v180_l1173)))


(def
 v183_l1186
 (try
  (->
   {:group [nil nil], :measurement [nil nil]}
   (pj/lay-boxplot :group :measurement)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t184_l1192
 (is
  ((fn [msg] (re-find #":measurement has no values" msg)) v183_l1186)))


(def
 v186_l1211
 (try
  (-> {:x [1 2], :y [1 2]} (pj/lay-text :x :y {:text :nope}) pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t187_l1217
 (is ((fn [msg] (re-find #"not a label either" msg)) v186_l1211)))


(def
 v189_l1234
 (try
  (->
   {:height [1 2 3], :weight [1 2 3]}
   (pj/lay-point :height :weight)
   (pj/scale :y {:domain [0]})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t190_l1241
 (is
  ((fn [msg] (re-find #"not a pair of two finite numbers" msg))
   v189_l1234)))


(def
 v192_l1258
 (with-out-str
  (pj/save
   (pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
   (str (java.io.File/createTempFile "plotje-book" ".jpg")))))


(deftest
 t193_l1262
 (is
  ((fn
    [out]
    (re-find #"extension \.jpg, which is neither \.svg nor \.png" out))
   v192_l1258)))


(def
 v195_l1343
 (try
  (pj/lay-point
   (rdatasets/datasets-iris)
   [[:sepal-length :sepal-width] [:petal-length :petal-width]])
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t196_l1348
 (is
  ((fn
    [msg]
    (and
     (re-find #"was given pairs of columns" msg)
     (re-find #"pj/arrange" msg)
     (re-find #"pj/matrix data xs ys" msg)))
   v195_l1343)))


(def
 v198_l1356
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/lay-point :displ :year)))


(deftest
 t199_l1360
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
   v198_l1356)))


(def
 v201_l1392
 (pj/with-config
  {:theme {:bg "#1a1a2e"}}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   pj/plot)))


(deftest
 t202_l1397
 (is
  ((fn
    [svg]
    (->>
     svg
     (tree-seq coll? seq)
     (filter map?)
     (some (fn* [p1__90462#] (= "rgb(26,26,46)" (:fill p1__90462#))))))
   v201_l1392)))


(def
 v204_l1415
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
 t205_l1423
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
        [p1__90463#]
        (mapv :mark (-> p1__90463# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))))
   v204_l1415)))


(def
 v207_l1447
 (->
  (pj/arrange
   [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
    (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
  (pj/arrange [(pj/lay-histogram (rdatasets/ggplot2-mpg) :displ)])))


(deftest
 t208_l1451
 (is
  ((fn
    [v]
    (and
     (=
      [[:point] [:point] [:bar]]
      (mapv
       (fn*
        [p1__90464#]
        (mapv :mark (-> p1__90464# :plan :panels first :layers)))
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
        [p1__90465#]
        (mapv :mark (-> p1__90465# :plan :panels first :layers)))
       (->
        (pj/arrange
         [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
          (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
        (pj/lay-histogram :displ)
        pj/plan
        :sub-plots)))))
   v207_l1447)))


(def
 v210_l1503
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
   (fn* [p1__90466#] (.toInstant p1__90466#)))
  (pj/lay-line :day :sales)))


(deftest
 t211_l1509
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
   v210_l1503)))


(def
 v213_l1552
 (->
  {:quarter ["Q1" "Q2" "Q3" "Q4"],
   :revenue [120 150 140 190],
   :cost [90 100 115 120]}
  (pj/lay-line :quarter [:revenue :cost])
  pj/lay-point))


(deftest
 t214_l1558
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
   v213_l1552)))
