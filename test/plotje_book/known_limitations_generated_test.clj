(ns
 plotje-book.known-limitations-generated-test
 (:require
  [scicloj.plotje.api :as pj]
  [scicloj.kindly.v4.kind :as kind]
  [clojure.test :refer [deftest is]]))


(def v3_l126 (select-keys (pj/config) [:width :height :domain-padding]))


(deftest
 t4_l128
 (is
  ((fn [m] (= {:width 600, :height 400, :domain-padding 0.05} m))
   v3_l126)))


(deftest
 t5_l131
 (is
  ((fn
    [_]
    (let
     [curves
      (->
       {:a [1 2 3 4 5 6], :b [2 4 3 6 5 8]}
       (pj/lay-point :a :b)
       (pj/lay-smooth {:stat :linear-model})
       (pj/lay-smooth {:stat :loess}))]
     (and
      (= 2 (:lines (pj/svg-summary curves)))
      (= #{"none" "rgb(51,51,51)"} (:colors (pj/svg-summary curves)))
      (nil? (:legend (pj/plan curves))))))
   v3_l126)))


(deftest
 t6_l146
 (is
  ((fn
    [_]
    (let
     [bars
      (->
       {:category ["A" "B" "C"], :value [9 5 1]}
       (pj/lay-bar :category :value)
       (pj/coord :flip))
      heights
      (fn
       [pose]
       (let
        [panel (-> pose pj/frames :panels first)]
        (mapv
         (fn* [p1__11196#] (second (pj/to-drawing panel p1__11196# 1)))
         ["A" "B" "C"])))]
     (and
      (apply > (heights bars))
      (apply < (heights (pj/scale bars :x {:domain ["C" "B" "A"]}))))))
   v3_l126)))


(deftest
 t7_l163
 (is
  ((fn
    [_]
    (let
     [data
      {:a [1 2], :b [1 2]}
      domain
      (fn [k pose] (-> pose pj/plan :panels first k))
      points
      (pj/lay-point data :a :b)
      label
      {:text {:value "a label much longer than the room beside it"}}
      labelled
      (pj/lay-text data :a :b label)]
     (and
      (=
       (domain :x-domain points)
       (domain :x-domain (pj/lay-point data :a :b {:size 60})))
      (=
       (domain :y-domain (pj/lay-rug points))
       (domain :y-domain (pj/lay-rug points {:length 300})))
      (<
       (second (domain :x-domain points))
       (second (domain :x-domain labelled)))
      (=
       (domain :x-domain points)
       (domain
        :x-domain
        (pj/options labelled {:fit-text-domain false}))))))
   v3_l126)))


(deftest
 t8_l186
 (is
  ((fn
    [_]
    (every?
     (fn
      [lay]
      (re-find
       #"requires a categorical column"
       (try
        (pj/plan (lay {:a [1 2 3], :b [1 2 3]} :a :b))
        ""
        (catch Exception e (ex-message e)))))
     [pj/lay-boxplot pj/lay-violin]))
   v3_l126)))


(deftest
 t9_l195
 (is
  ((fn
    [_]
    (and
     (contains? pj/layer-mapping-docs :arrow)
     (re-find
      #"Layer settings of \[:segment\] belong in that layer's mapping: \[:arrow\]"
      (with-out-str
       (pj/lay-line {:a [1 2], :b [1 2]} :a :b {:arrow :end})))))
   v3_l126)))


(deftest
 t10_l203
 (is
  ((fn
    [_]
    (re-find
     #":in must be one of \[:data :drawing-area\]"
     (try
      (pj/plan
       (pj/lay-text {:a [1], :b [1]} :a :b {:text "n", :in :canvas}))
      ""
      (catch Exception e (ex-message e)))))
   v3_l126)))


(deftest
 t11_l210
 (is
  ((fn
    [_]
    (let
     [data
      {:a [1 2 3 4], :b [2 1 4 3], :g ["p" "p" "q" "q"]}
      points
      (pj/lay-point data :a :b {:color :g})
      message
      (fn [f] (try (f) "" (catch Exception e (ex-message e))))
      layers
      (fn
       [pose]
       (mapv
        (fn*
         [p1__11197#]
         (-> p1__11197# :plan :panels first :layers first))
        (:sub-plots (pj/plan pose))))]
     (and
      (re-find
       #"on :top or :right"
       (message (fn* [] (pj/marginal points :bottom))))
      (re-find
       #"on :top or :right"
       (message (fn* [] (pj/marginal points :left))))
      (re-find
       #"takes a leaf pose"
       (message
        (fn* [] (pj/marginal (pj/marginal points :top) :right))))
      (=
       {:bar 2, :point 1}
       (frequencies
        (keep
         :mark
         (layers
          (pj/matrix
           data
           [:a nil]
           [nil :b]
           {:col-weights [3 1], :row-weights [1 3]})))))
      (=
       [[:area 1] [:point 2]]
       (mapv
        (juxt :mark (comp count :groups))
        (layers (pj/marginal points :top)))))))
   v3_l126)))


(deftest
 t13_l370
 (is
  ((fn
    [_]
    (let
     [data {:a [1 2 3], :b [2 1 3]}]
     (and
      (=
       {:point #{:size :alpha}}
       (into
        {}
        (for
         [[k layer-type]
          (pj/registered-layer-types)
          :when
          (:varies layer-type)]
         [k (set (keys (:varies layer-type)))])))
      (re-find
       #"no mark on this plot varies size from row to row"
       (with-out-str (pj/plan (pj/lay-line data :a :b {:size :b}))))
      (re-find
       #"The marks that can: :point"
       (try
        (pj/plan
         (pj/lay-line data :a :b {:size {:column :b, :scale false}}))
        ""
        (catch Exception e (ex-message e))))
      (re-find
       #"numeric :color draw one color per group"
       (with-out-str
        (pj/plan (pj/lay-line data :a :b {:color :b})))))))
   v3_l126)))


(deftest
 t14_l386
 (is
  ((fn
    [_]
    (every?
     (fn
      [option]
      (re-find
       #"the :bufimg format draws no interaction"
       (with-out-str
        (pj/plot
         (pj/lay-point {:a [1 2], :b [1 2]} :a :b)
         {option true, :format :bufimg}))))
     [:tooltip :brush]))
   v3_l126)))


(deftest
 t15_l396
 (is
  ((fn
    [_]
    (and
     (=
      (pj/plot (pj/lay-line {:a [3 1 2], :b [1 2 3]} :a :b))
      (pj/plot (pj/lay-line {:a [1 2 3], :b [2 3 1]} :a :b)))
     (=
      3
      (:lines
       (pj/svg-summary
        (pj/lay-segment
         {:price [1.0 1.6 1.2],
          :sales [10 14 12],
          :next-price [1.6 1.2 0.9],
          :next-sales [14 12 8]}
         :price
         :sales
         {:x-end :next-price, :y-end :next-sales}))))))
   v3_l126)))


(deftest
 t16_l408
 (is
  ((fn
    [_]
    (let
     [visits
      {:day ["mon" "tue" "mon" "tue"],
       :count [2 3 1 4],
       :lo [1 2 0 3],
       :hi [3 4 2 5],
       :site ["p" "p" "q" "q"]}
      dodges?
      (fn
       [lay-fn extra]
       (let
        [draw
         (fn
          [position]
          (str
           (pj/plot
            (lay-fn
             visits
             :day
             :count
             (merge {:color :site, :position position} extra)))))]
        (not= (draw :identity) (draw :dodge))))]
     (and
      (not-any?
       (fn* [p1__11198#] (dodges? p1__11198# {}))
       [pj/lay-line
        pj/lay-step
        pj/lay-area
        pj/lay-tile
        pj/lay-summary
        pj/lay-ridgeline])
      (let
       [measured
        {:n [1 2 3 4 5 6 7 8],
         :v [2 3 1 4 3 5 2 6],
         :site ["p" "p" "q" "q" "p" "p" "q" "q"]}
        same?
        (fn
         [lay & columns]
         (apply
          =
          (for
           [position [:identity :dodge]]
           (pj/plot
            (apply
             lay
             measured
             (concat
              columns
              [{:group :site, :position position}]))))))]
       (and
        (same? pj/lay-rug :n)
        (same? pj/lay-histogram :n)
        (same? pj/lay-density :n)
        (same? pj/lay-smooth :n :v)
        (same? pj/lay-density-2d :n :v)
        (same? pj/lay-contour :n :v)))
      (not (dodges? pj/lay-text {:text :site}))
      (not (dodges? pj/lay-label {:text :site}))
      (dodges? pj/lay-point {})
      (dodges? pj/lay-errorbar {:y-min :lo, :y-max :hi}))))
   v3_l126)))


(deftest
 t17_l442
 (is
  ((fn
    [_]
    (let
     [data
      {:category (repeat 50 "a"), :value (repeat 50 1)}
      places
      (fn
       [pose]
       (let
        [drawn
         (re-seq
          #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
          (pr-str (pj/plot pose)))]
        [(count (distinct (map second drawn)))
         (count (distinct (map last drawn)))]))
      one?
      (fn [n] (= 1 n))
      upright
      (fn
       [jitter]
       (pj/lay-point data :category :value {:jitter jitter}))]
     (and
      (= [false true] (mapv one? (places (upright true))))
      (=
       [false false]
       (mapv
        one?
        (places (pj/lay-point data :value :category {:jitter true}))))
      (=
       [false false]
       (mapv one? (places (pj/coord (upright true) :flip))))
      (= (pj/plot (upright true)) (pj/plot (upright 10))))))
   v3_l126)))


(deftest
 t18_l460
 (is
  ((fn
    [_]
    (let
     [data
      {:a [1 2 3 4 5 6],
       :b [2 1 4 3 6 5],
       :g ["p" "q" "p" "q" "p" "q"]}]
     (every?
      (fn
       [lay]
       (let
        [printed (with-out-str (pj/plan (lay data :a :b {:color :g})))]
        (re-find #":color" printed)))
      [pj/lay-density-2d pj/lay-contour])))
   v3_l126)))


(deftest
 t19_l470
 (is
  ((fn
    [_]
    (=
     5.0
     (->>
      (pj/lay-bar
       {:c ["a" "a" "a"], :s ["p" "q" "r"], :v [3 -2 4]}
       :c
       :v
       {:color :s, :position :stack})
      pj/plan
      :panels
      first
      :layers
      first
      :groups
      (mapcat :ys)
      (apply max))))
   v3_l126)))


(deftest
 t20_l485
 (is
  ((fn
    [_]
    (let
     [message
      (fn [f] (try (f) "" (catch Exception e (ex-message e))))
      data
      {:day ["mon" "tue" "mon" "tue"],
       :n [1 2 1 2],
       :v [2 3 1 4],
       :site ["p" "p" "q" "q"]}]
     (and
      (re-find
       #"Stat :bin2d requires a numeric column"
       (message (fn* [] (pj/plan (pj/lay-tile data :day :site)))))
      (every?
       (fn
        [position]
        (re-find
         #"horizontal value bars are not supported"
         (message
          (fn*
           []
           (pj/plan
            (pj/lay-bar
             data
             :v
             :day
             {:color :site, :position position}))))))
       [:stack :fill])
      (apply
       =
       (for
        [position [:identity :dodge :stack]]
        (pj/plot
         (pj/lay-bar
          data
          :n
          :v
          {:color :site, :position position})))))))
   v3_l126)))


(deftest
 t21_l502
 (is
  ((fn
    [_]
    (let
     [data
      {:day ["mon" "tue" "mon"], :n [1 2 3], :v [2 3 4]}
      log-y
      (fn [pose] (pj/plan (pj/scale pose :y :log)))]
     (and
      (re-find
       #"Use a linear scale for the value axis"
       (try
        (log-y (pj/lay-bar {:day ["mon" "tue"], :v [2 3]} :day :v))
        ""
        (catch Exception e (ex-message e))))
      (every?
       (comp pj/plan? log-y)
       [(pj/lay-bar data :day)
        (pj/lay-histogram data :n)
        (pj/lay-area data :n :v)
        (pj/lay-lollipop data :day :v)]))))
   v3_l126)))


(deftest
 t22_l517
 (is
  ((fn
    [_]
    (let
     [points (pj/lay-point {:a [1 2], :b [1 2]} :a :b)]
     (every?
      (fn
       [pose]
       (re-find
        #"is not supported with polar coordinates"
        (try
         (pj/plan (pj/coord pose :polar))
         ""
         (catch Exception e (ex-message e)))))
      [(pj/lay-rule-h points {:y-intercept 1.5})
       (pj/lay-band-v points {:x-min 1, :x-max 2})])))
   v3_l126)))


(deftest
 t24_l548
 (is
  ((fn
    [_]
    (let
     [data
      {:a [1 2 3], :b [2 1 3], :n [1 10 100], :g ["p" "q" "r"]}
      message
      (fn
       [pose]
       (try (pj/plan pose) "" (catch Exception e (ex-message e))))
      shapes
      (->
       data
       (pj/lay-point
        :a
        :b
        {:shape
         {:column :g, :scale {:values [:cross :plus :diamond]}}})
       (pj/lay-point
        {:shape
         {:column :g, :scale {:values [:square :triangle :circle]}}}))]
     (and
      (every?
       (fn
        [aesthetic]
        (re-find
         #"through different scales"
         (message
          (->
           data
           (pj/lay-point :a :b {aesthetic {:column :n, :scale :log}})
           (pj/lay-point {aesthetic {:column :n, :scale :linear}})))))
       [:size :alpha :color])
      (re-find
       #"different scales for the :x axis"
       (message
        (->
         data
         (pj/lay-point {:x {:column :a, :scale :log}, :y :b})
         (pj/lay-point {:x {:column :a, :scale :linear}, :y :b}))))
      (= "" (with-out-str (pj/plan shapes)))
      (=
       [:cross :plus :diamond]
       (mapv :shape (:entries (:shape-legend (pj/plan shapes))))))))
   v3_l126)))


(deftest
 t26_l579
 (is
  ((fn
    [_]
    (let
     [plan
      (->
       {:a [1 2], :b [1 2]}
       (pj/lay-point :a :b)
       (pj/options {:width 600, :panel-width 900})
       pj/plan)]
     (and (= 600 (:width plan)) (< 900 (:total-width plan)))))
   v3_l126)))


(deftest
 t28_l602
 (is
  ((fn
    [_]
    (and
     (re-find
      #"Column group \(from :color\) not found"
      (try
       (->
        {:x [1 2], :y [1 2], :group ["a" "b"]}
        (pj/pose {:color :group})
        (pj/lay-point :x :y {:color "group"})
        pj/plan)
       ""
       (catch Exception e (ex-message e))))
     (nil?
      (->
       {:x [1 2], :y [1 2], :red ["a" "b"]}
       (pj/pose {:color :red})
       (pj/lay-point :x :y {:color "red"})
       pj/plan
       :legend))))
   v3_l126)))


(deftest
 t30_l639
 (is
  ((fn
    [_]
    (let
     [data
      {0 [1 3 5], 1 [2 4 6]}
      sizes
      (fn
       [size]
       (:sizes
        (pj/svg-summary
         (pj/lay-point data {:x 0, :y 1, :size size}))))]
     (and
      (=
       (pj/plot (pj/lay-point data {:x 0, :y 1}))
       (pj/plot (pj/lay-point data 0 1))
       (pj/plot (pj/pose data {:x 0, :y 1})))
      (=
       ["0" "1"]
       ((juxt :x-label :y-label) (pj/plan (pj/lay-point data 0 1))))
      (= 3 (count (sizes 1)))
      (= #{1.0} (sizes {:value 1}))
      (=
       #{1.0}
       (:sizes
        (pj/svg-summary
         (pj/lay-point {:a [1 2], :b [3 4]} :a :b {:size 1})))))))
   v3_l126)))


(deftest
 t32_l711
 (is
  ((fn
    [_]
    (let
     [data
      {:day ["mon" "tue"],
       :n [1 2],
       :v [2 3],
       :w [3 1],
       :site ["p" "q"]}
      printed
      (fn [lay mapping] (with-out-str (lay data :n :v mapping)))]
     (and
      (every?
       (fn*
        [p1__11199#]
        (re-find
         #"does not recognize \[:fill\]"
         (printed p1__11199# {:fill :site})))
       [pj/lay-bar pj/lay-area pj/lay-violin])
      (= "" (printed pj/lay-tile {:fill :site}))
      (contains?
       (:colors
        (pj/svg-summary (pj/lay-area data :n :v {:stroke "red"})))
       "rgb(255,0,0)")
      (re-find
       #"it does not read a column"
       (try
        (pj/plot (pj/lay-area data :n :v {:stroke :site}))
        ""
        (catch Exception e (ex-message e))))
      (re-find
       #"does not recognize \[:linetype\]"
       (printed pj/lay-line {:linetype :site}))
      (=
       2
       (->
        data
        (pj/pose :n :v)
        (pj/lay-line {:stroke-dash :dashed})
        (pj/lay-line {:y :w, :stroke-dash :dotted})
        pj/svg-summary
        :dash-patterns
        count)))))
   v3_l126)))


(deftest
 t33_l734
 (is
  ((fn
    [_]
    (=
     [1 1]
     (->
      {:a [1 2 3 4], :b [2 1 4 3], :g ["p" "p" "q" "q"]}
      (pj/lay-point :a :b)
      (pj/lay-point {:data {:a [2], :b [3], :g ["p"]}})
      (pj/facet :g)
      pj/plan
      :panels
      (->>
       (mapv
        (fn*
         [p1__11200#]
         (-> p1__11200# :layers second :groups first :xs count)))))))
   v3_l126)))


(deftest
 t34_l752
 (is
  ((fn
    [_]
    (let
     [message
      (fn [f] (try (f) "" (catch Exception e (ex-message e))))
      points
      (pj/lay-point {:a [1 2], :b [1 2]} :a :b)]
     (and
      (= #{:font-size :grid :bg} (set (keys (:theme (pj/config)))))
      (re-find
       #"must be one of \[:bottom :none :right :top\]"
       (message
        (fn*
         []
         (pj/plan (pj/options points {:legend-position [0.5 0.5]})))))
      (re-find
       #"Supported for :x: \[:categorical :linear :log\]"
       (message (fn* [] (pj/scale points :x :sqrt))))
      (=
       [100 0]
       (->
        points
        (pj/scale :x {:domain [100 0]})
        pj/plan
        :panels
        first
        :x-domain)))))
   v3_l126)))
