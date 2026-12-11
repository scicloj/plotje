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
 v18_l108
 (def
  subject-scores
  {:day [1 2 3 4 1 2 3 4 1 2 3 4],
   :score [3 5 4 6 6 7 5 8 8 9 7 10],
   :subject [1 1 1 1 2 2 2 2 3 3 3 3]}))


(def
 v20_l119
 (-> subject-scores (pj/lay-line :day :score {:color :subject})))


(deftest
 t21_l122
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:lines s)) (contains? (:colors s) "rgb(51,51,51)"))))
   v20_l119)))


(def
 v23_l132
 (->
  subject-scores
  (pj/lay-line
   :day
   :score
   {:color :subject, :color-type :categorical})))


(deftest
 t24_l135
 (is ((fn [v] (= 3 (:lines (pj/svg-summary v)))) v23_l132)))


(def
 v26_l158
 (try
  (->
   {:hour [9 9 10 10 11 11], :value [1 2 3 4 5 6]}
   (pj/lay-boxplot :hour :value)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t27_l164
 (is
  ((fn [msg] (re-find #"requires a categorical column" msg)) v26_l158)))


(def
 v29_l171
 (->
  {:hour [9 9 10 10 11 11], :value [1 2 3 4 5 6]}
  (pj/lay-boxplot :hour :value {:x-type :categorical})))


(deftest
 t30_l174
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v29_l171)))


(def
 v32_l197
 (try
  (->
   {:cohort [2020 2021 2022], :n [3 5 4]}
   (pj/lay-bar :cohort :n {:x-type :categorical})
   (pj/lay-text {:x 2021, :y 5.5, :text "the 2021 cohort"})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t33_l204
 (is
  ((fn
    [msg]
    (and
     (re-find #"got 2021 for :x" msg)
     (re-find #"past the ends of this axis" msg)
     (re-find #"\[\"2020\" \"2021\" \"2022\"\]" msg)))
   v32_l197)))


(def
 v35_l213
 (->
  {:cohort [2020 2021 2022], :n [3 5 4]}
  (pj/lay-bar :cohort :n {:x-type :categorical, :color "#a6cee3"})
  (pj/lay-text
   {:x {:value "2021"},
    :y 4.5,
    :align-x :center,
    :text "on the band"})))


(deftest
 t36_l218
 (is
  ((fn
    [fr]
    (=
     ["2020" "2021" "2022"]
     (->> fr pj/plan :panels first :x-domain)))
   v35_l213)))


(def
 v38_l242
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct)
  (pj/lay-text
   :species
   :pct
   {:text :pct, :align-x :center, :offset-y -6})))


(deftest
 t39_l246
 (is
  ((fn
    [fr]
    (=
     [nil -6]
     (->> fr pj/plan :panels first :layers (mapv :offset-y))))
   v38_l242)))


(def
 v41_l262
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct {:color "#a6cee3"})
  (pj/lay-text :species :pct {:text :pct, :align-x :right})
  (pj/coord :flip)))


(deftest
 t42_l267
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
      (filter (fn* [p1__83522#] (= :text (:mark p1__83522#))))
      first
      :style
      :align-x)))
   v41_l262)))


(def
 v44_l298
 (with-out-str
  (->
   (rdatasets/ggplot2-diamonds)
   (pj/lay-point :carat :price {:scale-y :log})
   pj/plan)))


(deftest
 t45_l303
 (is
  ((fn [out] (re-find #"does not recognize.*:scale-y" out)) v44_l298)))


(def
 v47_l308
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/lay-point :carat :price {:alpha 0.1})
  (pj/scale :y :log)))


(deftest
 t48_l312
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v47_l308)))


(def
 v50_l341
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-histogram :sepal-length :sepal-width)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t51_l347
 (is
  ((fn
    [msg]
    (re-find
     #"draws from one column, and was given :sepal-length on :x and :sepal-width on :y"
     msg))
   v50_l341)))


(def
 v53_l352
 (-> (rdatasets/datasets-iris) (pj/lay-histogram :sepal-length)))


(deftest
 t54_l355
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v53_l352)))


(def
 v56_l365
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-bar :species)
   (pj/scale :x :log)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t57_l372
 (is
  ((fn
    [msg]
    (re-find
     #"Log scale on :x requires numeric data, but column :species is non-numeric"
     msg))
   v56_l365)))


(def
 v59_l389
 (try
  (->
   {:x [1 2 3 4 5], :y [2 4 3 5 4]}
   (pj/lay-line :x :y)
   (pj/coord :polar)
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t60_l396
 (is
  ((fn [msg] (re-find #"not supported with polar coordinates" msg))
   v59_l389)))


(def
 v62_l402
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day)
  pj/lay-bar
  (pj/coord :polar)))


(deftest
 t63_l407
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v62_l402)))


(def
 v65_l436
 (with-out-str
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/options {:tooltip true})
   (pj/plot {:format :bufimg}))))


(deftest
 t66_l442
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
   v65_l436)))


(def
 v68_l456
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:tooltip true})))


(deftest
 t69_l460
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (re-find #"data-tooltip" (str (pj/plot v)))))
   v68_l456)))


(def
 v71_l478
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/pose :sepal-length :sepal-width)
   (pj/lay-point {:facet-col :species})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t72_l485
 (is
  ((fn
    [msg]
    (and
     (re-find #"panel aesthetic" msg)
     (re-find #"read from a pose's mapping" msg)))
   v71_l478)))


(def
 v74_l494
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/facet :species)))


(deftest
 t75_l498
 (is ((fn [v] (= 3 (:panels (pj/svg-summary v)))) v74_l494)))


(def
 v77_l505
 (->
  (pj/arrange
   [(pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
    (pj/lay-point
     (rdatasets/datasets-iris)
     :petal-length
     :petal-width)])
  (pj/facet :species)))


(deftest
 t78_l509
 (is ((fn [v] (= 6 (:panels (pj/svg-summary v)))) v77_l505)))


(def
 v80_l522
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-text {:x 6.5, :y 3.5, :text "mean"})))


(deftest
 t81_l526
 (is ((fn [v] (some #{"mean"} (:texts (pj/svg-summary v)))) v80_l522)))


(def
 v83_l534
 (->
  {:team ["North" "South" "East" "West" "Central"],
   :spend [12 19 15 24 31],
   :revenue [30 45 38 62 74]}
  (pj/lay-point :spend :revenue)
  (pj/lay-text {:x 33, :y :revenue, :text :team})))


(deftest
 t84_l540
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
   v83_l534)))


(deftest
 t86_l553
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
   v83_l534)))


(def v88_l580 (-> (tc/dataset [[1 2] [3 4] [5 7]]) (pj/lay-point 0 1)))


(deftest
 t89_l583
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v88_l580)))


(def
 v91_l592
 (->
  (tc/dataset [[1 2] [3 4] [5 7]])
  (tc/rename-columns [:x :y])
  (pj/lay-point :x :y)))


(deftest
 t92_l596
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v91_l592)))


(def
 v94_l614
 (try
  (->
   (rdatasets/datasets-iris)
   pj/pose
   (pj/lay-point {:y :sepal-width})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t95_l621
 (is
  ((fn
    [msg]
    (and
     (re-find #"pj/lay-point draws from two columns" msg)
     (re-find #"no column on :x" msg)
     (re-find #"It names :y :sepal-width" msg)
     (re-find #"Available columns" msg)))
   v94_l614)))


(def
 v97_l630
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  (pj/lay-point {:y :sepal-width})))


(deftest
 t98_l634
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v97_l630)))


(def
 v100_l649
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :petal-width)
   (pj/facet {:y [:sepal-width :petal-length]})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t101_l656
 (is
  ((fn
    [msg]
    (and
     (re-find #"names :petal-width on :y, and no panel draws it" msg)
     (re-find #":sepal-width and :petal-length on :y" msg)))
   v100_l649)))


(def
 v103_l663
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-length :petal-width]})))


(deftest
 t104_l668
 (is
  ((fn
    [v]
    (=
     {:panels 3, :points 450}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v103_l663)))


(def
 v106_l675
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/lay-point {:y :petal-width})
  (pj/facet {:y [:sepal-width :petal-length]})))


(deftest
 t107_l681
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 600}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v106_l675)))


(def
 v109_l693
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort {:color "#377eb8"})
  (pj/lay-bar :tax :cohort {:color "#e6550d"})))


(deftest
 t110_l697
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
   v109_l693)))


(def
 v112_l708
 (->
  {:cohort [:a :b :c], :growth [12 19 15], :tax [3 5 4]}
  (pj/lay-bar :growth :cohort {:color "#377eb8"})
  (pj/lay-bar :tax :cohort {:color "#e6550d"})
  (pj/facet {:x [:growth :tax]})))


(deftest
 t113_l713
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
   v112_l708)))


(def
 v115_l733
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
 t116_l738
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
         [p1__83523#]
         (mapv :mark (-> p1__83523# :plan :panels first :layers)))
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
   v115_l733)))


(def
 v118_l770
 (def
  template
  (-> (pj/pose nil {:x :x, :y :y, :color :group}) pj/lay-point)))


(def
 v119_l774
 (try
  (-> template (pj/with-data {:x [1 2 3], :y [4 5 6]}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t120_l779
 (is
  ((fn [msg] (re-find #"\[:group\] not present in the dataset" msg))
   v119_l774)))


(def
 v122_l786
 (->
  (pj/pose nil {:x :x, :y :y})
  pj/lay-point
  (pj/with-data {:x [1 2 3], :y [4 5 6]})))


(deftest
 t123_l790
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v122_l786)))


(def
 v125_l806
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (pj/lay-bar :category :value)
  (pj/coord :flip)))


(deftest
 t126_l812
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v125_l806)))


(def
 v128_l818
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (tc/dataset)
  (tc/order-by [:value] :asc)
  (pj/lay-bar :category :value)
  (pj/coord :flip)))


(deftest
 t129_l826
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v128_l818)))


(def
 v131_l835
 (->
  [{:category "A", :value 100}
   {:category "B", :value 50}
   {:category "C", :value 25}]
  (pj/lay-bar :category :value)
  (pj/coord :flip)
  (pj/scale :x {:domain ["C" "B" "A"]})))


(deftest
 t132_l842
 (is
  ((fn
    [v]
    (and
     (= 3 (:polygons (pj/svg-summary v)))
     (= ["C" "B" "A"] (-> v pj/plan :panels first :y-domain))))
   v131_l835)))


(def
 v134_l864
 (->
  {:x [1 2 3 4 5 6], :y [1 1 1 1 1 1], :n [1 4 9 16 25 36]}
  (pj/lay-point :x :y {:size :n})))


(deftest
 t135_l867
 (is
  ((fn
    [fr]
    (let
     [radii
      (fn* [p1__83524#] (sort (:sizes (pj/svg-summary p1__83524#))))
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
   v134_l864)))


(def
 v137_l883
 (->
  {:x [1 2 3 4 5 6], :y [1 1 1 1 1 1], :n [1 4 9 16 25 36]}
  (pj/lay-point :x :y {:size :n})
  (pj/scale :size {:by :linear})))


(deftest
 t138_l887
 (is ((fn [v] (= 6 (:points (pj/svg-summary v)))) v137_l883)))


(def
 v140_l900
 (try
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/lay-band-h {:y-min 3.0, :y-max 3.0}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t141_l906
 (is
  ((fn
    [msg]
    (and
     (re-find #"requires :y-min < :y-max" msg)
     (re-find #"lay-rule-h" msg)))
   v140_l900)))


(def
 v143_l913
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t144_l917
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v143_l913)))


(def
 v146_l931
 (with-out-str (pj/with-config {:annotation-stroke "firebrick"} nil)))


(deftest
 t147_l934
 (is
  ((fn
    [msg]
    (and
     (re-find #"does not recognize configuration key" msg)
     (re-find #":annotation-stroke was renamed to :rule-color" msg)))
   v146_l931)))


(def
 v149_l944
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rule-h {:y-intercept 3.0})
  (pj/options {:rule-color "firebrick"})))


(deftest
 t150_l949
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v149_l944)))


(def
 v152_l966
 (with-out-str
  (->
   {:team ["red" "green" "blue"], :score [3 5 4]}
   (pj/lay-bar :team :score)
   (pj/lay-text
    {:x {:value "red"}, :y 3, :nudge-x 0.5, :text "note"}))))


(deftest
 t153_l971
 (is
  ((fn
    [out]
    (and
     (re-find #":nudge-x was renamed to :dx" out)
     (re-find #"Write :dx" out)))
   v152_l966)))


(def
 v155_l978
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
 t156_l983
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
   v155_l978)))


(def
 v158_l1030
 (->
  {:x [1 2 3], :y [2 4 3], :r [1 2 3]}
  (pj/pose :x :y)
  (pj/lay-line {:size 2})
  (pj/lay-point {:size :r})))


(deftest
 t159_l1035
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (pos? (:lines s)))))
   v158_l1030)))


(def
 v161_l1053
 (def
  points-data
  {:dose [1 1 2 2 3 3],
   :response [10 15 20 25 30 35],
   :batch ["A" "B" "A" "B" "A" "B"]}))


(def
 v162_l1056
 (->
  points-data
  (pj/lay-point :dose :response {:color :batch, :position :dodge})))


(deftest
 t163_l1059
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
   v162_l1056)))


(def
 v165_l1081
 (->
  points-data
  (pj/lay-point
   :dose
   :response
   {:color :batch, :position :dodge, :x-type :categorical})))


(deftest
 t166_l1084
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
   v165_l1081)))


(def
 v168_l1101
 (try
  (->
   {:x ["a" "b" "c"], :y ["a" "b" "c"], :v [1 2 3]}
   (pj/lay-tile :x :y)
   pj/plan)
  (catch Throwable t (ex-message t))))


(deftest
 t169_l1107
 (is
  ((fn [msg] (re-find #"requires a numeric column for :x" msg))
   v168_l1101)))


(def
 v171_l1114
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
 t172_l1120
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Sun"])))
   v171_l1114)))


(def
 v174_l1135
 (try
  (->
   {:group [], :measurement []}
   (pj/lay-boxplot :group :measurement)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t175_l1141
 (is
  ((fn
    [msg]
    (re-find
     #"requires a numeric column for :y, but :measurement has no rows"
     msg))
   v174_l1135)))


(def
 v177_l1148
 (try
  (->
   {:group [nil nil], :measurement [nil nil]}
   (pj/lay-boxplot :group :measurement)
   pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t178_l1154
 (is
  ((fn [msg] (re-find #":measurement has no values" msg)) v177_l1148)))


(def
 v180_l1173
 (try
  (-> {:x [1 2], :y [1 2]} (pj/lay-text :x :y {:text :nope}) pj/plot)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t181_l1179
 (is ((fn [msg] (re-find #"not a label either" msg)) v180_l1173)))


(def
 v183_l1196
 (try
  (->
   {:height [1 2 3], :weight [1 2 3]}
   (pj/lay-point :height :weight)
   (pj/scale :y {:domain [0]})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t184_l1203
 (is
  ((fn [msg] (re-find #"not a pair of two finite numbers" msg))
   v183_l1196)))


(def
 v186_l1220
 (with-out-str
  (pj/save
   (pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
   (str (java.io.File/createTempFile "plotje-book" ".jpg")))))


(deftest
 t187_l1224
 (is
  ((fn
    [out]
    (re-find #"extension \.jpg, which is neither \.svg nor \.png" out))
   v186_l1220)))


(def
 v189_l1305
 (try
  (pj/lay-point
   (rdatasets/datasets-iris)
   [[:sepal-length :sepal-width] [:petal-length :petal-width]])
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t190_l1310
 (is
  ((fn
    [msg]
    (and
     (re-find #"was given pairs of columns" msg)
     (re-find #"pj/arrange" msg)
     (re-find #"pj/matrix data xs ys" msg)))
   v189_l1305)))


(def
 v192_l1318
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/lay-point :displ :year)))


(deftest
 t193_l1322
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
   v192_l1318)))


(def
 v195_l1354
 (pj/with-config
  {:theme {:bg "#1a1a2e"}}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   pj/plot)))


(deftest
 t196_l1359
 (is
  ((fn
    [svg]
    (->>
     svg
     (tree-seq coll? seq)
     (filter map?)
     (some (fn* [p1__83525#] (= "rgb(26,26,46)" (:fill p1__83525#))))))
   v195_l1354)))


(def
 v198_l1377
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
 t199_l1385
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
        [p1__83526#]
        (mapv :mark (-> p1__83526# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))))
   v198_l1377)))


(def
 v201_l1409
 (->
  (pj/arrange
   [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
    (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
  (pj/arrange [(pj/lay-histogram (rdatasets/ggplot2-mpg) :displ)])))


(deftest
 t202_l1413
 (is
  ((fn
    [v]
    (and
     (=
      [[:point] [:point] [:bar]]
      (mapv
       (fn*
        [p1__83527#]
        (mapv :mark (-> p1__83527# :plan :panels first :layers)))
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
        [p1__83528#]
        (mapv :mark (-> p1__83528# :plan :panels first :layers)))
       (->
        (pj/arrange
         [(pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)
          (pj/lay-point (rdatasets/ggplot2-mpg) :displ :cty)])
        (pj/lay-histogram :displ)
        pj/plan
        :sub-plots)))))
   v201_l1409)))
