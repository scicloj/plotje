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
   :species ["a" "a" "b" "b"]}))


(def v4_l49 (-> measurements (pj/lay-point :height :weight)))


(deftest
 t5_l52
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v4_l49)))


(def
 v7_l57
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-line :height :weight)))


(deftest
 t8_l61
 (is ((fn [v] (= 1 (:panels (pj/svg-summary v)))) v7_l57)))


(def
 v10_l68
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-point :depth :weight)))


(deftest
 t11_l72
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
   v10_l68)))


(def
 v13_l103
 (-> measurements (pj/lay-point :height :weight) pj/lay-smooth))


(deftest
 t14_l107
 (is
  ((fn
    [v]
    (=
     [:height :weight]
     (-> v pj/draft :layers second ((juxt :x :y)))))
   v13_l103)))


(def
 v16_l119
 (-> measurements pj/lay-smooth (pj/lay-point :height :weight)))


(deftest
 t17_l123
 (is
  ((fn
    [v]
    (=
     [[:height :weight] [:height :weight]]
     (->> v pj/draft :layers (mapv (juxt :x :y)))))
   v16_l119)))


(def
 v19_l133
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-line {:y :depth})))


(deftest
 t20_l137
 (is
  ((fn
    [v]
    (and
     (= [:height :depth] (-> v pj/draft :layers second ((juxt :x :y))))
     (some #{"weight, depth"} (-> v pj/svg-summary :texts))))
   v19_l133)))


(def
 v22_l152
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-rug {:x :depth})))


(deftest
 t23_l156
 (is
  ((fn
    [v]
    (let
     [rug (-> v pj/draft :layers second)]
     (and (= :depth (:x rug)) (nil? (:y rug)))))
   v22_l152)))


(def
 v25_l169
 (->
  measurements
  (pj/lay-point :height :weight)
  (pj/lay-point :depth :weight)
  (pj/facet {:x [:height :depth]})))


(deftest
 t26_l174
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v25_l169)))


(def
 v28_l183
 (->
  measurements
  (pj/lay-line :height :weight)
  (pj/facet {:y [:weight :depth]})))


(deftest
 t29_l187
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
   v28_l183)))


(def
 v31_l199
 (->
  measurements
  (pj/pose {:y :weight})
  pj/lay-point
  (pj/facet {:x [:height :depth]})))


(deftest
 t32_l204
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 1 (count (filter #{"weight"} (:texts s)))))))
   v31_l199)))


(def
 v34_l219
 (->
  measurements
  (pj/facet
   {:col {:x [:height :weight :depth]},
    :row {:y [:height :weight :depth]}})
  pj/lay-point))


(deftest
 t35_l224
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
         [p1__83031#]
         (-> p1__83031# :plan :panels first :layers first :mark)))))))
   v34_l219)))


(def
 v37_l243
 (-> measurements (pj/matrix [:height :weight :depth]) pj/lay-point))


(deftest
 t38_l247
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
   v37_l243)))


(def
 v40_l257
 (-> measurements (pj/lay-point :height :weight) (pj/facet :species)))


(deftest
 t41_l261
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
   v40_l257)))


(def
 v43_l283
 (pj/arrange
  [(pj/lay-point measurements :height :weight)
   (pj/lay-point measurements :depth :weight)]))


(deftest
 t44_l286
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 2 (count (filter #{"weight"} (:texts s)))))))
   v43_l283)))


(def
 v46_l296
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point))


(deftest
 t47_l300
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 2 (:panels s))
      (= 1 (count (filter #{"weight"} (:texts s)))))))
   v46_l296)))


(def
 v49_l317
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/lay-line :depth :weight)))


(deftest
 t50_l322
 (is
  ((fn
    [v]
    (and
     (= [:point :line] (mapv :layer-type (:layers v)))
     (=
      [[:point] [:point :line]]
      (mapv
       (fn*
        [p1__83032#]
        (mapv :mark (-> p1__83032# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      {:panels 2, :points 8, :lines 1}
      (select-keys (pj/svg-summary v) [:panels :points :lines]))
     (= "" (with-out-str (pj/plan v)))))
   v49_l317)))


(def
 v52_l348
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/lay-histogram :height)))


(deftest
 t53_l353
 (is
  ((fn
    [v]
    (and
     (=
      [[:point :bar] [:point :bar]]
      (mapv
       (fn*
        [p1__83033#]
        (mapv :mark (-> p1__83033# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      2
      (count
       (re-seq
        #"Note: the layers of this pose share one panel"
        (with-out-str (pj/plan v)))))))
   v52_l348)))


(def
 v55_l369
 (->
  (pj/arrange
   measurements
   [{:x :height, :y :weight} {:x :depth, :y :weight}])
  pj/lay-point
  (pj/arrange [:height])))


(deftest
 t56_l374
 (is
  ((fn
    [v]
    (and
     (=
      [[:point] [:point] [:bar]]
      (mapv
       (fn*
        [p1__83034#]
        (mapv :mark (-> p1__83034# :plan :panels first :layers)))
       (-> v pj/plan :sub-plots)))
     (=
      {:panels 3, :points 8, :polygons 3}
      (select-keys (pj/svg-summary v) [:panels :points :polygons]))))
   v55_l369)))


(def
 v58_l392
 (pj/arrange
  measurements
  [(->
    (pj/lay-point nil :height :weight)
    (pj/lay-smooth {:stat :linear-model}))
   {:x :depth, :y :weight}]))


(deftest
 t59_l396
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 8, :lines 1}
     (select-keys (pj/svg-summary v) [:panels :points :lines])))
   v58_l392)))


(def
 v61_l403
 (->
  (pj/arrange
   measurements
   [(pj/lay-point nil :height :weight) {:x :depth, :y :weight}])
  pj/lay-line))


(deftest
 t62_l407
 (is
  ((fn
    [v]
    (=
     [[:line :point] [:line]]
     (mapv
      (fn*
       [p1__83035#]
       (mapv :mark (-> p1__83035# :plan :panels first :layers)))
      (-> v pj/plan :sub-plots))))
   v61_l403)))


(def
 v64_l431
 (->
  measurements
  (pj/pose {:x :height, :y :weight})
  (pj/arrange [{:where {:species "a"}} {:where {:species "b"}}])
  pj/lay-point))


(deftest
 t65_l437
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
   v64_l431)))


(def
 v67_l446
 (->
  {"species" ["a" "a" "b" "b"], "height" [1 2 3 4], "weight" [1 3 2 4]}
  (pj/pose "height" "weight")
  (pj/arrange [{:where {"species" "a"}} {:where {"species" "b"}}])
  pj/lay-point))


(deftest
 t68_l452
 (is ((fn [v] (= 4 (:points (pj/svg-summary v)))) v67_l446)))


(def
 v70_l459
 (->
  measurements
  (pj/pose {:x :height, :y :weight})
  (pj/arrange [{:where {:species "a"}} {:where {:species "b"}}])
  pj/lay-point
  (pj/lay-line :height :weight)))


(deftest
 t71_l466
 (is
  ((fn
    [v]
    (=
     {:panels 2, :lines 2}
     (select-keys (pj/svg-summary v) [:panels :lines])))
   v70_l459)))


(def
 v73_l481
 (->
  measurements
  (pj/pose {:x :height})
  pj/lay-point
  (pj/facet {:col :species, :row {:y [:weight :depth]}})))


(deftest
 t74_l486
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v73_l481)))


(def
 v76_l491
 (->
  measurements
  (pj/pose {:x :height})
  pj/lay-point
  (pj/facet {:y [:weight :depth]})
  (pj/facet :species)))


(deftest
 t77_l497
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
   v76_l491)))


(def
 v79_l511
 (->
  (pj/arrange
   [(pj/pose measurements :height :weight)
    (pj/pose measurements :depth :weight)])
  (pj/lay-point)
  (pj/facet :species)))


(deftest
 t80_l516
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v79_l511)))
