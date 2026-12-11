(ns scicloj.plotje.pivot-per-layer-test
  "Each layer pivots its own dataset (Part 3 of the inference-step
   proposal, with rule 2): a series is a mapping value and reaches a
   layer by scope, on an aesthetic the layer reads; a layer naming no
   column beside another layer's series is given it; a layer drawing no
   series reads its data as written. And a row selection -- `:where` and
   a facet -- applies to a layer's own data where that data has its
   column."
  (:require [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]
            [scicloj.metamorph.ml.rdatasets :as rdatasets]
            [tablecloth.api :as tc]))

(def sales {:quarter ["Q1" "Q2" "Q3" "Q4"]
            :revenue [100 120 140 130]
            :cost [80 90 95 100]
            :tax [10 12 14 13]
            :units [5 6 7 6]})

(defn- legend [v]
  (mapv :label (:entries (:legend (pj/plan v)))))

(defn- groups-of-layer [v i]
  (-> v
      pj/plan
      :panels
      first
      :layers
      (nth i)
      :groups
      count))

(defn- message [f]
  (try (f) nil (catch clojure.lang.ExceptionInfo e (ex-message e))))

(deftest a-bare-layer-beside-a-series-is-given-it-test
  (testing "a point layer naming no column draws each column of the line's series, coloured by column"
    (let [v (-> (rdatasets/datasets-iris)
                (pj/lay-line :sepal-length [:sepal-width :petal-width])
                pj/lay-point)]
      (is (= 300 (:points (pj/svg-summary v))))
      (is (= 2 (groups-of-layer v 1)))
      (is (= (pj/plot v)
             (pj/plot (-> (rdatasets/datasets-iris)
                          (pj/lay-line :sepal-length [:sepal-width :petal-width])
                          (pj/lay-point :sepal-length [:sepal-width :petal-width])))))))
  (testing "a layer naming its :x column and leaving :y out is given the series too"
    (is (= 8 (:points (pj/svg-summary
                       (-> sales
                           (pj/lay-bar :quarter [:revenue :cost])
                           (pj/lay-point :quarter))))))))

(deftest a-layer-naming-a-pivots-column-without-a-series-test
  (testing "the value column: an error naming the two spellings that work"
    (let [msg (message #(-> sales
                            (pj/lay-line :quarter [:revenue :cost])
                            (pj/lay-point :quarter :value)))]
      (is (re-find #"pj/lay-point names :value on :y, the value column that the series \[:revenue :cost\] of pj/lay-line pivots into" msg))
      (is (re-find #"leave :y out of it -- \(pj/lay-point :quarter\) -- or write the series on it again: \(pj/lay-point :quarter \[:revenue :cost\]\)" msg))))
  (testing "the key column"
    (is (re-find #"names :series on :color, the key column"
                 (message #(-> sales
                               (pj/lay-line :quarter [:revenue :cost])
                               (pj/lay-point :quarter :revenue {:color :series}))))))
  (testing "data of its own holding a :value column is read as it stands"
    (is (= 2 (:points (pj/svg-summary
                       (-> sales
                           (pj/lay-line :quarter [:revenue :cost])
                           (pj/lay-point {:data {:quarter ["Q1" "Q2"] :value [90 95]}
                                          :x :quarter :y :value}))))))))

(deftest each-layer-pivots-its-own-series-test
  (testing "two layers drawing different series share the panel"
    (let [v (-> sales
                (pj/lay-bar :quarter [:revenue :cost])
                (pj/lay-line :quarter [:tax :units]))]
      (is (= ["revenue" "cost" "tax" "units"] (legend v)))
      (is (= "revenue, cost, tax, units" (:y-label (pj/plan v))))
      (is (re-find #":tax and :units are each drawn within a small part of it"
                   (with-out-str (pj/plan v))))))
  (testing "a layer's own series wins over the pose's"
    (let [v (-> sales
                (pj/pose {:x :quarter :y [:revenue :cost]})
                pj/lay-point
                (pj/lay-line :quarter [:revenue :tax]))]
      (is (= {:points 8 :lines 2} (select-keys (pj/svg-summary v) [:points :lines])))
      (is (= ["revenue" "cost" "tax"] (legend v)))))
  (testing "a layer writing its own :y under a series on the pose reads the data as written"
    (is (= 150 (-> (rdatasets/datasets-iris)
                   (pj/pose :sepal-length [:sepal-width :petal-width])
                   pj/lay-line
                   (pj/lay-point :sepal-length :petal-length)
                   pj/svg-summary
                   :points))))
  (testing "a layer with data of its own pivots that data under a series on the pose"
    (is (= {:lines 2 :points 4}
           (select-keys (pj/svg-summary
                         (-> sales
                             (pj/pose {:x :quarter :y [:revenue :cost]})
                             pj/lay-line
                             (pj/lay-point {:data {:quarter ["Q1" "Q2"]
                                                   :revenue [1 2]
                                                   :cost [3 4]}})))
                        [:lines :points]))))
  (testing "and is an error naming the series' columns its data lacks"
    (is (re-find #"the data does not have \[:cost\]"
                 (message #(-> sales
                               (pj/pose {:x :quarter :y [:revenue :cost]})
                               pj/lay-line
                               (pj/lay-point {:data {:quarter ["Q1"] :revenue [1]}}))))))
  (testing "a series on a composite's root layer is pivoted in each cell"
    (is (= {:panels 2 :polygons 16}
           (select-keys (pj/svg-summary
                         (-> (pj/arrange [(pj/pose sales) (pj/pose sales)])
                             (pj/lay-bar :quarter [:revenue :cost])))
                        [:panels :polygons])))))

(deftest a-series-reaches-a-layer-only-where-it-reads-test
  (let [mpg (rdatasets/ggplot2-mpg)
        y-domain (fn [v] (-> v
                             pj/plan
                             :panels
                             first
                             :y-domain))]
    (testing "a bare histogram beside a point series counts each row once"
      (is (= (y-domain (-> mpg (pj/lay-histogram :displ)))
             (y-domain (-> mpg
                           (pj/lay-point :displ [:hwy :cty])
                           pj/lay-histogram)))))
    (testing "a histogram under a series on the pose draws one histogram"
      (is (= 1 (groups-of-layer (-> mpg (pj/pose :displ [:hwy :cty]) pj/lay-histogram) 0)))
      (is (= 1 (groups-of-layer (-> mpg (pj/pose :displ [:hwy :cty]) (pj/lay-histogram :displ)) 0))))
    (testing "a rug on :x beside a series and under one draws one tick per row"
      (is (= 234 (:lines (pj/svg-summary (-> mpg
                                             (pj/lay-point :displ [:hwy :cty])
                                             pj/lay-rug)))))
      (is (= 234 (:lines (pj/svg-summary (-> mpg
                                             (pj/pose :displ [:hwy :cty])
                                             pj/lay-point
                                             pj/lay-rug))))))))

(deftest a-layer-naming-a-consumed-column-is-named-test
  (testing "under a series on the pose, the layer naming the column is named"
    (let [msg (message #(-> sales
                            (pj/pose {:x :quarter :y [:revenue :cost]})
                            (pj/lay-point {:size :revenue})))]
      (is (re-find #"pj/lay-point reads \[:revenue :cost\] as series on :y, and names :revenue on :size too" msg))
      (is (not (re-find #":value" msg))))))

(deftest the-poses-mapping-naming-a-layers-series-column-is-named-test
  (testing "the error names the pose's mapping, which wrote the column"
    (let [msg (message #(-> sales
                            (pj/pose {:color :revenue})
                            (pj/lay-line :quarter [:revenue :cost])))]
      (is (re-find #"this pose's mapping names :revenue on :color, a column that the series \[:revenue :cost\] of pj/lay-line reads" msg))
      (is (not (re-find #"pj/lay-line reads \[:revenue :cost\] as series on :y, and names" msg))))))

(deftest a-bare-layer-before-a-series-layer-test
  ;; The default mapping is written by no step where a series is
  ;; written, so the order of the two layers does not matter.
  (let [weather {:month [1 2 3 4] :rain [30 25 20 10] :snow [10 8 2 0]}
        summary (fn [v] (select-keys (pj/svg-summary v) [:points :lines]))
        bare-first (-> weather
                       pj/lay-point
                       (pj/lay-line :month [:rain :snow]))]
    (is (= {:points 8 :lines 2} (summary bare-first)))
    (is (= {:points 8 :lines 2} (summary (-> weather
                                             (pj/lay-line :month [:rain :snow])
                                             pj/lay-point))))
    (is (= bare-first (pj/infer-mapping bare-first)))))

(deftest a-series-on-a-composites-layer-reports-once-per-cell-test
  (let [d {:t [1 2 3 4] :a [1 nil 3 4] :b [2 3 nil 5]}
        drops (fn [v] (count (re-seq #"Removed 2 rows with a missing value among the columns read as series"
                                     (with-out-str (pj/plot v)))))]
    (is (= 1 (drops (-> d (pj/lay-point :t [:a :b])))))
    (is (= 1 (drops (-> (pj/arrange [(pj/pose d)])
                        (pj/lay-point :t [:a :b])))))
    (is (= 2 (drops (-> (pj/arrange [(pj/pose d) (pj/pose d)])
                        (pj/lay-point :t [:a :b])))))))

(deftest a-row-selection-reaches-a-layers-own-data-test
  (let [iris (rdatasets/datasets-iris)
        setosa (tc/select-rows iris #(= "setosa" (:species %)))
        per-panel (fn [v i] (mapv #(-> %
                                       :layers
                                       (nth i)
                                       :groups
                                       count)
                                  (:panels (pj/plan v))))]
    (testing "a facet splits a layer's own data that has the facet's column"
      (let [v (-> iris
                  (pj/pose :sepal-length :sepal-width)
                  pj/lay-point
                  (pj/lay-smooth {:stat :linear-model :data setosa})
                  (pj/facet :species))]
        (is (= 1 (:lines (pj/svg-summary v))))
        (is (= [1 0 0] (per-panel v 1)))))
    (testing "and draws data without the column whole in every panel"
      (is (= 3 (:lines (pj/svg-summary
                        (-> iris
                            (pj/pose :sepal-length :sepal-width)
                            pj/lay-point
                            (pj/lay-smooth {:stat :linear-model
                                            :data (tc/select-columns iris [:sepal-length :sepal-width])})
                            (pj/facet :species)))))))
    (testing "a facet's values match a layer's numbers by value"
      (is (= [1 0]
             (per-panel (-> {:a [1 2 3 4] :b [2 1 4 3] :g [4.0 4.0 5.0 5.0]}
                            (pj/lay-point :a :b)
                            (pj/lay-point {:data {:a [2] :b [3] :g [4]}})
                            (pj/facet :g))
                        1))))
    (testing "a pose's :where filters a layer's own data that has the column"
      (is (= 100 (:points (pj/svg-summary
                           (-> iris
                               (pj/pose :sepal-length :sepal-width {:where {:species "setosa"}})
                               pj/lay-point
                               (pj/lay-point {:data iris})))))))
    (testing "and leaves data without the column whole"
      (is (= 200 (:points (pj/svg-summary
                           (-> iris
                               (pj/pose :sepal-length :sepal-width {:where {:species "setosa"}})
                               pj/lay-point
                               (pj/lay-point {:data (tc/select-columns iris [:sepal-length :sepal-width])})))))))
    (testing "a :where column only a layer's own data has filters that layer"
      (is (= 200 (:points (pj/svg-summary
                           (-> (tc/select-columns iris [:sepal-length :sepal-width])
                               (pj/pose :sepal-length :sepal-width {:where {:species "setosa"}})
                               pj/lay-point
                               (pj/lay-point {:data iris})))))))
    (testing "a dataset a :where leaves with no rows is named"
      (let [ab {:g ["a" "a" "b"] :x [1 2 3] :y [1 2 3]}
            out (fn [w own] (with-out-str
                              (pj/plot (-> (pj/pose ab {:x :x :y :y :where w})
                                           pj/lay-point
                                           (pj/lay-point {:data own})))))]
        (is (re-find #"A row filter \{:g \"a\"\} selects no rows of the data of pj/lay-point"
                     (out {:g "a"} {:g ["b" "b"] :x [1 2] :y [2 1]})))
        (is (re-find #"A row filter \{:g \"c\"\} selects no rows of the pose's data"
                     (out {:g "c"} {:g ["c" "c"] :x [1 2] :y [2 1]})))))
    (testing "a facet names a layer's own rows that no panel draws"
      (is (re-find #"Removed 2 rows of the data of pj/lay-point whose value on :g is in no panel of the facet"
                   (with-out-str
                     (pj/plot (-> {:g ["a" "a" "b"] :x [1 2 3] :y [1 2 3]}
                                  (pj/pose :x :y)
                                  pj/lay-point
                                  (pj/lay-point {:data {:g ["a" "z" nil] :x [1 2 3] :y [2 1 3]}})
                                  (pj/facet :g)))))))
    (testing "a :where column no dataset has is an error"
      (is (re-find #"A row filter names \[:speceis\]"
                   (message #(pj/plot (-> iris
                                          (pj/pose :sepal-length :sepal-width {:where {:speceis "setosa"}})
                                          pj/lay-point))))))))

(deftest a-series-on-y-alone-is-drawn-on-its-side-test
  ;; A layer drawing from one column, with a series on :y alone, is drawn
  ;; on its side as `{:y :a}` is: rule 2 asks the stat of the layer as
  ;; drawn, where the column has moved to :x.
  (let [d {:q ["a" "b" "c"] :a [1 2 3] :b [3 4 5]}
        summary (fn [v] (select-keys (pj/svg-summary v) [:polygons :lines]))]
    (is (= {:polygons 5 :lines 0} (summary (-> d (pj/pose {:y [:a :b]}) pj/lay-histogram))))
    (is (= {:polygons 5 :lines 0} (summary (pj/lay-histogram d {:y [:a :b]}))))
    (is (= {:polygons 2 :lines 0} (summary (-> d (pj/pose {:y [:a :b]}) pj/lay-density))))
    (is (= {:polygons 0 :lines 6} (summary (-> d (pj/pose {:y [:a :b]}) pj/lay-rug))))
    (is (= {:polygons 5 :lines 0} (summary (pj/pose d {:y [:a :b]}))))))
