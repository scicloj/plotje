(ns scicloj.plotje.release-followups-test
  "Defects re-measured from the backlog on 2026-12-06 and fixed for the
   release after 0.18.0: a summary that ignored `:position :dodge`,
   layer types that accepted a `:position` they never apply, legends
   drawn below a short canvas, a linear model drawn wrong on a log axis,
   and value labels that lifted bars off their baseline."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]))

(defn- first-layer [pose]
  (-> pose
      pj/plan
      :panels
      first
      :layers
      first))

(deftest a-written-position-is-applied-or-reported-test
  (let [d {:g ["a" "a" "b" "b" "a" "b"] :v [1 2 3 4 2 5] :k ["p" "q" "p" "q" "p" "q"]}]
    (testing "a summary and a text layer dodge their groups"
      (doseq [pose [(pj/lay-summary d :g :v {:color :k :position :dodge})
                    (pj/lay-text d :g :v {:text :v :color :k :position :dodge})]]
        (let [l (first-layer pose)]
          (is (= :dodge (:position l)))
          (is (= 2 (-> l
                       :dodge-ctx
                       :n-groups)))
          (is (= #{0 1} (set (map :dodge-idx (:groups l))))))))
    (testing "layer types with nothing to dodge, stack or fill warn"
      (let [n {:n [1.0 2.0 3.0 1.5] :m [2.0 1.0 3.0 2.5] :k ["p" "q" "p" "q"]}]
        ;; Reported where the layer is written, by the `pj/lay-*` call.
        (doseq [build [#(pj/lay-histogram n :n {:color :k :position :stack})
                       #(pj/lay-rug n :n {:position :dodge})
                       #(pj/lay-tile n :n :m {:position :dodge})]]
          (is (re-find #"does not recognize \[:position\]"
                       (with-out-str (pj/plan (build))))))))))

(deftest legends-that-do-not-fit-start-a-second-column-test
  (let [d {:a [1 2 3 4] :b [1 2 3 4] :c ["p" "q" "r" "s"] :z [1 2 3 4]
           :w [0.1 0.5 0.7 1] :h ["u" "v" "w" "x"]}
        pose (pj/lay-point d :a :b {:color :c :size :z :alpha :w :shape :h})
        layout-at (fn [h] (:layout (pj/plan (pj/options pose {:height h}))))]
    (testing "at the default height the four legends stack in one column"
      (let [l (layout-at 400)]
        (is (= [[:color :size :alpha :shape]]
               (mapv #(mapv :kind (:legends %)) (:legend-columns l))))
        (is (== 100 (:legend-w l)))))
    (testing "on a shorter plot the legends that do not fit move right"
      (let [l (layout-at 300)]
        (is (= [[:color :size] [:alpha :shape]]
               (mapv #(mapv :kind (:legends %)) (:legend-columns l))))
        (is (== 200 (:legend-w l)))
        (is (every? (set (:texts (pj/svg-summary (pj/options pose {:height 300}))))
                    ["c" "z" "w" "h"]))))))

(deftest a-linear-model-on-a-log-axis-is-fitted-in-log-units-test
  (testing "points on a straight line in log units are passed through"
    (let [g (-> {:a [1 10 100 1000] :b [1 2 3 4]}
                (pj/lay-smooth :a :b {:stat :linear-model})
                (pj/scale :x {:type :log})
                first-layer
                :groups
                first)]
      (is (< (Math/abs (- 1.0 (:y1 g))) 1e-9))
      (is (< (Math/abs (- 4.0 (:y2 g))) 1e-9))))
  (testing "on a log y axis the ends are read back as data values"
    (let [g (-> {:a [1 2 3 4 5] :b [10 100 1000 10000 100000]}
                (pj/lay-smooth :a :b {:stat :linear-model})
                (pj/scale :y {:type :log})
                first-layer
                :groups
                first)]
      (is (< (Math/abs (- 10.0 (:y1 g))) 1e-6))
      (is (< (Math/abs (- 100000.0 (:y2 g))) 1e-3)))))

(deftest value-labels-keep-bars-on-their-baseline-test
  (let [b [{:c :a :v 1} {:c :b :v 22222}]]
    (testing "the axis starts at zero with the labels as without them"
      (is (= 0.0 (-> b
                     (pj/lay-bar :c :v)
                     (pj/lay-text {:text :v})
                     pj/plan
                     :panels
                     first
                     :y-domain
                     first))))
    (testing "drawn across, too"
      (is (= 0.0 (-> b
                     (pj/lay-bar :c :v)
                     (pj/lay-label {:text :v})
                     (pj/coord :flip)
                     pj/plan
                     :panels
                     first
                     :x-domain
                     first))))
    (testing "a scatter crossing zero is still fitted at both ends"
      (is (neg? (-> {:n [-2 0 2] :m [-0.2 0.0 0.3] :t ["a" "b" "c"]}
                    (pj/lay-point :n :m)
                    (pj/lay-text {:text :t})
                    pj/plan
                    :panels
                    first
                    :y-domain
                    first))))
    (is (not (str/blank? (str (pj/plot (-> b
                                           (pj/lay-bar :c :v)
                                           (pj/lay-text {:text :v})))))))))

(deftest cells-filtering-on-string-column-names-test
  ;; Reported on Zulip (#plotje > pj/facet and string column names?):
  ;; the check for a regular split called the column name as a function.
  (let [ds {"a" [1 2 3 4] "b" [4 3 2 1] "g" ["p" "q" "p" "q"] "h" ["u" "u" "v" "v"]}
        base (pj/lay-point ds "a" "b")]
    (testing "a row of cells"
      (let [plan (pj/plan (pj/arrange base [{:where {"g" "p"}} {:where {"g" "q"}}]))]
        (is (= :facet-grid (:layout-type plan)))
        (is (= 2 (count (:panels plan))))))
    (testing "a grid of cells"
      (let [plan (pj/plan (pj/arrange base [{:where {"g" "p" "h" "u"}} {:where {"g" "q" "h" "u"}}
                                            {:where {"g" "p" "h" "v"}} {:where {"g" "q" "h" "v"}}]
                                      {:cols 2}))]
        (is (= :facet-grid (:layout-type plan)))
        (is (= 4 (count (:panels plan))))))))
