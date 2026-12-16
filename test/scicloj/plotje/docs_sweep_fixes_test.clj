(ns scicloj.plotje.docs-sweep-fixes-test
  "Defects the documentation sweep of 2026-12-16 found, each held to the
   behaviour it has now: a `:decimal` column on a log scale, a written
   type read by `pj/marginal`, a rule beside a series, a facet over
   columns drawing every column the layers name, a series on a pose
   faceted over columns, the order of a shared
   legend, the order of the Note about columns of different size, the
   columns an error lists, and `pj/column-type` with no data."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]
            [scicloj.metamorph.ml.rdatasets :as rdatasets]))

(defn- printed
  "What `f` prints, as one string."
  [f]
  (let [w (java.io.StringWriter.)]
    (binding [*out* w] (f))
    (str w)))

(defn- message
  "The message of the error `f` reports, or nil."
  [f]
  (try (binding [*out* (java.io.StringWriter.)] (f)) nil
       (catch clojure.lang.ExceptionInfo e (ex-message e))))

(def sales
  {:quarter ["Q1" "Q2" "Q3" "Q4"]
   :revenue [100 120 140 130]
   :cost [80 90 95 100]
   :units [3 4 5 6]})

(deftest a-decimal-column-on-a-log-scale-test
  (let [y-domain (fn [data]
                   (-> data
                       (pj/lay-point :x :y)
                       (pj/scale :y :log)
                       pj/plan
                       :panels
                       first
                       :y-domain))]
    (testing "a :decimal column is read as numbers, as every other reader reads it"
      (is (= (y-domain {:x [1 2 3] :y [1.5 2.5 3.5]})
             (y-domain {:x [1 2 3] :y [1.5M 2.5M 3.5M]}))))
    (testing "a non-positive BigDecimal is removed, as a non-positive double is"
      (is (= (binding [*out* (java.io.StringWriter.)]
               (y-domain {:x [1 2 3] :y [-1.5 2.5 3.5]}))
             (binding [*out* (java.io.StringWriter.)]
               (y-domain {:x [1 2 3] :y [-1.5M 2.5M 3.5M]})))))
    (testing "the error names the Plotje column type"
      (is (= "Log scale on :y requires a numerical column, but the Plotje column type of :y is categorical."
             (message #(y-domain {:x [1 2 3] :y ["a" "b" "c"]}))))
      (is (re-find #"the Plotje column type of :y is categorical"
                   (message #(-> {:x [1 2 3] :y [1 2 3]}
                                 (pj/lay-point :x :y {:y-type :categorical})
                                 (pj/scale :y :log)
                                 pj/plan))))
      (is (= "Log scale on :y requires a numerical column, but :y has no values."
             (message #(y-domain {:x [1 2 3] :y [nil nil nil]})))))))

(deftest marginal-reads-a-written-type-test
  (let [mpg (rdatasets/ggplot2-mpg)]
    (testing "a type written on the pose or on the layer is pj/marginal's own error"
      (doseq [[pose side] [[(pj/pose mpg {:x :cyl :y :hwy :x-type :categorical}) :top]
                           [(pj/pose mpg {:x :hwy :y :cyl :y-type :categorical}) :right]
                           [(pj/lay-point mpg :cyl :hwy {:x-type :categorical}) :top]]]
        (let [msg (message #(-> pose
                                pj/lay-point
                                (pj/marginal side)
                                pj/plan))]
          (is (str/starts-with? msg "pj/marginal draws a density or a histogram of :cyl"))
          (is (re-find #"-type :categorical writes" msg)))))
    (testing "a numeric column with no type written draws its marginal"
      (is (= 2 (-> mpg
                   (pj/lay-point :cyl :hwy)
                   (pj/marginal :top)
                   pj/plan
                   :sub-plots
                   count))))))

(deftest a-rule-beside-a-series-test
  (let [series (-> sales
                   (pj/lay-line :quarter [:revenue :cost])
                   (pj/lay-rule-h :quarter :revenue {:y-intercept 130}))
        layers (-> sales
                   (pj/lay-line :quarter :revenue)
                   (pj/lay-line :quarter :cost)
                   (pj/lay-rule-h :quarter :revenue {:y-intercept 130}))]
    (testing "a column of the series is a column the panel draws: no warning"
      (is (= "" (printed #(pj/svg-summary series)))))
    (testing "drawn as beside the one-column layers of the same columns"
      (is (= (pj/svg-summary series) (pj/svg-summary layers)))))
  (testing "a column the panel does not draw is warned about, and left out of the Note"
    (let [out (printed #(-> sales
                            (pj/lay-line :quarter [:revenue :cost])
                            (pj/lay-rule-h :quarter :units {:y-intercept 130})
                            pj/plan))]
      (is (re-find #"names :units on :y, a column the panel does not draw" out))
      (is (not (re-find #"Note: the :y axis holds" out))))))

(defn- cell-colours
  "Each cell's `[label colour]` pairs, sorted, and the shared legend's."
  [v]
  (let [plan (binding [*out* (java.io.StringWriter.)] (pj/plan v))]
    {:legend (mapv (juxt :label :color) (-> plan :chrome :shared-legend :legend :entries))
     :cells (mapv (fn [sub]
                    (vec (sort (distinct (for [panel (-> sub :plan :panels)
                                               layer (:layers panel)
                                               group (:groups layer)]
                                           [(:label group) (:color group)])))))
                  (:sub-plots plan))}))

(deftest a-facet-over-columns-draws-every-column-test
  (let [iris (rdatasets/datasets-iris)
        layers (-> iris
                   (pj/lay-point :sepal-length :sepal-width)
                   (pj/lay-point :sepal-length :petal-width)
                   (pj/facet {:x [:sepal-length :petal-length]}))
        series (-> iris
                   (pj/lay-point :sepal-length [:sepal-width :petal-width])
                   (pj/facet {:x [:sepal-length :petal-length]}))
        on-pose (-> iris
                    (pj/pose {:x :sepal-length :y [:sepal-width :petal-width]})
                    pj/lay-point
                    (pj/facet {:x [:sepal-length :petal-length]}))]
    (testing "every panel draws both columns on :y, with no warning"
      (doseq [v [layers series on-pose]]
        (is (= "" (printed #(pj/svg-summary v))))
        (is (= 600 (:points (pj/svg-summary v))))))
    (testing "one legend, and each column one colour in every panel"
      (doseq [v [layers series on-pose]]
        (let [{:keys [legend cells]} (cell-colours v)]
          (is (= ["sepal width" "petal width"] (mapv first legend)))
          (is (= [(vec (sort legend)) (vec (sort legend))] cells)))))
    (testing "the same with the facet down and the layers' columns on :x"
      (is (= 600 (:points (pj/svg-summary (-> iris
                                              (pj/lay-point :sepal-width :sepal-length)
                                              (pj/lay-point :petal-width :sepal-length)
                                              (pj/facet {:y [:sepal-length :petal-length]})))))))))

(deftest a-series-on-a-pose-faceted-over-columns-test
  ;; Both drew as 0.19.0 did until a series was titled by its record
  ;; and a layer added to a composite was fitted column by column: the
  ;; cells then lost the record, and a layer pivoted before it was
  ;; fitted named only the value column the pivot invented.
  (let [iris (rdatasets/datasets-iris)
        on-pose (-> iris
                    (pj/pose {:x :sepal-length :y [:sepal-width :petal-width]})
                    pj/lay-point
                    (pj/facet {:x [:sepal-length :petal-length]}))
        beside-layers (-> iris
                          (pj/pose {:y [:sepal-width :petal-width]})
                          (pj/lay-point :sepal-length :sepal-width)
                          (pj/lay-point :sepal-length :petal-width)
                          (pj/facet {:x [:sepal-length :petal-length]}))]
    (testing "the shared :y axis is titled by the series' columns"
      (let [texts (:texts (pj/svg-summary on-pose))]
        (is (some #{"sepal width, petal width"} texts))
        (is (not (some #{"value"} texts)))))
    (testing "the layer chosen for the second panel is drawn there alone"
      (is (= "" (printed #(pj/svg-summary beside-layers))))
      (is (= 600 (:points (pj/svg-summary beside-layers)))))
    (testing "the two spellings draw one picture"
      (is (= (pj/svg-summary on-pose) (pj/svg-summary beside-layers)))
      (is (= (cell-colours on-pose) (cell-colours beside-layers))))))

(deftest a-shared-legend-lists-the-cells-layers-first-test
  (let [d {:t [1 2 3] :a [1 2 3] :b [2 3 4] :c [3 4 5]}
        legend (fn [v]
                 (->> (binding [*out* (java.io.StringWriter.)] (pj/plan v))
                      :chrome
                      :shared-legend
                      :legend
                      :entries
                      (mapv :label)))]
    (testing "each cell's own layers, cell by cell"
      (is (= ["a" "b" "c"]
             (legend (pj/arrange [(-> d (pj/lay-line :t :a) (pj/lay-line :t :b))
                                  (-> d (pj/lay-line :t :c) (pj/lay-line :t :a))]))))
      (is (= ["b" "c" "a"]
             (legend (pj/arrange [(-> d (pj/lay-line :t :b) (pj/lay-line :t :c))
                                  (-> d (pj/lay-line :t :a) (pj/lay-line :t :b))])))))
    (testing "layers added to the arrangement, in the order written"
      (is (= ["b" "a"]
             (legend (-> (pj/arrange [(pj/pose d {:x :t}) (pj/pose d {:x :t})])
                         (pj/lay-line :t :b)
                         (pj/lay-line :t :a))))))
    (testing "the cells' own layers before the layers added to the arrangement"
      (is (= ["c" "a" "b"]
             (legend (-> (pj/arrange [(pj/lay-line d :t :c) (pj/lay-line d :t :c)])
                         (pj/lay-line :t [:a :b]))))))))

(deftest the-size-note-lists-columns-as-written-test
  (let [note (printed #(-> sales
                           (pj/lay-line :quarter :units)
                           (pj/lay-bar :quarter [:revenue :cost])
                           pj/plan))]
    (is (str/includes? note ":y axis holds :units (3 to 6), :revenue (100 to 140), :cost (80 to 100)"))
    (is (str/includes? note "(pj/facet pose {:y [:units :revenue :cost]})")))
  (is (= "units, revenue, cost"
         (binding [*out* (java.io.StringWriter.)]
           (-> sales
               (pj/lay-line :quarter :units)
               (pj/lay-bar :quarter [:revenue :cost])
               pj/plan
               :y-label)))))

(deftest an-error-lists-the-columns-of-the-data-as-given-test
  (testing "a colour value the layers were given is no column to list"
    (let [msg (message #(-> sales
                            (pj/lay-line :quarter :revenue)
                            (pj/lay-line :quarter :cost)
                            (pj/lay-point {:data {:quarter ["Q1"] :units [3]}})
                            pj/plan))]
      (is (str/includes? msg "Available columns: [:quarter :units]."))))
  (testing "nor in the message for a column another aesthetic names"
    (let [msg (message #(-> sales
                            (pj/lay-line :quarter :revenue)
                            (pj/lay-line :quarter :cost)
                            (pj/lay-point :quarter :revenue {:size :nope})
                            pj/plan))]
      (is (str/includes? msg "Available: (:cost :quarter :revenue :units)")))))

(deftest column-type-with-no-data-test
  (is (= :categorical (pj/column-type nil {:x :a :x-type :categorical} :x)))
  (is (nil? (pj/column-type nil {:x :a} :x))))
