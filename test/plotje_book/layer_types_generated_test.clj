(ns
 plotje-book.layer-types-generated-test
 (:require
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [scicloj.plotje.layer-type :as layer-type]
  [clojure.string :as str]
  [clojure.test :refer [deftest is]]))


(def
 v3_l43
 (defn
  used-by
  "Sorted comma-separated layer-type names whose `field` equals `value`."
  [field value]
  (->>
   (layer-type/registered)
   (filter (fn [[_ m]] (= value (or (get m field) :identity))))
   (map (comp name key))
   sort
   (str/join ", "))))


(def
 v4_l52
 (defn
  distinct-in-order
  "Distinct values of `field` across layer types, in first-seen order."
  [field]
  (let
   [seen (volatile! #{})]
   (reduce
    (fn
     [acc k]
     (let
      [v (get (layer-type/lookup k) field)]
      (if (@seen v) acc (do (vswap! seen conj v) (conj acc v)))))
    []
    layer-type/layer-type-order))))


(def
 v6_l73
 (kind/table
  {:column-names
   ["Layer type" "Mark" "Stat" "Position" "Columns" "Presets"],
   :row-maps
   (for
    [k layer-type/layer-type-order :let [m (layer-type/lookup k)]]
    {"Layer type" (kind/code (pr-str k)),
     "Mark" (kind/code (pr-str (:mark m))),
     "Stat"
     (if-let
      [st (:stat m)]
      (kind/code (pr-str st))
      "from the columns"),
     "Position" (kind/code (pr-str (or (:position m) :identity))),
     "Columns" (kind/code (pr-str (layer-type/column-counts k))),
     "Presets" (if-let [d (:defaults m)] (kind/code (pr-str d)) "")})}))


(deftest
 t7_l85
 (is
  ((fn
    [t]
    (let
     [sales {:city ["Paris" "Rome" "Oslo"], :units [3 5 2]}]
     (and
      (= 26 (count (:row-maps t)))
      (=
       [:bar]
       (remove
        (fn* [p1__132974#] (:stat (layer-type/lookup p1__132974#)))
        layer-type/layer-type-order))
      (=
       (pj/plot (pj/lay-bar sales :city))
       (pj/plot (pj/lay-bar sales :city {:stat :count})))
      (=
       (pj/plot (pj/lay-bar sales :city :units))
       (pj/plot (pj/lay-bar sales :city :units {:stat :identity}))))))
   v6_l73)))


(def v9_l106 (layer-type/column-counts :bar))


(deftest
 t10_l108
 (is
  ((fn
    [cc]
    (let
     [columns
      (fn [pose] (mapv (juxt :x :y) (:layers (pj/draft pose))))
      data
      {:a [1 2 3], :b [4 5 6], :c [7 8 9]}]
     (and
      (= #{1 2} cc)
      (=
       [[:a :b] [:a :c]]
       (columns (-> data (pj/lay-point :a :b) (pj/lay-line {:y :c}))))
      (=
       [[:a :b] [:c nil]]
       (columns (-> data (pj/lay-point :a :b) (pj/lay-rug {:x :c}))))
      (=
       [:histogram :flip]
       ((juxt :layer-type :coord)
        (first (:layers (pj/draft (pj/pose data {:y :a})))))))))
   v9_l106)))


(def v12_l159 (:varies (layer-type/lookup :point)))


(deftest
 t13_l161
 (is ((fn [m] (= {:size :radius, :alpha :opacity} m)) v12_l159)))


(def
 v15_l174
 (mapv
  (fn*
   [p1__132975#]
   (select-keys
    (layer-type/lookup p1__132975#)
    [:mark :stat :defaults]))
  [:text :label]))


(deftest
 t16_l177
 (is
  ((fn
    [rows]
    (=
     [{:mark :text, :stat :identity}
      {:mark :text, :stat :identity, :defaults {:box true}}]
     rows))
   v15_l174)))


(deftest
 t18_l193
 (is
  ((fn
    [_]
    (let
     [data
      {:cohort ["a" "a" "a" "a" "b" "b" "b" "b"],
       :score [1 2 3 4 5 6 7 9],
       :site ["m" "m" "n" "n" "m" "m" "n" "n"]}]
     (every?
      (fn
       [lay]
       (=
        :dodge
        (->
         (lay data :cohort :score {:color :site})
         pj/plan
         :panels
         first
         :layers
         first
         :position)))
      [pj/lay-bar pj/lay-lollipop pj/lay-boxplot pj/lay-violin])))
   v15_l174)))


(def
 v20_l216
 (kind/table
  {:column-names ["Mark" "Shape" "Used by"],
   :row-maps
   (for
    [mk (distinct-in-order :mark)]
    {"Mark" (kind/code (pr-str mk)),
     "Shape" (pj/mark-doc mk),
     "Used by" (used-by :mark mk)})}))


(deftest
 t21_l224
 (is
  ((fn
    [t]
    (and
     (= 22 (count (:row-maps t)))
     (=
      :tile
      (:mark (layer-type/lookup :tile))
      (:mark (layer-type/lookup :density-2d)))
     (=
      :line
      (:mark (layer-type/lookup :line))
      (:mark (layer-type/lookup :smooth)))))
   v20_l216)))


(def
 v23_l239
 (kind/table
  {:column-names ["Stat" "What it computes" "Used by"],
   :row-maps
   (for
    [st
     (->
      (distinct-in-order :stat)
      (->> (filterv some?))
      (conj :count))]
    {"Stat" (kind/code (pr-str st)),
     "What it computes" (pj/stat-doc st),
     "Used by" (if (= :count st) "bar" (used-by :stat st))})}))


(deftest
 t24_l249
 (is
  ((fn
    [t]
    (and
     (apply
      distinct?
      (map (fn* [p1__132976#] (get p1__132976# "Stat")) (:row-maps t)))
     (not-any?
      #{"(no description)"}
      (map
       (fn* [p1__132977#] (get p1__132977# "What it computes"))
       (:row-maps t)))
     (every?
      seq
      (map
       (fn* [p1__132978#] (get p1__132978# "Used by"))
       (:row-maps t)))))
   v23_l239)))


(def
 v26_l260
 (kind/table
  {:column-names ["Position" "What it does" "Used by"],
   :row-maps
   (for
    [pos [:identity :dodge :stack :fill]]
    {"Position" (kind/code (pr-str pos)),
     "What it does" (pj/position-doc pos),
     "Used by" (used-by :position pos)})}))


(deftest t27_l268 (is ((fn [t] (pos? (count (:row-maps t)))) v26_l260)))


(def
 v29_l279
 (->
  {:cohort ["a" "a" "b" "b"],
   :site ["north" "south" "north" "south"],
   :score [3 4 5 6],
   :low [2 3 4 5],
   :high [4 5 6 7]}
  (pj/pose :cohort :score {:color :site})
  pj/lay-bar
  (pj/lay-errorbar {:y-min :low, :y-max :high, :position :dodge})))


(deftest
 t30_l288
 (is
  ((fn
    [v]
    (let
     [outlines
      (fn
       [pose]
       (->>
        (pj/plot pose)
        (tree-seq coll? seq)
        (filter map?)
        (keep :points)
        (filter string?)
        (map
         (fn
          [s]
          (mapv
           (fn*
            [p1__132979#]
            (mapv parse-double (str/split p1__132979# #",")))
           (str/split s #" "))))))
      bar-centers
      (fn
       [pose]
       (->>
        (outlines pose)
        (filter (fn* [p1__132980#] (= 5 (count p1__132980#))))
        (map
         (fn
          [corners]
          (let
           [xs (map first corners)]
           (/ (+ (apply min xs) (apply max xs)) 2))))
        sort))
      error-bar-xs
      (fn
       [pose]
       (->>
        (outlines pose)
        (filter
         (fn*
          [p1__132981#]
          (and
           (= 2 (count p1__132981#))
           (= (ffirst p1__132981#) (first (second p1__132981#))))))
        (map ffirst)
        sort))
      aligned?
      (fn
       [pose]
       (let
        [centers (bar-centers pose) xs (error-bar-xs pose)]
        (and
         (= 4 (count centers) (count xs))
         (every?
          (fn* [p1__132982#] (< (abs p1__132982#) 0.1))
          (map - centers xs)))))]
     (and
      (aligned? v)
      (not (aligned? (update-in v [:layers 1] dissoc :position))))))
   v29_l279)))


(def
 v32_l329
 (kind/table
  {:column-names ["Key" "Description"],
   :row-maps
   (for
    [k layer-type/universal-mapping-keys]
    {"Key" (kind/code (pr-str k)),
     "Description" (get layer-type/layer-mapping-docs k)})}))


(deftest t33_l336 (is ((fn [t] (pos? (count (:row-maps t)))) v32_l329)))


(def
 v35_l344
 (kind/table
  {:column-names ["Layer type" "Additional keys"],
   :row-maps
   (for
    [k
     layer-type/layer-type-order
     :let
     [m (layer-type/lookup k) accepts (:accepts m)]
     :when
     (seq accepts)]
    {"Layer type" (kind/code (pr-str k)), "Additional keys" accepts})}))


(deftest
 t36_l354
 (is
  ((fn
    [t]
    (= (count layer-type/layer-type-order) (count (:row-maps t))))
   v35_l344)))


(def
 v38_l359
 (kind/table
  {:column-names ["Key" "Description"],
   :row-maps
   (for
    [[k desc] (sort-by key layer-type/layer-mapping-docs)]
    {"Key" (kind/code (pr-str k)), "Description" desc})}))


(deftest
 t39_l366
 (is
  ((fn
    [t]
    (let
     [documented
      (set (keys layer-type/layer-mapping-docs))
      in-use
      (into
       (set layer-type/universal-mapping-keys)
       (mapcat :accepts (vals (layer-type/registered))))]
     (and
      (= (count documented) (count (:row-maps t)))
      (empty? (remove documented in-use))
      (empty? (remove in-use documented)))))
   v38_l359)))
