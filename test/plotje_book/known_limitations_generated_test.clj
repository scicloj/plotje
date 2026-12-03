(ns
 plotje-book.known-limitations-generated-test
 (:require
  [scicloj.plotje.api :as pj]
  [scicloj.kindly.v4.kind :as kind]
  [clojure.test :refer [deftest is]]))


(def v3_l126 (select-keys (pj/config) [:width :height :domain-padding]))


(deftest
 t4_l128
 (is
  ((fn
    [m]
    (and
     (= {:width 600, :height 400, :domain-padding 0.05} m)
     (let
      [visits
       {:day ["mon" "tue" "mon" "tue"],
        :count [2 3 1 4],
        :lo [1 2 0 3],
        :hi [3 4 2 5],
        :site ["p" "p" "q" "q"]}
       dodges?
       (fn
        [lay-fn extra]
        (let
         [draw
          (fn
           [position]
           (str
            (pj/plot
             (lay-fn
              visits
              :day
              :count
              (merge {:color :site, :position position} extra)))))]
         (not= (draw :identity) (draw :dodge))))]
      (and
       (not-any?
        (fn* [p1__140254#] (dodges? p1__140254# {}))
        [pj/lay-line
         pj/lay-step
         pj/lay-area
         pj/lay-tile
         pj/lay-summary
         pj/lay-ridgeline])
       (let
        [measured
         {:n [1 2 3 4 5 6 7 8],
          :v [2 3 1 4 3 5 2 6],
          :site ["p" "p" "q" "q" "p" "p" "q" "q"]}
         same?
         (fn
          [lay & columns]
          (apply
           =
           (for
            [position [:identity :dodge]]
            (pj/plot
             (apply
              lay
              measured
              (concat
               columns
               [{:group :site, :position position}]))))))]
        (and
         (same? pj/lay-rug :n)
         (same? pj/lay-histogram :n)
         (same? pj/lay-density :n)
         (same? pj/lay-smooth :n :v)
         (same? pj/lay-density-2d :n :v)
         (same? pj/lay-contour :n :v)))
       (not (dodges? pj/lay-text {:text :site}))
       (not (dodges? pj/lay-label {:text :site}))
       (dodges? pj/lay-point {})
       (dodges? pj/lay-errorbar {:y-min :lo, :y-max :hi})))
     (=
      3
      (:lines
       (pj/svg-summary
        (pj/lay-segment
         {:price [1.0 1.6 1.2],
          :sales [10 14 12],
          :next-price [1.6 1.2 0.9],
          :next-sales [14 12 8]}
         :price
         :sales
         {:x-end :next-price, :y-end :next-sales}))))))
   v3_l126)))
