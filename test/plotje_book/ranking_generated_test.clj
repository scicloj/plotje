(ns
 plotje-book.ranking-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [tablecloth.api :as tc]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v2_l16
 (def
  sales
  {:product [:widget :gadget :gizmo :doohickey],
   :revenue [120 340 210 95]}))


(def v4_l28 (-> (rdatasets/datasets-iris) (pj/lay-bar :species)))


(deftest
 t5_l31
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v4_l28)))


(def
 v7_l40
 (-> (rdatasets/reshape2-tips) (pj/lay-bar :day {:color :smoker})))


(deftest
 t8_l43
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v7_l40)))


(def
 v10_l52
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:position :stack, :color :smoker})))


(deftest
 t11_l55
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v10_l52)))


(def
 v13_l64
 (->
  (rdatasets/palmerpenguins-penguins)
  (pj/lay-bar :island {:position :fill, :color :species})))


(deftest
 t14_l67
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      panel
      (->
       (rdatasets/palmerpenguins-penguins)
       (pj/lay-bar :island {:position :fill, :color :species})
       pj/plan
       :panels
       first)
      [y0 y1]
      (:y-domain panel)]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (== 0.0 y0)
      (== 1.0 y1))))
   v13_l64)))


(def v16_l89 (-> (rdatasets/datasets-iris) (pj/lay-bar {:y :species})))


(deftest
 t17_l92
 (is
  ((fn
    [v]
    (let
     [panel (-> v pj/plan :panels first)]
     (and
      (= 3 (:polygons (pj/svg-summary v)))
      (= ["setosa" "versicolor" "virginica"] (:y-domain panel))
      (zero? (first (:x-domain panel))))))
   v16_l89)))


(def
 v19_l106
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t20_l110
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
        (pj/lay-bar :species)
        (pj/coord :flip)))
      panel
      (first (:panels plan))
      iris-order
      (vec (distinct ((rdatasets/datasets-iris) :species)))]
     (and
      (= 1 (:panels s))
      (pos? (:polygons s))
      (= iris-order (:values (:y-ticks panel)))
      (=
       s
       (pj/svg-summary
        (-> (rdatasets/datasets-iris) (pj/lay-bar {:y :species})))))))
   v19_l106)))


(def
 v22_l138
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:color :time})
  (pj/coord :flip)))


(deftest
 t23_l142
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v22_l138)))


(def v25_l160 (-> sales (pj/lay-bar :product :revenue)))


(deftest
 t26_l163
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 4 (:polygons s)))))
   v25_l160)))


(def v28_l171 (-> sales (pj/lay-bar :revenue :product)))


(deftest
 t29_l174
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 4 (:polygons s)))))
   v28_l171)))


(def
 v31_l187
 (def sales-ranked (-> sales tc/dataset (tc/order-by :revenue :asc))))


(def v32_l192 (-> sales-ranked (pj/lay-bar :revenue :product)))


(deftest
 t33_l195
 (is
  ((fn
    [v]
    (let
     [panel
      (-> v pj/frames :panels first)
      bands
      (-> v pj/plan :panels first :y-domain vec)
      height-of
      (fn [c] (second (pj/to-drawing panel 100 c)))]
     (and
      (= ["doohickey" "widget" "gizmo" "gadget"] bands)
      (= 4 (:polygons (pj/svg-summary v)))
      (apply > (mapv height-of bands))
      (= "gadget" (last bands))
      (= 340 (apply max (:revenue sales)))
      (=
       bands
       (->
        sales-ranked
        (pj/lay-bar :product :revenue)
        (pj/coord :flip)
        pj/plan
        :panels
        first
        :y-domain
        vec)))))
   v32_l192)))


(def
 v35_l229
 (->
  sales
  (pj/lay-bar :revenue :product)
  (pj/scale :y {:domain [:doohickey :widget :gizmo :gadget]})))


(def
 v37_l237
 (->
  sales
  (pj/lay-bar :product :revenue)
  (pj/scale :x {:domain [:doohickey :widget :gizmo :gadget]})
  (pj/coord :flip)))


(deftest
 t38_l242
 (is
  ((fn
    [v]
    (let
     [bands (fn [pose] (-> pose pj/plan :panels first :y-domain vec))]
     (and
      (= ["doohickey" "widget" "gizmo" "gadget"] (bands v))
      (=
       (bands v)
       (bands
        (->
         sales
         (pj/lay-bar :revenue :product)
         (pj/scale :y {:domain [:doohickey :widget :gizmo :gadget]}))))
      (=
       (bands v)
       (bands (pj/lay-bar sales-ranked :revenue :product))))))
   v37_l237)))


(def
 v40_l265
 (->
  {:department
   ["Office Supplies"
    "Electronics"
    "Home Goods"
    "Sporting Gear"
    "Garden Tools"
    "Toys"],
   :revenue [120 340 210 95 160 80]}
  (pj/lay-bar :department :revenue)
  (pj/options {:x-tick-angle -45})))


(deftest
 t41_l271
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 6 (:polygons s))
      (.contains (pr-str (pj/plot v)) "rotate(-45"))))
   v40_l265)))


(def v43_l283 (-> sales (pj/lay-lollipop :product :revenue)))


(deftest
 t44_l286
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 4 (:lines s)))))
   v43_l283)))


(def
 v46_l294
 (-> sales (pj/lay-lollipop :product :revenue) (pj/coord :flip)))


(deftest
 t47_l298
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:points s)) (= 4 (:lines s)))))
   v46_l294)))


(def
 v49_l307
 (->
  {:product ["A" "B" "C" "D" "E" "F"],
   :revenue [120 95 150 80 200 110],
   :region ["North" "South" "North" "South" "North" "South"]}
  (pj/lay-lollipop :product :revenue {:color :region})))


(deftest
 t50_l312
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) fills (disj (:colors s) "none")]
     (and (= 6 (:points s)) (= 2 (count fills)))))
   v49_l307)))


(def v52_l325 (-> sales (pj/lay-segment :product :revenue {:y-end 0})))


(deftest
 t53_l328
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 4 (:lines s)) (zero? (:points s)))))
   v52_l325)))


(def
 v55_l337
 (->
  {:index (range 1 41),
   :residual
   (map
    (fn*
     [p1__107314#]
     (* (Math/sin p1__107314#) (Math/exp (- (/ p1__107314# 30.0)))))
    (range 1 41))}
  (pj/lay-segment :index :residual {:y-end 0})
  (pj/lay-rule-h {:y-intercept 0})))


(deftest
 t56_l342
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 41 (:lines s)))))
   v55_l337)))


(def
 v58_l356
 (->
  {:team ["Ops" "Sales" "Support" "Research"],
   :before [62 48 71 55],
   :after [74 66 69 81]}
  (pj/lay-segment :before :team {:x-end :after})
  (pj/lay-point :before :team)
  (pj/lay-point :after :team)))


(deftest
 t59_l363
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) p (pj/plan v)]
     (and
      (= 1 (:panels s))
      (= 4 (:lines s))
      (= 8 (:points s))
      (= ["before" "after"] (mapv :label (:entries (:legend p)))))))
   v58_l356)))


(def
 v61_l376
 (->
  {:team ["Ops" "Sales" "Support" "Research"],
   :before [62 48 71 55],
   :after [74 66 69 81]}
  (pj/lay-segment :before :team {:x-end :after, :color "grey"})
  (pj/lay-point :before :team)
  (pj/lay-point :after :team)))


(deftest
 t62_l383
 (is
  ((fn
    [v]
    (let
     [segment-color
      (fn
       [fr]
       (->
        fr
        pj/plan
        :panels
        first
        :layers
        first
        :groups
        first
        :color))
      before-color
      (fn [fr] (-> fr pj/plan :legend :entries first :color))
      default-pose
      (->
       {:team ["Ops" "Sales" "Support" "Research"],
        :before [62 48 71 55],
        :after [74 66 69 81]}
       (pj/lay-segment :before :team {:x-end :after})
       (pj/lay-point :before :team)
       (pj/lay-point :after :team))]
     (and
      (= 4 (:lines (pj/svg-summary v)))
      (= (before-color default-pose) (segment-color default-pose))
      (not= (before-color v) (segment-color v))
      (=
       ["before" "after"]
       (mapv :label (:entries (:legend (pj/plan v))))))))
   v61_l376)))
