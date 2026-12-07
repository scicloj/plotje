(ns
 plotje-book.configuration-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v3_l31
 (defn
  base-plot
  []
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species}))))


(def v5_l40 (pj/config))


(deftest
 t6_l42
 (is
  ((fn
    [cfg]
    (and
     (map? cfg)
     (= 600 (:width cfg))
     (= 400 (:height cfg))
     (= 10 (:margin cfg))
     (map? (:theme cfg))))
   v5_l40)))


(def
 v8_l54
 (def
  category-order
  ["Layout"
   "Theme"
   "Typography"
   "Points"
   "Bars & Lines"
   "Rules & Bands"
   "Ticks"
   "Statistics"
   "Labels"
   "Behavior"
   "Color"
   "Interaction"
   "Output"]))


(def
 v9_l59
 (kind/table
  {:column-names ["Key" "Default" "Category" "Description"],
   :row-maps
   (let
    [cfg (pj/config)]
    (->>
     pj/config-key-docs
     (sort-by
      (fn [[k [cat]]] [(.indexOf category-order cat) (name k)]))
     (mapv
      (fn
       [[k [cat desc]]]
       {"Key" (kind/code (pr-str k)),
        "Default" (kind/code (pr-str (get cfg k))),
        "Category" cat,
        "Description" desc}))))}))


(deftest t10_l72 (is ((fn [t] (= 46 (count (:row-maps t)))) v9_l59)))


(deftest
 t12_l80
 (is
  ((fn
    [_]
    (let
     [printed
      (with-out-str
       (pj/plan (pj/options (base-plot) {:panel-size 200})))]
     (and
      (clojure.string/includes? printed ":panel-size")
      (clojure.string/includes? printed ":panel-width")
      (clojure.string/includes?
       (with-out-str
        (pj/with-config {:margin-multi 20} (pj/plan (base-plot))))
       ":margin-multi is retired"))))
   v9_l59)))


(def
 v14_l100
 (kind/table
  {:column-names ["Key" "Category" "Description"],
   :row-maps
   (->>
    pj/plot-option-docs
    (sort-by (fn [[k [cat]]] [cat (name k)]))
    (mapv
     (fn
      [[k [cat desc]]]
      {"Key" (kind/code (pr-str k)),
       "Category" cat,
       "Description" desc})))}))


(deftest t15_l110 (is ((fn [t] (= 16 (count (:row-maps t)))) v14_l100)))


(def v17_l120 (select-keys (pj/config) [:width :height]))


(deftest
 t18_l122
 (is ((fn [m] (= {:width 600, :height 400} m)) v17_l120)))


(def v19_l124 (-> (base-plot) (pj/options {:width 900, :height 250})))


(deftest
 t20_l127
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (> (:width s) 800))))
   v19_l124)))


(def v22_l137 (-> (base-plot) (pj/options {:theme {:bg "#FFFFFF"}})))


(deftest
 t23_l140
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v22_l137)))


(def v25_l146 (-> (base-plot) (pj/options {:color-values :dark2})))


(deftest
 t26_l149
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 150 (:points s)))) v25_l146)))


(def v28_l166 (pj/set-config! {:width 800}))


(def v29_l168 (select-keys (pj/config) [:width :height]))


(deftest
 t30_l170
 (is ((fn [m] (= {:width 800, :height 400} m)) v29_l168)))


(def v31_l172 (-> (base-plot) pj/plot))


(deftest
 t32_l175
 (is ((fn [v] (= 800 (:width (pj/svg-summary v)))) v31_l172)))


(def
 v34_l180
 (->
  (rdatasets/datasets-iris)
  (pj/matrix [:sepal-length :sepal-width])
  pj/plot))


(deftest
 t35_l184
 (is ((fn [v] (= 800 (:width (pj/svg-summary v)))) v34_l180)))


(def v37_l188 (pj/set-config! nil))


(def v38_l190 (select-keys (pj/config) [:width :height]))


(deftest
 t39_l192
 (is ((fn [m] (= {:width 600, :height 400} m)) v38_l190)))


(def
 v41_l208
 (pj/with-config
  {:theme {:bg "#1a1a2e", :grid "#16213e", :font-size 8}}
  (->
   (base-plot)
   (pj/options {:title "Dark Theme via with-config"})
   pj/plot)))


(deftest
 t42_l213
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (boolean (re-find #"rgb\(26,26,46\)" (str v)))))
   v41_l208)))


(def
 v44_l222
 (pj/with-config
  {:theme {:bg "#1a1a2e", :grid "#16213e", :font-size 8}}
  (->
   (base-plot)
   (pj/options {:title "Default theme: shown outside the body"}))))


(deftest
 t45_l226
 (is
  ((fn [v] (not (re-find #"rgb\(26,26,46\)" (str (pj/plot v)))))
   v44_l222)))


(def
 v47_l233
 (pj/with-config
  {:theme {:bg "#F5F5DC"}}
  (->
   (base-plot)
   (pj/options {:title "Partial Theme Override"})
   pj/plot)))


(deftest
 t48_l238
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (boolean (re-find #"rgb\(245,245,220\)" (str v)))))
   v47_l233)))


(def v50_l246 (:theme (pj/config)))


(deftest t51_l248 (is ((fn [t] (= "#E8E8E8" (:bg t))) v50_l246)))


(def v53_l264 (:point-radius (pj/config)))


(deftest t54_l266 (is ((fn [v] (= 3.0 v)) v53_l264)))


(def
 v56_l270
 (pj/set-config! {:width 800, :height 350, :point-radius 5.0}))


(def
 v58_l276
 (def
  precedence-plot
  (pj/with-config
   {:width 1200, :height 500}
   (pj/plot (-> (base-plot) (pj/options {:width 900}))))))


(def v59_l283 precedence-plot)


(deftest
 t60_l285
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 150 (:points s))
      (= 900.0 (double (:width s)))
      (= 500.0 (double (:height s))))))
   v59_l283)))


(def
 v62_l299
 (def
  precedence-point-radius
  (pj/with-config
   {:width 1200, :height 500}
   (:point-radius (pj/config)))))


(def v63_l303 precedence-point-radius)


(deftest t64_l305 (is ((fn [v] (= 5.0 v)) v63_l303)))


(def v66_l309 (pj/set-config! nil))


(def v67_l311 (select-keys (pj/config) [:width :height :point-radius]))


(deftest
 t68_l313
 (is
  ((fn [m] (= {:width 600, :height 400, :point-radius 3.0} m))
   v67_l311)))


(def v70_l351 (set (keys (:theme (pj/config)))))


(deftest
 t71_l353
 (is ((fn [s] (= #{:font-size :grid :bg} s)) v70_l351)))


(def
 v73_l357
 (with-out-str
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/options {:theme {:border true}}))))


(deftest
 t74_l362
 (is
  ((fn [out] (re-find #":theme does not recognize \[:border\]" out))
   v73_l357)))


(def
 v76_l372
 (-> (base-plot) (pj/options {:theme {:bg "#F5F5DC"}}) pj/plot))


(deftest
 t77_l376
 (is
  ((fn
    [v]
    (let
     [s (str v)]
     (and
      (clojure.string/includes? s "rgb(245,245,220)")
      (clojure.string/includes? s "rgb(245,245,245)"))))
   v76_l372)))


(def
 v79_l386
 (->
  (base-plot)
  (pj/options
   {:title "Full Dark Theme",
    :theme {:bg "#2d2d2d", :grid "#444444", :font-size 10}})
  pj/plot))


(deftest
 t80_l391
 (is
  ((fn
    [v]
    (let [s (str v)] (clojure.string/includes? s "rgb(45,45,45)")))
   v79_l386)))


(def
 v82_l401
 (pj/arrange
  [(->
    (base-plot)
    (pj/options
     {:title "Light",
      :theme {:bg "#FFFFFF", :grid "#EEEEEE", :font-size 8}}))
   (->
    (base-plot)
    (pj/options
     {:title "Dark",
      :theme {:bg "#2d2d2d", :grid "#444444", :font-size 8}}))]))


(deftest
 t83_l409
 (is
  ((fn
    [v]
    (and (pj/pose? v) (= 2 (count (:poses (first (:poses v)))))))
   v82_l401)))


(def v85_l437 (-> (base-plot) (pj/options {:color-values :tableau-10})))


(deftest
 t86_l440
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v85_l437)))


(def
 v88_l445
 (->
  (base-plot)
  (pj/options {:color-values ["#E74C3C" "#3498DB" "#2ECC71"]})))


(deftest
 t89_l448
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v88_l445)))


(def
 v91_l453
 (->
  (base-plot)
  (pj/options
   {:color-values
    {"setosa" "#FF6B6B",
     "versicolor" "#4ECDC4",
     "virginica" "#45B7D1"}})))


(deftest
 t92_l458
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v91_l453)))


(def v94_l463 (pj/set-config! {:color-values :pastel1}))


(def v95_l465 (-> (base-plot) pj/plot))


(deftest
 t96_l468
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (contains? (:colors (pj/svg-summary v)) "rgb(251,180,174)")))
   v95_l465)))


(def v97_l474 (pj/set-config! nil))


(def
 v99_l478
 (pj/with-config {:color-values :accent} (-> (base-plot) pj/plot)))


(deftest
 t100_l482
 (is
  ((fn
    [v]
    (and
     (= 150 (:points (pj/svg-summary v)))
     (not=
      (:colors (pj/svg-summary v))
      (:colors (pj/svg-summary (base-plot))))))
   v99_l478)))


(def
 v102_l498
 (->
  {:x (range 50), :y (range 50), :c (range 50)}
  (pj/lay-point :x :y {:color :c})))


(deftest
 t103_l501
 (is ((fn [v] (= 50 (:points (pj/svg-summary v)))) v102_l498)))


(def
 v105_l507
 (->
  {:x (range 50), :y (range 50), :c (range 50)}
  (pj/lay-point :x :y {:color :c})
  (pj/options {:color-range :inferno})))


(deftest
 t106_l511
 (is
  ((fn
    [v]
    (let
     [leg
      (:legend
       (pj/plan
        (->
         {:x (range 50), :y (range 50), :c (range 50)}
         (pj/lay-point :x :y {:color :c})
         (pj/options {:color-range :inferno}))))]
     (and
      (= 50 (:points (pj/svg-summary v)))
      (= :inferno (:color-range leg))
      (= :continuous (:type leg)))))
   v105_l507)))


(def
 v108_l522
 (pj/with-config
  {:color-range :plasma}
  (->
   {:x (range 50), :y (range 50), :c (range 50)}
   (pj/lay-point :x :y {:color :c})
   pj/plot)))


(deftest
 t109_l527
 (is
  ((fn
    [v]
    (and
     (= 50 (:points (pj/svg-summary v)))
     (not=
      (:colors (pj/svg-summary v))
      (:colors
       (pj/svg-summary
        (->
         {:x (range 50), :y (range 50), :c (range 50)}
         (pj/lay-point :x :y {:color :c})))))))
   v108_l522)))


(def v111_l556 (-> (base-plot) pj/plan pj/valid-plan?))


(deftest t112_l560 (is (true? v111_l556)))


(def v114_l564 (base-plot))


(deftest
 t115_l566
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v114_l564)))


(def v117_l575 (def good-plan (pj/plan (base-plot) {:validate false})))


(def v118_l577 (pj/valid-plan? good-plan))


(deftest t119_l579 (is ((fn [v] (true? v)) v118_l577)))


(def v121_l584 (def bad-plan (assoc good-plan :width "not-a-number")))


(def v122_l586 (pj/valid-plan? bad-plan))


(deftest t123_l588 (is ((fn [v] (false? v)) v122_l586)))


(def
 v125_l595
 (->
  (pj/explain-plan bad-plan)
  :errors
  first
  (select-keys [:in :value])))


(deftest
 t126_l600
 (is
  ((fn [m] (and (= [:width] (:in m)) (= "not-a-number" (:value m))))
   v125_l595)))


(def
 v128_l620
 (-> (base-plot) (pj/plan {:validate false}) pj/valid-plan?))


(deftest t129_l624 (is (true? v128_l620)))


(deftest
 t131_l647
 (is
  ((fn
    [_]
    (let
     [table {:a [1 2], :b [3 4]}]
     (and
      (re-find
       #"ignores :strict"
       (with-out-str
        (->
         table
         (pj/pose :a :b)
         (pj/options {:strict true})
         (pj/lay-point {:not-a-key 1})
         pj/plot)))
      (try
       (pj/with-config
        {:strict true}
        (pj/lay-point table :a :b {:not-a-key 1}))
       false
       (catch clojure.lang.ExceptionInfo _ true)))))
   v128_l620)))


(def
 v133_l665
 (pj/with-config
  {:strict false}
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/options {:nonsense-key 42})
   pj/plot)))


(deftest
 t134_l671
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v133_l665)))


(def
 v136_l679
 (with-out-str
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width)
   (pj/options
    {:x_label "Length", :annotation-stroke "#0000ff", :alpha 0.5}))))


(deftest
 t137_l684
 (is
  ((fn
    [out]
    (and
     (re-find #"Did you mean :x-label for :x_label\?" out)
     (re-find #":annotation-stroke was renamed to :rule-color" out)
     (re-find #"Mappings belong in pj/pose" out)))
   v136_l679)))


(def
 v139_l692
 (pj/with-config
  {:strict true}
  (try
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/options {:nonsense-key 42})
    pj/plot)
   (catch Exception e (.getMessage e)))))


(deftest
 t140_l700
 (is
  ((fn
    [msg]
    (and
     (string? msg)
     (re-find #"does not recognize" msg)
     (pj/with-config
      {:strict true}
      (every?
       (fn
        [build]
        (try
         (build)
         false
         (catch
          Exception
          e
          (re-find #"does not recognize" (ex-message e)))))
       [(fn*
         []
         (pj/pose
          (rdatasets/datasets-iris)
          :sepal-length
          :sepal-width
          {:nonsense-key 42}))
        (fn*
         []
         (pj/lay-point
          (rdatasets/datasets-iris)
          :sepal-length
          :sepal-width
          {:nonsense-key 42}))
        (fn* [] (pj/facet (base-plot) :species {:nonsense-key 42}))
        (fn* [] (pj/arrange [(base-plot)] {:nonsense-key 42}))
        (fn* [] (pj/plot (base-plot) {:nonsense-key 42}))]))))
   v139_l692)))
