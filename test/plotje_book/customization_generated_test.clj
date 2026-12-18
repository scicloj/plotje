(ns
 plotje-book.customization-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [clojure2d.color :as c2d]
  [clojure.test :refer [deftest is]]))


(def
 v3_l42
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:width 800, :height 400})))


(deftest
 t4_l46
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 800 (:width s)) (= 400 (:height s)))))
   v3_l42)))


(def
 v6_l54
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:width 800, :height 200})))


(deftest
 t7_l58
 (is
  ((fn
    [v]
    (let
     [taller
      (->
       (rdatasets/datasets-iris)
       (pj/lay-point :sepal-length :sepal-width {:color :species})
       (pj/options {:width 800, :height 400}))
      font-sizes
      (fn [fr] (set (re-seq #":font-size [0-9.]+" (str (pj/plot fr)))))
      s
      (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (= 800 (:width s))
      (= 200 (:height s))
      (= (:sizes s) (:sizes (pj/svg-summary taller)))
      (= (font-sizes v) (font-sizes taller))
      (<
       (:panel-height (pj/plan v))
       (:panel-height (pj/plan taller))))))
   v6_l54)))


(def
 v9_l76
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:title "Iris Sepal Measurements",
    :x-label "Length (cm)",
    :y-label "Width (cm)"})))


(deftest
 t10_l82
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (some #{"Iris Sepal Measurements"} (:texts s)))))
   v9_l76)))


(def
 v12_l88
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:title "Iris Measurements",
    :subtitle "Sepal dimensions across three species",
    :caption "Source: Fisher's Iris dataset (1936)"})))


(deftest
 t13_l94
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (=
       #{:fill-label
         :color-label
         :alpha-label
         :shape-label
         :size-label}
       (set
        (filter
         (fn* [p1__87871#] (re-find #"-label$" (name p1__87871#)))
         (keys (dissoc pj/plot-option-docs :x-label :y-label)))))
      (some #{"Iris Measurements"} (:texts s))
      (some (fn [t] (.contains t "Sepal dimensions")) (:texts s)))))
   v12_l88)))


(def
 v15_l113
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:color-label "Species (override)"})))


(deftest
 t16_l117
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (some #{"Species (override)"} (:texts s)))))
   v15_l113)))


(def
 v18_l123
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:size :petal-length})
  (pj/options {:size-label "Petal length (override)"})))


(deftest
 t19_l127
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (some #{"Petal length (override)"} (:texts s)))))
   v18_l123)))


(def
 v21_l133
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:alpha :petal-length})
  (pj/options {:alpha-label "Petal length (override)"})))


(deftest
 t22_l137
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (some #{"Petal length (override)"} (:texts s)))))
   v21_l133)))


(def
 v24_l145
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point
   :sepal-length
   :sepal-width
   {:color :species, :shape :species})
  (pj/options {:shape-label "Marker (override)"})))


(deftest
 t25_l149
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (+ (:points s) (:polygons s)))
      (some #{"Marker (override)"} (:texts s)))))
   v24_l145)))


(def
 v27_l164
 (->
  {:x [1 2 3 1 2 3], :y [1 1 1 2 2 2], :z [10 20 30 40 50 60]}
  (pj/lay-tile :x :y {:fill :z})))


(deftest
 t28_l167
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (and (texts "z") (not (texts "fill")))))
   v27_l164)))


(def
 v30_l173
 (->
  {:x [1 2 3 1 2 3], :y [1 1 1 2 2 2], :z [10 20 30 40 50 60]}
  (pj/lay-tile :x :y {:fill :z})
  (pj/options {:fill-label "Score"})))


(deftest
 t31_l177
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (some #{"Score"} (:texts s)) (pos? (:visible-tiles s)))))
   v30_l173)))


(def
 v33_l186
 (->
  {:x [1 2 3 1 2 3], :y [1 1 1 2 2 2], :z [10 20 30 40 50 60]}
  (pj/lay-tile :x :y {:fill :z})
  (pj/options {:color-label "Score"})))


(deftest
 t34_l190
 (is ((fn [v] (some #{"Score"} (:texts (pj/svg-summary v)))) v33_l186)))


(def
 v36_l203
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species {:color :species})))


(deftest
 t37_l206
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) fills (disj (:colors s) "none")]
     (and (= 3 (:polygons s)) (= 3 (count fills)))))
   v36_l203)))


(def
 v39_l222
 (->
  {:product
   (map (fn* [p1__87872#] (str "Product " p1__87872#)) (range 12)),
   :revenue [120 95 140 60 175 80 110 150 90 130 70 160]}
  (pj/lay-bar :product :revenue)
  (pj/options {:x-tick-angle -45})))


(deftest
 t40_l227
 (is
  ((fn
    [v]
    (and
     (= 12 (:polygons (pj/svg-summary v)))
     (.contains (pr-str (pj/plot v)) "rotate(-45")))
   v39_l222)))


(def
 v42_l236
 (->
  {:product
   (map (fn* [p1__87873#] (str "Product " p1__87873#)) (range 12)),
   :revenue [120 95 140 60 175 80 110 150 90 130 70 160]}
  (pj/lay-bar :product :revenue)
  (pj/options {:x-tick-angle -45, :x-tick-label-pad 90})))


(deftest
 t43_l242
 (is ((fn [v] (= 12 (:polygons (pj/svg-summary v)))) v42_l236)))


(def
 v45_l254
 (->
  {:team ["Operations" "Research" "Customer support"],
   :headcount [42 17 29]}
  (pj/lay-bar :team :headcount)
  (pj/coord :flip)
  (pj/options {:y-tick-angle -90})))


(deftest
 t46_l260
 (is
  ((fn
    [v]
    (and
     (= 3 (:polygons (pj/svg-summary v)))
     (.contains (pr-str (pj/plot v)) "rotate(-90")))
   v45_l254)))


(def
 v48_l275
 (->
  {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"],
   :tickets [462389 181444 163294]}
  (pj/lay-bar :tickets :violation)
  (pj/lay-label :tickets :violation {:text :tickets, :align-x :right})
  (pj/options {:thousands-separator ","})))


(deftest
 t49_l281
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (and (contains? texts "462,389") (contains? texts "100,000"))))
   v48_l275)))


(def
 v51_l291
 (->
  {:violation ["Meter Expired" "Over Time Limit"],
   :tickets [462389 181444]}
  (pj/lay-bar :tickets :violation)
  (pj/lay-label :tickets :violation {:text :tickets, :align-x :right})
  (pj/options {:thousands-separator "."})))


(deftest
 t52_l297
 (is
  ((fn [v] (contains? (set (:texts (pj/svg-summary v))) "462.389"))
   v51_l291)))


(def
 v54_l305
 (let
  [panel-width
   (fn
    [opts]
    (->
     {:x [1 2 3], :y [1000000 2000000 3000000]}
     (pj/lay-point :x :y)
     (pj/options opts)
     pj/plan
     :panel-width))]
  {:ungrouped (panel-width {}),
   :grouped (panel-width {:thousands-separator ","})}))


(deftest
 t55_l314
 (is ((fn [m] (< (:grouped m) (:ungrouped m))) v54_l305)))


(def
 v57_l319
 (->
  {:x [1], :y [1], :amount [1234.56]}
  (pj/lay-label :x :y {:text :amount})
  (pj/options {:thousands-separator ","})))


(deftest
 t58_l323
 (is
  ((fn [v] (contains? (set (:texts (pj/svg-summary v))) "1,234.56"))
   v57_l319)))


(def
 v60_l335
 (->
  (for [y (range 2020 2031)] {:year y, :revenue (* 1000 (- y 2019))})
  (pj/lay-point :year :revenue)
  (pj/options {:thousands-separator ","})
  pj/plan
  :panels
  first
  :x-ticks
  :labels))


(deftest
 t61_l344
 (is ((fn [labels] (= "2,020" (first labels))) v60_l335)))


(def
 v63_l350
 (->
  (for [y (range 2020 2024)] {:year y, :revenue (* 1000 (- y 2019))})
  (pj/lay-bar :year :revenue {:x-type :categorical})
  (pj/options {:thousands-separator ","})
  pj/plan
  :panels
  first
  :x-ticks
  :labels))


(deftest
 t64_l359
 (is
  ((fn [labels] (= ["2020" "2021" "2022" "2023"] (vec labels)))
   v63_l350)))


(def
 v66_l365
 (->>
  (->
   (for
    [i (range 8)]
    {:xx (double i),
     :yy (double i),
     :volume (* 100000 (inc i)),
     :region (str "region " i)})
   (pj/lay-point :xx :yy {:size :volume, :color :region})
   (pj/options {:thousands-separator ","})
   pj/svg-summary
   :texts)
  (filter (fn* [p1__87874#] (re-find #"," p1__87874#)))
  distinct
  sort))


(deftest
 t67_l375
 (is
  ((fn
    [texts]
    (and
     (=
      ["100,000"
       "200,000"
       "300,000"
       "400,000"
       "500,000"
       "600,000"
       "700,000"
       "800,000"]
      (vec texts))
     (some
      #{"40,000"}
      (->
       {:xx [1 2 3], :yy [1 2 3], :volume [1000 25000 99000]}
       (pj/lay-point :xx :yy {:color :volume})
       (pj/options {:thousands-separator ","})
       pj/svg-summary
       :texts))))
   v66_l365)))


(def
 v69_l396
 (->
  {:region ["North" "South" "East"], :profit [1234.5 1500.25 2680.75]}
  (pj/lay-bar :profit :region)
  (pj/lay-label :profit :region {:text :profit, :align-x :right})
  (pj/options {:thousands-separator ".", :decimal-separator ","})))


(deftest
 t71_l406
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (and
      (contains? texts "1.234,5")
      (contains? texts "2.680,75")
      (some (fn [t] (re-matches #"\d\.\d00" t)) texts))))
   v69_l396)))


(def
 v73_l425
 (->
  (for
   [day (range 1 8) hour (range 0 24)]
   {:day day,
    :hour hour,
    :load (+ (* 0.3 (Math/sin (* 0.5 hour))) (* 0.2 (mod day 3)))})
  (pj/lay-tile :day :hour {:fill :load})
  (pj/scale
   :x
   {:breaks [1 2 3 4 5 6 7],
    :tick-labels ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]})
  (pj/options {:title "Weekly Load by Hour"})))


(deftest
 t74_l433
 (is
  ((fn
    [v]
    (let
     [texts (set (:texts (pj/svg-summary v)))]
     (every? texts ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"])))
   v73_l425)))


(def
 v76_l448
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point
   :sepal-length
   :sepal-width
   {:color :species, :alpha 0.5, :size 5})))


(deftest
 t77_l451
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:panels s))
      (= 150 (:points s))
      (contains? (:alphas s) 0.5)
      (contains? (:sizes s) 5.0))))
   v76_l448)))


(def
 v79_l459
 (-> {:x [1 2 3 4 5], :y [2 4 3 5 4]} (pj/lay-line :x :y {:size 3})))


(deftest
 t80_l462
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v79_l459)))


(def
 v82_l470
 (->
  {:x [1 2 3 4 5], :y [2 4 3 5 4]}
  (pj/lay-line :x :y {:stroke-dash :dashed})))


(deftest
 t83_l473
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:dashed-lines s))
      (contains? (:dash-patterns s) "6.00 4.00"))))
   v82_l470)))


(def
 v85_l479
 (->
  {:x [1 2 3 4 5], :y [2 4 3 5 4]}
  (pj/lay-line :x :y {:stroke-dash :dotted})))


(deftest
 t86_l482
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:dashed-lines s))
      (contains? (:dash-patterns s) "1.00 3.00"))))
   v85_l479)))


(def
 v88_l488
 (->
  {:x [1 2 3 4 5], :y [2 4 3 5 4]}
  (pj/lay-line :x :y {:stroke-dash :solid})))


(deftest
 t89_l491
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:lines s)) (= 0 (:dashed-lines s)))))
   v88_l488)))


(def
 v91_l498
 (->
  {:x [1 2 3 4 5], :y [2 4 3 5 4]}
  (pj/lay-line :x :y {:stroke-dash [12 4]})))


(deftest
 t92_l501
 (is
  ((fn
    [v]
    (contains? (:dash-patterns (pj/svg-summary v)) "12.00 4.00"))
   v91_l498)))


(def
 v94_l507
 (try
  (->
   {:x [1 2 3], :y [1 3 2], :g ["p" "q" "p"]}
   (pj/lay-line :x :y {:stroke-dash :g})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t95_l514
 (is
  ((fn [m] (re-find #":stroke-dash is one dash pattern" m)) v94_l507)))


(def
 v97_l519
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species {:alpha 0.4})))


(deftest
 t98_l522
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:polygons s)) (contains? (:alphas s) 0.4))))
   v97_l519)))


(def
 v100_l551
 (->
  {:x [1 2 3], :y [2 3 1]}
  (pj/lay-point :x :y {:size 5, :color "#888888"})
  (pj/lay-text
   :x
   :y
   {:text :tag,
    :align-x :center,
    :align-y :bottom,
    :data {:x [1 3], :y [2 1], :tag ["steady" "dip"]}})
  (pj/lay-text
   :x
   :y
   {:text :tag,
    :align-x :center,
    :align-y :bottom,
    :font-weight :bold,
    :data {:x [2], :y [3], :tag ["peak"]}})))


(deftest
 t101_l559
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 1 (:bold-texts s))
      (= 0 (:italic-texts s))
      (every? (set (:texts s)) ["steady" "dip" "peak"]))))
   v100_l551)))


(def
 v103_l570
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point
   :sepal-length
   :sepal-width
   {:color :species, :alpha 0.5})
  (pj/lay-label
   {:text :note,
    :font-style :italic,
    :data
    {:sepal-length [7.0],
     :sepal-width [4.2],
     :note ["setosa sits apart"]}})))


(deftest
 t104_l576
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:italic-texts s)) (= 0 (:bold-texts s)))))
   v103_l570)))


(def
 v106_l592
 (->
  {:x [1], :y [1]}
  (pj/lay-label
   :x
   :y
   {:text :tag, :data {:x [1], :y [1], :tag ["a boxed label"]}})))


(def
 v107_l595
 (->
  {:x [1], :y [1]}
  (pj/lay-text
   :x
   :y
   {:text :tag,
    :box true,
    :data {:x [1], :y [1], :tag ["a boxed label"]}})))


(deftest
 t108_l599
 (is
  ((fn
    [v]
    (and
     (= 1 (:label-boxes (pj/svg-summary v)))
     (=
      (str (pj/plot v))
      (str
       (pj/plot
        (->
         {:x [1], :y [1]}
         (pj/lay-label
          :x
          :y
          {:text :tag,
           :data {:x [1], :y [1], :tag ["a boxed label"]}})))))))
   v107_l595)))


(def
 v110_l620
 (->
  {:x [1 1 1], :y [3 2 1]}
  (pj/lay-point :x :y {:size 5, :color "#888888"})
  (pj/lay-label
   :x
   :y
   {:text :tag,
    :box {:corner-radius 8},
    :align-x :left,
    :offset-x 12,
    :data {:x [1], :y [3], :tag ["corner-radius 8"]}})
  (pj/lay-label
   :x
   :y
   {:text :tag,
    :align-x :left,
    :offset-x 12,
    :data {:x [1], :y [2], :tag ["the default, 3"]}})
  (pj/lay-label
   :x
   :y
   {:text :tag,
    :box {:corner-radius 0},
    :align-x :left,
    :offset-x 12,
    :data {:x [1], :y [1], :tag ["corner-radius 0"]}})))


(deftest
 t111_l631
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 3 (:label-boxes s))
      (= 3 (:points s))
      (=
       [8.0 3.0 0.0]
       (->>
        (pj/plan v)
        :panels
        first
        :layers
        (filter (fn* [p1__87875#] (= :text (:mark p1__87875#))))
        (mapv
         (fn*
          [p1__87876#]
          (-> p1__87876# :style :box :corner-radius))))))))
   v110_l620)))


(def
 v113_l650
 (->
  {:x [1], :y [1]}
  (pj/lay-label
   :x
   :y
   {:text :tag,
    :box false,
    :data {:x [1], :y [1], :tag ["bare text"]}})))


(deftest
 t114_l654
 (is
  ((fn
    [v]
    (and
     (zero? (:label-boxes (pj/svg-summary v)))
     (=
      (str (pj/plot v))
      (str
       (pj/plot
        (->
         {:x [1], :y [1]}
         (pj/lay-text
          :x
          :y
          {:text :tag,
           :data {:x [1], :y [1], :tag ["bare text"]}})))))))
   v113_l650)))


(def
 v116_l677
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:alpha 0.4})
  (pj/lay-rule-h {:y-intercept 3.0, :color "#cc3311"})
  (pj/lay-rule-h {:y-intercept 3.0, :color "#4477aa", :offset-y -25})))


(deftest
 t117_l682
 (is
  ((fn
    [fr]
    (=
     [nil nil -25]
     (->> fr pj/plan :panels first :layers (mapv :offset-y))))
   v116_l677)))


(def v119_l696 (:band-opacity (pj/config)))


(deftest t120_l698 (is ((fn [v] (= 0.15 v)) v119_l696)))


(def
 v122_l702
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5})
  (pj/lay-band-h {:y-min 3.0, :y-max 3.5, :alpha 0.3})))


(deftest
 t123_l707
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v122_l702)))


(def v125_l713 (:band-color (pj/config)))


(deftest t126_l715 (is ((fn [v] (= "#7F7F7F" v)) v125_l713)))


(def
 v128_l720
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-band-v {:x-min 5.5, :x-max 6.5})
  (pj/options {:band-color "#2a9d8f"})))


(deftest
 t129_l725
 (is
  ((fn
    [v]
    (let
     [band
      (->>
       (pj/plan v)
       :panels
       first
       :layers
       (filter (fn* [p1__87877#] (= :band-v (:mark p1__87877#))))
       first)]
     (= [(/ 42 255.0) (/ 157 255.0) (/ 143 255.0) 1.0] (:color band))))
   v128_l720)))


(def
 v131_l748
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/lay-line
   {:data
    {:species
     ["setosa"
      "setosa"
      "versicolor"
      "versicolor"
      "virginica"
      "virginica"],
     :sepal-length [4.3 7.9 4.3 7.9 4.3 7.9],
     :sepal-width [3.5 3.5 2.8 2.8 3.0 3.0]},
    :color "#cc3311"})
  (pj/facet :species)))


(deftest
 t132_l757
 (is
  ((fn
    [v]
    (and
     (= 3 (:lines (pj/svg-summary v)))
     (=
      [1 1 1]
      (->>
       v
       pj/plan
       :panels
       (mapv
        (fn*
         [p1__87878#]
         (-> p1__87878# :layers second :groups count)))))))
   v131_l748)))


(def
 v134_l772
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/lay-rule-v
   {:x-intercept 6.0, :color "gray", :stroke-dash :dashed})))


(deftest
 t135_l776
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (= 1 (:dashed-lines s))
      (contains? (:dash-patterns s) "6.00 4.00")
      (try
       (->
        (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width)
        (pj/lay-rule-h {:y-intercept :petal-width})
        pj/plan)
       false
       (catch
        Exception
        e
        (boolean
         (re-find
          #"requires a finite numeric or temporal :y-intercept"
          (ex-message e))))))))
   v134_l772)))


(def
 v137_l797
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-rule-h
   {:y-intercept 3.0, :size 8, :alpha 0.3, :color "#cc3311"})
  (pj/lay-point {:color :species})))


(deftest
 t138_l802
 (is
  ((fn
    [fr]
    (let
     [layers (-> fr pj/plan :panels first :layers)]
     (and
      (= [:rule-h :point] (mapv :mark layers))
      (= 8 (:stroke-width (:style (first layers))))
      (= 0.3 (:opacity (:style (first layers)))))))
   v137_l797)))


(def v140_l828 (c2d/find-palette #"budapest"))


(deftest
 t141_l830
 (is
  ((fn [v] (and (sequential? v) (some #{:grand-budapest-1} v)))
   v140_l828)))


(def v143_l834 (c2d/find-palette #"^:set"))


(deftest
 t144_l836
 (is ((fn [v] (and (sequential? v) (some #{:set1} v))) v143_l834)))


(def v146_l840 (c2d/find-gradient #"viridis"))


(deftest
 t147_l842
 (is
  ((fn [v] (and (sequential? v) (some #{:viridis/viridis} v)))
   v146_l840)))


(def v149_l847 (c2d/palette :grand-budapest-1))


(deftest
 t150_l849
 (is ((fn [v] (and (sequential? v) (pos? (count v)))) v149_l847)))


(def
 v152_l861
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:color-values :khroma/okabeito})))


(deftest
 t153_l865
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v152_l861)))


(def
 v155_l871
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:title "White Theme",
    :theme {:bg "#FFFFFF", :grid "#EEEEEE", :font-size 10}})))


(deftest
 t156_l876
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s))))
   v155_l871)))


(def
 v158_l884
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:legend-position :bottom})))


(deftest
 t159_l888
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (< (:width s) 700))))
   v158_l884)))


(def
 v161_l894
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:legend-position :top})))


(deftest
 t162_l898
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v161_l894)))


(def
 v164_l903
 (->
  {:x [1 2 3 1 2 3], :y [1 1 1 2 2 2], :z [10 20 30 40 50 60]}
  (pj/lay-tile :x :y {:fill :z})
  (pj/options {:legend-position :bottom})))


(deftest
 t165_l907
 (is
  ((fn
    [v]
    (let
     [layout (:layout (pj/plan v))]
     (and (pos? (:legend-h layout)) (zero? (:legend-w layout)))))
   v164_l903)))


(def
 v167_l919
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:legend-position :none})))


(deftest
 t168_l923
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      plan
      (pj/plan
       (->
        (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width {:color :species})
        (pj/options {:legend-position :none})))]
     (and
      (= 150 (:points s))
      (zero? (get-in plan [:layout :legend-w])))))
   v167_l919)))


(def
 v170_l936
 (->
  {:a [1 2 3 4],
   :b [1 2 3 4],
   :c ["p" "q" "r" "s"],
   :z [1 2 3 4],
   :w [0.1 0.5 0.7 1],
   :h ["u" "v" "w" "x"]}
  (pj/lay-point :a :b {:color :c, :size :z, :alpha :w, :shape :h})
  (pj/options {:height 300})))


(deftest
 t171_l941
 (is
  ((fn
    [v]
    (let
     [columns
      (fn
       [pose]
       (->>
        pose
        pj/plan
        :layout
        :legend-columns
        (mapv (fn* [p1__87879#] (mapv :kind (:legends p1__87879#))))))]
     (and
      (= [[:color :size] [:alpha :shape]] (columns v))
      (= 1 (count (columns (pj/options v {:height 400})))))))
   v170_l936)))


(def
 v173_l960
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options {:legend-font-size 14})))


(deftest
 t174_l964
 (is
  ((fn
    [v]
    (let
     [legend-w (fn [pose] (get-in (pj/plan pose) [:layout :legend-w]))]
     (and
      (= 150 (:points (pj/svg-summary v)))
      (>
       (legend-w v)
       (legend-w (pj/options v {:legend-font-size 10}))))))
   v173_l960)))


(def v176_l975 (:legend-font-size (pj/config)))


(deftest t177_l977 (is ((fn [n] (= 10 n)) v176_l975)))
