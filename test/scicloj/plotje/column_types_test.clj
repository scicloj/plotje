(ns scicloj.plotje.column-types-test
  "A column's type is read from its dtype alone, through the published
   table `pj/dtype-column-types`, and one function, `pj/column-type`,
   answers the type of an aesthetic for every reader: the type written
   beside it (`:x-type`, `:y-type`, `:color-type`), else the type of its
   column."
  (:require [clojure.test :refer [deftest testing is]]
            [clojure.string :as str]
            [tablecloth.api :as tc]
            [tablecloth.api.utils :as tcu]
            [scicloj.metamorph.ml.rdatasets :as rdatasets]
            [scicloj.plotje.api :as pj]))

(defn- message [f]
  (try (binding [*out* (java.io.StringWriter.)] (f))
       nil
       (catch clojure.lang.ExceptionInfo e (ex-message e))))

(defn- instants [& dates]
  (mapv #(.toInstant ^java.util.Date %) dates))

;; ---- The table ----

(deftest the-table-names-each-dtype-once-test
  (let [rows pj/dtype-column-types
        named (mapcat :dtypes (butlast rows))]
    (testing "no dtype is in two rows"
      (is (= (count named) (count (set named)))))
    (testing "every dtype of a Tablecloth general type that plots is in a row"
      (doseq [general [:numerical :datetime :textual :logical]]
        (is (every? (set named) (filter #(tcu/type? general %) (tcu/types))) general)))
    (testing "the last row answers every other dtype"
      (is (= {:dtypes :other :column-type :categorical :warns false}
             (select-keys (last rows) [:dtypes :column-type :warns]))))
    (testing "the rows of dtypes in no general type"
      (let [row-of (fn [dt] (first (filter #(and (sequential? (:dtypes %)) (some #{dt} (:dtypes %))) rows)))]
        (is (= [:numerical false] ((juxt :column-type :warns) (row-of :decimal))))
        (is (= [:categorical true] ((juxt :column-type :warns) (row-of :object))))
        (is (= [:categorical true] ((juxt :column-type :warns) (row-of :local-time))))
        (is (= [:categorical true] ((juxt :column-type :warns) (row-of :duration))))
        (is (= [:temporal false] ((juxt :column-type :warns) (row-of :packed-instant))))))))

;; ---- The one function ----

(deftest column-type-answers-every-reader-test
  (let [mpg (rdatasets/ggplot2-mpg)]
    (testing "the column's type, from its dtype"
      (is (= :numerical (pj/column-type mpg {:x :cyl} :x)))
      (is (= :categorical (pj/column-type mpg {:x :class} :x))))
    (testing "a written type is the type of the aesthetic it is written beside"
      (is (= :categorical (pj/column-type mpg {:x :cyl :x-type :categorical} :x)))
      (is (= :numerical (pj/column-type mpg {:x :cyl :y-type :categorical} :x))))
    (testing "a value is not a column, and has no column type"
      (is (nil? (pj/column-type mpg {:color {:value "red"}} :color))))
    (testing "plain data is read as a dataset"
      (is (= :numerical (pj/column-type {:a [1 2 3]} {:x :a} :x))))
    (testing "a series has the type its columns share"
      (is (= :numerical (pj/column-type mpg {:y [:hwy :cty]} :y))))
    (testing "a series of columns of different types is an error"
      (is (re-find #"The series \[:hwy :class\] on :y reads columns of different Plotje column types: :hwy is numerical, :class is categorical"
                   (message #(pj/column-type mpg {:y [:hwy :class]} :y)))))))

(deftest no-value-is-read-test
  (testing "text that looks like numbers is categorical"
    (is (= :categorical (pj/column-type {:a ["1" "2" "3"]} {:x :a} :x))))
  (testing "a dtype is the same in every subset, one of no rows included"
    (let [ds (tc/dataset {:a [1.5 2.5] :b ["p" "q"]})]
      (is (= :numerical (pj/column-type (tc/select-rows ds []) {:x :a} :x)))
      (is (= :categorical (pj/column-type (tc/select-rows ds []) {:x :b} :x))))))

;; ---- Cases the one function changes (A, C, E) ----

(deftest a-written-type-chooses-the-layer-type-test
  ;; Case A: the choice of layer type reads the written type.
  (let [mpg (rdatasets/ggplot2-mpg)
        mark (fn [pose] (-> pose pj/plan :panels first :layers first :mark))]
    (testing "one column written categorical counts its categories"
      (is (= :rect (mark (pj/pose mpg {:x :cyl :x-type :categorical})))))
    (testing "against a number, it draws boxplots, as a text column does"
      (is (= :boxplot (mark (pj/pose mpg {:x :cyl :y :hwy :x-type :categorical}))))
      (is (= :boxplot (mark (pj/pose mpg {:x :class :y :hwy})))))))

(deftest a-shared-axis-orders-numbers-written-categorical-by-rows-test
  ;; Case C: an arrangement split by `:where` draws what the facet draws.
  (let [visits (tc/dataset {:year [2020 2021 2019 2019 2021]
                            :site ["s" "n" "n" "s" "s"]
                            :n [5 3 1 2 4]})
        ;; The domain of a categorical axis holds the category labels.
        rows-order ["2020" "2021" "2019"]]
    (is (= [rows-order rows-order]
           (mapv :x-domain
                 (-> visits
                     (pj/pose {:x :year :y :n :x-type :categorical})
                     (pj/facet :site)
                     pj/lay-point
                     pj/plan
                     :panels))))
    (is (= [rows-order rows-order]
           (mapv (comp :x-domain first :panels :plan)
                 (-> visits
                     (pj/pose {:x :year :y :n :x-type :categorical})
                     (pj/arrange [{:where {:site "n"}} {:where {:site "s"}}])
                     pj/lay-point
                     pj/plan
                     :sub-plots))))))

(deftest a-colour-written-categorical-reads-dates-as-categories-test
  ;; Case E: the temporal-colour check reads the colour's type.
  (let [d {:x [1 2] :y [1 2] :day [(java.time.LocalDate/of 2020 1 1) (java.time.LocalDate/of 2021 1 1)]}]
    (is (= 2 (:points (pj/svg-summary (pj/lay-point d :x :y {:color :day :color-type :categorical})))))
    (is (re-find #"does not read dates yet"
                 (message #(pj/plan (pj/lay-point d :x :y {:color :day})))))))

;; ---- The rows Plotje adds ----

(deftest decimal-is-numerical-test
  (let [ds (tc/dataset {:a [1.5M 2.5M 4.0M] :b [1 2 3]})]
    (is (= :decimal (-> ds :a meta :datatype)))
    (is (= :numerical (pj/column-type ds {:x :a} :x)))
    (is (false? (-> ds (pj/lay-point :a :b) pj/plan :panels first :x-ticks :categorical?)))))

(deftest an-object-column-is-categories-with-a-warning-test
  (let [dates {:d [#inst "2024-01-01" #inst "2024-02-01" #inst "2024-03-01"] :v [1 2 3]}]
    (testing "an #inst column is drawn as categories"
      (is (true? (-> dates (pj/lay-point :d :v) pj/plan :panels first :x-ticks :categorical?))))
    (testing "the warning names the conversion to Instant, once per drawing"
      (let [out (with-out-str (pj/svg-summary (pj/lay-point dates :d :v)))]
        (is (= 1 (count (re-seq #"Warning: :x names the column :d, whose tech.ml.dataset column dtype is :object" out))))
        (is (str/includes? out "(tc/map-columns ds :d [:d] #(.toInstant %))"))))
    (testing "the conversion draws a temporal axis"
      (is (false? (-> {:d (apply instants (:d dates)) :v [1 2 3]}
                      (pj/lay-point :d :v)
                      pj/plan
                      :panels
                      first
                      :x-ticks
                      :categorical?))))
    (testing "under :strict it is an error"
      (is (re-find #"whose tech.ml.dataset column dtype is :object"
                   (message #(pj/with-config {:strict true}
                               (pj/plan (pj/lay-point dates :d :v)))))))
    (testing "a column read only for its tooltip warns nothing"
      ;; A type is read where it decides how a column draws, and a
      ;; tooltip draws each value as text.
      (let [ds {:x [1 2] :y [1 2] :when [#inst "2024-01-01" #inst "2024-02-01"]}]
        (is (= :object (-> (tc/dataset ds) :when meta :datatype)))
        (is (= "" (with-out-str (pj/plot (pj/lay-point ds :x :y {:tooltip :when})))))))
    (testing "ratios are an :object column, and convert to numbers"
      (let [ds {:r [1/2 1/3 1/4] :v [1 2 3]}]
        (is (re-find #"convert-types ds \{:r :float64\}"
                     (with-out-str (pj/plan (pj/lay-point ds :r :v)))))
        (is (= :numerical (pj/column-type (tc/convert-types (tc/dataset ds) {:r :float64}) {:x :r} :x)))))))

;; ---- A series ----

(deftest a-series-has-the-type-its-columns-share-test
  (testing "dates of two dtypes pivot to :object and stay temporal"
    (let [ds {:i [1 2]
              :a [(java.time.LocalDate/of 2024 1 1) (java.time.LocalDate/of 2024 3 1)]
              :b (instants #inst "2024-02-01" #inst "2024-04-01")}
          pose (pj/lay-point ds [:a :b] :i)]
      (is (= :temporal (pj/column-type ds {:x [:a :b]} :x)))
      (is (= "" (with-out-str (pj/plan pose))))
      (is (false? (-> pose pj/plan :panels first :x-ticks :categorical?)))
      (is (= 4 (:points (pj/svg-summary pose))))))
  (testing "a series faceted by its key draws each column on an axis of its own"
    (is (= [["a" "b"] [0.85 4.15]]
           (mapv (comp :y-domain first :panels :plan)
                 (-> {:t [1 2 3 4] :species ["a" "b" "a" "b"] :len [1.0 2.0 3.0 4.0]}
                     (pj/lay-point :t [:species :len])
                     (pj/facet :series)
                     pj/plan
                     :sub-plots))))))
