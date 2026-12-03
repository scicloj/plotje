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
         [p1__142081#]
         (parse-double (second (str/split p1__142081# #","))))
        (str/split (:points (second line)) #" ")))
      lines
      (filterv
       (fn*
        [p1__142082#]
        (and
         (vector? p1__142082#)
         (= :polyline (first p1__142082#))
         (< 1 (:stroke-width (second p1__142082#)))))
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
      [p1__142083#]
      (and (vector? p1__142083#) (= :computes (second p1__142083#)))))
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
      (fn* [p1__142084#] (first (get p1__142084# "Stat")))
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


(deftest
 t62_l492
 (is
  ((fn
    [_]
    (let
     [iris
      (rdatasets/datasets-iris)
      scatter
      (pj/pose iris :petal-length :petal-width)
      returned
      (fn
       [pose]
       (->
        pose
        pj/draft
        :layers
        first
        resolve/resolve-draft-layer
        stat/compute-stat
        (dissoc :x-domain :y-domain)
        keys
        set))]
     (and
      (=
       #{:lines}
       (returned (pj/lay-smooth scatter {:stat :linear-model})))
      (=
       #{:lines :ribbons}
       (returned
        (pj/lay-smooth
         scatter
         {:stat :linear-model, :confidence-band true})))
      (= #{:points} (returned (pj/lay-smooth scatter)))
      (=
       #{:points :ribbons}
       (returned (pj/lay-smooth scatter {:confidence-band true})))
      (=
       #{:bins :max-count}
       (returned (pj/lay-histogram iris :petal-length)))
      (=
       #{:bars :points :categories :max-count}
       (returned (pj/lay-bar iris :species)))
      (=
       #{:grid :tiles :fill-range}
       (returned (pj/lay-density-2d scatter))))))
   v59_l431)))


(def
 v64_l521
 (def
  scatter-stat
  (-> resolved-layer (assoc :cfg {}) stat/compute-stat)))


(def v65_l526 (sort (keys scatter-stat)))


(deftest
 t66_l528
 (is ((fn [ks] (= [:points :x-domain :y-domain] ks)) v65_l526)))


(def v68_l537 (count (:points scatter-stat)))


(deftest t69_l539 (is ((fn [n] (= 3 n)) v68_l537)))


(def
 v71_l544
 (->
  scatter-stat
  :points
  first
  (update :xs (fn* [p1__142085#] (vec (take 3 p1__142085#))))
  (update :ys (fn* [p1__142086#] (vec (take 3 p1__142086#))))
  (update :row-indices (fn* [p1__142087#] (vec (take 3 p1__142087#))))))


(deftest
 t72_l551
 (is
  ((fn [g] (and (= "setosa" (:color g)) (= [5.1 4.9 4.7] (:xs g))))
   v71_l544)))


(deftest
 t74_l586
 (is
  ((fn
    [_]
    (let
     [table
      {:n [1 2 3],
       :v [4 5 6],
       :c ["a" "b" "c"],
       :lo [3 4 5],
       :hi [5 6 7]}
      per-row?
      (fn
       [pose]
       (->
        pose
        pj/plan
        :panels
        first
        :layers
        first
        :groups
        first
        (contains? :colors)))]
     (every?
      per-row?
      [(pj/lay-point table :n :v {:color :v})
       (pj/lay-text table :n :v {:color :v, :text :c})
       (pj/lay-bar table :c :v {:color :v})
       (pj/lay-lollipop table :c :v {:color :v})
       (pj/lay-errorbar
        table
        :n
        :v
        {:color :v, :y-min :lo, :y-max :hi})
       (pj/lay-rug table {:x :n, :color :v})
       (pj/lay-interval-h table :lo :c {:color :v, :x-end :hi})
       (pj/lay-segment table :n :v {:color :v, :y-end 0})])))
   v71_l544)))


(def
 v76_l618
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
 t77_l632
 (is
  ((fn
    [[stat-color plan-group]]
    (and
     (= "setosa" stat-color)
     (= "setosa" (:label plan-group))
     (vector? (:color plan-group))))
   v76_l618)))


(def
 v79_l651
 (->
  (rdatasets/datasets-iris)
  (pj/lay-line :sepal-length {:stat :density})))


(deftest
 t80_l654
 (is ((fn [v] (= 1 (:lines (pj/svg-summary v)))) v79_l651)))


(def
 v82_l660
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:stat :summary})))


(deftest
 t83_l663
 (is ((fn [v] (= 3 (:points (pj/svg-summary v)))) v82_l660)))


(def
 v85_l698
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


(deftest t86_l709 (is ((fn [t] (= 22 (count (:row-maps t)))) v85_l698)))


(def
 v88_l714
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})))


(deftest
 t89_l717
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v88_l714)))


(def
 v91_l721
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
 t92_l727
 (is
  ((fn
    [m]
    (and (= :point (:mark m)) (number? (get-in m [:style :opacity]))))
   v91_l721)))


(def
 v94_l754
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


(deftest t95_l765 (is ((fn [t] (= 22 (count (:row-maps t)))) v94_l754)))


(def
 v97_l780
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
 v98_l789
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
 t99_l794
 (is
  ((fn [radii] (= [2.0 8.0] [(first radii) (last radii)])) v98_l789)))


(def
 v101_l910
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
 t102_l920
 (is
  ((fn [m] (and (= :rule-h (:mark m)) (= 3.0 (:y-intercept m))))
   v101_l910)))


(def v104_l948 (mark/mark-clip-region :point))


(deftest
 t105_l950
 (is ((fn* [p1__142088#] (= :drawing-area p1__142088#)) v104_l948)))


(def v106_l952 (mark/mark-clip-region :rug))


(deftest
 t107_l954
 (is ((fn* [p1__142089#] (= :panel-box p1__142089#)) v106_l952)))


(def
 v109_l964
 (defmethod mark/mark-clip-region :margin-glyph [_] :panel-box))


(def v110_l966 (mark/mark-clip-region :margin-glyph))


(deftest
 t111_l968
 (is ((fn* [p1__142090#] (= :panel-box p1__142090#)) v110_l966)))


(def v113_l972 (remove-method mark/mark-clip-region :margin-glyph))


(def
 v114_l974
 (contains? (methods mark/mark-clip-region) :margin-glyph))


(deftest t115_l976 (is (false? v114_l974)))


(def
 v117_l1000
 (def
  my-plan
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   pj/plan)))


(def v118_l1005 (first (pj/plan->plot my-plan :svg {})))


(deftest t119_l1007 (is ((fn [v] (= :svg v)) v118_l1005)))


(def v121_l1011 (def my-figure (pj/plan->plot my-plan :svg {})))


(def v122_l1013 (vector? my-figure))


(deftest t123_l1015 (is ((fn [v] (true? v)) v122_l1013)))


(def v125_l1073 (def my-membrane (pj/plan->membrane my-plan)))


(def v126_l1075 (pj/membrane? my-membrane))


(deftest t127_l1077 (is ((fn [v] (true? v)) v126_l1075)))


(def v128_l1079 (membrane.ui/width my-membrane))


(deftest t129_l1081 (is ((fn [v] (number? v)) v128_l1079)))


(def v130_l1083 (first (pj/membrane->plot my-membrane :svg {})))


(deftest t131_l1085 (is ((fn [v] (= :svg v)) v130_l1083)))


(def
 v133_l1091
 (def
  shortcut-membrane
  (pj/membrane
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})))))


(def v134_l1096 (pj/membrane? shortcut-membrane))


(deftest t135_l1098 (is ((fn [v] (true? v)) v134_l1096)))


(def
 v137_l1141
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
 t138_l1151
 (is ((fn [t] (= 3 (count (:row-maps t)))) v137_l1141)))


(def
 v140_l1167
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
 t141_l1178
 (is ((fn [t] (= 4 (count (:row-maps t)))) v140_l1167)))


(def
 v143_l1190
 (->>
  (methods scicloj.plotje.impl.coord/make-inverse)
  keys
  (filter keyword?)
  (remove #{:default})
  sort
  vec))


(deftest
 t144_l1197
 (is ((fn [ks] (= [:cartesian :fixed :flip] ks)) v143_l1190)))


(def
 v146_l1207
 (-> (rdatasets/datasets-iris) (pj/lay-bar :species) (pj/coord :flip)))


(deftest
 t147_l1211
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (pos? (:polygons s)))))
   v146_l1207)))


(def
 v149_l1225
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
 t150_l1236
 (is ((fn [t] (= 4 (count (:row-maps t)))) v149_l1225)))


(def
 v152_l1244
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
    (fn* [p1__142091#] (mapv :dodge-idx (:groups p1__142091#)))))))


(deftest
 t153_l1255
 (is ((fn [v] (= [:dodge {:n-groups 2} [0 1]] v)) v152_l1244)))


(def
 v155_l1269
 (defmethod
  stat/compute-stat
  :quantile
  [draft-layer]
  {:points [], :x-domain [0 1], :y-domain [0 1]}))


(def
 v156_l1272
 (defmethod
  stat/compute-stat
  [:quantile :doc]
  [_]
  "Quantile regression bands"))


(def v158_l1277 (pj/stat-doc :quantile))


(deftest
 t159_l1279
 (is ((fn [v] (= "Quantile regression bands" v)) v158_l1277)))


(def v161_l1287 (remove-method stat/compute-stat [:quantile :doc]))


(def v162_l1289 (pj/stat-doc :quantile))


(deftest t163_l1291 (is ((fn [v] (= "(no description)" v)) v162_l1289)))


(def v165_l1297 (remove-method stat/compute-stat :quantile))


(def
 v166_l1299
 (count
  (remove
   #{:default}
   (filter keyword? (keys (methods stat/compute-stat))))))


(deftest t167_l1301 (is ((fn [v] (= 11 v)) v166_l1299)))
