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
    (testing "a layer added after the step is drawn beside the chosen layer"
      (is (= [[:boxplot :point]]
             (cell-layer-types (-> mpg (pj/pose :class :hwy) pj/elaborate pj/lay-point))))
      (is (= [[:point]]
             (cell-layer-types (-> mpg (pj/pose :class :hwy) pj/lay-point)))))))

(deftest lay-infer-test
  (is (thrown-with-msg?
       clojure.lang.ExceptionInfo
       #"pj/lay was given :infer, which names no layer type"
       (pj/lay (pj/pose (rdatasets/ggplot2-mpg) :class :hwy) :infer)))
  (testing "a pose holding an :infer layer reports the same error, whoever wrote it"
    (let [mpg (rdatasets/ggplot2-mpg)
          leaf (-> mpg (pj/pose :class :hwy) (assoc :layers [{:layer-type :infer}]))
          literal {:data mpg :mapping {:x :class :y :hwy} :layers [{:layer-type :infer}]}
          root (-> (pj/arrange [(pj/pose mpg :class :hwy) (pj/pose mpg :displ :hwy)])
                   (assoc :layers [{:layer-type :infer}]))]
      (doseq [[f pose] [[pj/elaborate leaf] [pj/pose->draft leaf] [pj/plot literal] [pj/plot root]]]
        (is (thrown-with-msg?
             clojure.lang.ExceptionInfo
             #"^A layer of the pose has the layer type :infer, which names no layer type"
             (f pose)))))))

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

(deftest a-pose-with-no-data-test
  (testing "no data and no layer: the error drawing reports"
    (is (thrown-with-msg? clojure.lang.ExceptionInfo
                          #"A pose with no data and no layers has nothing to draw"
                          (pj/elaborate (pj/pose {:x :a :y :b})))))
  (testing "no data and a layer: unchanged, and drawn as a panel reading no data"
    (let [p (pj/lay-point (pj/pose {:x :a :y :b}))]
      (is (= p (pj/elaborate p)))
      (is (some #{"no data"} (:texts (pj/svg-summary p))))))
  (testing "an empty pose, with no mapping, is not a template"
    (is (= (pj/pose) (pj/elaborate (pj/pose))))))

(defn- drawn
  "What a pose draws, or the error it reports: through the shortcuts,
   which run `pj/elaborate`, and through the direct path, which does not."
  [v]
  (let [summary (fn [f] (try (select-keys (pj/svg-summary (f)) [:panels :points :lines :polygons :texts])
                             (catch Exception e (ex-message e))))]
    [(summary #(pj/plot v))
     (summary #(-> v pj/->pose pj/pose->draft (pj/draft->plot :svg {})))]))

(deftest the-default-of-a-series-test
  (let [d {:week [1 2 3 4] :adults [30 25 28 35] :children [20 15 18 22]}
        p (pj/lay-line d {:y [:adults :children]})]
    (testing "the default the draft writes after the pivot, written by both writers"
      (is (= {:x :week} (:mapping (pj/elaborate p))))
      (is (= {:x :week} (:mapping (pj/infer-mapping p)))))
    (testing "drawn the same"
      (let [[a b] (drawn p)]
        (is (= a b))
        (is (= 2 (:lines a)))))))

(deftest a-cells-default-left-to-the-draft-test
  (let [d1 {:adults [30 25 28 35]}
        d2 {:week [1 2 3 4] :adults [30 25 28 35]}
        d3 {:week [1 2 3 4] :adults [30 25 28 35] :children [20 15 18 22]}]
    (testing "where writing a cell's default changes which cells a layer above reaches"
      (let [v (-> (pj/arrange [(pj/pose d3 {:x :week :y :adults}) (pj/pose d3)]) pj/lay-point)]
        (is (= v (pj/elaborate v)))
        (is (apply = (drawn v)))))
    (testing "a write is checked over every cell as made: writing one cell's
              default alone moved the histogram at the root"
      (doseq [v [(-> (pj/arrange [(pj/pose d1) (pj/pose d2)]) pj/lay-histogram)
                 (-> (pj/arrange [(pj/pose d1) (pj/pose d3)]) pj/lay-point)
                 (-> (pj/arrange [(pj/pose d1) (pj/arrange [(pj/pose d2) (pj/pose d3)])]) pj/lay-smooth)]]
        (is (apply = (drawn v)))))))

(deftest a-facet-over-columns-in-an-arrangement-test
  (let [d {:week [1 2 3 4] :adults [30 25 28 35] :children [20 15 18 22]}
        arr (pj/arrange [(pj/pose d :week :adults)
                         (-> (pj/pose d {:x :week}) (pj/facet {:y [:adults :children]}))])]
    (testing "a layer at the root reaches the cells of the facet as they are
              drawn, so no second layer is chosen there"
      (let [[a b] (drawn (pj/lay-point arr))]
        (is (= a b))
        (is (= 12 (:points a))))
      (is (apply = (drawn (pj/lay-smooth arr)))))
    (testing "the chosen layer is written at the root, as (-> arrangement
              pj/lay-point) writes it, so a layer added later draws over it"
      (is (= [{:layer-type :point}] (:layers (pj/elaborate arr))))
      (is (= (pj/plot (-> arr pj/lay-point pj/lay-smooth))
             (pj/plot (-> arr pj/elaborate pj/lay-smooth)))))
    (testing "where a layer at the root would reach a panel holding a layer
              of its own, the chosen layers are written on the cells"
      (let [v (pj/arrange [(pj/pose d :week :children)
                           (-> d (pj/lay-line :week :adults) (pj/facet {:y [:adults :children]}))])
            e (pj/elaborate v)]
        (is (empty? (:layers e)))
        (is (= [{:layer-type :point}] (get-in e [:poses 0 :poses 0 :layers])))
        (is (apply = (drawn v)))))
    (testing "a layer at the root drawn only in the cells of a facet does not
              reach the cell beside it, which gets no default mapping"
      (let [v (-> (pj/arrange [(-> (pj/pose d) (pj/facet {:y [:adults :children]}))
                               (pj/lay-point d :week :children)])
                  pj/lay-histogram)]
        (is (empty? (get-in (pj/elaborate v) [:poses 0 :poses 1 :mapping])))
        (is (apply = (drawn v)))))))

(deftest the-layer-type-is-chosen-before-the-plan-test
  (let [d {:week [1 2 3 4] :adults [30 25 28 35]}
        arr (pj/arrange [(pj/pose {:x :a :y :b}) (pj/pose d :week :adults)])
        caller (fn [f] (try (f) nil (catch clojure.lang.ExceptionInfo e
                                      [(:caller (ex-data e)) (ex-message e)])))]
    (testing "a cell naming columns that no data and no layer reach reports
              what a pose with no data and no layers reports"
      (let [[c m] (caller #(pj/plot arr))]
        (is (= "pj/elaborate" c))
        (is (re-find #"^A pose with no data and no layers has nothing to draw: the mapping \{:x :a, :y :b\}" m))
        (is (= m (second (caller #(pj/plot (pj/pose {:x :a :y :b})))))))
      (is (= "pj/pose->draft" (first (caller #(-> arr pj/->pose pj/pose->draft))))))
    (testing "the same cell reached by a layer draws a panel reading \"no data\""
      (is (= 2 (:panels (pj/svg-summary (pj/lay-point arr))))))
    (testing "pj/draft->plan reports a draft layer with no :mark"
      (let [hand (update-in (pj/draft (pj/pose d :week :adults)) [:layers 0] dissoc :mark :stat)
            [c m] (caller #(pj/draft->plan hand))]
        (is (= "pj/draft->plan" c))
        (is (re-find #"^A draft layer has no :mark" m))))
    (testing "the plan still chooses the stat a mark leaves open: a bar
              with no :y counts the rows of each category"
      (is (= [2 1] (->> (pj/lay-bar {:city ["a" "b" "a"]} :city)
                        pj/plan
                        :panels
                        first
                        :layers
                        first
                        :groups
                        first
                        :counts
                        (mapv :count)))))))

(deftest a-columns-error-while-choosing-the-layer-is-reported-test
  (testing "under :strict an :object column reports its own error, with a layer written or not"
    (let [d {:day [#inst "2024-01-01" #inst "2024-01-02"] :sales [3 5]}
          message (fn [f] (try (pj/with-config {:strict true} (f)) nil
                               (catch clojure.lang.ExceptionInfo e (ex-message e))))]
      (doseq [f [#(pj/plot (pj/lay-point d :day :sales))
                 #(pj/plot (pj/pose d :day :sales))
                 #(pj/elaborate (pj/pose d :day :sales))
                 #(pj/pose->draft (pj/pose d :day :sales))]]
        (is (re-find #"names the column :day, whose tech.ml.dataset column dtype is :object" (str (message f))))))))

(deftest a-value-on-x-or-y-chooses-a-layer-as-the-draft-reads-it-test
  ;; A value on :x or :y is read as a column holding it on every row,
  ;; as the draft reads it. In 0.19.0 the plan chose these layers; the
  ;; step chose none, and the drawing reported a draft layer with no :mark.
  (let [iris (rdatasets/datasets-iris)]
    (is (= [:point] (layer-types (pj/elaborate (pj/pose iris {:x 5 :y 6})))))
    (is (= 1 (:points (pj/svg-summary (pj/pose iris {:x 5 :y 6})))))
    (is (= 1 (:polygons (pj/svg-summary (pj/pose iris {:x {:value 3}})))))
    (is (= 150 (:points (pj/svg-summary (pj/pose iris {:x :sepal-length :y {:value 3}})))))))

(deftest a-matrix-with-a-categorical-column-on-y-alone-draws-test
  ;; The step writes a bar with {:y :class :x nil} for the cell
  ;; [nil :class]; an :x written nil names no column (Rule S3), so the
  ;; bar is drawn on its side, as without the step.
  (let [mpg (rdatasets/ggplot2-mpg)
        marg (pj/matrix mpg [:displ nil] [nil :class])]
    (is (= 3 (:panels (pj/svg-summary marg))))
    (let [cell-marks (fn [plan]
                       (mapv (fn [sub] (mapv :mark (mapcat :layers (:panels (:plan sub)))))
                             (:sub-plots plan)))]
      (is (= [[:bar] [] [:boxplot] [:rect]]
             (cell-marks (pj/plan marg))
             (cell-marks (-> marg
                             pj/pose->draft
                             pj/draft->plan)))))
    (testing "a layer with :x nil and its one column on :y is drawn on its side"
      (is (= 7 (:polygons (pj/svg-summary (-> (pj/pose mpg {:y :class})
                                              (pj/lay-bar {:x nil}))))))
      (is (= (pj/svg-summary (pj/lay-histogram mpg {:y :hwy}))
             (pj/svg-summary (pj/lay-histogram mpg {:y :hwy :x nil})))))))
