(ns scicloj.plotje.series-on-composite-test
  "A series added to a composite -- an arrangement, or a facet over
   columns -- is placed in the cells as one layer per column is, and
   the columns that land in one cell are drawn there as one series."
  (:require [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]))

(def temps
  {:month (range 1 13)
   :north [3 6 10 14 17 18 17 14 10 6 3 2]
   :south [13 15 18 21 23 24 23 21 18 15 13 12]
   :east  [11 14 18 20 21 20 18 14 11 8 7 8]
   :west  [7 8 10 12 15 16 17 16 15 12 10 8]})

(def two-cells
  (pj/arrange [(pj/pose temps :month :north) (pj/pose temps :month :south)]))

(defn- quiet-plot [v]
  (binding [*out* (java.io.StringWriter.)] (pj/plot v)))

(defn- message [v]
  (try (quiet-plot v) nil (catch clojure.lang.ExceptionInfo e (ex-message e))))

(deftest a-series-draws-what-one-layer-per-column-draws-test
  (testing "cells drawing the series' columns: each draws its own"
    (is (= (quiet-plot (pj/lay-line two-cells :month [:north :south]))
           (quiet-plot (-> two-cells
                           (pj/lay-line :month :north)
                           (pj/lay-line :month :south)))))
    (is (= 2 (:lines (pj/svg-summary (pj/lay-line two-cells :month [:north :south]))))))
  (testing "on :x"
    (let [cells (pj/arrange [(pj/pose temps :north :month) (pj/pose temps :south :month)])]
      (is (= (quiet-plot (pj/lay-point cells [:north :south] :month))
             (quiet-plot (-> cells
                             (pj/lay-point :north :month)
                             (pj/lay-point :south :month)))))))
  (testing "a stacked series: one column per cell, so nothing to stack"
    (let [sales {:quarter ["Q1" "Q2" "Q3" "Q4"] :revenue [120 150 140 190] :cost [90 100 115 120]}
          cells (pj/arrange [(pj/pose sales :quarter :revenue) (pj/pose sales :quarter :cost)])]
      (is (= (quiet-plot (pj/lay-bar cells :quarter [:revenue :cost] {:position :stack}))
             (quiet-plot (-> cells
                             (pj/lay-bar :quarter :revenue {:position :stack})
                             (pj/lay-bar :quarter :cost {:position :stack})))))))
  (testing "a grid: cells the series does not reach draw the layer their columns choose"
    (let [grid (pj/arrange [(pj/pose temps :month :north) (pj/pose temps :month :south)
                            (pj/pose temps :month :east) (pj/pose temps :month :west)]
                           {:cols 2})]
      (is (= (quiet-plot (pj/lay-line grid :month [:north :south]))
             (quiet-plot (-> grid
                             (pj/lay-line :month :north)
                             (pj/lay-line :month :south)))))))
  (testing "a facet over the series' columns draws, one column per panel"
    (let [faceted (pj/facet (pj/pose temps {:x :month}) {:y [:north :south]})]
      (is (= (quiet-plot (pj/lay-line faceted :month [:north :south]))
             (quiet-plot (-> faceted
                             (pj/lay-line :month :north)
                             (pj/lay-line :month :south)))))))
  (testing "a cell whose own mapping is the series: a one-column layer fits it"
    (let [cells (pj/arrange [(pj/pose temps :month [:north :south]) (pj/pose temps :month :east)])
          layers (-> cells
                     (pj/lay-point :month :north)
                     (pj/lay-point :month :south))]
      (is (= 36 (:points (pj/svg-summary (pj/lay-point cells :month [:north :south])))))
      (is (= 36 (:points (pj/svg-summary layers))))
      (is (not (re-find #"is not drawn" (with-out-str (pj/plot layers))))))))

(deftest the-columns-in-one-cell-are-one-series-test
  (testing "a column no cell draws is drawn in every cell, beside the cell's own;
            each column keeps one colour across the cells, in one legend"
    (let [v (pj/lay-line two-cells :month [:north :south :east])]
      (is (= 4 (:lines (pj/svg-summary v))))
      (is (= 3 (count (disj (:colors (pj/svg-summary v)) "none"))))))
  (testing "a series adding a column to cells that each draw one: the series is drawn whole"
    (let [next-year {:month (range 1 13)
                     :north [5 8 12 16 19 20 19 16 12 8 5 4]
                     :south [15 17 20 23 25 26 25 23 20 17 15 14]}
          cells (pj/arrange [(pj/pose temps :month :north) (pj/pose next-year :month :north)])]
      (is (= (quiet-plot (pj/lay-line cells :month [:north :south]))
             (quiet-plot (-> cells
                             (pj/lay-line :month :north)
                             (pj/lay-line :month :south)))))
      (is (= 4 (:lines (pj/svg-summary (pj/lay-line cells :month [:north :south]))))))))

(deftest a-series-column-no-cell-draws-test
  (testing "with no layer drawing the cells' own columns, the error names the series"
    (let [m (message (pj/lay-line two-cells :month [:east :west]))]
      (is (re-find #"^pj/lay-line names :east on :y, in the series \[:east :west\], and no panel draws it" m))))
  (testing "beside points of the cells' own, the series' columns are drawn in every cell"
    (let [cells (pj/arrange [(pj/lay-point temps :month :north) (pj/lay-point temps :month :south)])]
      (is (= (quiet-plot (pj/lay-line cells :month [:east :west]))
             (quiet-plot (-> cells
                             (pj/lay-line :month :east)
                             (pj/lay-line :month :west))))))))

(deftest a-split-series-lists-its-legend-as-written-test
  (let [sales {:quarter ["Q1" "Q2" "Q3" "Q4"]
               :revenue [120 150 140 190] :cost [90 100 115 120] :tax [20 25 22 30]}
        cells (pj/arrange [(pj/pose sales :quarter :revenue) (pj/pose sales :quarter :cost)])
        drawn (fn [v]
                (let [s (atom nil)
                      out (with-out-str (reset! s (pj/svg-summary v)))]
                  {:out out
                   :legend (filterv #{"revenue" "cost" "tax"} (:texts @s))}))]
    (testing "the columns in the order of the series, not of the cells, and no warning"
      (is (= {:out "" :legend ["revenue" "cost" "tax"]}
             (drawn (pj/lay-line cells :quarter [:revenue :cost :tax])))))
    (testing "a colour :domain written on the composite orders the legend"
      (is (= {:out "" :legend ["tax" "cost" "revenue"]}
             (drawn (-> cells
                        (pj/lay-line :quarter [:revenue :cost :tax])
                        (pj/scale :color {:domain [:tax :cost :revenue]}))))))
    (testing "cells keeping legends of their own: no warning about a domain nobody wrote"
      (is (= "" (:out (drawn (-> (pj/arrange [(pj/pose sales :quarter :revenue)
                                              (pj/lay-point (assoc sales :region ["a" "b" "a" "b"])
                                                            :quarter :cost {:color :region})])
                                 (pj/lay-line :quarter [:revenue :cost :tax])))))))))

(deftest a-cell-is-fitted-by-every-column-its-layers-name-test
  ;; A cell drawing several columns on an axis from its own layers --
  ;; one series, or one-column layers -- is fitted by all of them, as a
  ;; cell whose own mapping is that series is.
  (let [cell-marks (fn [v]
                     (binding [*out* (java.io.StringWriter.)]
                       (mapv (fn [s] (->> s :plan :panels first :layers (mapv :mark)))
                             (:sub-plots (pj/plan v)))))
        other (pj/lay-line temps :month [:east :west])
        series-cell (pj/lay-line temps :month [:north :south])
        layers-cell (-> temps
                        (pj/lay-line :month :north)
                        (pj/lay-line :month :south))]
    (testing "a layer naming a column of a cell's series lands in that cell alone"
      (is (= [[:point :line] [:line]]
             (cell-marks (pj/lay-point (pj/arrange [series-cell other]) :month :north))
             (cell-marks (pj/lay-point (pj/arrange [series-cell other]) :month :south)))))
    (testing "the same for a cell of one-column layers, whichever column the layer names"
      (is (= [[:point :line :line] [:line]]
             (cell-marks (pj/lay-point (pj/arrange [layers-cell other]) :month :north))
             (cell-marks (pj/lay-point (pj/arrange [layers-cell other]) :month :south)))))))

(deftest a-layer-naming-no-column-draws-a-cells-series-test
  ;; The cell's own series layer is drafted pivoted; the layer added at
  ;; the root is still given the series, as on a single pose.
  (let [points (fn [v] (:points (binding [*out* (java.io.StringWriter.)] (pj/svg-summary v))))]
    (is (= 24 (points (-> temps
                          (pj/lay-line :month [:north :south])
                          pj/lay-point))))
    (is (= 24 (points (-> (pj/arrange [(pj/lay-line temps :month [:north :south])])
                          pj/lay-point))))
    (is (= 48 (points (-> (pj/arrange [(pj/lay-line temps :month [:north :south])
                                       (pj/lay-line temps :month [:east :west])])
                          pj/lay-point))))))

(deftest layers-told-apart-by-colour-share-one-legend-test
  (let [sales {:quarter ["Q1" "Q2" "Q3" "Q4"]
               :revenue [120 150 140 190] :cost [90 100 115 120] :tax [20 25 22 30]}
        faceted (pj/facet (pj/pose sales {:x :quarter}) {:y [:revenue :cost]})
        layers (-> faceted
                   (pj/lay-line :quarter :revenue)
                   (pj/lay-line :quarter :cost)
                   (pj/lay-line :quarter :tax))
        series (pj/lay-line faceted :quarter [:revenue :cost :tax])
        summary #(binding [*out* (java.io.StringWriter.)] (pj/svg-summary %))]
    (testing "one-column layers on a facet over columns draw what the series draws"
      (is (= (summary series) (summary layers))))
    (testing "one legend, in the order the layers are written, one colour per column"
      (is (= ["revenue" "cost" "tax"]
             (filterv #{"revenue" "cost" "tax"} (:texts (summary layers)))))
      (is (= 3 (count (disj (:colors (summary layers)) "none"))))))
  (testing "an arrangement whose cells hold layers of their own beside a series"
    (let [cells (pj/arrange [(pj/lay-point temps :month :north) (pj/lay-point temps :month :south)])
          texts (:texts (binding [*out* (java.io.StringWriter.)]
                          (pj/svg-summary (pj/lay-line cells :month [:east :west]))))]
      ;; The cells' own layers first, cell by cell, then the layers
      ;; added to the arrangement, in the order written.
      (is (= ["north" "south" "east" "west"]
             (filterv #{"north" "south" "east" "west"} texts)))))
  (testing "a cell that writes its own colour scale keeps its own legend"
    (let [cells (pj/arrange [(pj/scale (pj/lay-point temps :month :north) :color {:values ["black" "grey"]})
                             (pj/lay-point temps :month :south)])
          texts (:texts (binding [*out* (java.io.StringWriter.)]
                          (pj/svg-summary (pj/lay-line cells :month :east))))]
      (is (= ["east" "north" "east" "south"]
             (filterv #{"north" "south" "east"} texts))))))
