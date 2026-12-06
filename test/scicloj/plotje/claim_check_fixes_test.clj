(ns scicloj.plotje.claim-check-fixes-test
  "Defects found by checking the book's claims against the library
   (2026-12-03 and 2026-12-06), each held to the behaviour it has now:
   a shared axis keeps a bar's zero, a time of day or a duration is read
   as categories, `pj/svg-summary` counts every point, `pj/save` warns
   on an extension it does not write, and `pj/config` lists only keys
   that can be set."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]))

(defn- cell-domains
  "Each cell's `[x-domain y-domain]`, in the order of the cells."
  [composite]
  (mapv (fn [sub]
          (let [panel (-> sub :plan :panels first)]
            [(:x-domain panel) (:y-domain panel)]))
        (:sub-plots (pj/plan composite))))

(deftest a-shared-axis-keeps-a-bars-zero-test
  (let [v {:k ["a" "b" "c"] :n [3 5 2]}
        alone (-> (pj/lay-bar v :k :n) pj/plan :panels first :y-domain)]
    (testing "a bar cell beside a point cell, in either order"
      (doseq [cells [[(pj/lay-bar v :k :n) (pj/lay-point v :k :n)]
                     [(pj/lay-point v :k :n) (pj/lay-bar v :k :n)]]]
        (is (= [alone alone]
               (mapv second (cell-domains (pj/arrange cells {:share-scales #{:y}})))))))
    (testing "bars drawn across, sharing :x"
      (is (= [0.0 0.0]
             (mapv (comp first first)
                   (cell-domains (pj/arrange [(pj/lay-bar {:c ["p" "q"] :g [12 19]} :g :c)
                                              (pj/lay-bar {:c ["p" "q"] :g [22 29]} :g :c)]
                                             {:share-scales #{:x}}))))))
    (testing "two point cells are padded at both ends, as before"
      (let [[[_ a] [_ b]] (cell-domains (pj/arrange [(pj/lay-point v :k :n)
                                                     (pj/lay-point {:k ["a" "b"] :n [10 12]} :k :n)]
                                                    {:share-scales #{:y}}))]
        (is (= a b))
        (is (< (first a) 2.0))))))

(deftest a-time-of-day-or-a-duration-is-read-as-categories-test
  (doseq [[kind values expected]
          [["LocalTime" (map #(java.time.LocalTime/of % 0) [1 2 3]) ["01:00" "02:00" "03:00"]]
           ["Duration" (map #(java.time.Duration/ofHours %) [1 2 3]) ["PT1H" "PT2H" "PT3H"]]]]
    (testing kind
      (let [data {:t values :v [1 2 3]}
            printed (with-out-str
                      (is (= expected
                             (-> (pj/lay-point data :t :v)
                                 pj/plan
                                 :panels
                                 first
                                 :x-ticks
                                 :labels))))]
        (is (str/includes? printed (str "holds " kind)))
        (is (not (str/includes? printed ".atDay")))
        (is (thrown-with-msg? clojure.lang.ExceptionInfo #":x-type :temporal"
                              (pj/plan (pj/lay-point data :t :v {:x-type :temporal}))))))))

(deftest svg-summary-counts-points-of-every-radius-test
  (doseq [r [3 4 5]]
    (is (= 3 (:points (pj/svg-summary (pj/lay-point {:a [1 2 3] :b [1 2 3]} :a :b {:size r})))))))

(deftest save-warns-on-an-extension-it-does-not-write-test
  (let [dir (doto (java.io.File/createTempFile "plotje-save" "") (.delete) (.mkdirs))
        pose (pj/lay-point {:a [1 2] :b [1 2]} :a :b)
        printed (fn [file-name] (with-out-str (pj/save pose (str (java.io.File. dir ^String file-name)))))]
    (is (str/includes? (printed "plot.jpg") "extension .jpg"))
    (is (str/includes? (printed "plot.pdf") "extension .pdf"))
    (is (= "" (printed "plot.svg")))
    (is (= "" (printed "plot.png")))
    (is (= "" (printed "plot")))))

(deftest config-lists-only-keys-that-can-be-set-test
  (is (not-any? #{:legend-header-pad :legend-entry-height} (keys (pj/config)))))

(deftest the-hover-text-warning-lists-segment-test
  (is (str/includes? (with-out-str
                       (pj/plan (pj/lay-line {:a [1 2] :b [1 2] :t ["x" "y"]} :a :b {:tooltip :t})))
                     ":segment")))

(deftest stroke-dash-is-one-pattern-test
  (let [d {:a [1 2 3 4] :b [1 3 2 4] :g ["p" "q" "p" "q"]}]
    (doseq [v [:g :wavy "dashed" [] [0 2]]]
      (is (thrown-with-msg? clojure.lang.ExceptionInfo #":stroke-dash is one dash pattern"
                            (pj/plan (pj/lay-line d :a :b {:stroke-dash v})))))
    (doseq [v [:solid :dashed :dotted [6 4]]]
      (is (pj/plan (pj/lay-line d :a :b {:stroke-dash v}))))))

(deftest an-unknown-theme-key-is-reported-test
  (let [p (pj/lay-point {:a [1 2] :b [1 2]} :a :b)]
    (is (str/includes? (with-out-str (pj/options p {:theme {:border true}}))
                       ":theme does not recognize [:border]"))
    (is (str/includes? (with-out-str (pj/with-config {:theme {:border true}} (pj/plan p)))
                       ":theme does not recognize [:border]"))
    (is (= "" (with-out-str (pj/options p {:theme {:bg "#FFFFFF"}}))))
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #":theme does not recognize"
                          (pj/with-config {:strict true}
                            (pj/options p {:theme {:border true}}))))))

(deftest strict-in-plot-options-is-reported-test
  (let [p (pj/lay-point {:a [1 2] :b [1 2]} :a :b)]
    (is (str/includes? (with-out-str (pj/options p {:strict true})) "ignores :strict"))
    (is (str/includes? (with-out-str (pj/options p {:config {:strict true}})) "ignores :strict"))
    (is (not (contains? (:opts (binding [*out* (java.io.StringWriter.)]
                                 (pj/options p {:strict true})))
                        :strict)))))

(deftest two-shape-scales-report-an-error-test
  (let [d {:a [1 2 3] :b [1 2 3] :s ["p" "q" "r"]}]
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"Layers read :shape through different scales"
                          (-> (pj/pose d :a :b)
                              (pj/lay-point {:shape {:column :s :scale {:values [:square :circle :cross]}}})
                              (pj/lay-point {:shape {:column :s :scale {:values [:diamond :triangle :cross]}}})
                              pj/plan)))
    (is (= [:square :circle :cross]
           (->> (-> (pj/pose d :a :b)
                    (pj/lay-point {:shape {:column :s :scale {:values [:square :circle :cross]}}})
                    (pj/lay-point {:shape :s})
                    pj/plan
                    :shape-legend
                    :entries)
                (mapv :shape))))))

(deftest a-missing-facet-value-is-a-panel-labelled-na-drawn-last-test
  (let [d {:k ["b" nil "a" "b" "a" nil] :r ["u" "u" nil "v" "v" "u"]
           :n [1 nil 2 1 2 nil] :x [1 2 3 4 5 6] :y [1 2 3 4 5 6]}
        labels (fn [pose] (mapv (juxt :col-label :row-label) (:panels (pj/plan pose))))
        base (pj/lay-point d :x :y)]
    (is (= [["b" nil] ["a" nil] ["NA" nil]] (labels (pj/facet base :k))))
    (is (= [["1" nil] ["2" nil] ["NA" nil]] (labels (pj/facet base :n))))
    (testing "after the categories a :domain lists"
      (is (= [["a" nil] ["b" nil] ["NA" nil]]
             (labels (pj/facet base {:col {:column :k :scale {:domain ["a" "b"]}}})))))
    (testing "in a grid, last in each direction"
      (is (= ["b" "a" "NA"] (vec (distinct (map first (labels (pj/facet base {:col :k :row :r}))))))))
    (testing "a compound key holding a missing value comes last"
      (is (= ["b / u" "b / v" "a / v" "NA / u" "a / NA"]
             (mapv first (labels (pj/facet base {:col [:k :r]}))))))))

(deftest panels-sharing-an-axis-agree-on-its-ticks-test
  (let [y-labels (fn [panels] (mapv #(-> % :y-ticks :labels) panels))]
    (testing "the panels of a facet, one of them holding fractional values"
      (let [d {:part ["s" "s" "s" "s" "p" "p"] :dimension ["l" "l" "w" "w" "l" "l"]
               :t [1 2 1 2 1 2] :v [1.0 2.0 1.5 2.5 2.0 3.0]}
            labels (y-labels (:panels (-> d
                                          (pj/lay-point :t :v)
                                          (pj/facet [:part :dimension])
                                          pj/plan)))]
        (is (= 1 (count (distinct labels))))
        (is (every? #(str/includes? % ".") (first labels))))
      (testing "and each panel its own, where the axis is not shared"
        (is (= ["1" "2"]
               (-> {:g ["a" "a" "b" "b"] :t [1 2 1 2] :v [1 2 1.5 2.5]}
                   (pj/lay-point :t :v)
                   (pj/facet :g)
                   (pj/options {:share-scales #{:x}})
                   pj/plan
                   :panels
                   first
                   :y-ticks
                   :labels)))))
    (testing "the cells of an arrangement"
      (let [a (pj/lay-point {:t [1 2] :v [1.0 3.0]} :t :v)
            b (pj/lay-point {:t [1 2] :v [1.5 2.5]} :t :v)
            labels (y-labels (map (comp first :panels :plan)
                                  (:sub-plots (pj/plan (pj/arrange [[a] [b]]
                                                                   {:share-scales #{:y}
                                                                    :height 1200})))))]
        (is (= 1 (count (distinct labels))))
        (is (every? #(str/includes? % ".") (first labels)))))))
