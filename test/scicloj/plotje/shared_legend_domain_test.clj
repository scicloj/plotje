(ns scicloj.plotje.shared-legend-domain-test
  "A `:domain` on an aesthetic the cells of a composite share is checked
   once, against the categories the shared legend draws. A cell holding
   some of the categories is not a domain naming absent ones."
  (:require [clojure.test :refer [deftest testing is]]
            [clojure.string :as str]
            [scicloj.plotje.api :as pj]))

(def ^:private d1 {:x [1 2] :y [3 4] :g ["a" "b"]})
(def ^:private d2 {:x [1 2] :y [5 6] :g ["c" "c"]})

(defn- arrangement [aesthetic domain]
  (-> (pj/arrange [(pj/lay-point d1 :x :y {aesthetic :g})
                   (pj/lay-point d2 :x :y {aesthetic :g})])
      (pj/scale aesthetic {:domain domain})))

(defn- drawn
  "The warnings drawing `pose` prints, and the legend's labels in order."
  [pose]
  (let [s (atom nil)
        out (with-out-str (reset! s (pj/svg-summary pose)))]
    {:warnings (vec (remove str/blank? (str/split-lines out)))
     :labels (filterv #{"a" "b" "c"} (:texts @s))}))

(deftest a-domain-naming-every-category-test
  (doseq [aesthetic [:color :shape]]
    (testing (str aesthetic ": no warning, the legend in the domain's order")
      (is (= {:warnings [] :labels ["c" "b" "a"]}
             (drawn (arrangement aesthetic ["c" "b" "a"])))))))

(deftest a-domain-that-disagrees-warns-once-test
  (doseq [aesthetic [:color :shape]]
    (testing (str aesthetic ": each disagreement once, against the whole legend")
      (let [{:keys [warnings labels]} (drawn (arrangement aesthetic ["c" "b" "z"]))]
        (is (= 2 (count warnings)))
        (is (str/includes? (first warnings) "omits [\"a\"]"))
        (is (str/includes? (second warnings) "names [\"z\"]"))
        (is (= ["c" "b" "a"] labels))))))
