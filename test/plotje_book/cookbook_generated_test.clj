(ns
 plotje-book.cookbook-generated-test
 (:require
  [tablecloth.api :as tc]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [fastmath.random :as rng]
  [fastmath.stats :as fstats]
  [java-time.api :as jt]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [clojure.test :refer [deftest is]]))


(def
 v3_l30
 (->
  (rdatasets/datasets-iris)
  (pj/lay-boxplot :species :sepal-length)
  (pj/lay-point {:jitter true, :alpha 0.3})))


(deftest
 t4_l34
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:points s)) (= 3 (:polygons s)))))
   v3_l30)))


(def
 v6_l43
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length {:normalize :density, :alpha 0.5})
  pj/lay-density))


(deftest
 t7_l47
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v6_l43)))


(def
 v9_l55
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  (pj/lay-point {:alpha 0.6})
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t10_l60
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v9_l55)))


(def
 v12_l68
 (->
  (rdatasets/datasets-iris)
  (pj/lay-violin :species :petal-width {:alpha 0.3})
  (pj/lay-point {:jitter true, :alpha 0.4})))


(deftest
 t13_l72
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:polygons s)))))
   v12_l68)))


(def
 v15_l81
 (def
  ts-dates
  (take 52 (jt/iterate jt/plus (jt/local-date 2020 1 6) (jt/weeks 1)))))


(def
 v16_l83
 (def
  ts-ds
  {:date ts-dates,
   :value
   (map
    (fn*
     [p1__85519#]
     (+ 100.0 (* 30.0 (Math/sin (* (double p1__85519#) 0.12)))))
    (range 52))}))


(def
 v17_l87
 (->
  ts-ds
  (pj/lay-area :date :value {:alpha 0.2})
  pj/lay-line
  (pj/lay-point {:alpha 0.5})))


(deftest
 t18_l92
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 52 (:points s)) (= 1 (:lines s)) (= 1 (:polygons s)))))
   v17_l87)))


(def
 v20_l101
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/facet :species)))


(deftest
 t21_l105
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:panels s)))) v20_l101)))


(def
 v23_l116
 (->
  {:task ["Design" "Build" "Test" "Ship"],
   :start
   (mapv
    (fn* [p1__85520#] (.toInstant p1__85520#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-01T00:00:00.000-00:00"
     #inst "2024-03-15T00:00:00.000-00:00"
     #inst "2024-04-15T00:00:00.000-00:00"]),
   :end
   (mapv
    (fn* [p1__85521#] (.toInstant p1__85521#))
    [#inst "2024-02-01T00:00:00.000-00:00"
     #inst "2024-03-20T00:00:00.000-00:00"
     #inst "2024-04-15T00:00:00.000-00:00"
     #inst "2024-05-01T00:00:00.000-00:00"])}
  (pj/lay-interval-h :start :task {:x-end :end})
  (pj/options {:title "Project schedule"})))


(deftest
 t24_l124
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 4 (:polygons s)))))
   v23_l116)))


(def
 v26_l134
 (->
  (rdatasets/datasets-iris)
  (pj/lay-ridgeline :species :sepal-length {:color :species})))


(deftest
 t27_l137
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:polygons s)) (= 3 (:lines s)))))
   v26_l134)))


(deftest
 t28_l141
 (is
  ((fn
    [v]
    (let
     [shapes
      (->> (pj/plot v) (tree-seq coll? seq) (filter vector?))
      ys
      (fn
       [shape]
       (->>
        (:points (second shape))
        (re-seq #",([0-9.]+)")
        (map (comp parse-double second))))
      baselines
      (->>
       shapes
       (filter (fn* [p1__85522#] (= :polygon (first p1__85522#))))
       (map (fn* [p1__85523#] (reduce max (ys p1__85523#)))))
      grid-heights
      (->>
       shapes
       (filter (fn* [p1__85524#] (= :polyline (first p1__85524#))))
       (map ys)
       (filter
        (fn*
         [p1__85525#]
         (and (= 2 (count p1__85525#)) (apply = p1__85525#))))
       (map first))]
     (and
      (= 3 (count baselines))
      (every?
       (fn
        [b]
        (some
         (fn* [p1__85526#] (< (abs (- b p1__85526#)) 0.1))
         grid-heights))
       baselines))))
   v26_l134)))


(def
 v30_l167
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :fill, :color :species})))


(deftest
 t31_l170
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v30_l167)))


(def
 v33_l182
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model, :color nil})))


(deftest
 t34_l187
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v33_l182)))


(def
 v36_l206
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:alpha 0.3})
  (pj/lay-point
   {:data {:sepal-length [5.0 6.5], :sepal-width [3.5 3.0]},
    :x :sepal-length,
    :y :sepal-width,
    :color "red",
    :size 6})))


(deftest
 t37_l213
 (is
  ((fn
    [v]
    (and
     (= 152 (:points (pj/svg-summary v)))
     (=
      (+ 150 (* 3 2))
      (:points (pj/svg-summary (pj/facet v :species))))
     (=
      (+ 50 2)
      (:points
       (pj/svg-summary (pj/pose v {:where {:species "setosa"}}))))))
   v36_l206)))


(def
 v39_l234
 (->
  {:violation ["Meter" "Over time" "Parking" "Bus zone"],
   :tickets [462 181 92 30]}
  (pj/lay-bar :violation :tickets)
  (pj/coord :flip)
  (pj/lay-segment {:x 3.45, :y 300, :x-end 3, :y-end 100, :arrow :end})
  (pj/lay-text {:x 3.6, :y 300, :text "Parking ends a tier"})))


(deftest
 t40_l241
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 5 (:polygons s))
      (= 1 (:lines s))
      (contains? (set (:texts s)) "Parking ends a tier"))))
   v39_l234)))


(def
 v42_l252
 (def
  experiment
  {:condition ["A" "B" "C" "D"],
   :mean [10.0 15.0 12.0 18.0],
   :ci_lo [8.0 12.0 9.5 15.5],
   :ci_hi [12.0 18.0 14.5 20.5]}))


(def
 v43_l258
 (->
  experiment
  (pj/lay-point :condition :mean {:size 5})
  (pj/lay-errorbar {:y-min :ci_lo, :y-max :ci_hi})))


(deftest
 t44_l262
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 12 (:lines s)))))
   v43_l258)))


(def
 v46_l270
 (->
  experiment
  (pj/lay-lollipop :condition :mean)
  (pj/lay-errorbar {:y-min :ci_lo, :y-max :ci_hi})))


(deftest
 t47_l274
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 16 (:lines s)))))
   v46_l270)))


(def
 v49_l282
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-length {:alpha 0.3, :jitter true})
  (pj/lay-summary {:color :species})))


(deftest
 t50_l286
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 153 (:points s)) (= 3 (:lines s)))))
   v49_l282)))


(def
 v52_l294
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :total-bill :tip {:color :smoker})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options
   {:title "Tipping Behavior",
    :x-label "Total Bill ($)",
    :y-label "Tip ($)"})))


(deftest
 t53_l302
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (pos? (:points s))
      (= 2 (:lines s))
      (some #{"Tipping Behavior"} (:texts s)))))
   v52_l294)))


(def
 v55_l314
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  (pj/lay-point {:alpha 0.5})
  (pj/lay-smooth {:stat :linear-model, :confidence-band true})
  (pj/options {:title "Sepal Regression with Confidence Bands"})))


(deftest
 t56_l320
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:points s)) (pos? (:lines s)))))
   v55_l314)))


(def
 v58_l329
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:color :sex})
  (pj/options {:title "Dodged Bars (default)"})))


(deftest
 t59_l333
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v58_l329)))


(def
 v60_l335
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:position :stack, :color :sex})
  (pj/options {:title "Stacked Bars"})))


(deftest
 t61_l339
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v60_l335)))


(def
 v63_l346
 (def
  daily-temps
  {:day (range 1 15),
   :temp [12 14 14 16 18 17 15 13 14 16 19 21 20 18]}))


(def
 v64_l350
 (->
  daily-temps
  (pj/lay-step :day :temp {:color "#2196F3"})
  (pj/lay-point {:color "#2196F3", :size 3})
  (pj/options {:title "Daily Temperature (Step)"})))


(deftest
 t65_l355
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (pos? (:lines s))
      (pos? (:points s))
      (contains? (:colors s) "rgb(33,150,243)")
      (contains? (:sizes s) 3.0))))
   v64_l350)))


(def
 v67_l366
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point
   :sepal-length
   :sepal-width
   {:color :species, :alpha 0.4})
  (pj/lay-contour {:levels 5})))


(deftest
 t68_l370
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v67_l366)))


(def
 v70_l384
 (def
  longest-per-species
  (->
   (rdatasets/datasets-iris)
   (tc/group-by :species)
   (tc/order-by :sepal-length :desc)
   (tc/head 1)
   tc/ungroup)))


(def v71_l391 longest-per-species)


(def
 v72_l393
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:size 3, :color "#bbbbbb"})
  (pj/lay-point
   {:data longest-per-species,
    :x :sepal-length,
    :y :sepal-width,
    :size 5,
    :color "#cc3311"})
  (pj/lay-label
   {:data longest-per-species,
    :x :sepal-length,
    :y :sepal-width,
    :text :species,
    :align-x :right,
    :offset-x -8})))


(deftest
 t73_l402
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 153 (:points s))
      (= 3 (:label-boxes s))
      (=
       #{"versicolor" "setosa" "virginica"}
       (set
        (filter #{"versicolor" "setosa" "virginica"} (:texts s)))))))
   v72_l393)))


(def
 v75_l420
 (def
  species-share
  {:species ["setosa" "versicolor" "virginica"],
   :percent [33.3 33.3 33.3]}))


(def
 v76_l424
 (->
  species-share
  (pj/lay-bar :species :percent {:color "#a6cee3"})
  (pj/lay-text :species :percent {:text :percent, :align-x :right})
  (pj/coord :flip)))


(deftest
 t77_l429
 (is
  ((fn
    [fr]
    (let
     [text-layer
      (->>
       fr
       pj/plan
       :panels
       first
       :layers
       (filter (fn* [p1__85527#] (= :text (:mark p1__85527#))))
       first)]
     (= :right (-> text-layer :style :align-x))))
   v76_l424)))


(def
 v79_l450
 (->
  (rdatasets/datasets-iris)
  (pj/lay-bar :species)
  (pj/lay-label {:stat :count, :align-x :center})))


(deftest
 t80_l454
 (is
  ((fn
    [fr]
    (=
     ["50" "50" "50"]
     (->>
      fr
      pj/plan
      :panels
      first
      :layers
      (filter (fn* [p1__85528#] (= :text (:mark p1__85528#))))
      first
      :groups
      first
      :labels)))
   v79_l450)))


(def
 v82_l476
 (->
  {:sex ["male" "male" "female" "female"],
   :species ["cat" "dog" "cat" "dog"],
   :percent [21 17 9 14]}
  (pj/pose :sex :percent)
  (pj/lay-bar {:color :species})
  (pj/lay-label {:text :percent, :group :species, :align-x :center})))


(deftest
 t83_l483
 (is
  ((fn
    [fr]
    (let
     [layers
      (->> fr pj/plan :panels first :layers)
      groups
      (fn
       [mark]
       (->>
        layers
        (filter (fn* [p1__85529#] (= mark (:mark p1__85529#))))
        first
        :groups
        (mapv (juxt :label :dodge-idx))))]
     (= (groups :rect) (groups :text))))
   v82_l476)))


(def
 v85_l501
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:color-values
    {:setosa "#E91E63", :versicolor "#4CAF50", :virginica "#2196F3"},
    :title "Custom Palette Map"})))


(deftest
 t86_l508
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:points s)))))
   v85_l501)))


(def
 v88_l519
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/coord :fixed)
  (pj/options {:title "Fixed Aspect Ratio"})))


(deftest
 t89_l526
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      panel
      (first (:panels (pj/frames v)))
      [_ _ w h]
      (:drawing-area (:frames panel))]
     (and (pos? (:points s)) (= 3 (:lines s)) (> w h))))
   v88_l519)))


(def
 v91_l541
 (->
  {:x (range 20),
   :y
   (map (fn* [p1__85530#] (Math/sin (/ p1__85530# 3.0))) (range 20)),
   :change (map (fn* [p1__85531#] (- p1__85531# 10)) (range 20))}
  (pj/lay-line :x :y {:color "#999999"})
  (pj/lay-point :x :y {:color :change, :size 5})
  (pj/options
   {:color-range :diverging,
    :color-midpoint 0,
    :title "Diverging Color Scale"})))


(deftest
 t92_l550
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 20 (:points s)))))
   v91_l541)))


(def
 v94_l558
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:confidence-band true})
  (pj/options {:title "LOESS with 95% CI"})))


(deftest
 t95_l564
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)) (= 3 (:polygons s)))))
   v94_l558)))


(def
 v97_l573
 (def
  iris-sepal
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/options {:title "Sepal", :width 300, :height 250}))))


(def
 v98_l578
 (def
  iris-petal
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :petal-length :petal-width {:color :species})
   (pj/options {:title "Petal", :width 300, :height 250}))))


(def
 v99_l583
 (pj/arrange
  [iris-sepal iris-petal]
  {:title "Iris Dashboard", :cols 2}))


(deftest
 t100_l586
 (is
  ((fn
    [v]
    (and
     (pj/pose? v)
     (every?
      (set (:texts (pj/svg-summary v)))
      ["Iris Dashboard" "Sepal" "Petal"])))
   v99_l583)))


(def
 v102_l599
 (def
  top-cities
  {:city ["Tokyo" "Delhi" "Shanghai" "São Paulo" "Mumbai"],
   :population [37.4 32.9 29.2 22.4 21.7],
   :area [2194 1484 6341 1521 603]}))


(def
 v103_l604
 (->
  top-cities
  (pj/lay-point :area :population)
  (pj/lay-text {:text :city, :align-x :center, :offset-y -10})
  (pj/options {:title "Population vs Area"})))


(deftest
 t104_l609
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 5 (:points s))
      (every? (set (:texts s)) ["Tokyo" "Delhi"]))))
   v103_l604)))


(def
 v106_l644
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/lay-rule-h {:y-intercept 3.0})
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5, :alpha 0.3})))


(deftest
 t107_l649
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v106_l644)))


(def
 v109_l662
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length)
  (pj/lay-rule-v
   {:x-intercept
    (fstats/mean (:sepal-length (rdatasets/datasets-iris))),
    :color "firebrick",
    :size 2})))


(deftest
 t110_l668
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v109_l662)))


(def
 v112_l677
 (->
  (rdatasets/datasets-iris)
  (pj/lay-histogram :sepal-length)
  (pj/lay-rule-h {:y-intercept 20, :color "firebrick"})
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5, :alpha 0.2})))


(deftest
 t113_l682
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:lines s)) (pos? (:visible-tiles s)))))
   v112_l677)))


(def
 v115_l695
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length)
  (pj/lay-rug :sepal-length)
  (pj/lay-rule-v
   {:x-intercept
    (fstats/mean (:sepal-length (rdatasets/datasets-iris))),
    :color "firebrick"})))


(deftest
 t116_l701
 (is
  ((fn
    [fr]
    (let
     [top
      (fn [p] (-> p pj/plan :panels first :y-domain second))
      bare
      (-> (rdatasets/datasets-iris) (pj/lay-density :sepal-length))]
     (and
      (< (top fr) 0.5)
      (= (top fr) (top bare))
      (<= 2 (top (pj/lay-rule-h bare {:y-intercept 2}))))))
   v115_l695)))


(def
 v118_l725
 (def
  life-tracks
  (->
   (rdatasets/gapminder-gapminder)
   (tc/select-rows
    (fn*
     [p1__85532#]
     (#{"Cambodia" "Botswana" "Japan" "Rwanda" "China"}
      (:country p1__85532#))))
   (tc/select-columns [:country :year :life-exp]))))


(def
 v119_l731
 (->
  life-tracks
  (pj/lay-line :year :life-exp {:color :country})
  (pj/options
   {:title "Life expectancy at birth", :width 620, :height 380})))


(deftest
 t120_l736
 (is ((fn [v] (= 5 (:lines (pj/svg-summary v)))) v119_l731)))


(def
 v122_l746
 (->
  life-tracks
  (pj/lay-line :year :life-exp {:color :country})
  (pj/lay-text
   {:data
    (tc/select-rows
     life-tracks
     (fn* [p1__85533#] (= 2007 (:year p1__85533#)))),
    :x :year,
    :y :life-exp,
    :text :country,
    :color :country,
    :offset-x 8})
  (pj/options
   {:title "Life expectancy at birth",
    :width 620,
    :height 380,
    :legend-position :none})))


(deftest
 t123_l755
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 5 (:lines s))
      (every?
       (set (:texts s))
       ["Rwanda" "Cambodia" "China" "Japan" "Botswana"]))))
   v122_l746)))


(def
 v125_l772
 (->
  (rdatasets/gapminder-gapminder)
  (tc/select-rows
   (fn* [p1__85534#] (= "Rwanda" (:country p1__85534#))))
  (pj/lay-line :year :life-exp {:color "#4477aa"})
  (pj/lay-point
   {:data {:year [1992], :life-exp [23.599]},
    :x :year,
    :y :life-exp,
    :color "#cc3311",
    :size 6})
  (pj/lay-line
   {:data {:year [1972 1990], :life-exp [30 24.5]},
    :x :year,
    :y :life-exp,
    :color "#777777",
    :stroke-dash :dotted})
  (pj/lay-text
   {:x 1971,
    :y 30,
    :align-x :right,
    :offset-x -4,
    :color "#333333",
    :text "life expectancy fell to 23.6 years in 1992"})
  (pj/lay-text
   {:in :drawing-area,
    :x 10,
    :y 8,
    :color "#777777",
    :text "Rwanda, 1952-2007"})
  (pj/options
   {:width 640, :height 400, :y-label "life expectancy at birth"})))


(deftest
 t126_l788
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (every?
       (set (:texts s))
       ["life expectancy fell to 23.6 years in 1992"
        "Rwanda, 1952-2007"])
      (= 1 (:points s))
      (= 5 (-> v pj/plan :panels first :layers count)))))
   v125_l772)))


(def
 v128_l823
 (def
  life-history
  (->
   (rdatasets/gapminder-gapminder)
   (tc/select-columns [:country :year :life-exp]))))


(def
 v129_l827
 (def
  ends-highest
  (->
   life-history
   (tc/select-rows (fn* [p1__85535#] (= 2007 (:year p1__85535#))))
   (tc/order-by :life-exp :desc)
   (tc/rows :as-maps)
   first
   :country)))


(def
 v130_l835
 (def
  gained-most
  (->
   life-history
   (tc/group-by :country)
   (tc/aggregate
    {:gain
     (fn
      [ds]
      (- (reduce max (:life-exp ds)) (reduce min (:life-exp ds))))})
   (tc/order-by :gain :desc)
   (tc/rows :as-maps)
   first
   :$group-name)))


(def
 v132_l849
 (def
  sharpest-fall
  (->
   life-history
   (tc/order-by [:country :year])
   (tc/group-by :country)
   (tc/add-column
    :fall
    (fn
     [ds]
     (let [ys (vec (:life-exp ds))] (cons 0 (map - (rest ys) ys)))))
   tc/ungroup
   (tc/order-by :fall)
   (tc/rows :as-maps)
   first)))


(def v133_l861 [ends-highest gained-most sharpest-fall])


(deftest
 t134_l863
 (is
  ((fn
    [[a b c]]
    (and
     (= "Japan" a)
     (= "Oman" b)
     (= "Rwanda" (:country c))
     (= 1992 (:year c))
     (< -21 (:fall c) -20)))
   v133_l861)))


(def
 v136_l874
 (let
  [named
   #{ends-highest gained-most (:country sharpest-fall)}
   chosen
   (tc/select-rows
    life-history
    (fn* [p1__85536#] (named (:country p1__85536#))))]
  (->
   life-history
   (pj/lay-line :year :life-exp {:group :country, :color "#d0d0d0"})
   (pj/lay-line
    {:data chosen, :x :year, :y :life-exp, :color :country})
   (pj/lay-text
    {:data
     (tc/select-rows
      chosen
      (fn* [p1__85537#] (= 2007 (:year p1__85537#)))),
     :x :year,
     :y :life-exp,
     :text :country,
     :color :country,
     :offset-x 8})
   (pj/lay-line
    {:data
     {:year [1972 (:year sharpest-fall)],
      :life-exp [31 (:life-exp sharpest-fall)]},
     :x :year,
     :y :life-exp,
     :color "#777777",
     :stroke-dash :dotted})
   (pj/lay-text
    {:x 1971,
     :y 31,
     :align-x :right,
     :offset-x -4,
     :color "#333333",
     :text
     (format
      "%s, %d: a fall of %.0f years in one step"
      (:country sharpest-fall)
      (:year sharpest-fall)
      (- (:fall sharpest-fall)))})
   (pj/lay-text
    {:in :drawing-area,
     :x 10,
     :y 8,
     :color "#888888",
     :text
     (format
      "%d countries, 1952-2007"
      (count (distinct (:country life-history))))})
   (pj/options
    {:width 760,
     :height 430,
     :legend-position :none,
     :y-label "life expectancy at birth"}))))


(deftest
 t137_l898
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (every? (set (:texts s)) ["Japan" "Oman" "Rwanda"])
      (some
       (fn*
        [p1__85538#]
        (re-find #"^Rwanda, 1992: a fall of 20 years" p1__85538#))
       (:texts s))
      (some
       (fn* [p1__85539#] (= "142 countries, 1952-2007" p1__85539#))
       (:texts s)))))
   v136_l874)))


(def
 v139_l912
 (let
  [r
   (rng/rng :jdk 77)
   xs
   (range 0 10 0.5)
   ys
   (map
    (fn*
     [p1__85540#]
     (+ (* 3 p1__85540#) 5 (* 2 (- (rng/drandom r) 0.5))))
    xs)]
  (->
   {:x xs, :y ys}
   (pj/lay-point :x :y)
   (pj/lay-smooth {:stat :linear-model})
   (pj/options {:title "Simulated: y = 3x + 5 + noise"}))))


(deftest
 t140_l923
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 20 (:points s))
      (= 1 (:lines s))
      (some #{"Simulated: y = 3x + 5 + noise"} (:texts s)))))
   v139_l912)))


(deftest
 t141_l928
 (is
  ((fn
    [v]
    (let
     [{:keys [x1 y1 x2 y2]}
      (-> v pj/plan :panels first :layers last :groups first)]
     (and
      (zero? x1)
      (< (abs (- 5 y1)) 0.2)
      (< (abs (- 3 (/ (- y2 y1) (- x2 x1)))) 0.1))))
   v139_l912)))


(def
 v143_l949
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-point :bill-length-mm :bill-depth-mm {:color :species})
  (pj/options {:title "Palmer Penguins: Bill Dimensions"})))


(deftest
 t144_l953
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 342 (:points s)))))
   v143_l949)))


(def
 v146_l959
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/pose :bill-length-mm :bill-depth-mm {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options {:title "Bill Length vs Depth with Regression"})))


(deftest
 t147_l965
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 342 (:points s)) (= 3 (:lines s)))))
   v146_l959)))


(deftest
 t148_l969
 (is
  ((fn
    [v]
    (let
     [slopes
      (->>
       (-> v pj/plan :panels first :layers last :groups)
       (map (fn [{:keys [x1 y1 x2 y2]}] (/ (- y2 y1) (- x2 x1)))))]
     (and (= 3 (count slopes)) (every? pos? slopes))))
   v146_l959)))


(def
 v150_l987
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/pose :bill-length-mm :bill-depth-mm {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model, :color nil})
  (pj/options
   {:title "Simpson's Paradox: Overall vs Per-Group Trend"})))


(deftest
 t151_l993
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 342 (:points s)) (= 1 (:lines s)))))
   v150_l987)))


(deftest
 t152_l997
 (is
  ((fn
    [v]
    (let
     [slopes
      (->>
       (-> v pj/plan :panels first :layers last :groups)
       (map (fn [{:keys [x1 y1 x2 y2]}] (/ (- y2 y1) (- x2 x1)))))]
     (and (= 1 (count slopes)) (neg? (first slopes)))))
   v150_l987)))


(def
 v154_l1013
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:color :species})
  (pj/options {:title "Species by Island"})))


(deftest
 t155_l1017
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v154_l1013)))


(def
 v157_l1023
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/pose :flipper-length-mm :body-mass-g {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options {:title "Flipper Length vs Body Mass"})))


(deftest
 t158_l1029
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 342 (:points s)) (= 3 (:lines s)))))
   v157_l1023)))


(def
 v160_l1035
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-histogram :body-mass-g {:color :species})
  (pj/options {:title "Body Mass Distribution"})))


(deftest
 t161_l1039
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v160_l1035)))


(def
 v163_l1047
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :total-bill :tip {:color :smoker})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options
   {:title "Tipping: Smokers vs Non-Smokers",
    :x-label "Total Bill ($)",
    :y-label "Tip ($)"})))


(deftest
 t164_l1054
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 244 (:points s)) (= 2 (:lines s)))))
   v163_l1047)))


(def
 v166_l1060
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:color :time})
  (pj/options {:title "Visits by Day and Meal Time"})))


(deftest
 t167_l1064
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v166_l1060)))


(def
 v169_l1070
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:position :stack, :color :time})
  (pj/options {:title "Visits by Day (Stacked)"})))


(deftest
 t170_l1074
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v169_l1070)))


(def
 v172_l1080
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:color :sex})
  (pj/coord :flip)
  (pj/options {:title "Day by Gender (Horizontal)"})))


(deftest
 t173_l1085
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v172_l1080)))


(def
 v175_l1093
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy {:color :class})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options {:title "Displacement vs Highway MPG by Class"})))


(deftest
 t176_l1099
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 234 (:points s)) (pos? (:lines s)))))
   v175_l1093)))


(def
 v178_l1105
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :cty {:color :drv})
  (pj/options {:title "Engine Displacement vs City Fuel Efficiency"})))


(deftest
 t179_l1109
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 234 (:points s)))))
   v178_l1105)))


(def
 v181_l1115
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-bar :drv)
  (pj/options {:title "Cars by Drive Type"})))


(deftest
 t182_l1119
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v181_l1115)))


(def
 v184_l1140
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 500 {:seed 1, :repeat? false})
  (pj/lay-point :carat :price {:color :cut})
  (pj/options {:title "Diamonds (500 rows, SVG)"})))


(deftest
 t185_l1145
 (is ((fn [v] (= 500 (:points (pj/svg-summary v)))) v184_l1140)))


(def
 v187_l1152
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/lay-point :carat :price {:color :cut, :alpha 0.3})
  (pj/options
   {:title "Diamonds (53,940 rows, BufferedImage)", :format :bufimg})))


(deftest
 t188_l1157
 (is
  ((fn [v] (instance? java.awt.image.BufferedImage (pj/plot v)))
   v187_l1152)))


(deftest
 t189_l1159
 (is
  ((fn
    [_]
    (let
     [pose
      (->
       (rdatasets/ggplot2-diamonds)
       (pj/lay-point :carat :price {:color :cut}))
      size
      (fn
       [extension]
       (let
        [file (java.io.File/createTempFile "plotje-size" extension)]
        (pj/save pose (str file))
        (let [n (.length file)] (.delete file) n)))]
     (and
      (< 9000000 (size ".svg") 11000000)
      (< (size ".png") 1000000)
      (= 53940 (:points (pj/svg-summary pose))))))
   v187_l1152)))


(def
 v191_l1187
 (def
  quarterly-revenue
  (->
   {:quarter ["Q1 2024" "Q2 2024" "Q3 2024" "Q4 2024"],
    :revenue [1250000 1480000 1310000 1720000]}
   (pj/lay-bar :quarter :revenue)
   (pj/options
    {:x-tick-angle -45,
     :y-label "revenue in US dollars",
     :thousands-separator ","}))))


(def v192_l1195 quarterly-revenue)


(deftest
 t193_l1197
 (is
  ((fn [v] (.contains (pr-str (pj/plot v)) "rotate(-45")) v192_l1195)))


(def v195_l1204 (pj/options quarterly-revenue {:format :bufimg}))


(deftest
 t196_l1206
 (is
  ((fn [v] (instance? java.awt.image.BufferedImage (pj/plot v)))
   v195_l1204)))


(def
 v198_l1214
 (let
  [path (str (java.io.File/createTempFile "plotje-diamonds" ".png"))]
  (->
   (rdatasets/ggplot2-diamonds)
   (pj/lay-point :carat :price {:color :cut})
   (pj/save path))
  (with-open
   [in (java.io.FileInputStream. path)]
   (let
    [bs (byte-array 8)]
    (.read in bs)
    (mapv (fn* [p1__85541#] (bit-and p1__85541# 255)) (vec bs))))))


(deftest
 t199_l1224
 (is ((fn [bs] (= [137 80 78 71 13 10 26 10] bs)) v198_l1214)))
