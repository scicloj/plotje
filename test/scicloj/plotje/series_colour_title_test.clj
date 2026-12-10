(ns scicloj.plotje.series-colour-title-test
  "A series' columns are coloured and titled as one-column layers
   drawing the same columns are: a layer beside a series takes a colour
   and a legend entry by the rule for one-column layers, and the axis
   title names the columns in the legend's order."
  (:require [clojure.test :refer [deftest testing is]]
            [tablecloth.api :as tc]
            [scicloj.plotje.api :as pj]))

(def sales
  (tc/dataset {:quarter ["Q1" "Q2" "Q3" "Q4"]
               :revenue [120 150 140 190] :cost [90 100 115 120]
               :tax [18 24 21 30] :units [12 15 14 19]}))

(defn- quiet [f] (binding [*out* (java.io.StringWriter.)] (f)))

(defn- picture [pose] (quiet #(pj/plot pose)))

(defn- read-out
  "The axis title, the legend's entries and the colours drawn."
  [pose]
  (let [plan (quiet #(pj/plan pose))]
    {:y-label (:y-label plan)
     :legend (mapv :label (:entries (:legend plan)))
     :colors (disj (set (:colors (quiet #(pj/svg-summary pose)))) "none")}))

(deftest a-layer-with-data-of-its-own-beside-a-series
  (testing "points on a column of the series take that column's colour"
    (is (= (picture (-> sales
                        (pj/lay-line :quarter [:revenue :cost])
                        (pj/lay-point :quarter :revenue {:data sales})))
           (picture (-> sales
                        (pj/lay-line :quarter [:revenue :cost])
                        (pj/lay-point :quarter :revenue))))))
  (testing "points on another column join the legend, as beside two one-column layers"
    (is (= (picture (-> sales
                        (pj/lay-line :quarter [:revenue :cost])
                        (pj/lay-point :quarter :tax {:data sales})))
           (picture (-> sales
                        (pj/lay-line :quarter :revenue)
                        (pj/lay-line :quarter :cost)
                        (pj/lay-point :quarter :tax {:data sales})))))
    (is (= {:y-label "revenue, cost, tax"
            :legend ["revenue" "cost" "tax"]}
           (dissoc (read-out (-> sales
                                 (pj/lay-line :quarter [:revenue :cost])
                                 (pj/lay-point :quarter :tax {:data sales})))
                   :colors))))
  (testing "a line beside a bar series"
    (let [r (read-out (-> sales
                          (pj/lay-bar :quarter [:revenue :cost] {:position :stack})
                          (pj/lay-line :quarter :units {:data sales})))]
      (is (= "revenue, cost, units" (:y-label r)))
      (is (= ["revenue" "cost" "units"] (:legend r)))
      (is (= 3 (count (:colors r)))))))

(deftest two-series-on-one-panel
  ;; Each series brings data of its own, so each is pivoted apart; one
  ;; axis draws all their columns.
  (testing "bars of two columns and lines of two others"
    (let [r (read-out (-> sales
                          (pj/lay-bar :quarter [:revenue :cost] {:data sales :position :dodge})
                          (pj/lay-line :quarter [:tax :units] {:data sales})))]
      (is (= "revenue, cost, tax, units" (:y-label r)))
      (is (= ["revenue" "cost" "tax" "units"] (:legend r)))))
  (testing "two series sharing a column, read as four one-column layers are"
    (is (= (dissoc (read-out (-> sales
                                 (pj/lay-line :quarter [:revenue :cost] {:data sales})
                                 (pj/lay-point :quarter [:revenue :tax] {:data sales})))
                   :colors)
           (dissoc (read-out (-> sales
                                 (pj/lay-line :quarter :revenue)
                                 (pj/lay-line :quarter :cost)
                                 (pj/lay-point :quarter :revenue)
                                 (pj/lay-point :quarter :tax)))
                   :colors)
           {:y-label "revenue, cost, tax"
            :legend ["revenue" "cost" "tax"]}))))

(deftest the-title-lists-the-columns-in-the-legends-order
  (testing "in the order written, across layers and within a series"
    (is (= "tax, revenue, cost"
           (:y-label (read-out (-> sales
                                   (pj/lay-line :quarter :tax)
                                   (pj/lay-line :quarter [:revenue :cost]))))
           (:y-label (read-out (-> sales
                                   (pj/lay-line :quarter :tax)
                                   (pj/lay-line :quarter :revenue)
                                   (pj/lay-line :quarter :cost))))))
    (is (= "revenue, cost, tax"
           (:y-label (read-out (-> sales
                                   (pj/lay-line :quarter [:revenue :cost])
                                   (pj/lay-line :quarter :tax)))))))
  (testing "in the order a colour :domain lists them, for a series and for layers"
    (is (= {:y-label "tax, revenue, cost" :legend ["tax" "revenue" "cost"]}
           (dissoc (read-out (-> sales
                                 (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})
                                 (pj/scale :color {:domain [:tax :revenue :cost]})))
                   :colors)
           (dissoc (read-out (-> sales
                                 (pj/lay-line :quarter :revenue)
                                 (pj/lay-line :quarter :cost)
                                 (pj/lay-line :quarter :tax)
                                 (pj/scale :color {:domain ["tax" "revenue" "cost"]})))
                   :colors)))))

(deftest a-written-title-wins-over-the-columns
  (testing ":y-label beside a colour :domain"
    (is (= {:y-label "amount" :legend ["tax" "revenue" "cost"]}
           (dissoc (read-out (-> sales
                                 (pj/lay-bar :quarter [:revenue :cost :tax] {:position :stack})
                                 (pj/scale :color {:domain [:tax :revenue :cost]})
                                 (pj/options {:y-label "amount"})))
                   :colors))))
  (testing ":y-label beside a scale of the series' own"
    (is (= "amount"
           (:y-label (read-out (-> sales
                                   (pj/lay-line :quarter {:series [:revenue :cost :tax]
                                                          :scale {:type :log}})
                                   (pj/scale :color {:domain [:tax :revenue :cost]})
                                   (pj/options {:y-label "amount"})))))))
  (testing "a :label in the series' own scale"
    (is (= "money"
           (:y-label (read-out (-> sales
                                   (pj/lay-line :quarter {:series [:revenue :cost]
                                                          :scale {:label "money"}}))))))))

(deftest a-named-key-column-keeps-its-legend-title
  (let [plan (quiet #(pj/plan (-> sales
                                  (pj/lay-line :quarter {:series [:revenue :cost] :as :metric})
                                  (pj/lay-point :quarter :tax {:data sales}))))]
    (is (= :metric (get-in plan [:legend :title])))
    (is (= ["revenue" "cost" "tax"] (mapv :label (get-in plan [:legend :entries]))))))

(deftest a-message-names-a-series-by-its-columns
  (let [m (try (quiet #(pj/plan (-> sales
                                    (tc/add-column :region ["n" "n" "s" "s"])
                                    (pj/lay-point :quarter [:revenue :cost])
                                    (pj/lay-point :quarter :region))))
               nil
               (catch clojure.lang.ExceptionInfo e (ex-message e)))]
    (is (re-find #"pj/lay-point draws the series revenue, cost \(numerical\)" m))
    (is (re-find #"name the columns in a facet in place of the series -- \(pj/facet pose \{:y \[:revenue :cost :region\]\}\)" m))
    (is (not (re-find #":value" m)))))
