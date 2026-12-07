;; # Placing Marks
;;
;; This chapter is about where a mark is drawn, and about the units the
;; numbers that place it are measured in.
;;
;; A scale turns each data value into a place on the page, and for most
;; plots that is all the placement anyone needs to think about. These
;; situations call for more control:
;;
;; - a label that would otherwise be drawn on top of the point it names
;; - a note that belongs at an `:x` and `:y` that no row of the data holds
;; - code that needs to know where a value was drawn, so that it can draw
;;   something else beside it
;; - many rows holding the same values, whose marks are drawn at one place
;;
;; Most of what follows works on any layer type. The exceptions are
;; marked where they appear: `:dx` and `:dy` are accepted by seven layer
;; types, and two things here are text-only, the anchor options
;; `:align-x` and `:align-y`, and the `:fit-text-domain` setting that
;; makes room for a label at the end of an axis. `:jitter` is accepted by
;; points and by the two text layer types. Text runs into placement
;; problems first, because a label is drawn at the coordinates of another
;; mark and takes up room of its own.

(ns plotje-book.placing-marks
  (:require
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Tablecloth -- dataset manipulation
   [tablecloth.api :as tc]
   ;; dtype-next -- element-wise column arithmetic
   [tech.v3.datatype.functional :as dfn]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]
   ;; Rdatasets -- standard datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]))

;; ## Data space and drawing space
;;
;; The number 12 does not say where a mark goes until you know what it
;; measures. Plotje measures where marks sit in two spaces.
;;
;; **Data space** holds values in their original units -- a sepal length
;; of 6.5, a year of 2007, the category `"setosa"`. **Drawing space**
;; holds distances on the page, measured in **drawing units** from the
;; top left, where one drawing unit is one unit of the plot's `:width`
;; and `:height`. The scales map the first onto the second.
;;
;; Three rectangles are named in drawing space, and the
;; [Glossary](./plotje_book.glossary.html#canvas) defines all three. The
;; **canvas** is the whole image. A **panel box** is one panel, including
;; its axis margin. The **drawing area** is the shaded background inside
;; that margin, where the marks are drawn.
;;
;; Every option in this chapter takes its numbers in one of the two
;; spaces, and each section says which.

;; ## Anchoring a text mark
;;
;; `pj/lay-text` and `pj/lay-label` place a label at a data point. By
;; default the label starts at the point and reads to the right,
;; centered on the point vertically. Two options move the label relative
;; to the point by choosing which part of the text the point pins:
;;
;; - `:align-x` -- `:left`, `:center`, or `:right` (default `:left`)
;; - `:align-y` -- `:top`, `:center`, or `:bottom` (default `:center`)
;;
;; ggplot2 makes the same choice with `hjust` and `vjust`, which take
;; numbers between 0 and 1. Here it is made with named values.
;;
;; The value names the part of the text placed at the point. `:align-x
;; :right` pins the right edge, so the label extends leftward; `:align-x
;; :center` straddles the point. `:align-y` reads in data orientation:
;; `:top` pins the top edge, so the text reads downward from the point,
;; and `:bottom` pins the bottom edge, so the text floats above it.
;;
;; The plot below draws three points at the same hour and labels each one
;; with a different `:align-x`. The first label starts at its point and
;; runs to the right, the second is centered on its point, and the third
;; ends at its point:

(-> {:hour [2 2 2] :level [3 2 1]}
    (pj/lay-point :hour :level {:size 6 :color "#888888"})
    (pj/lay-text :hour :level {:text :tag :align-x :left
                               :data {:hour [2] :level [3]
                                      :tag ["align-x :left"]}})
    (pj/lay-text :hour :level {:text :tag :align-x :center
                               :data {:hour [2] :level [2]
                                      :tag ["align-x :center"]}})
    (pj/lay-text :hour :level {:text :tag :align-x :right
                               :data {:hour [2] :level [1]
                                      :tag ["align-x :right"]}}))

(kind/test-last
 [(fn [fr]
    (= [:left :center :right]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (filter #(= :text (:mark %)))
            (mapv #(-> %
                       :style
                       :align-x)))))])

;; A practical use of `:align-y`: float a value label above each bar by
;; pinning the label's bottom edge to the bar top, centered over the
;; bar.

(-> {:species ["setosa" "versicolor" "virginica"]
     :pct     [33.3 33.3 33.3]}
    (pj/lay-bar :species :pct {:color "#a6cee3"})
    (pj/lay-text :species :pct {:text :pct :align-x :center :align-y :bottom}))

;; `pj/lay-text` and `pj/lay-label` accept both options and every one of
;; their values. A value that is not one of the three is rejected when the
;; plan is built, rather than being ignored.

(kind/test-last
 [(fn [fr]
    (let [style-of (->> fr
                        pj/plan
                        :panels
                        first
                        :layers
                        (filter #(= :text (:mark %)))
                        first
                        :style)
          text-style
          (fn [layer-fn opts]
            (->> (-> {:x [1] :y [1] :t ["a"]}
                     (layer-fn :x :y (merge {:text :t} opts)))
                 pj/plan
                 :panels
                 first
                 :layers
                 (filter #(= :text (:mark %)))
                 first
                 :style
                 (#(select-keys % [:align-x :align-y]))))]
      (and
       (= :center (:align-x style-of))
       (= :bottom (:align-y style-of))
       (= {:align-x :left :align-y :center} (text-style pj/lay-text {}))
       (= :left   (:align-x (text-style pj/lay-text {:align-x :left})))
       (= :center (:align-x (text-style pj/lay-text {:align-x :center})))
       (= :right  (:align-x (text-style pj/lay-text {:align-x :right})))
       (= :top    (:align-y (text-style pj/lay-text {:align-y :top})))
       (= :center (:align-y (text-style pj/lay-text {:align-y :center})))
       (= :bottom (:align-y (text-style pj/lay-text {:align-y :bottom})))
       (= {:align-x :right :align-y :top}
          (text-style pj/lay-label {:align-x :right :align-y :top}))
       (try (text-style pj/lay-text {:align-x :middle}) false
            (catch Exception _ true)))))])

;; `:align-x` and `:align-y` are the only layer settings in this chapter
;; that apply to text alone. Passing one to `pj/lay-point` prints a
;; warning that names the layer types accepting it, and the option is
;; dropped. (`:fit-text-domain`, further down, is also about text, but it
;; is a plot option rather than a layer setting.)

;; ## Shifting a mark by a distance on the page
;;
;; Anchoring places one edge of the label exactly on the point, so a
;; point drawn with a radius still overlaps it. Two layer settings move a
;; mark off the coordinates it was given.
;;
;; `:dx` and `:dy` shift a mark in the axis's own units. The amount is
;; added to the data value before the scales run, so on an axis of
;; weights in thousands of pounds, `{:dx 0.08}` moves the mark along by
;; 0.08 of a thousand pounds. The layer types that accept `:dx` and `:dy`
;; are point, line, segment, smooth, errorbar, text and label.
;;
;; `:offset-x` and `:offset-y` shift a mark by a distance on the page,
;; measured in drawing units after the scales have run, so
;; `{:offset-x 10}` moves the mark ten drawing units to the right on
;; any axis.
;;
;; Clearing a label of its own marker is a job for `:offset-x`. The gap
;; has to be about as wide as the marker is drawn, which is a length on
;; the page rather than a quantity the data holds. The examples below
;; put `:dx` to that job first, on two axes, and then `:offset-x`.
;;
;; They use six cars from `mtcars`, with their weights in thousands of
;; pounds and their displacements in cubic inches:

(def cars
  (-> (rdatasets/datasets-mtcars)
      (tc/select-rows (range 0 30 5))
      (tc/select-columns [:rownames :wt :mpg :disp])))

cars

(kind/test-last
 [(fn [ds] (and (= 6 (tc/row-count ds))
                (= [1.935 5.424] [(apply min (ds :wt)) (apply max (ds :wt))])
                (= [79.0 460.0] [(apply min (ds :disp)) (apply max (ds :disp))])
                ;; The layer types named above as taking :dx and :dy.
                (= #{:point :line :segment :smooth :errorbar :text :label}
                   (set (for [[layer-type {:keys [accepts]}] (pj/registered-layer-types)
                              :when (every? (set accepts) [:dx :dy])]
                          layer-type)))))])

;; Here each car is labelled with its name, and the labels are shifted
;; along the weight axis by `:dx`. A `:dx` of 0.08 happens to be about
;; the width of a marker on this axis, so it clears them:

(-> cars
    (pj/lay-point :wt :mpg {:size 5})
    (pj/lay-text {:text :rownames :dx 0.08}))

(kind/test-last
 [(fn [fr]
    (let [panel (-> fr
                    pj/frames
                    :panels
                    first)
          at    #(first (pj/to-drawing panel % 20.0))]
      ;; Wider bounds than the bare scatter would give: this pose carries
      ;; the labels, so its axis was widened to make room for them.
      (< 8.0 (- (at 2.08) (at 2.0)) 11.0)))])

;; The same number does not work on a different axis. Displacement spans
;; 79 to 460 where weight spans about 1.9 to 5.4, so a `:dx` of 0.08
;; moves the text by about a tenth of a drawing unit. The labels are back
;; on top of their markers:

(-> cars
    (pj/lay-point :disp :mpg {:size 5})
    (pj/lay-text {:text :rownames :dx 0.08}))

(kind/test-last
 [(fn [fr]
    (let [panel (-> fr
                    pj/frames
                    :panels
                    first)
          at    #(first (pj/to-drawing panel % 20.0))]
      (and (= [79.0 460.0]
              [(reduce min (cars :disp)) (reduce max (cars :disp))])
           (= [1.935 5.424]
              [(reduce min (cars :wt)) (reduce max (cars :wt))])
           (< (- (at 79.08) (at 79.0)) 0.2))))])

;; `:offset-x` and `:offset-y` shift a layer by a number of drawing units
;; after the scales have run. Because the number is a distance on the
;; page, the same one works on any axis. Here `:offset-x 10` clears the
;; markers on the displacement axis that a `:dx` could not clear:

(-> cars
    (pj/lay-point :disp :mpg {:size 5})
    (pj/lay-text {:text :rownames :offset-x 10}))

(kind/test-last
 [(fn [fr]
    (= [nil 10]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (mapv :offset-x))))])

;; Every layer type accepts these two options. `:offset-y -6` lifts each
;; value label six drawing units above its bar -- negative, because a
;; positive `:offset-y` moves down the page, as drawing coordinates do.
;; The categories are on x here, and an offset works on that axis as it
;; does on a numeric one:

(-> {:team ["red" "green" "blue"] :score [3 5 4]}
    (pj/lay-bar :team :score)
    (pj/lay-text {:text :score :align-x :center :offset-y -6}))

(kind/test-last
 [(fn [fr]
    (= [nil -6]
       (->> fr
            pj/plan
            :panels
            first
            :layers
            (mapv :offset-y))))])

;; A `:dx` along a categorical axis is a fraction of a band. The
;; categories carry no numbers of their own, so the amount is counted in
;; bands from wherever the mark sits: `0.5` is half a band along, which
;; is halfway to the next category. The note below is shifted that far
;; from the bar it names, so it is centered on the edge between that bar
;; and the next rather than over the bar itself. A label is wider than
;; the gap between two bars, so it reaches across both; the bars take a
;; light fill to keep it readable where it crosses one. The other way
;; round is to give the text its own background, which
;; [Customization](./plotje_book.customization.html#text-on-a-background-box)
;; covers and `pj/lay-label` does by default:

(-> {:team ["red" "green" "blue"] :score [3 5 4]}
    (pj/lay-bar :team :score {:color "#a6cee3"})
    (pj/lay-text {:x {:value "red"} :y 3 :align-x :center
                  :dx 0.5 :offset-y -10 :text "half a band"}))

(kind/test-last
 [(fn [fr]
    (and (= [nil 0.5]
            (->> fr
                 pj/plan
                 :panels
                 first
                 :layers
                 (mapv :dx)))
         ;; Half a band along from a category is the place halfway to the
         ;; next one, so a `:dx` draws what writing that place draws. The
         ;; picture above shifts every row from its own bar, which no one
         ;; written place matches, so the two spellings are held together
         ;; here on a single label.
         (= (pj/plot (-> {:team ["red" "green" "blue"] :score [3 5 4]}
                         (pj/lay-bar :team :score)
                         (pj/lay-text {:x {:value "red"} :dx 0.5
                                       :y 4.5 :text "note"})))
            (pj/plot (-> {:team ["red" "green" "blue"] :score [3 5 4]}
                         (pj/lay-bar :team :score)
                         (pj/lay-text {:x 1.5 :y 4.5 :text "note"}))))
         ;; And from the second category, so it is the step that is half
         ;; a band rather than the first band being special.
         (= (pj/plot (-> {:team ["red" "green" "blue"] :score [3 5 4]}
                         (pj/lay-bar :team :score)
                         (pj/lay-text {:x {:value "green"} :dx 0.5
                                       :y 4.5 :text "note"})))
            (pj/plot (-> {:team ["red" "green" "blue"] :score [3 5 4]}
                         (pj/lay-bar :team :score)
                         (pj/lay-text {:x 2.5 :y 4.5 :text "note"}))))))])

;; A `:dx` does not change the axis domain, so a `:dx` large enough to
;; carry a mark past the end of the axis leaves the mark clipped there.
;; ggplot2's `nudge_x` widens the range instead, and the
;; [Glossary](./plotje_book.glossary.html#shift) entry for Shift
;; describes that difference. A number written in the `:x` slot itself
;; is read the other way: on a numerical axis the axis widens to reach
;; it. The next section shows both readings.
;;
;; An offset does not keep labels from overlapping each other. It moves a
;; whole layer by one amount, so two labels at nearby values stay as
;; close together as they were. Moving them apart individually is not
;; something Plotje does yet -- see
;; [Known Limitations](./plotje_book.known_limitations.html#layout-and-visuals).

;; ## Jitter: moving marks apart by a random amount
;;
;; When many rows hold the same values, their marks are drawn at one
;; place, and a reader sees one mark where there are many. **Jitter**
;; moves each mark by a small random amount, so that marks sharing a
;; place are drawn apart. A shift moves a whole layer by one amount;
;; jitter moves each mark by its own amount. The cost is that a moved
;; mark no longer sits exactly on its value, so the amount is kept small
;; and stated: the **reach** is the most a mark moves to either side of
;; its value, and each mark moves by a random amount up to that reach.
;;
;; `:jitter` is accepted by `pj/lay-point`, `pj/lay-text` and
;; `pj/lay-label`. Its value takes one of three forms, and the form
;; decides which axes move and which of the two spaces the reach is
;; measured in -- data space or drawing space, as defined in
;; [Data space and drawing space](#data-space-and-drawing-space) above
;; and in the Glossary under [Data Space](./plotje_book.glossary.html#data-space) and
;; [Drawing Space](./plotje_book.glossary.html#drawing-space):
;;
;; | `:jitter` | Moves along | Reach | Measured in |
;; |:--|:--|:--|:--|
;; | `true` | every axis | 0.4 of the axis's resolution | data units |
;; | a number | both axes | that many drawing units | drawing units |
;; | a map from `:x` and `:y` | only the aesthetics the map names | `true` as above, or a number, as `:dx` is | data units |
;;
;; A number alone and a number inside a map are measured in different
;; spaces. `{:jitter 0.4}` moves a mark by up to 0.4 drawing units on
;; the page, whatever the axes measure. `{:jitter {:x 0.4 :y 0.4}}` moves
;; a mark by up to 0.4 data units along each axis -- 0.4 miles per gallon
;; on an axis of miles per gallon, 0.4 of a step on a categorical axis.
;; The section on a map below draws both on the same cars.
;;
;; The **resolution** of an axis is the smallest gap between two
;; distinct values of its column, and one step -- the distance from one
;; category to the next -- on a categorical axis. `false`, a reach of 0
;; and an empty map `{}` move no mark.

;; ### `true`: every axis, by its resolution
;;
;; `:jitter true` moves each mark along every axis by up to 0.4 of that
;; axis's resolution, the reach ggplot2's `geom_jitter` uses. A mark
;; moved by less than half the gap to the next value stays nearer its own
;; value than any other, so a moved mark is never read as another value.
;; Highway miles per gallon are whole numbers, so within one class of car
;; many points share a value; `true` spreads them across the class's band
;; and up and down by up to 0.4 miles per gallon:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-point :class :hwy {:jitter true :alpha 0.5}))

(kind/test-last
 [(fn [v]
    (let [reach (-> v
                    pj/plan
                    :panels
                    first
                    :layers
                    first
                    :style
                    :jitter)]
      (and (= 234 (:points (pj/svg-summary v)))
           ;; The smallest gap between two highway figures is 1.
           (== 0.4 (-> reach
                       :y
                       :data))
           (= {:band 0.4} (:x reach))
           (= (pj/plot v)
              (pj/plot (pj/lay-point (rdatasets/ggplot2-mpg) :class :hwy
                                     {:jitter {:x true :y true} :alpha 0.5}))))))])

;; The reach follows the data. Sepal widths are given to a tenth of a
;; centimetre, so in the strip plot below `true` moves each point up or
;; down by up to 0.04 cm while spreading the points across each species'
;; band. The rows of widths a tenth apart blur into one band, and no
;; point is drawn nearer another width than its own:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :species :sepal-width {:jitter true}))

(kind/test-last
 [(fn [v]
    (let [data {:category (repeat 50 "a") :value (repeat 50 1)}
          ;; Whether every point is drawn at one x, and at one y.
          one-place? (fn [pose]
                       (let [drawn (re-seq #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
                                           (pr-str (pj/plot pose)))]
                         [(= 1 (count (distinct (map second drawn))))
                          (= 1 (count (distinct (map last drawn))))]))
          upright (fn [jitter] (pj/lay-point data :category :value {:jitter jitter}))]
      (and (= 150 (:points (pj/svg-summary v)))
           (< (Math/abs (- 0.04 (-> v
                                    pj/plan
                                    :panels
                                    first
                                    :layers
                                    first
                                    :style
                                    :jitter
                                    :y
                                    :data)))
              1e-9)
           ;; Along every axis, whatever its type.
           (= [false false] (one-place? (upright true)))
           (= [false false] (one-place? (pj/lay-point data :value :category {:jitter true})))
           ;; Zero and an empty map are no jitter.
           (= (pj/plot (upright 0)) (pj/plot (upright false)))
           (= (pj/plot (upright {})) (pj/plot (upright false))))))])

;; ### A number: drawing units on both axes
;;
;; A number is a distance on the page, measured in
;; [drawing units](./plotje_book.glossary.html#drawing-space) as `:offset-x` is, so it moves a mark along both axes by the same
;; distance whatever the axes measure. City miles per gallon and highway
;; miles per gallon are both whole numbers in the mpg data, so many cars
;; share a place, and a small jitter draws them apart:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-point :cty :hwy {:jitter 3 :alpha 0.5}))

(kind/test-last
 [(fn [v]
    (let [cars (fn [jitter]
                 (pj/plot (pj/lay-point (rdatasets/ggplot2-mpg) :cty :hwy {:jitter jitter})))]
      (and (= 234 (:points (pj/svg-summary v)))
           (every? #(== % (Math/rint %)) ((rdatasets/ggplot2-mpg) :cty))
           (every? #(== % (Math/rint %)) ((rdatasets/ggplot2-mpg) :hwy))
           (not= (cars true) (cars 3))
           (not= (cars 5) (cars 3)))))])

;; ### A map: chosen aesthetics, in data units
;;
;; A map names the aesthetics that move, `:x` and `:y`, and gives each
;; one `true` or a reach; an aesthetic the map leaves out does not move.
;; `true` in a map is the reach `:jitter true` gives that axis. A strip
;; plot whose values must stay exact moves along the categories alone:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :species :sepal-width {:jitter {:x true}}))

(kind/test-last
 [(fn [v]
    (let [drawn (re-seq #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
                        (pr-str (pj/plot (pj/lay-point {:c (repeat 30 "a") :n (repeat 30 1)}
                                                       :c :n {:jitter {:x true}}))))]
      (and (= 150 (:points (pj/svg-summary v)))
           (= 1 (count (distinct (map last drawn))))
           (< 1 (count (distinct (map second drawn)))))))])

;; A number in a map is a reach in the axis's own units -- in
;; [data space](./plotje_book.glossary.html#data-space), as a `:dx` is -- and not in drawing
;; units as a number alone is. `{:y 0.4}` moves each
;; highway figure by up to 0.4 miles per gallon. On a categorical axis
;; the unit is the step from one category to the next, so `{:x 0.25}`
;; moves a point up to a quarter of the way to the next category. Both
;; columns of the cars plotted above are whole numbers, so a reach under
;; one half keeps every moved point nearer its own value than any other
;; value:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-point :cty :hwy {:jitter {:x 0.4 :y 0.4} :alpha 0.5}))

(kind/test-last
 [(fn [v]
    (let [reach (-> v
                    pj/plan
                    :panels
                    first
                    :layers
                    first
                    :style
                    :jitter)
          ;; The reach on a categorical axis is a fraction of the step.
          strip (fn [jitter]
                  (pj/plot (pj/lay-point {:c ["a" "b"] :n [1 2]} :c :n {:jitter jitter})))]
      (and (= 234 (:points (pj/svg-summary v)))
           (= {:x {:data 0.4 :log? false} :y {:data 0.4 :log? false}} reach)
           (not= (strip {:x 0.25}) (strip {:x 0.5})))))])

;; The same 0.4 written alone is in drawing units. `{:jitter 0.4}` moves
;; each car by at most 0.4 drawing units on the page, too little to
;; see, so the cars sharing a place still look like one mark:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-point :cty :hwy {:jitter 0.4 :alpha 0.5}))

(kind/test-last
 [(fn [v]
    (let [;; Each point's drawn place, in row order.
          drawn (fn [pose]
                  (map (fn [[_ a b]] [(parse-double a) (parse-double b)])
                       (re-seq #"translate\(([-0-9.]+),([-0-9.]+)\)\", :data-row-idx"
                               (pr-str (pj/plot pose)))))
          ;; The furthest any point is drawn from its unjittered place.
          furthest (fn [jitter]
                     (reduce max (map (fn [[a b] [c d]]
                                        (max (Math/abs (- a c)) (Math/abs (- b d))))
                                      (drawn (pj/lay-point (rdatasets/ggplot2-mpg) :cty :hwy {}))
                                      (drawn (pj/lay-point (rdatasets/ggplot2-mpg) :cty :hwy {:jitter jitter})))))]
      (and (= 234 (:points (pj/svg-summary v)))
           ;; Rounding in the drawn places allows a hair over 0.4.
           (<= (furthest 0.4) (+ 0.4 1e-9))
           (< 1.0 (furthest {:x 0.4 :y 0.4})))))])

;; Only the aesthetics a map names move. `{:jitter {:y true}}` beside a
;; categorical `:x` keeps every point on its category and moves it along
;; `:y` only; `{:x 0.2 :y 0}` and `{:x 0.2}` are the same request.
;;
;; The map names aesthetics, not sides of the page. Under
;; `(pj/coord :flip)`, `:y` is drawn across the page, and `{:y true}`
;; moves the marks across:

(-> (rdatasets/ggplot2-mpg)
    (pj/lay-point :class :hwy {:jitter {:y true} :alpha 0.5})
    (pj/coord :flip))

(kind/test-last
 [(fn [v]
    (let [data {:c (repeat 40 "a") :n (repeat 40 1)}
          ;; How many distinct drawn x and y places the points take.
          spread (fn [pose]
                   (let [drawn (re-seq #"translate\(([0-9.]+),([0-9.]+)\)\", :data-row-idx"
                                       (pr-str (pj/plot pose)))]
                     [(count (distinct (map second drawn)))
                      (count (distinct (map last drawn)))]))
          strip (fn [jitter] (pj/lay-point data :c :n {:jitter jitter}))]
      (and (= 234 (:points (pj/svg-summary v)))
           (= [1 40] (spread (strip {:y true})))
           (= [40 1] (spread (pj/coord (strip {:y true}) :flip)))
           (= (pj/plot (strip {:x 0.2 :y 0}))
              (pj/plot (strip {:x 0.2}))))))])

;; A reach in data units widens the axis, so that every value a mark can
;; move to lies inside the panel: a column holding values from 10 to 20,
;; with `{:y 2}`, has an axis reaching at least from 8 to 22. A number
;; alone, in drawing units, leaves the axis as it is.
;;
;; On a log axis the reach is in log10 units, as a `:binwidth` is there:
;; `{:y 0.1}` moves a value by up to a factor of 10 to the power 0.1,
;; about 1.26, either way. On a temporal axis the data units are
;; milliseconds, which no one writes as a reach, so a map takes only
;; `true` there, and 0.4 of the smallest gap between two distinct times
;; -- within 0.4 of a day, for daily data.

(kind/test-last
 [(fn [_]
    (let [y-domain (fn [pose]
                     (-> pose
                         pj/plan
                         :panels
                         first
                         :y-domain))
          [lo hi] (y-domain (pj/lay-point {:c ["a" "a"] :n [10 20]} :c :n {:jitter {:y 2}}))
          [log-lo log-hi] (y-domain (-> (pj/lay-point {:c ["a" "a"] :n [10 100]} :c :n {:jitter {:y 0.1}})
                                        (pj/scale :y :log)))
          day (fn [d] (java.time.LocalDate/of 2020 1 d))
          daily {:day [(day 1) (day 2) (day 2)] :n [1 1 1]}]
      (and (<= lo 8.0)
           (>= hi 22.0)
           (= (y-domain (pj/lay-point {:c ["a" "a"] :n [10 20]} :c :n))
              (y-domain (pj/lay-point {:c ["a" "a"] :n [10 20]} :c :n {:jitter 30})))
           (<= log-lo (/ 10 (Math/pow 10 0.1)))
           (>= log-hi (* 100 (Math/pow 10 0.1)))
           (== (* 0.4 86400000) (-> (pj/lay-point daily :day :n {:jitter {:x true}})
                                    pj/plan
                                    :panels
                                    first
                                    :layers
                                    first
                                    :style
                                    :jitter
                                    :x
                                    :data))
           (try (pj/plan (pj/lay-point daily :day :n {:jitter {:x 1}}))
                false
                (catch Exception _ true)))))])

;; ### Labels that follow their points
;;
;; A label drawn at a jittered point has to move with the point. A text
;; or label layer written with the same `:jitter` as a point layer, over
;; the same rows and the same groups, moves each label by the same amount
;; as its point. Eight cars from `mtcars`, plotted by cylinders and
;; gears, include several sharing one place; jitter draws them apart, and
;; `:offset-x` clears each name of its marker:

(-> (rdatasets/datasets-mtcars)
    (tc/select-rows (range 0 32 4))
    (pj/pose {:x :cyl :y :gear})
    (pj/lay-point {:jitter {:x 0.3 :y 0.4}})
    (pj/lay-text {:text :rownames :jitter {:x 0.3 :y 0.4} :offset-x 5}))

(kind/test-last
 [(fn [v]
    (let [cars (tc/select-rows (rdatasets/datasets-mtcars) (range 0 32 4))
          svg (pr-str (pj/plot v))
          points (map (fn [[_ a b]] [(parse-double a) (parse-double b)])
                      (re-seq #"translate\(([-0-9.]+),([-0-9.]+)\)\", :data-row-idx" svg))
          labels (map (fn [[_ a b]] [(parse-double a) (parse-double b)])
                      (re-seq #"translate\(([-0-9.]+),([-0-9.]+)\)\"\} \[:g \[:text \{[^}]*\} \"[A-Z][^\"]*\"" svg))
          ;; How far each label is drawn from the corner of its point.
          gaps (map (fn [[px py] [lx ly]]
                      [(Math/round (- lx px)) (Math/round (- ly py))])
                    points labels)]
      (and (= 8 (tc/row-count cars) (count points) (count labels))
           ;; Several cars share a cylinder count and a gear count.
           (< (count (distinct (map vector (cars :cyl) (cars :gear)))) 8)
           ;; Every label sits at one distance from its point.
           (= 1 (count (distinct gaps))))))])

;; A random amount does not promise that labels clear each other: two
;; labels can land close together. A larger reach makes that rarer, at
;; the cost of marks drawn further from their values.

;; ### Values that report an error
;;
;; A reach is a finite number, zero or more, so a negative number, NaN
;; and infinity report an error, in a map and alone. So do a map key
;; other than `:x` and `:y`, a map value that is neither `true`, `false`
;; nor a number, and any other form, such as a vector or a string:

(try
  (pj/plan (pj/lay-point {:c ["a" "b"] :n [1 2]} :c :n {:jitter [0.2 0.4]}))
  (catch Exception e
    (ex-message e)))

(kind/test-last
 [(fn [_]
    (every? (fn [bad]
              (try (pj/plan (pj/lay-point {:c ["a" "b"] :n [1 2]} :c :n {:jitter bad}))
                   false
                   (catch Exception e
                     (some? (re-find #"^:jitter is true, false" (ex-message e))))))
            [-1 ##NaN ##Inf {:z 1} {:y -0.2} {:y "a"} [0.2 0.4] "x"]))])

;; ## Giving `:x` and `:y` as values
;;
;; A note in a corner, a caption beside a peak, or a marker on one
;; interesting observation has no row in the dataset. `:x` and `:y` may
;; be given as a value rather than as a column, the way `:color`, `:size`
;; and `:alpha` have always allowed -- `{:color :species}` beside
;; `{:color "red"}`.
;;
;; Give both as values and the layer draws a single mark. A string
;; `:text` naming no column is the text itself -- here there is no data
;; holding a column for it to name, and on a layer that has data it
;; labels every row with it:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/lay-text {:x 7.5 :y 4.2 :text "outliers up here"}))

(kind/test-last
 [(fn [fr] (some #{"outliers up here"}
                 (:texts (pj/svg-summary (pj/plot fr)))))])

;; The note is placed *in the data*: 7.5 is a sepal length, and the axis
;; treats it like any other sepal length, widening to include it if the
;; note falls beyond the points. ggplot2's `annotate()` works the same
;; way, building a one-row data frame out of the values it is given.
;;
;; Give one coordinate as a value and the other as a column, and the
;; value is used for every row. This is how a label at one fixed x is
;; written. Below, all six names are drawn at x 5.6, each at the mpg of
;; its own row, so they line up in a column instead of following the
;; points:

(-> cars
    (pj/lay-point :wt :mpg)
    (pj/lay-text {:x 5.6 :y :mpg :text :rownames :offset-x 6}))

(kind/test-last
 [(fn [fr] (every? (set (:texts (pj/svg-summary (pj/plot fr))))
                   ["Mazda RX4" "Valiant" "Merc 280C"]))])

;; On a categorical axis the same value is read differently, because the
;; axis cannot widen to reach it -- its categories are its whole extent.
;; A number there is a place among the categories, counted from one: `1`
;; is the first category, `1.5` sits halfway to the second, and on three
;; categories the axis runs from `0.5` to `3.5`. So the note below lands
;; between the first bar and the second, and adds no category of its own:

(-> {:team ["red" "green" "blue"] :score [3 5 4]}
    (pj/lay-bar :team :score {:color "#a6cee3"})
    (pj/lay-point {:x 1.5 :y 4.5 :size 6 :color "#cc3311"})
    (pj/lay-text {:x 1.5 :y 4.5 :align-x :center :offset-y -10
                  :text "between two teams"}))

(kind/test-last
 [(fn [fr]
    (let [panel (-> fr
                    pj/plan
                    :panels
                    first)
          panel-entry (-> fr
                          pj/frames
                          :panels
                          first)
          at (fn [v] (first (pj/to-drawing panel-entry v 4.5)))]
      (and (= ["red" "green" "blue"] (:x-domain panel))
           (= ["red" "green" "blue"] (:values (:x-ticks panel)))
           ;; Counted from one: 1 is the first category and 2 the second.
           (= (at 1) (at "red"))
           (= (at 2) (at "green"))
           ;; So 1.5 is the midpoint of those two, which is what "lands
           ;; between the first bar and the second" means.
           (< (abs (- (at 1.5) (/ (+ (at "red") (at "green")) 2.0))) 1e-9)
           ;; And on three categories the axis runs from 0.5 to 3.5: both
           ;; ends answer, and anything past either is refused.
           (number? (at 0.5))
           (number? (at 3.5))
           (every? (fn [bad]
                     (try (at bad)
                          false
                          (catch Exception e
                            (boolean (re-find #"past the ends of this axis"
                                              (ex-message e))))))
                   [0.4 3.6]))))])

;; To name a category rather than count places to it, write the value
;; in full as `{:value ...}`. That spelling matters most where the categories are
;; themselves numbers, since there the two readings pick different bands
;; -- on an axis of the years 2020, 2021 and 2022, `{:value "2021"}` is
;; the middle band and the bare number `2021` is a place far past the
;; third:

(-> {:cohort [2020 2021 2022] :n [3 5 4]}
    (pj/lay-bar :cohort :n {:x-type :categorical :color "#a6cee3"})
    (pj/lay-text {:x {:value "2021"} :y 4.5 :align-x :center
                  :text "the 2021 cohort"}))

(kind/test-last
 [(fn [fr]
    (and (some #{"the 2021 cohort"} (:texts (pj/svg-summary (pj/plot fr))))
         ;; The named category is the middle band, which is place 2 --
         ;; the two readings meet there, and part elsewhere.
         (let [panel (-> fr
                         pj/frames
                         :panels
                         first)]
           (= (first (pj/to-drawing panel "2021" 5.5))
              (first (pj/to-drawing panel 2 5.5))))
         ;; The bare number is the reading this example is not asking
         ;; for, and the axis says so rather than drawing off the panel.
         (try (-> {:cohort [2020 2021 2022] :n [3 5 4]}
                  (pj/lay-bar :cohort :n {:x-type :categorical})
                  (pj/lay-text {:x 2021 :y 5.5 :text "the 2021 cohort"})
                  pj/plan)
              false
              (catch Exception e
                (boolean (re-find #"past the ends of this axis" (ex-message e)))))))])

;; A rule and a band write their value on keys of their own rather than
;; on `:x` or `:y` -- `:x-intercept` for a vertical rule, `:x-min` and
;; `:x-max` for a vertical band -- and a categorical axis reads those
;; numbers as places too. A rule at `2` draws down the middle of the
;; second bar, and a band from `1` to `2` reaches from the first bar's
;; centre to the second's:

(-> {:team ["red" "green" "blue"] :score [3 5 4]}
    (pj/lay-bar :team :score {:color "#a6cee3"})
    (pj/lay-band-v {:x-min 1 :x-max 2 :color "#4477aa" :alpha 0.25})
    (pj/lay-rule-v {:x-intercept 2 :color "#cc3311" :size 2}))

(kind/test-last
 [(fn [fr]
    (let [panel (-> fr
                    pj/frames
                    :panels
                    first)
          at (fn [v] (first (pj/to-drawing panel v 4.0)))]
      ;; An intercept and a mapping's value read the one axis the one
      ;; way, so a place and the category it counts to meet.
      (and (= (at 1) (at "red"))
           (= (at 2) (at "green")))))])

;; A value past the ends of the axis reports an error here, as it does on
;; a mapping. The error names the value, the categories and where the
;; axis ends:

(try (-> {:team ["red" "green" "blue"] :score [3 5 4]}
         (pj/lay-bar :team :score)
         (pj/lay-rule-v {:x-intercept 99})
         pj/plan)
     (catch Exception e (ex-message e)))

(kind/test-last
 [(fn [msg] (and (re-find #"pj/plan got 99 for :x" msg)
                 (re-find #"runs from 0.5 to 3.5" msg)))])

;; ## Placing a mark on the panel instead of in the data
;;
;; The layer setting `:in` names the space a layer's `:x` and `:y` are in:
;; `:data` by default, or `:drawing-area`, which measures drawing units
;; from the top left of the panel background. A `:drawing-area` layer is
;; placed on the panel rather than in the data, so the axis domains are
;; left alone:

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width)
    (pj/lay-text {:in :drawing-area :x 12 :y 12 :text "n = 150"}))

(kind/test-last
 [(fn [fr]
    (let [dom (fn [p] (-> p
                          pj/plan
                          :panels
                          first
                          :x-domain))]
      (and (= 150 (tc/row-count (rdatasets/datasets-iris)))
           (= (dom (pj/lay-point (rdatasets/datasets-iris)
                                 :sepal-length :sepal-width))
              (dom fr)))))])

;; A number in data space is a data value, so it widens the domain if
;; it falls outside it. A number in drawing space is a measurement of
;; the page, so it must not affect the domain at all. The x domains
;; below come from the same plot three times: without a note, with the
;; note at `{:x 12 :y 12}` in data space, and with it at the same
;; numbers in drawing space. Only the data-space note moves the axis:

(let [base       (pj/lay-point (rdatasets/datasets-iris)
                               :sepal-length :sepal-width)
      in-data    (pj/lay-text base {:x 12 :y 12 :text "x"})
      in-drawing (pj/lay-text base {:in :drawing-area :x 12 :y 12 :text "x"})
      x-domain   #(-> %
                      pj/plan
                      :panels
                      first
                      :x-domain)]
  {:no-note         (x-domain base)
   :note-in-data    (x-domain in-data)
   :note-in-drawing (x-domain in-drawing)})

(kind/test-last
 [(fn [m] (and (= (:no-note m) (:note-in-drawing m))
               (not= (:no-note m) (:note-in-data m))))])

;; Use a data-space value when the note is about a value, and
;; `:in :drawing-area` when it is about the picture. `pj/lay-rule-*` and
;; `pj/lay-band-*` take `:in` too, reading their intercept or their
;; bounds as drawing units from the panel background's corner.

;; ## Where a value lands on the page
;;
;; The scales are what connect the two spaces, and `pj/frames` makes that
;; connection available. It reports where each panel sits on the canvas,
;; as plain data, using the same computation the renderer draws with.

(def scatter
  (-> cars
      (pj/lay-point :wt :mpg)
      (pj/options {:width 620 :height 380})))

scatter

(-> scatter
    pj/frames
    kind/pprint)

;; The `:canvas` appears once for the whole plot. `:panels` holds one
;; entry per panel, each carrying its `:row` and `:col`, its domains, and
;; the two rectangles described above. The axis margin is not stored
;; separately; it is the difference between those two rectangles.
;;
;; `pj/to-drawing` maps a data point into drawing space and `pj/to-data`
;; maps back, both taking one panel entry:

(let [panel (-> scatter
                pj/frames
                :panels
                first)]
  {:mazda-rx4-at      (pj/to-drawing panel 2.62 21.0)
   :under-the-pointer (pj/to-data panel 300 200)
   :round-trip        (->> (pj/to-drawing panel 2.62 21.0)
                           (apply pj/to-data panel))})

(kind/test-last
 [(fn [m] (every? true?
                  (map #(< (abs (- %1 %2)) 1e-9)
                       (:round-trip m) [2.62 21.0])))])

;; Not every coordinate system can be read backwards. Each panel says
;; whether its own can, in `:invertible?`. Under `:coord :polar` it
;; cannot, because that projection combines x and y into an angle and a
;; radius, and `pj/to-data` throws there rather than returning an answer
;; that would sometimes be wrong.
;;
;; Both functions also accept a dataset of coordinates, with `:x` and
;; `:y` columns, and return a dataset with the same two columns. This
;; form maps whole columns and builds the panel's scales only once, so it
;; is the one to use when placing many points at a time:

(pj/to-drawing (-> scatter
                   pj/frames
                   :panels
                   first)
               {:x [2.62 3.44 5.25] :y [21.0 18.1 10.4]})

(kind/test-last [(fn [ds] (= [:x :y] (vec (tc/column-names ds))))])

;; The argument is a dataset rather than a collection of `[x y]` pairs
;; because the two coordinates of a point belong to the same row. A
;; dataset records that; two separate sequences would leave it to the
;; caller to keep them in step.

;; These functions measure how far a `:dx` of 0.08 moves a label on
;; each of the two axes in the `:dx` section. Each panel reports where
;; 0.08 of its own units comes to:

(let [shift (fn [column]
              (let [panel (-> cars
                              (pj/lay-point column :mpg)
                              pj/frames
                              :panels
                              first)
                    lo    (apply min (cars column))
                    at    #(first (pj/to-drawing panel % 20.0))]
                (- (at (+ lo 0.08)) (at lo))))]
  {:on-weight       (shift :wt)
   :on-displacement (shift :disp)})

(kind/test-last
 [(fn [m] (and (< 10.0 (:on-weight m) 13.0)
               (< (:on-displacement m) 0.2)))])

;; Both figures are the same `:dx 0.08`, measured on the two axes
;; shown earlier.

;; ## Mapping a categorical axis
;;
;; A categorical axis is a band scale, and `pj/to-drawing` answers two
;; kinds of value on it. A category maps to the middle of its band. A
;; number maps to a place among the categories, counted from one, so a
;; number between two whole ones lands between the bands they name and
;; the axis reaches half a place past each end. A value that is neither
;; -- a category the axis does not carry, or a number past the ends of
;; the axis -- reports an error naming the value and the categories it
;; could have been.
;;
;; The two directions are not symmetrical. `pj/to-data` reads back the
;; category whose band holds the coordinate, and answers nil outside
;; every band, so a place between two bands comes back as one of the two
;; categories rather than as the number that produced it. Halfway
;; between two band centres is the edge the two bands share, and which
;; of the two categories that edge answers with is not defined: the
;; coordinate ends one band and starts the next, and rounding settles
;; it. Read a place back as a category, not as a place:

(let [panel (-> {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"]
                 :tickets   [462389 181444 163294]}
                (pj/lay-bar :tickets :violation)
                pj/frames
                :panels
                first)]
  {:band-middle     (pj/to-drawing panel 300000 "Over Time Limit")
   :read-back       (->> (pj/to-drawing panel 300000 "Over Time Limit")
                         (apply pj/to-data panel))
   :halfway-up      (pj/to-drawing panel 300000 1.5)
   :place-read-back (->> (pj/to-drawing panel 300000 1.5)
                         (apply pj/to-data panel))
   :first-end       (pj/to-drawing panel 300000 0.5)
   :last-end        (pj/to-drawing panel 300000 3.5)
   :outside-a-band  (pj/to-data panel 325.0 5.0)
   :not-a-category  (try (pj/to-drawing panel 300000 "Double Parked")
                         (catch Exception e (ex-message e)))
   :past-the-ends   (try (pj/to-drawing panel 300000 99)
                         (catch Exception e (ex-message e)))})

(kind/test-last
 [(fn [m] (and (= [300000.0 "Over Time Limit"] (:read-back m))
               (nil? (second (:outside-a-band m)))
               (re-find #"Double Parked" (:not-a-category m))
               (re-find #"Meter Expired" (:not-a-category m))
               (re-find #"past the ends of this axis" (:past-the-ends m))
               ;; Three categories, so the axis runs from 0.5 to 3.5 and
               ;; both ends answer with a place on the panel.
               (every? number? (concat (:first-end m) (:last-end m)))
               ;; The place comes back as a category, not as the 1.5
               ;; that produced it. Halfway between two band centres is
               ;; the edge the two bands share, and which of the two it
               ;; answers with is not defined -- this axis answers with
               ;; the earlier category, and a categorical :x answers
               ;; with the later one at the same place.
               (= "Meter Expired" (second (:place-read-back m)))
               ;; The place is on the categorical axis, which is y here,
               ;; and sits midway between the first band's middle and the
               ;; second's -- the two the number 1.5 falls between.
               (let [mid (fn [v] (second (pj/to-drawing
                                          (-> {:violation ["Meter Expired" "Over Time Limit"
                                                           "Stop Prohibited"]
                                               :tickets   [462389 181444 163294]}
                                              (pj/lay-bar :tickets :violation)
                                              pj/frames
                                              :panels
                                              first)
                                          300000 v)))]
                 (< (abs (- (second (:halfway-up m))
                            (/ (+ (mid "Meter Expired") (mid "Over Time Limit")) 2.0)))
                    1e-9))))])

;; Both functions take and answer in data order, and `(pj/coord :flip)`
;; does not change that -- the categorical column stays the `:x`
;; argument even once it is drawn up the side. A panel entry's
;; `:x-domain` and `:y-domain` describe the drawn axes, so under a flip
;; those two are the pair that swap:

(let [panel (-> {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"]
                 :tickets   [462389 181444 163294]}
                (pj/lay-bar :violation :tickets)
                (pj/coord :flip)
                pj/frames
                :panels
                first)]
  {:x-domain  (:x-domain panel)
   :y-domain  (:y-domain panel)
   :read-back (pj/to-data panel (pj/to-drawing panel {:x ["Over Time Limit"]
                                                      :y [200000]}))})

(kind/test-last
 [(fn [m] (and (= ["Meter Expired" "Over Time Limit" "Stop Prohibited"]
                  (:y-domain m))
               (number? (first (:x-domain m)))
               (= ["Over Time Limit"] (vec ((:read-back m) :x)))
               (< (abs (- 200000.0 (first ((:read-back m) :y)))) 1e-6)))])

;; ## Drawing from a measurement
;;
;; The frames report canvas coordinates, measured from the top left of
;; the whole image. A `{:in :drawing-area}` layer measures from the top
;; left of the drawing area instead. The two origins are different, so
;; drawing a mapped point back onto the plot means subtracting the
;; drawing area's corner from it first:

(let [panel     (-> scatter
                    pj/frames
                    :panels
                    first)
      [dax day] (-> panel
                    :frames
                    :drawing-area)
      ;; The Mazda RX4 and the Lincoln Continental, at their own values.
      canvas    (pj/to-drawing panel {:x [2.62 5.424] :y [21.0 10.4]})]
  (pj/lay-point scatter {:in :drawing-area
                         :data {:x (dfn/- (canvas :x) dax)
                                :y (dfn/- (canvas :y) day)}
                         :x :x :y :y :color "#cc3311" :size 7}))

(kind/test-last
 [(fn [fr]
    ;; Two marks placed through drawing space, over the six drawn from
    ;; the data. Each lands on the point whose values it was mapped from:
    ;; the published mapping and the renderer agree.
    (= 8 (:points (pj/svg-summary (pj/plot fr)))))])

;; Measure the pose you are going to draw, not one like it. The frames
;; describe a particular pose, and anything that changes the layout
;; changes them. Adding a title, for instance, shortens the drawing area,
;; so a caption positioned from frames measured before the title was
;; added would land below the panel and be clipped away:

(let [drawing-area #(-> %
                        pj/frames
                        :panels
                        first
                        :frames
                        :drawing-area)]
  {:untitled (drawing-area scatter)
   :titled   (drawing-area (pj/options scatter {:title "Motor Trend Cars"}))})

(kind/test-last
 [(fn [m] (< (last (:titled m)) (last (:untitled m))))])

;; Adding a drawing-space layer after measuring is safe, though. Such a
;; layer takes no part in the domains and asks for no extra margin, so it
;; lands in the same drawing area it was measured against. The caption
;; below goes in the bottom left corner, which requires the panel's
;; height:

(let [[_ _ _ h] (-> scatter
                    pj/frames
                    :panels
                    first
                    :frames
                    :drawing-area)]
  (pj/lay-text scatter {:in :drawing-area :x 12 :y (- h 16)
                        :text "n = 6" :align-x :left :color "#555555"}))

(kind/test-last
 [(fn [fr]
    (let [drawing-area #(-> %
                            pj/frames
                            :panels
                            first
                            :frames
                            :drawing-area)]
      (and (= 6 (tc/row-count cars))
           (some #{"n = 6"} (:texts (pj/svg-summary (pj/plot fr))))
           (= (drawing-area scatter) (drawing-area fr)))))])

;; ## Room for a label at the edge of the data
;;
;; Labelling each bar with its own value is the usual way to let a reader
;; take an exact number off a chart. The label on the longest bar is the
;; one at risk of being cut off. A text mark has a fixed size in drawing
;; units rather than a size measured in data units, so a label anchored
;; at the largest value in the data reaches past the end of the axis
;; whatever range that axis covers, and the panel clips it there. A count
;; in the hundreds of thousands can end up reading as its first four
;; digits.
;;
;; To avoid that, the axis is widened by however much the text needs.
;; This happens by default. The amount comes from the labels themselves,
;; so an axis only grows when something drawn on it would otherwise be
;; cut off:

(def tickets-by-violation
  {:violation ["Meter Expired" "Over Time Limit" "Stop Prohibited"]
   :tickets   [462389 181444 163294]})

(-> tickets-by-violation
    (pj/lay-bar :tickets :violation)
    (pj/lay-label :tickets :violation {:text :tickets}))

;; Setting `:fit-text-domain` to false leaves the axis at the range the
;; data alone implies. The same chart, with the top label running off the
;; end of its axis and cut there:

(-> tickets-by-violation
    (pj/lay-bar :tickets :violation)
    (pj/lay-label :tickets :violation {:text :tickets})
    (pj/options {:fit-text-domain false}))

;; The upper end of the x axis, with `:fit-text-domain` on and off:

(let [top-end (fn [opts]
                (-> tickets-by-violation
                    (pj/lay-bar :tickets :violation)
                    (pj/lay-label :tickets :violation {:text :tickets})
                    (pj/options opts)
                    pj/plan
                    :panels
                    first
                    :x-domain
                    second))]
  {:fitted (top-end {})
   :unfitted (top-end {:fit-text-domain false})})

(kind/test-last
 [(fn [m] (> (:fitted m) (:unfitted m)))])

;; Remove the labels and the two settings agree again, because an axis is
;; only widened for text that is drawn on it:

(let [top-end (fn [opts]
                (-> tickets-by-violation
                    (pj/lay-bar :tickets :violation)
                    (pj/options opts)
                    pj/plan
                    :panels
                    first
                    :x-domain
                    second))]
  {:fitted (top-end {})
   :unfitted (top-end {:fit-text-domain false})})

(kind/test-last
 [(fn [m] (= (:fitted m) (:unfitted m)))])

;; A domain you set yourself with `pj/scale` is never widened. Extending
;; it past the number you wrote would contradict what you asked for, so
;; making room for the labels becomes your job. The domain that comes
;; back is exactly the one requested:

(-> tickets-by-violation
    (pj/lay-bar :tickets :violation)
    (pj/lay-label :tickets :violation {:text :tickets})
    (pj/scale :x {:domain [0 500000]})
    pj/plan
    :panels
    first
    :x-domain)

(kind/test-last
 [(fn [d] (= [0 500000] d))])

;; The end of a value axis at zero, where the bars rest, is not widened
;; either. A label on a bar too short to hold it would reach below zero,
;; and widening there would lift every bar off the bottom of the panel.
;; The label sits on the baseline instead:

(-> {:violation ["Meter Expired" "Fire Hydrant" "Stop Prohibited"]
     :tickets [462389 12 163294]}
    (pj/lay-bar :violation :tickets)
    (pj/lay-text {:text :tickets}))

(kind/test-last
 [(fn [v] (= 0.0 (-> v
                     pj/plan
                     :panels
                     first
                     :y-domain
                     first)))])

;; ## Composing an annotation
;;
;; The options in this chapter combine. A callout that names a single
;; observation is built from four layers: the whole dataset in grey, a
;; marker on the point being discussed, a dotted line running from the
;; note to that marker, and the note itself, positioned with values
;; rather than columns.

(-> (rdatasets/datasets-mtcars)
    (pj/lay-point :wt :mpg {:color "#bbbbbb"})
    (pj/lay-point {:data {:wt [5.424] :mpg [10.4]}
                   :x :wt :y :mpg :color "#cc3311" :size 6})
    (pj/lay-line {:data {:wt [4.3 5.32] :mpg [13.5 10.8]}
                  :x :wt :y :mpg
                  :color "#777777" :stroke-dash :dotted})
    (pj/lay-text {:x 4.25 :y 13.7 :align-x :right :offset-x -4
                  :color "#333333"
                  :text "heaviest car in the set"}))

(kind/test-last
 [(fn [fr]
    (and (some #{"heaviest car in the set"}
               (:texts (pj/svg-summary (pj/plot fr))))
         ;; The marker is on the heaviest car, not merely near it.
         (= 5.424 (apply max ((rdatasets/datasets-mtcars) :wt)))))])

;; The [Cookbook](./plotje_book.cookbook.html#annotated-charts) collects more of these
;; under Annotated Charts: reference lines and bands, labels on the lines
;; in place of a legend, and a few named series over many pale ones.

;; ## What this chapter does not cover
;;
;; Sometimes marks overlap because of what the data says, rather than
;; because of how a label is drawn -- two bars in the same category, for
;; example. Those are separated by a **position adjustment**: `:dodge`,
;; `:stack` and `:fill`. A position adjustment
;; moves marks relative to each other by a rule, and the [Layer Types](./plotje_book.layer_types.html#positions) and
;; [Core Concepts](./plotje_book.core_concepts.html#mark-stat-and-position) chapters cover them.
;; An offset is different: it moves a whole layer by one fixed distance
;; on the page.

;; ## See Also
;;
;; - [**Customization**](./plotje_book.customization.html) -- how a mark looks, once it is placed: text weight, background boxes, palettes, themes
;; - [**Cookbook**](./plotje_book.cookbook.html#annotated-charts) -- Annotated Charts, and the label recipes
;; - [**Glossary**](./plotje_book.glossary.html#data-space) -- canvas, panel box, drawing area, data space, drawing space
;; - [**Known Limitations**](./plotje_book.known_limitations.html) -- what placement still cannot do

;; ## What's Next
;;
;; - [**Faceting**](./plotje_book.faceting.html) -- a panel for each category of a column, or for each of several columns
;; - [**API Reference**](./plotje_book.api_reference.html) -- complete function listing with docstrings
