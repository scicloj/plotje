(ns
 plotje-book.panels-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v2_l38
 (def
  measurements
  {:height [1 2 3 4],
   :weight [1 2 3 4],
   :depth [1.6 2.3 3.4 4.7],
   :length [2.5 3.1 4.4 5.2],
   :species ["a" "a" "b" "b"]}))


(def v4_l50 (-> measurements (pj/lay-point :height :weight)))


(deftest
 t5_l53
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v4_l50)))


(def
 v7_l58
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-line :height :weight)))


(deftest
 t8_l62
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v7_l58)))


(def
 v10_l69
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-point :depth :weight)))


(deftest
 t11_l73
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      plan
      (pj/plan v)
      [lo hi]
      (-> plan :panels first :x-domain)]
     (and
      (= 1 (:panels s))
      (= "height, depth" (:x-label plan))
      (< lo 1)
      (> hi 4.7)
      (=
       ["height" "depth"]
       (->> plan :legend :entries (mapv :label))))))
   v10_l69)))


(def
 v13_l104
 (-> measurements (pj/lay-point :height :weight) pj/lay-smooth))


(deftest
 t14_l108
 (is
  ((fn
    [v]
    (=
     [:height :weight]
     (-> v pj/draft :layers second ((juxt :x :y)))))
   v13_l104)))


(def
 v16_l120
 (-> measurements pj/lay-smooth (pj/lay-point :height :weight)))


(deftest
 t17_l124
 (is
  ((fn
    [v]
    (=
     [[:height :weight] [:height :weight]]
     (->> v pj/draft :layers (mapv (juxt :x :y)))))
   v16_l120)))


(def
 v19_l134
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-line {:y :depth})))


(deftest
 t20_l138
 (is
  ((fn
    [v]
    (and
     (= [:height :depth] (-> v pj/draft :layers second ((juxt :x :y))))
     (some #{"weight, depth"} (-> v pj/svg-summary :texts))))
   v19_l134)))


(def
 v22_l153
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-rug {:x :depth})))


(deftest
 t23_l157
 (is
  ((fn
    [v]
    (let
     [rug (-> v pj/draft :layers second)]
     (and (= :depth (:x rug)) (nil? (:y rug)))))
   v22_l153)))


(def
 v25_l170
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-point :depth :weight)
  (pj/facet {:x [:height :depth]})))


(deftest
 t26_l175
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v25_l170)))


(def
 v28_l184
 (->
  measurements
  (pj/lay-line :height :weight)
  (pj/facet {:y [:weight :depth]})))


(deftest
 t29_l188
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (=
       {:panels 2, :points 4, :lines 1}
       (select-keys s [:panels :points :lines]))
      (=
       ["weight" "depth" "height"]
       (filterv #{"height" "depth" "weight"} (:texts s))))))
   v28_l184)))


(def
 v31_l200
 (->
  measurements
  (pj/pose {:y :weight})
  pj/lay-point
  (pj/facet {:x [:height :depth]})))


(deftest
 t32_l205
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 1 (count (filter #{"weight"} (:texts s)))))))
   v31_l200)))


(def
 v34_l214
 (->
  measurements
  (pj/lay-line {:y :weight})
  (pj/lay-line {:y :length})
  (pj/facet {:x [:height :depth]})))


(deftest
 t35_l219
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 4 (:lines s))
      (= 1 (count (filter #{"weight, length"} (:texts s))))
      (= ["weight" "length"] (filterv #{"length" "weight"} (:texts s)))
      (=
       s
       (->
        measurements
        (pj/pose {:y [:weight :length]})
        pj/lay-line
        (pj/facet {:x [:height :depth]})
        pj/svg-summary)))))
   v34_l214)))


(def
 v37_l249
 (->
  measurements
  (pj/facet
   {:col {:x [:height :weight :depth]},
    :row {:y [:height :weight :depth]}})
  pj/lay-point))


(deftest
 t38_l254
 (is
  ((fn
    [v]
    (and
     (=
      {:col {:x [:height :weight :depth]},
       :row {:y [:height :weight :depth]}}
      (:facet v))
     (= 9 (:panels (pj/svg-summary v)))
     (=
      [:bar :point :point :point :bar :point :point :point :bar]
      (->>
       v
       pj/plan
       :sub-plots
       (mapv
        (fn*
         [p1__11193#]
         (-> p1__11193# :plan :panels first :layers first :mark)))))))
   v37_l249)))


(def
 v40_l273
 (-> measurements (pj/matrix [:height :weight :depth]) pj/lay-point))


(deftest
 t41_l277
 (is
  ((fn
    [v]
    (=
     v
     (->
      measurements
      (pj/facet
       {:col {:x [:height :weight :depth]},
        :row {:y [:height :weight :depth]}})
      pj/lay-point)))
   v40_l273)))


(def
 v43_l287
 (-> measurements (pj/lay-point :height :weight) (pj/facet :species)))


(deftest
 t44_l291
 (is
  ((fn
    [v]
    (let
     [panels (:panels (pj/plan v)) [lo hi] (-> panels first :x-domain)]
     (and
      (= 2 (:panels (pj/svg-summary v)))
      (apply = (map :x-domain panels))
      (apply = (map :y-domain panels))
      (< lo 1)
      (> hi 4))))
   v43_l287)))


(def
 v46_l313
 (pj/arrange
  [(pj/lay-point measurements :height :weight)
   (pj/lay-point measurements :depth :weight)]))


(deftest
 t47_l316
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 2 (count (filter #{"weight"} (:texts s)))))))
   v46_l313)))


(def
 v49_l326
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point))


(deftest
 t50_l330
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 1 (count (filter #{"weight"} (:texts s)))))))
   v49_l326)))


(def
 v52_l347
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/lay-line :depth :weight)))


(deftest
 t53_l352
 (is
  ((fn
    [v]
    (and
     (= [:point :line] (mapv :layer-type (:layers v)))
     (=
      [[:point] [:point :line]]
      (mapv
       (fn*
        [p1__11194#]
        (mapv :mark (-> p1__11194# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      {:panels 2, :points 8, :lines 1}
      (select-keys (pj/svg-summary v) [:panels :points :lines]))
     (= "" (with-out-str (pj/plan v)))))
   v52_l347)))


(def
 v55_l378
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/lay-histogram :height)))


(deftest
 t56_l383
 (is
  ((fn
    [v]
    (and
     (=
      [[:point :bar] [:point :bar]]
      (mapv
       (fn*
        [p1__11195#]
        (mapv :mark (-> p1__11195# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      2
      (count
       (re-seq
        #"Note: the layers of this pose share one panel"
        (with-out-str (pj/plan v)))))))
   v55_l378)))


(def
 v58_l399
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/arrange [:height])))


(deftest
 t59_l404
 (is
  ((fn
    [v]
    (and
     (=
      [[:point] [:point] [:bar]]
      (mapv
       (fn*
        [p1__11196#]
        (mapv :mark (-> p1__11196# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      {:panels 3, :points 8, :polygons 3}
      (select-keys (pj/svg-summary v) [:panels :points :polygons]))))
   v58_l399)))


(def
 v61_l422
 (pj/arrange
  measurements
  [(->
    (pj/lay-point nil :height :weight)
    (pj/lay-smooth {:stat :linear-model}))
   {:x :depth, :y :weight}]))


(deftest
 t62_l426
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 8, :lines 1}
     (select-keys (pj/svg-summary v) [:panels :points :lines])))
   v61_l422)))


(def
 v64_l433
 (->
  (pj/arrange
   measurements
   [(pj/lay-point nil :height :weight) {:x :depth, :y :weight}])
  pj/lay-line))


(deftest
 t65_l437
 (is
  ((fn
    [v]
    (=
     [[:line :point] [:line]]
     (mapv
      (fn*
       [p1__11197#]
       (mapv :mark (-> p1__11197# :plan :panels first :layers)))
      (-> v pj/plan :sub-plots))))
   v64_l433)))


(def
 v67_l461
 (->
  measurements
  (pj/pose {:x :height, :y :weight})
  (pj/arrange [{:where {:species "a"}} {:where {:species "b"}}])
  pj/lay-point))


(deftest
 t68_l467
 (is
  ((fn
    [v]
    (=
     (pj/svg-summary v)
     (pj/svg-summary
      (->
       measurements
       (pj/pose {:x :height, :y :weight})
       pj/lay-point
       (pj/facet :species)))))
   v67_l461)))


(def
 v70_l476
 (->
  {"species" ["a" "a" "b" "b"], "height" [1 2 3 4], "weight" [1 3 2 4]}
  (pj/pose "height" "weight")
  (pj/arrange [{:where {"species" "a"}} {:where {"species" "b"}}])
  pj/lay-point))


(deftest
 t71_l482
 (is ((fn [v] (= 4 (:points (pj/svg-summary v)))) v70_l476)))


(def
 v73_l489
 (->
  measurements
  (pj/pose {:x :height, :y :weight})
  (pj/arrange [{:where {:species "a"}} {:where {:species "b"}}])
  pj/lay-point
  (pj/lay-line :height :weight)))


(deftest
 t74_l496
 (is
  ((fn
    [v]
    (=
     {:panels 2, :lines 2}
     (select-keys (pj/svg-summary v) [:panels :lines])))
   v73_l489)))


(def
 v76_l511
 (->
  measurements
  (pj/pose {:x :height})
  pj/lay-point
  (pj/facet {:col :species, :row {:y [:weight :depth]}})))


(deftest
 t77_l516
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v76_l511)))


(def
 v79_l521
 (->
  measurements
  (pj/pose {:x :height})
  pj/lay-point
  (pj/facet {:y [:weight :depth]})
  (pj/facet :species)))


(deftest
 t80_l527
 (is
  ((fn
    [v]
    (let
     [base (-> measurements (pj/pose {:x :height}) pj/lay-point)]
     (and
      (= v (pj/facet base {:col :species, :row {:y [:weight :depth]}}))
      (=
       v
       (->
        base
        (pj/facet :species)
        (pj/facet {:y [:weight :depth]}))))))
   v79_l521)))


(def
 v82_l541
 (->
  (pj/arrange
   [(pj/pose measurements :height :weight)
    (pj/pose measurements :depth :weight)])
  (pj/lay-point)
  (pj/facet :species)))


(deftest
 t83_l546
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v82_l541)))
