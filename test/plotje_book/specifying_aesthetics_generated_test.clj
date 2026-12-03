(ns
 plotje-book.specifying-aesthetics-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v3_l74
 (def
  plants
  {:height [12 25 18 31],
   :weight [1.4 3.9 2.2 4.6],
   :species ["fern" "moss" "fern" "ivy"],
   :shade ["#EE7733" "#AA3377" "#EE7733" "#000000"]}))


(def v4_l83 plants)


(def
 v6_l133
 (->
  plants
  (pj/lay-point
   :height
   :weight
   {:color {:column :species, :scale true}})))


(deftest
 t7_l136
 (is
  ((fn
    [fr]
    (=
     ["fern" "moss" "ivy"]
     (mapv :label (:entries (:legend (pj/plan fr))))))
   v6_l133)))


(def
 v9_l152
 (->
  plants
  (pj/lay-point
   :height
   :weight
   {:color {:column :shade, :scale false}, :size 9})))


(deftest
 t10_l156
 (is
  ((fn
    [fr]
    (let
     [p (pj/plan fr)]
     (and
      (nil? (:legend p))
      (= 1 (count (-> p :panels first :layers first :groups)))
      (=
       [(/ 238.0 255) (/ 119.0 255) (/ 51.0 255) 1.0]
       (->
        p
        :panels
        first
        :layers
        first
        :groups
        first
        :colors
        first)))))
   v9_l152)))


(def
 v12_l193
 (->
  {:cohort ["a" "b" "c"],
   :growth [10 20 30],
   :shade ["#EE7733" "#AA3377" "#000000"]}
  (pj/lay-bar :cohort :growth {:color {:column :shade, :scale false}})))


(deftest
 t13_l197
 (is
  ((fn
    [fr]
    (let
     [layer (-> fr pj/plan :panels first :layers first)]
     (and
      (= 1 (count (:groups layer)))
      (= 3 (count (:colors (first (:groups layer))))))))
   v12_l193)))


(def
 v15_l217
 (try
  (->
   {:day [1 2 3],
    :visits [4 5 6],
    :shade ["#EE7733" "#AA3377" "#000000"]}
   (pj/lay-line :day :visits {:color {:column :shade, :scale false}})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t16_l224
 (is
  ((fn
    [m]
    (and
     (re-find #"A :scale false on :color" m)
     (re-find
      #"For one color over the layer, write the value itself"
      m)
     (re-find #"drop the :scale" m)))
   v15_l217)))


(def
 v18_l241
 (->
  plants
  (pj/lay-point
   :height
   :weight
   {:color {:value "#0077BB", :scale false}, :size 9})))


(deftest
 t19_l245
 (is
  ((fn
    [fr]
    (let
     [p (pj/plan fr)]
     (and
      (nil? (:legend p))
      (= 1 (count (-> p :panels first :layers first :groups))))))
   v18_l241)))


(def
 v21_l268
 (->
  plants
  (pj/lay-point
   :height
   :weight
   {:color {:value "Model A", :scale true}, :size 9})))


(deftest
 t22_l272
 (is
  ((fn
    [fr]
    (= ["Model A"] (mapv :label (:entries (:legend (pj/plan fr))))))
   v21_l268)))


(def
 v24_l283
 (->
  plants
  (pj/pose :height :weight)
  (pj/lay-point {:color {:column :species, :scale true}, :size 9})
  (pj/lay-line {:color {:value "ivy", :scale true}})))


(deftest
 t25_l288
 (is
  ((fn
    [fr]
    (let
     [p
      (pj/plan fr)
      ivy
      (->>
       p
       :legend
       :entries
       (filter (fn [e] (= "ivy" (:label e))))
       first
       :color)]
     (and
      (= ["fern" "moss" "ivy"] (mapv :label (:entries (:legend p))))
      (=
       ivy
       (-> p :panels first :layers second :groups first :color)))))
   v24_l283)))


(def
 v27_l312
 (->
  plants
  (pj/pose :height :weight)
  (pj/lay-point {:color {:column :species, :scale true}, :size 9})
  (pj/lay-line {:color {:value "predicted", :scale true}})))


(deftest
 t28_l317
 (is
  ((fn
    [fr]
    (=
     ["fern" "moss" "ivy" "predicted"]
     (mapv :label (:entries (:legend (pj/plan fr))))))
   v27_l312)))


(def
 v30_l343
 (-> plants (pj/lay-point :height :weight {:color :weight})))


(deftest
 t31_l346
 (is
  ((fn [fr] (= :continuous (-> fr pj/plan :legend :type))) v30_l343)))


(def
 v33_l389
 (-> plants (pj/lay-point :height :weight {:color :shade})))


(deftest
 t34_l392
 (is
  ((fn [fr] (= 3 (count (:entries (:legend (pj/plan fr)))))) v33_l389)))


(def
 v36_l403
 (->
  plants
  (pj/lay-point :height :weight {:color "steelblue", :size 9})))


(deftest
 t37_l406
 (is
  ((fn
    [fr]
    (let
     [p (pj/plan fr)]
     (and
      (= 9 (:radius (:style (-> p :panels first :layers first))))
      (nil? (:legend p)))))
   v36_l403)))


(def
 v39_l423
 (->
  plants
  (pj/lay-point :height :weight)
  (pj/lay-text {:x 20, :y 6.0, :text "target"})))


(deftest
 t40_l427
 (is
  ((fn [fr] (<= 6.0 (second (-> fr pj/plan :panels first :y-domain))))
   v39_l423)))


(def
 v42_l460
 (defn
  drawn-colors
  "The colors a `:color` mapping draws on the plants scatter."
  [mapping]
  (->
   plants
   (pj/lay-point :height :weight mapping)
   pj/svg-summary
   :colors
   (disj "none"))))


(def
 v43_l469
 {:species-short (drawn-colors {:color :species}),
  :species-full
  (drawn-colors {:color {:column :species, :scale true}}),
  :shade-short (drawn-colors {:color :shade}),
  :shade-full (drawn-colors {:color {:column :shade, :scale true}}),
  :written-short (drawn-colors {:color "#0077BB"}),
  :written-full
  (drawn-colors {:color {:value "#0077BB", :scale false}})})


(deftest
 t44_l476
 (is
  ((fn
    [m]
    (and
     (= (:species-short m) (:species-full m))
     (= (:shade-short m) (:shade-full m))
     (= (:written-short m) (:written-full m))
     (= 3 (count (:species-short m)))
     (= #{"rgb(0,119,187)"} (:written-short m))))
   v43_l469)))


(def
 v46_l493
 {:column-alone (drawn-colors {:color {:column :shade}}),
  :column-scaled (drawn-colors {:color {:column :shade, :scale true}}),
  :value-alone (drawn-colors {:color {:value "#0077BB"}}),
  :value-drawn
  (drawn-colors {:color {:value "#0077BB", :scale false}})})


(deftest
 t47_l498
 (is
  ((fn
    [m]
    (and
     (= (:column-alone m) (:column-scaled m))
     (= (:value-alone m) (:value-drawn m))))
   v46_l493)))


(def
 v49_l512
 (-> plants (pj/lay-point :height :weight {:color {:from :shade}})))


(deftest
 t50_l515
 (is
  ((fn
    [fr]
    (=
     (pj/svg-summary fr)
     (->
      plants
      (pj/lay-point :height :weight {:color :shade})
      pj/svg-summary)))
   v49_l512)))


(def
 v52_l526
 (->
  plants
  (pj/lay-point :height :weight {:color {:from :shade, :scale false}})))


(deftest
 t53_l529
 (is
  ((fn
    [fr]
    (=
     [[(/ 238.0 255) (/ 119.0 255) (/ 51.0 255) 1.0]
      [(/ 170.0 255) (/ 51.0 255) (/ 119.0 255) 1.0]
      [(/ 238.0 255) (/ 119.0 255) (/ 51.0 255) 1.0]
      [0.0 0.0 0.0 1.0]]
     (->
      fr
      pj/plan
      :panels
      first
      :layers
      first
      :groups
      first
      :colors)))
   v52_l526)))


(def
 v55_l554
 (->
  plants
  (pj/lay-point :height :weight {:color {:from :red}, :size 9})))


(deftest
 t56_l557
 (is
  ((fn
    [fr]
    (and
     (=
      [[1.0 0.0 0.0 1.0]]
      (->>
       fr
       pj/plan
       :panels
       first
       :layers
       first
       :groups
       (mapv :color)))
     (re-find
      #"Column :red \(from :color\) not found"
      (try
       (->
        plants
        (pj/lay-point :height :weight {:color {:column :red}})
        pj/plan)
       "no error"
       (catch clojure.lang.ExceptionInfo e (ex-message e))))))
   v55_l554)))


(def
 v58_l592
 (->
  plants
  (pj/lay-point :height :weight)
  (pj/lay-text
   {:x 20, :y {:value 14, :scale false}, :text "fixed to the panel"})))


(deftest
 t59_l598
 (is
  ((fn
    [fr]
    (let
     [panel (-> fr pj/plan :panels first)]
     (and
      (true? (:y-drawn? (last (:layers panel))))
      (< (second (:y-domain panel)) 14))))
   v58_l592)))


(def
 v61_l626
 (def
  named-after-a-color
  {:height [12 25], :weight [1.4 3.9], "blue" ["p" "q"]}))


(def v62_l631 named-after-a-color)


(def
 v64_l635
 (->
  named-after-a-color
  (pj/lay-point :height :weight {:color {:value "blue"}, :size 9})))


(deftest
 t65_l638
 (is
  ((fn
    [fr]
    (let
     [p (pj/plan fr)]
     (and
      (nil? (:legend p))
      (=
       [[0.0 0.0 1.0 1.0]]
       (->> p :panels first :layers first :groups (mapv :color))))))
   v64_l635)))


(def
 v67_l654
 (->
  named-after-a-color
  (pj/lay-point :height :weight {:color {:column "blue"}, :size 9})))


(deftest
 t68_l657
 (is
  ((fn
    [fr]
    (= ["p" "q"] (mapv :label (:entries (:legend (pj/plan fr))))))
   v67_l654)))


(def v70_l668 (def integer-named {0 [1 2 3], 1 [4 5 6]}))


(def v71_l672 integer-named)


(def v73_l678 (-> integer-named (pj/lay-point {:x 0, :y 1})))


(deftest
 t74_l681
 (is
  ((fn [fr] (= [0.9 3.1] (-> fr pj/plan :panels first :x-domain)))
   v73_l678)))


(def v76_l693 (-> plants (pj/lay-point {:x 0, :y :weight})))


(deftest
 t77_l696
 (is
  ((fn [fr] (= [-1.0 1.0] (-> fr pj/plan :panels first :x-domain)))
   v76_l693)))


(def v79_l708 (-> integer-named (pj/lay-point {:x {:column 0}, :y 1})))


(deftest
 t80_l711
 (is
  ((fn [fr] (= [0.9 3.1] (-> fr pj/plan :panels first :x-domain)))
   v79_l708)))


(def v82_l721 (-> integer-named (pj/lay-point {:x {:value 0}, :y 1})))


(deftest
 t83_l724
 (is
  ((fn [fr] (= [-1.0 1.0] (-> fr pj/plan :panels first :x-domain)))
   v82_l721)))


(def
 v85_l739
 (->
  plants
  (pj/lay-point
   :height
   :weight
   {:size {:column :weight, :scale :log}})))


(deftest
 t86_l742
 (is
  ((fn
    [fr]
    (and
     (= :log (-> fr pj/plan :size-legend :scale-type))
     (=
      [{:type :log} {:type :log}]
      (->>
       (pj/lay-point fr :height :weight {:size :height})
       pj/plan
       :panels
       first
       :layers
       (mapv :size-scale)))))
   v85_l739)))


(def
 v88_l762
 (->
  plants
  (pj/lay-point
   :height
   :weight
   {:size {:column :weight, :scale {:range [4 16]}}})))


(deftest
 t89_l766
 (is
  ((fn
    [fr]
    (let
     [refusal
      (fn
       [build]
       (try
        (pj/plan (build))
        "no error"
        (catch clojure.lang.ExceptionInfo e (ex-message e))))]
     (and
      (=
       (->> fr pj/plan :size-legend :entries (mapv :magnitude))
       (->>
        (-> plants (pj/lay-point :height :weight {:size :weight}))
        pj/plan
        :size-legend
        :entries
        (mapv (fn* [p1__130627#] (* 2 (:magnitude p1__130627#))))))
      (every?
       (fn*
        [p1__130628#]
        (re-find #":values does not recognize" (refusal p1__130628#)))
       [(fn*
         []
         (->
          plants
          (pj/lay-point
           :height
           :weight
           {:shape {:column :species, :scale {:values [:blob]}}})))
        (fn*
         []
         (->
          plants
          (pj/lay-point :height :weight {:shape :species})
          (pj/scale :shape {:values [:blob]})))]))))
   v88_l762)))


(def
 v91_l827
 (->
  plants
  (pj/lay-point
   {:x {:column :height, :scale {:type :log}}, :y :weight})))


(deftest
 t92_l830
 (is
  ((fn [fr] (= :log (-> fr pj/plan :panels first :x-scale :type)))
   v91_l827)))


(def
 v94_l843
 (try
  (->
   plants
   (pj/pose :height :weight)
   (pj/lay-point {:x {:column :height, :scale :log}})
   (pj/lay-line {:x {:column :height, :scale :linear}})
   pj/plan)
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t95_l852
 (is
  ((fn [m] (re-find #"Layers name different scales for the :x axis" m))
   v94_l843)))


(def
 v97_l864
 (try
  (pj/lay-text
   plants
   :height
   :weight
   {:text {:column :species, :scale false}})
  (catch clojure.lang.ExceptionInfo e (ex-message e))))


(deftest
 t98_l869
 (is
  ((fn
    [m]
    (and
     (re-find #":text has no scale to set" m)
     (every?
      (fn
       [aesthetic]
       (try
        (pj/lay-point
         plants
         :height
         :weight
         {aesthetic {:column :species, :scale false}})
        false
        (catch
         clojure.lang.ExceptionInfo
         e
         (re-find #"has no scale to set" (ex-message e)))))
      [:tooltip :group])))
   v97_l864)))


(def
 v100_l895
 (kind/table
  {:column-names [:aesthetic :role],
   :row-vectors
   (->>
    (pj/aesthetic-roles)
    (sort-by (comp str key))
    (mapv (fn [[k role]] [k role])))}))


(deftest
 t101_l901
 (is
  ((fn
    [_]
    (=
     #{:grouping :panel :positional :appearance}
     (set (vals (pj/aesthetic-roles)))))
   v100_l895)))
