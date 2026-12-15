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
    (partial mapv (fn* [p1__11199#] (dissoc p1__11199# :data))))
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
   (fn* [p1__11200#] (not (contains? p1__11200# :poses)))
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
       (fn* [p1__11201#] (count (:poses p1__11201#)))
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
        (fn* [p1__11202#] (count (:poses p1__11202#)))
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
         [p1__11203#]
         (mapv :mark (-> p1__11203# :plan :panels first :layers)))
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
      (fn* [p1__11204#] (empty? (:layers p1__11204#)))
      (cells pose))
     (=
      [[:point :line] [:point]]
      (mapv
       (fn*
        [p1__11205#]
        (mapv :mark (-> p1__11205# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))))
   v103_l652)))


(def
 v106_l675
 (->
  (pj/arrange
   [(pj/lay-smooth iris :sepal-length [:sepal-width :petal-width])
    (pj/lay-smooth iris :sepal-length :petal-length)])
  (pj/lay-point :sepal-length :petal-width)))


(deftest
 t107_l679
 (is
  ((fn
    [pose]
    (=
     [[:point :line] [:line]]
     (mapv
      (fn*
       [p1__11206#]
       (mapv :mark (-> p1__11206# :plan :panels first :layers)))
      (:sub-plots (pj/plan pose)))))
   v106_l675)))


(def
 v109_l696
 (->
  (pj/arrange
   [(pj/pose (rdatasets/ggplot2-mpg) {:x :drv})
    (pj/pose (rdatasets/ggplot2-mpg) :drv :hwy)])
  (pj/lay-bar {:x :drv, :y nil})))


(deftest
 t110_l700
 (is
  ((fn
    [pose]
    (let
     [marks
      (fn
       [p]
       (mapv
        (fn*
         [p1__11207#]
         (mapv :mark (-> p1__11207# :plan :panels first :layers)))
        (:sub-plots (pj/plan p))))]
     (and
      (= [[:rect] [:boxplot]] (marks pose))
      (=
       [[:rect] [:rect]]
       (marks
        (->
         (pj/arrange
          [(pj/pose (rdatasets/ggplot2-mpg) {:x :drv})
           (pj/pose (rdatasets/ggplot2-mpg) :drv :hwy)])
         (pj/lay-bar {:x :drv})))))))
   v109_l696)))


(def
 v112_l718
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
 t113_l726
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
   v112_l718)))


(def
 v115_l743
 (->
  iris
  (pj/pose {:x :petal-length})
  (pj/facet {:y [:sepal-length :sepal-width]})
  (pj/lay-smooth {:y :sepal-length})))


(deftest
 t116_l748
 (is
  ((fn
    [pose]
    (and
     (=
      {:panels 2, :lines 1}
      (select-keys (pj/svg-summary pose) [:panels :lines]))
     (= "" (with-out-str (pj/plan pose)))))
   v115_l743)))


(def
 v118_l758
 (->
  (pj/arrange
   [(pj/lay-point iris :sepal-length :sepal-width)
    (pj/lay-point iris :petal-length :petal-width)])
  (pj/lay-smooth :petal-length :petal-width)))


(deftest
 t119_l762
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (=
      [[:point] [:line :point]]
      (mapv
       (fn*
        [p1__11208#]
        (mapv :mark (-> p1__11208# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      {:panels 2, :points 300, :lines 1}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))))
   v118_l758)))


(def
 v121_l782
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :sepal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-smooth {:y :sepal-width})))


(deftest
 t122_l788
 (is
  ((fn
    [pose]
    (and
     (=
      [[:point :line] [:point]]
      (mapv
       (fn*
        [p1__11209#]
        (mapv :mark (-> p1__11209# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      {:panels 2, :points 300, :lines 1}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))
     (= "" (with-out-str (pj/plan pose)))))
   v121_l782)))


(def
 v124_l814
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point {:color "#377eb8"})
  (pj/lay-point :sepal-length :petal-length {:color "#999999"})))


(deftest
 t125_l819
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
        [p1__11210#]
        (mapv :mark (-> p1__11210# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      {:panels 2, :points 600}
      (select-keys (pj/svg-summary pose) [:panels :points]))))
   v124_l814)))


(def
 v127_l840
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-histogram :sepal-length)))


(deftest
 t128_l845
 (is
  ((fn
    [pose]
    (and
     (=
      [[:point :bar] [:point :bar]]
      (mapv
       (fn*
        [p1__11211#]
        (mapv :mark (-> p1__11211# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))
     (=
      2
      (count
       (re-seq
        #"Note: the layers of this pose share one panel"
        (with-out-str (pj/plan pose)))))))
   v127_l840)))


(def
 v130_l866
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
 t131_l873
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
   v130_l866)))


(def
 v133_l897
 (->
  (pj/arrange
   [(pj/lay-point iris :sepal-length :sepal-width)
    (pj/lay-point iris :petal-length :petal-width)])
  pj/lay-smooth))


(deftest
 t134_l901
 (is
  ((fn
    [pose]
    (and
     (= 2 (count (cells pose)))
     (=
      {:panels 2, :points 300, :lines 2}
      (select-keys (pj/svg-summary pose) [:panels :points :lines]))
     (not (some #{"no data"} (:texts (pj/svg-summary pose))))))
   v133_l897)))


(def
 v136_l913
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/arrange [(pj/lay-smooth iris :sepal-length :petal-length)])))


(deftest
 t137_l918
 (is
  ((fn
    [pose]
    (and
     (= 3 (count (cells pose)))
     (=
      [3]
      (mapv
       (fn* [p1__11212#] (count (:poses p1__11212#)))
       (:poses pose)))
     (=
      [[:point] [:point] [:point :line]]
      (mapv
       (fn*
        [p1__11213#]
        (mapv :mark (-> p1__11213# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))))
   v136_l913)))


(def
 v139_l938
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
 t140_l953
 (is
  ((fn
    [m]
    (and
     (= (:via-facet-drawn m) (:via-arrange-drawn m))
     (= :leaf (:via-facet-shape m))
     (= :composite (:via-arrange-shape m))))
   v139_l938)))


(def v142_l967 (def tiny {:a [1 2 3 4 5], :b [2 4 3 5 4]}))


(def v143_l971 (-> tiny (pj/lay-point :a :b)))


(deftest
 t144_l974
 (is ((fn [v] (= 5 (:points (pj/svg-summary v)))) v143_l971)))


(def v146_l981 (-> tiny (pj/pose :a :b) pj/lay-point pose-summary))


(deftest
 t147_l986
 (is
  ((fn
    [pose]
    (and
     (= {:x :a, :y :b} (:mapping pose))
     (= 1 (count (:layers pose)))
     (not (contains? pose :poses))))
   v146_l981)))


(def v149_l997 (pj/lay-point nil :a :b))


(deftest
 t150_l999
 (is
  ((fn
    [pose]
    (and
     (nil? (:data pose))
     (= [{:x :a, :y :b}] (mapv :mapping (:layers pose)))
     (= 5 (:points (pj/svg-summary (pj/with-data pose tiny))))))
   v149_l997)))


(def
 v152_l1017
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :sepal-length :sepal-width {:color "#377eb8"})
  (pj/lay-point :petal-length :petal-width {:color "#e6550d"})))


(deftest
 t153_l1022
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
   v152_l1017)))


(def
 v155_l1044
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :sepal-length :sepal-width {:color "#377eb8"})
  (pj/lay-point :petal-length :petal-width {:color "#e6550d"})
  pose-summary))


(deftest
 t156_l1050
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
   v155_l1044)))


(def
 v158_l1061
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-point :sepal-length :sepal-width {:color "#377eb8"})
  (pj/lay-point :petal-length :petal-width {:color "#e6550d"})
  (pj/lay-point :sepal-width :petal-width {:color "#4daf4a"})))


(deftest
 t159_l1067
 (is
  ((fn
    [v]
    (=
     {:panels 2, :points 600}
     (select-keys (pj/svg-summary v) [:panels :points])))
   v158_l1061)))


(def
 v161_l1079
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :petal-length :petal-width)))


(deftest
 t162_l1083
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
   v161_l1079)))


(def
 v164_l1107
 (->
  {:time [1 2 3 4 5], :linear [1 2 3 4 5], :squared [1 4 9 16 25]}
  (pj/pose :time)
  (pj/lay-line {:y :linear})
  (pj/lay-line {:y :squared})))


(deftest
 t165_l1112
 (is
  ((fn
    [pose]
    (and
     (nil? (:poses pose))
     (= [{:y :linear} {:y :squared}] (mapv :mapping (:layers pose)))
     (= 1 (:panels (pj/svg-summary pose)))
     (some #{"linear, squared"} (:texts (pj/svg-summary pose)))))
   v164_l1107)))


(def
 v167_l1123
 (->
  {:time [1 2 3 4 5], :linear [1 2 3 4 5], :squared [1 4 9 16 25]}
  (pj/lay-point :time :linear)
  (pj/lay-text {:x 2, :y 4, :text "a note"})))


(deftest
 t168_l1127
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
   v167_l1123)))


(def
 v170_l1149
 (try
  (->
   iris
   (pj/lay-point :sepal-length :sepal-width)
   (pj/lay-point :petal-length :petal-width {:overlay false}))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t171_l1156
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
   v170_l1149)))


(def
 v173_l1185
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-line {:y :petal-width})
  pj/lay-smooth))


(deftest
 t174_l1190
 (is
  ((fn
    [v]
    (and
     (=
      [[:sepal-length :sepal-width] [:sepal-length :petal-width]]
      (->> v pj/draft :layers (take 2) (mapv (juxt :x :y))))
     (= 2 (-> v pj/plan :panels first :layers (nth 2) :groups count))
     (=
      (pj/plot v)
      (pj/plot
       (->
        iris
        (pj/lay-point :sepal-length :sepal-width)
        (pj/lay-line {:y :petal-width})
        (pj/lay-smooth :sepal-length [:sepal-width :petal-width]))))))
   v173_l1185)))


(def
 v176_l1217
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-rug {:x :petal-length})))


(deftest
 t177_l1221
 (is
  ((fn
    [v]
    (=
     {:mark :rug, :x :petal-length}
     (-> v pj/draft :layers second (select-keys [:mark :x :y]))))
   v176_l1217)))


(def
 v179_l1243
 (try
  (->
   iris
   (pj/pose :sepal-length :sepal-width)
   (pj/lay-point :nope :nada))
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t180_l1250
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
   v179_l1243)))


(def
 v182_l1267
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point :foo :bar {:data {:foo [1 2 3], :bar [4 5 6]}})))


(deftest
 t183_l1272
 (is
  ((fn
    [fr]
    (and
     (nil? (:poses fr))
     (= [{:x :foo, :y :bar}] (mapv :mapping (:layers fr)))
     (=
      {:panels 1, :points 3}
      (select-keys (pj/svg-summary fr) [:panels :points]))))
   v182_l1267)))


(def
 v185_l1300
 (->
  (tc/dataset
   {:height [1 2 3], :weight [4 5 6], :species ["a" "b" "a"]})
  pj/lay-point))


(deftest
 t186_l1303
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v185_l1300)))


(def
 v188_l1310
 (->
  {:a [1 2], :b [3 4], :c [5 6], :d [7 8]}
  pj/lay-point
  (pj/pose {:x :a, :y :b})))


(deftest
 t189_l1314
 (is ((fn [v] (= 2 (:points (pj/svg-summary v)))) v188_l1310)))


(def
 v191_l1320
 (try
  (-> {:a [1 2], :b [3 4], :c [5 6], :d [7 8]} pj/lay-point pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t192_l1327
 (is
  ((fn
    [msg]
    (and
     (re-find #"this layer has no column on :x or :y" msg)
     (re-find #"Available columns: \[:a :b :c :d\]" msg)))
   v191_l1320)))


(def
 v194_l1356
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


(def v195_l1365 s1-composite)


(deftest
 t196_l1367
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
   v195_l1365)))


(def
 v198_l1379
 (def
  s1-siblings
  (pj/pose
   {:poses
    [{:mapping {:x :sepal-length, :y :sepal-width},
      :layers [{:layer-type :point}]}
     {:mapping {:x :petal-length, :y :petal-width, :color :species},
      :layers [{:layer-type :point}]}],
    :data iris})))


(def v199_l1387 s1-siblings)


(deftest
 t200_l1389
 (is
  ((fn
    [pose]
    (let
     [sub-plots
      (:sub-plots (pj/plan pose))
      panel-groups
      (mapv
       (fn*
        [p1__11214#]
        (->
         p1__11214#
         :plan
         :panels
         first
         :layers
         first
         :groups
         count))
       sub-plots)]
     (= [1 3] panel-groups)))
   v199_l1387)))


(def
 v202_l1412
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


(def v203_l1421 s2-tree)


(deftest
 t204_l1423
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
   v203_l1421)))


(def
 v206_l1448
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:color nil, :stat :linear-model})))


(deftest
 t207_l1453
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v206_l1448)))


(def
 v209_l1467
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t210_l1472
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 1 (:lines s)))))
   v209_l1467)))


(def
 v212_l1489
 (->
  iris
  (pj/lay-line :sepal-length [:sepal-width :petal-width])
  pj/lay-point))


(deftest
 t213_l1493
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
   v212_l1489)))


(def
 v215_l1520
 (->
  iris
  pj/lay-histogram
  (pj/lay-point :sepal-length [:sepal-width :petal-width])))


(deftest
 t216_l1524
 (is
  ((fn
    [v]
    (=
     (->
      iris
      (pj/lay-histogram :sepal-length)
      pj/plan
      :panels
      first
      :y-domain)
     (-> v pj/plan :panels first :y-domain)))
   v215_l1520)))


(def
 v218_l1559
 (->
  iris
  (pj/pose
   {:x :sepal-length, :y :sepal-width, :where {:species "setosa"}})
  (pj/arrange
   [{:where {:species "versicolor"}} {:where {:petal-width 0.2}}])
  (pj/lay-point {:color :species})))


(deftest
 t219_l1565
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
   v218_l1559)))


(def
 v221_l1579
 (->
  iris
  (pj/pose
   {:x :sepal-length, :y :sepal-width, :where {:species "setosa"}})
  (pj/pose {:where {:species "versicolor"}})
  pj/lay-point))


(deftest
 t222_l1584
 (is ((fn [v] (= {:species "versicolor"} (:where v))) v221_l1579)))


(def
 v224_l1597
 (->
  iris
  (pj/pose {})
  (pj/scale :x :log)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point))


(deftest
 t225_l1603
 (is
  ((fn [v] (= {:type :log} (-> v pj/plan :panels first :x-scale)))
   v224_l1597)))


(def
 v227_l1626
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:title "Iris"})))


(deftest
 t228_l1631
 (is ((fn [pose] (= "Iris" (get-in pose [:opts :title]))) v227_l1626)))


(def
 v230_l1636
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:title "One"})
  (pj/options {:title "Two", :subtitle "Sub"})))


(deftest
 t231_l1642
 (is
  ((fn
    [pose]
    (and
     (= "Two" (get-in pose [:opts :title]))
     (= "Sub" (get-in pose [:opts :subtitle]))))
   v230_l1636)))


(def
 v233_l1661
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/scale :x :log)
  (pj/coord :flip)))


(deftest
 t234_l1667
 (is
  ((fn
    [pose]
    (and
     (= {:type :log} (get-in pose [:mapping :x :scale]))
     (= :flip (get-in pose [:opts :coord]))))
   v233_l1661)))


(def
 v236_l1677
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:size :petal-length})
  pj/lay-point
  (pj/scale :size :log)))


(deftest
 t237_l1682
 (is
  ((fn
    [pose]
    (=
     {:from :petal-length, :scale {:type :log}}
     (get-in pose [:mapping :size])))
   v236_l1677)))


(def
 v239_l1690
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:size :petal-length})
  (pj/scale :size :log)))


(deftest
 t240_l1695
 (is
  ((fn
    [pose]
    (and
     (= {:scale {:type :log}} (get-in pose [:mapping :size]))
     (=
      {:type :log}
      (-> pose pj/plan :panels first :layers first :size-scale))))
   v239_l1690)))


(def
 v242_l1717
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/facet :species)))


(deftest
 t243_l1722
 (is
  ((fn [pose] (= :species (get-in pose [:mapping :col]))) v242_l1717)))


(def
 v245_l1729
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :total-bill :tip)
  pj/lay-point
  (pj/facet {:col :smoker, :row :sex})))


(deftest
 t246_l1734
 (is
  ((fn
    [pose]
    (and
     (= :smoker (get-in pose [:mapping :col]))
     (= :sex (get-in pose [:mapping :row]))
     (= 4 (:panels (pj/svg-summary pose)))))
   v245_l1729)))


(def
 v248_l1744
 (->
  iris
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:col :species, :row {:y [:sepal-width :petal-width]}})
  (select-keys [:mapping :facet])
  kind/pprint))


(deftest
 t249_l1751
 (is
  ((fn
    [m]
    (=
     {:mapping {:x :sepal-length, :col :species},
      :facet {:y [:sepal-width :petal-width]}}
     m))
   v248_l1744)))


(def
 v251_l1761
 (->
  (pj/arrange
   [(pj/pose iris :sepal-length :sepal-width)
    (pj/pose iris :petal-length :petal-width)])
  pj/lay-point
  (pj/facet :species)))


(deftest
 t252_l1766
 (is ((fn [pose] (= 6 (:panels (pj/svg-summary pose)))) v251_l1761)))


(def
 v253_l1769
 (->
  (pj/arrange
   [(-> (pj/pose iris :sepal-length :sepal-width) (pj/facet :species))
    (pj/pose iris :petal-length :petal-width)])
  pj/lay-point))


(deftest
 t254_l1774
 (is ((fn [pose] (= 4 (:panels (pj/svg-summary pose)))) v253_l1769)))


(def
 v256_l1784
 (->
  iris
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-width]})
  pose-summary))


(deftest
 t257_l1790
 (is
  ((fn
    [pose]
    (and
     (= {:y [:sepal-width :petal-width]} (:facet pose))
     (nil? (get-in pose [:mapping :col]))
     (= 2 (:panels (pj/svg-summary pose)))))
   v256_l1784)))


(def
 v259_l1810
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})
  (pj/lay-rule-h {:y-intercept 3.0})))


(deftest
 t260_l1815
 (is
  ((fn
    [pose]
    (let
     [layers
      (:layers pose)
      rule
      (some
       (fn*
        [p1__11215#]
        (when (= :rule-h (:layer-type p1__11215#)) p1__11215#))
       layers)]
     (and (some? rule) (= 3.0 (get-in rule [:mapping :y-intercept])))))
   v259_l1810)))


(def
 v262_l1825
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  (pj/lay-rule-h :sepal-length :sepal-width {:y-intercept 3.0})))


(deftest
 t263_l1829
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
        [p1__11216#]
        (mapv :mark (-> p1__11216# :plan :panels first :layers)))
       (:sub-plots (pj/plan pose))))))
   v262_l1825)))


(def
 v265_l1847
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/lay-rule-h :petal-length :petal-width {:y-intercept 3.0})))


(deftest
 t266_l1852
 (is
  ((fn
    [pose]
    (let
     [y-domain
      (fn*
       [p1__11217#]
       (-> p1__11217# pj/plan :panels first :y-domain))
      points
      (-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point)]
     (and
      (= 1 (:panels (pj/svg-summary pose)))
      (= (y-domain points) (y-domain pose))
      (re-find
       #"pj/lay-rule-h names :petal-length on :x and :petal-width on :y, columns the panel does not draw, so they are not read"
       (with-out-str (pj/plan pose))))))
   v265_l1847)))


(def
 v268_l1875
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/options {:theme {:bg "#FFFFFF"}})
  (pj/options {:theme {:grid "#DDDDDD"}})))


(deftest
 t269_l1881
 (is
  ((fn
    [pose]
    (= {:bg "#FFFFFF", :grid "#DDDDDD"} (get-in pose [:opts :theme])))
   v268_l1875)))


(def
 v271_l1886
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
 t272_l1893
 (is
  ((fn [v] (not (re-find #"rgb\(232,232,232\)" (str (pj/plot v)))))
   v271_l1886)))


(def
 v274_l1914
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point
  (pj/lay-smooth :sepal-length :sepal-width {:stat :linear-model})))


(deftest
 t275_l1923
 (is
  ((fn
    [pose]
    (let
     [plan
      (pj/plan pose)
      panel-layer-counts
      (mapv
       (fn*
        [p1__11218#]
        (-> p1__11218# :plan :panels first :layers count))
       (:sub-plots plan))]
     (= [2 1] panel-layer-counts)))
   v274_l1914)))


(def
 v277_l1944
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point))


(deftest
 t278_l1948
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
   v277_l1944)))


(def
 v280_l1981
 (->
  iris
  (pj/arrange
   [{:x :sepal-length, :y :sepal-width}
    {:x :petal-length, :y :petal-width}])
  pj/lay-point))


(deftest
 t281_l1985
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
   v280_l1981)))


(def
 v283_l2001
 (->
  iris
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-point :petal-length :petal-width)))


(deftest
 t284_l2005
 (is
  ((fn
    [pose]
    (and (nil? (:poses pose)) (= 1 (:panels (pj/svg-summary pose)))))
   v283_l2001)))


(def
 v286_l2016
 (->
  iris
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})))


(deftest
 t287_l2021
 (is
  ((fn
    [pose]
    (let
     [plan (pj/plan pose) panel (first (:panels plan))]
     (and (= 1 (count (:panels plan))) (= 2 (count (:layers panel))))))
   v286_l2016)))


(def
 v289_l2037
 (->
  iris
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/facet :species)))


(deftest
 t290_l2042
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
   v289_l2037)))


(def
 v292_l2065
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :displ :hwy)
  (pj/facet :class {:cols 4})))


(deftest
 t293_l2069
 (is
  ((fn
    [pose]
    (and
     (= {:cols 4} (:layout pose))
     (nil? (:poses pose))
     (= 7 (:panels (pj/svg-summary pose)))))
   v292_l2065)))


(def
 v295_l2098
 (def
  l4-shared
  (pj/arrange
   [(-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point)
    (-> iris (pj/pose :sepal-length :petal-width) pj/lay-point)]
   {:share-scales #{:x}})))


(def v296_l2108 l4-shared)


(deftest
 t297_l2110
 (is
  ((fn
    [pose]
    (let
     [x-domains
      (fn
       [p]
       (mapv
        (fn*
         [p1__11219#]
         (get-in p1__11219# [:plan :panels 0 :x-domain]))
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
           (fn* [p1__11220#] (= "setosa" (:species p1__11220#))))
          (pj/pose :sepal-length :sepal-width)
          pj/lay-point)
         (->
          iris
          (tc/select-rows
           (fn* [p1__11221#] (= "virginica" (:species p1__11221#))))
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
         [p1__11222#]
         (get-in p1__11222# [:plan :panels 0 :y-domain]))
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
         [p1__11223#]
         (get-in p1__11223# [:plan :panels 0 :y-domain]))
        (:sub-plots
         (pj/plan
          (pj/arrange
           [(->
             iris
             (tc/select-rows
              (fn* [p1__11224#] (= "setosa" (:species p1__11224#))))
             (pj/lay-histogram :sepal-length))
            (->
             iris
             (tc/select-rows
              (fn* [p1__11225#] (= "virginica" (:species p1__11225#))))
             (pj/lay-histogram :sepal-length))]
           {:share-scales #{:y}}))))))))
   v296_l2108)))


(def
 v299_l2177
 (->
  iris
  (pj/pose {:color :species})
  (pj/facet
   {:col {:x [:sepal-length :sepal-width]},
    :row {:y [:petal-length :petal-width]}})))


(deftest
 t300_l2182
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
   v299_l2177)))


(def
 v302_l2207
 (->
  iris
  (pj/matrix [:sepal-length :sepal-width] [:petal-length :petal-width])
  pj/lay-point))


(deftest
 t303_l2211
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
   v302_l2207)))
