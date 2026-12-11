(ns scicloj.plotje.elaborate-test
  "`pj/elaborate`, the step the shortcuts run after `pj/->pose`: what a
   pose leaves out for Plotje to choose, written in as the `pj/lay-*` functions write
   it. The default mapping of data of one to three columns, and a layer
   in every cell no layer reaches, of the type the data chooses there.
   Its output draws the same plot, and elaborating it again changes
   nothing."
  (:require [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]
            [scicloj.metamorph.ml.rdatasets :as rdatasets]))

(defn- layer-types [p]
  (mapv :layer-type (:layers p)))

(defn- cell-layer-types
  "The layer types each cell of a plan draws, in the order drawn."
  [v]
  (let [plan (pj/plan v)
        panels (if (:sub-plots plan)
                 (mapcat #(:panels (:plan %)) (:sub-plots plan))
                 (:panels plan))]
    (mapv (fn [panel] (mapv :mark (:layers panel))) panels)))

(defn- strip-data [p]
  (cond-> (dissoc p :data)
    (:poses p) (update :poses (partial mapv strip-data))))

(deftest one-pose-test
  (let [mpg (rdatasets/ggplot2-mpg)
        iris (rdatasets/datasets-iris)]
    (testing "a layer of the type the data chooses, as pj/lay-* writes it"
      (is (= (-> mpg (pj/pose :class :hwy) pj/lay-boxplot)
             (pj/elaborate (pj/pose mpg :class :hwy))))
      (is (= (-> iris (pj/pose :sepal-length) pj/lay-histogram)
             (pj/elaborate (pj/pose iris :sepal-length))))
      (is (= (-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point)
             (pj/elaborate (pj/pose iris :sepal-length :sepal-width)))))
    (testing "the default mapping of data of one to three columns"
      (is (= {:mapping {:x :a :y :b} :layers [{:layer-type :point}]}
             (strip-data (pj/elaborate {:a [1 2 3] :b [4 5 6]})))))
    (testing "a pose that leaves nothing out comes back equal to itself"
      (let [p (-> iris (pj/pose :sepal-length :sepal-width) pj/lay-point pj/lay-smooth)]
        (is (= p (pj/elaborate p)))))
    (testing "a pose with no data has nothing to choose from"
      (let [p (pj/pose {:x :a :y :b})]
        (is (= p (pj/elaborate p)))))
    (testing "a layer added after the step is drawn beside the chosen layer"
      (is (= [[:boxplot :point]]
             (cell-layer-types (-> mpg (pj/pose :class :hwy) pj/elaborate pj/lay-point))))
      (is (= [[:point]]
             (cell-layer-types (-> mpg (pj/pose :class :hwy) pj/lay-point)))))))

(deftest lay-infer-test
  (is (thrown-with-msg?
       clojure.lang.ExceptionInfo
       #"pj/lay was given :infer, which names no layer type"
       (pj/lay (pj/pose (rdatasets/ggplot2-mpg) :class :hwy) :infer))))

(deftest arrangement-test
  (let [iris (rdatasets/datasets-iris)
        mpg (rdatasets/ggplot2-mpg)
        two-scatters (pj/arrange [(pj/pose iris :sepal-length :sepal-width)
                                  (pj/pose iris :petal-length :petal-width)])]
    (testing "one layer per type at the root, where it reaches exactly the cells that chose it"
      (is (= (pj/lay-point two-scatters) (pj/elaborate two-scatters))))
    (testing "a layer added after the step draws over the chosen layers"
      (is (= [[:point :rule-h] [:point :rule-h]]
             (cell-layer-types (-> two-scatters pj/elaborate (pj/lay-rule-h {:y-intercept 3.0}))))))
    (testing "on each cell, where one layer at the root would reach other cells too"
      (let [e (pj/elaborate (pj/arrange [(pj/pose mpg :displ :hwy) (pj/pose mpg :class :hwy)]))]
        (is (nil? (:layers e)))
        (is (= [[:point] [:boxplot]]
               (mapv layer-types (:poses (first (:poses e))))))))))

(deftest facet-over-columns-test
  (let [iris (rdatasets/datasets-iris)
        mpg (rdatasets/ggplot2-mpg)]
    (testing "a scatter matrix: one layer per type its cells choose"
      (is (= [:histogram :point]
             (layer-types (pj/elaborate (pj/matrix iris [:sepal-length :sepal-width]))))))
    (testing "a layer per cell, naming the columns that keep it to that cell"
      (let [e (pj/elaborate (pj/matrix mpg [:displ :class]))]
        (is (= [{:layer-type :histogram :mapping {:x :displ}}
                {:layer-type :boxplot}
                {:layer-type :bar :mapping {:x :class :y :class}}]
               (:layers e)))
        (is (= (pj/plot (pj/matrix mpg [:displ :class])) (pj/plot e)))))
    (testing "the matrix of marginals: a layer's nil on an axis keeps it out of cells drawing a column there"
      (let [m (pj/matrix mpg [:class nil] [nil :hwy])
            spelled (-> m
                        (pj/lay-bar {:x :class :y nil})
                        pj/lay-boxplot
                        (pj/lay-histogram {:y :hwy}))]
        (is (= spelled (pj/elaborate m)))
        (is (= (pj/plot m) (pj/plot spelled)))))
    (testing "a scatter matrix with regression lines: the step, then the smooth"
      (is (= [:histogram :point :smooth]
             (layer-types (-> iris
                              (pj/matrix [:sepal-length :sepal-width])
                              pj/elaborate
                              (pj/lay-smooth {:stat :linear-model})))))
      (is (= {:panels 4 :lines 2}
             (select-keys (pj/svg-summary (-> iris
                                              (pj/matrix [:sepal-length :sepal-width])
                                              pj/elaborate
                                              (pj/lay-smooth {:stat :linear-model})))
                          [:panels :lines]))))))

(deftest a-layer-nil-on-an-axis-test
  (let [iris (rdatasets/datasets-iris)]
    (testing "on one pose, a layer's nil removes the column it inherits there"
      (is (= {:panels 1 :polygons 9}
             (-> iris
                 (pj/pose :sepal-length :sepal-width)
                 (pj/lay-histogram {:y nil})
                 pj/svg-summary
                 (select-keys [:panels :polygons])))))))

(deftest the-shortcuts-run-elaborate-test
  (let [lean (pj/pose (rdatasets/ggplot2-mpg) :class :hwy)
        elaborate pj/elaborate
        calls (atom 0)]
    (with-redefs [pj/elaborate (fn [p] (swap! calls inc) (elaborate p))]
      (testing "pj/draft, pj/plan, pj/membrane and pj/plot run the step"
        (pj/draft lean)
        (pj/plan lean)
        (pj/membrane lean)
        (pj/plot lean)
        (is (= 4 (deref calls))))
      (testing "pj/pose->draft does not, and makes the same choices"
        (reset! calls 0)
        (let [direct (-> lean
                         pj/pose->draft
                         pj/draft->plan
                         (pj/plan->plot :svg {})
                         pj/svg-summary)]
          (is (= 0 (deref calls)))
          (is (= (pj/svg-summary lean) direct)))))))

(deftest a-mapping-no-chosen-layer-reads-is-warned-test
  ;; The check reads the layers the pose holds. The shortcuts run
  ;; `pj/elaborate` first, so there a pose and its elaborated form warn
  ;; alike; `pj/pose->draft` given the lean pose does not ask.
  (let [p (pj/pose (rdatasets/ggplot2-mpg) {:x :displ :y :hwy :text :model})
        warned? (fn [v] (boolean (re-find #"carries key\(s\) \[:text\] that no descendant layer accepts"
                                          (with-out-str (pj/plot v)))))]
    (is (warned? p))
    (is (warned? (pj/elaborate p)))
    (is (= "" (with-out-str (pj/pose->draft p))))))

(deftest idempotent-test
  (let [iris (rdatasets/datasets-iris)
        mpg (rdatasets/ggplot2-mpg)]
    (doseq [p [(pj/pose mpg :class :hwy)
               (pj/matrix iris [:sepal-length :sepal-width])
               (pj/matrix mpg [:displ :class])
               (pj/matrix mpg [:class nil] [nil :hwy])
               (pj/arrange [(pj/pose mpg :displ :hwy) (pj/pose mpg :class :hwy)])
               (-> iris (pj/pose :sepal-length :sepal-width) (pj/facet :species))]]
      (let [e (pj/elaborate p)]
        (is (= e (pj/elaborate e)))
        (is (= (pj/plot p) (pj/plot e)))
        ;; the step prints nothing, and the pose and its elaborated form
        ;; print the same messages when drawn
        (is (= "" (with-out-str (pj/elaborate p))))
        (is (= (with-out-str (pj/plot p)) (with-out-str (pj/plot e))))))))
