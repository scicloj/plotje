(ns
 plotje-book.placing-marks-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [tablecloth.api :as tc]
  [tech.v3.datatype.functional :as dfn]
  [scicloj.plotje.api :as pj]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [clojure.test :refer [deftest is]]))


(def
 v3_l82
 (->
  {:hour [2 2 2], :level [3 2 1]}
  (pj/lay-point :hour :level {:size 6, :color "#888888"})
  (pj/lay-text
   :hour
   :level
   {:text :tag,
    :align-x :left,
    :data {:hour [2], :level [3], :tag ["align-x :left"]}})
  (pj/lay-text
   :hour
   :level
   {:text :tag,
    :align-x :center,
    :data {:hour [2], :level [2], :tag ["align-x :center"]}})
  (pj/lay-text
   :hour
   :level
   {:text :tag,
    :align-x :right,
    :data {:hour [2], :level [1], :tag ["align-x :right"]}})))


(deftest
 t4_l94
 (is
  ((fn
    [fr]
    (=
     [:left :center :right]
     (->>
      fr
      pj/plan
      :panels
      first
      :layers
      (filter (fn* [p1__11193#] (= :text (:mark p1__11193#))))
      (mapv (fn* [p1__11194#] (-> p1__11194# :style :align-x))))))
   v3_l82)))


(def
 v6_l111
 (->
  {:species ["setosa" "versicolor" "virginica"], :pct [33.3 33.3 33.3]}
  (pj/lay-bar :species :pct {:color "#a6cee3"})
  (pj/lay-text
   :species
   :pct
   {:text :pct, :align-x :center, :align-y :bottom})))


(deftest
 t8_l120
 (is
  ((fn
    [fr]
    (let
     [style-of
      (->>
       fr
       pj/plan
       :panels
       first
       :layers
       (filter (fn* [p1__11195#] (= :text (:mark p1__11195#))))
       first
       :style)
      text-style
      (fn
       [layer-fn opts]
       (->>
        (->
         {:x [1], :y [1], :t ["a"]}
         (layer-fn :x :y (merge {:text :t} opts)))
        pj/plan
        :panels
        first
        :layers
        (filter (fn* [p1__11196#] (= :text (:mark p1__11196#))))
        first
        :style
        ((fn*
          [p1__11197#]
          (select-keys p1__11197# [:align-x :align-y])))))]
     (and
      (= :center (:align-x style-of))
      (= :bottom (:align-y style-of))
      (=
       {:align-x :left, :align-y :center}
       (text-style pj/lay-text {}))
      (= :left (:align-x (text-style pj/lay-text {:align-x :left})))
      (=
       :center
       (:align-x (text-style pj/lay-text {:align-x :center})))
      (= :right (:align-x (text-style pj/lay-text {:align-x :right})))
      (= :top (:align-y (text-style pj/lay-text {:align-y :top})))
      (=
       :center
       (:align-y (text-style pj/lay-text {:align-y :center})))
      (=
       :bottom
       (:align-y (text-style pj/lay-text {:align-y :bottom})))
      (=
       {:align-x :right, :align-y :top}
       (text-style pj/lay-label {:align-x :right, :align-y :top}))
      (try
       (text-style pj/lay-text {:align-x :middle})
       false
       (catch Exception _ true)))))
   v6_l111)))


(def
 v10_l188
 (def
  cars
  (->
   (rdatasets/datasets-mtcars)
   (tc/select-rows (range 0 30 5))
   (tc/select-columns [:rownames :wt :mpg :disp]))))


(def v11_l193 cars)


(deftest
 t12_l195
 (is
  ((fn
    [ds]
    (and
     (= 6 (tc/row-count ds))
     (= [1.935 5.424] [(apply min (ds :wt)) (apply max (ds :wt))])
     (= [79.0 460.0] [(apply min (ds :disp)) (apply max (ds :disp))])
     (=
      #{:smooth :errorbar :line :segment :label :point :text}
      (set
       (for
        [[layer-type {:keys [accepts]}]
         (pj/registered-layer-types)
         :when
         (every? (set accepts) [:dx :dy])]
        layer-type)))))
   v11_l193)))


(def
 v14_l209
 (->
  cars
  (pj/lay-point :wt :mpg {:size 5})
  (pj/lay-text {:text :rownames, :dx 0.08})))


(deftest
 t15_l213
 (is
  ((fn
    [fr]
    (let
     [panel
      (-> fr pj/frames :panels first)
      at
      (fn* [p1__11198#] (first (pj/to-drawing panel p1__11198# 20.0)))]
     (< 8.0 (- (at 2.08) (at 2.0)) 11.0)))
   v14_l209)))


(def
 v17_l229
 (->
  cars
  (pj/lay-point :disp :mpg {:size 5})
  (pj/lay-text {:text :rownames, :dx 0.08})))


(deftest
 t18_l233
 (is
  ((fn
    [fr]
    (let
     [panel
      (-> fr pj/frames :panels first)
      at
      (fn* [p1__11199#] (first (pj/to-drawing panel p1__11199# 20.0)))]
     (and
      (=
       [79.0 460.0]
       [(reduce min (cars :disp)) (reduce max (cars :disp))])
      (=
       [1.935 5.424]
       [(reduce min (cars :wt)) (reduce max (cars :wt))])
      (< (- (at 79.08) (at 79.0)) 0.2))))
   v17_l229)))


(def
 v20_l251
 (->
  cars
  (pj/lay-point :disp :mpg {:size 5})
  (pj/lay-text {:text :rownames, :offset-x 10})))


(deftest
 t21_l255
 (is
  ((fn
    [fr]
    (=
     [nil 10]
     (->> fr pj/plan :panels first :layers (mapv :offset-x))))
   v20_l251)))


(def
 v23_l271
 (->
  {:team ["red" "green" "blue"], :score [3 5 4]}
  (pj/lay-bar :team :score)
  (pj/lay-text {:text :score, :align-x :center, :offset-y -6})))


(deftest
 t24_l275
 (is
  ((fn
    [fr]
    (=
     [nil -6]
     (->> fr pj/plan :panels first :layers (mapv :offset-y))))
   v23_l271)))


(def
 v26_l297
 (->
  {:team ["red" "green" "blue"], :score [3 5 4]}
  (pj/lay-bar :team :score {:color "#a6cee3"})
  (pj/lay-text
   {:x {:value "red"},
    :y 3,
    :align-x :center,
    :dx 0.5,
    :offset-y -10,
    :text "half a band"})))


(deftest
 t27_l302
 (is
  ((fn
    [fr]
    (and
     (= [nil 0.5] (->> fr pj/plan :panels first :layers (mapv :dx)))
     (=
      (pj/plot
       (->
        {:team ["red" "green" "blue"], :score [3 5 4]}
        (pj/lay-bar :team :score)
        (pj/lay-text
         {:x {:value "red"}, :dx 0.5, :y 4.5, :text "note"})))
      (pj/plot
       (->
        {:team ["red" "green" "blue"], :score [3 5 4]}
        (pj/lay-bar :team :score)
        (pj/lay-text {:x 1.5, :y 4.5, :text "note"}))))
     (=
      (pj/plot
       (->
        {:team ["red" "green" "blue"], :score [3 5 4]}
        (pj/lay-bar :team :score)
        (pj/lay-text
         {:x {:value "green"}, :dx 0.5, :y 4.5, :text "note"})))
      (pj/plot
       (->
        {:team ["red" "green" "blue"], :score [3 5 4]}
        (pj/lay-bar :team :score)
        (pj/lay-text {:x 2.5, :y 4.5, :text "note"}))))))
   v26_l297)))


(def
 v29_l394
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :class :hwy {:jitter true, :alpha 0.5})))


(deftest
 t30_l397
 (is
  ((fn
    [v]
    (let
     [reach (-> v pj/plan :panels first :layers first :style :jitter)]
     (and
      (= 234 (:points (pj/svg-summary v)))
      (== 0.4 (-> reach :y :data))
      (= {:band 0.4} (:x reach))
      (=
       (pj/plot v)
       (pj/plot
        (pj/lay-point
         (rdatasets/ggplot2-mpg)
         :class
         :hwy
         {:jitter {:x true, :y true}, :alpha 0.5}))))))
   v29_l394)))


(def
 v32_l423
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:jitter true})))


(deftest
 t33_l426
 (is
  ((fn
    [v]
    (let
     [data
      {:category (repeat 50 "a"), :value (repeat 50 1)}
      one-place?
      (fn
       [pose]
       (let
        [drawn
         (re-seq
          #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
          (pr-str (pj/plot pose)))]
        [(= 1 (count (distinct (map second drawn))))
         (= 1 (count (distinct (map last drawn))))]))
      upright
      (fn
       [jitter]
       (pj/lay-point data :category :value {:jitter jitter}))]
     (and
      (= 150 (:points (pj/svg-summary v)))
      (<
       (Math/abs
        (-
         0.04
         (->
          v
          pj/plan
          :panels
          first
          :layers
          first
          :style
          :jitter
          :y
          :data)))
       1.0E-9)
      (= [false false] (one-place? (upright true)))
      (=
       [false false]
       (one-place?
        (pj/lay-point data :value :category {:jitter true})))
      (= (pj/plot (upright 0)) (pj/plot (upright false)))
      (= (pj/plot (upright {})) (pj/plot (upright false))))))
   v32_l423)))


(def
 v35_l463
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :cty :hwy {:jitter 3, :alpha 0.5})))


(deftest
 t36_l466
 (is
  ((fn
    [v]
    (let
     [cars
      (fn
       [jitter]
       (pj/plot
        (pj/lay-point
         (rdatasets/ggplot2-mpg)
         :cty
         :hwy
         {:jitter jitter})))]
     (and
      (= 234 (:points (pj/svg-summary v)))
      (every?
       (fn* [p1__11200#] (== p1__11200# (Math/rint p1__11200#)))
       ((rdatasets/ggplot2-mpg) :cty))
      (every?
       (fn* [p1__11201#] (== p1__11201# (Math/rint p1__11201#)))
       ((rdatasets/ggplot2-mpg) :hwy))
      (not= (cars true) (cars 3))
      (not= (cars 5) (cars 3)))))
   v35_l463)))


(def
 v38_l483
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :species :sepal-width {:jitter {:x true}})))


(deftest
 t39_l486
 (is
  ((fn
    [v]
    (let
     [drawn
      (re-seq
       #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
       (pr-str
        (pj/plot
         (pj/lay-point
          {:c (repeat 30 "a"), :n (repeat 30 1)}
          :c
          :n
          {:jitter {:x true}}))))]
     (and
      (= 150 (:points (pj/svg-summary v)))
      (= 1 (count (distinct (map last drawn))))
      (< 1 (count (distinct (map second drawn)))))))
   v38_l483)))


(def
 v41_l505
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :cty :hwy {:jitter {:x 0.4, :y 0.4}, :alpha 0.5})))


(deftest
 t42_l508
 (is
  ((fn
    [v]
    (let
     [reach
      (-> v pj/plan :panels first :layers first :style :jitter)
      strip
      (fn
       [jitter]
       (pj/plot
        (pj/lay-point
         {:c ["a" "b"], :n [1 2]}
         :c
         :n
         {:jitter jitter})))]
     (and
      (= 234 (:points (pj/svg-summary v)))
      (=
       {:x {:data 0.4, :log? false}, :y {:data 0.4, :log? false}}
       reach)
      (not= (strip {:x 0.25}) (strip {:x 0.5})))))
   v41_l505)))


(def
 v44_l529
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :cty :hwy {:jitter 0.4, :alpha 0.5})))


(deftest
 t45_l532
 (is
  ((fn
    [v]
    (let
     [drawn
      (fn
       [pose]
       (map
        (fn [[_ a b]] [(parse-double a) (parse-double b)])
        (re-seq
         #"translate\(([-0-9.]+),([-0-9.]+)\)\", :data-row-idx"
         (pr-str (pj/plot pose)))))
      furthest
      (fn
       [jitter]
       (reduce
        max
        (map
         (fn [[a b] [c d]] (max (Math/abs (- a c)) (Math/abs (- b d))))
         (drawn (pj/lay-point (rdatasets/ggplot2-mpg) :cty :hwy {}))
         (drawn
          (pj/lay-point
           (rdatasets/ggplot2-mpg)
           :cty
           :hwy
           {:jitter jitter})))))]
     (and
      (= 234 (:points (pj/svg-summary v)))
      (<= (furthest 0.4) (+ 0.4 1.0E-9))
      (< 1.0 (furthest {:x 0.4, :y 0.4})))))
   v44_l529)))


(def
 v47_l558
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-point :class :hwy {:jitter {:y true}, :alpha 0.5})
  (pj/coord :flip)))


(deftest
 t48_l562
 (is
  ((fn
    [v]
    (let
     [data
      {:c (repeat 40 "a"), :n (repeat 40 1)}
      spread
      (fn
       [pose]
       (let
        [drawn
         (re-seq
          #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
          (pr-str (pj/plot pose)))]
        [(count (distinct (map second drawn)))
         (count (distinct (map last drawn)))]))
      strip
      (fn [jitter] (pj/lay-point data :c :n {:jitter jitter}))]
     (and
      (= 234 (:points (pj/svg-summary v)))
      (= [1 40] (spread (strip {:y true})))
      (= [40 1] (spread (pj/coord (strip {:y true}) :flip)))
      (=
       (pj/plot (strip {:x 0.2, :y 0}))
       (pj/plot (strip {:x 0.2}))))))
   v47_l558)))


(deftest
 t50_l590
 (is
  ((fn
    [_]
    (let
     [y-domain
      (fn [pose] (-> pose pj/plan :panels first :y-domain))
      [lo hi]
      (y-domain
       (pj/lay-point
        {:c ["a" "a"], :n [10 20]}
        :c
        :n
        {:jitter {:y 2}}))
      [log-lo log-hi]
      (y-domain
       (->
        (pj/lay-point
         {:c ["a" "a"], :n [10 100]}
         :c
         :n
         {:jitter {:y 0.1}})
        (pj/scale :y :log)))
      day
      (fn [d] (java.time.LocalDate/of 2020 1 d))
      daily
      {:day [(day 1) (day 2) (day 2)], :n [1 1 1]}]
     (and
      (<= lo 8.0)
      (>= hi 22.0)
      (=
       (y-domain (pj/lay-point {:c ["a" "a"], :n [10 20]} :c :n))
       (y-domain
        (pj/lay-point {:c ["a" "a"], :n [10 20]} :c :n {:jitter 30})))
      (<= log-lo (/ 10 (Math/pow 10 0.1)))
      (>= log-hi (* 100 (Math/pow 10 0.1)))
      (==
       (* 0.4 86400000)
       (->
        (pj/lay-point daily :day :n {:jitter {:x true}})
        pj/plan
        :panels
        first
        :layers
        first
        :style
        :jitter
        :x
        :data))
      (try
       (pj/plan (pj/lay-point daily :day :n {:jitter {:x 1}}))
       false
       (catch Exception _ true)))))
   v47_l558)))


(def
 v52_l632
 (->
  (rdatasets/datasets-mtcars)
  (tc/select-rows (range 0 32 4))
  (pj/pose {:x :cyl, :y :gear})
  (pj/lay-point {:jitter {:x 0.3, :y 0.4}})
  (pj/lay-text
   {:text :rownames, :jitter {:x 0.3, :y 0.4}, :offset-x 5})))


(deftest
 t53_l638
 (is
  ((fn
    [v]
    (let
     [cars
      (tc/select-rows (rdatasets/datasets-mtcars) (range 0 32 4))
      svg
      (pr-str (pj/plot v))
      points
      (map
       (fn [[_ a b]] [(parse-double a) (parse-double b)])
       (re-seq
        #"translate\(([-0-9.]+),([-0-9.]+)\)\", :data-row-idx"
        svg))
      labels
      (map
       (fn [[_ a b]] [(parse-double a) (parse-double b)])
       (re-seq
        #"translate\(([-0-9.]+),([-0-9.]+)\)\"\} \[:g \[:text \{[^}]*\} \"[A-Z][^\"]*\""
        svg))
      gaps
      (map
       (fn
        [[px py] [lx ly]]
        [(Math/round (- lx px)) (Math/round (- ly py))])
       points
       labels)]
     (and
      (= 8 (tc/row-count cars) (count points) (count labels))
      (< (count (distinct (map vector (cars :cyl) (cars :gear)))) 8)
      (= 1 (count (distinct gaps))))))
   v52_l632)))


(def
 v55_l667
 (try
  (pj/plan
   (pj/lay-point {:c ["a" "b"], :n [1 2]} :c :n {:jitter [0.2 0.4]}))
  (catch Exception e (ex-message e))))


(deftest
 t56_l672
 (is
  ((fn
    [_]
    (every?
     (fn
      [bad]
      (try
       (pj/plan
        (pj/lay-point {:c ["a" "b"], :n [1 2]} :c :n {:jitter bad}))
       false
       (catch
        Exception
        e
        (some? (re-find #"^:jitter is true, false" (ex-message e))))))
     [-1 ##NaN ##Inf {:z 1} {:y -0.2} {:y "a"} [0.2 0.4] "x"]))
   v55_l667)))


(def
 v58_l694
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-text {:x 7.5, :y 4.2, :text "outliers up here"})))


(deftest
 t59_l698
 (is
  ((fn
    [fr]
    (some
     #{"outliers up here"}
     (:texts (pj/svg-summary (pj/plot fr)))))
   v58_l694)))


(def
 v61_l713
 (->
  cars
  (pj/lay-point :wt :mpg)
  (pj/lay-text {:x 5.6, :y :mpg, :text :rownames, :offset-x 6})))


(deftest
 t62_l717
 (is
  ((fn
    [fr]
    (every?
     (set (:texts (pj/svg-summary (pj/plot fr))))
     ["Mazda RX4" "Valiant" "Merc 280C"]))
   v61_l713)))


(def
 v64_l728
 (->
  {:team ["red" "green" "blue"], :score [3 5 4]}
  (pj/lay-bar :team :score {:color "#a6cee3"})
  (pj/lay-point {:x 1.5, :y 4.5, :size 6, :color "#cc3311"})
  (pj/lay-text
   {:x 1.5,
    :y 4.5,
    :align-x :center,
    :offset-y -10,
    :text "between two teams"})))


(deftest
 t65_l734
 (is
  ((fn
    [fr]
    (let
     [panel
      (-> fr pj/plan :panels first)
      panel-entry
      (-> fr pj/frames :panels first)
      at
      (fn [v] (first (pj/to-drawing panel-entry v 4.5)))]
     (and
      (= ["red" "green" "blue"] (:x-domain panel))
      (= ["red" "green" "blue"] (:values (:x-ticks panel)))
      (= (at 1) (at "red"))
      (= (at 2) (at "green"))
      (< (abs (- (at 1.5) (/ (+ (at "red") (at "green")) 2.0))) 1.0E-9)
      (number? (at 0.5))
      (number? (at 3.5))
      (every?
       (fn
        [bad]
        (try
         (at bad)
         false
         (catch
          Exception
          e
          (boolean
           (re-find #"past the ends of this axis" (ex-message e))))))
       [0.4 3.6]))))
   v64_l728)))


(def
 v67_l772
 (->
  {:cohort [2020 2021 2022], :n [3 5 4]}
  (pj/lay-bar :cohort :n {:x-type :categorical, :color "#a6cee3"})
  (pj/lay-text
   {:x {:value "2021"},
    :y 4.5,
    :align-x :center,
    :text "the 2021 cohort"})))


(deftest
 t68_l777
 (is
  ((fn
    [fr]
    (and
     (some #{"the 2021 cohort"} (:texts (pj/svg-summary (pj/plot fr))))
     (let
      [panel (-> fr pj/frames :panels first)]
      (=
       (first (pj/to-drawing panel "2021" 5.5))
       (first (pj/to-drawing panel 2 5.5))))
     (try
      (->
       {:cohort [2020 2021 2022], :n [3 5 4]}
       (pj/lay-bar :cohort :n {:x-type :categorical})
       (pj/lay-text {:x 2021, :y 5.5, :text "the 2021 cohort"})
       pj/plan)
      false
      (catch
       Exception
       e
       (boolean
        (re-find #"past the ends of this axis" (ex-message e)))))))
   v67_l772)))


(def
 v70_l805
 (->
  {:team ["red" "green" "blue"], :score [3 5 4]}
  (pj/lay-bar :team :score {:color "#a6cee3"})
  (pj/lay-band-v {:x-min 1, :x-max 2, :color "#4477aa", :alpha 0.25})
  (pj/lay-rule-v {:x-intercept 2, :color "#cc3311", :size 2})))


(deftest
 t71_l810
 (is
  ((fn
    [fr]
    (let
     [panel
      (-> fr pj/frames :panels first)
      at
      (fn [v] (first (pj/to-drawing panel v 4.0)))]
     (and (= (at 1) (at "red")) (= (at 2) (at "green")))))
   v70_l805)))


(def
 v73_l826
 (try
  (->
   {:team ["red" "green" "blue"], :score [3 5 4]}
   (pj/lay-bar :team :score)
   (pj/lay-rule-v {:x-intercept 99})
   pj/plan)
  (catch Exception e (ex-message e))))


(deftest
 t74_l832
 (is
  ((fn
    [msg]
    (and
     (re-find #"pj/plan got 99 for :x" msg)
     (re-find #"runs from 0.5 to 3.5" msg)))
   v73_l826)))


(def
 v76_l844
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width)
  (pj/lay-text {:in :drawing-area, :x 12, :y 12, :text "n = 150"})))


(deftest
 t77_l848
 (is
  ((fn
    [fr]
    (let
     [dom (fn [p] (-> p pj/plan :panels first :x-domain))]
     (and
      (= 150 (tc/row-count (rdatasets/datasets-iris)))
      (=
       (dom
        (pj/lay-point
         (rdatasets/datasets-iris)
         :sepal-length
         :sepal-width))
       (dom fr)))))
   v76_l844)))


(def
 v79_l867
 (let
  [base
   (pj/lay-point (rdatasets/datasets-iris) :sepal-length :sepal-width)
   in-data
   (pj/lay-text base {:x 12, :y 12, :text "x"})
   in-drawing
   (pj/lay-text base {:in :drawing-area, :x 12, :y 12, :text "x"})
   x-domain
   (fn* [p1__11202#] (-> p1__11202# pj/plan :panels first :x-domain))]
  {:no-note (x-domain base),
   :note-in-data (x-domain in-data),
   :note-in-drawing (x-domain in-drawing)}))


(deftest
 t80_l880
 (is
  ((fn
    [m]
    (and
     (= (:no-note m) (:note-in-drawing m))
     (not= (:no-note m) (:note-in-data m))))
   v79_l867)))


(def
 v82_l895
 (def
  scatter
  (->
   cars
   (pj/lay-point :wt :mpg)
   (pj/options {:width 620, :height 380}))))


(def v83_l900 scatter)


(def v84_l902 (-> scatter pj/frames kind/pprint))


(def
 v86_l914
 (let
  [panel (-> scatter pj/frames :panels first)]
  {:mazda-rx4-at (pj/to-drawing panel 2.62 21.0),
   :under-the-pointer (pj/to-data panel 300 200),
   :round-trip
   (->> (pj/to-drawing panel 2.62 21.0) (apply pj/to-data panel))}))


(deftest
 t87_l923
 (is
  ((fn
    [m]
    (every?
     true?
     (map
      (fn*
       [p1__11203# p2__11204#]
       (< (abs (- p1__11203# p2__11204#)) 1.0E-9))
      (:round-trip m)
      [2.62 21.0])))
   v86_l914)))


(def
 v89_l939
 (pj/to-drawing
  (-> scatter pj/frames :panels first)
  {:x [2.62 3.44 5.25], :y [21.0 18.1 10.4]}))


(deftest
 t90_l945
 (is ((fn [ds] (= [:x :y] (vec (tc/column-names ds)))) v89_l939)))


(def
 v92_l956
 (let
  [shift
   (fn
    [column]
    (let
     [panel
      (-> cars (pj/lay-point column :mpg) pj/frames :panels first)
      lo
      (apply min (cars column))
      at
      (fn* [p1__11205#] (first (pj/to-drawing panel p1__11205# 20.0)))]
     (- (at (+ lo 0.08)) (at lo))))]
  {:on-weight (shift :wt), :on-displacement (shift :disp)}))


(deftest
 t93_l968
 (is
  ((fn
    [m]
    (and (< 10.0 (:on-weight m) 13.0) (< (:on-displacement m) 0.2)))
   v92_l956)))


(def
 v95_l995
 (let
  [panel
   (->
    {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"],
     :tickets [462389 181444 163294]}
    (pj/lay-bar :tickets :violation)
    pj/frames
    :panels
    first)]
  {:past-the-ends
   (try
    (pj/to-drawing panel 300000 99)
    (catch Exception e (ex-message e))),
   :band-middle (pj/to-drawing panel 300000 "Over Time Limit"),
   :halfway-up (pj/to-drawing panel 300000 1.5),
   :last-end (pj/to-drawing panel 300000 3.5),
   :outside-a-band (pj/to-data panel 325.0 5.0),
   :first-end (pj/to-drawing panel 300000 0.5),
   :place-read-back
   (->> (pj/to-drawing panel 300000 1.5) (apply pj/to-data panel)),
   :read-back
   (->>
    (pj/to-drawing panel 300000 "Over Time Limit")
    (apply pj/to-data panel)),
   :not-a-category
   (try
    (pj/to-drawing panel 300000 "Double Parked")
    (catch Exception e (ex-message e)))}))


(deftest
 t96_l1015
 (is
  ((fn
    [m]
    (and
     (= [300000.0 "Over Time Limit"] (:read-back m))
     (nil? (second (:outside-a-band m)))
     (re-find #"Double Parked" (:not-a-category m))
     (re-find #"Meter Expired" (:not-a-category m))
     (re-find #"past the ends of this axis" (:past-the-ends m))
     (every? number? (concat (:first-end m) (:last-end m)))
     (= "Meter Expired" (second (:place-read-back m)))
     (let
      [mid
       (fn
        [v]
        (second
         (pj/to-drawing
          (->
           {:violation
            ["Meter Expired" "Over Time Limit" "Stop Prohibited"],
            :tickets [462389 181444 163294]}
           (pj/lay-bar :tickets :violation)
           pj/frames
           :panels
           first)
          300000
          v)))]
      (<
       (abs
        (-
         (second (:halfway-up m))
         (/ (+ (mid "Meter Expired") (mid "Over Time Limit")) 2.0)))
       1.0E-9))))
   v95_l995)))


(def
 v98_l1053
 (let
  [panel
   (->
    {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"],
     :tickets [462389 181444 163294]}
    (pj/lay-bar :violation :tickets)
    (pj/coord :flip)
    pj/frames
    :panels
    first)]
  {:x-domain (:x-domain panel),
   :y-domain (:y-domain panel),
   :read-back
   (pj/to-data
    panel
    (pj/to-drawing panel {:x ["Over Time Limit"], :y [200000]}))}))


(deftest
 t99_l1065
 (is
  ((fn
    [m]
    (and
     (=
      ["Meter Expired" "Over Time Limit" "Stop Prohibited"]
      (:y-domain m))
     (number? (first (:x-domain m)))
     (= ["Over Time Limit"] (vec ((:read-back m) :x)))
     (< (abs (- 200000.0 (first ((:read-back m) :y)))) 1.0E-6)))
   v98_l1053)))


(def
 v101_l1080
 (let
  [panel
   (-> scatter pj/frames :panels first)
   [dax day]
   (-> panel :frames :drawing-area)
   canvas
   (pj/to-drawing panel {:x [2.62 5.424], :y [21.0 10.4]})]
  (pj/lay-point
   scatter
   {:in :drawing-area,
    :data {:x (dfn/- (canvas :x) dax), :y (dfn/- (canvas :y) day)},
    :x :x,
    :y :y,
    :color "#cc3311",
    :size 7})))


(deftest
 t102_l1094
 (is
  ((fn [fr] (= 8 (:points (pj/svg-summary (pj/plot fr))))) v101_l1080)))


(def
 v104_l1107
 (let
  [drawing-area
   (fn*
    [p1__11206#]
    (-> p1__11206# pj/frames :panels first :frames :drawing-area))]
  {:untitled (drawing-area scatter),
   :titled
   (drawing-area (pj/options scatter {:title "Motor Trend Cars"}))}))


(deftest
 t105_l1116
 (is ((fn [m] (< (last (:titled m)) (last (:untitled m)))) v104_l1107)))


(def
 v107_l1125
 (let
  [[_ _ _ h]
   (-> scatter pj/frames :panels first :frames :drawing-area)]
  (pj/lay-text
   scatter
   {:in :drawing-area,
    :x 12,
    :y (- h 16),
    :text "n = 6",
    :align-x :left,
    :color "#555555"})))


(deftest
 t108_l1134
 (is
  ((fn
    [fr]
    (let
     [drawing-area
      (fn*
       [p1__11207#]
       (-> p1__11207# pj/frames :panels first :frames :drawing-area))]
     (and
      (= 6 (tc/row-count cars))
      (some #{"n = 6"} (:texts (pj/svg-summary (pj/plot fr))))
      (= (drawing-area scatter) (drawing-area fr)))))
   v107_l1125)))


(def
 v110_l1162
 (def
  tickets-by-violation
  {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"],
   :tickets [462389 181444 163294]}))


(def
 v111_l1166
 (->
  tickets-by-violation
  (pj/lay-bar :tickets :violation)
  (pj/lay-label :tickets :violation {:text :tickets})))


(def
 v113_l1174
 (->
  tickets-by-violation
  (pj/lay-bar :tickets :violation)
  (pj/lay-label :tickets :violation {:text :tickets})
  (pj/options {:fit-text-domain false})))


(def
 v115_l1181
 (let
  [top-end
   (fn
    [opts]
    (->
     tickets-by-violation
     (pj/lay-bar :tickets :violation)
     (pj/lay-label :tickets :violation {:text :tickets})
     (pj/options opts)
     pj/plan
     :panels
     first
     :x-domain
     second))]
  {:fitted (top-end {}), :unfitted (top-end {:fit-text-domain false})}))


(deftest
 t116_l1194
 (is ((fn [m] (> (:fitted m) (:unfitted m))) v115_l1181)))


(def
 v118_l1200
 (let
  [top-end
   (fn
    [opts]
    (->
     tickets-by-violation
     (pj/lay-bar :tickets :violation)
     (pj/options opts)
     pj/plan
     :panels
     first
     :x-domain
     second))]
  {:fitted (top-end {}), :unfitted (top-end {:fit-text-domain false})}))


(deftest
 t119_l1212
 (is ((fn [m] (= (:fitted m) (:unfitted m))) v118_l1200)))


(def
 v121_l1220
 (->
  tickets-by-violation
  (pj/lay-bar :tickets :violation)
  (pj/lay-label :tickets :violation {:text :tickets})
  (pj/scale :x {:domain [0 500000]})
  pj/plan
  :panels
  first
  :x-domain))


(deftest t122_l1229 (is ((fn [d] (= [0 500000] d)) v121_l1220)))


(def
 v124_l1237
 (->
  {:violation ["Meter Expired" "Fire Hydrant" "Stop Prohibited"],
   :tickets [462389 12 163294]}
  (pj/lay-bar :violation :tickets)
  (pj/lay-text {:text :tickets})))


(deftest
 t125_l1242
 (is
  ((fn [v] (= 0.0 (-> v pj/plan :panels first :y-domain first)))
   v124_l1237)))


(def
 v127_l1258
 (->
  (rdatasets/datasets-mtcars)
  (pj/lay-point :wt :mpg {:color "#bbbbbb"})
  (pj/lay-point
   {:data {:wt [5.424], :mpg [10.4]},
    :x :wt,
    :y :mpg,
    :color "#cc3311",
    :size 6})
  (pj/lay-line
   {:data {:wt [4.3 5.32], :mpg [13.5 10.8]},
    :x :wt,
    :y :mpg,
    :color "#777777",
    :stroke-dash :dotted})
  (pj/lay-text
   {:x 4.25,
    :y 13.7,
    :align-x :right,
    :offset-x -4,
    :color "#333333",
    :text "heaviest car in the set"})))


(deftest
 t128_l1269
 (is
  ((fn
    [fr]
    (and
     (some
      #{"heaviest car in the set"}
      (:texts (pj/svg-summary (pj/plot fr))))
     (= 5.424 (apply max ((rdatasets/datasets-mtcars) :wt)))))
   v127_l1258)))
