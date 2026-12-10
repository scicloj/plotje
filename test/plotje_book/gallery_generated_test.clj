(ns
 plotje-book.gallery-generated-test
 (:require
  [scicloj.plotje.api :as pj]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [tablecloth.api :as tc]
  [tech.v3.datatype.functional :as dfn]
  [fastmath.stats :as fstats]
  [fastmath.random :as rng]
  [clojure.test :refer [deftest is]]))


(def
 v3_l30
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy {:color :class})
  pj/lay-point
  pj/lay-smooth
  (pj/options
   {:title "Fuel Efficiency by Engine Size",
    :x-label "Engine Displacement (L)",
    :y-label "Highway MPG"})))


(deftest
 t4_l38
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v3_l30)))


(def
 v6_l51
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 500 {:seed 1, :repeat? false})
  (pj/pose :carat :price {:color :cut, :size :depth})
  pj/lay-point
  (pj/options
   {:title "Diamond Price vs Carat (bubble)",
    :x-label "Carat",
    :y-label "Price (USD)"})))


(deftest
 t7_l59
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 500 (:points s)))) v6_l51)))


(def
 v9_l67
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill {:color :sex})
  pj/lay-point
  (pj/options
   {:title "Total Bill by Day",
    :x-label "Day",
    :y-label "Total Bill (USD)"})))


(deftest
 t10_l74
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 244 (:points s)))) v9_l67)))


(def
 v12_l84
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :price)
  pj/lay-histogram
  (pj/options
   {:title "Distribution of Diamond Prices",
    :x-label "Price (USD)",
    :y-label "Count"})))


(deftest
 t13_l91
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s)))) v12_l84)))


(def
 v15_l96
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :price {:color :cut})
  pj/lay-histogram
  (pj/options
   {:title "Diamond Prices by Cut",
    :x-label "Price (USD)",
    :y-label "Count"})))


(deftest
 t16_l103
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (< 1 (:polygons s)))) v15_l96)))


(def
 v18_l111
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :carat {:color :cut})
  pj/lay-density
  (pj/options
   {:title "Carat Distribution by Cut",
    :x-label "Carat",
    :y-label "Density"})))


(deftest
 t19_l118
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v18_l111)))


(def
 v21_l123
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 500 {:seed 1, :repeat? false})
  (pj/pose :carat)
  pj/lay-density
  pj/lay-rug
  (pj/options
   {:title "Carat Distribution with Rug",
    :x-label "Carat",
    :y-label "Density"})))


(deftest
 t22_l132
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (pos? (:lines s)))))
   v21_l123)))


(def
 v24_l141
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill {:color :day})
  pj/lay-boxplot
  (pj/options
   {:title "Total Bill by Day",
    :x-label "Day",
    :y-label "Total Bill (USD)"})))


(deftest
 t25_l148
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v24_l141)))


(def
 v27_l153
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-boxplot
  pj/lay-point
  (pj/options
   {:title "Total Bill by Day (box + points)",
    :x-label "Day",
    :y-label "Total Bill (USD)"})))


(deftest
 t28_l161
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (pos? (:points s)))))
   v27_l153)))


(def
 v30_l170
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill {:color :day})
  pj/lay-violin
  (pj/options
   {:title "Total Bill by Day (violin)",
    :x-label "Day",
    :y-label "Total Bill (USD)"})))


(deftest
 t31_l177
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v30_l170)))


(def
 v33_l182
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill {:color :day})
  pj/lay-violin
  pj/lay-boxplot
  (pj/options
   {:title "Total Bill Distribution by Day",
    :x-label "Day",
    :y-label "Total Bill (USD)"})))


(deftest
 t34_l190
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v33_l182)))


(def
 v36_l198
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :cut :price)
  pj/lay-ridgeline
  (pj/options
   {:title "Price Distribution by Cut (ridgeline)",
    :x-label "Cut",
    :y-label "Price (USD)"})))


(deftest
 t37_l205
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v36_l198)))


(def
 v39_l215
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :cut)
  pj/lay-bar
  (pj/options
   {:title "Diamond Count by Cut", :x-label "Cut", :y-label "Count"})))


(deftest
 t40_l222
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v39_l215)))


(def
 v42_l232
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :cut)
  pj/lay-bar
  (pj/coord :flip)
  (pj/options
   {:title "Diamond Count by Cut (horizontal)",
    :x-label "Cut",
    :y-label "Count"})))


(deftest
 t43_l240
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v42_l232)))


(deftest
 t44_l243
 (is
  ((fn
    [v]
    (let
     [bars
      (fn
       [pose]
       (->>
        (pj/plot pose)
        (tree-seq coll? seq)
        (filter
         (fn*
          [p1__79505#]
          (and (vector? p1__79505#) (= :polygon (first p1__79505#)))))
        set))]
     (=
      (bars v)
      (bars
       (->
        (rdatasets/ggplot2-diamonds)
        (pj/lay-bar {:y :cut})
        (pj/options
         {:title "Diamond Count by Cut (horizontal)",
          :x-label "Count",
          :y-label "Cut"}))))))
   v42_l232)))


(def
 v46_l263
 (def
  mpg-mfr-counts
  (->
   (rdatasets/ggplot2-mpg)
   (tc/group-by [:manufacturer])
   (tc/aggregate {:count tc/row-count})
   (tc/order-by [:count] :desc)
   (tc/select-rows (range 8)))))


(def
 v47_l270
 (->
  mpg-mfr-counts
  (pj/pose :manufacturer :count)
  pj/lay-lollipop
  (pj/options
   {:title "Top Manufacturers by Number of Cars",
    :x-label "Manufacturer",
    :y-label "Count"})))


(deftest
 t48_l277
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v47_l270)))


(def
 v50_l283
 (->
  mpg-mfr-counts
  (pj/pose :manufacturer :count)
  pj/lay-lollipop
  (pj/coord :flip)
  (pj/options
   {:title "Top Manufacturers (horizontal lollipop)",
    :x-label "Manufacturer",
    :y-label "Count"})))


(deftest
 t51_l291
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v50_l283)))


(def
 v53_l302
 (->
  (rdatasets/ggplot2-economics)
  (pj/pose :date :unemploy)
  pj/lay-line
  (pj/options
   {:title "US Unemployment Over Time",
    :x-label "Date",
    :y-label "Unemployed (thousands)"})))


(deftest
 t54_l309
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:lines s)))) v53_l302)))


(def
 v56_l314
 (->
  (rdatasets/gapminder-gapminder)
  (tc/select-rows
   (fn*
    [p1__79506#]
    (#{"Australia" "Brazil" "Japan" "Nigeria" "Germany"}
     (:country p1__79506#))))
  (pj/pose :year :life-exp {:color :country})
  pj/lay-line
  pj/lay-point
  (pj/options
   {:title "Life Expectancy Over Time",
    :x-label "Year",
    :y-label "Life Expectancy"})))


(deftest
 t57_l324
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:points s)))))
   v56_l314)))


(def
 v59_l333
 (->
  (rdatasets/ggplot2-economics)
  (pj/pose :date :unemploy)
  pj/lay-area
  (pj/options
   {:title "US Unemployment Over Time (area)",
    :x-label "Date",
    :y-label "Unemployed (thousands)"})))


(deftest
 t60_l340
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 1 (:polygons s)))) v59_l333)))


(def
 v62_l350
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 2000 {:seed 1, :repeat? false})
  (pj/pose :carat :price)
  pj/lay-density-2d
  (pj/options
   {:title "Diamond Carat vs Price (density)",
    :x-label "Carat",
    :y-label "Price (USD)"})))


(deftest
 t63_l358
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:visible-tiles s))))
   v62_l350)))


(def
 v65_l366
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :total-bill :tip {:color :sex})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options
   {:title "Tip vs Total Bill (with regression)",
    :x-label "Total Bill (USD)",
    :y-label "Tip (USD)"})))


(deftest
 t66_l374
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v65_l366)))


(def
 v68_l384
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  (pj/lay-point {:color :species})
  pj/lay-contour
  (pj/options
   {:title "Iris Sepal Dimensions (contour)",
    :x-label "Sepal Length",
    :y-label "Sepal Width"})))


(deftest
 t69_l392
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v68_l384)))


(def
 v71_l403
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy {:color :class})
  pj/lay-point
  (pj/facet :drv)
  (pj/options
   {:title "Highway MPG by Engine Size, faceted by Drive",
    :x-label "Displacement",
    :y-label "Highway MPG"})))


(deftest
 t72_l411
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:panels s)))) v71_l403)))


(def
 v74_l416
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :hwy)
  pj/lay-histogram
  (pj/facet :drv)
  (pj/options
   {:title "Highway MPG by Drive Type",
    :x-label "Highway MPG",
    :y-label "Count"})))


(deftest
 t75_l424
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:panels s)))) v74_l416)))


(def
 v77_l436
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:color :species})
  (pj/matrix [:sepal-length :sepal-width :petal-length :petal-width])
  (pj/options {:title "Iris SPLOM"})))


(deftest
 t78_l441
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 16 (:panels s))
      (= (* 12 150) (:points s))
      (pos? (:polygons s)))))
   v77_l436)))


(def
 v80_l453
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day {:color :sex})
  (pj/lay-bar {:position :stack})
  (pj/options
   {:title "Tips by Day and Sex (stacked bar)",
    :x-label "Day",
    :y-label "Count"})))


(deftest
 t81_l460
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 8 (:polygons s)))))
   v80_l453)))


(def
 v83_l466
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day {:color :sex})
  (pj/lay-bar {:position :fill})
  (pj/options
   {:title "Proportion by Day and Sex",
    :x-label "Day",
    :y-label "Proportion"})))


(deftest
 t84_l473
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 8 (:polygons s)))))
   v83_l466)))


(def
 v86_l482
 (->
  (rdatasets/gapminder-gapminder)
  (tc/group-by [:year :continent])
  (tc/aggregate {:pop (fn [ds] (dfn/sum (ds :pop)))})
  (tc/order-by [:year :continent])
  (pj/pose :year :pop {:color :continent})
  (pj/lay-area {:position :stack})
  (pj/options
   {:title "World Population by Continent",
    :x-label "Year",
    :y-label "Population"})))


(deftest
 t87_l492
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v86_l482)))


(def
 v89_l502
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :cut)
  pj/lay-bar
  (pj/coord :polar)
  (pj/options {:title "Diamond Cut (rose chart)"})))


(deftest
 t90_l508
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 5 (:polygons s)))) v89_l502)))


(def
 v92_l514
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day)
  pj/lay-bar
  (pj/coord :polar)
  (pj/options {:title "Tips Count by Day (Rose)"})))


(deftest
 t93_l520
 (is ((fn [v] (= 4 (:polygons (pj/svg-summary v)))) v92_l514)))


(def
 v95_l525
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :class)
  pj/lay-bar
  (pj/coord :polar)
  (pj/options {:title "Car Count by Class (Rose)"})))


(deftest
 t96_l531
 (is ((fn [v] (= 7 (:polygons (pj/svg-summary v)))) v95_l525)))


(def
 v98_l536
 (->
  {:day ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"],
   :hours [8 7 6 9 5 3 4]}
  (pj/lay-bar :day :hours)
  (pj/coord :polar)
  (pj/options {:title "Weekly Working Hours (Polar)"})))


(deftest
 t99_l542
 (is ((fn [v] (= 7 (:polygons (pj/svg-summary v)))) v98_l536)))


(def
 v101_l550
 (->
  (rdatasets/datasets-mtcars)
  (pj/pose :wt :mpg)
  pj/lay-point
  (pj/lay-text {:text :rownames})
  (pj/options
   {:title "Motor Trend Cars",
    :x-label "Weight (1000 lbs)",
    :y-label "Miles per Gallon"})))


(deftest
 t102_l558
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (count (:texts s))))))
   v101_l550)))


(def
 v104_l565
 (->
  (rdatasets/datasets-mtcars)
  (pj/pose :wt :mpg)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model, :confidence-band true})
  (pj/options
   {:title "Weight vs MPG with Linear Fit",
    :x-label "Weight (1000 lbs)",
    :y-label "Miles per Gallon"})))


(deftest
 t105_l573
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v104_l565)))


(def
 v107_l582
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:color :sex})
  (pj/options {:title "Tips by Day and Gender"})))


(deftest
 t108_l586
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v107_l582)))


(def
 v110_l596
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/lay-point :carat :price {:alpha 0.1})
  (pj/scale :y :log)
  (pj/options
   {:title "Diamond Price by Carat (Log Scale)",
    :x-label "Carat",
    :y-label "Price (US dollars)",
    :format :bufimg})))


(deftest
 t111_l604
 (is
  ((fn [v] (instance? java.awt.image.BufferedImage (pj/plot v)))
   v110_l596)))


(def
 v113_l609
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-summary :day :total-bill {:color :sex})
  (pj/options {:title "Average Bill with Standard Error"})))


(deftest
 t114_l613
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:points s)))) v113_l609)))


(def
 v116_l619
 (->
  (rdatasets/gapminder-gapminder)
  (tc/select-rows (fn* [p1__79507#] (= 2007 (:year p1__79507#))))
  (pj/lay-point :gdp-percap :life-exp {:color :continent, :size :pop})
  (pj/scale :x :log)
  (pj/options
   {:title "Gapminder 2007: Life Expectancy vs GDP",
    :x-label "GDP per Capita (log)",
    :y-label "Life Expectancy"})))


(deftest
 t117_l627
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v116_l619)))


(def
 v119_l632
 (->
  (rdatasets/gapminder-gapminder)
  (tc/select-rows
   (fn*
    [p1__79508#]
    (#{"Brazil" "United States" "Japan" "China" "India"}
     (:country p1__79508#))))
  (pj/lay-line :year :life-exp {:color :country})
  (pj/options
   {:title "Life Expectancy Over Time",
    :x-label "Year",
    :y-label "Life Expectancy"})))


(deftest
 t120_l639
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v119_l632)))


(def
 v122_l644
 (->
  (rdatasets/ggplot2-economics)
  (pj/lay-step :date :unemploy)
  (pj/options
   {:title "US Unemployment (Step)",
    :x-label "Date",
    :y-label "Unemployed (thousands)"})))


(deftest
 t123_l650
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v122_l644)))


(def
 v125_l655
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length)
  pj/lay-density
  pj/lay-rug
  (pj/options {:title "Iris Sepal Length: Density + Rug"})))


(deftest
 t126_l661
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v125_l655)))


(def
 v128_l666
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :total-bill :tip {:color :smoker})
  pj/lay-point
  (pj/lay-smooth {:confidence-band true})
  (pj/options
   {:title "Tips: Bill vs Tip by Smoking Status",
    :x-label "Total Bill ($)",
    :y-label "Tip ($)"})))


(deftest
 t129_l674
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v128_l666)))


(def
 v131_l681
 (->
  (rdatasets/ggplot2-mpg)
  (pj/lay-histogram :hwy {:color :drv})
  (pj/facet :drv)
  (pj/options {:title "Highway MPG by Drive Type"})))


(deftest
 t132_l686
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (= 3 (:panels s)))) v131_l681)))


(def
 v134_l692
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/lay-rule-h {:y-intercept 3.0})
  (pj/lay-rule-v {:x-intercept 6.0})
  (pj/lay-band-v {:x-min 5.0, :x-max 6.0, :alpha 0.1})
  (pj/options {:title "Iris with Reference Lines and Band"})))


(deftest
 t135_l699
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (pos? (:lines s)))))
   v134_l692)))


(def
 v137_l706
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-violin
  pj/lay-boxplot
  (pj/options {:title "Total Bill Distribution by Day"})))


(deftest
 t138_l712
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (pos? (:polygons s))))
   v137_l706)))


(def
 v140_l721
 (->
  (rdatasets/datasets-mtcars)
  (tc/order-by :mpg)
  (pj/lay-lollipop :rownames :mpg)
  (pj/coord :flip)
  (pj/options {:title "Cars Ranked by MPG"})))


(deftest
 t141_l727
 (is
  ((fn
    [v]
    (let
     [mtcars
      (rdatasets/datasets-mtcars)
      by-name
      (zipmap (:rownames mtcars) (:mpg mtcars))
      cars
      (-> v pj/plan :panels first :y-domain)]
     (and
      (= 32 (:points (pj/svg-summary v)))
      (= 32 (count cars))
      (apply <= (map by-name cars)))))
   v140_l721)))


(def
 v143_l743
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:position :fill, :color :sex})
  (pj/options {:title "Gender Proportion by Day (100% stacked)"})))


(deftest
 t144_l747
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v143_l743)))


(def
 v146_l756
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length)
  (pj/lay-histogram {:normalize :density})
  (pj/lay-density {:color "steelblue", :alpha 0.4})
  (pj/options {:title "Sepal Length: Histogram + Density Curve"})))


(deftest
 t147_l762
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v146_l756)))


(def
 v149_l769
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/coord :fixed)
  (pj/options {:title "Iris Sepals (Equal Aspect Ratio)"})))


(deftest
 t150_l774
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v149_l769)))


(def
 v152_l779
 (->
  {:category ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"],
   :value [120 200 150 80 70 110 130]}
  (pj/lay-bar :category :value)
  (pj/options {:title "Weekly Sales"})))


(deftest
 t153_l784
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v152_l779)))


(def
 v155_l789
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :sepal-length {:color :species})
  (pj/options
   {:title "Sepal Length by Species", :x-label "Sepal Length (cm)"})))


(deftest
 t156_l794
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v155_l789)))


(def
 v158_l799
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:confidence-band true})
  (pj/options {:title "Iris: Scatter + LOESS by Species"})))


(deftest
 t159_l805
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v158_l799)))


(def
 v161_l812
 (->
  (rdatasets/datasets-iris)
  (pj/lay-summary :species :sepal-length)
  (pj/options {:title "Mean Sepal Length +/- SE by Species"})))


(deftest
 t162_l816
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v161_l812)))


(def
 v164_l821
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  pj/lay-rug
  (pj/options {:title "Iris: Scatter with Rug Marks"})))


(deftest
 t165_l827
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v164_l821)))


(def
 v167_l841
 (->
  (rdatasets/ggplot2-economics)
  (pj/pose :date :unemploy)
  pj/lay-step
  pj/lay-area
  (pj/options
   {:title "US Unemployment (Step Area)",
    :x-label "Date",
    :y-label "Unemployed (thousands)"})))


(deftest
 t168_l849
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:polygons s)))))
   v167_l841)))


(def
 v170_l858
 (->
  (rdatasets/ggplot2-economics)
  (pj/pose :date :psavert)
  pj/lay-area
  pj/lay-line
  (pj/options
   {:title "US Personal Savings Rate",
    :x-label "Date",
    :y-label "Savings Rate (%)"})))


(deftest
 t171_l866
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (pos? (:lines s)))))
   v170_l858)))


(def
 v173_l873
 (->
  (rdatasets/ggplot2-txhousing)
  (tc/select-rows
   (fn*
    [p1__79509#]
    (#{"Houston" "Dallas" "San Antonio" "Austin"} (:city p1__79509#))))
  (pj/pose :date :median {:color :city})
  pj/lay-line
  (pj/options
   {:title "Texas Median Home Prices",
    :x-label "Date",
    :y-label "Median Price ($)"})))


(deftest
 t174_l881
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v173_l873)))


(def
 v176_l890
 (->
  (rdatasets/lme4-sleepstudy)
  (pj/pose :days :reaction {:group :subject})
  pj/lay-line
  pj/lay-point
  (pj/options
   {:title "Sleep Deprivation: Reaction Time by Subject",
    :x-label "Days of Sleep Deprivation",
    :y-label "Reaction Time (ms)"})))


(deftest
 t177_l898
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 18 (:lines s)) (= 180 (:points s)))))
   v176_l890)))


(def
 v179_l905
 (->
  (rdatasets/lme4-sleepstudy)
  (tc/select-rows
   (fn* [p1__79510#] (= "308" (str (:subject p1__79510#)))))
  (pj/pose :days :reaction)
  pj/lay-step
  pj/lay-point
  (pj/options
   {:title "Subject 308: Reaction Time (Step)",
    :x-label "Days",
    :y-label "Reaction Time (ms)"})))


(deftest
 t180_l914
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:lines s)) (pos? (:points s)))))
   v179_l905)))


(def
 v182_l924
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions :waiting)
  pj/lay-point
  (pj/options
   {:title "Old Faithful Geyser",
    :x-label "Eruption Duration (min)",
    :y-label "Waiting Time (min)"})))


(deftest
 t183_l931
 (is ((fn [v] (= 272 (:points (pj/svg-summary v)))) v182_l924)))


(def
 v185_l936
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions :waiting)
  pj/lay-point
  pj/lay-smooth
  (pj/options
   {:title "Old Faithful with LOESS",
    :x-label "Eruption Duration (min)",
    :y-label "Waiting Time (min)"})))


(deftest
 t186_l944
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 272 (:points s)) (pos? (:lines s)))))
   v185_l936)))


(def
 v188_l955
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/lay-point :carat :price {:alpha 0.05})
  (pj/options
   {:title "Diamond Price vs Carat (alpha = 0.05)",
    :x-label "Carat",
    :y-label "Price (US dollars)",
    :format :bufimg})))


(deftest
 t189_l962
 (is
  ((fn [v] (instance? java.awt.image.BufferedImage (pj/plot v)))
   v188_l955)))


(def
 v191_l969
 (->
  (rdatasets/datasets-mtcars)
  (pj/lay-point :wt :mpg {:color :hp})
  (pj/options
   {:title "Cars: Color by Horsepower",
    :x-label "Weight (1000 lbs)",
    :y-label "Miles per Gallon"})))


(deftest
 t192_l975
 (is ((fn [v] (= 32 (:points (pj/svg-summary v)))) v191_l969)))


(def
 v194_l980
 (->
  (rdatasets/datasets-mtcars)
  (pj/lay-point :hp :mpg {:color :cyl, :size :disp})
  (pj/options
   {:title "Cars: Color by Cylinders, Size by Displacement",
    :x-label "Horsepower",
    :y-label "Miles per Gallon"})))


(deftest
 t195_l986
 (is ((fn [v] (= 32 (:points (pj/svg-summary v)))) v194_l980)))


(def
 v197_l991
 (->
  (tc/select-rows
   (rdatasets/gapminder-gapminder)
   (fn* [p1__79511#] (= 2007 (:year p1__79511#))))
  (pj/lay-point
   :gdp-percap
   :life-exp
   {:color :continent, :size :pop, :alpha 0.6})
  (pj/scale :x :log)
  (pj/options
   {:title "Gapminder 2007",
    :x-label "GDP per Capita (log)",
    :y-label "Life Expectancy"})))


(deftest
 t198_l998
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v197_l991)))


(def
 v200_l1003
 (->
  (rdatasets/ggplot2-midwest)
  (pj/lay-point
   :percollege
   :percbelowpoverty
   {:color :state, :size :poptotal, :alpha 0.5})
  (pj/options
   {:title "Midwest: College Education vs Poverty",
    :x-label "Percent College Educated",
    :y-label "Percent Below Poverty"})))


(deftest
 t201_l1009
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v200_l1003)))


(def
 v203_l1014
 (def
  msleep
  (tc/drop-missing
   (rdatasets/ggplot2-msleep)
   [:sleep-total :bodywt :brainwt :vore])))


(def
 v204_l1017
 (->
  msleep
  (pj/lay-point :bodywt :brainwt {:color :vore})
  (pj/scale :x :log)
  (pj/scale :y :log)
  (pj/options
   {:title "Mammal Body vs Brain Weight (log-log)",
    :x-label "Body Weight (kg, log)",
    :y-label "Brain Weight (kg, log)"})))


(deftest
 t205_l1025
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v204_l1017)))


(def
 v207_l1030
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :petal-length {:color :species})
  pj/lay-point
  (pj/coord :fixed)
  (pj/options
   {:title "Iris: Sepal vs Petal Length (1:1 Aspect)",
    :x-label "Sepal Length",
    :y-label "Petal Length"})))


(deftest
 t208_l1038
 (is ((fn [v] (= 150 (:points (pj/svg-summary v)))) v207_l1030)))


(def
 v210_l1046
 (->
  (rdatasets/datasets-mtcars)
  (tc/order-by [:mpg] :desc)
  (tc/select-rows (range 5))
  (pj/pose :wt :mpg)
  pj/lay-point
  (pj/lay-label {:text :rownames, :align-x :center, :offset-y -16})
  (pj/options
   {:title "Top 5 Most Fuel Efficient Cars",
    :x-label "Weight (1000 lbs)",
    :y-label "Miles per Gallon"})))


(deftest
 t211_l1056
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 5 (:points s)) (pos? (count (:texts s))))))
   v210_l1046)))


(def
 v213_l1063
 (->
  (rdatasets/datasets-iris)
  (pj/pose :petal-length :petal-width {:color :species})
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/options
   {:title "Iris Petals with Linear Fit per Species",
    :x-label "Petal Length",
    :y-label "Petal Width"})))


(deftest
 t214_l1071
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (= 3 (:lines s)))))
   v213_l1063)))


(def
 v216_l1078
 (->
  (rdatasets/datasets-mtcars)
  (pj/pose :wt :mpg)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model, :confidence-band true})
  (pj/options
   {:title "Weight vs MPG with 95% Confidence Band",
    :x-label "Weight (1000 lbs)",
    :y-label "Miles per Gallon"})))


(deftest
 t217_l1086
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 32 (:points s)) (pos? (:lines s)) (pos? (:polygons s)))))
   v216_l1078)))


(def
 v219_l1096
 (->
  (rdatasets/datasets-mtcars)
  (pj/pose :wt :mpg)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  pj/lay-smooth
  (pj/options
   {:title "Cars: Linear Model and LOESS Smoothers",
    :x-label "Weight (1000 lbs)",
    :y-label "Miles per Gallon"})))


(deftest
 t220_l1105
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 32 (:points s)) (>= (:lines s) 2))))
   v219_l1096)))


(def
 v222_l1115
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions)
  (pj/lay-histogram {:normalize :density, :binwidth 0.25})
  (pj/lay-density {:color "steelblue", :alpha 0.4})
  (pj/options
   {:title "Old Faithful: Histogram + Density",
    :x-label "Eruption Duration (min)",
    :y-label "Density"})))


(deftest
 t223_l1123
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v222_l1115)))


(def
 v225_l1128
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions)
  pj/lay-density
  pj/lay-rug
  (pj/options
   {:title "Old Faithful: Density with Rug",
    :x-label "Eruption Duration (min)",
    :y-label "Density"})))


(deftest
 t226_l1136
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (pos? (:lines s)))))
   v225_l1128)))


(def
 v228_l1143
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :depth)
  pj/lay-density
  (pj/options
   {:title "Distribution of Diamond Depth",
    :x-label "Depth (%)",
    :y-label "Density"})))


(deftest
 t229_l1150
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v228_l1143)))


(def
 v231_l1155
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :depth)
  (pj/lay-histogram {:normalize :density})
  (pj/lay-density {:color "steelblue", :alpha 0.4})
  (pj/options
   {:title "Diamond Depth: Histogram + Density",
    :x-label "Depth (%)",
    :y-label "Density"})))


(deftest
 t232_l1163
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v231_l1155)))


(def
 v234_l1168
 (->
  (rdatasets/datasets-iris)
  (pj/lay-density :petal-width {:color :species})
  (pj/options
   {:title "Iris Petal Width by Species",
    :x-label "Petal Width (cm)",
    :y-label "Density"})))


(deftest
 t235_l1174
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v234_l1168)))


(def
 v237_l1179
 (->
  msleep
  (pj/lay-density :sleep-total {:color :vore})
  (pj/options
   {:title "Sleep Duration by Diet Type",
    :x-label "Total Sleep (hours)",
    :y-label "Density"})))


(deftest
 t238_l1185
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v237_l1179)))


(def
 v240_l1190
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :waiting)
  (pj/lay-histogram {:bins 15})
  (pj/options
   {:title "Waiting Time Between Eruptions (15 bins)",
    :x-label "Waiting Time (min)",
    :y-label "Count"})))


(deftest
 t241_l1197
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v240_l1190)))


(def
 v243_l1202
 (->
  (let
   [r (rng/rng :jdk 7)]
   {:value
    (repeatedly
     500
     (fn*
      []
      (+
       (* 2.0 (rng/drandom r))
       (* 2.0 (rng/drandom r))
       (* 2.0 (rng/drandom r))
       -3.0)))})
  (pj/pose :value)
  (pj/lay-histogram {:bins 30, :normalize :density})
  (pj/lay-density {:color "steelblue", :alpha 0.4})
  (pj/options
   {:title "Simulated Distribution: Histogram + Density",
    :x-label "Value",
    :y-label "Density"})))


(deftest
 t244_l1214
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v243_l1202)))


(def
 v246_l1219
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :class :hwy {:color :class})
  pj/lay-boxplot
  (pj/options
   {:title "Highway MPG by Vehicle Class",
    :x-label "Class",
    :y-label "Highway MPG"})))


(deftest
 t247_l1226
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v246_l1219)))


(def
 v249_l1231
 (->
  (rdatasets/datasets-iris)
  (pj/pose :species :sepal-length {:color :species})
  pj/lay-boxplot
  (pj/coord :flip)
  (pj/options
   {:title "Iris Sepal Length (Horizontal Box)",
    :x-label "Species",
    :y-label "Sepal Length (cm)"})))


(deftest
 t250_l1239
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v249_l1231)))


(def
 v252_l1246
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill {:color :sex})
  pj/lay-boxplot
  (pj/options
   {:title "Total Bill by Day and Gender (Grouped Boxplot)",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t253_l1253
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v252_l1246)))


(def
 v255_l1258
 (->
  (rdatasets/datasets-iris)
  (pj/pose :species :sepal-width {:color :species})
  pj/lay-violin
  (pj/options
   {:title "Iris Sepal Width (Violin)",
    :x-label "Species",
    :y-label "Sepal Width (cm)"})))


(deftest
 t256_l1265
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v255_l1258)))


(def
 v258_l1270
 (->
  (rdatasets/datasets-iris)
  (pj/pose :species :petal-width {:color :species})
  pj/lay-violin
  (pj/coord :flip)
  (pj/options
   {:title "Iris Petal Width (Horizontal Violin)",
    :x-label "Species",
    :y-label "Petal Width (cm)"})))


(deftest
 t259_l1278
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v258_l1270)))


(def
 v261_l1286
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-violin
  pj/lay-point
  (pj/options
   {:title "Tips: Violin with Individual Points",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t262_l1294
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (= 244 (:points s)))))
   v261_l1286)))


(def
 v264_l1303
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-violin
  pj/lay-boxplot
  pj/lay-point
  (pj/options
   {:title "Tips: Violin + Boxplot + Points",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t265_l1312
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (pos? (:points s)))))
   v264_l1303)))


(def
 v267_l1319
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :smoker :total-bill {:color :smoker})
  pj/lay-violin
  (pj/options
   {:title "Total Bill by Smoking Status",
    :x-label "Smoker",
    :y-label "Total Bill ($)"})))


(deftest
 t268_l1326
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v267_l1319)))


(def
 v270_l1331
 (->
  (rdatasets/datasets-iris)
  (pj/pose :species :petal-length)
  pj/lay-ridgeline
  (pj/options
   {:title "Iris Petal Length by Species (Ridgeline)",
    :x-label "Species",
    :y-label "Petal Length (cm)"})))


(deftest
 t271_l1338
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v270_l1331)))


(def
 v273_l1343
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :color :price)
  pj/lay-ridgeline
  (pj/options
   {:title "Diamond Price by Color Grade (Ridgeline)",
    :x-label "Color",
    :y-label "Price ($)"})))


(deftest
 t274_l1350
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v273_l1343)))


(def
 v276_l1355
 (def
  airquality
  (->
   (rdatasets/datasets-airquality)
   (tc/drop-missing :ozone)
   (tc/add-column
    :month-name
    (fn
     [ds]
     (map
      (fn*
       [p1__79512#]
       (get {5 "May", 6 "Jun", 7 "Jul", 8 "Aug", 9 "Sep"} p1__79512#))
      (ds :month)))))))


(def
 v277_l1362
 (->
  airquality
  (pj/pose :month-name :ozone {:color :month-name})
  pj/lay-boxplot
  (pj/options
   {:title "New York Ozone by Month",
    :x-label "Month",
    :y-label "Ozone (ppb)"})))


(deftest
 t278_l1369
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v277_l1362)))


(def
 v280_l1377
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :class)
  pj/lay-bar
  (pj/options
   {:title "Vehicle Count by Class",
    :x-label "Class",
    :y-label "Count"})))


(deftest
 t281_l1384
 (is ((fn [v] (= 7 (:polygons (pj/svg-summary v)))) v280_l1377)))


(def
 v283_l1391
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-bar :day {:color :sex})
  (pj/options
   {:title "Tips Count by Day and Gender",
    :x-label "Day",
    :y-label "Count"})))


(deftest
 t284_l1397
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v283_l1391)))


(def
 v286_l1402
 (->
  {:country ["US" "China" "Japan" "Germany" "UK" "India" "France"],
   :gdp [21.4 14.7 5.1 3.8 2.8 2.7 2.6]}
  (pj/lay-bar :gdp :country)
  (pj/options
   {:title "GDP by Country (2019)",
    :x-label "GDP (Trillion $)",
    :y-label "Country"})))


(deftest
 t287_l1409
 (is ((fn [v] (= 7 (:polygons (pj/svg-summary v)))) v286_l1402)))


(def
 v289_l1416
 (->
  {:metric
   ["Quality"
    "Speed"
    "Usability"
    "Reliability"
    "Support"
    "Price"
    "Design"
    "Docs"],
   :score [-30 -20 -10 5 15 25 35 45]}
  (pj/lay-bar :score :metric)
  (pj/lay-rule-v {:x-intercept 0})
  (pj/options
   {:title "Customer Satisfaction Scores",
    :x-label "Net Score",
    :y-label "Metric"})))


(deftest
 t290_l1424
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 8 (:polygons s)) (pos? (:lines s)))))
   v289_l1416)))


(def
 v292_l1431
 (->
  (rdatasets/ggplot2-mpg)
  (tc/group-by [:manufacturer])
  (tc/aggregate {:mean-hwy (fn [ds] (dfn/mean (ds :hwy)))})
  (tc/order-by :mean-hwy)
  (pj/lay-lollipop :manufacturer :mean-hwy)
  (pj/coord :flip)
  (pj/options
   {:title "Mean Highway MPG by Manufacturer",
    :x-label "Manufacturer",
    :y-label "Mean Highway MPG"})))


(deftest
 t293_l1441
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 15 (:points s)) (pos? (:lines s)))))
   v292_l1431)))


(def
 v295_l1448
 (->
  (rdatasets/datasets-iris)
  (tc/group-by [:species])
  (tc/aggregate {:mean-sl (fn [ds] (fstats/mean (ds :sepal-length)))})
  (pj/lay-lollipop :species :mean-sl)
  (pj/coord :flip)
  (pj/options
   {:title "Mean Sepal Length by Species",
    :x-label "Species",
    :y-label "Mean Sepal Length (cm)"})))


(deftest
 t296_l1457
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (pos? (:lines s)))))
   v295_l1448)))


(def
 v298_l1467
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions :waiting)
  pj/lay-density-2d
  (pj/options
   {:title "Old Faithful: 2D Density",
    :x-label "Eruption Duration (min)",
    :y-label "Waiting Time (min)"})))


(deftest
 t299_l1474
 (is ((fn [v] (pos? (:visible-tiles (pj/svg-summary v)))) v298_l1467)))


(def
 v301_l1483
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions :waiting)
  pj/lay-density-2d
  (pj/lay-point {:color "white", :alpha 0.6})
  (pj/options
   {:title "Old Faithful: Scatter + Density",
    :x-label "Eruption Duration (min)",
    :y-label "Waiting Time (min)"})))


(deftest
 t302_l1491
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 272 (:points s)) (pos? (:visible-tiles s)))))
   v301_l1483)))


(def
 v304_l1498
 (->
  (rdatasets/datasets-faithful)
  (pj/pose :eruptions :waiting)
  pj/lay-point
  pj/lay-contour
  (pj/options
   {:title "Old Faithful: Scatter + Contour",
    :x-label "Eruption Duration (min)",
    :y-label "Waiting Time (min)"})))


(deftest
 t305_l1506
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 272 (:points s)) (pos? (:lines s)))))
   v304_l1498)))


(def
 v307_l1513
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :petal-length)
  pj/lay-contour
  (pj/options
   {:title "Iris: Sepal vs Petal Length Contour",
    :x-label "Sepal Length",
    :y-label "Petal Length"})))


(deftest
 t308_l1520
 (is ((fn [v] (pos? (:lines (pj/svg-summary v)))) v307_l1513)))


(def
 v310_l1527
 (->
  (rdatasets/ggplot2-faithfuld)
  (pj/pose :eruptions :waiting {:fill :density})
  pj/lay-tile
  (pj/options
   {:title "Old Faithful: Pre-computed Density Heatmap",
    :x-label "Eruption Duration",
    :y-label "Waiting Time"})))


(deftest
 t311_l1534
 (is ((fn [v] (pos? (:visible-tiles (pj/svg-summary v)))) v310_l1527)))


(def
 v313_l1542
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 3000 {:seed 1, :repeat? false})
  (pj/pose :carat :price)
  pj/lay-point
  pj/lay-density-2d
  (pj/options
   {:title "Diamonds: Scatter + 2D Density",
    :x-label "Carat",
    :y-label "Price ($)"})))


(deftest
 t314_l1551
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:visible-tiles s)))))
   v313_l1542)))


(def
 v316_l1558
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy)
  pj/lay-density-2d
  (pj/options
   {:title "MPG: Displacement vs Highway (Density)",
    :x-label "Displacement (L)",
    :y-label "Highway MPG"})))


(deftest
 t317_l1565
 (is ((fn [v] (pos? (:visible-tiles (pj/svg-summary v)))) v316_l1558)))


(def
 v319_l1570
 (->
  {:row (mapcat (fn* [p1__79513#] (repeat 6 p1__79513#)) (range 6)),
   :col (flatten (repeat 6 (range 6))),
   :value
   (map (fn* [p1__79514#] (Math/sin (* p1__79514# 0.5))) (range 36))}
  (pj/pose :col :row {:fill :value})
  pj/lay-tile
  (pj/options
   {:title "Synthetic Heatmap (sin wave)",
    :x-label "Column",
    :y-label "Row"})))


(deftest
 t320_l1579
 (is ((fn [v] (pos? (:visible-tiles (pj/svg-summary v)))) v319_l1570)))


(def
 v322_l1587
 (->
  (rdatasets/datasets-iris)
  (tc/group-by [:species])
  (tc/aggregate
   {:mean (fn [ds] (fstats/mean (ds :sepal-length))),
    :y-min
    (fn
     [ds]
     (-
      (fstats/mean (ds :sepal-length))
      (fstats/stddev (ds :sepal-length)))),
    :y-max
    (fn
     [ds]
     (+
      (fstats/mean (ds :sepal-length))
      (fstats/stddev (ds :sepal-length))))})
  (pj/lay-errorbar :species :mean {:y-min :y-min, :y-max :y-max})
  (pj/lay-point :species :mean)
  (pj/options
   {:title "Mean Sepal Length +/- SD by Species",
    :x-label "Species",
    :y-label "Sepal Length (cm)"})))


(deftest
 t323_l1600
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 3 (:points s)) (pos? (:lines s)))))
   v322_l1587)))


(def
 v325_l1607
 (->
  (rdatasets/reshape2-tips)
  (pj/lay-summary :day :tip {:color :sex})
  (pj/options
   {:title "Mean Tip +/- SE by Day and Gender",
    :x-label "Day",
    :y-label "Tip ($)"})))


(deftest
 t326_l1613
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v325_l1607)))


(def
 v328_l1624
 (->
  (rdatasets/ggplot2-economics)
  (pj/lay-line :date [:psavert :uempmed])
  (pj/options {:title "Savings Rate and Unemployment Duration"})))


(deftest
 t329_l1628
 (is
  ((fn
    [v]
    (and
     (=
      {:panels 1, :lines 2}
      (select-keys (pj/svg-summary v) [:panels :lines]))
     (=
      ["psavert" "uempmed"]
      (mapv :label (:entries (:legend (pj/plan v)))))))
   v328_l1624)))


(def
 v331_l1639
 (->
  (rdatasets/ggplot2-economics)
  (pj/arrange [{:x :date, :y :unemploy} {:x :date, :y :uempmed}])
  pj/lay-line
  (pj/options {:title "Unemployment: Total vs Median Duration"})))


(deftest
 t332_l1645
 (is
  ((fn
    [v]
    (=
     {:panels 2, :lines 2}
     (select-keys (pj/svg-summary v) [:panels :lines])))
   v331_l1639)))


(def
 v334_l1650
 (->
  (rdatasets/ggplot2-economics)
  (pj/arrange
   [{:x :date, :y :unemploy}
    {:x :date, :y :uempmed}
    {:x :date, :y :psavert}])
  pj/lay-line
  (pj/options {:title "US Economic Indicators"})))


(deftest
 t335_l1657
 (is
  ((fn
    [v]
    (=
     {:panels 3, :lines 3}
     (select-keys (pj/svg-summary v) [:panels :lines])))
   v334_l1650)))


(def
 v337_l1666
 (pj/arrange
  [(->
    (rdatasets/ggplot2-mpg)
    (pj/lay-point :displ :hwy)
    (pj/options {:title "Highway"}))
   (->
    (rdatasets/ggplot2-mpg)
    (pj/lay-line :displ :cty)
    (pj/options {:title "City"}))]))


(deftest
 t338_l1674
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v337_l1666)))


(def
 v340_l1684
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-point
  (pj/lay-rule-h {:y-intercept 3.0})
  (pj/lay-rule-h {:y-intercept 4.0})
  (pj/lay-rule-v {:x-intercept 5.0})
  (pj/lay-rule-v {:x-intercept 7.0})
  (pj/options
   {:title "Iris: Scatter with Reference Lines",
    :x-label "Sepal Length",
    :y-label "Sepal Width"})))


(deftest
 t341_l1695
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 150 (:points s)) (>= (:lines s) 4))))
   v340_l1684)))


(def
 v343_l1702
 (->
  (rdatasets/datasets-mtcars)
  (pj/pose :wt :mpg)
  pj/lay-point
  (pj/lay-band-h {:y-min 20, :y-max 30})
  (pj/lay-band-v {:x-min 2.5, :x-max 3.5})
  (pj/options
   {:title "Cars: Scatter with Highlight Bands",
    :x-label "Weight (1000 lbs)",
    :y-label "MPG"})))


(deftest
 t344_l1711
 (is ((fn [v] (= 32 (:points (pj/svg-summary v)))) v343_l1702)))


(def
 v346_l1716
 (->
  (rdatasets/ggplot2-economics)
  (pj/pose :date :unemploy)
  pj/lay-area
  (pj/lay-rule-h {:y-intercept 8000})
  (pj/options
   {:title "US Unemployment with 8000 Threshold",
    :x-label "Date",
    :y-label "Unemployed (thousands)"})))


(deftest
 t347_l1724
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (pos? (:lines s)))))
   v346_l1716)))


(def
 v349_l1731
 (->
  airquality
  (pj/lay-line :rownames :ozone)
  (pj/lay-rule-h {:y-intercept 60})
  (pj/options
   {:title "NYC Ozone with Threshold at 60 ppb",
    :x-label "Observation",
    :y-label "Ozone (ppb)"})))


(deftest
 t350_l1738
 (is
  ((fn [v] (let [s (pj/svg-summary v)] (and (pos? (:lines s)))))
   v349_l1731)))


(def
 v352_l1744
 (->
  airquality
  (pj/pose :wind :ozone)
  pj/lay-point
  (pj/lay-band-h {:y-min 0, :y-max 40})
  (pj/options
   {:title "Ozone vs Wind: Safe Zone Highlighted",
    :x-label "Wind Speed (mph)",
    :y-label "Ozone (ppb)"})))


(deftest
 t353_l1752
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v352_l1744)))


(def
 v355_l1760
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy)
  pj/lay-point
  (pj/facet :class {:cols 4})
  (pj/options
   {:title "MPG: Faceted by Vehicle Class",
    :x-label "Displacement",
    :y-label "Highway MPG"})))


(deftest
 t356_l1768
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v355_l1760)))


(def
 v358_l1773
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy)
  pj/lay-point
  (pj/facet {:col :drv, :row :year})
  (pj/options
   {:title "MPG: Drive Type x Model Year",
    :x-label "Displacement",
    :y-label "Highway MPG"})))


(deftest
 t359_l1781
 (is
  ((fn
    [v]
    (let
     [panels (:panels (pj/plan v))]
     (and
      (= 6 (:panels (pj/svg-summary v)))
      (= ["f" "4" "r"] (distinct (map :col-label panels)))
      (= ["1999" "2008"] (distinct (map :row-label panels))))))
   v358_l1773)))


(def
 v361_l1792
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy)
  pj/lay-point
  (pj/facet {:col :drv, :row :class})
  (pj/options
   {:title "MPG: Drive x Class",
    :x-label "Displacement",
    :y-label "Highway MPG"})))


(deftest
 t362_l1800
 (is ((fn [v] (pos? (:panels (pj/svg-summary v)))) v361_l1792)))


(deftest
 t363_l1802
 (is
  ((fn
    [v]
    (=
     (-
      21
      (->
       (rdatasets/ggplot2-mpg)
       (tc/unique-by [:drv :class])
       tc/row-count))
     (count (filter #{"no data"} (:texts (pj/svg-summary v))))))
   v361_l1792)))


(def
 v365_l1813
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy)
  pj/lay-point
  (pj/facet {:row :drv})
  (pj/options
   {:title "MPG: Row Facets by Drive Type",
    :x-label "Displacement",
    :y-label "Highway MPG"})))


(deftest
 t366_l1821
 (is
  ((fn
    [v]
    (and
     (= 3 (:panels (pj/svg-summary v)))
     (= #{0} (set (map :col (:panels (pj/plan v)))))))
   v365_l1813)))


(def
 v368_l1828
 (->
  (rdatasets/datasets-iris)
  (pj/pose :petal-length)
  pj/lay-density
  (pj/facet :species)
  (pj/options
   {:title "Petal Length Density by Species",
    :x-label "Petal Length (cm)",
    :y-label "Density"})))


(deftest
 t369_l1836
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v368_l1828)))


(def
 v371_l1841
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-boxplot
  (pj/facet :sex)
  (pj/options
   {:title "Total Bill by Day, Faceted by Gender",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t372_l1849
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (= 2 (:panels s)))))
   v371_l1841)))


(def
 v374_l1856
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-violin
  (pj/facet :sex)
  (pj/options
   {:title "Total Bill Violin by Day, Faceted by Gender",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t375_l1864
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:polygons s)) (= 2 (:panels s)))))
   v374_l1856)))


(def
 v377_l1871
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :class)
  pj/lay-bar
  (pj/facet :year)
  (pj/options
   {:title "Vehicle Class Count by Model Year",
    :x-tick-angle -45,
    :x-label "Class",
    :y-label "Count"})))


(deftest
 t378_l1880
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v377_l1871)))


(def
 v380_l1885
 (->
  (rdatasets/datasets-iris)
  (pj/pose :petal-length :petal-width)
  pj/lay-point
  (pj/lay-smooth {:stat :linear-model})
  (pj/facet :species)
  (pj/options
   {:title "Iris Petals: Faceted Regression",
    :x-label "Petal Length",
    :y-label "Petal Width"})))


(deftest
 t381_l1894
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (= 3 (:lines s)) (= 3 (:panels s)))))
   v380_l1885)))


(def
 v383_l1902
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  pj/lay-boxplot
  (pj/facet {:col :time, :row :smoker})
  (pj/options
   {:title "Tips: Day x Time x Smoker",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t384_l1910
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v383_l1902)))


(def
 v386_l1915
 (->
  (tc/select-rows
   (rdatasets/gapminder-gapminder)
   (fn* [p1__79515#] (= 2007 (:year p1__79515#))))
  (pj/pose :gdp-percap :life-exp)
  pj/lay-point
  (pj/scale :x :log)
  (pj/facet :continent)
  (pj/options
   {:title "Gapminder 2007 by Continent",
    :x-label "GDP per Capita (log)",
    :y-label "Life Expectancy"})))


(deftest
 t387_l1924
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v386_l1915)))


(def
 v389_l1932
 (->
  (rdatasets/lme4-sleepstudy)
  (pj/pose :days :reaction)
  pj/lay-line
  pj/lay-point
  (pj/facet :subject {:cols 6})
  (pj/options
   {:title "Sleep Study: Each Subject",
    :x-label "Days",
    :y-label "Reaction Time (ms)",
    :height 600})))


(deftest
 t390_l1942
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and
      (= 18 (:panels s))
      (pos? (:lines s))
      (= 180 (:points s))
      (= {:cols 6} (:layout v)))))
   v389_l1932)))


(def
 v392_l1952
 (->
  (rdatasets/ggplot2-mpg)
  (pj/pose :displ :hwy)
  pj/lay-point
  pj/lay-smooth
  (pj/facet :cyl)
  (pj/options
   {:title "MPG: Scatter + LOESS by Cylinder Count",
    :x-label "Displacement",
    :y-label "Highway MPG"})))


(deftest
 t393_l1961
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v392_l1952)))


(def
 v395_l1971
 (->
  (rdatasets/datasets-mtcars)
  (pj/matrix [:mpg :hp :wt])
  (pj/options {:title "Motor Trend Cars: 3x3 SPLOM"})))


(deftest
 t396_l1975
 (is ((fn [v] (= 9 (:panels (pj/svg-summary v)))) v395_l1971)))


(def
 v398_l1980
 (->
  (rdatasets/datasets-mtcars)
  (pj/matrix [:mpg :wt])
  (pj/options {:title "MPG vs Weight: 2x2 SPLOM"})))


(deftest
 t399_l1984
 (is ((fn [v] (= 4 (:panels (pj/svg-summary v)))) v398_l1980)))


(def
 v401_l1992
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 2000 {:seed 1, :repeat? false})
  (pj/lay-point :carat :price {:alpha 0.15})
  (pj/scale :y :log)
  (pj/options
   {:title "Diamond Price (Log Scale)",
    :x-label "Carat",
    :y-label "Price ($, log)"})))


(deftest
 t402_l2000
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v401_l1992)))


(def
 v404_l2005
 (->
  msleep
  (pj/lay-point :bodywt :sleep-total {:color :vore})
  (pj/scale :x :log)
  (pj/options
   {:title "Body Weight vs Sleep (log x-axis)",
    :x-label "Body Weight (kg, log)",
    :y-label "Total Sleep (hours)"})))


(deftest
 t405_l2012
 (is ((fn [v] (pos? (:points (pj/svg-summary v)))) v404_l2005)))


(def
 v407_l2020
 (->
  (rdatasets/ggplot2-diamonds)
  (pj/pose :cut {:color :color})
  (pj/lay-bar {:position :stack})
  (pj/options
   {:title "Diamonds by Cut and Color (Stacked)",
    :x-label "Cut",
    :y-label "Count"})))


(deftest
 t408_l2027
 (is ((fn [v] (pos? (:polygons (pj/svg-summary v)))) v407_l2020)))


(def
 v410_l2036
 (->
  (rdatasets/reshape2-tips)
  (pj/pose :day :total-bill)
  (pj/lay-bar
   {:data
    (->
     (rdatasets/reshape2-tips)
     (tc/group-by [:day])
     (tc/aggregate
      {:total-bill
       (fn*
        [p1__79516#]
        (/
         (reduce + (:total-bill p1__79516#))
         (tc/row-count p1__79516#)))})),
    :alpha 0.4})
  (pj/lay-point {:jitter true})
  (pj/options
   {:title "Tips: Mean Total Bill by Day, and Each Bill",
    :x-label "Day",
    :y-label "Total Bill ($)"})))


(deftest
 t411_l2048
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v) n (tc/row-count (rdatasets/reshape2-tips))]
     (and (= 4 (:polygons s)) (= n (:points s)))))
   v410_l2036)))


(def
 v413_l2063
 (->
  (rdatasets/datasets-iris)
  (pj/pose :sepal-length :sepal-width)
  pj/lay-density-2d
  (pj/options
   {:title "Iris: 2D Density",
    :x-label "Sepal Length",
    :y-label "Sepal Width"})))


(deftest
 t414_l2070
 (is ((fn [v] (pos? (:visible-tiles (pj/svg-summary v)))) v413_l2063)))


(def
 v416_l2075
 (->
  (rdatasets/ggplot2-diamonds)
  (tc/random 1000 {:seed 1, :repeat? false})
  (pj/pose :carat :price)
  pj/lay-contour
  pj/lay-point
  (pj/options
   {:title "Diamonds: Contour + Scatter",
    :x-label "Carat",
    :y-label "Price ($)"})))


(deftest
 t417_l2084
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (pos? (:points s)) (pos? (:lines s)))))
   v416_l2075)))


(def
 v419_l2096
 (->
  {:task ["Design" "Build" "Integration" "Testing" "Launch"],
   :start
   (mapv
    (fn* [p1__79517#] (.toInstant p1__79517#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-15T00:00:00.000-00:00"
     #inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-05-01T00:00:00.000-00:00"
     #inst "2024-06-01T00:00:00.000-00:00"]),
   :end
   (mapv
    (fn* [p1__79518#] (.toInstant p1__79518#))
    [#inst "2024-02-15T00:00:00.000-00:00"
     #inst "2024-04-15T00:00:00.000-00:00"
     #inst "2024-05-01T00:00:00.000-00:00"
     #inst "2024-06-01T00:00:00.000-00:00"
     #inst "2024-06-15T00:00:00.000-00:00"]),
   :team ["A" "B" "B" "C" "A"]}
  (pj/lay-interval-h :start :task {:x-end :end, :color :team})
  (pj/options {:title "Project Schedule by Team"})))


(deftest
 t420_l2107
 (is
  ((fn
    [v]
    (let
     [s (pj/svg-summary v)]
     (and (= 1 (:panels s)) (= 5 (:polygons s)))))
   v419_l2096)))
