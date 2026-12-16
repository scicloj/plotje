(ns
 plotje-book.series-generated-test
 (:require
  [scicloj.plotje.api :as pj]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [tablecloth.api :as tc]
  [clojure.string :as str]
  [clojure.test :refer [deftest is]]))


(def
 v3_l29
 (def
  sales
  (tc/dataset
   {:quarter ["Q1" "Q2" "Q3" "Q4"],
    :revenue [120 150 140 190],
    :cost [90 100 115 120],
    :tax [18 24 21 30],
    :units [12 15 14 19]})))


(def v4_l36 sales)


(def
 v6_l43
 (def
  sales-by-region
  (tc/dataset
   {:quarter ["Q1" "Q2" "Q3" "Q4" "Q1" "Q2" "Q3" "Q4"],
    :region ["EU" "EU" "EU" "EU" "AS" "AS" "AS" "AS"],
    :outlet ["web" "web" "shop" "shop" "web" "web" "shop" "shop"],
    :revenue [120 150 140 190 90 120 160 210],
    :cost [90 100 115 120 70 85 110 130],
    :tax [18 24 21 30 14 19 26 34],
    :units [12 15 14 19 9 12 16 21]})))


(def v7_l52 sales-by-region)


(def v9_l59 (-> sales (pj/lay-bar :quarter [:revenue :cost :tax])))


(deftest
 t10_l62
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v9_l59)))


(def
 v12_l74
 (->
  sales
  (pj/lay-line :quarter :revenue)
  (pj/lay-line :quarter :cost)
  (pj/lay-line :quarter :tax)))


(deftest
 t13_l79
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot (pj/lay-line sales :quarter [:revenue :cost :tax]))))
   v12_l74)))


(def
 v15_l87
 (->
  sales
  (pj/lay-line :quarter :revenue)
  (pj/lay-line :quarter :cost)
  (pj/lay-line :quarter :tax)
  pj/lay-point))


(deftest
 t16_l93
 (is
  ((fn
    [v]
    (and
     (= 12 (:points (pj/svg-summary v)))
     (=
      (pj/plot v)
      (pj/plot
       (->
        sales
        (pj/lay-line :quarter [:revenue :cost :tax])
        pj/lay-point)))))
   v15_l87)))


(def
 v18_l112
 (->
  sales
  (tc/pivot->longer
   #{:revenue :tax :cost}
   {:target-columns :series, :value-column-name :value})
  (pj/lay-bar :quarter :value {:color :series, :position :dodge})))


(deftest
 t19_l117
 (is
  ((fn
    [v]
    (let
     [series
      (pj/svg-summary
       (->
        sales
        (pj/lay-bar
         :quarter
         [:revenue :cost :tax]
         {:position :dodge})))
      long
      (pj/svg-summary v)]
     (and
      (= (dissoc long :texts) (dissoc series :texts))
      (some #{"value"} (:texts long))
      (some #{"revenue, cost, tax"} (:texts series)))))
   v18_l112)))


(def
 v21_l136
 (->
  sales
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/options {:color-label "Measure"})))


(deftest
 t22_l140
 (is
  ((fn
    [v]
    (and
     (= "Measure" (:title (:legend (pj/plan v))))
     (=
      "Measure"
      (:title
       (:legend
        (pj/plan
         (->
          sales
          (pj/lay-line :quarter [:revenue :cost :tax])
          (pj/scale :color {:label "Measure"}))))))
     (=
      ""
      (:title
       (:legend
        (pj/plan
         (pj/lay-line sales :quarter [:revenue :cost :tax])))))))
   v21_l136)))


(def
 v24_l157
 (->
  sales
  (pj/lay-bar
   :quarter
   {:series [:revenue :cost :tax], :as :measure}
   {:position :dodge})
  (pj/options {:y-label "Euros"})))


(deftest
 t25_l162
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (and (contains? texts "measure") (contains? texts "Euros"))))
   v24_l157)))


(def
 v27_l175
 (try
  (->
   sales
   (pj/lay-bar :quarter {:series [:revenue :cost], :label :measure}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t28_l181
 (is
  ((fn [msg] (re-find #"unexpected key\(s\): \[:label\]" msg))
   v27_l175)))


(def
 v30_l191
 (->
  sales
  (pj/pose :quarter [:revenue :cost])
  pj/lay-line
  pj/lay-point))


(deftest
 t31_l196
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 2 (:lines s)) (= 8 (:points s)))))
   v30_l191)))


(def
 v33_l207
 (->
  sales
  (pj/pose {:x :quarter, :y [:revenue :cost]})
  pj/lay-point
  (pj/lay-line :quarter [:revenue :tax])))


(deftest
 t34_l212
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 8 (:points s))
      (= 2 (:lines s))
      (=
       ["revenue" "cost" "tax"]
       (mapv :label (:entries (:legend (pj/plan v))))))))
   v33_l207)))


(def
 v36_l224
 (-> sales (pj/lay-bar {:x :quarter, :y [:revenue :cost :tax]})))


(deftest
 t37_l227
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot (-> sales (pj/lay-bar :quarter [:revenue :cost :tax])))))
   v36_l224)))


(def
 v39_l236
 (-> sales (pj/lay-point {:series [:revenue :cost :tax]} :quarter)))


(deftest
 t40_l239
 (is ((fn [v] (= 12 (:points (pj/svg-summary v)))) v39_l236)))


(def v42_l243 (-> sales (pj/lay-point [:revenue :cost :tax] :quarter)))


(deftest
 t43_l246
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot
      (->
       sales
       (pj/lay-point {:series [:revenue :cost :tax]} :quarter)))))
   v42_l243)))


(def
 v45_l266
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :identity})))


(deftest
 t46_l269
 (is
  ((fn
    [v]
    (let
     [top
      (fn [pose] (second (:y-domain (first (:panels (pj/plan pose))))))
      stacked
      (->
       sales
       (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack}))]
     (and
      (not=
       (pj/plot v)
       (pj/plot
        (-> sales (pj/lay-bar :quarter [:revenue :cost :tax]))))
      (<= 190 (top v) 338)
      (<= 338 (top stacked)))))
   v45_l266)))


(def
 v48_l283
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})))


(deftest
 t49_l286
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot (-> sales (pj/lay-bar :quarter [:revenue :cost :tax])))))
   v48_l283)))


(def
 v51_l292
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})))


(deftest
 t52_l295
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v51_l292)))


(def
 v54_l300
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :fill})))


(deftest
 t55_l303
 (is
  ((fn
    [v]
    (= [0.0 1.0] (mapv double (-> v pj/plan :panels first :y-domain))))
   v54_l300)))


(def
 v57_l320
 (try
  (->
   {:quarter ["Q1" "Q2"],
    :revenue [120 150],
    :cost [90 100],
    :series ["a" "b"]}
   (pj/lay-bar :quarter [:revenue :cost]))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t58_l329
 (is
  ((fn
    [msg]
    (and
     (re-find
      #"key column :series, and the data already has a :series column"
      msg)
     (not (re-find #":value" msg))))
   v57_l320)))


(def
 v60_l337
 (->
  {:quarter ["Q1" "Q2"],
   :revenue [120 150],
   :cost [90 100],
   :series ["a" "b"]}
  (pj/lay-bar :quarter {:series [:revenue :cost], :as :measure})))


(deftest
 t61_l343
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (and
      (= 1 (:panels (pj/svg-summary v)))
      (contains? texts "measure"))))
   v60_l337)))


(def
 v63_l360
 (->
  {:time-a [0 1 2 3],
   :time-b [0.5 1.5 2.5 3.5],
   :reading-a [2 3 5 4],
   :reading-b [1 2 2 3]}
  (pj/lay-line [:time-a :time-b] [:reading-a :reading-b])))


(deftest
 t64_l366
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) texts (set (:texts s))]
     (and
      (= 1 (:panels s))
      (= 2 (:lines s))
      (contains? texts "time a / reading a")
      (contains? texts "time b / reading b")
      (contains? texts "time a, time b")
      (contains? texts "reading a, reading b"))))
   v63_l360)))


(def
 v66_l378
 (->
  {:time-a [0 1 2 3],
   :time-b [0.5 1.5 2.5 3.5],
   :reading-a [2 3 5 4],
   :reading-b [1 2 2 3]}
  (pj/lay-line [:time-a :time-b] [:reading-a :reading-b])
  (pj/options {:x-label "Time (s)", :y-label "Reading"})))


(deftest
 t67_l385
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (and
      (contains? texts "Time (s)")
      (contains? texts "Reading")
      (not (contains? texts "x value")))))
   v66_l378)))


(def
 v69_l395
 (->
  {:time-a [0 1 2 3],
   :time-b [0.5 1.5 2.5 3.5],
   :reading-a [2 3 5 4],
   :reading-b [1 2 2 3]}
  (pj/pose
   {:x [:time-a :time-b],
    :y {:series [:reading-a :reading-b], :as :sensor}})
  pj/lay-line))


(deftest
 t70_l403
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) texts (set (:texts s))]
     (and
      (= 1 (:panels s))
      (= 2 (:lines s))
      (contains? texts "sensor")
      (contains? texts "time a / reading a"))))
   v69_l395)))


(def
 v72_l414
 (try
  (->
   {:time-a [0 1], :time-b [2 3], :reading-a [1 2], :reading-b [3 4]}
   (pj/lay-line [:time-a :time-b] [:reading-a :reading-b :time-a]))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t73_l420
 (is ((fn [msg] (re-find #"as many columns each" msg)) v72_l414)))


(def
 v75_l432
 (->>
  (for
   [x [:sepal-length :petal-length] y [:sepal-width :petal-width]]
   [x y])
  (apply map vector)
  (apply pj/lay-point (rdatasets/datasets-iris))))


(deftest
 t76_l438
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 600 (:points s))
      (=
       ["sepal length / sepal width"
        "sepal length / petal width"
        "petal length / sepal width"
        "petal length / petal width"]
       (mapv :label (:entries (:legend (pj/plan v))))))))
   v75_l432)))


(def
 v78_l462
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost])
  (pj/lay-line :quarter [:tax :units])))


(deftest
 t79_l466
 (is
  ((fn
    [v]
    (and
     (=
      ["revenue" "cost" "tax" "units"]
      (mapv :label (:entries (:legend (pj/plan v)))))
     (= "revenue, cost, tax, units" (:y-label (pj/plan v)))
     (re-find #"Note: the :y axis holds" (with-out-str (pj/plan v)))))
   v78_l462)))


(def
 v81_l476
 (pj/arrange
  [(-> sales (pj/lay-bar :quarter [:revenue :cost] {:position :dodge}))
   (-> sales (pj/lay-line :quarter [:tax :units]))]))


(deftest
 t82_l482
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v81_l476)))


(def
 v84_l492
 (->
  (pj/arrange
   [(pj/pose sales :quarter :revenue) (pj/pose sales :quarter :cost)])
  (pj/lay-line :quarter [:revenue :cost])))


(deftest
 t85_l496
 (is
  ((fn
    [v]
    (and
     (=
      {:panels 2, :lines 2}
      (select-keys (pj/svg-summary v) [:panels :lines]))
     (=
      (pj/plot v)
      (pj/plot
       (->
        (pj/arrange
         [(pj/pose sales :quarter :revenue)
          (pj/pose sales :quarter :cost)])
        (pj/lay-line :quarter :revenue)
        (pj/lay-line :quarter :cost))))))
   v84_l492)))


(def
 v87_l515
 (->
  sales
  (pj/pose {:x :quarter})
  (pj/facet {:y [:revenue :cost]})
  (pj/lay-line :quarter [:revenue :cost :tax])))


(deftest
 t88_l520
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= {:panels 2, :lines 4} (select-keys s [:panels :lines]))
      (=
       ["revenue" "cost" "tax"]
       (filterv #{"revenue" "cost" "tax"} (:texts s)))
      (re-find
       #"names :tax on :y, in the series \[:revenue :tax\], and no panel draws it"
       (try
        (->
         sales
         (pj/pose {:x :quarter})
         (pj/facet {:y [:revenue :cost]})
         (pj/lay-line :quarter [:revenue :tax])
         pj/plan)
        ""
        (catch clojure.lang.ExceptionInfo e (ex-message e)))))))
   v87_l515)))


(def v90_l548 (-> sales (pj/lay-line :quarter [:revenue :cost :tax])))


(deftest
 t91_l551
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v90_l548)))


(def v92_l553 (-> sales (pj/lay-point :quarter [:revenue :cost :tax])))


(deftest
 t93_l556
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v92_l553)))


(def
 v95_l560
 (->
  sales
  (pj/lay-area :quarter [:revenue :cost :tax] {:position :stack})))


(deftest
 t96_l563
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v95_l560)))


(def v97_l565 (-> sales (pj/lay-step :quarter [:revenue :cost])))


(deftest
 t98_l568
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v97_l565)))


(def
 v100_l573
 (->
  sales
  (pj/lay-area :quarter [:revenue :cost :tax] {:position :fill})))


(deftest
 t101_l576
 (is
  ((fn
    [v]
    (= [0.0 1.0] (mapv double (-> v pj/plan :panels first :y-domain))))
   v100_l573)))


(def v103_l588 (-> sales (pj/lay-lollipop :quarter [:revenue :cost])))


(deftest
 t104_l591
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 8 (:points s)) (= 8 (:lines s)))))
   v103_l588)))


(def
 v106_l601
 (try
  (pj/plot (-> sales (pj/lay-smooth :quarter [:revenue :cost])))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t107_l606
 (is ((fn [msg] (re-find #"requires a numeric column" msg)) v106_l601)))


(def
 v109_l616
 (-> sales-by-region (pj/lay-summary :quarter [:revenue :cost])))


(deftest
 t110_l619
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 8 (:points s)) (= 8 (:lines s)))))
   v109_l616)))


(def
 v112_l631
 (->
  (rdatasets/ggplot2-economics)
  (pj/lay-line :date {:series [:pop :unemploy], :scale {:type :log}})))


(deftest
 t113_l634
 (is
  ((fn
    [v]
    (and
     (= 2 (:lines (pj/svg-summary v)))
     (= :log (-> v pj/plan :panels first :y-scale :type))))
   v112_l631)))


(def
 v115_l647
 (->
  (rdatasets/ggplot2-economics)
  (pj/lay-smooth
   :date
   {:series [:pop :unemploy], :scale {:type :log}})))


(deftest
 t116_l650
 (is ((fn [v] (= 2 (:lines (pj/svg-summary v)))) v115_l647)))


(def
 v118_l656
 (->
  sales
  (pj/lay-point
   :quarter
   {:series [:revenue :cost :tax], :scale {:type :log}})))


(deftest
 t119_l660
 (is
  ((fn [v] (= :log (-> v pj/plan :panels first :y-scale :type)))
   v118_l656)))


(def
 v121_l671
 (->
  sales
  (pj/lay-point :quarter [:revenue :cost :tax])
  (pj/scale :y {:type :log})))


(deftest
 t122_l675
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot
      (->
       sales
       (pj/lay-point
        :quarter
        {:series [:revenue :cost :tax], :scale {:type :log}})))))
   v121_l671)))


(def
 v124_l684
 (->
  sales
  (pj/lay-point :quarter [:revenue :cost])
  (pj/scale :y {:domain [0 250]})))


(deftest
 t125_l688
 (is
  ((fn [v] (= [0 250] (-> v pj/plan :panels first :y-domain vec)))
   v124_l684)))


(def
 v127_l698
 (->
  sales
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/scale :color {:values ["#377eb8" "#e6550d" "#4daf4a"]})))


(deftest
 t128_l702
 (is
  ((fn
    [v]
    (=
     #{"rgb(55,126,184)" "rgb(230,85,13)" "rgb(77,175,74)"}
     (disj (:colors (pj/svg-summary v)) "none")))
   v127_l698)))


(def
 v130_l709
 (->
  sales-by-region
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/scale :color {:values ["#377eb8" "#e6550d" "#4daf4a"]})
  (pj/facet :region)))


(deftest
 t131_l714
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 6 (:lines s))
      (=
       #{"rgb(55,126,184)" "rgb(230,85,13)" "rgb(77,175,74)"}
       (disj (:colors s) "none")))))
   v130_l709)))


(def
 v133_l727
 (->
  sales
  (pj/lay-bar :quarter [:tax :revenue :cost] {:position :stack})))


(deftest
 t134_l730
 (is
  ((fn
    [v]
    (=
     ["tax" "revenue" "cost"]
     (mapv :label (:entries (:legend (pj/plan v))))))
   v133_l727)))


(def
 v136_l737
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})
  (pj/scale :color {:domain [:tax :revenue :cost]})))


(deftest
 t137_l741
 (is
  ((fn
    [v]
    (=
     ["tax" "revenue" "cost"]
     (mapv :label (-> v pj/plan :panels first :layers first :groups))))
   v136_l737)))


(def
 v139_l764
 (->
  {"country" ["a" "b" "c"], "2019" [10 20 30], "2020" [12 25 28]}
  (pj/lay-line "country" ["2019" "2020"])))


(deftest
 t140_l769
 (is
  ((fn
    [v]
    (= ["2019" "2020"] (mapv :label (:entries (:legend (pj/plan v))))))
   v139_l764)))


(def
 v142_l776
 (->
  {"country" ["a" "b" "c"], "2019" [10 20 30], "2020" [12 25 28]}
  (pj/lay-line "country" ["2019" "2020"])
  pj/draft
  :layers
  first
  (select-keys [:color :color-type])
  kind/pprint))


(deftest
 t143_l786
 (is
  ((fn [m] (= {:color :series, :color-type :categorical} m))
   v142_l776)))


(def
 v145_l801
 (->
  {:quarter ["Q1" "Q2"], :revenue [120 nil], :cost [90 100]}
  (pj/lay-point :quarter [:revenue :cost])))


(deftest
 t146_l806
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v145_l801)))


(def
 v148_l810
 (with-out-str
  (pj/plan
   (->
    {:quarter ["Q1" "Q2"], :revenue [120 nil], :cost [90 100]}
    (pj/lay-point :quarter [:revenue :cost])))))


(deftest
 t149_l816
 (is
  ((fn
    [s]
    (re-find
     #"Removed 1 row with a missing value among the columns read as series \(:revenue, :cost\)"
     s))
   v148_l810)))


(def
 v151_l825
 (with-out-str
  (pj/plan
   (->
    {:quarter ["Q1" "Q1" "Q2" "Q2"],
     :measure ["revenue" "cost" "revenue" "cost"],
     :value [120 90 nil 100]}
    (pj/lay-point :quarter :value {:color :measure})))))


(deftest
 t152_l831
 (is ((fn [s] (re-find #"Removed 1 row" s)) v151_l825)))


(def
 v154_l841
 (->
  sales
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/facet :series)))


(deftest
 t155_l845
 (is
  ((fn
    [v]
    (let
     [panels (mapcat (comp :panels :plan) (:sub-plots (pj/plan v)))]
     (and
      (= 3 (:panels (pj/svg-summary v)))
      (= 3 (count (distinct (map :y-domain panels)))))))
   v154_l841)))


(def
 v157_l854
 (->
  sales
  (pj/pose {:x :quarter})
  pj/lay-line
  (pj/facet {:col {:y [:revenue :cost :tax]}})))


(deftest
 t158_l859
 (is
  ((fn
    [v]
    (let
     [split
      (pj/plot
       (->
        sales
        (pj/lay-line :quarter [:revenue :cost :tax])
        (pj/facet :series)))]
     (and
      (= split (pj/plot v))
      (=
       split
       (pj/plot
        (->
         sales
         (pj/arrange
          [{:x :quarter, :y :revenue}
           {:x :quarter, :y :cost}
           {:x :quarter, :y :tax}])
         pj/lay-line))))))
   v157_l854)))


(deftest
 t160_l876
 (is
  ((fn
    [_]
    (let
     [long-facet
      (->
       sales
       (tc/pivot->longer
        #{:revenue :tax :cost}
        {:target-columns :series, :value-column-name :value})
       (pj/lay-line :quarter :value)
       (pj/facet :series))]
     (=
      1
      (count
       (distinct (map :y-domain (:panels (pj/plan long-facet))))))))
   v157_l854)))


(def
 v162_l887
 (->
  sales
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/facet :series)
  (pj/options {:share-scales {:y :all}})))


(deftest
 t163_l892
 (is
  ((fn
    [v]
    (let
     [panels (mapcat (comp :panels :plan) (:sub-plots (pj/plan v)))]
     (= 1 (count (distinct (map :y-domain panels))))))
   v162_l887)))


(def
 v165_l898
 (->
  sales
  (pj/lay-line :quarter {:series [:revenue :cost :tax], :as :measure})
  (pj/facet :measure)))


(deftest
 t166_l902
 (is ((fn [v] (= 3 (:panels (pj/svg-summary v)))) v165_l898)))


(def
 v168_l911
 (-> sales-by-region (pj/lay-boxplot :series [:revenue :cost :tax])))


(deftest
 t169_l914
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v168_l911)))


(def
 v171_l918
 (-> sales-by-region (pj/lay-violin :series [:revenue :cost :tax])))


(deftest
 t172_l921
 (is ((fn [v] (= 3 (:polygons (pj/svg-summary v)))) v171_l918)))


(def
 v174_l930
 (->
  sales
  (pj/lay-point :quarter [:revenue :cost :tax] {:shape :series})))


(deftest
 t175_l933
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 8 (:points s))
      (= 4 (:polygons s))
      (nil? (:shape-legend (pj/plan v)))
      (every? :shape (:entries (:legend (pj/plan v)))))))
   v174_l930)))


(def
 v177_l948
 (->
  sales
  (pj/lay-point :quarter [:revenue :cost :tax] {:tooltip :series})))


(deftest
 t178_l951
 (is
  ((fn
    [v]
    (and
     (true? (:tooltip (pj/plan v)))
     (=
      [[:revenue] [:cost] [:tax]]
      (mapv
       (fn [group] (vec (distinct (:tooltips group))))
       (-> v pj/plan :panels first :layers first :groups)))))
   v177_l948)))


(def
 v180_l966
 (try
  (pj/plot
   (->
    sales
    (pj/lay-point :quarter [:revenue :cost :tax] {:size :series})))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t181_l973
 (is
  ((fn
    [msg]
    (and
     (re-find #":size needs a numerical column" msg)
     (re-find
      #":alpha needs a numerical column"
      (try
       (do
        (pj/plot
         (->
          sales
          (pj/lay-point
           :quarter
           [:revenue :cost :tax]
           {:alpha :series})))
        "")
       (catch clojure.lang.ExceptionInfo e (ex-message e))))))
   v180_l966)))


(def
 v183_l995
 (->
  sales-by-region
  (pj/lay-line :quarter [:revenue :cost] {:group :region})))


(deftest
 t184_l998
 (is ((fn [v] (= 4 (:lines (pj/svg-summary v)))) v183_l995)))


(def
 v186_l1005
 (->
  sales-by-region
  (pj/lay-bar :quarter [:revenue :cost] {:group :region})))


(deftest
 t187_l1008
 (is
  ((fn
    [v]
    (let
     [groups (:groups (first (:layers (first (:panels (pj/plan v))))))]
     (and
      (= 4 (count groups))
      (= 4 (count (distinct (map :dodge-idx groups))))
      (= 2 (count (distinct (map :color groups)))))))
   v186_l1005)))


(def
 v189_l1026
 (->
  sales-by-region
  (pj/lay-line :quarter [:revenue :cost] {:color :region})))


(deftest
 t190_l1029
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 4 (:lines s))
      (= 2 (count (disj (:colors s) "none")))
      (contains? (:colors s) "rgb(228,26,28)")
      (contains? (:colors s) "rgb(55,126,184)")
      (contains? (set (:texts s)) "region"))))
   v189_l1026)))


(def
 v192_l1042
 (->
  sales-by-region
  (pj/lay-line :quarter [:revenue :cost] {:color :region})
  (pj/facet :outlet)))


(deftest
 t193_l1046
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 8 (:lines s)))))
   v192_l1042)))


(def
 v195_l1058
 (->
  sales-by-region
  (pj/pose {:color :region})
  (pj/lay-line :quarter [:revenue :cost])))


(deftest
 t196_l1062
 (is
  ((fn
    [v]
    (=
     (pj/plot v)
     (pj/plot
      (-> sales-by-region (pj/lay-line :quarter [:revenue :cost])))))
   v195_l1058)))


(def
 v198_l1071
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
  (pj/coord :flip)))


(deftest
 t199_l1075
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v198_l1071)))


(def
 v201_l1079
 (->
  sales-by-region
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
  (pj/facet :region)))


(deftest
 t202_l1083
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v201_l1079)))


(def
 v203_l1085
 (->
  sales-by-region
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})
  (pj/facet {:col :region, :row :outlet})))


(deftest
 t204_l1089
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v203_l1085)))


(def
 v206_l1098
 (->
  sales-by-region
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/facet :region)
  (pj/options {:title "Measures by region"})))


(deftest
 t207_l1103
 (is
  ((fn
    [v]
    (and
     (= 2 (:panels (pj/svg-summary v)))
     (every?
      #{2}
      (vals
       (frequencies
        (map
         vector
         (sales-by-region :region)
         (sales-by-region :outlet)))))))
   v206_l1098)))


(def
 v209_l1114
 (->
  sales-by-region
  (pj/lay-bar :quarter [:revenue :cost] {:position :dodge})
  (pj/coord :flip)
  (pj/facet :region)))


(deftest
 t210_l1119
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v209_l1114)))


(def
 v212_l1126
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost :tax] {:position :fill})
  (pj/coord :flip)))


(deftest
 t213_l1130
 (is
  ((fn
    [v]
    (= [0.0 1.0] (mapv double (-> v pj/plan :panels first :x-domain))))
   v212_l1126)))


(def
 v215_l1143
 (->
  sales-by-region
  (pj/lay-point
   :quarter
   {:series [:revenue :cost :tax], :as :measure, :scale {:type :log}})
  (pj/facet :region)
  (pj/options {:y-label "Euros"})))


(deftest
 t216_l1150
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 24 (:points s))
      (contains? (set (:texts s)) "measure")
      (contains? (set (:texts s)) "Euros")
      (= :log (-> v pj/plan :panels first :y-scale :type)))))
   v215_l1143)))


(def
 v218_l1171
 (->
  sales
  (pj/lay-line :quarter [:revenue :cost :tax])
  (pj/lay-point :quarter [:revenue :cost :tax])))


(deftest
 t219_l1175
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 12 (:points s)) (= 3 (:lines s)))))
   v218_l1171)))


(def
 v221_l1186
 (-> sales (pj/lay-line :quarter [:revenue :cost :tax]) (pj/lay-point)))


(deftest
 t222_l1190
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      points
      (-> v pj/plan :panels first :layers second)]
     (and
      (= 12 (:points s))
      (= 3 (:lines s))
      (= :point (:mark points))
      (= 3 (count (:groups points)))
      (=
       (pj/plot v)
       (pj/plot
        (->
         sales
         (pj/lay-line :quarter [:revenue :cost :tax])
         (pj/lay-point :quarter [:revenue :cost :tax])))))))
   v221_l1186)))


(def
 v224_l1215
 (try
  (->
   sales
   (pj/lay-line :quarter [:revenue :cost :tax])
   (pj/lay-point :quarter :value {:color :series}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t225_l1222
 (is
  ((fn
    [msg]
    (and
     (re-find #"names :value on :y, the value column" msg)
     (re-find #"leave :y out of it -- \(pj/lay-point :quarter\)" msg)
     (re-find
      #"write the series on it again: \(pj/lay-point :quarter \[:revenue :cost :tax\]\)"
      msg)))
   v224_l1215)))


(def
 v227_l1236
 (->
  sales
  (pj/lay-bar :quarter [:revenue :cost] {:position :stack})
  (pj/lay-line :quarter :units)))


(deftest
 t228_l1240
 (is
  ((fn
    [v]
    (and
     (= 1 (:panels (pj/svg-summary v)))
     (= "revenue, cost, units" (:y-label (pj/plan v)))
     (=
      ["revenue" "cost" "units"]
      (mapv :label (:entries (:legend (pj/plan v)))))
     (re-find
      #"Note: the :y axis holds :revenue .*:cost .*:units"
      (with-out-str (pj/plan v)))))
   v227_l1236)))


(def
 v230_l1252
 (pj/arrange
  [(pj/lay-bar sales :quarter [:revenue :cost] {:position :stack})
   (pj/lay-line sales :quarter :units)]
  {:cols 1}))


(deftest
 t231_l1256
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v230_l1252)))


(def
 v233_l1262
 (->
  sales-by-region
  (pj/lay-bar :quarter [:revenue :cost] {:position :dodge})
  (pj/facet :region)
  (pj/lay-rule-h {:y-intercept 120})))


(deftest
 t234_l1267
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 2 (:panels s)) (= 2 (:lines s)))))
   v233_l1262)))


(def
 v236_l1280
 (pj/arrange
  [(->
    sales
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge}))
   (-> sales (pj/lay-line :quarter :units))]))


(deftest
 t237_l1286
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v236_l1280)))


(def
 v239_l1291
 (pj/arrange
  [(pj/arrange
    [(->
      sales
      (pj/lay-bar :quarter [:revenue :cost] {:position :dodge}))
     (->
      sales
      (pj/lay-bar :quarter [:revenue :cost] {:position :stack}))]
    {:cols 1})
   (-> sales (pj/lay-line :quarter [:revenue :cost :tax]))]))


(deftest
 t240_l1301
 (is ((fn [v] (= 3 (:panels (pj/svg-summary v)))) v239_l1291)))


(def
 v242_l1305
 (pj/arrange
  [(->
    sales-by-region
    (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
    (pj/facet :region))
   (->
    sales-by-region
    (pj/lay-line :quarter :units)
    (pj/facet :region))]
  {:width 900}))


(deftest
 t243_l1314
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v242_l1305)))


(def
 v245_l1318
 (pj/arrange
  (vec
   (for
    [r ["EU" "AS"]]
    (->
     sales-by-region
     (tc/select-rows (fn [row] (= r (:region row))))
     (pj/lay-bar :quarter [:revenue :cost :tax] {:position :dodge})
     (pj/options {:title r}))))
  {:share-scales #{:y}, :align-panels true}))


(deftest
 t246_l1327
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v245_l1318)))


(def
 v248_l1331
 (pj/pose
  {:layout {:direction :vertical, :weights [2 1]},
   :poses
   [(->
     sales
     (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack}))
    (-> sales (pj/lay-line :quarter [:revenue :cost]))]}))


(deftest
 t249_l1338
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v248_l1331)))


(def
 v251_l1342
 (pj/arrange
  [(pj/arrange
    [(->
      sales
      (pj/lay-bar :quarter [:revenue :cost] {:position :dodge}))
     (-> sales (pj/lay-line :quarter [:revenue :cost]))]
    {:cols 1})
   (pj/arrange
    [(->
      sales
      (pj/lay-area :quarter [:revenue :cost] {:position :stack}))
     (-> sales (pj/lay-point :quarter :units))]
    {:cols 1})]
  {:title "Measures four ways"}))


(deftest
 t252_l1357
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v251_l1342)))


(def
 v254_l1361
 (pj/arrange
  (vec
   (for
    [pos [:identity :dodge :stack :fill]]
    (->
     sales
     (pj/lay-bar :quarter [:revenue :cost :tax] {:position pos})
     (pj/options {:title (name pos)}))))
  {:cols 2}))


(deftest
 t255_l1368
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v254_l1361)))


(def
 v257_l1375
 (pj/arrange
  [(-> sales (pj/lay-line :quarter [:revenue :cost]))
   (-> sales (pj/lay-line :quarter [:tax :units]))]))


(deftest
 t258_l1379
 (is
  ((fn
    [v]
    (=
     {:panels 2, :lines 4}
     (select-keys (pj/svg-summary v) [:panels :lines])))
   v257_l1375)))


(def
 v260_l1394
 (kind/table
  {:column-names ["written" "what it reports"],
   :row-vectors
   (mapv
    (fn
     [[written f]]
     [(kind/code written)
      (try
       (do (pj/plot (f)) "draws")
       (catch Throwable e (first (str/split (ex-message e) #"\. "))))])
    [["{:color [:revenue :cost :tax]}"
      (fn*
       []
       (->
        sales
        (pj/lay-point
         :quarter
         :revenue
         {:color [:revenue :cost :tax]})))]
     ["{:series [:revenue]}"
      (fn* [] (-> sales (pj/lay-bar :quarter {:series [:revenue]})))]
     ["[:revenue 42]"
      (fn*
       []
       (-> sales (pj/lay-bar :quarter {:series [:revenue 42]})))]
     ["[:revenue :nope]"
      (fn* [] (-> sales (pj/lay-bar :quarter [:revenue :nope])))]
     ["a mapping already naming a consumed column"
      (fn*
       []
       (->
        sales
        (pj/pose
         {:x :quarter, :y [:revenue :cost :tax], :color :revenue})
        pj/lay-bar))]
     ["a pose carrying no data"
      (fn* [] (-> (pj/pose) (pj/lay-bar :quarter [:revenue :cost])))]
     ["{:y-min [:cost :tax]}"
      (fn*
       []
       (->
        sales
        (pj/lay-errorbar :quarter :revenue {:y-min [:cost :tax]})))]
     ["[:revenue :outlet]"
      (fn*
       []
       (->
        sales-by-region
        (pj/lay-bar :quarter [:revenue :outlet])))]])}))


(deftest
 t261_l1419
 (is
  ((fn
    [t]
    (and
     (= 8 (count (:row-vectors t)))
     (every?
      (fn [f] (try (pj/plot (f)) false (catch Throwable _ true)))
      [(fn*
        []
        (->
         sales
         (pj/lay-point
          :quarter
          :revenue
          {:color [:revenue :cost :tax]})))
       (fn* [] (-> sales (pj/lay-bar :quarter {:series [:revenue]})))
       (fn*
        []
        (-> sales (pj/lay-bar :quarter {:series [:revenue 42]})))
       (fn* [] (-> sales (pj/lay-bar :quarter [:revenue :nope])))
       (fn*
        []
        (->
         sales
         (pj/pose
          {:x :quarter, :y [:revenue :cost :tax], :color :revenue})
         pj/lay-bar))
       (fn* [] (-> (pj/pose) (pj/lay-bar :quarter [:revenue :cost])))
       (fn*
        []
        (->
         sales
         (pj/lay-errorbar :quarter :revenue {:y-min [:cost :tax]})))
       (fn*
        []
        (->
         sales-by-region
         (pj/lay-bar :quarter [:revenue :outlet])))])))
   v260_l1394)))


(def
 v263_l1442
 (->
  sales-by-region
  (pj/lay-line :quarter :revenue {:group [:region :outlet]})))


(deftest
 t264_l1445
 (is ((fn [v] (= 4 (:lines (pj/svg-summary v)))) v263_l1442)))


(def
 v266_l1451
 (-> sales (pj/lay-line :quarter :revenue {:stroke-dash [5 5]})))


(deftest
 t267_l1454
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 1 (count (:dash-patterns s))))))
   v266_l1451)))
