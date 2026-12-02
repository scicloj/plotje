(ns
 plotje-book.extensibility-generated-test
 (:require
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.kindly.v4.kind :as kind]
  [tablecloth.api :as tc]
  [tech.v3.datatype :as dtype]
  [tech.v3.datatype.functional :as dfn]
  [clojure.string :as str]
  [scicloj.plotje.api :as pj]
  [scicloj.plotje.layer-type :as layer-type]
  [scicloj.plotje.impl.resolve :as resolve]
  [scicloj.plotje.impl.stat :as stat]
  [scicloj.plotje.impl.extract :as extract]
  [scicloj.plotje.impl.position :as position]
  [scicloj.plotje.render.mark :as mark]
  [scicloj.plotje.render.svg :as svg]
  [scicloj.plotje.impl.render :as render]
  [membrane.ui]
  [clojure.test :refer [deftest is]]))


(def
 v3_l50
 (kind/mermaid
  "\ngraph LR\n  B[\"Pose\"] -->|pj/pose->draft| D[\"Draft\"]\n  D -->|pj/draft->plan| P[\"Plan\"]\n  P -->|pj/plan->membrane| M[\"Membrane\"]\n  M -->|pj/membrane->plot| F[\"Plot\"]\n  P -.->|pj/plan->plot| F\n  style B fill:#d1c4e9\n  style D fill:#e8f5e9\n  style P fill:#fff3e0\n  style M fill:#e3f2fd\n  style F fill:#fce4ec\n"))


(def
 v5_l84
 (kind/table
  {:column-names ["Dispatch value" "What it does"],
   :row-maps
   (->>
    (methods stat/compute-stat)
    keys
    (filter keyword?)
    (remove #{:default})
    sort
    (mapv
     (fn
      [k]
      {"Dispatch value" (kind/code (pr-str k)),
       "What it does" (pj/stat-doc k)})))}))


(deftest t6_l95 (is ((fn [t] (= 11 (count (:row-maps t)))) v5_l84)))


(def
 v8_l112
 (defmethod
  stat/compute-stat
  :running-max
  [{:keys [data x y group]}]
  (let
   [subsets
    (if
     (seq group)
     (vals (tc/group-by data group {:result-type :as-map}))
     [data])
    points
    (mapv
     (fn
      [ds]
      (cond->
       {:xs (ds x), :ys (dfn/cummax (ds y))}
       (seq group)
       (assoc :color (first (ds (first group))))))
     subsets)
    all-xs
    (dtype/concat-buffers (map :xs points))
    all-ys
    (dtype/concat-buffers (map :ys points))]
   {:points points,
    :x-domain [(dfn/reduce-min all-xs) (dfn/reduce-max all-xs)],
    :y-domain [(dfn/reduce-min all-ys) (dfn/reduce-max all-ys)]})))


(def
 v9_l130
 (defmethod
  stat/compute-stat
  [:running-max :doc]
  [_]
  "Running maximum -- the largest y seen so far"))


(def
 v11_l140
 (def
  rainfall
  {:month [1 2 3 4 5 6 7 8 9 10 11 12],
   :rain [42 30 55 20 61 48 35 70 25 58 44 66]}))


(def
 v12_l144
 (->
  rainfall
  (pj/lay-point :month :rain {:color "#bbbbbb"})
  (pj/lay-line :month :rain {:stat :running-max})
  (pj/options {:title "Rainfall and its running maximum"})
  pj/plot))


(deftest
 t13_l150
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 12 (:points s)) (= 1 (:lines s)))))
   v12_l144)))


(def
 v15_l157
 (->
  {:month (concat (range 1 13) (range 1 13)),
   :rain
   [42
    30
    55
    20
    61
    48
    35
    70
    25
    58
    44
    66
    10
    33
    21
    40
    18
    52
    29
    47
    60
    22
    38
    55],
   :city (concat (repeat 12 "north") (repeat 12 "south"))}
  (pj/lay-line :month :rain {:stat :running-max, :color :city})
  (pj/options {:title "Running maximum per city"})
  pj/plot))


(deftest
 t16_l165
 (is ((fn [v] (= 2 (:lines (pj/svg-summary v)))) v15_l157)))


(def
 v18_l171
 (->
  rainfall
  (assoc
   :half
   (concat (repeat 6 "January to June") (repeat 6 "July to December")))
  (pj/lay-line :month :rain {:stat :running-max})
  (pj/facet :half)
  pj/plot))


(deftest
 t19_l178
 (is
  ((fn
    [v]
    (let
     [ys
      (fn
       [line]
       (mapv
        (fn*
         [p1__115388#]
         (parse-double (second (str/split p1__115388# #","))))
        (str/split (:points (second line)) #" ")))
      lines
      (filterv
       (fn*
        [p1__115389#]
        (and
         (vector? p1__115389#)
         (= :polyline (first p1__115389#))
         (< 1 (:stroke-width (second p1__115389#)))))
       (tree-seq vector? seq v))]
     (and
      (= 2 (:panels (pj/svg-summary v)))
      (= 2 (count lines))
      (> (first (ys (second lines))) (peek (ys (first lines)))))))
   v18_l171)))


(def
 v21_l199
 (do
  (remove-method stat/compute-stat :running-max)
  (remove-method stat/compute-stat [:running-max :doc])
  (contains? (methods stat/compute-stat) :running-max)))


(deftest t22_l203 (is (false? v21_l199)))


(def v24_l219 (stat/computes {:stat :bin}))


(deftest t25_l221 (is ((fn [m] (= {:y :count} m)) v24_l219)))


(def v27_l227 (stat/computes {:stat :bin, :normalize :density}))


(deftest t28_l229 (is ((fn [m] (= {:y :density} m)) v27_l227)))


(def v30_l234 (stat/computes {:stat :loess}))


(deftest t31_l236 (is (nil? v30_l234)))


(def
 v33_l241
 (kind/table
  {:column-names ["Stat" "Computes"],
   :row-maps
   (->>
    (methods stat/compute-stat)
    keys
    (filter
     (fn*
      [p1__115390#]
      (and (vector? p1__115390#) (= :computes (second p1__115390#)))))
    (map first)
    sort
    (mapv
     (fn
      [k]
      {"Stat" (kind/code (pr-str k)),
       "Computes" (kind/code (pr-str (stat/computes {:stat k})))})))}))


(deftest
 t34_l252
 (is
  ((fn
    [t]
    (=
     [":bin" ":count" ":density"]
     (mapv
      (fn* [p1__115391#] (first (get p1__115391# "Stat")))
      (:row-maps t))))
   v33_l241)))


(def
 v36_l285
 (defn
  mark-and-stat
  "The mark and stat a pose's first layer resolves to."
  [pose]
  (->
   pose
   pj/draft
   :layers
   first
   resolve/resolve-draft-layer
   (select-keys [:mark :stat]))))


(def v38_l298 (layer-type/lookup :histogram))


(deftest t39_l300 (is ((fn [m] (= :bin (:stat m))) v38_l298)))


(def v41_l305 (layer-type/lookup :bar))


(deftest
 t42_l307
 (is ((fn [m] (and (= :rect (:mark m)) (nil? (:stat m)))) v41_l305)))


(def
 v44_l314
 {"lay-bar with x only"
  (mark-and-stat (-> (rdatasets/datasets-iris) (pj/lay-bar :species))),
  "lay-bar with x and y"
  (mark-and-stat
   (->
    {:city ["north" "south"], :rain [42 30]}
    (pj/lay-bar :city :rain)))})


(deftest
 t45_l319
 (is
  ((fn
    [m]
    (=
     {"lay-bar with x only" {:mark :rect, :stat :count},
      "lay-bar with x and y" {:mark :rect, :stat :identity}}
     m))
   v44_l314)))


(def
 v47_l331
 {"categorical x, numerical y"
  (mark-and-stat
   (-> (rdatasets/datasets-iris) (pj/pose :species :sepal-width))),
  "numerical x, numerical y"
  (mark-and-stat
   (->
    (rdatasets/datasets-iris)
    (pj/pose :sepal-length :sepal-width))),
  "categorical x only"
  (mark-and-stat (-> (rdatasets/datasets-iris) (pj/pose :species))),
  "numerical x only"
  (mark-and-stat
   (-> (rdatasets/datasets-iris) (pj/pose :sepal-length)))})


(deftest
 t48_l340
 (is
  ((fn
    [m]
    (=
     {"categorical x, numerical y" {:mark :boxplot, :stat :boxplot},
      "numerical x, numerical y" {:mark :point, :stat :identity},
      "categorical x only" {:mark :rect, :stat :count},
      "numerical x only" {:mark :bar, :stat :bin}}
     m))
   v47_l331)))


(def v50_l364 (layer-type/lookup :point))


(deftest t51_l366 (is ((fn [m] (= :identity (:stat m))) v50_l364)))


(def
 v53_l398
 (def
  grouped-scatter
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species}))))


(def v54_l402 (-> grouped-scatter pj/plot pj/svg-summary :points))


(deftest t55_l407 (is ((fn [n] (= 150 n)) v54_l402)))


(def
 v57_l421
 (def
  resolved-layer
  (->
   grouped-scatter
   pj/draft
   :layers
   first
   resolve/resolve-draft-layer)))


(def
 v59_l431
 (->
  resolved-layer
  (select-keys
   [:x :y :x-type :y-type :group :color :size :alpha :fixed-color])))


(deftest
 t60_l434
 (is
  ((fn
    [m]
    (=
     {:y :sepal-width,
      :group [:species],
      :color :species,
      :fixed-color nil,
      :size nil,
      :alpha nil,
      :x :sepal-length,
      :x-type :numerical,
      :y-type :numerical}
     m))
   v59_l431)))


(def
 v62_l492
 (def
  scatter-stat
  (-> resolved-layer (assoc :cfg {}) stat/compute-stat)))


(def v63_l497 (sort (keys scatter-stat)))


(deftest
 t64_l499
 (is ((fn [ks] (= [:points :x-domain :y-domain] ks)) v63_l497)))


(def v66_l508 (count (:points scatter-stat)))


(deftest t67_l510 (is ((fn [n] (= 3 n)) v66_l508)))


(def
 v69_l515
 (->
  scatter-stat
  :points
  first
  (update :xs (fn* [p1__115392#] (vec (take 3 p1__115392#))))
  (update :ys (fn* [p1__115393#] (vec (take 3 p1__115393#))))
  (update :row-indices (fn* [p1__115394#] (vec (take 3 p1__115394#))))))


(deftest
 t70_l522
 (is
  ((fn [g] (and (= "setosa" (:color g)) (= [5.1 4.9 4.7] (:xs g))))
   v69_l515)))


(def
 v72_l565
 [(-> scatter-stat :points first :color)
  (->
   grouped-scatter
   pj/plan
   :panels
   first
   :layers
   first
   :groups
   first
   (select-keys [:color :label]))])


(deftest
 t73_l579
 (is
  ((fn
    [[stat-color plan-group]]
    (and
     (= "setosa" stat-color)
     (= "setosa" (:label plan-group))
     (vector? (:color plan-group))))
   v72_l565)))


(def
 v75_l598
 (->
  (rdatasets/datasets-iris)
  (pj/lay-line :sepal-length {:stat :density})))


(deftest
 t76_l601
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v75_l598)))


(def
 v78_l607
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:stat :summary})))


(deftest
 t79_l610
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v78_l607)))


(def
 v81_l645
 (kind/table
  {:column-names ["Dispatch value" "Output"],
   :row-maps
   (->>
    (methods extract/extract-layer)
    keys
    (filter keyword?)
    (remove #{:default})
    sort
    (mapv
     (fn
      [k]
      {"Dispatch value" (kind/code (pr-str k)),
       "Output" (pj/mark-doc k)})))}))


(deftest t82_l656 (is ((fn [t] (= 22 (count (:row-maps t)))) v81_l645)))


(def
 v84_l661
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})))


(deftest
 t85_l664
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v84_l661)))


(def
 v87_l668
 (let
  [s
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    pj/plan)
   layer
   (first (:layers (first (:panels s))))]
  layer))


(deftest
 t88_l674
 (is
  ((fn
    [m]
    (and (= :point (:mark m)) (number? (get-in m [:style :opacity]))))
   v87_l668)))


(def
 v90_l701
 (kind/table
  {:column-names ["Dispatch value" "Membrane output"],
   :row-maps
   (->>
    (methods mark/layer->membrane)
    keys
    (filter keyword?)
    (remove #{:default})
    sort
    (mapv
     (fn
      [k]
      {"Dispatch value" (kind/code (pr-str k)),
       "Membrane output" (pj/membrane-mark-doc k)})))}))


(deftest t91_l712 (is ((fn [t] (= 22 (count (:row-maps t)))) v90_l701)))


(def
 v93_l727
 (def
  bubble-layer
  (->
   {:x [1 2 3], :y [1 2 3], :n [1 4 9]}
   (pj/lay-point :x :y {:size :n})
   pj/plan
   :panels
   first
   :layers
   first)))


(def
 v94_l736
 (let
  [groups
   (:groups bubble-layer)
   radius-of
   (layer-type/aesthetic-magnitude-fn
    bubble-layer
    :size
    (keep :sizes groups))]
  (mapv radius-of [1 4 9])))


(deftest
 t95_l741
 (is
  ((fn [radii] (= [2.0 8.0] [(first radii) (last radii)])) v94_l736)))


(def
 v97_l857
 (let
  [layer
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/lay-rule-h {:y-intercept 3.0})
    pj/plan
    :panels
    first
    :layers
    last)]
  layer))


(deftest
 t98_l867
 (is
  ((fn [m] (and (= :rule-h (:mark m)) (= 3.0 (:y-intercept m))))
   v97_l857)))


(def v100_l895 (mark/mark-clip-region :point))


(deftest
 t101_l897
 (is ((fn* [p1__115395#] (= :drawing-area p1__115395#)) v100_l895)))


(def v102_l899 (mark/mark-clip-region :rug))


(deftest
 t103_l901
 (is ((fn* [p1__115396#] (= :panel-box p1__115396#)) v102_l899)))


(def
 v105_l911
 (defmethod mark/mark-clip-region :margin-glyph [_] :panel-box))


(def v106_l913 (mark/mark-clip-region :margin-glyph))


(deftest
 t107_l915
 (is ((fn* [p1__115397#] (= :panel-box p1__115397#)) v106_l913)))


(def v109_l919 (remove-method mark/mark-clip-region :margin-glyph))


(def
 v110_l921
 (contains? (methods mark/mark-clip-region) :margin-glyph))


(deftest t111_l923 (is (false? v110_l921)))


(def
 v113_l947
 (def
  my-plan
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   pj/plan)))


(def v114_l952 (first (pj/plan->plot my-plan :svg {})))


(deftest t115_l954 (is ((fn [v] (= :svg v)) v114_l952)))


(def v117_l958 (def my-figure (pj/plan->plot my-plan :svg {})))


(def v118_l960 (vector? my-figure))


(deftest t119_l962 (is ((fn [v] (true? v)) v118_l960)))


(def v121_l1020 (def my-membrane (pj/plan->membrane my-plan)))


(def v122_l1022 (pj/membrane? my-membrane))


(deftest t123_l1024 (is ((fn [v] (true? v)) v122_l1022)))


(def v124_l1026 (membrane.ui/width my-membrane))


(deftest t125_l1028 (is ((fn [v] (number? v)) v124_l1026)))


(def v126_l1030 (first (pj/membrane->plot my-membrane :svg {})))


(deftest t127_l1032 (is ((fn [v] (= :svg v)) v126_l1030)))


(def
 v129_l1038
 (def
  shortcut-membrane
  (pj/membrane
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})))))


(def v130_l1043 (pj/membrane? shortcut-membrane))


(deftest t131_l1045 (is ((fn [v] (true? v)) v130_l1043)))


(def
 v133_l1088
 (kind/table
  {:column-names ["Dispatch value" "Scale type"],
   :row-maps
   (->>
    (methods scicloj.plotje.impl.scale/make-scale)
    keys
    (filter keyword?)
    sort
    (mapv
     (fn
      [k]
      {"Dispatch value" (kind/code (pr-str k)),
       "Scale type" (pj/scale-doc k)})))}))


(deftest
 t134_l1098
 (is ((fn [t] (= 3 (count (:row-maps t)))) v133_l1088)))


(def
 v136_l1114
 (kind/table
  {:column-names ["Dispatch value" "Behavior"],
   :row-maps
   (->>
    (methods scicloj.plotje.impl.coord/make-coord)
    keys
    (filter keyword?)
    (remove #{:default})
    sort
    (mapv
     (fn
      [k]
      {"Dispatch value" (kind/code (pr-str k)),
       "Behavior" (pj/coord-doc k)})))}))


(deftest
 t137_l1125
 (is ((fn [t] (= 4 (count (:row-maps t)))) v136_l1114)))


(def
 v139_l1137
 (->>
  (methods scicloj.plotje.impl.coord/make-inverse)
  keys
  (filter keyword?)
  (remove #{:default})
  sort
  vec))


(deftest
 t140_l1144
 (is ((fn [ks] (= [:cartesian :fixed :flip] ks)) v139_l1137)))


(def
 v142_l1154
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t143_l1158
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v142_l1154)))


(def
 v145_l1172
 (kind/table
  {:column-names ["Dispatch value" "What it does"],
   :row-maps
   (->>
    (methods position/apply-position)
    keys
    (filter keyword?)
    (remove #{:default})
    sort
    (mapv
     (fn
      [k]
      {"Dispatch value" (kind/code (pr-str k)),
       "What it does" (pj/position-doc k)})))}))


(deftest
 t146_l1183
 (is ((fn [t] (= 4 (count (:row-maps t)))) v145_l1172)))


(def
 v148_l1191
 (->
  {:site ["north" "north" "south" "south"],
   :yield [3 5 4 6],
   :year ["2024" "2025" "2024" "2025"]}
  (pj/lay-point :site :yield {:color :year, :position :dodge})
  pj/plan
  :panels
  first
  :layers
  first
  ((juxt
    :position
    :dodge-ctx
    (fn* [p1__115398#] (mapv :dodge-idx (:groups p1__115398#)))))))


(deftest
 t149_l1202
 (is ((fn [v] (= [:dodge {:n-groups 2} [0 1]] v)) v148_l1191)))


(def
 v151_l1216
 (defmethod
  stat/compute-stat
  :quantile
  [draft-layer]
  {:points [], :x-domain [0 1], :y-domain [0 1]}))


(def
 v152_l1219
 (defmethod
  stat/compute-stat
  [:quantile :doc]
  [_]
  "Quantile regression bands"))


(def v154_l1224 (pj/stat-doc :quantile))


(deftest
 t155_l1226
 (is ((fn [v] (= "Quantile regression bands" v)) v154_l1224)))


(def v157_l1234 (remove-method stat/compute-stat [:quantile :doc]))


(def v158_l1236 (pj/stat-doc :quantile))


(deftest t159_l1238 (is ((fn [v] (= "(no description)" v)) v158_l1236)))


(def v161_l1244 (remove-method stat/compute-stat :quantile))


(def
 v162_l1246
 (count
  (remove
   #{:default}
   (filter keyword? (keys (methods stat/compute-stat))))))


(deftest t163_l1248 (is ((fn [v] (= 11 v)) v162_l1246)))
