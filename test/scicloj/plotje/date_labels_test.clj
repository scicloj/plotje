(ns scicloj.plotje.date-labels-test
  "The labels of `java.util.Date` values do not depend on the JVM's
   default time zone. Each plot is drawn under several default zones,
   so the test says the same on every machine."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj])
  (:import [java.util TimeZone]))

(defn- in-zone
  "Call `f` with the JVM's default time zone set to `zone`, and put the
   zone back."
  [zone f]
  (let [before (TimeZone/getDefault)]
    (try
      (TimeZone/setDefault (TimeZone/getTimeZone ^String zone))
      (f)
      (finally (TimeZone/setDefault before)))))

(defn- markup
  "The rendered plot as text, tooltips included."
  [pose]
  (binding [*out* (java.io.StringWriter.)]
    (pr-str (pj/plot pose))))

(def zones ["UTC" "Asia/Jerusalem" "America/New_York"])

(defn- readers
  "One pose for each place a plot writes a value of the column `:day`."
  [days]
  (let [data {:day days :rank [1 2] :n [3 5] :g ["a" "b"]}]
    {:axis (pj/lay-point data :day :n)
     :color (pj/lay-point data :rank :n {:color :day :color-type :categorical})
     :shape (pj/lay-point data :rank :n {:shape :day})
     :text (pj/lay-text data :rank :n {:text :day})
     :tooltip (pj/lay-point data :rank :n {:tooltip :day})
     :axis-tooltip (-> data
                       (pj/lay-point :day :n)
                       (pj/options {:tooltip true}))
     :boxplot (pj/lay-boxplot data :g :n {:color :day :color-type :categorical})
     :facet (-> data
                (pj/lay-point :rank :n)
                (pj/facet :day))
     :facet-grid (-> data
                     (pj/lay-point :rank :n)
                     (pj/facet {:col :day :row :g}))}))

(deftest date-labels-do-not-depend-on-the-time-zone-test
  (doseq [zone zones
          [kind days] {"java.util.Date" [#inst "2024-01-01" #inst "2024-02-01"]
                       "java.sql.Timestamp" [(java.sql.Timestamp. 1704067200000)
                                             (java.sql.Timestamp. 1706745600000)]}
          [reader pose] (readers days)]
    (testing (str kind ", " (name reader) ", in " zone)
      (let [out (in-zone zone #(markup pose))]
        (is (str/includes? out "2024-01-01T00:00:00Z"))
        (is (str/includes? out "2024-02-01T00:00:00Z"))
        (is (not (re-find #"2023|[A-Z][a-z]{2} [A-Z][a-z]{2} \d\d " out)))))))

(deftest a-sql-date-is-labelled-as-its-calendar-day-test
  ;; `.toInstant` of a `java.sql.Date` throws, and its `str` is the day
  ;; it names, so the dates are made in the zone they are drawn in.
  (doseq [zone zones]
    (testing zone
      (let [out (in-zone zone
                         #(markup (pj/lay-point {:day [(java.sql.Date/valueOf "2024-01-01")
                                                       (java.sql.Date/valueOf "2024-02-01")]
                                                 :n [3 5]}
                                                :day :n)))]
        (is (str/includes? out "2024-01-01"))
        (is (str/includes? out "2024-02-01"))))))
