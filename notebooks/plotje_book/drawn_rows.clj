;; # Drawn Rows
;;
;; A scatter of a hundred rows usually has a hundred marks, and when it
;; does not, the reason is worth knowing. Rows leave a plot in two quite
;; different ways, and telling them apart is the whole of this chapter:
;;
;; - **Dropped.** The row cannot be placed at all, so it takes no part
;;   in the plot. It does not reach the axis range either, which means
;;   dropping a row can move the axes.
;; - **Clipped.** The row is placed, counted and drawn, and then falls
;;   outside the view. It still counts toward the axis range.
;;
;; Everything below is one or the other. Dropping is reported on the
;; console as it happens.

(ns plotje-book.drawn-rows
  (:require
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]))

;; Four rows, all of them drawable, as the baseline:

(-> {:height [1 2 3 4] :weight [1 2 3 4]}
    (pj/lay-point :height :weight))

(kind/test-last [(fn [v] (= 4 (:points (pj/svg-summary v))))])

;; ## Dropped: an axis value that is not a number

;; A mark needs a number on each axis to be placed. A row whose
;; `:height` or `:weight` is `nil` or `NaN` has none, so it is dropped
;; and three marks are drawn from four rows:

(-> {:height [1 2 nil 4] :weight [1 2 3 4]}
    (pj/lay-point :height :weight))

(kind/test-last [(fn [v] (= 3 (:points (pj/svg-summary v))))])

;; Plotje prints
;; `Warning: Removed 1 row with non-finite values: 1 missing (nil/NaN)`
;; when it does this. `NaN` is counted with `nil` in that message, since
;; both mean "no value here".

;; ## Dropped: an axis value that is infinite

;; An infinity is a number but not a place, so it goes the same way,
;; under its own count in the warning -- `1 non-finite (Inf/-Inf)`:

(-> {:height [1 2 ##Inf 4] :weight [1 2 3 4]}
    (pj/lay-point :height :weight))

(kind/test-last [(fn [v] (= 3 (:points (pj/svg-summary v))))])

;; ## Dropped: a value a log scale has no room for

;; A log scale has no place for zero or for a negative number. Asking
;; for one drops those rows, and the warning names the column:
;; `Warning: Removed 1 row containing non-positive values (log scale
;; on :weight).`

(-> {:height [1 2 3 4] :weight [1 0 10 100]}
    (pj/lay-point :height :weight)
    (pj/scale :y :log))

(kind/test-last [(fn [v] (and (= 3 (:points (pj/svg-summary v)))
                              (re-find #"Removed 1 row containing non-positive values \(log scale on :weight\)"
                                       (with-out-str (pj/plan v)))))])

;; ## Dropped: a category with no value on an axis

;; A `nil` among the values of a **categorical** column on `:x` or `:y`
;; leaves its row with no place on the axis, so the row is dropped like
;; any other unplaceable one:
;; `Warning: Removed 1 row with a missing category in :species`. Four
;; rows give two bars, counting three of them:

(-> {:species ["a" nil "b" "a"]}
    (pj/lay-bar :species))

(kind/test-last
 [(fn [v] (and (= 2 (:polygons (pj/svg-summary v)))
               (= 3 (->> v
                         pj/plan
                         :panels
                         first
                         :layers
                         first
                         :groups
                         first
                         :counts
                         (map :count)
                         (reduce +)))
               (re-find #"Removed 1 row with a missing category in :species"
                        (with-out-str (pj/plan v)))))])

;; The message names the column rather than the aesthetic it was mapped
;; to, because the column is the thing to go and look at. Filling or
;; filtering it before plotting makes the choice yours --
;; `(tc/replace-missing ds :species :value "unknown")` keeps those rows
;; and names them.

;; Mapped to `:color` instead, the same column keeps the row. The rows
;; with no value form a category of their own, drawn in grey and listed
;; last in the legend as NA, as ggplot2 draws them. Four rows, four
;; marks:

(-> {:height [1 2 3 4] :weight [1 2 3 4] :species ["a" nil "b" "a"]}
    (pj/lay-point :height :weight {:color :species}))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 4 (:points s))
                 (contains? (:colors s) "rgb(127,127,127)")
                 (= ["a" "b" "NA"]
                    (->> v
                         pj/plan
                         :legend
                         :entries
                         (mapv :label)))
                 (not (re-find #"Removed" (with-out-str (pj/plan v)))))))])

;; Every layer type draws that grey category. Counted bars, stacked,
;; draw the rows with no site as a grey segment of each stack:

(-> {:day ["mon" "mon" "tue" "tue" "tue" "mon"]
     :site ["a" nil "b" nil "a" "a"]}
    (pj/lay-bar :day {:color :site :position :stack}))

(kind/test-last
 [(fn [v] (and (contains? (:colors (pj/svg-summary v)) "rgb(127,127,127)")
               (= ["a" "b" "NA"]
                  (->> v
                       pj/plan
                       :legend
                       :entries
                       (mapv :label)))))])

;; ## Dropped: a measure with no value to read as a series

;; Several columns written where one goes are read as several series:
;; the columns are pivoted into a key column naming the measure and a
;; value column holding the number. A cell left empty in the wide table
;; has no value to pivot, so its observation is dropped like any other
;; unplaceable one:
;; `Warning: Removed 1 row with a missing value among the columns read
;; as series (:height, :weight)`. Three rows and two measures are six
;; observations, and five are drawn:

(-> {:step [1 2 3] :height [1 nil 3] :weight [4 5 6]}
    (pj/lay-point :step [:height :weight]))

(kind/test-last [(fn [v] (= 5 (:points (pj/svg-summary v))))])

;; The pivot is `tc/pivot->longer` with Tablecloth's own defaults, so
;; the dataset the pose carries is what Tablecloth gives for the same
;; columns. The message is Plotje naming the observations that are not
;; on the plot, which the long spelling of the same data reports at a
;; later stage and in its own words.

;; ## Clipped: a value outside a domain you set

;; Narrowing an axis with `pj/scale` does not remove anything. The
;; domain is a view window: every row is still placed, still counted,
;; and still contributes to what the layer computes -- the ones outside
;; the window are not shown, because each panel clips to its own
;; drawing area.
;;
;; Here the fourth row sits at 40 on an axis stopping at 5. The plot
;; shows three marks and the drawing contains four:

(-> {:height [1 2 3 4] :weight [1 2 3 40]}
    (pj/lay-point :height :weight)
    (pj/scale :y {:domain [0 5]}))

(kind/test-last
 [(fn [v] (let [s (pj/svg-summary v)]
            (and (= 4 (:points s))
                 (= 1 (:clips s)))))])

;; This is deliberate, and matches ggplot2's `coord_cartesian`: a
;; regression line over these four rows is fitted to all four, and the
;; window then decides how much of it you see. Removing rows from the
;; computation is a job for the data, with `tc/select-rows`, before the
;; pose is built.

;; ## See Also
;;
;; - [Datasets](./plotje_book.datasets.html) -- preparing the data
;;   before it reaches a pose
;; - [Arranging Poses](./plotje_book.composition.html#panels-clip-their-own-content) --
;;   what clipping does across several panels
;; - [Troubleshooting](./plotje_book.troubleshooting.html) -- symptoms
;;   first, when a plot is not what you expected
