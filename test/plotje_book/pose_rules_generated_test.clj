(ns
 plotje-book.pose-rules-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [tablecloth.api :as tc]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def v3_l28 (def iris (rdatasets/datasets-iris)))


(def
 v5_l34
 (defn
  strip-data
  [pose]
  (cond->
   (dissoc pose :data)
   (:layers pose)
   (update
    :layers
    (partial mapv (fn* [p1__117210#] (dissoc p1__117210# :data))))
   (:poses pose)
   (update :poses (partial mapv strip-data)))))


(def
 v6_l39
 (defn
  pose-summary
  "Print pose structure without :data (for readability)."
  [pose]
  (kind/pprint (strip-data pose))))


(def
 v8_l47
 (defn
  cells
  [pose]
  (filterv
   (fn* [p1__117211#] (not (contains? p1__117211# :poses)))
   (rest (tree-seq :poses :poses pose)))))


(def v10_l92 (-> iris (pj/pose :sepal-length :sepal-width)))


(deftest
 t11_l95
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v10_l92)))


(def
 v12_l97
 (-> iris (pj/pose :sepal-length :sepal-width) pose-summary))


(deftest
 t13_l101
 (is
  ((fn
    [pose]
    (and
     (= {:x :sepal-length, :y :sepal-width} (:mapping pose))
     (= [] (:layers pose))
     (not (contains? pose :poses))))
   v12_l97)))


(def v15_l113 (-> iris (pj/pose {:color :species}) pose-summary))


(deftest
 t16_l117
 (is
  ((fn
    [pose]
    (and
     (= {:color :species} (:mapping pose))
     (not (contains? pose :poses))))
   v15_l113)))


(def v18_l128 (-> iris pj/pose (pj/pose :sepal-length :sepal-width)))


(deftest
 t19_l132
 (is
  ((fn
    [pose]
    (and
     (= {:x :sepal-length, :y :sepal-width} (:mapping pose))
     (not (contains? pose :poses))))
   v18_l128)))


(def
 v21_l141
 (->
  iris
  (pj/pose {:color :species})
  (pj/pose :sepal-length :sepal-width)))


(deftest
 t22_l145
 (is
  ((fn
    [pose]
    (and
     (=
      {:x :sepal-length, :y :sepal-width, :color :species}
      (:mapping pose))
     (=
      {:x :petal-length, :y :sepal-width}
      (->
       iris
       (pj/pose :sepal-length :sepal-width)
       (pj/pose {:x :petal-length})
       :mapping))))
   v21_l141)))


(def
 v24_l159
 (=
  (->
   iris
   pj/pose
   (pj/pose {:color :species})
   (pj/pose :sepal-length :sepal-width))
  (pj/pose iris :sepal-length :sepal-width {:color :species})))


(deftest t25_l165 (is (true? v24_l159)))


(def
 v27_l175
 (defn
  trend-plot
  [data]
  (->
   data
   (pj/pose :sepal-length :sepal-width)
   pj/lay-point
   pj/lay-smooth)))


(def
 v28_l181
 (-> (trend-plot iris) (pj/pose :petal-length :petal-width)))


(def
 v29_l184
 (->
  (trend-plot iris)
  (pj/pose :petal-length :petal-width)
  pose-summary))


(deftest
 t30_l188
 (is
  ((fn
    [pose]
    (and
     (not (contains? pose :poses))
     (= {:x :petal-length, :y :petal-width} (:mapping pose))
     (= [{:layer-type :point} {:layer-type :smooth}] (:layers pose))))
   v29_l184)))


(def
 v32_l198
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/pose :petal-length :petal-width)))


(deftest
 t33_l202
 (is
  ((fn
    [pose]
    (let
     [printed (with-out-str (pj/plan pose))]
     (and
      (= {:x :petal-length, :y :petal-width} (:mapping pose))
      (=
       [{:x :sepal-length, :y :sepal-width}]
       (mapv :mapping (:layers pose)))
      (re-find
       #"a pose maps :x to :petal-length, and every layer drawn on it names its own :x"
       printed)
      (re-find #"a pose maps :y to :petal-width" printed))))
   v32_l198)))


(def
 v35_l213
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point))


(deftest
 t36_l217
 (is ((fn [v] (= 2 (:panels (pj/svg-summary v)))) v35_l213)))


(def
 v38_l223
 (=
  (trend-plot iris)
  (pj/pose (trend-plot iris) :sepal-length :sepal-width)))


(deftest t39_l226 (is (true? v38_l223)))


(def
 v41_l234
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/pose {:color :species})))


(def
 v42_l238
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/pose {:color :species})
  pose-summary))


(deftest
 t43_l243
 (is
  ((fn
    [pose]
    (and
     (not (contains? pose :poses))
     (=
      {:x :sepal-length, :y :sepal-width, :color :species}
      (:mapping pose))))
   v42_l238)))


(def
 v45_l252
 (=
  (->
   iris
   (pj/pose :sepal-length :sepal-width)
   (pj/pose {:color :species}))
  (pj/pose iris :sepal-length :sepal-width {:color :species})))


(deftest t46_l257 (is (true? v45_l252)))


(def
 v48_l265
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/pose {:color :species})))


(def
 v49_l270
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/pose {:color :species})
  pose-summary))


(deftest
 t50_l276
 (is
  ((fn
    [pose]
    (and
     (= [{:layer-type :point}] (:layers pose))
     (=
      {:x :sepal-length, :y :sepal-width, :color :species}
      (:mapping pose))))
   v49_l270)))


(def
 v52_l288
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/pose {:color :species})
  pj/lay-point))


(def
 v53_l293
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/pose {:color :species})
  pj/lay-point
  pose-summary))


(deftest
 t54_l299
 (is
  ((fn
    [pose]
    (and
     (= {:color :species} (:mapping pose))
     (=
      [{:x :sepal-length, :y :sepal-width}
       {:x :petal-length, :y :petal-width}]
      (mapv :mapping (cells pose)))))
   v53_l293)))


(def
 v56_l311
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/pose :sepal-length :petal-length)
  pj/lay-point))


(deftest
 t57_l316
 (is
  ((fn
    [pose]
    (= 2 (count (re-seq #"not drawn" (with-out-str (pj/plan pose))))))
   v56_l311)))


(def
 v59_l329
 (def leaf-pose (-> iris (pj/pose :sepal-length :sepal-width))))


(def v60_l331 leaf-pose)


(def v61_l333 (pose-summary leaf-pose))


(def v63_l337 (= leaf-pose (pj/pose leaf-pose) (pj/pose leaf-pose {})))


(deftest t64_l341 (is (true? v63_l337)))


(def
 v65_l343
 (=
  (pj/pose leaf-pose {:color :species})
  (pj/pose (pj/pose leaf-pose {:color :species}) {:color :species})))


(deftest t66_l346 (is (true? v65_l343)))


(def
 v68_l350
 (def
  composite-pose
  (->
   iris
   (pj/arrange
    [{:x :sepal-length, :y :sepal-width}
     {:x :petal-length, :y :petal-width}])
   pj/lay-point)))


(def v69_l355 composite-pose)


(def v70_l357 (pose-summary composite-pose))


(def
 v72_l361
 (=
  composite-pose
  (pj/pose composite-pose)
  (pj/pose composite-pose {})))


(deftest t73_l365 (is (true? v72_l361)))


(def
 v75_l382
 (pj/arrange
  [(-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point)
   (-> iris (pj/pose :petal-length :petal-width) pj/lay-point)]))


(deftest
 t76_l390
 (is
  ((fn
    [pose]
    (and
     (contains? pose :poses)
     (= :vertical (get-in pose [:layout :direction]))
     (= 1 (count (:poses pose)))
     (= 2 (count (:poses (first (:poses pose)))))
     (let
      [p (pj/lay-point nil :sepal-length :sepal-width)]
      (=
       (pj/svg-summary
        (pj/arrange iris [p {:x :petal-length, :y :petal-width}]))
       (pj/svg-summary
        (pj/arrange
         iris
         [(pj/pose nil p)
          (pj/pose nil {:x :petal-length, :y :petal-width})]))))))
   v75_l382)))


(def
 v78_l409
 (->
  (pj/arrange
   [(pj/arrange
     [(pj/pose iris :sepal-length :sepal-width)
      (pj/pose iris :petal-length :petal-width)])
    (pj/pose iris :sepal-length :petal-length)])
  pj/lay-point))


(deftest
 t79_l414
 (is
  ((fn
    [pose]
    (and
     (= 3 (:panels (pj/svg-summary pose)))
     (seq (:poses (first (:poses (first (:poses pose))))))))
   v78_l409)))


(def
 v81_l424
 (->
  iris
  (pj/arrange
   [[:sepal-length :sepal-width] [:petal-length :petal-width]])
  pj/lay-histogram))


(deftest
 t82_l428
 (is
  ((fn
    [pose]
    (and
     (= 4 (:panels (pj/svg-summary pose)))
     (=
      [2 2]
      (mapv
       (fn* [p1__117212#] (count (:poses p1__117212#)))
       (:poses pose)))
     (=
      [{:x :sepal-length} {:x :sepal-width}]
      (mapv :mapping (:poses (first (:poses pose)))))))
   v81_l424)))


(def
 v84_l443
 (pj/arrange
  [(pj/pose iris :sepal-length :sepal-width)
   (pj/pose iris :petal-length :sepal-width)]
  {:title "Arranged", :share-scales #{:y}}))


(deftest
 t85_l449
 (is
  ((fn
    [pose]
    (let
     [one-per-row
      (pj/arrange
       (vec (mapcat :poses (:poses pose)))
       {:cols 1, :x-label "X"})]
     (and
      (= "Arranged" (get-in pose [:opts :title]))
      (= #{:y} (get-in pose [:opts :share-scales]))
      (= "X" (get-in one-per-row [:opts :x-label]))
      (not (contains? (:opts one-per-row) :cols))
      (= 1 (get-in one-per-row [:layout :cols]))
      (= :auto (get-in pose [:layout :cols]))
      (=
       [1 1]
       (mapv
        (fn* [p1__117213#] (count (:poses p1__117213#)))
        (:poses one-per-row))))))
   v84_l443)))


(def
 v87_l471
 (->
  iris
  (pj/pose {:color :species})
  (pj/facet
   {:col {:x [:sepal-length :sepal-width]},
    :row {:y [:sepal-length :sepal-width]}})))


(deftest
 t88_l476
 (is
  ((fn
    [pose]
    (and
     (= {:color :species} (:mapping pose))
     (=
      {:col {:x [:sepal-length :sepal-width]},
       :row {:y [:sepal-length :sepal-width]}}
      (:facet pose))
     (nil? (:poses pose))
     (= 4 (:panels (pj/svg-summary pose)))))
   v87_l471)))


(def
 v90_l489
 (let
  [a
   (->
    iris
    (pj/pose {:color :species})
    (pj/facet
     {:col {:x [:sepal-length :sepal-width]},
      :row {:y [:sepal-length :sepal-width]}}))
   b
   (->
    iris
    (pj/facet
     {:col {:x [:sepal-length :sepal-width]},
      :row {:y [:sepal-length :sepal-width]}})
    (pj/pose {:color :species}))]
  (= a b)))


(deftest t91_l499 (is (true? v90_l489)))


(def
 v93_l527
 (-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point))


(deftest
 t94_l531
 (is
  ((fn
    [pose]
    (and
     (= 1 (count (:layers pose)))
     (= :point (:layer-type (first (:layers pose))))
     (empty? (or (:mapping (first (:layers pose))) {}))))
   v93_l527)))


(def
 v96_l540
 (->
  (pj/arrange
   [(pj/pose iris :sepal-length :sepal-width)
    (pj/pose iris :petal-length :petal-width)])
  pj/lay-point))


(def
 v97_l545
 (->
  (pj/arrange
   [(pj/pose iris :sepal-length :sepal-width)
    (pj/pose iris :petal-length :petal-width)])
  pj/lay-point
  pose-summary))


(deftest
 t98_l551
 (is
  ((fn
    [pose]
    (and
     (contains? pose :poses)
     (= 1 (count (:layers pose)))
     (= :point (:layer-type (first (:layers pose))))))
   v97_l545)))


(def
 v100_l562
 (let
  [before
   (pj/arrange
    [(pj/pose iris :sepal-length :sepal-width)
     (pj/pose iris :petal-length :petal-width)])
   after
   (->
    (pj/arrange
     [(pj/pose iris :sepal-length :sepal-width)
      (pj/pose iris :petal-length :petal-width)])
    pj/lay-point)]
  [(count (or (:layers before) [])) (count (or (:layers after) []))]))


(deftest
 t101_l572
 (is
  ((fn
    [counts]
    (let
     [marks
      (fn
       [pose]
       (mapv
        (fn*
         [p1__117214#]
         (mapv :mark (-> p1__117214# :plan :panels first :layers)))
        (:sub-plots (pj/plan pose))))]
     (and
      (= [0 1] counts)
      (=
       [[:point :line] [:point]]
       (marks
        (->
         (pj/arrange
          [(-> iris (pj/pose :sepal-length :sepal-width) pj/lay-smooth)
           (pj/pose iris :petal-length :petal-width)])
         pj/lay-point)))
      (=
       [[:line] [:line]]
       (marks
        (->
         (pj/arrange
          [(pj/pose iris :sepal-length :sepal-width)
           (pj/pose iris :petal-length :petal-width)])
         pj/lay-smooth)))
      (=
       [[:bar] [:point] [:point] [:bar]]
       (marks
        (->
         iris
         (pj/facet
          {:col {:x [:sepal-length :sepal-width]},
           :row {:y [:sepal-length :sepal-width]}})
         pj/lay-point)))
      (=
       [[:bar] [:bar]]
       (marks
        (->
         iris
         (pj/arrange
          [{:x :sepal-length, :y :sepal-width}
           {:x :petal-length, :y :petal-width}])
         pj/lay-histogram)))
      (=
       [[:point] [:bar]]
       (marks
        (->
         iris
         (pj/arrange
          [{:x :sepal-length, :y :sepal-width} :petal-length])
         pj/lay-histogram))))))
   v100_l562)))


(def
 v103_l652
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-smooth :sepal-length :sepal-width)))


(deftest
 t104_l657
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (= [:point :smooth] (mapv :layer-type (:layers pose)))
     (every?
      (fn* [p1__117215#] (empty? (:layers p1__117215#)))
      (cells pose))
     (=
      [[:point :line] [:point]]
      (mapv
       (fn*
        [p1__117216#]
        (mapv :mark (-> p1__117216# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))))
   v103_l652)))


(def
 v106_l674
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/arrange
   [{:where {:species "setosa"}}
    {:where {:species "versicolor"}}
    {:where {:species "virginica"}}])
  pj/lay-point
  (pj/lay-smooth :sepal-length :sepal-width)))


(deftest
 t107_l682
 (is
  ((fn
    [pose]
    (and
     (=
      {:panels 3, :points 150, :lines 3}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))
     (=
      (pj/plot pose)
      (pj/plot
       (->
        iris
        (pj/pose :sepal-length :sepal-width)
        pj/lay-point
        (pj/lay-smooth :sepal-length :sepal-width)
        (pj/facet :species))))))
   v106_l674)))


(def
 v109_l699
 (->
  iris
  (pj/pose {:x :petal-length})
  (pj/facet {:y [:sepal-length :sepal-width]})
  (pj/lay-smooth {:y :sepal-length})))


(deftest
 t110_l704
 (is
  ((fn
    [pose]
    (and
     (=
      {:panels 2, :lines 1}
      (select-keys (pj/svg-summary pose) [:panels :lines]))
     (= "" (with-out-str (pj/plan pose)))))
   v109_l699)))


(def
 v112_l714
 (->
  (pj/arrange
   [(pj/lay-point iris :sepal-length :sepal-width)
    (pj/lay-point iris :petal-length :petal-width)])
  (pj/lay-smooth :petal-length :petal-width)))


(deftest
 t113_l718
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (=
      [[:point] [:line :point]]
      (mapv
       (fn*
        [p1__117217#]
        (mapv :mark (-> p1__117217# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      {:panels 2, :points 300, :lines 1}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))))
   v112_l714)))


(def
 v115_l738
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :sepal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-smooth {:y :sepal-width})))


(deftest
 t116_l744
 (is
  ((fn
    [pose]
    (and
     (=
      [[:point :line] [:point]]
      (mapv
       (fn*
        [p1__117218#]
        (mapv :mark (-> p1__117218# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      {:panels 2, :points 300, :lines 1}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))
     (= "" (with-out-str (pj/plan pose)))))
   v115_l738)))


(def
 v118_l770
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point {:color "#377eb8"})
  (pj/lay-point :sepal-length :petal-length {:color "#999999"})))


(deftest
 t119_l775
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (=
      [{:color "#377eb8"}
       {:x :sepal-length, :y :petal-length, :color "#999999"}]
      (mapv :mapping (:layers pose)))
     (=
      [[:point :point] [:point :point]]
      (mapv
       (fn*
        [p1__117219#]
        (mapv :mark (-> p1__117219# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      {:panels 2, :points 600}
      (select-keys (pj/svg-summary pose) [:panels :points]))))
   v118_l770)))


(def
 v121_l796
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-histogram :sepal-length)))


(deftest
 t122_l801
 (is
  ((fn
    [pose]
    (and
     (=
      [[:point :bar] [:point :bar]]
      (mapv
       (fn*
        [p1__117220#]
        (mapv :mark (-> p1__117220# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      2
      (count
       (re-seq
        #"Note: the layers of this pose share one panel"
        (with-out-str (pj/plan pose)))))))
   v121_l796)))


(def
 v124_l822
 (try
  (pj/plan
   (->
    iris
    (pj/arrange
     [{:x :sepal-length, :y :sepal-width}
      {:x :petal-length, :y :petal-width}])
    (pj/lay-point :sepal-length :petal-length)))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t125_l829
 (is
  ((fn
    [msg]
    (and
     (re-find
      #"pj/lay-point names :petal-length on :y, and no panel draws it"
      msg)
     (re-find
      #"names :sepal-length on :x and :petal-width on :y, and no panel draws the two together"
      (try
       (pj/plan
        (->
         iris
         (pj/arrange
          [{:x :sepal-length, :y :sepal-width}
           {:x :petal-length, :y :petal-width}])
         (pj/lay-point :sepal-length :petal-width)))
       ""
       (catch clojure.lang.ExceptionInfo e (ex-message e))))
     (re-find
      #"no panel draws it"
      (try
       (pj/plan
        (->
         (pj/arrange
          iris
          [(pj/lay-point nil :sepal-length :sepal-width)
           {:x :petal-length, :y :petal-width}])
         (pj/lay-point :sepal-length :petal-length)))
       ""
       (catch clojure.lang.ExceptionInfo e (ex-message e))))))
   v124_l822)))


(def
 v127_l853
 (->
  (pj/arrange
   [(pj/lay-point iris :sepal-length :sepal-width)
    (pj/lay-point iris :petal-length :petal-width)])
  pj/lay-smooth))


(deftest
 t128_l857
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (=
      {:panels 2, :points 300, :lines 2}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))
     (not (some #{"no data"} (:texts (pj/svg-summary pose))))))
   v127_l853)))


(def
 v130_l869
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/arrange [(pj/lay-smooth iris :sepal-length :petal-length)])))


(deftest
 t131_l874
 (is
  ((fn
    [pose]
    (and
     (= 3 (count (cells pose)))
     (=
      [3]
      (mapv
       (fn* [p1__117221#] (count (:poses p1__117221#)))
       (:poses pose)))
     (=
      [[:point] [:point] [:point :line]]
      (mapv
       (fn*
        [p1__117222#]
        (mapv :mark (-> p1__117222# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))))
   v130_l869)))


(def
 v133_l894
 (let
  [via-facet
   (->
    iris
    (pj/lay-point :sepal-length :sepal-width)
    (pj/lay-point :petal-length :petal-width)
    (pj/facet
     {:x [:sepal-length :petal-length],
      :y [:sepal-width :petal-width]}))
   via-arrange
   (->
    iris
    (pj/arrange
     [{:x :sepal-length, :y :sepal-width}
      {:x :petal-length, :y :petal-width}])
    (pj/lay-point :sepal-length :sepal-width)
    (pj/lay-point :petal-length :petal-width))
   drawn
   (fn [pose] (select-keys (pj/svg-summary pose) [:panels :points]))]
  {:via-facet-drawn (drawn via-facet),
   :via-arrange-drawn (drawn via-arrange),
   :via-facet-shape (if (:poses via-facet) :composite :leaf),
   :via-arrange-shape (if (:poses via-arrange) :composite :leaf)}))


(deftest
 t134_l909
 (is
  ((fn
    [m]
    (and
     (= (:via-facet-drawn m) (:via-arrange-drawn m))
     (= :leaf (:via-facet-shape m))
     (= :composite (:via-arrange-shape m))))
   v133_l894)))


(def v136_l923 (def tiny {:a [1 2 3 4 5], :b [2 4 3 5 4]}))


(def v137_l927 (-> tiny (pj/lay-point :a :b)))


(deftest
 t138_l930
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v137_l927)))


(def v140_l937 (-> tiny (pj/pose :a :b) pj/lay-point pose-summary))


(deftest
 t141_l942
 (is
  ((fn
    [pose]
    (and
     (= {:x :a, :y :b} (:mapping pose))
     (= 1 (count (:layers pose)))
     (not (contains? pose :poses))))
   v140_l937)))


(def v143_l953 (pj/lay-point nil :a :b))


(deftest
 t144_l955
 (is
  ((fn
    [pose]
    (and
     (nil? (:data pose))
     (= [{:x :a, :y :b}] (mapv :mapping (:layers pose)))
     (= 5 (:points (pj/svg-summary (pj/with-data pose tiny))))))
   v143_l953)))


(def
 v146_l973
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :sepal-length :sepal-width {:color "#377eb8"})
  (pj/lay-point :petal-length :petal-width {:color "#e6550d"})))


(deftest
 t147_l978
 (is
  ((fn
    [v]
    (let
     [s
      (pj/svg-summary v)
      axis-titles
      (filter
       #{"sepal length" "sepal width" "petal width" "petal length"}
       (:texts s))]
     (and
      (= 1 (:panels s))
      (= 300 (:points s))
      (contains? (:colors s) "rgb(55,126,184)")
      (contains? (:colors s) "rgb(230,85,13)")
      (empty? axis-titles)
      (some #{"sepal length, petal length"} (:texts s))
      (some #{"sepal width, petal width"} (:texts s)))))
   v146_l973)))


(def
 v149_l1000
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :sepal-length :sepal-width {:color "#377eb8"})
  (pj/lay-point :petal-length :petal-width {:color "#e6550d"})
  pose-summary))


(deftest
 t150_l1006
 (is
  ((fn
    [pose]
    (and
     (not (contains? pose :poses))
     (= {:x :sepal-length, :y :sepal-width} (:mapping pose))
     (=
      [{:color "#377eb8", :x :sepal-length, :y :sepal-width}
       {:color "#e6550d", :x :petal-length, :y :petal-width}]
      (mapv :mapping (:layers pose)))))
   v149_l1000)))


(def
 v152_l1017
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point :sepal-length :sepal-width {:color "#377eb8"})
  (pj/lay-point :petal-length :petal-width {:color "#e6550d"})
  (pj/lay-point :sepal-width :petal-width {:color "#4daf4a"})))


(deftest
 t153_l1023
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 600}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v152_l1017)))


(def
 v155_l1035
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :petal-length :petal-width)))


(deftest
 t156_l1039
 (is
  ((fn
    [fr]
    (and
     (nil? (:poses fr))
     (= {:x :sepal-length, :y :sepal-width} (:mapping fr))
     (=
      [{:x :petal-length, :y :petal-width}]
      (mapv :mapping (:layers fr)))
     (=
      {:panels 1, :points 150}
      (select-keys (pj/svg-summary fr) [:panels :points]))
     (re-find
      #"a pose maps :x to :sepal-length, and every layer drawn on it names its own :x, so :sepal-length is not drawn"
      (with-out-str (pj/plan fr)))))
   v155_l1035)))


(def
 v158_l1063
 (->
  {:time [1 2 3 4 5], :linear [1 2 3 4 5], :squared [1 4 9 16 25]}
  (pj/pose :time)
  (pj/lay-line {:y :linear})
  (pj/lay-line {:y :squared})))


(deftest
 t159_l1068
 (is
  ((fn
    [pose]
    (and
     (nil? (:poses pose))
     (= [{:y :linear} {:y :squared}] (mapv :mapping (:layers pose)))
     (= 1 (:panels (pj/svg-summary pose)))
     (some #{"linear, squared"} (:texts (pj/svg-summary pose)))))
   v158_l1063)))


(def
 v161_l1079
 (->
  {:time [1 2 3 4 5], :linear [1 2 3 4 5], :squared [1 4 9 16 25]}
  (pj/lay-point :time :linear)
  (pj/lay-text {:x 2, :y 4, :text "a note"})))


(deftest
 t162_l1083
 (is
  ((fn
    [pose]
    (let
     [text-layer
      (-> pose pj/plan :panels first :layers second)
      group
      (-> text-layer :groups first)]
     (and
      (nil? (:poses pose))
      (= 2 (count (:layers pose)))
      (= :text (:mark text-layer))
      (= [2] (vec (:xs group)))
      (= [4] (vec (:ys group))))))
   v161_l1079)))


(def
 v164_l1105
 (try
  (->
   iris
   (pj/lay-point :sepal-length :sepal-width)
   (pj/lay-point :petal-length :petal-width {:overlay false}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t165_l1112
 (is
  ((fn
    [msg]
    (and
     (re-find #":overlay is retired" msg)
     (re-find #"pj/facet" msg)
     (re-find #"pj/arrange" msg)
     (let
      [m
       (try
        (pj/overlay
         (pj/lay-point iris :sepal-length :sepal-width)
         false)
        nil
        (catch clojure.lang.ExceptionInfo e (ex-message e)))]
      (and m (re-find #"pj/facet" m) (re-find #"pj/arrange" m)))))
   v164_l1105)))


(def
 v167_l1133
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-line {:y :petal-width})
  pj/lay-smooth))


(deftest
 t168_l1138
 (is
  ((fn
    [v]
    (=
     [[:sepal-length :sepal-width]
      [:sepal-length :petal-width]
      [:sepal-length :sepal-width]]
     (mapv (juxt :x :y) (:layers (pj/draft v)))))
   v167_l1133)))


(def
 v170_l1148
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rug {:x :petal-length})))


(deftest
 t171_l1152
 (is
  ((fn
    [v]
    (=
     {:mark :rug, :x :petal-length}
     (-> v pj/draft :layers second (select-keys [:mark :x :y]))))
   v170_l1148)))


(def
 v173_l1174
 (try
  (->
   iris
   (pj/pose :sepal-length :sepal-width)
   (pj/lay-point :nope :nada))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t174_l1181
 (is
  ((fn
    [msg]
    (let
     [in-mapping
      (->
       iris
       (pj/pose :sepal-length :sepal-width)
       (pj/lay-point {:y :nope}))]
     (and
      (string? msg)
      (re-find #"doesn't exist in the data" msg)
      (pj/pose? in-mapping)
      (re-find
       #"Column :nope \(from :y\) not found"
       (try
        (pj/plan in-mapping)
        ""
        (catch Exception e (ex-message e)))))))
   v173_l1174)))


(def
 v176_l1198
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :foo :bar {:data {:foo [1 2 3], :bar [4 5 6]}})))


(deftest
 t177_l1203
 (is
  ((fn
    [fr]
    (and
     (nil? (:poses fr))
     (= [{:x :foo, :y :bar}] (mapv :mapping (:layers fr)))
     (=
      {:panels 1, :points 3}
      (select-keys (pj/svg-summary fr) [:panels :points]))))
   v176_l1198)))


(def
 v179_l1231
 (->
  (tc/dataset
   {:height [1 2 3], :weight [4 5 6], :species ["a" "b" "a"]})
  pj/lay-point))


(deftest
 t180_l1234
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v179_l1231)))


(def
 v182_l1241
 (->
  {:a [1 2], :b [3 4], :c [5 6], :d [7 8]}
  pj/lay-point
  (pj/pose {:x :a, :y :b})))


(deftest
 t183_l1245
 (is ((fn [v] (= 2 (:points (pj/svg-summary v)))) v182_l1241)))


(def
 v185_l1251
 (try
  (-> {:a [1 2], :b [3 4], :c [5 6], :d [7 8]} pj/lay-point pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t186_l1258
 (is
  ((fn
    [msg]
    (and
     (re-find #"this layer has no column on :x or :y" msg)
     (re-find #"Available columns: \[:a :b :c :d\]" msg)))
   v185_l1251)))


(def
 v188_l1287
 (def
  s1-composite
  (pj/pose
   {:mapping {:color :species},
    :poses
    [{:mapping {:x :sepal-length, :y :sepal-width},
      :layers [{:layer-type :point}]}
     {:mapping {:x :petal-length, :y :petal-width},
      :layers [{:layer-type :point}]}],
    :data iris})))


(def v189_l1296 s1-composite)


(deftest
 t190_l1298
 (is
  ((fn
    [pose]
    (let
     [plan
      (pj/plan pose)
      panels
      (mapv (comp :panels :plan) (:sub-plots plan))]
     (every?
      (fn [pp] (= 3 (count (:groups (first (:layers (first pp)))))))
      panels)))
   v189_l1296)))


(def
 v192_l1310
 (def
  s1-siblings
  (pj/pose
   {:poses
    [{:mapping {:x :sepal-length, :y :sepal-width},
      :layers [{:layer-type :point}]}
     {:mapping {:x :petal-length, :y :petal-width, :color :species},
      :layers [{:layer-type :point}]}],
    :data iris})))


(def v193_l1318 s1-siblings)


(deftest
 t194_l1320
 (is
  ((fn
    [pose]
    (let
     [sub-plots
      (:sub-plots (pj/plan pose))
      panel-groups
      (mapv
       (fn*
        [p1__117223#]
        (->
         p1__117223#
         :plan
         :panels
         first
         :layers
         first
         :groups
         count))
       sub-plots)]
     (= [1 3] panel-groups)))
   v193_l1318)))


(def
 v196_l1343
 (def
  s2-tree
  (pj/pose
   {:poses
    [{:mapping {:x :sepal-length, :y :sepal-width},
      :layers [{:layer-type :point}]}
     {:mapping {:x :a, :y :b},
      :layers [{:layer-type :point}],
      :data (tc/dataset {:a [1 2 3], :b [3 5 4]})}],
    :data iris})))


(def v197_l1352 s2-tree)


(deftest
 t198_l1354
 (is
  ((fn
    [pose]
    (let
     [sub-plots
      (:sub-plots (pj/plan pose))
      counts
      (mapv
       (fn
        [sp]
        (->
         sp
         :plan
         :panels
         first
         :layers
         first
         :groups
         first
         :xs
         count))
       sub-plots)]
     (= [150 3] counts)))
   v197_l1352)))


(def
 v200_l1379
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:color nil, :stat :linear-model})))


(deftest
 t201_l1384
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v200_l1379)))


(def
 v203_l1398
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t204_l1403
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v203_l1398)))


(def
 v206_l1420
 (->
  iris
  (pj/lay-line :sepal-length [:sepal-width :petal-width])
  pj/lay-point))


(deftest
 t207_l1424
 (is
  ((fn
    [v]
    (and
     (= 300 (:points (pj/svg-summary v)))
     (= 2 (-> v pj/plan :panels first :layers second :groups count))
     (=
      150
      (->
       iris
       (pj/lay-line :sepal-length :sepal-width)
       pj/lay-point
       pj/svg-summary
       :points))))
   v206_l1420)))


(def
 v209_l1460
 (->
  iris
  (pj/pose
   {:x :sepal-length, :y :sepal-width, :where {:species "setosa"}})
  (pj/arrange
   [{:where {:species "versicolor"}} {:where {:petal-width 0.2}}])
  (pj/lay-point {:color :species})))


(deftest
 t210_l1466
 (is
  ((fn
    [v]
    (let
     [cell-points
      (fn
       [w]
       (->
        iris
        (pj/pose :sepal-length :sepal-width {:where w})
        pj/lay-point
        pj/svg-summary
        :points))]
     (=
      (:points (pj/svg-summary v))
      (+
       (cell-points {:species "versicolor"})
       (cell-points {:species "setosa", :petal-width 0.2})))))
   v209_l1460)))


(def
 v212_l1480
 (->
  iris
  (pj/pose
   {:x :sepal-length, :y :sepal-width, :where {:species "setosa"}})
  (pj/pose {:where {:species "versicolor"}})
  pj/lay-point))


(deftest
 t213_l1485
 (is ((fn [v] (= {:species "versicolor"} (:where v))) v212_l1480)))


(def
 v215_l1498
 (->
  iris
  (pj/pose {})
  (pj/scale :x :log)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point))


(deftest
 t216_l1504
 (is
  ((fn [v] (= {:type :log} (-> v pj/plan :panels first :x-scale)))
   v215_l1498)))


(def
 v218_l1527
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:title "Iris"})))


(deftest
 t219_l1532
 (is ((fn [pose] (= "Iris" (get-in pose [:opts :title]))) v218_l1527)))


(def
 v221_l1537
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:title "One"})
  (pj/options {:title "Two", :subtitle "Sub"})))


(deftest
 t222_l1543
 (is
  ((fn
    [pose]
    (and
     (= "Two" (get-in pose [:opts :title]))
     (= "Sub" (get-in pose [:opts :subtitle]))))
   v221_l1537)))


(def
 v224_l1562
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/scale :x :log)
  (pj/coord :flip)))


(deftest
 t225_l1568
 (is
  ((fn
    [pose]
    (and
     (= {:type :log} (get-in pose [:mapping :x :scale]))
     (= :flip (get-in pose [:opts :coord]))))
   v224_l1562)))


(def
 v227_l1578
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:size :petal-length})
  pj/lay-point
  (pj/scale :size :log)))


(deftest
 t228_l1583
 (is
  ((fn
    [pose]
    (=
     {:from :petal-length, :scale {:type :log}}
     (get-in pose [:mapping :size])))
   v227_l1578)))


(def
 v230_l1591
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:size :petal-length})
  (pj/scale :size :log)))


(deftest
 t231_l1596
 (is
  ((fn
    [pose]
    (and
     (= {:scale {:type :log}} (get-in pose [:mapping :size]))
     (=
      {:type :log}
      (-> pose pj/plan :panels first :layers first :size-scale))))
   v230_l1591)))


(def
 v233_l1618
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/facet :species)))


(deftest
 t234_l1623
 (is
  ((fn [pose] (= :species (get-in pose [:mapping :col]))) v233_l1618)))


(def
 v236_l1630
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :total-bill :tip)
  pj/lay-point
  (pj/facet {:col :smoker, :row :sex})))


(deftest
 t237_l1635
 (is
  ((fn
    [pose]
    (and
     (= :smoker (get-in pose [:mapping :col]))
     (= :sex (get-in pose [:mapping :row]))
     (= 4 (:panels (pj/svg-summary pose)))))
   v236_l1630)))


(def
 v239_l1645
 (->
  iris
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:col :species, :row {:y [:sepal-width :petal-width]}})
  (select-keys [:mapping :facet])
  kind/pprint))


(deftest
 t240_l1652
 (is
  ((fn
    [m]
    (=
     {:mapping {:x :sepal-length, :col :species},
      :facet {:y [:sepal-width :petal-width]}}
     m))
   v239_l1645)))


(def
 v242_l1662
 (->
  (pj/arrange
   [(pj/pose iris :sepal-length :sepal-width)
    (pj/pose iris :petal-length :petal-width)])
  pj/lay-point
  (pj/facet :species)))


(deftest
 t243_l1667
 (is ((fn [pose] (= 6 (:panels (pj/svg-summary pose)))) v242_l1662)))


(def
 v244_l1670
 (->
  (pj/arrange
   [(-> (pj/pose iris :sepal-length :sepal-width) (pj/facet :species))
    (pj/pose iris :petal-length :petal-width)])
  pj/lay-point))


(deftest
 t245_l1675
 (is ((fn [pose] (= 4 (:panels (pj/svg-summary pose)))) v244_l1670)))


(def
 v247_l1685
 (->
  iris
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-width]})
  pose-summary))


(deftest
 t248_l1691
 (is
  ((fn
    [pose]
    (and
     (= {:y [:sepal-width :petal-width]} (:facet pose))
     (nil? (get-in pose [:mapping :col]))
     (= 2 (:panels (pj/svg-summary pose)))))
   v247_l1685)))


(def
 v250_l1711
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t251_l1716
 (is
  ((fn
    [pose]
    (let
     [layers
      (:layers pose)
      rule
      (some
       (fn*
        [p1__117224#]
        (when (= :rule-h (:layer-type p1__117224#)) p1__117224#))
       layers)]
     (and (some? rule) (= 3.0 (get-in rule [:mapping :y-intercept])))))
   v250_l1711)))


(def
 v253_l1726
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-rule-h :sepal-length :sepal-width {:y-intercept 3.0})))


(deftest
 t254_l1730
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (= [:rule-h] (mapv :layer-type (:layers pose)))
     (=
      [[:rule-h] [:point]]
      (mapv
       (fn*
        [p1__117225#]
        (mapv :mark (-> p1__117225# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))))
   v253_l1726)))


(def
 v256_l1748
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/lay-rule-h :petal-length :petal-width {:y-intercept 3.0})))


(deftest
 t257_l1753
 (is
  ((fn
    [pose]
    (let
     [y-domain
      (fn*
       [p1__117226#]
       (-> p1__117226# pj/plan :panels first :y-domain))
      points
      (-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point)]
     (and
      (= 1 (:panels (pj/svg-summary pose)))
      (= (y-domain points) (y-domain pose))
      (re-find
       #"pj/lay-rule-h names :petal-length on :x and :petal-width on :y, columns the panel does not draw, so they are not read"
       (with-out-str (pj/plan pose))))))
   v256_l1748)))


(def
 v259_l1776
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:theme {:bg "#FFFFFF"}})
  (pj/options {:theme {:grid "#DDDDDD"}})))


(deftest
 t260_l1782
 (is
  ((fn
    [pose]
    (= {:bg "#FFFFFF", :grid "#DDDDDD"} (get-in pose [:opts :theme])))
   v259_l1776)))


(def
 v262_l1787
 (->
  iris
  (pj/arrange
   [(->
     (pj/pose nil {:x :sepal-length, :y :sepal-width})
     (pj/options {:theme {:grid "#DDDDDD"}}))
    {:x :petal-length, :y :petal-width}])
  (pj/options {:theme {:bg "#FFFFFF"}})
  pj/lay-point))


(deftest
 t263_l1794
 (is
  ((fn [v] (not (re-find #"rgb\(232,232,232\)" (str (pj/plot v)))))
   v262_l1787)))


(def
 v265_l1815
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-smooth :sepal-length :sepal-width {:stat :linear-model})))


(deftest
 t266_l1824
 (is
  ((fn
    [pose]
    (let
     [plan
      (pj/plan pose)
      panel-layer-counts
      (mapv
       (fn*
        [p1__117227#]
        (-> p1__117227# :plan :panels first :layers count))
       (:sub-plots plan))]
     (= [2 1] panel-layer-counts)))
   v265_l1815)))


(def
 v268_l1845
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point))


(deftest
 t269_l1849
 (is
  ((fn
    [_]
    (let
     [draft
      (->
       iris
       (pj/pose :sepal-length :sepal-width {:color :species})
       pj/lay-point
       pj/draft)
      layers
      (:layers draft)]
     (and
      (= 1 (count layers))
      (let
       [d (first layers)]
       (and
        (= :sepal-length (:x d))
        (= :sepal-width (:y d))
        (= :species (:color d))
        (= :point (:mark d))
        (= 150 (tc/row-count (:data d))))))))
   v268_l1845)))


(def
 v271_l1882
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point))


(deftest
 t272_l1886
 (is
  ((fn
    [pose]
    (let
     [plan
      (pj/plan pose)
      by-columns
      (pj/plan
       (->
        iris
        (pj/pose {:x :sepal-length})
        pj/lay-point
        (pj/facet {:y [:sepal-width :petal-width]})))]
     (and
      (:composite? plan)
      (= 2 (count (:sub-plots plan)))
      (:composite? by-columns)
      (= 2 (count (:sub-plots by-columns)))
      (empty? (:panels by-columns)))))
   v271_l1882)))


(def
 v274_l1902
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-point :petal-length :petal-width)))


(deftest
 t275_l1906
 (is
  ((fn
    [pose]
    (and (nil? (:poses pose)) (= 1 (:panels (pj/svg-summary pose)))))
   v274_l1902)))


(def
 v277_l1917
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t278_l1922
 (is
  ((fn
    [pose]
    (let
     [plan (pj/plan pose) panel (first (:panels plan))]
     (and (= 1 (count (:panels plan))) (= 2 (count (:layers panel))))))
   v277_l1917)))


(def
 v280_l1938
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/facet :species)))


(deftest
 t281_l1943
 (is
  ((fn
    [pose]
    (let
     [mpg-pose (pj/lay-point (rdatasets/ggplot2-mpg) :displ :hwy)]
     (and
      (= 3 (count (:panels (pj/plan pose))))
      (=
       {:col :drv, :row :cyl}
       (select-keys
        (:mapping (pj/facet mpg-pose {:col :drv, :row :cyl}))
        [:col :row]))
      (=
       "Faceted"
       (get-in
        (pj/facet pose :species {:title "Faceted"})
        [:opts :title]))
      (=
       "Faceted"
       (get-in
        (pj/facet mpg-pose {:col :drv, :row :cyl} {:title "Faceted"})
        [:opts :title]))
      (=
       "Faceted"
       (get-in
        (pj/facet mpg-pose {:y [:hwy :cty]} {:title "Faceted"})
        [:opts :title])))))
   v280_l1938)))


(def
 v283_l1966
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/facet :class {:cols 4})))


(deftest
 t284_l1970
 (is
  ((fn
    [pose]
    (and
     (= {:cols 4} (:layout pose))
     (nil? (:poses pose))
     (= 7 (:panels (pj/svg-summary pose)))))
   v283_l1966)))


(def
 v286_l1999
 (def
  l4-shared
  (pj/arrange
   [(-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point)
    (-> iris (pj/pose :sepal-length :petal-width) pj/lay-point)]
   {:share-scales #{:x}})))


(def v287_l2009 l4-shared)


(deftest
 t288_l2011
 (is
  ((fn
    [pose]
    (let
     [x-domains
      (fn
       [p]
       (mapv
        (fn*
         [p1__117228#]
         (get-in p1__117228# [:plan :panels 0 :x-domain]))
        (:sub-plots (pj/plan p))))
      domains
      (x-domains pose)
      cells
      (fn
       [share]
       (pj/arrange
        [(->
          iris
          (tc/select-rows
           (fn* [p1__117229#] (= "setosa" (:species p1__117229#))))
          (pj/pose :sepal-length :sepal-width)
          pj/lay-point)
         (->
          iris
          (tc/select-rows
           (fn* [p1__117230#] (= "virginica" (:species p1__117230#))))
          (pj/pose :sepal-length :petal-width)
          pj/lay-point)]
        (if share {:share-scales #{:x}} {})))]
     (and
      (= 2 (count domains))
      (every? some? domains)
      (apply = domains)
      (apply = (x-domains (cells true)))
      (apply not= (x-domains (cells false)))
      (apply
       =
       (mapv
        (fn*
         [p1__117231#]
         (get-in p1__117231# [:plan :panels 0 :y-domain]))
        (:sub-plots
         (pj/plan
          (->
           iris
           (pj/lay-point :sepal-length :sepal-width)
           (pj/marginal :right))))))
      (apply
       =
       (mapv
        (fn*
         [p1__117232#]
         (get-in p1__117232# [:plan :panels 0 :y-domain]))
        (:sub-plots
         (pj/plan
          (pj/arrange
           [(->
             iris
             (tc/select-rows
              (fn* [p1__117233#] (= "setosa" (:species p1__117233#))))
             (pj/lay-histogram :sepal-length))
            (->
             iris
             (tc/select-rows
              (fn*
               [p1__117234#]
               (= "virginica" (:species p1__117234#))))
             (pj/lay-histogram :sepal-length))]
           {:share-scales #{:y}}))))))))
   v287_l2009)))


(def
 v290_l2078
 (->
  iris
  (pj/pose {:color :species})
  (pj/facet
   {:col {:x [:sepal-length :sepal-width]},
    :row {:y [:petal-length :petal-width]}})))


(deftest
 t291_l2083
 (is
  ((fn
    [pose]
    (and
     (=
      {:col {:x [:sepal-length :sepal-width]},
       :row {:y [:petal-length :petal-width]}}
      (:facet pose))
     (= {:color :species} (:mapping pose))
     (nil? (:poses pose))
     (let
      [msg
       (try
        (pj/pose
         iris
         [[:sepal-length :petal-length] [:sepal-length :petal-width]])
        ""
        (catch Exception e (ex-message e)))]
      (and
       (re-find #"pj/pose was given pairs of columns" msg)
       (re-find #"pj/arrange" msg)
       (re-find #"pj/matrix data xs ys" msg)))))
   v290_l2078)))


(def
 v293_l2108
 (->
  iris
  (pj/matrix [:sepal-length :sepal-width] [:petal-length :petal-width])
  pj/lay-point))


(deftest
 t294_l2112
 (is
  ((fn
    [v]
    (and
     (= 4 (:panels (pj/svg-summary v)))
     (=
      v
      (->
       iris
       (pj/facet
        {:col {:x [:sepal-length :sepal-width]},
         :row {:y [:petal-length :petal-width]}})
       pj/lay-point))))
   v293_l2108)))
