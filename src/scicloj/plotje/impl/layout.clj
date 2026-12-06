(ns scicloj.plotje.impl.layout
  "Layout inference pipeline. Three pure functions turn scene facts
   and configuration into concrete pixel dimensions.

   Under the new semantics, `:width` and `:height` in opts mean the
   TOTAL SVG dimensions. Panel dimensions are derived by subtracting
   layout overhead (titles, axis labels, legends, facet strips) from
   the total. `:panel-width`/`:panel-height` are escape hatches: when
   set, they pin the panel size on that axis and `:width`/`:height`
   become the derived total.

   The classic width->tick-count->label-width->y-label-pad->panel-width
   cycle is broken by a single reformulation: `max-label-pixel-width`
   runs the tick picker at a pixel budget equal to the user-supplied
   `:height` (or `:width`), not the actual panel size. Label width is
   monotonic non-decreasing in tick count across every scale type we
   support (verified at the REPL), so this over-estimate is always safe.

   Pipeline:

     compute-scene    scene data from resolved draft layers + opts (no pixels)
     compute-padding  scene + cfg + opts -> padding map (no pixel dims yet)
     compute-dims     scene + padding + cfg + opts -> pw/ph/total-w/total-h

   None of these need actual per-panel tick positions -- the tick
   budget is baked into y-label-pad in `compute-padding` via the
   over-estimate trick. Real per-panel ticks are computed AFTER
   `compute-dims` when the final pw/ph are known."
  (:require [clojure.string :as str]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.text :as text]
            [scicloj.plotje.impl.scale :as scale]
            [wadogo.scale :as ws]))

;; ---- Tick label width over-estimate ----

(defn- fmt-category-label-count
  "Character count of a category label after fmt-category-label. Handles
   keyword/nil/number/string values the same way the renderer will."
  [v]
  (count (defaults/fmt-category-label v)))

(defn- ticks-at-budget
  "Run the tick picker at a given pixel budget for a numeric or
   temporal scale. Returns the tick info map with :labels. This mirrors
   `plan/compute-ticks` but operates without pulling in plan.clj, so
   layout.clj stays acyclic (plan.clj will require layout.clj)."
  [domain scale-spec temporal-extent pixel-budget tick-spacing separators]
  (let [n (scale/tick-count (double pixel-budget) scale-spec tick-spacing)
        log? (= :log (:type scale-spec))
        user-breaks (:breaks scale-spec)
        user-labels (:tick-labels scale-spec)]
    (cond
      ;; No ticks, as `plan/compute-ticks` answers for an empty `:breaks`.
      (and (sequential? user-breaks) (empty? user-breaks))
      {:values [] :labels []}

      (and user-breaks (sequential? user-breaks) (seq user-breaks))
      (let [vs (vec user-breaks)
            _ (when-not temporal-extent
                (scale/check-numeric-breaks! vs))
            labels (cond
                     (and user-labels (sequential? user-labels))
                     (mapv str user-labels)
                     log?
                     (vec (scale/format-log-ticks vs))
                     :else
                     (let [s (scale/make-scale domain [0.0 (double pixel-budget)] scale-spec)]
                       (vec (scale/format-ticks s vs separators))))]
        {:values vs :labels labels})

      temporal-extent
      (if (= (first temporal-extent) (second temporal-extent))
        {:values [(first domain)] :labels [(str (first temporal-extent))]}
        (let [dt-scale (ws/scale :datetime {:domain temporal-extent :range [0.0 1.0]})
              dt-ticks (ws/ticks dt-scale n)
              labels (vec (ws/format dt-scale dt-ticks))]
          {:values dt-ticks :labels labels}))

      log?
      (let [ticks (scale/log-ticks domain n)
            labels (scale/format-log-ticks ticks)]
        {:values (vec ticks) :labels (vec labels)})

      :else
      ;; wadogo's ticks, not `scale/linear-ticks`: this measures how
      ;; much room the labels need, and whether the axis is ticked at
      ;; whole numbers is known in plan.clj rather than here. The
      ;; estimate stays an upper bound either way -- whole labels carry
      ;; the same magnitudes with fewer characters, so an axis that
      ;; ends up ticked at whole numbers is given a little more room
      ;; than it uses, never less.
      (let [s (scale/make-scale domain [0.0 (double pixel-budget)] scale-spec)
            ticks (scale/at-least-two-ticks s n)
            labels (scale/format-ticks s ticks separators)]
        {:values (vec ticks) :labels (vec labels)}))))

(defn max-label-pixel-width
  "Conservative upper bound on the widest tick label, in pixels, for a
   single domain on one axis.

   Runs the tick picker at `pixel-budget` (typically the user-supplied
   `:height` for the y-axis or `:width` for the x-axis) and returns the
   widest resulting label in pixels. Because label character width is
   monotonic non-decreasing in tick count, the pixel budget is always
   >= the eventual panel size and the answer is always >= the real
   max label width.

   For categorical domains the label set is the domain itself; for
   numeric/log/temporal domains the tick picker produces labels that
   depend on the tick count, which in turn depends on the budget."
  [domain scale-spec temporal-extent pixel-budget tick-spacing font-size separators]
  (cond
    (nil? domain)
    0.0

    ;; No tick labels are drawn, so none need room.
    (let [b (:breaks scale-spec)] (and (sequential? b) (empty? b)))
    0.0

    (scale/categorical-domain? domain)
    (let [max-chars (reduce max 0 (map fmt-category-label-count domain))]
      (* (double font-size) 0.5 max-chars))

    :else
    (let [tick-info (ticks-at-budget domain scale-spec temporal-extent
                                     pixel-budget tick-spacing separators)
          max-chars (reduce max 0 (map count (:labels tick-info)))]
      (* (double font-size) 0.5 max-chars))))

(defn max-label-pixel-width-over-panels
  "Maximum of `max-label-pixel-width` across a collection of panel
   domains. Faceted layouts with free scales have different per-panel
   domains but one shared label pad; this reserves enough space for
   the widest panel."
  [panel-domains scale-spec temporal-extent pixel-budget tick-spacing font-size
   separators]
  (reduce max 0.0
          (for [d panel-domains]
            (max-label-pixel-width d scale-spec temporal-extent
                                   pixel-budget tick-spacing font-size
                                   separators))))

;; ---- compute-scene ----

(defn compute-scene
  "Pull layout-relevant facts out of the resolved draft layers, grid, labels,
   and legends. Result depends only on the data and the user's options,
   never on pixel math.

   Inputs map keys:

     :layout-type             :single / :facet-grid
     :grid-rows, :grid-cols   grid dimensions from infer-grid
     :eff-title / :subtitle / :caption / :eff-x-label / :eff-y-label
                              resolved title/label strings (or nil)
     :facet-row-vals / :facet-col-vals  facet axis values
     :coord-type              :cartesian / :flip / :polar / :fixed
     :panel-x-domains         vector of x-domains, one per panel
     :panel-y-domains         vector of y-domains, one per panel
     :x-scale-spec / :y-scale-spec   representative scale specs
     :x-temporal / :y-temporal  temporal extents, if any
     :panel-row-labels / :panel-col-labels  strip labels per panel
     :legend / :size-legend / :alpha-legend / :shape-legend
                              already-built legends

   Output map carries everything compute-padding and compute-dims need."
  [{:keys [layout-type grid-rows grid-cols
           eff-title subtitle caption eff-x-label eff-y-label
           facet-row-vals facet-col-vals
           coord-type
           panel-x-domains panel-y-domains
           x-scale-spec y-scale-spec
           x-temporal y-temporal
           panel-row-labels panel-col-labels
           legend size-legend alpha-legend shape-legend]}]
  (let [has-col-strips? (or (and (= layout-type :facet-grid) (seq facet-col-vals))
                            (some some? panel-col-labels))
        has-row-strips? (or (and (= layout-type :facet-grid) (seq facet-row-vals))
                            (some some? panel-row-labels))
        max-row-strip-chars (reduce max 0
                                    (keep #(when % (count %)) panel-row-labels))
        ;; A top/bottom legend renders the color legend, or the shape
        ;; legend when there is no color legend to render, so the row
        ;; count reserving its height has to consider both.
        legend-entry-count (cond
                             (:entries legend) (count (:entries legend))
                             ;; A gradient is drawn as a bar: 120 units
                             ;; tall at the side, one row with its tick
                             ;; labels under it at the top or bottom
                             ;; (`pad-legend-h` reads `:legend-continuous?`).
                             (= :continuous (:type legend)) 5
                             (:entries shape-legend) (count (:entries shape-legend))
                             :else 0)
        ;; Widest label across title + entry labels. Used to extend
        ;; the legend column width when a category name is longer
        ;; than the fixed default. A standalone shape legend sits in
        ;; the same column, so its labels count too.
        title-chars (fn [l] (count (str (some-> l :title name))))
        ;; A gradient legend's tick labels sit in the same column as
        ;; a categorical legend's entries, so they count too.
        entry-max-chars (fn [l] (reduce max 0 (map #(count (str (:label %)))
                                                   (concat (:entries l) (:ticks l)))))
        widest-text (fn [& ls]
                      (reduce max 0 (mapcat (fn [l] [(title-chars l)
                                                     (entry-max-chars l)])
                                            ls)))
        legend-max-chars (widest-text legend shape-legend)]
    {:layout-type layout-type
     :grid-rows grid-rows
     :grid-cols grid-cols
     :title? (boolean eff-title)
     :subtitle? (boolean subtitle)
     :caption? (boolean caption)
     :x-label? (boolean eff-x-label)
     :y-label? (boolean eff-y-label)
     :x-label-text eff-x-label
     :y-label-text eff-y-label
     :has-col-strips? has-col-strips?
     :has-row-strips? has-row-strips?
     :max-row-strip-chars max-row-strip-chars
     :coord-type coord-type
     :panel-x-domains panel-x-domains
     :panel-y-domains panel-y-domains
     :x-scale-spec x-scale-spec
     :y-scale-spec y-scale-spec
     :x-temporal x-temporal
     :y-temporal y-temporal
     :legend-present? (boolean (or legend size-legend alpha-legend shape-legend))
     :legend-entry-count legend-entry-count
     ;; At the top or bottom, a shape legend beside a colour legend is
     ;; drawn in a row of its own under the colour row.
     :shape-row? (boolean (and legend (seq (:entries shape-legend))))
     :legend-continuous? (= :continuous (:type legend))
     :legend-max-chars legend-max-chars
     :size-legend-entry-count (count (:entries size-legend))
     ;; Carried rather than derived from the count, because the writer
     ;; sets the range a size spans and the widest swatch decides both
     ;; how wide the column is and how tall a row has to be.
     :size-legend size-legend
     ;; The size and alpha legends share the legend column, and their
     ;; labels sit to the right of their own swatch column rather than
     ;; the colour legend's, so each needs its own text measurement.
     ;; Measuring only the colour and shape legends left a size
     ;; legend's numbers and title to clip at the canvas edge, worse
     ;; the wider the size range.
     ;; Carried whole so pad-legend-w can format each entry's value the
     ;; way the renderer will. These entries hold a value and no label,
     ;; so there is nothing to measure until it is formatted, and that
     ;; needs the plot's separators.
     :alpha-legend alpha-legend
     ;; Carried whole, as the size and alpha legends are, so the side
     ;; column can be split by each legend's height (`side-legend-layout`).
     :legend legend
     :shape-legend shape-legend
     :size-legend-title-chars (title-chars size-legend)
     :alpha-legend-title-chars (title-chars alpha-legend)
     :alpha-legend-entry-count (count (:entries alpha-legend))}))

;; ---- compute-padding: one helper per output key ----

(defn- pad-title [{:keys [title?]} cfg]
  ;; Integer-typed where cfg keys are ints so tests with `=` keep working.
  (if title?
    (+ (:title-offset cfg) (:title-font-size cfg))
    0))

(defn- pad-subtitle [{:keys [subtitle?]} _cfg]
  (if subtitle? 16 0))

(defn- pad-caption [{:keys [caption?]} _cfg]
  (if caption? 18 0))

(defn- tick-font-size [cfg]
  (get-in cfg [:theme :font-size]
          (get-in defaults/defaults [:theme :font-size])))

(defn- x-tick-text-width
  "Over-estimate of the widest x-tick label, the counterpart of
   `y-tick-text-width`, run at a budget of `:width`."
  [{:keys [coord-type panel-x-domains x-scale-spec x-temporal]} cfg opts]
  (if (= coord-type :polar)
    0.0
    (max-label-pixel-width-over-panels
     panel-x-domains x-scale-spec x-temporal
     (double (:width opts))
     (:x-tick-spacing cfg)
     (tick-font-size cfg)
     (defaults/number-separators cfg))))

(defn- pad-x-label
  "Vertical space reserved below the bottom row of panels. When a
   global x-label is shown, `:label-offset` covers both the x-axis
   title and the tick labels above it. When there is no global
   x-label (e.g. a multi-variable grid whose columns have different
   x axes, each titled by a strip label at the top), we still need
   room for the x-tick labels themselves; reserve tick-font-size
   plus a small padding.

   `:min-x-label-pad` in opts raises the result to at least that many
   drawing units, the mirror of `:min-y-label-pad` for cells set side
   by side. Two panels in a row have the same cell height, so equal
   x-label pads are what makes their drawing areas -- and so their y
   scales -- line up. Each panel still gets at least the room its own
   labels need: this is a floor, never a ceiling, so it cannot clip a
   label. Without a floor the computed value is returned as it was, so
   a caller comparing it with `=` against a config integer still
   matches.

   A rotated tick label reaches below the axis by its width times the
   sine of the angle, plus its height times the cosine; the base
   already holds one unrotated line, so the rest is added. A floor of
   50 drawing units times the sine keeps short labels where they were
   before labels were measured. A ceiling of 30% of `:height` keeps a
   very long label from taking the panel's room: past it the label is
   clipped at the canvas edge rather than the plot refusing to draw.
   The ceiling bounds the floor too, so a short cell -- one of a
   five-column scatter plot matrix is 76 high at the default size --
   keeps a panel. A cell of an arrangement takes the ceiling from
   `:laid-out-height`, the height it was laid out at, which does not
   change when its row is resized.
   An axis with no tick labels (`:breaks []`) gets no rotation room.

   A panel whose `:x` tick labels are suppressed reserves no room for
   them, only for its `:x` title where it draws one -- the mirror of
   `pad-y-label`. The rows of a matrix above the last draw no tick
   labels, and reserving the last row's height there left a band of
   empty room under every row."
  [{:keys [x-label?] :as scene} cfg opts]
  (let [suppressed? (:suppress-x-ticks opts)
        base (cond x-label? (:label-offset cfg)
                   suppressed? 0
                   :else (+ (tick-font-size cfg) 6))
        angle (get cfg :x-tick-angle 0)
        text-w (when-not (or suppressed? (zero? angle)) (x-tick-text-width scene cfg opts))
        extra (or (when suppressed? 0)
                  (:x-tick-label-pad cfg)
                  (if (or (zero? angle) (zero? text-w))
                    0
                    (let [rad (Math/toRadians (double angle))
                          sin (Math/abs (Math/sin rad))
                          cos (Math/abs (Math/cos rad))
                          fsize (double (tick-font-size cfg))
                          reach (+ (* text-w sin) (* fsize cos))
                          ceiling (* 0.3 (double (or (:laid-out-height opts) (:height opts))))]
                      (+ (long (min ceiling (max (* 50 sin) (- reach fsize))))
                         8))))
        computed (+ base extra)]
    (if-let [floor (:min-x-label-pad opts)]
      (max (double computed) (double floor))
      computed)))

(defn- y-tick-text-width
  "Over-estimate of the widest y-tick label in pixels. Runs the tick
   picker at a pixel budget of `:height` -- safe because tick label
   width is monotonic in tick count across every supported scale."
  [{:keys [panel-y-domains y-scale-spec y-temporal]} cfg opts]
  ;; A polar panel draws its radius labels at the left edge too, level
  ;; with the top of each circle (`render/panel`), as ggplot2 does.
  (max-label-pixel-width-over-panels
   panel-y-domains y-scale-spec y-temporal
   (double (:height opts))
   (:y-tick-spacing cfg)
   (tick-font-size cfg)
   (defaults/number-separators cfg)))

(defn- pad-y-label
  "y-label-pad = label-offset + max(0, tick-text-width - 12) when a
   y-label is present; otherwise just the tick-text-width (so tick
   labels don't collide with the panel edge). Polar axes draw no tick
   labels, so their tick width is zero: the pad is the y-label's room
   where there is one, and zero where there is none.

   `:min-y-label-pad` in opts raises the result to at least that many
   drawing units. Two panels stacked in a composite have the same cell
   width, so equal y-label pads are what makes their drawing areas --
   and so their x scales -- line up. Each panel still gets at least the
   room its own labels need: this is a floor, never a ceiling, so it
   cannot clip a label.

   A panel whose `:y` tick labels are suppressed reserves no room for
   them, only for its `:y` title where it draws one. The cells of a
   matrix to the right of the first column draw no tick labels, and
   reserving the first column's width there narrowed every panel of a
   row whose column holds long category names."
  [scene cfg opts]
  (let [{:keys [coord-type y-label?]} scene
        angle (get cfg :y-tick-angle 0)
        w (y-tick-text-width scene cfg opts)
        ;; A rotated label reaches left of the axis by its width times
        ;; the cosine of the angle, plus its height times the sine.
        tick-w (cond (:suppress-y-ticks opts) 0.0
                     (zero? angle) w
                     :else (let [rad (Math/toRadians (double angle))]
                             (+ (* w (Math/abs (Math/cos rad)))
                                (* (double (tick-font-size cfg))
                                   (Math/abs (Math/sin rad))))))
        computed (if y-label?
                   (+ (double (:label-offset cfg))
                      (max 0.0 (- tick-w 12.0)))
                   tick-w)]
    (max computed (double (or (:min-y-label-pad opts) 0.0)))))

(defn- pad-strip-h [{:keys [has-col-strips?]} cfg]
  (if has-col-strips?
    (:strip-height cfg 16)
    0))

(defn- pad-strip-w [{:keys [has-row-strips? max-row-strip-chars]} cfg]
  (if has-row-strips?
    (let [strip-fsize (double (:strip-font-size cfg 11))
          text-w (* (double max-row-strip-chars) (/ strip-fsize 1.8))]
      (max 40.0 (+ text-w 12.0)))
    0.0))

(defn- resolved-legend-position
  "Effective legend position. Defaults to :right when a legend exists;
   collapses to :none when no legend is present."
  [{:keys [legend-present?]} cfg opts]
  (let [raw (or (:legend-position opts)
                (:legend-position cfg)
                :right)]
    (if (or (not legend-present?) (= raw :none))
      :none
      raw)))

(defn legend-font-size
  "Font size of a legend's entries and numbers, from `:legend-font-size`.
   Asked by the renderer, which draws the text, and by the layout, which
   reserves room for it."
  [cfg]
  (:legend-font-size cfg 10))

(defn legend-title-font-size
  "Font size of a legend's title: one larger than its entries."
  [cfg]
  (inc (legend-font-size cfg)))

(defn legend-scaled
  "`n`, a length chosen for legend text at the default
   `:legend-font-size` of 10, at the configured size. `n` is returned
   as it is at the default, so the default picture keeps its numbers."
  [cfg n]
  (let [fsize (legend-font-size cfg)]
    (if (== 10 fsize)
      n
      (* n (/ (double fsize) 10.0)))))

(defn legend-row-step
  "Distance from one row of a legend to the next: 16, or enough for a
   larger `:legend-font-size`."
  [cfg]
  (max 16 (+ 6 (legend-font-size cfg))))

(defn legend-title-room
  "Extra room between a legend's title and its first row, for a title
   drawn larger than the default: nothing at the default
   `:legend-font-size`."
  [cfg]
  (- (legend-row-step cfg) 16))

(defn legend-swatch-size
  "The side of a legend's swatch: `defaults/legend-swatch-size` at the
   default `:legend-font-size`, and as much larger as the text is, so a
   swatch keeps its size beside the words it marks."
  [cfg]
  (legend-scaled cfg defaults/legend-swatch-size))

(defn legend-swatch-drop
  "How far a swatch sits below the top of its row, so that it stays
   centred on text drawn larger than the default: nothing at the
   default `:legend-font-size`."
  [cfg]
  (/ (- (legend-font-size cfg) 10 (- (legend-swatch-size cfg) defaults/legend-swatch-size)) 2))

(def size-legend-swatch-length
  "How long a segment swatch is drawn, in drawing units. A width
   encoding varies the thickness of a fixed-length stroke, so the
   length stays constant down the column."
  20.0)

(defn size-legend-swatch-w
  "How wide the widest swatch in a size legend is.

   The range a size scale spans is the writer's to set, so a legend
   column is no longer the 16 drawing units the fixed 2-to-8 range
   always gave it: `{:range [3 20]}` draws a 40-wide circle, which
   overran both the row beneath it and the space the layout reserved."
  [size-legend]
  (let [max-mag (reduce max 0.0 (map :magnitude (:entries size-legend)))]
    (case (or (:swatch size-legend) :circle)
      :circle  (* 2 max-mag)
      :square  max-mag
      :segment size-legend-swatch-length)))

;; The room a top or bottom legend reserves above its rows, and the
;; least height of one row. Constants rather than configuration keys:
;; the renderer places the rows by `legend-row-step`, so a setting here
;; would move the reserved room and not the rows drawn in it.
(def ^:private legend-header-pad 20.0)
(def ^:private legend-entry-height 18.0)

(defn size-legend-row-h
  "How tall one row of a size legend is: the entry height, or the
   widest swatch where that is taller. Asked by the layout, which
   reserves the room, and by the renderer, which places the rows."
  [size-legend cfg]
  (let [row-h (max legend-entry-height
                   (+ 8.0 (legend-font-size cfg)))
        max-mag (reduce max 0.0 (map :magnitude (:entries size-legend)))]
    (max row-h (+ 2.0 (case (or (:swatch size-legend) :circle)
                        :circle (* 2 max-mag)
                        :square max-mag
                        :segment max-mag)))))

(def side-legend-gap
  "Space left between two legends stacked in a side column."
  10)

(defn side-legend-height
  "How far one legend reaches down a side column: its title row and its
   entries, the distance the next legend in the column starts below it.
   A gradient bar is a fixed 160 under its title."
  [kind l cfg]
  (let [step (legend-row-step cfg)]
    (case kind
      :color (if (= :continuous (:type l))
               (+ 160 (legend-title-room cfg))
               (+ step (* step (count (:entries l)))))
      :size (+ step (* (size-legend-row-h l cfg) (count (:entries l))))
      (:alpha :shape) (+ step (* step (count (:entries l)))))))

(defn- side-legend-needs
  "The width each kind of legend needs in a side column, by kind."
  [scene cfg]
  (let [;; Swatch + gap takes ~24px; estimate label font advance as
        ;; ~7px per char; leave ~8px right margin.
        char-px (legend-scaled cfg 7)
        chrome  (+ 24 (legend-swatch-size cfg))
        margin  8
        ;; The legend column itself starts this far past the panels
        ;; (`legend-x` in render/membrane.clj), so the reserved width
        ;; has to carry the gap as well as the content.
        gap     10
        ;; Each legend in the column is measured against its own
        ;; swatch, because each places its labels to the right of
        ;; that swatch rather than of a shared one. The size
        ;; legend's swatch column is as wide as its widest mark,
        ;; which the scale's range decides, so a wide range pushes
        ;; its numbers further right than any colour label goes.
        colour-need (+ chrome (* char-px (:legend-max-chars scene 0)))
        ;; These entries carry a value and no label, so the number is
        ;; formatted here exactly as the renderer formats it.
        value-chars (fn [l]
                      (reduce max 0 (map #(count (defaults/fmt-legend-number
                                                  (:value %) cfg))
                                         (:entries l))))
        text-need (fn [l swatch-w title-n]
                    (max (+ gap margin (* char-px title-n))
                         (+ gap swatch-w 6 margin (* char-px (value-chars l)))))]
    {:color colour-need
     :shape colour-need
     :size (if-let [sl (:size-legend scene)]
             (text-need sl (size-legend-swatch-w sl)
                        (:size-legend-title-chars scene 0))
             0)
     :alpha (if-let [al (:alpha-legend scene)]
              (text-need al (legend-swatch-size cfg)
                         (:alpha-legend-title-chars scene 0))
              0)}))

(defn side-legend-layout
  "Where the legends at the side of a plot are drawn, as
   `{:width w :columns [{:x dx :legends [{:kind k :dy dy} ...]} ...]}`:
   the legends present, in the order colour, size, alpha, shape, are
   stacked down a column, and one that would reach past `avail-h` starts
   the next column to the right. `:x` is a column's distance from the
   first column, `:dy` a legend's distance from the top of its column,
   and `:width` the room the columns take together.

   One answer for the layout, which reserves the width, and the
   renderer, which places each legend: with one column and a fixed
   ladder of offsets, a fourth legend on a short plot was drawn below
   the canvas with no message.

   Given `max-w`, columns are added only while they take at most that
   width together; past it the legends stay in one column, so a narrow
   plot keeps its panel rather than giving it to legends."
  ([scene cfg avail-h max-w]
   (let [split (side-legend-layout scene cfg avail-h)]
     (if (and (> (count (:columns split)) 1)
              (> (double (:width split)) (double max-w)))
       (side-legend-layout scene cfg Double/MAX_VALUE)
       split)))
  ([scene cfg avail-h]
   (let [legends (keep (fn [k] (when-let [l (get scene ({:color :legend :size :size-legend
                                                         :alpha :alpha-legend :shape :shape-legend} k))]
                                 (when (or (seq (:entries l)) (= :continuous (:type l)))
                                   [k l])))
                       [:color :size :alpha :shape])
         columns (reduce (fn [cols [kind l]]
                           (let [h (side-legend-height kind l cfg)
                                 col (peek cols)
                                 used (if-let [prev (peek col)]
                                        (+ (:dy prev) (:h prev) side-legend-gap)
                                        0.0)]
                             (if (and (seq col) (> (+ used h) (double avail-h)))
                               (conj cols [{:kind kind :dy 0.0 :h h}])
                               (conj (pop cols) (conj col {:kind kind :dy (double used) :h h})))))
                         [[]]
                         legends)
         needs (side-legend-needs scene cfg)
         base (:legend-width cfg 100)
         widths (mapv (fn [col] (reduce max base (map (comp needs :kind) col))) columns)]
     {:width (reduce + 0 widths)
      :columns (mapv (fn [col x] {:x (double x) :legends (mapv #(dissoc % :h) col)})
                     columns
                     (reductions + 0 widths))})))

(defn- pad-legend-w
  "Width reserved for a left- or right-positioned legend column, or for
   the columns `side-legend-layout` splits a tall stack of legends into.
   The base width from config (default 100) is extended when the
   longest legend label (title or category) exceeds what fits there,
   so long category names like 'tech.ml.dataset.dev' don't clip at
   the SVG right edge.

   `:min-legend-w` in opts raises the result to at least that many
   drawing units, the mirror of `:min-y-label-pad` on the other side of
   the panel. A cell with no legend still reserves the column, so a
   panel beside one that has a legend keeps the same drawing area."
  [legend-pos scene cfg opts side-layout]
  (max
   (double (or (:min-legend-w opts) 0.0))
   (if (#{:left :right} legend-pos)
     (if side-layout
       (:width side-layout)
       (let [needs (side-legend-needs scene cfg)]
         (max (:legend-width cfg 100) (:color needs) (:size needs) (:alpha needs))))
     0)))

(defn- pad-legend-h
  "Height reserved for top/bottom legends: `legend-header-pad` above
   the rows, and each row at least `legend-entry-height` tall."
  [legend-pos scene cfg]
  (if (#{:top :bottom} legend-pos)
    (let [{:keys [legend-entry-count legend-continuous? size-legend
                  size-legend-entry-count alpha-legend-entry-count
                  shape-row?]} scene
          header legend-header-pad
          row-h  (max legend-entry-height
                      (+ 8.0 (legend-font-size cfg)))
          size-row-h (if size-legend (size-legend-row-h size-legend cfg) row-h)]
      (+ header
         ;; A gradient laid across: the bar and the labels under it.
         (* row-h (if legend-continuous? 2 (max 1 legend-entry-count)))
         ;; A shape legend beside a colour legend, a size legend and
         ;; an alpha legend are each laid across in a row of their own
         ;; under that one; the size row is as tall as its largest
         ;; swatch.
         (if shape-row? row-h 0)
         (if (pos? size-legend-entry-count) size-row-h 0)
         (if (pos? alpha-legend-entry-count) row-h 0)))
    0.0))

(defn- end-label-reach
  "How far each end label of an axis reaches along the axis from its
   tick, before rotation: `[first-w last-w inset]` in drawing units,
   the largest over `domains`. `inset` is how far the end ticks sit
   inside the panel -- half a band on a categorical axis, estimated
   from `budget` (the plot's own size along the axis) since the panel
   size is not known yet, and nothing on a numeric one, whose end tick
   can sit at the edge."
  [domains scale-spec temporal budget spacing fsize separators]
  (let [empty-breaks? (let [b (:breaks scale-spec)] (and (sequential? b) (empty? b)))
        per (for [d domains
                  :when (and (sequential? d) (seq d) (not empty-breaks?))]
              (if (scale/categorical-domain? d)
                [(fmt-category-label-count (first d))
                 (fmt-category-label-count (last d))
                 (/ (* 0.7 (double budget)) (* 2.0 (count d)))]
                (let [labels (:labels (ticks-at-budget d scale-spec temporal
                                                       budget spacing separators))]
                  [(count (str (first labels))) (count (str (last labels))) 0.0])))
        w (fn [chars] (* (double fsize) 0.5 chars))]
    (if (seq per)
      [(w (reduce max (map first per)))
       (w (reduce max (map second per)))
       (reduce min (map #(nth % 2) per))]
      [0.0 0.0 0.0])))

(defn- end-label-overhang
  "Room a rotated tick label needs past the ends of the panel, along
   its axis: `{:left :right}` for x labels, `{:top :bottom}` for y.

   An x label turned by a negative angle hangs from its end down and to
   the left, so the first label reaches left by its width times the
   cosine; a positive angle hangs the last label to the right. A y label
   at 90 or -90 is centred on its tick and reaches half its width each
   way; at another angle it turns about its end, up for a positive angle
   and down for a negative one. Which category ends at the top depends
   on the axis, so both y ends are measured by the wider label.

   Each is less the inset of the end tick, and capped, as the room
   across the axis is, at 30% of the plot's size along it: past that
   the label is clipped at the canvas edge rather than the panel
   shrinking to nothing."
  [scene cfg opts]
  (let [fsize (double (tick-font-size cfg))
        seps (defaults/number-separators cfg)
        polar? (= :polar (:coord-type scene))
        xa (double (get cfg :x-tick-angle 0))
        ya (double (get cfg :y-tick-angle 0))
        past (fn [reach inset cap] (min cap (max 0.0 (- reach inset))))
        x (when-not (or polar? (zero? xa))
            (let [width (double (:width opts))
                  [fw lw inset] (end-label-reach (:panel-x-domains scene) (:x-scale-spec scene)
                                                 (:x-temporal scene)
                                                 (/ width (max 1 (:grid-cols scene 1)))
                                                 (:x-tick-spacing cfg) fsize seps)
                  cos (Math/abs (Math/cos (Math/toRadians xa)))]
              (if (neg? xa)
                {:left (past (* fw cos) inset (* 0.3 width))}
                {:right (past (* lw cos) inset (* 0.3 width))})))
        y (when-not (or polar? (zero? ya))
            (let [height (double (:height opts))
                  [fw lw inset] (end-label-reach (:panel-y-domains scene) (:y-scale-spec scene)
                                                 (:y-temporal scene)
                                                 (/ height (max 1 (:grid-rows scene 1)))
                                                 (:y-tick-spacing cfg) fsize seps)
                  w (max fw lw)
                  cap (* 0.3 height)]
              (cond
                (== 90.0 (Math/abs ya)) {:top (past (/ w 2.0) inset cap)
                                         :bottom (past (/ w 2.0) inset cap)}
                (pos? ya) {:top (past (* w (Math/abs (Math/sin (Math/toRadians ya)))) inset cap)}
                :else {:bottom (past (* w (Math/abs (Math/sin (Math/toRadians ya)))) inset cap)})))]
    (merge {:left 0.0 :right 0.0 :top 0.0 :bottom 0.0} x y)))

(defn- check-tick-angles!
  "A tick angle is a finite number of degrees. Anything else failed far
   from the option -- a string as a bare ClassCastException, NaN as a
   plot drawn in pieces with no message."
  [cfg]
  (doseq [k [:x-tick-angle :y-tick-angle]
          :let [v (get cfg k)]
          :when (and (some? v)
                     (not (and (number? v) (Double/isFinite (double v)))))]
    (throw (ex-info (str k " is " (pr-str v) ", and a tick angle is a finite"
                         " number of degrees, such as -45 or 90.")
                    {:key k :value v}))))

(defn compute-padding
  "Pure function from scene + cfg + opts to padding map. Depends only
   on: cfg, opts, and data-derived scene properties. Does NOT depend
   on panel-width or panel-height.

   The y-label-pad's tick-width input uses the user's `:height` as a
   pixel budget rather than the (unknown) real panel height. This is
   the key trick that breaks the `panel-width <-> y-label-pad` cycle."
  [scene cfg opts]
  (check-tick-angles! cfg)
  (let [legend-pos (resolved-legend-position scene cfg opts)
        legend-h (pad-legend-h legend-pos scene cfg)
        top-pad (if (= legend-pos :top) legend-h 0.0)
        bot-pad (if (= legend-pos :bottom) legend-h 0.0)
        ;; A rotated end label's reach past the panel is taken from the
        ;; pad already on that side: the left one holds the y labels,
        ;; the right one the legend column, the top one the title, the
        ;; bottom one the x labels. Nothing changes where nothing
        ;; overhangs, so an unrotated plot keeps its exact pads.
        {:keys [left right top bottom]} (end-label-overhang scene cfg opts)
        grow (fn [pad need] (if (> need (double pad)) need pad))
        title-pad (pad-title scene cfg)
        title-pad (if (pos? top) (+ title-pad top) title-pad)
        strip-h (pad-strip-h scene cfg)
        ;; The side legends start 20 below the strips
        ;; (`render/membrane.clj`, `base-y`) and have to end above the
        ;; bottom of the canvas.
        side-layout (when (= :right legend-pos)
                      (side-legend-layout scene cfg
                                          ;; With `:panel-height` and no `:height`, the
                                          ;; canvas grows to fit the panels and its height
                                          ;; is not known yet: no column is split off.
                                          (if (and (:panel-height opts) (not (:height opts)))
                                            Double/MAX_VALUE
                                            (- (double (:height opts 400))
                                             (+ (double title-pad) (double strip-h) 20.0)
                                             4.0))
                                          ;; At most a third of the plot's width.
                                          (/ (double (:width opts 600)) 3.0)))]
    {:title-pad          title-pad
     :subtitle-pad       (pad-subtitle scene cfg)
     :caption-pad        (pad-caption scene cfg)
     :x-label-pad        (grow (pad-x-label scene cfg opts) bottom)
     :y-label-pad        (grow (pad-y-label scene cfg opts) left)
     :strip-h            strip-h
     :strip-w            (pad-strip-w scene cfg)
     :legend-w           (grow (pad-legend-w legend-pos scene cfg opts side-layout) right)
     :legend-columns     (:columns side-layout)
     :legend-h           legend-h
     :legend-position    legend-pos
     :top-legend-pad     top-pad
     :bottom-legend-pad  bot-pad}))

;; ---- compute-dims ----

(defn- min-panel-size [cfg]
  (double (or (:min-panel-size cfg) (:min-panel-size defaults/defaults))))

(defn- overhead-parts
  "What the room around the panels is taken by, as a phrase: each part
   that takes any, by what it is, as \"38 for the y axis labels and 60
   for the legend\"."
  [parts]
  (let [parts (for [[v what] parts
                    :let [n (Math/round (double v))]
                    :when (pos? n)]
                (str n " for " what))]
    (if (next parts)
      (str (str/join ", " (butlast parts)) " and " (last parts))
      (first parts))))

(defn- too-small-error
  "The panels would be drawn smaller than `:min-panel-size`. Sizes are
   in drawing units, so the message names no unit, and the plot's width
   or height is quoted as a number rather than as an option the writer
   may not have set."
  [axis computed total horiz-overhead grid-n min-panel component-breakdown]
  (let [across? (= axis :panel-width)
        dim (if across? "width" "height")]
    (ex-info
     (str "Each panel would be " (Math/round (double computed)) " " (if across? "wide" "high")
          ", which is below the smallest panel size, " (Math/round (double min-panel))
          ". The plot's " dim ", "
          (Math/round (double total)) ", less " (Math/round (double horiz-overhead))
          " for its labels and legend"
          (when component-breakdown (str " (" component-breakdown ")"))
          ", leaves "
          (Math/round (double (- total horiz-overhead))) " for " grid-n " "
          (if across? (if (= 1 grid-n) "column" "columns") (if (= 1 grid-n) "row" "rows"))
          " of panels. Increase :" dim ", set :" (name axis) " directly, or lower"
          " :min-panel-size for a sparkline-sized plot.")
     ;; `:too-small` carries the parts of the message, for a caller that
     ;; knows more about where the plot's size came from -- a cell of an
     ;; arrangement is given its size (`compositor/cell-too-small`).
     {axis computed
      :too-small {:total total :overhead horiz-overhead :grid-n grid-n
                  :min-panel min-panel :breakdown component-breakdown}})))

(defn compute-dims
  "Derive panel-width, panel-height, total-width, total-height from
   the user's size intent and the computed padding.

   Precedence:
     1. Explicit `:panel-width` in opts: pins the panel width. The
        user's `:width` becomes the derived total (which can be
        smaller or larger than what they asked for). `:panel-height`
        is symmetric -- the two axes are independent.
     2. Otherwise `:width` and `:height` are the total SVG dimensions
        and apply to every layout type including SPLOMs. Panel
        dimensions are derived by subtracting layout overhead
        (labels, legend, facet strips, title, etc.) from the total
        and dividing by the grid size.

   SPLOMs with many variables may end up with very small panels at
   the default 600x400 total -- raise `:width` / `:height` or set
   `:panel-width` / `:panel-height` explicitly when that happens.

   Throws with a detailed error when the derived panel is smaller
   than `:min-panel-size` (cfg, default 20) -- the user gave more
   overhead budget than they left space for."
  [scene padding cfg opts]
  (let [{:keys [grid-rows grid-cols]} scene
        {:keys [title-pad subtitle-pad caption-pad x-label-pad y-label-pad
                strip-h strip-w legend-w legend-h
                top-legend-pad bottom-legend-pad]} padding

        width  (double (:width opts))
        height (double (:height opts))

        panel-width-opt  (:panel-width opts)
        panel-height-opt (:panel-height opts)

        horiz-overhead (+ y-label-pad strip-w legend-w)
        vert-overhead  (+ title-pad subtitle-pad top-legend-pad
                          strip-h x-label-pad caption-pad bottom-legend-pad)

        pw (cond
             panel-width-opt   (double panel-width-opt)
             :else             (/ (- width horiz-overhead) grid-cols))
        ph (cond
             panel-height-opt  (double panel-height-opt)
             :else             (/ (- height vert-overhead) grid-rows))

        min-panel (min-panel-size cfg)
        _ (when (< pw min-panel)
            (throw (too-small-error
                    :panel-width pw width horiz-overhead grid-cols min-panel
                    (overhead-parts [[y-label-pad "the y axis labels"]
                                     [strip-w "the strips"]
                                     [legend-w "the legend"]]))))
        _ (when (< ph min-panel)
            (throw (too-small-error
                    :panel-height ph height vert-overhead grid-rows min-panel
                    (overhead-parts [[title-pad "the title"]
                                     [subtitle-pad "the subtitle"]
                                     [(+ top-legend-pad bottom-legend-pad) "the legend"]
                                     [strip-h "the strips"]
                                     [x-label-pad "the x axis labels"]
                                     [caption-pad "the caption"]]))))

        ;; When :panel-width is pinned explicitly, the user's :width
        ;; becomes the derived total (horiz-overhead + grid * pw).
        ;; Otherwise :width is the total and we return it unchanged.
        total-w (if panel-width-opt
                  (+ horiz-overhead (* grid-cols pw))
                  width)
        total-h (if panel-height-opt
                  (+ vert-overhead (* grid-rows ph))
                  height)]
    {:pw pw :ph ph
     :total-w total-w :total-h total-h
     :horiz-overhead horiz-overhead
     :vert-overhead vert-overhead}))

;; ---- Axis titles in several lines ----

(defn title-lines
  "An axis title as the lines it is drawn in, given the length of the
   axis, `avail`, and the font size. A title that fits is one line. One
   that does not is broken after the commas that join the columns it
   names, each line holding as many as fit; a column name too long for
   a line of its own is broken at its spaces, and a word too long for a
   line ends in \"...\". At most four lines are drawn, the last ending
   in \"...\" where more would follow. The layout reserves room for these
   lines and the renderer draws them, from this one rule."
  [title fsize avail]
  (let [w #(text/text-width fsize %)
        avail (double avail)
        per-char (* (double fsize) text/char-advance)
        cut (fn [s] (str (subs s 0 (max 1 (min (count s) (- (long (/ avail per-char)) 3)))) "..."))
        ;; A trailing comma may stand past the end of the line.
        fits? (fn [s] (<= (w (str/replace s #",$" "")) avail))
        ;; Greedy filling: each piece joins the line before it where the
        ;; two fit together.
        fill (fn [pieces sep]
               (reduce (fn [lines piece]
                         (let [cur (peek lines)]
                           (if (and cur (fits? (str cur sep piece)))
                             (conj (pop lines) (str cur sep piece))
                             (conj lines piece))))
                       []
                       pieces))
        max-lines 4]
    (cond
      (nil? title) []
      (<= (w title) avail) [title]
      :else
      (let [parts (str/split title #", ")
            parts (conj (mapv #(str % ",") (pop parts)) (peek parts))
            lines (fill parts " ")
            lines (vec (mapcat (fn [line]
                                 (if (fits? line)
                                   [line]
                                   (mapv #(if (fits? %) % (cut %))
                                         (fill (str/split line #" ") " "))))
                               lines))]
        (if (> (count lines) max-lines)
          (conj (subvec lines 0 (dec max-lines))
                (let [l (nth lines (dec max-lines))]
                  (if (fits? (str l "...")) (str l "...") (cut l))))
          lines)))))

(defn title-line-height
  "The distance between the lines of an axis title."
  [cfg]
  (* 1.2 (double (:label-font-size cfg))))

(defn fit-axis-titles
  "`padding` with room below the panels for an `:x` title, and left of
   them for a `:y` title, broken into lines (`title-lines`), and the
   lines under `:x-label-lines` and `:y-label-lines`. A title has the
   length from its centre, the middle of the panels, to the nearer edge
   of the plot on either side -- a title that is drawn whole stays one
   line. The room taken for the lines shrinks the panels and moves
   that centre, so this is repeated until it settles. Where the panels do
   not fit at all, `padding` is returned as it is, for `compute-dims`
   to report."
  [scene padding cfg opts]
  (let [{:keys [grid-rows grid-cols x-label-text y-label-text]} scene
        fsize (:label-font-size cfg)
        lh (title-line-height cfg)]
    (loop [p padding
           k 0]
      (let [dims (try (compute-dims scene p cfg opts)
                      (catch clojure.lang.ExceptionInfo _ nil))]
        (if-not dims
          padding
          (let [;; A title is centred on the panels, and may run past
                ;; them as far as the edge of the plot: the room it has
                ;; is twice the distance from its centre to the nearer
                ;; edge.
                room (fn [centre total]
                       (- (* 2.0 (min (double centre) (- (double total) (double centre)))) 4.0))
                x-centre (+ (double (:y-label-pad p)) (/ (* grid-cols (double (:pw dims))) 2.0))
                y-centre (+ (double (:title-pad p 0)) (double (:top-legend-pad p 0))
                            (double (:strip-h p 0)) (/ (* grid-rows (double (:ph dims))) 2.0))
                xl (title-lines x-label-text fsize (room x-centre (:total-w dims)))
                yl (title-lines y-label-text fsize (room y-centre (:total-h dims)))
                extra (fn [lines] (* lh (max 0 (dec (count lines)))))
                ;; Added only where there is a line to make room for, so
                ;; a pad that needs none keeps its value and its type.
                grow (fn [p k lines]
                       (if (next lines) (update p k + (extra lines)) p))
                target (-> padding
                           (grow :x-label-pad xl)
                           (grow :y-label-pad yl))]
            (if (or (= target p) (>= k 3))
              (assoc target :x-label-lines xl :y-label-lines yl)
              (recur target (inc k)))))))))
