(ns scicloj.plotje.empty-count-column-test
  "A counting bar on a column holding nothing draws an empty panel that
   says so. tech.ml.dataset gives a column with no values the dtype
   :boolean, which is categorical (`pj/dtype-column-types`), so the bar
   reads it as it reads any column of categories, and nothing calls the
   column numerical."
  (:require [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]))

(defn- message [pose]
  (try (binding [*out* (java.io.StringWriter.)] (pj/plan pose))
       nil
       (catch clojure.lang.ExceptionInfo e (ex-message e))))

(deftest a-counting-bar-on-a-column-holding-nothing
  (testing "an empty column"
    (let [pose (pj/lay-bar {:g []} :g)]
      (is (nil? (message pose)))
      (is (some #{"no data"} (:texts (pj/svg-summary pose))))))
  (testing "a column of nothing but nil"
    (let [pose (pj/lay-bar {:g [nil nil]} :g)
          out (with-out-str (pj/plan pose))]
      (is (re-find #"Removed 2 rows with a missing value in :g" out))
      (is (not (re-find #"numerical" out)))
      (is (some #{"no data"} (:texts (pj/svg-summary pose))))))
  (testing "a numerical column keeps the advice about its type"
    (is (re-find #":g is numerical. Use pj/lay-histogram"
                 (message (pj/lay-bar {:g [1 2 3]} :g))))))
