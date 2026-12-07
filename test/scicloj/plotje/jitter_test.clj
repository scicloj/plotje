(ns scicloj.plotje.jitter-test
  "`:jitter` in each of its forms -- `true`, a reach in drawing units,
   and a map from `:x` and `:y` to `true` or a reach in data units --
   on points and on the text marks that follow them."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest testing is]]
            [scicloj.plotje.api :as pj]))

(defn- places
  "The drawn `[px py]` of every point of `pose`, from its SVG."
  [pose]
  (mapv (fn [[_ a b]] [(parse-double a) (parse-double b)])
        (re-seq #"translate\(([-0-9.]+),([-0-9.]+)\)\", :data-row-idx"
                (pr-str (pj/plot pose)))))

(defn- spread
  "How many distinct drawn x and y places the points of `pose` take."
  [pose]
  (let [p (places pose)]
    [(count (distinct (map first p)))
     (count (distinct (map second p)))]))

(def strip {:cls (repeat 40 "a") :n (repeat 40 1)})

(defn- strip-with [jitter]
  (pj/lay-point strip :cls :n {:jitter jitter}))

(defn- y-domain [pose]
  (-> pose
      pj/plan
      :panels
      first
      :y-domain))

(deftest which-aesthetics-move-test
  (testing "true and a number move along every axis, whatever its type"
    (is (= [40 40] (spread (strip-with true))))
    (is (every? #(> % 30) (spread (strip-with 8))))
    (is (= [40 40] (spread (pj/lay-point {:a (repeat 40 1) :b (repeat 40 1)} :a :b {:jitter true})))))
  (testing "true is {:x true :y true}: 0.4 of a step, and 0.4 of the resolution"
    (is (= (pj/plot (strip-with true))
           (pj/plot (strip-with {:x true :y true}))))
    (is (= {:x {:band 0.4} :y {:data 0.4 :log? false}}
           (-> (pj/lay-point {:cls ["a" "b" "a"] :n [1 2 3]} :cls :n {:jitter true})
               pj/plan
               :panels
               first
               :layers
               first
               :style
               :jitter))))
  (testing "a map moves only the aesthetics it names"
    (is (= [1 40] (spread (strip-with {:y true}))))
    (is (= [40 1] (spread (strip-with {:x true}))))
    (is (= [40 40] (spread (strip-with {:x true :y true})))))
  (testing "the map names aesthetics, wherever a flip draws them"
    (is (= [40 1] (spread (pj/coord (strip-with {:y true}) :flip)))))
  (testing "nothing moves for false, zero, an empty map, or zero reaches"
    (let [plain (pj/plot (pj/lay-point strip :cls :n))]
      (doseq [j [false 0 {} {:x 0 :y false}]]
        (is (= plain (pj/plot (strip-with j))) (pr-str j))))))

(deftest reach-in-data-units-test
  (testing "a reach on a numerical axis widens the domain by that reach"
    (is (= [0.5 1.5] (-> (pj/lay-point strip :cls :n {:jitter {:y 0.5}})
                          pj/plan
                          :panels
                          first
                          :layers
                          first
                          :style
                          :jitter
                          :y
                          :data
                          ((fn [r] [(- 1 r) (+ 1 r)])))))
    (let [[lo hi] (y-domain (pj/lay-point {:cls ["a" "a"] :n [10 20]} :cls :n {:jitter {:y 2}}))]
      (is (<= lo 8.0))
      (is (>= hi 22.0))))
  (testing "true is 0.4 of the smallest gap between distinct values"
    (is (== 0.4 (-> (pj/lay-point {:cls ["a" "a" "a"] :n [1 2 4]} :cls :n {:jitter {:y true}})
                    pj/plan
                    :panels
                    first
                    :layers
                    first
                    :style
                    :jitter
                    :y
                    :data))))
  (testing "every moved point stays within its reach of its value"
    ;; A second layer draws 9.5 and 10.5 unmoved on the same panel, so
    ;; their drawn places bound the moved points.
    (let [pose (-> (pj/lay-point {:cls (repeat 200 "a") :n (repeat 200 10)} :cls :n {:jitter {:y 0.5}})
                   (pj/lay-point {:data {:cls ["a" "a"] :n [10.5 9.5]} :x :cls :y :n}))
          ys (map second (places pose))
          [top bottom] (take-last 2 ys)]
      (is (= 202 (count ys)))
      (is (every? #(<= (- top 0.01) % (+ bottom 0.01)) (drop-last 2 ys)))))
  (testing "on a log axis the reach is in log10 units"
    (let [[lo hi] (y-domain (-> (pj/lay-point {:x [1 2] :n [10 100]} :x :n {:jitter {:y 1}})
                                (pj/scale :y :log)))]
      (is (<= lo 1.0))
      (is (>= hi 1000.0)))))

(deftest temporal-axis-test
  (let [t (fn [d] (java.time.LocalDate/of 2020 1 d))
        data {:day [(t 1) (t 1) (t 3)] :n [1 1 2]}]
    (is (= [3 2] (spread (pj/lay-point data :day :n {:jitter {:x true}}))))
    (is (str/includes? (try (pj/plan (pj/lay-point data :day :n {:jitter {:x 1}}))
                            ""
                            (catch Exception e (ex-message e)))
                       "only true"))))

(deftest unreadable-values-test
  (doseq [bad [-1 ##NaN ##Inf {:z 1} {:y -0.2} {:y "a"} [0.2 0.4] "x"]]
    (is (thrown-with-msg? Exception #"^:jitter is true, false"
                          (pj/plan (strip-with bad)))
        (pr-str bad))))

(deftest labels-follow-points-test
  (let [d {:cls ["a" "a" "a" "b" "b"] :n [1 1 1 2 2] :nm ["p" "q" "r" "s" "t"]}
        drawn (fn [jitter]
                (let [svg (pr-str (pj/plot (-> (pj/pose d {:x :cls :y :n})
                                               (pj/lay-point {:jitter jitter})
                                               (pj/lay-text {:text :nm :jitter jitter}))))
                      points (map (fn [[_ a b]] [(parse-double a) (parse-double b)])
                                  (re-seq #"translate\(([-0-9.]+),([-0-9.]+)\)\", :data-row-idx" svg))
                      ;; A point is drawn from its top left corner, `r` up
                      ;; and to the left of its centre.
                      centres (map (fn [[x y]] [(+ x 3.0) (+ y 3.0)]) points)
                      labels (map (fn [[_ a b]] [(parse-double a) (parse-double b)])
                                  (re-seq #"translate\(([-0-9.]+),([-0-9.]+)\)\"\} \[:g \[:text \{[^}]*\} \"[pqrst]\"" svg))]
                  [centres labels]))]
    (doseq [j [true {:y 0.3} {:x true :y true}]]
      (let [[centres labels] (drawn j)]
        (is (= 5 (count centres) (count labels)) (pr-str j))
        ;; Each label is drawn a fixed distance from its point.
        (is (= 1 (count (distinct (map (fn [[cx cy] [lx ly]]
                                         [(Math/round (* 10 (- lx cx))) (Math/round (* 10 (- ly cy)))])
                                       centres labels))))
            (pr-str j))))
    (is (pj/plan (pj/lay-label d :cls :n {:text :nm :jitter {:y true}})))))
