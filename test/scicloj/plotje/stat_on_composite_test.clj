(ns scicloj.plotje.stat-on-composite-test
  "A layer added to a composite is not drawn in a cell whose column its
   stat reads as numbers and cannot read, where it is drawn in another
   cell; a Note names the columns, and the cell takes the layer the data
   chooses. Where it can be drawn in no cell, the stat's error stays."
  (:require [clojure.test :refer [deftest is testing]]
            [scicloj.plotje.api :as pj]
            [scicloj.metamorph.ml.rdatasets :as rdatasets]))

(defn- quietly [f] (binding [*out* (java.io.StringWriter.)] (f)))

(deftest a-stat-is-left-out-of-the-cells-it-cannot-read-test
  (testing "the scatter plot matrix recipe on a dataset with a categorical column"
    (let [v (-> (pj/matrix (rdatasets/ggplot2-mpg) [:displ :hwy :drv])
                pj/elaborate
                (pj/lay-smooth {:stat :linear-model}))
          out (with-out-str (pj/plot v))]
      (is (= 9 (:panels (quietly #(pj/svg-summary v)))))
      (is (re-find #"Note: pj/lay-smooth is not drawn in the panels that draw :drv: its stat, :linear-model, computes from numbers"
                   out))
      ;; Once, though the composite is planned in several passes.
      (is (= 1 (count (re-seq #"is not drawn in the panels" out))))))
  (testing "a cell the layer is left out of takes the layer the data chooses"
    (let [v (-> (pj/matrix (rdatasets/datasets-iris) [:sepal-length :sepal-width :species])
                pj/lay-smooth)
          e (quietly #(pj/elaborate v))]
      (is (= 9 (:panels (quietly #(pj/svg-summary v)))))
      (is (= (quietly #(pj/svg-summary v)) (quietly #(pj/svg-summary e))))
      (is (= e (quietly #(pj/elaborate e))))))
  (testing "an arrangement and a facet over columns"
    (let [iris (rdatasets/datasets-iris)]
      (doseq [v [(-> (pj/arrange [(pj/pose iris :sepal-length :sepal-width)
                                  (pj/pose iris :species :sepal-width)])
                     pj/lay-point
                     pj/lay-smooth)
                 (-> iris
                     (pj/pose {:y :sepal-width})
                     (pj/facet {:x [:sepal-length :species]})
                     pj/lay-point
                     pj/lay-smooth)]]
        (is (= {:panels 2 :points 300 :lines 1}
               (select-keys (quietly #(pj/svg-summary v)) [:panels :points :lines]))))))
  (testing "a matrix of numerical columns prints nothing"
    (is (= "" (with-out-str
                (pj/plot (-> (pj/matrix (rdatasets/datasets-iris)
                                        [:sepal-length :sepal-width :petal-length])
                             pj/elaborate
                             (pj/lay-smooth {:stat :linear-model})))))))
  (testing "where the layer can be drawn in no cell, the stat reports its error"
    (let [iris (rdatasets/datasets-iris)]
      (doseq [v [(-> iris (pj/pose :species :sepal-length) pj/lay-point pj/lay-smooth)
                 (-> (pj/matrix iris [:species :sepal-length]) pj/lay-smooth)
                 ;; A cell's own layer is drawn in that cell alone.
                 (pj/arrange [(pj/lay-point iris :sepal-length :sepal-width)
                              (-> iris (pj/pose :species :sepal-width) pj/lay-smooth)])]]
        (is (thrown-with-msg? clojure.lang.ExceptionInfo
                              #"^Stat :loess requires a numeric column for :[xy], but :species is categorical"
                              (quietly #(pj/plot v))))))))

(deftest a-series-left-out-of-a-cell-gives-one-note-test
  (testing "the columns of one series are one layer, so one Note"
    (let [iris (rdatasets/datasets-iris)
          out (with-out-str
                (pj/svg-summary (-> (pj/arrange [(pj/pose iris {:x :sepal-length})
                                                 (pj/pose iris {:x :species})])
                                    (pj/lay-smooth {:y [:sepal-width :petal-width]}))))]
      (is (= 1 (count (re-seq #"Note: pj/lay-smooth is not drawn" out)))))))
