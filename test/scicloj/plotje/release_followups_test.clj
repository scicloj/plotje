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

(defn- layout-at-opts [pose o]
  (-> pose
      (pj/options o)
      pj/plan
      :layout))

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
    (testing "a text layer and a summary take :dodge, and no other position"
      (doseq [pose [(pj/lay-text d :g :v {:text :v :color :k :position :stack})
                    (pj/lay-summary d :g :v {:color :k :position :stack})]]
        (is (nil? (:position (first-layer pose)))))
      ;; Uneven groups stacked failed to draw while the text layer carried :stack.
      (is (string? (str (pj/plot (pj/lay-text {:g ["a" "b" "a"] :v [2 3 4] :k ["p" "p" "q"]}
                                              :g :v {:color :k :text :v :position :stack}))))))
    (testing "dodged labels with the categories on :y stay inside the panel"
      (let [agg {:day ["mon" "tue" "mon" "tue"] :site ["p" "p" "q" "q"] :count [3 5 4 2]}
            pose (-> agg
                     (pj/lay-bar :count :day {:color :site :position :dodge})
                     (pj/lay-text {:text :count :color :site :position :dodge}))
            ys (->> (str (pj/plot pose))
                    (re-seq #"translate\(([-0-9.]+)[, ]+([-0-9.]+)\)")
                    (map #(Double/parseDouble (nth % 2))))]
        (is (seq ys))
        (is (every? #(<= -1.0 % 400.0) ys))))
    (testing "layer types with nothing to dodge, stack or fill warn"
      (let [n {:n [1.0 2.0 3.0 1.5] :m [2.0 1.0 3.0 2.5] :k ["p" "q" "p" "q"]}]
        ;; Reported where the layer is written, by the `pj/lay-*` call.
        (doseq [build [#(pj/lay-rug n :n {:position :dodge})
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
                    ["c" "z" "w" "h"]))))
    (testing "on a narrow plot the legends keep one column and the panel its width"
      (doseq [o [{:width 360 :height 220 :title "Four legends"}
                 {:width 300 :height 120}]]
        (let [l (layout-at-opts pose o)]
          (is (= 1 (count (:legend-columns l))))
          (is (== 100 (:legend-w l))))))))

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

(def ^:private spread
  "Values spread over three decades, with their base-10 logarithms."
  (let [xs [1.0 1.5 2.0 3.0 5.0 7.0 10.0 15.0 20.0 40.0 60.0 100.0 300.0 700.0 1000.0]
        ys [2.0 3.0 2.5 4.0 6.0 5.0 9.0 12.0 11.0 20.0 30.0 50.0 90.0 200.0 400.0]]
    {:x xs :y ys :g (take 15 (cycle ["p" "q"]))
     :lx (mapv #(Math/log10 %) xs) :ly (mapv #(Math/log10 %) ys)}))

(defn- close-all? [as bs]
  (and (= (count as) (count bs))
       (every? #(< (Math/abs (- (double (first %)) (double (second %)))) 1e-9)
               (map vector as bs))))

(deftest every-stat-on-a-log-axis-computes-in-log-units-test
  (testing "histogram bins are equal in log units"
    (let [bars (-> spread
                   (pj/lay-histogram :x {:bins 3})
                   (pj/scale :x {:type :log})
                   first-layer
                   :groups
                   first
                   :bars)]
      (is (close-all? [1.0 10.0 100.0 1000.0]
                      (conj (mapv :lo bars) (:hi (last bars)))))
      (is (= [6 5 4] (mapv :count bars)))))
  (testing "a density is the density of the logarithms, on a grid read back as data values"
    (let [on-log (-> spread
                     (pj/lay-density :x)
                     (pj/scale :x {:type :log})
                     first-layer
                     :groups
                     first)
          of-logs (-> spread
                      (pj/lay-density :lx)
                      first-layer
                      :groups
                      first)]
      (is (close-all? (map #(Math/log10 %) (:xs on-log)) (:xs of-logs)))
      (is (close-all? (:ys on-log) (:ys of-logs)))))
  (testing "a LOESS curve is the curve through the logarithms"
    (let [on-log (-> spread
                     (pj/lay-smooth :x :y)
                     (pj/scale :x {:type :log})
                     (pj/scale :y {:type :log})
                     first-layer
                     :groups
                     first)
          of-logs (-> spread
                      (pj/lay-smooth :lx :ly)
                      first-layer
                      :groups
                      first)]
      (is (close-all? (map #(Math/log10 %) (:xs on-log)) (:xs of-logs)))
      (is (close-all? (map #(Math/log10 %) (:ys on-log)) (:ys of-logs)))))
  (testing "a summary on a log axis is the geometric mean, as ggplot2's mean_se is there"
    (let [g (-> spread
                (pj/lay-summary :g :y)
                (pj/scale :y {:type :log})
                first-layer
                :groups
                first)
          ps (take-nth 2 (:ly spread))
          geo (Math/pow 10.0 (/ (reduce + ps) (count ps)))]
      (is (< (Math/abs (- geo (first (:ys g)))) 1e-9))))
  (testing "a boxplot's quartiles interpolate between logarithms"
    (let [box (-> {:g (repeat 4 "a") :v [1.0 10.0 100.0 1000.0]}
                  (pj/lay-boxplot :g :v)
                  (pj/scale :y {:type :log})
                  first-layer
                  :boxes
                  first)]
      ;; Type-7 median of the logarithms 0 1 2 3 is 1.5.
      (is (< (Math/abs (- (Math/pow 10.0 1.5) (:median box))) 1e-9))))
  (testing "2D bins are equal in log units on both axes"
    (let [panel (-> spread
                    (pj/lay-tile :x :y)
                    (pj/scale :x {:type :log})
                    (pj/scale :y {:type :log})
                    pj/plan
                    :panels
                    first)]
      (is (= :log (-> panel :x-scale :type)))
      (is (< (first (:x-domain panel)) 1.0 1000.0 (second (:x-domain panel))))))
  (testing "contour lines on log axes are drawn in data values"
    (let [levels (-> spread
                     (pj/lay-contour :x :y)
                     (pj/scale :x {:type :log})
                     (pj/scale :y {:type :log})
                     first-layer
                     :levels)
          xs (for [l levels pl (:polylines l) [px _] pl] px)]
      (is (seq xs))
      (is (every? pos? xs)))))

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
    (testing "an axis ending at zero, under bars that are all negative, also stays at zero"
      (is (= 0.0 (-> {:c ["a" "b" "c"] :v [-1 -2 0] :lab ["-1" "-2" "zero"]}
                     (pj/lay-bar :c :v)
                     (pj/lay-text {:text :lab})
                     pj/plan
                     :panels
                     first
                     :y-domain
                     second))))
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

(deftest the-zero-baseline-is-kept-only-under-bars-test
  ;; Found by the release review: keeping zero for every axis ending there
  ;; moved notes and labels that do not sit on bars.
  (let [y-domain (fn [pose] (-> pose
                                pj/plan
                                :panels
                                first
                                :y-domain))]
    (testing "a labelled scatter reaching zero with :include is widened as before"
      (is (neg? (first (y-domain (-> {:n [1 2 3] :m [0 2 3] :t ["z" "b" "c"]}
                                     (pj/lay-point :n :m)
                                     (pj/lay-text {:text :t})
                                     (pj/scale :y {:include 0})))))))
    (testing "a label shifted below zero with :dy widens the axis"
      (is (neg? (first (y-domain (-> {:c ["a" "b" "c"] :v [0.2 5 10]}
                                     (pj/lay-bar :c :v)
                                     (pj/lay-text {:text :v :dy -1})))))))
    (testing "a note in drawing units on bars is drawn where it is written"
      (let [svg (str (pj/plot (-> {:c ["a" "b" "c"] :v [0.2 5 10]}
                                  (pj/lay-bar :c :v)
                                  (pj/lay-text {:in :drawing-area :x 10 :y 300 :text "NOTE"}))))]
        ;; The translate wrapping the note: 305 down, as written, not 0.
        (is (= "305.00"
               (second (re-find #"translate\([-0-9.]+,([-0-9.]+)\)\"\} \[:g \[:text \{[^}]*\} \"NOTE\"" svg))))))))

(deftest legend-columns-wait-for-a-known-height-test
  (is (= 1 (-> {:a [1 2 3 4] :b [1 2 3 4] :c ["p" "q" "r" "s"] :z [1 2 3 4]
                :w [0.1 0.5 0.7 1] :h ["u" "v" "w" "x"]}
               (pj/lay-point :a :b {:color :c :size :z :alpha :w :shape :h})
               (pj/options {:panel-height 600})
               pj/plan
               :layout
               :legend-columns
               count))))

(deftest histogram-groups-share-bins-and-take-a-position-test
  (let [d {:v [1.0 1.5 2.0 2.5 3.0 3.5 4.0 4.5 5.0 9.0 2.2 2.8 3.3 3.9]
           :k ["p" "p" "p" "p" "p" "p" "p" "p" "p" "p" "q" "q" "q" "q"]}
        groups (fn [pose]
                 (-> pose
                     pj/plan
                     :panels
                     first
                     :layers
                     first
                     :groups))
        edges (fn [g] (set (map (juxt :lo :hi) (:bars g))))
        plain (into {}
                    (map (juxt (juxt :lo :hi) (comp double :count)))
                    (:bars (first (groups (pj/lay-histogram d :v)))))]
    (testing "every group is counted on the edges of the whole layer"
      (let [[p q] (groups (pj/lay-histogram d :v {:color :k}))]
        (is (every? (set (keys plain)) (concat (edges p) (edges q))))
        ;; Group q spans only the middle bins: empty bins past its values
        ;; are left out.
        (is (< (count (edges q)) (count plain)))))
    (testing ":stack piles the groups to the count of the uncoloured bin"
      (let [gs (groups (pj/lay-histogram d :v {:color :k :position :stack}))
            tops (reduce (fn [m {:keys [lo hi y1]}] (update m [lo hi] (fnil max 0) y1))
                         {} (mapcat :bars gs))]
        (is (= plain tops))
        (is (every? #(<= (:y0 %) (:y1 %)) (mapcat :bars gs)))))
    (testing ":fill gives each bin a total of one"
      (let [gs (groups (pj/lay-histogram d :v {:color :k :position :fill}))
            tops (reduce (fn [m {:keys [lo hi y1]}] (update m [lo hi] (fnil max 0) y1))
                         {} (mapcat :bars gs))]
        ;; An empty bin has nothing to share and stays at zero.
        (is (every? (fn [[bin top]]
                      (if (pos? (plain bin))
                        (< (Math/abs (- 1.0 top)) 1e-9)
                        (zero? top)))
                    tops))))
    (testing ":dodge numbers the groups, and the renderer narrows each bar"
      (let [pose (pj/lay-histogram d :v {:color :k :position :dodge})]
        (is (= [0 1] (mapv :dodge-idx (groups pose))))
        (is (not= (pj/plot pose) (pj/plot (pj/lay-histogram d :v {:color :k}))))))
    (testing "a single-group histogram is unchanged by any position"
      (is (= (pj/plot (pj/lay-histogram d :v))
             (pj/plot (pj/lay-histogram d :v {:position :stack}))))))
  (testing "bars at numerical places stack and dodge when asked, and overlap otherwise"
    (let [d {:hour [9 10 11 9 10 11] :n [3 5 2 1 2 4] :shop ["a" "a" "a" "b" "b" "b"]}
          tallest (fn [pose]
                    (->> (-> pose pj/plan :panels first :layers first :groups)
                         (mapcat :bars)
                         (map :y1)
                         (reduce max)))
          drawn (fn [position]
                  (pj/plot (pj/lay-bar d :hour :n (cond-> {:color :shop}
                                                    position (assoc :position position)))))]
      ;; Stacked, the tallest place holds 5 + 2.
      (is (== 7 (tallest (pj/lay-bar d :hour :n {:color :shop :position :stack}))))
      (is (not= (drawn nil) (drawn :dodge)))
      (is (not= (drawn nil) (drawn :stack))))))

(deftest step-and-area-join-categories-in-axis-order-test
  ;; The days are in data order and not in dictionary order; renamed to
  ;; letters in dictionary order, the drawn path must be the same.
  (let [visits [3 5 4 6]
        drawn (fn [lay days flip?]
                (pr-str (pj/plot (cond-> (lay {:day days :visits visits} :day :visits)
                                   flip? (pj/coord :flip)))))
        paths (fn [svg] (re-seq #":d \"[^\"]*\"" svg))]
    (doseq [lay [pj/lay-step pj/lay-area pj/lay-line]
            flip? [false true]]
      (is (= (paths (drawn lay ["a" "b" "c" "d"] flip?))
             (paths (drawn lay ["mon" "tue" "wed" "thu"] flip?)))))))

(deftest fill-keeps-whole-x-ticks-test
  (let [d {:hour [9 10 11 9 10 11] :sales [3 5 2 1 2 4] :shop ["a" "a" "a" "b" "b" "b"]}]
    (is (= ["9" "10" "11"]
           (-> (pj/lay-bar d :hour :sales {:color :shop :position :fill})
               pj/plan
               :panels
               first
               :x-ticks
               :labels)))))

(deftest binwidth-histogram-draws-its-last-bin-test
  (let [d {:v [0.0 0.4 1.1 2.3 2.9]}
        plan-of (fn [pose] (-> pose pj/plan :panels first))]
    (let [panel (plan-of (pj/lay-histogram d :v {:binwidth 1}))
          edges (->> panel :layers first :groups (mapcat :bars) (map :hi))]
      (is (>= (second (:x-domain panel)) (reduce max edges))))
    (let [panel (plan-of (-> (pj/lay-histogram {:v [1 3 10 40 300]} :v {:binwidth 0.5})
                             (pj/scale :x :log)))
          edges (->> panel :layers first :groups (mapcat :bars) (map :hi))]
      (is (>= (* 1.0000001 (second (:x-domain panel))) (reduce max edges))))))
