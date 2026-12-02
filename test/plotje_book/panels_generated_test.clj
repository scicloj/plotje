(ns
 plotje-book.panels-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v2_l37
 (def
  measurements
  {:height [1 2 3 4],
   :weight [1 2 3 4],
   :depth [1.6 2.3 3.4 4.7],
   :species ["a" "a" "b" "b"]}))


(def v4_l48 (-> measurements (pj/lay-point :height :weight)))


(deftest
 t5_l51
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v4_l48)))


(def
 v7_l56
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-line :height :weight)))


(deftest
 t8_l60
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v7_l56)))


(def
 v10_l67
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-point :depth :weight)))


(deftest
 t11_l71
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
   v10_l67)))


(def
 v13_l102
 (-> measurements (pj/lay-point :height :weight) pj/lay-smooth))


(deftest
 t14_l106
 (is
  ((fn
    [v]
    (=
     [:height :weight]
     (-> v pj/draft :layers second ((juxt :x :y)))))
   v13_l102)))


(def
 v16_l118
 (-> measurements pj/lay-smooth (pj/lay-point :height :weight)))


(deftest
 t17_l122
 (is
  ((fn
    [v]
    (=
     [[:height :weight] [:height :weight]]
     (->> v pj/draft :layers (mapv (juxt :x :y)))))
   v16_l118)))


(def
 v19_l132
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-line {:y :depth})))


(deftest
 t20_l136
 (is
  ((fn
    [v]
    (and
     (= [:height :depth] (-> v pj/draft :layers second ((juxt :x :y))))
     (some #{"weight, depth"} (-> v pj/svg-summary :texts))))
   v19_l132)))


(def
 v22_l151
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-rug {:x :depth})))


(deftest
 t23_l155
 (is
  ((fn
    [v]
    (let
     [rug (-> v pj/draft :layers second)]
     (and (= :depth (:x rug)) (nil? (:y rug)))))
   v22_l151)))


(def
 v25_l168
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-point :depth :weight)
  (pj/facet {:x [:height :depth]})))


(deftest
 t26_l173
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v25_l168)))


(def
 v28_l182
 (->
  measurements
  (pj/lay-line :height :weight)
  (pj/facet {:y [:weight :depth]})))


(deftest
 t29_l186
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
   v28_l182)))


(def
 v31_l198
 (->
  measurements
  (pj/pose {:y :weight})
  pj/lay-point
  (pj/facet {:x [:height :depth]})))


(deftest
 t32_l203
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 1 (count (filter #{"weight"} (:texts s)))))))
   v31_l198)))


(def
 v34_l218
 (->
  measurements
  (pj/facet
   {:col {:x [:height :weight :depth]},
    :row {:y [:height :weight :depth]}})
  pj/lay-point))


(deftest
 t35_l223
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
         [p1__104005#]
         (-> p1__104005# :plan :panels first :layers first :mark)))))))
   v34_l218)))


(def
 v37_l242
 (-> measurements (pj/matrix [:height :weight :depth]) pj/lay-point))


(deftest
 t38_l246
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
   v37_l242)))


(def
 v40_l256
 (-> measurements (pj/lay-point :height :weight) (pj/facet :species)))


(deftest
 t41_l260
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
   v40_l256)))


(def
 v43_l282
 (pj/arrange
  [(pj/lay-point measurements :height :weight)
   (pj/lay-point measurements :depth :weight)]))


(deftest
 t44_l285
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 2 (count (filter #{"weight"} (:texts s)))))))
   v43_l282)))


(def
 v46_l295
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point))


(deftest
 t47_l299
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 1 (count (filter #{"weight"} (:texts s)))))))
   v46_l295)))


(def
 v49_l316
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/lay-line :depth :weight)))


(deftest
 t50_l321
 (is
  ((fn
    [v]
    (and
     (= [:point :line] (mapv :layer-type (:layers v)))
     (=
      [[:point] [:point :line]]
      (mapv
       (fn*
        [p1__104006#]
        (mapv :mark (-> p1__104006# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      {:panels 2, :points 8, :lines 1}
      (select-keys (pj/svg-summary v) [:panels :points :lines]))
     (= "" (with-out-str (pj/plan v)))))
   v49_l316)))


(def
 v52_l347
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/lay-histogram :height)))


(deftest
 t53_l352
 (is
  ((fn
    [v]
    (and
     (=
      [[:point :bar] [:point :bar]]
      (mapv
       (fn*
        [p1__104007#]
        (mapv :mark (-> p1__104007# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      2
      (count
       (re-seq
        #"Note: the layers of this pose share one panel"
        (with-out-str (pj/plan v)))))))
   v52_l347)))


(def
 v55_l368
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/arrange [:height])))


(deftest
 t56_l373
 (is
  ((fn
    [v]
    (and
     (=
      [[:point] [:point] [:bar]]
      (mapv
       (fn*
        [p1__104008#]
        (mapv :mark (-> p1__104008# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      {:panels 3, :points 8, :polygons 3}
      (select-keys (pj/svg-summary v) [:panels :points :polygons]))))
   v55_l368)))


(def
 v58_l391
 (pj/arrange
  measurements
  [(->
    (pj/lay-point nil :height :weight)
    (pj/lay-smooth {:stat :linear-model}))
   {:x :depth, :y :weight}]))


(deftest
 t59_l395
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 8, :lines 1}
     (select-keys (pj/svg-summary v) [:panels :points :lines])))
   v58_l391)))


(def
 v61_l402
 (->
  (pj/arrange
   measurements
   [(pj/lay-point nil :height :weight) {:x :depth, :y :weight}])
  pj/lay-line))


(deftest
 t62_l406
 (is
  ((fn
    [v]
    (=
     [[:line :point] [:line]]
     (mapv
      (fn*
       [p1__104009#]
       (mapv :mark (-> p1__104009# :plan :panels first :layers)))
      (-> v pj/plan :sub-plots))))
   v61_l402)))


(def
 v64_l430
 (->
  measurements
  (pj/pose {:x :height, :y :weight})
  (pj/arrange [{:where {:species "a"}} {:where {:species "b"}}])
  pj/lay-point))


(deftest
 t65_l436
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
   v64_l430)))


(def
 v67_l446
 (->
  measurements
  (pj/pose {:x :height, :y :weight})
  (pj/arrange [{:where {:species "a"}} {:where {:species "b"}}])
  pj/lay-point
  (pj/lay-line :height :weight)))


(deftest
 t68_l453
 (is
  ((fn
    [v]
    (=
     {:panels 2, :lines 2}
     (select-keys (pj/svg-summary v) [:panels :lines])))
   v67_l446)))


(def
 v70_l468
 (->
  measurements
  (pj/pose {:x :height})
  pj/lay-point
  (pj/facet {:col :species, :row {:y [:weight :depth]}})))


(deftest
 t71_l473
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v70_l468)))


(def
 v73_l478
 (->
  measurements
  (pj/pose {:x :height})
  pj/lay-point
  (pj/facet {:y [:weight :depth]})
  (pj/facet :species)))


(deftest
 t74_l484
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
   v73_l478)))


(def
 v76_l498
 (->
  (pj/arrange
   [(pj/pose measurements :height :weight)
    (pj/pose measurements :depth :weight)])
  (pj/lay-point)
  (pj/facet :species)))


(deftest
 t77_l503
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v76_l498)))
