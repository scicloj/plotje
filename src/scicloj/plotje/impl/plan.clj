(ns scicloj.plotje.impl.plan
  "Draft-to-plan pipeline: domains, ticks, legends, layout, and grid inference.
   Takes draft maps (from pose/leaf->draft) and produces a Plan record
   with all geometry needed for rendering."
  (:require [wadogo.scale :as ws]
            [java-time.api :as jt]
            [tablecloth.api :as tc]
            [tech.v3.datatype :as dtype]
            [tech.v3.datatype.functional :as dfn]
            [tech.v3.datatype.casting :as casting]
            [clojure.string :as str]
            [scicloj.plotje.impl.coord :as coord]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.resolve :as resolve]
            [scicloj.plotje.impl.stat :as stat]
            [scicloj.plotje.impl.scale :as scale]
            [scicloj.plotje.impl.position :as position]
            [scicloj.plotje.impl.extract :as extract]
            [scicloj.plotje.impl.layout :as layout]
            [scicloj.plotje.impl.text :as text]
            [scicloj.plotje.impl.plan-schema :as ss]
            [scicloj.plotje.layer-type :as layer-type]))

;; ---- Domain Helpers ----

(defn- include-anchors
  "The values `:include` says an axis's domain has to reach, as a
   vector, or nil where it says nothing.

   `:domain` and `:include` are the two ways to speak about what an
   axis spans and they cannot both be written: a `:domain` replaces the
   data's extent outright and an `:include` adds to it, so a spec
   carrying both asks for two answers. They can arrive from different
   scopes -- scale settings accumulate key by key -- which is why the
   pair is reported here, where the merged spec is what is read, rather
   than at the call that wrote one of them.

   A categorical axis is ticked at its categories, and there is no
   extent between them for a number to extend. A log axis has no
   reading for zero, and extending towards one is what `:include` is
   for; `scale/pad-domain` refuses the domain that would result, and
   this says which setting asked for it.

   The written value's own shape -- a finite number, or a collection of
   them -- is checked at the call by `scale/validate-spec-options!`."
  [aesthetic spec numeric? temporal?]
  (when-let [written (:include spec)]
    (when (:domain spec)
      (throw (ex-info (str "pj/scale " aesthetic " sets both :domain "
                           (pr-str (:domain spec)) " and :include "
                           (pr-str written) ". A :domain says what the"
                           " axis spans and replaces the data's own"
                           " extent; an :include says what that extent"
                           " has to reach and adds to it. Take one off:"
                           " :domain to fix both ends, :include to keep"
                           " the end the data decides.")
                      {:aesthetic aesthetic :domain (:domain spec)
                       :include written})))
    (when-not numeric?
      (throw (ex-info (str "pj/scale " aesthetic " sets :include "
                           (pr-str written) " on a categorical axis,"
                           " which is ticked at its categories and has"
                           " no extent between them to extend. To choose"
                           " which categories are drawn and in what"
                           " order, write them as the :domain.")
                      {:aesthetic aesthetic :include written})))
    (when (= :log (:type spec))
      (throw (ex-info (str "pj/scale " aesthetic " sets :include "
                           (pr-str written) " beside a log scale. A log"
                           " scale has no reading for zero or for a"
                           " negative value, so it cannot be extended"
                           " towards one. Take one of the two off:"
                           " :include for an axis that reaches a value"
                           " the data does not, or the log scale for a"
                           " multiplicative one.")
                      {:aesthetic aesthetic :include written})))
    ;; Checked before it is converted. `resolve/temporal->epoch-ms` ends
    ;; in `(double v)`, so running it first turned `{:include "banana"}`
    ;; -- which `vec` reads as a sequence of characters -- into a bare
    ;; `Character cannot be cast to Number` naming neither the key nor
    ;; the axis.
    (let [raw (if (or (number? written) (resolve/temporal-value? written))
                [written]
                (vec written))]
      (when-not (and (seq raw)
                     (every? #(or (and (number? %) (Double/isFinite (double %)))
                                  (and temporal? (resolve/temporal-value? %)))
                             raw))
        (throw (ex-info (str "pj/scale " aesthetic " :include " (pr-str written)
                             " is not a finite number or a collection of"
                             " them, as " (pr-str 0) " and " (pr-str [0 100])
                             " are"
                             (if temporal?
                               ", nor a date or dates, as this axis reads them"
                               "")
                             "."
                             (when (and (sequential? written) (empty? written))
                               (str " It is empty, and an empty :include"
                                    " extends the domain to nothing."))
                             " It names the values the domain has to reach.")
                        {:aesthetic aesthetic :include written
                         :temporal? (boolean temporal?)})))
      (mapv (if temporal? resolve/temporal->epoch-ms identity) raw))))

(defn- whole-column?
  "True when every value in `col` is a whole number. An integer column
   is whole by its type and no value is read; a float column is read
   until the first value that is not, which on continuous data is
   usually the first."
  [col]
  (or (casting/integer-type? (dtype/elemwise-datatype col))
      (every? scale/whole-number? col)))

(defn- whole-axis-values?
  "True when the axis reads whole numbers: its extent is whole, and
   nothing it draws between the ends of that extent is fractional.

   Neither half alone is enough.

   The extent is not read off the domain, which arrives at the tick
   picker padded -- a whole 40 to 60 reaches it as 39 to 61 and a
   fractional 4.3 to 7.9 as 4.12 to 8.08, so neither can be told from
   the other there. It is read off the stat's own `:x-domain` or
   `:y-domain`, which is the extent before padding.

   The extent by itself would call a column of 1.0, 1.5 and 2.0 whole,
   and ticking that axis 1 and 2 leaves the middle mark with nothing to
   read it against. So the values are read as well, from the `:xs` and
   `:ys` of a stat result's `:points`.

   Not every stat reports its values there: a histogram reports `:bins`
   and a boxplot `:boxes`. Those axes are judged on their extent alone,
   which is what puts whole ticks on a count axis. The cost is that a
   boxplot of whole numbers is ticked at whole numbers even where a
   quartile falls between two -- a mark sitting between ticks rather
   than a mark drawn wrongly.

   A tile's stat widens its domain by half a step so the outer tiles
   are drawn whole, and reports the extent before that as
   `:x-data-extent` / `:y-data-extent`. The half-step is padding for
   this purpose, so that extent is read instead: a grid at 1 and 2 is
   ticked 1, 2 rather than 0.4, 0.6, ... 2.6. A bar at a numerical x
   widens its domain by half a bar each side and reports
   `:x-data-extent` for the same reason.

   A `:domain` the writer set is read too: it is where the axis ends,
   so a fractional one is a fractional axis whatever the data does.

   A stacked layer contributes its unstacked values, which is sound in
   the direction that matters -- a sum of whole numbers is whole, so
   this never calls a fractional axis whole. Where it misses, the axis
   is ticked as it always was."
  [stat-results extent-key points-key spec]
  (let [written (:domain spec)
        data-extent-key ({:x-domain :x-data-extent :y-domain :y-data-extent} extent-key)
        extents (for [sr stat-results
                      :let [d (or (get sr data-extent-key) (extent-key sr))]
                      :when (and (sequential? d) (= 2 (count d)) (number? (first d)))]
                  d)
        ;; Read by the first value rather than by the column's type: a
        ;; count comes back in an `:object` column holding whole
        ;; numbers, and a type test threw that away.
        cols (for [sr stat-results
                   g (:points sr)
                   :let [c (points-key g)]
                   :when (and (some? c) (pos? (count c)) (number? (first c)))]
               c)]
    (boolean (and (seq extents)
                  (every? scale/whole-number? (apply concat extents))
                  (every? whole-column? cols)
                  (or (not (sequential? written))
                      (every? scale/whole-number? written))))))

(defn- whole-aesthetic-values?
  "True when every value an aesthetic reads is a whole number.

   The legend's counterpart of `whole-axis-values?`, and it reads the
   column directly because an appearance aesthetic has no stat result
   of its own: the values it is drawn from are the column the mapping
   names. A `:domain` written for the aesthetic is read too, since that
   is what the legend spans.

   Without this, a column of 1, 2, 3, 4 gave an axis reading 1 2 3 4
   and a size legend beside it reading 1.0, 1.5, 2.0 and so on -- one
   column answered two ways in one picture."
  [draft-layers aesthetic spec]
  (let [written (:domain spec)
        cols (for [dl draft-layers
                   :let [col-name (get dl aesthetic)
                         c (when col-name (get (:data dl) col-name))]
                   :when (and (some? c) (pos? (count c)) (number? (first c)))]
               c)]
    (boolean (and (seq cols)
                  (every? whole-column? cols)
                  (or (not (sequential? written))
                      (every? scale/whole-number? written))))))

(defn- pad-domain-anchored
  "Pad a numeric domain, then put back whichever end an anchor value
   sits on.

   An anchor is a value the domain has to cover: zero for a mark drawn
   from a baseline, and whatever `:include` names. The end an anchor
   reaches is drawn exactly there rather than padded past it, which is
   why a bar chart's baseline sits on the panel edge -- padding below a
   baseline draws a gap the bars are measured from. The other end is
   padded as any domain is.

   One function because the two rules are one rule: `lay-bar` asked for
   zero through its mark and `:include` asks for it by name, and a
   stacked bar used to pad below the baseline its unstacked sibling sat
   on.

   `padding` nil answers the extent itself, reaching the anchors and
   not padded -- what a panel draws, before the panels sharing an axis
   are pooled (`draft->plan`)."
  [[raw-lo raw-hi] anchors scale-spec padding]
  (cond
    (nil? padding)
    [(reduce min raw-lo anchors) (reduce max raw-hi anchors)]

    (empty? anchors)
    (scale/pad-domain [raw-lo raw-hi] scale-spec padding)

    :else
    (let [raw-lo (double raw-lo)
          raw-hi (double raw-hi)
          a-lo (double (reduce min anchors))
          a-hi (double (reduce max anchors))
          lo (min raw-lo a-lo)
          hi (max raw-hi a-hi)
          [plo phi] (scale/pad-domain [lo hi] scale-spec padding)]
      [(if (<= a-lo raw-lo) a-lo plo)
       (if (>= a-hi raw-hi) a-hi phi)])))

(defn- parse-axis-domains
  "The domains contributed to one axis, parsed, with the numbers dropped
   where the axis is categorical.

   A contributed domain is either a numeric extent -- a low and a high
   -- or a list of categories, and one axis can receive both:
   `(pj/lay-label {:x 1.5 ...})` beside a categorical `:x` contributes
   a number where the bars contribute categories. The categories are
   what the axis is. A number beside them names a place among them
   (`scale/forward`) rather than a new category, so it is dropped here
   instead of merged, and a place past the ends of the axis is refused
   -- `scale/place-range` says where the ends are, and a value outside
   it would otherwise be scaled to somewhere off the panel and clipped
   away without a word.

   One reader for both axes. `collect-domain` asks it for x and
   `compute-global-y-domain` for y; each had its own copy of this
   parse, so `{:x 1.5}` and `{:y 1.5}` were answered differently -- x
   dropped the number and y added a fourth category ticked `1.5`.

   Returns a sequence of `{:vals :numeric?}`, which each caller reduces
   its own way. `aesthetic` names the axis for the refusal.

   Where the axis ends is decided by the categories the data holds. A
   `:domain` written with `pj/scale` orders them and does not add to
   them -- `order-by-domain` keeps the observed ones and drops the
   rest, since a mark carries the column's own value and has nothing to
   match a category no row has. Counting the written domain here let
   `{:x 4}` through beside a `:domain` of five names on three
   categories, and the label was drawn off the panel and clipped away
   -- the case this refusal exists for."
  [aesthetic domains]
  (let [parsed (keep (fn [d]
                       (when (seq d)
                         (let [numeric? (and (= 2 (count d)) (number? (first d)))]
                           {:vals (if numeric? (vec d) (mapv str d))
                            :numeric? numeric?})))
                     domains)]
    (if-not (> (count (distinct (map :numeric? parsed))) 1)
      parsed
      (let [categorical (remove :numeric? parsed)
            categories (distinct (mapcat :vals categorical))
            places (mapcat :vals (filter :numeric? parsed))]
        (scale/check-places "pj/plan" aesthetic categories places)
        categorical))))

(def ^:private zero-baseline-marks
  "Marks whose visual identity anchors at zero -- see
   `text/baseline-marks`, the one list the domain, the text fit and the
   text renderer all read."
  text/baseline-marks)

(defn- baseline-along-x?
  "Whether a plan layer draws a zero-baseline mark whose values run
   along `:x`: its `:y` axis holds the categories. Such a layer anchors
   the `:x` domain at zero, as an upright one anchors `:y`."
  [plan-layer]
  (boolean
   (and (zero-baseline-marks (:mark plan-layer))
        (let [yd (:y-domain plan-layer)
              xd (:x-domain plan-layer)]
          (and (seq yd) (not (number? (first yd)))
               (seq xd) (number? (first xd)))))))

(defn- shared-extent
  "The extent shared with this panel, where it is of the panel's own
   kind: a low and a high for a numeric axis, the categories for a
   categorical one. Nil otherwise, and the panel keeps its own."
  [shared numeric?]
  (when (and (seq shared)
             (= numeric? (boolean (and (= 2 (count shared)) (number? (first shared))))))
    shared))

(defn collect-domain
  "Collect and merge domains from stat results along axis-key.

   The parse and the categorical axis's reading of a number live in
   `parse-axis-domains`, which the y axis reads too.

   `padding` is the resolved `:domain-padding`. `temporal?` says the
   axis reads dates, which is what lets `:include` be written as one.

   `shared` is the extent `:share-scales` computed across the cells of
   a composite, or nil. It stands in for the extent this panel's own
   values give, and is then padded and anchored as that extent would
   be -- so a cell in a shared composite is padded exactly as it is
   alone, and every cell reaches the same padded domain because they
   start from the same shared extent. On a categorical axis it is the
   categories of every sharing cell, in the order the axis holds them,
   and this panel's own follow where it holds any other.

   `baseline` is the values a mark on this axis is measured from --
   `[0.0]` for bars drawn across, whose values run along `:x`
   (`baseline-along-x?`) -- or nil. The `:y` axis reads its own in
   `compute-global-y-domain`."
  ([stat-results axis-key scale-spec padding temporal?]
   (collect-domain stat-results axis-key scale-spec padding temporal? nil))
  ([stat-results axis-key scale-spec padding temporal? shared]
   (collect-domain stat-results axis-key scale-spec padding temporal? shared nil))
  ([stat-results axis-key scale-spec padding temporal? shared baseline]
   (let [aesthetic (if (= :x-domain axis-key) :x :y)
         parsed (parse-axis-domains aesthetic (map axis-key stat-results))]
     (if (empty? parsed)
       ;; A panel whose stats found nothing to draw -- a cell whose
       ;; categories are all missing -- takes the shared extent as it
       ;; stands, and has none of its own otherwise.
       (when (seq shared)
         (if (shared-extent shared true)
           (pad-domain-anchored shared
                                (concat baseline
                                        (include-anchors aesthetic scale-spec true temporal?))
                                scale-spec padding)
           (vec shared)))
       (let [vals (mapcat :vals parsed)
             numeric? (number? (first vals))
             ;; A baseline mark asks for zero through its mark;
             ;; `:include` asks for values by name. One rule, as in
             ;; `compute-global-y-domain`.
             anchors (concat (when numeric? baseline)
                             (include-anchors aesthetic scale-spec numeric? temporal?))]
         (if numeric?
           (pad-domain-anchored (or (shared-extent shared true)
                                    [(reduce min vals) (reduce max vals)])
                                anchors scale-spec padding)
           (distinct (concat (shared-extent shared false) vals))))))))

(defn compute-global-y-domain
  "Compute global y-domain from position-adjusted layers.
   Reads pre-computed :y0/:y1 from stacked layers. Extends domain to
   include 0 for marks that draw from a zero baseline (bar, area,
   lollipop) on linear scales. On log scales, baseline
   extension is skipped -- the lower bound is the smallest positive
   value the layers report -- because log scales have no zero.

   `padding` is the resolved `:domain-padding`. `temporal?` says the
   axis reads dates, for `:include`.

   `shared` is the extent `:share-scales` computed across the cells of
   a composite, or nil, and stands in for the extent this panel's own
   layers give -- see `collect-domain`. A `:fill` axis is left alone:
   it is normalized to 0 to 1 and reads no column extent at all.

   `shared-anchors` are the anchors of that share group: ends of the
   shared extent another cell keeps unpadded, such as a bar's zero.
   This panel keeps them unpadded too, so the cells reach one domain."
  ([plan-layers scale-spec padding temporal?]
   (compute-global-y-domain plan-layers scale-spec padding temporal? nil nil))
  ([plan-layers scale-spec padding temporal? shared]
   (compute-global-y-domain plan-layers scale-spec padding temporal? shared nil))
  ([plan-layers scale-spec padding temporal? shared shared-anchors]
   (let [fill-layers (filter #(= :fill (:position %)) plan-layers)
         stack-layers (filter #(= :stack (:position %)) plan-layers)
         log? (= :log (:type scale-spec))
        ;; What `:include` asks for, beside whatever the marks ask for.
        ;; Read once here so a categorical y or a `:domain` beside it is
        ;; reported whichever branch below answers.
         y-categorical? (and (seq plan-layers)
                             (let [d (some :y-domain plan-layers)]
                               (boolean (and d (seq d) (not (number? (first d)))))))
         wanted (concat (include-anchors :y scale-spec (not y-categorical?) temporal?)
                        (when-not y-categorical? shared-anchors))
        ;; A mark measured from zero whose values run along `:x` asks
        ;; for zero on that axis instead -- see `baseline-along-x?`.
         needs-zero? (and (not log?)
                          (some #(and (zero-baseline-marks (:mark %))
                                      (not (baseline-along-x? %))
                                      ;; A matrix diagonal stands on its
                                      ;; column's smallest value (`fit-diagonal`).
                                      (not (:baseline %)))
                                plan-layers))]
     (cond
      ;; Fill mode: normalized to [0, 1], which `:include` may still
      ;; widen -- a proportion axis asked to reach a value outside 0 to
      ;; 1 reaches it, rather than ignoring the request.
       (seq fill-layers)
       (pad-domain-anchored [0.0 1.0] wanted scale-spec 0.0)

      ;; Stack mode: read pre-computed y0/y1 values from adjusted layers
       (seq stack-layers)
       (let [;; Stacked rect: collect all y0 and y1 values
             rect-vals (for [l stack-layers
                             :when (:categories l)
                             g (:groups l)
                             {:keys [y0 y1]} (:counts g)
                             v [y0 y1]
                             :when v]
                         v)
            ;; Stacked bins: each bar's y0 and y1
             bin-vals (for [l stack-layers
                            :when (= :bar (:mark l))
                            g (:groups l)
                            {:keys [y0 y1]} (:bars g)
                            v [y0 y1]
                            :when v]
                        v)
            ;; Stacked area: all ys and y0s (already accumulated)
             area-vals (for [l stack-layers
                             :when (and (not (:categories l))
                                        (not= :bar (:mark l))
                                        (:groups l))
                             g (:groups l)
                             y (concat (:ys g) (or (:y0s g) []))]
                         y)
            ;; Other (non-stacked) layers: use their y-domain
             other-yd (mapcat (fn [l]
                                (when-not (#{:stack :fill} (:position l))
                                  (:y-domain l)))
                              plan-layers)
            ;; The stacked baseline is an anchor, not a value: zero is
            ;; where the stack is measured from, so it sits on the panel
            ;; edge as an unstacked bar's does, rather than being padded
            ;; past. Log scales have no zero -- skip it and rely on the
            ;; data's own positive values for the lower bound.
             baseline-anchors (if log? [] [0.0])
             anchors (concat baseline-anchors wanted)
             raw-vals (concat rect-vals bin-vals area-vals other-yd)
             all-vals (if log? (filter pos? raw-vals) raw-vals)]
         (if (seq all-vals)
           (let [lo (double (reduce min all-vals))
                 hi (double (reduce max all-vals))]
             (if (or (< lo hi) (seq anchors))
               (pad-domain-anchored (or (shared-extent shared true) [lo hi]) anchors scale-spec padding)
               [(if log? 1.0 0.0) (if log? 10.0 1.0)]))
           [(if log? 1.0 0.0) (if log? 10.0 1.0)]))

      ;; Normal: collect y-domains from layers. Through the same parse
      ;; the x axis reads, so a number written for a categorical y is a
      ;; place among the categories there too -- see `parse-axis-domains`.
       :else
       (let [vals (mapcat :vals (parse-axis-domains :y (keep :y-domain plan-layers)))]
         (when (seq vals)
           (if (number? (first vals))
             (let [raw-lo (reduce min vals)
                   raw-hi (reduce max vals)
                  ;; A baseline mark asks for zero through its mark;
                  ;; `:include` asks for values by name. One rule.
                   anchors (concat (if needs-zero? [0.0] []) wanted)]
               (pad-domain-anchored (or (shared-extent shared true) [raw-lo raw-hi])
                                    anchors scale-spec padding))
             (distinct (concat (shared-extent shared false) vals)))))))))

;; ---- Tick Computation ----

(def ^:private ms-per-second 1000)
(def ^:private ms-per-minute (* 60 ms-per-second))
(def ^:private ms-per-hour (* 60 ms-per-minute))
(def ^:private ms-per-day (* 24 ms-per-hour))

(def ^:private months-before-naming-the-year
  "How much of an axis a month-stepped tick may cover before its label
   names the year, in milliseconds -- about eleven months.

   Below it a reader takes the whole axis as one stretch of one year and
   the year is repetition; above it the axis reaches into another and
   the month alone no longer says which. ggplot2 4.0.0 turns over
   between a 301-day panel and a 368-day one; this sits between them."
  (* 335 24 60 60 1000))

(def ^:private months-before-iso-year-month
  "Where a month-stepped label stops naming its month first and reads as
   a year and a month -- `2020-01` in place of `Jan 2020` -- in
   milliseconds, about fifteen months.

   Past a year or so the year is what tells two ticks apart and belongs
   first, and the label reads as a date rather than as a month. ggplot2
   turns over between a 437-day panel and a 502-day one."
  (* 470 24 60 60 1000))

(def ^:private calendar-step-units
  "How long one step of each calendar unit lasts, at its shortest, in
   milliseconds -- coarsest unit first.

   A calendar unit is not a fixed length: a year is 365 days or 366, a
   month 28 through 31. The shortest is what a step has to reach to be
   that unit, so 1 January to 1 January is a year's step in a common
   year as well as a leap one, and 1 February to 1 March is a month's."
  [[:years   (* 365 ms-per-day)]
   [:months  (* 28 ms-per-day)]
   [:days    ms-per-day]
   [:hours   ms-per-hour]
   [:minutes ms-per-minute]
   [:seconds ms-per-second]])

(defn- tick-step-unit
  "The calendar unit `ticks` step by: the coarsest unit whose shortest
   step the smallest gap between two consecutive ticks reaches.

   The test is the gap between ticks, not the time of day they fall at.
   wadogo places a ten-day axis on ticks a day apart at 01:00, and an
   axis of a single day on ticks six hours apart; only the second is
   about the hour."
  [gap]
  (or (some (fn [[unit len]] (when (>= gap len) unit)) calendar-step-units)
      :millis))

(defn- fraction-digits
  "How many digits of a second write a step of `gap` milliseconds
   exactly: one for a step in tenths, two for hundredths, three
   otherwise.

   A step of 250 ms is a quarter of a second and needs two; 25 ms needs
   three. Asking only whether the ticks are far enough apart to tell
   apart gives one digit for both and prints a regular step as an
   irregular sequence."
  [gap]
  (cond (zero? (mod gap 100)) 1
        (zero? (mod gap 10))  2
        :else                 3))

(defn- tick-gap-ms
  "The smallest gap between two consecutive ticks, in milliseconds.

   Read twice: `tick-step-unit` names the calendar unit a step of this
   size is, and `tick-pattern` asks how much of a second a label has to
   spell to tell two ticks apart."
  [ticks]
  (->> ticks
       (partition 2 1)
       (map (fn [[s e]] (Math/abs (jt/time-between s e :millis))))
       (reduce min)))

(defn- tick-pattern
  "The date pattern that writes `unit`-stepped ticks running from
   `start` to `end`.

   A tick says which unit it stands for and what tells it apart from the
   others, and nothing finer: years a year apart are `1940`, `1950`;
   months within one year are `Jan`, `Apr`; months across two are
   `2020-01`, `2020-04`. Anything finer is noise the reader has to look
   past -- fifteen years of January firsts written `2001-01`, `2002-01`
   are told apart by four characters out of seven.

   wadogo's own formatter classifies a step of exactly one calendar unit
   as the next unit down, because it measures a year as 365 days and a
   month as 30 and asks for a step longer than that. `tick-step-unit`
   asks the calendar instead.

   A tick is read as a `TemporalAccessor` rather than a `LocalDateTime`:
   wadogo's tick generator hands back whatever type the domain was built
   from, so a `ZonedDateTime` column arrives here as one.

   Hour ticks take their weekday from how far the axis runs rather than
   from which calendar day its ends fall on. An axis of eleven hours
   running from an afternoon into the small hours crosses a day
   boundary without any clock time coming round twice, and reads as
   17:00 through 02:00, which is how ggplot2 4.0.0 reads it too. One
   running over three days repeats every hour it draws, and each needs
   its weekday; ggplot2 answers that span by stepping in days and
   labelling the date instead, so the two diverge there."
  [unit start end axis-span gap]
  (let [same? (fn [^java.time.temporal.ChronoField field]
                (let [read (fn [^java.time.temporal.TemporalAccessor t]
                             (when (.isSupported t field) (.getLong t field)))
                      a (read start)
                      b (read end)]
                  (and a b (= a b))))
        span         (Math/abs (jt/time-between start end :millis))
        ;; Read by the day pattern; the month pattern asks the axis
        ;; span instead.
        same-year?   (same? java.time.temporal.ChronoField/YEAR)
        same-month?  (and same-year? (same? java.time.temporal.ChronoField/MONTH_OF_YEAR))
        same-day?    (and same-month? (same? java.time.temporal.ChronoField/DAY_OF_MONTH))
        same-hour?   (and same-day? (same? java.time.temporal.ChronoField/HOUR_OF_DAY))
        same-minute? (and same-hour? (same? java.time.temporal.ChronoField/MINUTE_OF_HOUR))]
    (case unit
      :years   "y"
      ;; Month ticks name their year once the axis covers about one, as
      ;; ggplot2's do -- measured, 4.0.0: a panel spanning 301 days is
      ;; labelled `Oct Jan Apr Jul Oct`, one spanning 368 days
      ;; `Oct 2019 Jan 2020 ... Jan 2021`, and one spanning 502 days
      ;; `2019-07 2020-01 ...`. The test is the axis rather than the
      ;; ticks: a year of month starts is ticked January to November,
      ;; every tick inside 2020, and naming no year left the reader
      ;; nothing on the picture to say which year it was.
      :months  (condp > (or axis-span 0)
                 months-before-naming-the-year  "MMM"
                 months-before-iso-year-month   "MMM y"
                 "y-MM")
      :days    (if same-year? "MMM-dd" "y-MM-dd")
      :hours   (if (< span ms-per-day) "HH:mm" "E HH:mm")
      :minutes "HH:mm"
      :seconds (if same-minute? "ss" "HH:mm:ss")
      ;; A fraction of a second is spelled to the precision its own step
      ;; needs -- the fewest digits that write the step exactly, as
      ;; `tick-step-unit` reads the same gap to name the unit.
      ;;
      ;; Fixed at tenths, ticks 62 ms apart read 0, 0, 1, 1, 2, 3, 3, 4,
      ;; 4: nine ticks and five labels. Choosing the digits by how far
      ;; apart the ticks are is not enough either -- a 250 ms step is
      ;; far enough apart for one digit and rounds to 00.0, 00.2, 00.5,
      ;; 00.7, which reads as an irregular sequence of a regular step.
      ;;
      ;; The seconds stay on the label whether or not the axis crosses
      ;; one: a bare 0, 1, 2 does not say what it counts.
      :millis  (str "ss." (apply str (repeat (fraction-digits gap) \S))))))

(def ^:private tick-formatter
  "A `DateTimeFormatter` for a pattern, with the locale pinned so one
   dataset's axis reads the same wherever it is drawn."
  (memoize (fn [pattern]
             (java.time.format.DateTimeFormatter/ofPattern
              pattern java.util.Locale/ENGLISH))))

(defn- axis-span-ms
  "How much time the axis covers, in milliseconds, from its domain.

   The domain rather than the ticks, because that is what the reader
   sees: a year of month starts is ticked January to November, and
   asking the ticks would call that eleven months."
  [[lo hi]]
  (when (and (number? lo) (number? hi))
    (Math/abs (- (double hi) (double lo)))))

(defn- format-temporal-ticks
  "Label temporal ticks -- given as `LocalDateTime` -- at the granularity
   of the calendar unit they step by.

   A single tick has no step to read, so it is written out in full.
   Both the automatic ticks and a user's `:breaks` come through here, so
   an axis cannot spell a date two ways."
  [ts axis-span]
  (if (< (count ts) 2)
    (mapv resolve/format-local-date-time ts)
    (let [gap (tick-gap-ms ts)
          pattern (tick-pattern (tick-step-unit gap) (first ts) (last ts) axis-span gap)
          fmt (tick-formatter pattern)]
      (mapv #(.format ^java.time.format.DateTimeFormatter fmt
                      ^java.time.temporal.TemporalAccessor %)
            ts))))

(defn- merge-temporal-extents
  "Merge temporal extents from multiple draft layers into a single [min max] pair."
  [extents]
  (let [extents (remove nil? extents)]
    (when (seq extents)
      [(apply jt/min (map first extents))
       (apply jt/max (map second extents))])))

(defn- written-temporal-extent
  "The extent the rules and bands among `resolved-draft-layers` write on
   `axis`, as the `LocalDateTime` pair the tick generators read, or nil
   where none of them writes a value there.

   Takes the layers that inform the axis, not every layer on the panel:
   a layer in a drawing-space frame writes drawing units, and reading
   those as dates put a 2024 axis's labels between 1975 and 2020. The
   caller applies the same `x-informs?` test the axis domain applies.

   A rule's intercept is coerced to epoch milliseconds at the API, so
   by the time a draft layer exists nothing distinguishes a date from a
   number. The axis is temporal only where a column made it so, which
   is what `column-extents` reports, so this reads the written values
   back as dates only when that column extent is there to join.

   The axis domain already covers a written value -- that is what
   `stat/written-extent` gives it -- and a temporal axis picks its
   ticks over the extent rather than over the domain. Without this the
   two disagreed: a rule at December on two months of data stretched
   the axis across a year and left the ticks on January and February,
   so five sixths of the axis carried no label."
  [resolved-draft-layers axis column-extents]
  (when (seq (remove nil? column-extents))
    (let [written (mapcat #(resolve/written-values % axis) resolved-draft-layers)]
      (when (seq written)
        (let [dates (map resolve/epoch-ms->local-date-time written)]
          [(apply jt/min dates) (apply jt/max dates)])))))

(defn- warn-out-of-range-breaks!
  "When user-supplied :breaks include values outside the [lo hi]
   numeric domain, the corresponding ticks render off-panel and the
   chart appears unlabelled. Print a warning naming the offending
   values and suggesting :domain (which extends the axis range) for
   users who meant to broaden the visible scale rather than pin
   tick locations only. Strict mode upgrades to ex-info.

   A domain may be written high to low, `[6 -1]`, to draw the axis
   reversed; a break inside it is inside whichever end is written
   first."
  [breaks domain]
  (let [[a b] domain]
    (when (and (number? a) (number? b))
      (let [lo (min a b)
            hi (max a b)
            out-of-range (vec (filter #(or (< (double %) (double lo))
                                           (> (double %) (double hi)))
                                      breaks))]
        (when (seq out-of-range)
          (let [strict-val (:strict (defaults/config))
                msg (str "pj/scale :breaks " (vec breaks)
                         " include value(s) " out-of-range
                         " outside the data domain [" (double lo) " " (double hi)
                         "]. Out-of-range tick(s) render off the panel."
                         " To extend the axis to encompass these values,"
                         " set :domain explicitly (e.g. {:domain [lo hi]}).")]
            (when-not (or (nil? strict-val) (boolean? strict-val))
              (throw (ex-info (str ":strict config value must be true or false, got: "
                                   (pr-str strict-val))
                              {:value strict-val})))
            (if strict-val
              (throw (ex-info msg
                              {:caller "pj/plan"
                               :breaks (vec breaks)
                               :domain [lo hi]
                               :out-of-range out-of-range}))
              (println (str "Warning: " msg)))))))))


(defn- warn-unknown-categorical-breaks!
  "When user-supplied :breaks on a categorical axis include values that
   are not among the categories, those ticks have nowhere to render.
   Print a warning naming the offending values (breaks are matched to
   categories by their displayed label). Strict mode upgrades to ex-info."
  [unknown domain]
  (when (seq unknown)
    (let [strict-val (:strict (defaults/config))
          shown (vec (take 12 (map defaults/fmt-category-label domain)))
          msg (str "pj/scale :breaks " (vec unknown)
                   " include value(s) not among the axis categories "
                   shown (when (> (count domain) 12) " ...")
                   ". Those ticks are dropped. Breaks select which categories"
                   " get a tick and are matched by their displayed label.")]
      (when-not (or (nil? strict-val) (boolean? strict-val))
        (throw (ex-info (str ":strict config value must be true or false, got: "
                             (pr-str strict-val))
                        {:value strict-val})))
      (if strict-val
        (throw (ex-info msg
                        {:caller "pj/plan"
                         :unknown (vec unknown)
                         :categories (vec domain)}))
        (println (str "Warning: " msg))))))

(defn- warn-categorical-tick-spacing!
  "Warn when a scale spec asks a categorical axis for a tick spacing.

   A numeric axis chooses its ticks, and a spacing tells that choice
   about how much room a tick should have. A categorical axis has no such
   choice to steer -- its ticks are its categories -- so `:n-ticks` is
   what thins them. Written in a spec the key would otherwise do
   nothing, which is the reading this release exists to remove; the
   plot option of the same name is left alone, since it steers
   whichever axes on the plot are numeric."
  [scale-spec]
  (when (contains? scale-spec :tick-spacing)
    (println (str "Warning: :tick-spacing " (pr-str (:tick-spacing scale-spec))
                  " on a categorical axis places no ticks. The ticks of a"
                  " categorical axis are its categories; :n-ticks thins"
                  " them to about that many, and :breaks names the ones"
                  " to keep."))))

(defn- labels-fit?
  "Whether tick `labels`, laid side by side with a gap after each, fit
   across `width` drawing units -- or, where `stacked?`, one above
   another as on a `:y` axis, each taking the font size and a gap. Fewer
   than two labels always fit.

   One measure for a date axis choosing how many ticks to draw and a
   numeric axis choosing whether to add ticks to one it was given
   (`scale/at-least-two-ticks`). The font size is read from the
   effective config rather than passed in, which is what
   `layout/tick-font-size` does, and the gap is a margin over an
   estimate -- this decides how many ticks to draw, not where to draw
   them, so being a character out changes nothing."
  [labels width stacked?]
  (let [font-size (get-in (defaults/config) [:theme :font-size]
                          (get-in defaults/defaults [:theme :font-size]))
        gap 6.0]
    (or (< (count labels) 2)
        (<= (->> labels
                 (map #(+ gap (if stacked?
                                (double font-size)
                                (text/text-width font-size (str %)))))
                 (reduce + 0.0))
            (double width)))))

(defn- temporal-ticks-that-fit
  "The most detailed set of date ticks whose labels fit across `width`.

   A tick count comes from `:tick-spacing`, which reserves the same room
   per tick whatever the labels say. That works on a numeric axis, where
   `11` is a couple of characters, and fails on a date axis, where one
   tick can be `Mar 2023` or `2024-01-01`. Measured 2026-09-09 on twelve
   monthly dates: a 700-wide plot asked for twelve ticks whose labels
   need about 660 units in 640 of room, and a 1200-wide one stepped down
   to a fortnightly step and drew twenty-four `2024-01-01` labels needing
   about 1600 in 1140.

   `pick` is called with a count and answers `[ticks labels]`. It is
   called with progressively smaller counts until the labels fit or the
   count reaches two, and the first fitting answer is returned. Asking
   for fewer date ticks moves to a coarser calendar step, whose labels
   are the same length or shorter -- months to quarters keeps `Apr 2023`,
   fortnights to months drops `2024-01-01` to `Jan 2024` -- so the search
   terminates and never trades a long label for a longer one.

   Two ticks are returned even where they do not fit: an axis has to be
   labelled, and a label running past the panel is a smaller lie than an
   axis with nothing on it. `labels-fit?` is the measure."
  [pick n width stacked?]
  (let [fits? #(labels-fit? % width stacked?)]
    (loop [n (long n)]
      (let [[ticks labels :as answer] (pick n)]
        (cond
          (fits? labels) answer
          (<= n 2) answer
          ;; Step down rather than decrement: a calendar step is coarser
          ;; by a factor, so walking one tick at a time would call `pick`
          ;; twenty times to cross from fortnights to quarters and answer
          ;; the same three times over.
          :else (recur (max 2 (long (Math/floor (* 0.7 n))))))))))

(defn compute-ticks
  "Compute tick values and labels for a domain+pixel range, using wadogo transiently.
   When temporal-extent is provided (a [min max] pair of temporal objects),
   uses wadogo :datetime scale for calendar-aware ticks and formatting.
   When `scale-spec` contains `:breaks` (a vector of numbers), those
   exact values are used as ticks instead of the auto-computed ones
   -- ggplot2's `scale_*_continuous(breaks = ...)` equivalent. When
   `scale-spec` also contains `:tick-labels` (a vector of strings), those
   replace the auto-formatted labels at the corresponding break
   positions.

   `whole?` says whether every value the domain came from is a whole
   number. It cannot be read off the domain, which arrives padded: a
   whole 40 to 60 reaches here as 39 to 61. A numeric axis whose values
   are whole is ticked at whole numbers rather than at the halves
   wadogo picks when the span is small and the count asked for is not.

   On a categorical axis, `:breaks` selects which categories get a tick
   (ggplot2's discrete `breaks`): each break is matched to a category by
   its displayed label, unmatched breaks are dropped with a warning, and
   `:tick-labels` relabels the kept ticks. Explicit `:breaks` take precedence
   over `:n-ticks` -- when both are given, the exact breaks win and no
   thinning is applied."
  ([domain pixel-range scale-spec spacing]
   (compute-ticks domain pixel-range scale-spec spacing nil nil false))
  ([domain pixel-range scale-spec spacing temporal-extent]
   (compute-ticks domain pixel-range scale-spec spacing temporal-extent nil false))
  ([domain pixel-range scale-spec spacing temporal-extent separators]
   (compute-ticks domain pixel-range scale-spec spacing temporal-extent separators false))
  ([domain pixel-range scale-spec spacing temporal-extent separators whole?]
   (compute-ticks domain pixel-range scale-spec spacing temporal-extent separators whole? false))
  ([domain pixel-range scale-spec spacing temporal-extent separators whole? stacked?]
   (if (scale/categorical-domain? domain)
     (let [user-breaks (:breaks scale-spec)
           user-labels (:tick-labels scale-spec)]
       ;; An empty `:breaks` asks for no ticks, and the match below
       ;; keeps none, as ggplot2's `breaks = NULL` does.
       (if (and user-breaks (sequential? user-breaks))
         ;; Explicit category subset -- :breaks wins over :n-ticks. Match
         ;; each break to a category by displayed label, keep them in the
         ;; user's order, and relabel with :tick-labels when given.
         (let [display->cat (into {} (map (juxt defaults/fmt-category-label identity)
                                          domain))
               break-labels (if (and user-labels (sequential? user-labels))
                              (mapv str user-labels)
                              (mapv defaults/fmt-category-label user-breaks))
               matched? (fn [b] (contains? display->cat (defaults/fmt-category-label b)))
               pairs (map vector user-breaks break-labels)]
           (warn-unknown-categorical-breaks! (remove matched? user-breaks) domain)
           (let [kept (filter (fn [[b _]] (matched? b)) pairs)]
             {:values (mapv (fn [[b _]] (display->cat (defaults/fmt-category-label b))) kept)
              :labels (mapv second kept)
              :categorical? true}))
         (let [s (scale/make-scale domain pixel-range scale-spec)
               ;; The ticks of a categorical axis are its categories,
               ;; and `:n-ticks` thins them. A tick spacing steers the
               ;; algorithm that picks numeric ticks, and there is no
               ;; such algorithm here -- see `warn-categorical-tick-spacing!`.
               ticks (if-let [n (:n-ticks scale-spec)]
                       (ws/ticks s n)
                       (ws/ticks s))]
           (warn-categorical-tick-spacing! scale-spec)
           {:values (vec ticks)
            :labels (mapv defaults/fmt-category-label ticks)
            :categorical? true})))
     (let [n (scale/tick-count (Math/abs (double (- (second pixel-range) (first pixel-range))))
                               scale-spec spacing)
           log? (= :log (:type scale-spec))
           user-breaks (:breaks scale-spec)
           user-labels (:tick-labels scale-spec)]
       (cond
         ;; An empty `:breaks` asks for an axis with no ticks, as
         ;; ggplot2's `breaks = NULL` does. It is the one way to hide
         ;; them, and the automatic ticks it gave before said nothing.
         (and (sequential? user-breaks) (empty? user-breaks))
         {:values [] :labels [] :categorical? false}

         ;; User-supplied breaks override everything -- use the exact values
         ;; they asked for. Labels come from user-supplied :tick-labels when
         ;; provided, otherwise from the same format the scale uses.
         (and user-breaks (sequential? user-breaks) (seq user-breaks))
         ;; A temporal axis holds epoch-ms, so breaks written as dates are
         ;; converted the way the domain was. Given the dates straight
         ;; through, the tick values stayed LocalDate objects and the
         ;; out-of-range check died on `LocalDate cannot be cast to
         ;; Number` -- naming neither :breaks nor the axis.
         (let [vs (if temporal-extent
                    (mapv resolve/temporal->epoch-ms user-breaks)
                    (vec user-breaks))
               _ (when-not temporal-extent
                   (scale/check-numeric-breaks! vs))
               _ (warn-out-of-range-breaks! vs domain)
               labels (cond
                        (and user-labels (sequential? user-labels))
                        (mapv str user-labels)
                        temporal-extent
                        (format-temporal-ticks
                         (mapv resolve/epoch-ms->local-date-time vs)
                         (axis-span-ms domain))
                        log?
                        (vec (scale/format-log-ticks vs))
                        :else
                        (let [s (scale/make-scale domain pixel-range scale-spec)]
                          (vec (scale/format-ticks s vs separators))))]
           {:values vs :labels labels :categorical? false})

         temporal-extent
         ;; Temporal: use wadogo :datetime scale for calendar-aware ticks.
         ;;
         ;; Over the domain where the writer widened it, and over the
         ;; data's own extent otherwise. A `:domain` says what the axis
         ;; spans, and ticking the data's extent instead labelled only
         ;; the part of the axis the data covers: a domain of a whole
         ;; year around three months of data carried ticks from March to
         ;; August and left both ends bare. `:include` reads the same
         ;; way for the same reason -- it moves an end of the axis, so
         ;; the ticks have to reach the end it moved, and five months of
         ;; data given `{:include 0}` carried six labels piled on each
         ;; other at the right edge of an axis running back to 1970.
         ;;
         ;; The data-derived case keeps reading the extent rather than
         ;; the domain because the domain has been padded by then, and
         ;; calendar ticks are picked over the span the data covers.
         (let [ext (if (or (:domain scale-spec) (:include scale-spec))
                     (mapv resolve/epoch-ms->local-date-time domain)
                     temporal-extent)]
           (if (= (first ext) (second ext))
           ;; Single-value temporal domain: one tick at the single value,
           ;; written by the same formatter the rest of the axis uses so
           ;; a date that began life as a `LocalDate` reads back as one.
           ;;
           ;; The tick is placed at the value, not at `(first domain)`.
           ;; A domain of one date is padded like any other -- by a
           ;; fraction of the epoch-millisecond number, which is years
           ;; wide -- so reading the low end put the tick at the left
           ;; edge of the panel, labelled with a date two and a half
           ;; years to its right, while the mark sat in the middle.
             {:values [(resolve/temporal->epoch-ms (first ext))]
              :labels (format-temporal-ticks [(first ext)] (axis-span-ms domain))
              :categorical? false}
             (let [dt-scale (ws/scale :datetime {:domain ext :range [0.0 1.0]})
                   pick (fn [n]
                          (let [ts (vec (or (scale/date-ticks (first ext) (second ext) n)
                                            (ws/ticks dt-scale n)))]
                            [ts (format-temporal-ticks ts (axis-span-ms domain))]))
                   [dt-ticks labels] (temporal-ticks-that-fit
                                      pick n
                                      (Math/abs (double (- (second pixel-range)
                                                           (first pixel-range))))
                                      stacked?)
                   values (mapv resolve/temporal->epoch-ms dt-ticks)]
               {:values values :labels labels :categorical? false})))

         log?
         ;; Log: the 1-2-5 breaks inside the domain, or ticks across the
         ;; domain itself where fewer than two are -- `scale/log-ticks-drawn`
         ;; states that rule for the axis and for both legends.
         (let [{:keys [values nice?]} (scale/log-ticks-drawn domain n whole?)
               labels (if nice?
                        ;; The fallback values are not 1-2-5 breaks, and
                        ;; `format-log-ticks` reads its decimals off each
                        ;; value's own magnitude: it wrote 0.006, 0.0065,
                        ;; 0.007 as 0.006, 0.007, 0.007.
                        (scale/format-ticks (scale/make-scale domain pixel-range scale-spec)
                                            values separators)
                        (scale/format-log-ticks values))]
           {:values (vec values) :labels (vec labels) :categorical? false})

         :else
         ;; Linear: wadogo, or whole numbers where the values the axis
         ;; reads are whole -- `scale/linear-ticks` states the rule for
         ;; this path and for `layout/ticks-at-budget`.
         (let [s (scale/make-scale domain pixel-range scale-spec)
               width (Math/abs (double (- (second pixel-range)
                                          (first pixel-range))))
               ticks (scale/linear-ticks s n whole?
                                         #(labels-fit? (scale/format-ticks s % separators)
                                                       width stacked?))
               labels (scale/format-ticks s ticks separators)]
           {:values (vec ticks) :labels (vec labels) :categorical? false}))))))

;; ---- Per-Panel Resolution ----

(def ^:private channel->scale-keyword
  "Channel keyword to the resolved-layer key holding its scale spec.
   The same table `pj/scale` writes through, minus `:shape`, whose
   scale carries symbols rather than a `:type` this function reads."
  (dissoc defaults/channel->scale-key :shape))

(defn- log-scaled-cols
  "Return [[channel column-name] ...] for every channel in `rv` whose
   scale is {:type :log} and whose data column reference resolves to a
   keyword in the dataset."
  [rv]
  (vec
   (for [[ch scale-key] channel->scale-keyword
         :let [col (get rv ch)]
         :when (and (= :log (:type (get rv scale-key)))
                    (keyword? col))]
     [ch col])))

(defn- filter-log-nonpositive
  "Filter rows with non-positive values on log-scaled channels.
   When any of :x-scale / :y-scale / :size-scale / :alpha-scale /
   :fill-scale / :color-scale is {:type :log}, removes rows where the
   corresponding column has values <= 0 and prints a warning. Reports
   an error where the column's Plotje column type is not numerical
   (`resolve/column-type`, so a `:decimal` column is read as numbers
   here as everywhere else, and a written `:x-type :categorical` is
   read as categories).
   Returns the resolved draft layer with filtered :data."
  [rv]
  (let [ds (:data rv)]
    (if-not (tc/dataset? ds)
      rv
      (let [pairs (filter (fn [[_ col]] (ds col)) (log-scaled-cols rv))
            _ (doseq [[ch col] pairs
                      :let [t (resolve/column-type ds rv ch)]]
                (when-not (= :numerical t)
                  (throw (ex-info (str "Log scale on " ch " requires a numerical column, but "
                                       (if (resolve/no-values? ds col)
                                         (str col " " (resolve/column-phrase ds col))
                                         (str "the Plotje column type of " col " is "
                                              (some-> t name)))
                                       ".")
                                  {:channel ch :column col :column-type t
                                   :type (dtype/elemwise-datatype (ds col))}))))
            ;; A `:decimal` column holds BigDecimal values, which `dfn/>`
            ;; does not compare; read it through a `:float64` view.
            positive? (fn [c]
                        (dfn/> (if (casting/numeric-type? (dtype/elemwise-datatype c))
                                 c
                                 (dtype/elemwise-cast c :float64))
                               0))
            n-before (tc/row-count ds)
            ds (reduce (fn [ds [_ col]]
                         (tc/select-rows ds (positive? (ds col))))
                       ds
                       pairs)
            n-after (tc/row-count ds)
            removed (- n-before n-after)]
        (when (pos? removed)
          (let [where (str/join " and " (map (fn [[_ col]] (str col)) pairs))]
            (defaults/report-removed-rows!
             removed
             (str "containing non-positive values (log scale on " where ")"))))
        (if (pos? removed)
          (assoc rv :data ds)
          rv)))))

(defn- numeric-col-ref
  "If the value at `k` in resolved draft layer `rv` is a column ref that
   exists in `ds`, is read as numerical (`resolve/column-type`, so a
   written `:x-type :categorical` or `:color-type :categorical` is read
   here as the plan reads it) and has a numeric dtype, return the
   resolved column name; else nil. The dtype is asked too because the
   caller reads the column with `dfn/finite?`."
  [rv ds k]
  (let [v (get rv k)]
    (when (and v (resolve/column-ref? v))
      (let [col (resolve/resolve-col-name ds v)]
        (when (and col (ds col)
                   (= :numerical (resolve/column-type ds rv k))
                   (casting/numeric-type? (dtype/elemwise-datatype (ds col))))
          col)))))

(defn- aesthetic-col
  "Look up an aesthetic column from a resolved draft layer's :data.
   Returns nil when the draft-layer has no :data, no value at `k`, or
   the column name does not literally match a dataset column."
  [draft-layer k]
  (let [ds (:data draft-layer)
        col-name (get draft-layer k)]
    (when (and ds col-name)
      (get ds col-name))))

(defn- filter-infinities
  "Filter rows containing non-finite values on numeric x/y and numeric
   aesthetic columns (color/size/alpha/ymin/ymax/fill). Removes rows where
   any of these columns contain nil, NaN, Inf, or -Inf and prints an
   appropriate warning. Non-numeric and non-referenced columns are skipped.
   Returns the resolved draft layer with filtered :data."
  [rv]
  (let [ds (:data rv)]
    (if-not (tc/dataset? ds)
      rv
      (let [numeric-cols (distinct
                          (keep #(numeric-col-ref rv ds %)
                                defaults/numeric-aesthetic-keys))
            n-before (tc/row-count ds)
            ;; First pass: drop missing (nil)
            ds (if (seq numeric-cols)
                 (tc/drop-missing ds numeric-cols)
                 ds)
            n-after-missing (tc/row-count ds)
            n-missing (- n-before n-after-missing)
            ;; Second pass: drop NaN/Inf on each numeric column
            ds (reduce (fn [ds col]
                         (tc/select-rows ds (dfn/finite? (ds col))))
                       ds
                       numeric-cols)
            n-after (tc/row-count ds)
            n-infinite (- n-after-missing n-after)
            removed (+ n-missing n-infinite)]
        (when (pos? removed)
          (let [parts (cond-> []
                        (pos? n-missing) (conj (str n-missing " missing (nil/NaN)"))
                        (pos? n-infinite) (conj (str n-infinite " non-finite (Inf/-Inf)")))]
            (defaults/report-removed-rows!
             removed
             (str "with non-finite values: " (str/join ", " parts)))))
        (if (pos? removed)
          (cond-> (assoc rv :data ds)
            ;; A tile's width is half the step between the places the
            ;; data holds, so the places of the rows dropped here for a
            ;; missing fill are kept for the stat to measure the step
            ;; on; otherwise a missing cell widened its neighbours.
            (= :tile (:mark rv))
            (assoc :tile-places
                   (let [orig (:data rv)
                         col (fn [k] (let [c (get rv k)]
                                       (when (and c (contains? (set (tc/column-names orig)) c))
                                         (vec (remove nil? (orig c))))))]
                     {:x (col :x) :y (col :y)})))
          rv)))))

(defn- category-rank
  "A map from a category's drawn label to its place in the order the
   plot settled on -- the order the legend lists, and the order a
   `:domain` asked for. Nil where no categories were collected.

   Both spellings of a label are keys, because the slots a mark stores
   its groups in do not agree on one: a `:groups` entry carries
   `fmt-category-label` of the value, while a `:boxes` or `:violins`
   entry carries `str` of it. On a keyword category the two differ, and
   a rank found under only one of them would leave half the marks
   ordered by the stat instead."
  [all-colors]
  (when (seq all-colors)
    (into {} (mapcat (fn [c i] [[(defaults/fmt-category-label c) i] [(str c) i]])
                     all-colors (range)))))

(defn- order-groups-by-categories
  "Put a layer's drawn groups in the order the categories were settled
   in, so what is drawn reads the way the legend beside it reads.

   Without this the stat's own grouping decides where a group is
   stacked while the legend is built from `all-colors`, so a `:domain`
   moved the legend rows and left the marks where they were. One step
   here rather than one per mark, because every mark answers the same
   question. The dodged marks are ordered from the same ranking, in
   `position/apply-positions`, which is where their index is assigned.

   A group whose label names no category keeps its place at the end."
  [layer rank]
  (if (and rank (seq (:groups layer)))
    (update layer :groups

            #(vec (sort-by (fn [g] (get rank (:label g) Long/MAX_VALUE)) %)))
    layer))

(defn- no-rows
  "A dataset of no rows holding the columns `layer` names, for a layer
   with no data."
  [layer]
  (tc/dataset (into {}
                    (for [v (concat (map layer [:x :y :color :size :alpha :shape
                                                :y-min :y-max :x-end :y-end :fill
                                                :text-col :tooltip-col])
                                    (:group layer))
                          :when (resolve/column-ref? v)]
                      [v []]))))

(defn- fit-diagonal
  "The stat result `sr` of a layer on the diagonal of a scatter plot
   matrix (`:__fit-y-to-x`, written by `pose/leaf->draft`), with the
   count or density it computes on `:y` drawn within the extent of the
   column it counts, so the diagonal panel reads on the axis of its
   row: the tallest bar or peak reaches the column's largest value, and
   the marks stand on its smallest (`::baseline`). The heights are
   relative; the row's tick labels name the column.

   A histogram (`:bins`) and a density (`:points`) are fitted; any other
   result, a column not of numbers, a stacked or filled layer -- whose
   groups are added together after this -- and a column of one value
   are returned as they are."
  [rv sr]
  (let [col (when (and (:__fit-y-to-x rv) (tc/dataset? (:data rv))
                       (some? (:y (stat/computes rv)))
                       (not= :categorical (:x-type rv))
                       (not (#{:stack :fill} (:position rv)))
                       (contains? (set (tc/column-names (:data rv))) (:x rv)))
              (remove nil? ((:data rv) (:x rv))))
        values (when (and (seq col) (every? number? col))
                 (cond (:bins sr) (map :count (mapcat :bin-maps (:bins sr)))
                       (:points sr) (mapcat :ys (:points sr))))
        mx (when (and (seq values) (every? number? values))
             (reduce max 0.0 (map double values)))]
    (if-not (and (seq col) (every? number? col) mx (pos? mx))
      sr
      (let [lo (double (reduce min (map double col)))
            hi (double (reduce max (map double col)))]
        (if-not (< lo hi)
          sr
          (let [k (/ (- hi lo) mx)
                f (fn [v] (+ lo (* k (double v))))]
            (cond-> (assoc sr :y-domain [lo hi] ::baseline lo)
              (:bins sr) (update :bins (fn [bs] (mapv (fn [b] (update b :bin-maps
                                                                      (fn [ms] (mapv #(update % :count f) ms))))
                                                      bs)))
              (:points sr) (update :points (fn [ps] (mapv #(update % :ys (fn [ys] (mapv f ys))) ps))))))))))

(defn resolve-panel-draft-layers
  "Resolve draft layers and compute stats for a group of draft layers belonging to one panel.
   If pre-resolved draft layers are provided, skips resolve-draft-layer.
   `:shape-map` is the plot-wide category-to-symbol assignment, carried
   onto every layer so the marks draw the symbols the legend advertises.
   `:extents` is the plot-wide `[lo hi]` per continuous appearance
   aesthetic, carried the same way and for the same reason: a mark is
   scaled against every value the plot holds rather than against its
   own layer or its own panel, so the swatch beside a value is the
   quantity a mark of that value is drawn at wherever it sits.
   Returns {:resolved [...] :stat-results [...] :layers [...]}."
  [panel-draft-layers all-colors cfg & {:keys [resolved shape-map extents]}]
  (let [resolved (or resolved (mapv (comp filter-log-nonpositive filter-infinities #(resolve/resolve-draft-layer % stat/computes)) panel-draft-layers))
        ;; A layer with no data is given a dataset of no rows, so every
        ;; stat takes the route it takes for data that is all missing,
        ;; and the panel reads "no data" whatever the layer type.
        stat-results (mapv #(fit-diagonal %
                                          (stat/compute-stat
                                           (cond-> (assoc % :cfg (merge cfg (:cfg %)))
                                             (nil? (:data %)) (assoc :data (no-rows %)))))
                           resolved)
        raw-plan-layers (vec (map (fn [rv sr]
                                    (-> (extract/stamp-group-keys
                                         (extract/extract-layer rv sr all-colors cfg) sr)
                                        resolve/map->PlanLayer
                                        (assoc :y-domain (:y-domain sr)
                                               :x-domain (:x-domain sr))
                                        (cond-> shape-map (assoc :shape-map shape-map))
                                        (cond-> (::baseline sr) (assoc :baseline (::baseline sr)))
                                        (cond-> (:size extents) (assoc :size-extent (:size extents))
                                                (:alpha extents) (assoc :alpha-extent (:alpha extents)))
                                        ;; A drawing-unit offset is carried whole rather than
                                        ;; folded into the positions: it is not a data value, so
                                        ;; it must not reach the domains, and every mark shifts
                                        ;; by it the same way. The renderer applies it once.
                                        (cond-> (:offset-x rv) (assoc :offset-x (:offset-x rv))
                                                (:offset-y rv) (assoc :offset-y (:offset-y rv))
                                                (:in rv) (assoc :in (:in rv))
                                                ;; Carried for the same reason as :in --
                                                ;; the renderer measures an unscaled axis
                                                ;; from the panel corner rather than
                                                ;; through the scale, one axis at a time.
                                                (:x-drawn? rv) (assoc :x-drawn? true)
                                                (:y-drawn? rv) (assoc :y-drawn? true))))
                                  resolved stat-results))
        rank (category-rank all-colors)
        ordered (mapv #(order-groups-by-categories % rank) raw-plan-layers)
        plan-layers (position/apply-positions ordered rank)]
    {:resolved resolved :stat-results stat-results :layers plan-layers}))

(defn- categorical-domain
  "The order a `:domain` on a scale spec supplies for a categorical
   aesthetic.

   Reached only where the column's type has already settled that the
   aesthetic is categorical: `collect-colors` calls it inside its
   `when-not numeric-color?` branch, and `:shape` accepts no other
   type. So the column's type decides how a written `:domain` is read
   and the domain's own shape decides nothing -- the same rule
   `axis-domain` states and follows.

   One key carries both readings, because `:color` can be drawn either
   way: on a numeric column it reads `[lo hi]` as the ends of a
   gradient, which is `scale/numeric-color-domain`, reached from the
   other branch of that same `numeric-color?` test.

   Testing the domain's shape here instead was a second rule for one
   question. It discarded `{:domain [2 1]}` on a column of exactly two
   numeric categories, without a message, while `:x` honoured the same
   domain on the same column."
  [spec]
  (let [d (:domain spec)]
    (when (and (sequential? d) (seq d))
      d)))

(defn- order-by-domain
  "Order `observed` categories by an explicit `domain`. Domain entries
   come first, in the order given; observed categories the domain omits
   follow in the order they appear in the data, so nothing silently
   loses its place. `scale/warn-category-domain-mismatch!` reports both the omissions
   and the names the data does not hold.

   The values answered are always the observed ones. The marks carry
   the column's own representation and are placed against these, so
   answering the written domain's would leave a scale whose categories
   no mark matches."
  [observed domain]
  (scale/order-by-domain identity observed domain))

(defn- axis-domain
  "The domain an axis is drawn against, given its scale spec and what
   the data covers.

   The column's type decides how a written `:domain` is read, not the
   written domain's own shape. Against a categorical column it supplies
   the order of the categories, as it does for `:color` and `:shape`;
   against a continuous one it replaces the range outright, which is
   how a view window is set.

   Reading the shape instead made `{:domain [4 5 6 8]}` on a
   categorical axis look like a numeric range: the axis was built as a
   linear scale, and every mark -- text by the time it got there --
   died casting inside it.

   A temporal axis holds epoch milliseconds, so a domain written in
   dates is converted the way `:breaks` is. Given the dates straight
   through, the panel's domain held `LocalDate` objects and the first
   mark to be placed died on `Number.doubleValue() because \"x\" is
   null`, naming neither the axis nor the setting.

   Against a continuous column a domain is two finite numbers, and
   `scale/validate-bounds-pair!` cannot say so at the call: it is the
   column's type that decides how the domain is read, and that is not
   known until here. So `{:domain [0]}` drew an axis with a single tick
   and the marks off the panel, and `{:domain [0 nil]}` died in the
   arithmetic."
  [aesthetic spec data-domain temporal?]
  (let [written (:domain spec)]
    (cond
      (nil? written) data-domain

      (and (some? data-domain) (scale/categorical-domain? data-domain))
      (do (scale/warn-category-domain-mismatch! aesthetic data-domain written)
          (order-by-domain data-domain written))

      :else
      (let [vs (if temporal?
                 (mapv resolve/temporal->epoch-ms written)
                 (vec written))]
        (when-not (and (= 2 (count vs))
                       (every? #(and (number? %) (Double/isFinite (double %))) vs))
          (throw (ex-info (str "pj/scale " aesthetic " :domain " (pr-str written)
                               " is not a pair of two finite numbers, as "
                               (pr-str [0 100]) " is"
                               (if temporal?
                                 (str ", nor a pair of dates, as this axis"
                                      " reads them")
                                 "")
                               ". " aesthetic " here reads a continuous"
                               " column, so its domain is the interval the"
                               " panel spans."
                               (when (not= 2 (count vs))
                                 (str " It has " (count vs) "."))
                               " To extend the interval the data gives"
                               " rather than replace it, write :include.")
                          {:aesthetic aesthetic :domain written
                           :temporal? temporal?})))
        vs))))

(declare order-categories)

(defn- collect-colors
  "Resolve draft layers and collect color categories across all draft layers.
   Attaches :__resolved to each draft layer for downstream re-use.
   Filters infinite values and non-positive values on log-scaled axes.

   Category order follows the data unless a `:domain` on the colour
   scale supplied one, as `collect-shapes` does for `:shape`. The
   palette is assigned in this order, so the domain reorders the legend
   and the colours together.

   `:color-domain` is the order a `:domain` on the colour scale lists
   categories in, which the axis titles follow too (`resolve-labels`).

   Returns {:resolved-all :numeric-color? :all-colors :color-domain
   :color-cols :tagged-draft-layers}."
  [draft-layers]
  (let [resolved-all (mapv (comp filter-log-nonpositive filter-infinities #(resolve/resolve-draft-layer % stat/computes)) draft-layers)
        tagged-draft-layers (mapv (fn [v rv] (assoc v :__resolved rv)) draft-layers resolved-all)
        numeric-color? (some #(= :numerical (:color-type %)) resolved-all)
        color-draft-layers (when-not numeric-color?
                             (filter #(and (resolve/scaled-color-column? %)
                                           (:data %)) resolved-all))
        domain (seq (categorical-domain (some :color-scale color-draft-layers)))
        all-colors (when (seq color-draft-layers)
                       (do
                         (let [observed (vec (distinct (remove nil? (mapcat #(aesthetic-col % :color)
                                                                            color-draft-layers))))
                               ;; The missing values' category
                               ;; (`defaults/missing-category`) comes
                               ;; last whatever orders the others, and
                               ;; no `:domain` is expected to name it.
                               missing? (some defaults/missing-category? observed)
                               observed (vec (remove defaults/missing-category? observed))
                               ;; The panels of a facet each hold some of
                               ;; the rows, so pooled panel by panel the
                               ;; categories come in the order of the
                               ;; panels. `pose/leaf->draft` writes the
                               ;; whole data's order, as it does for a
                               ;; categorical axis.
                               observed (order-categories
                                         observed (some :__color-order color-draft-layers))]
                           (when (and domain (seq observed))
                             (scale/warn-category-domain-mismatch! :color observed domain))
                           (cond-> (if domain
                                     (order-by-domain observed domain)
                                     observed)
                             missing? (conj defaults/missing-category)))))
        ;; The columns that title the legend. A column made from a
        ;; value read through the scale (`pose/mark-value-columns`)
        ;; adds a category and no name, so it titles the legend only
        ;; where no layer names a column of its own.
        scaled (filter resolve/scaled-color-column? resolved-all)
        named (remove #(contains? (:__value-aesthetics %) :color) scaled)
        color-cols (distinct (map :color (if (seq named) named scaled)))]
    {:resolved-all resolved-all
     :numeric-color? numeric-color?
     :all-colors all-colors
     :color-domain (when (seq color-draft-layers) domain)
     :color-cols color-cols
     :tagged-draft-layers tagged-draft-layers}))

(defn- warn-shape-wrap!
  "Warn when there are more shape categories than symbols to draw them
   with, so two categories share a symbol and become indistinguishable."
  [all-shapes syms]
  (let [n-cats (count all-shapes)
        n-syms (count syms)]
    (when (> n-cats n-syms)
      (println (str "Warning: " n-cats " shape categories exceeds the "
                    n-syms " available shape symbols. Symbols will repeat, "
                    "so some categories cannot be told apart. Reduce the "
                    "number of categories, or supply your own symbols via "
                    "(pj/scale pose :shape {:values [...]}).")))))

(defn- collect-shapes
  "Collect the categories the `:shape` aesthetic takes across all draft
   layers and decide which symbol each one draws with. Returns nil when
   no draft layer maps `:shape` to a column.

   Category order follows the data unless `pj/scale :shape` supplied a
   `:domain`; the symbols are `defaults/shape-palette` unless that scale
   supplied `:values`. Deciding here rather than at render time is what
   lets the legend show the symbol the marks actually draw.

   Returns {:all-shapes :shape-cols :shape-map}."
  [resolved-all]
  (let [shape-draft-layers (filter #(and (resolve/column-ref? (:shape %))
                                         (:data %)) resolved-all)]
    (when (seq shape-draft-layers)
      (let [scale (some :shape-scale shape-draft-layers)
            domain (seq (categorical-domain scale))
            ;; `:values` is a vector of symbols given in category
            ;; order, or a map of category to symbol -- the form a
            ;; composite hands its cells so a category keeps one symbol
            ;; in every cell.
            by-category (when (map? (:values scale)) (:values scale))
            syms (or (when-not by-category (seq (:values scale))) (defaults/shape-palette))
            observed (vec (distinct (remove nil? (mapcat #(aesthetic-col % :shape)
                                                         shape-draft-layers))))
            ;; In the whole data's order under a facet, as
            ;; `collect-colors` does.
            observed (order-categories
                      observed (some :__shape-order shape-draft-layers))
            all-shapes (if domain
                         (order-by-domain observed domain)
                         observed)]
        (when (seq all-shapes)
          (when domain
            (scale/warn-category-domain-mismatch! :shape observed domain))
          (when-not by-category (warn-shape-wrap! all-shapes syms))
          {:all-shapes all-shapes
           ;; Titled as `collect-colors` titles the colour legend.
           :shape-cols (let [shaped (filter #(resolve/column-ref? (:shape %)) resolved-all)
                             named (remove #(contains? (:__value-aesthetics %) :shape) shaped)]
                         (distinct (map :shape (if (seq named) named shaped))))
           :shape-map (let [cycled (zipmap all-shapes (cycle syms))]
                        (if by-category
                          (into {} (map (fn [c] [c (get by-category c (cycled c))]) all-shapes))
                          cycled))})))))

(defn- warn-palette-wrap!
  "Warn if:
     (1) the number of color categories exceeds the resolved palette's
         size, so colors will visibly repeat;
     (2) the user passed a gradient-family palette name (`:viridis`,
         `:plasma`, `:inferno`, `:magma`, `:turbo`, `:rocket`, `:mako`,
         `:cividis`, `:RdBu`, `:RdYlBu`, `:BrBG`, `:coolwarm`) as the
         colours themselves. These are continuous gradients, not
         categorical palettes -- the user probably wanted a `:range`
         with a numeric color column; or
     (3) the user passed an explicit palette keyword that resolves
         to nothing (typo or unknown name). `resolve-palette` silently
         falls back to the default; we warn here so the user knows.

   Takes the resolved palette rather than the configuration, so it
   warns about the colours the marks are actually drawn in."
  [all-colors palette]
  (when (seq all-colors)
    (let [n-cats (count all-colors)
          resolved (when (keyword? palette) (defaults/resolve-palette palette))
          pal-size (cond
                     (map? palette) nil ;; explicit mapping -- no wrap possible
                     (sequential? palette) (count palette)
                     (keyword? palette) (count resolved)
                     :else (count (defaults/resolve-palette defaults/default-palette-name)))
          gradient? (and (keyword? palette)
                         (contains? defaults/gradient-palette-keywords palette))
          unknown? (and (keyword? palette)
                        (not gradient?)
                        (= resolved (defaults/resolve-palette defaults/default-palette-name))
                        (not= palette defaults/default-palette-name))]
      (when (and pal-size (> n-cats pal-size))
        (println (str "Warning: " n-cats " color categories exceeds palette size "
                      pal-size ". Colors will repeat. Use a larger palette via "
                      ":color-values, or reduce the number of categories.")))
      (when gradient?
        (println (str "Warning: :color :values " palette " is a continuous gradient, "
                      "not a categorical palette, so the first " n-cats " colors "
                      "will look nearly identical. For continuous color mapping "
                      "use a numeric :color column with :range "
                      palette " instead. For a discrete palette, try "
                      ":set1, :dark2, or :tableau-10.")))
      (when unknown?
        (println (str "Warning: :color :values " palette " is not a known categorical "
                      "palette; using default (" defaults/default-palette-name
                      "). Try :set1, :dark2, :tableau-10, or pass an explicit "
                      "vector of hex colors."))))))

(defn- adjust-fixed-aspect
  "Adjust panel dimensions for coord :fixed so that 1 data unit = 1 data unit
   on both axes. Shrinks the larger dimension to match the data aspect ratio.

   The ratio is kept between the spans the scales map onto, `pw` and `ph`
   less the padding `m` at each end (`finalize-panel` reads `[m (- pw
   m)]`), not between `pw` and `ph` themselves: keeping the panel's own
   sides in ratio made one data unit 109.97 drawing units on `:x` and
   107.45 on `:y` on iris."
  [pw ph m x-domain y-domain]
  (let [x-range (- (double (second x-domain)) (double (first x-domain)))
        y-range (- (double (second y-domain)) (double (first y-domain)))
        pad (* 2.0 (double m))
        iw (- (double pw) pad)
        ih (- (double ph) pad)]
    (if (or (<= x-range 0) (<= y-range 0) (<= iw 0) (<= ih 0))
      {:pw pw :ph ph}
      (let [data-ratio (/ x-range y-range)
            span-ratio (/ iw ih)]
        (if (> span-ratio data-ratio)
          {:pw (+ pad (* ih data-ratio)) :ph ph}
          {:pw pw :ph (+ pad (/ iw data-ratio))})))))

(defn- columns-title
  "The title of an axis or a legend that draws several columns: each
   column's name once, joined by commas (`hwy, cty`). An axis and a
   legend name what they draw by the same rule, so a reader can tell
   which column each tick or entry comes from."
  [cols]
  (when-let [names (seq (distinct (keep identity cols)))]
    (str/join ", " (map defaults/fmt-name names))))

(defn- resolve-labels
  "Resolve effective title and axis labels.
   Title comes from opts only. An axis label is one setting written at
   two scopes: `:label` in a scale spec on a mapping or a layer, and
   the `:x-label` / `:y-label` plot options on a pose. The innermost
   wins, as it does for every other scale setting, so a spec beats an
   option; with neither, the column name is inferred."
  [x-title-columns y-title-columns color-domain x-scale-spec y-scale-spec
   title x-label y-label auto-x-label? auto-y-label?]
  (let [;; The columns an axis draws (`infer-grid`), in the order the
        ;; legend lists them where a `:domain` on the colour scale
        ;; orders their entries: the legend and the axis name the same
        ;; columns, so they name them in one order.
        axis-name (fn [cols]
                    (columns-title (if color-domain
                                     (scale/order-by-domain identity (vec (distinct (keep identity cols)))
                                                            color-domain)
                                     cols)))]
    {:eff-title title
     :eff-x-label (or (:label x-scale-spec)
                      x-label
                      (when auto-x-label? (axis-name x-title-columns)))
     :eff-y-label (or (:label y-scale-spec)
                      y-label
                      ;; A column drawn on both axes titles both: points
                      ;; of `:displ` against `:displ` draw that column on
                      ;; `:y` as on `:x`.
                      (when auto-y-label? (axis-name y-title-columns)))}))

(defn- finite-vals
  "Concatenate a seq of column buffers into a single Clojure vector with
   nil/NaN/Inf stripped. Returns nil when the result is empty. Used to
   compute min/max for numeric-aesthetic legends without tripping over
   missing values or boolean-typed all-nil columns."
  [bufs]
  (let [out (into [] (comp cat (filter #(and (some? %) (number? %) (Double/isFinite (double %))))) bufs)]
    (when (seq out) out)))

(defn- reads-per-row?
  "Whether `mark` varies `channel` from row to row -- the registry's
   `:varies` declaration, asked per mark.

   Every mark that does not declare the channel draws one value for the
   whole layer: `:line` takes one stroke width, `:boxplot` one opacity.
   A column there varies nothing, because the extractor never reads the
   buffer -- so the request passed every check and changed not one
   pixel, while the plot still grew a legend explaining the encoding it
   did not apply.

   This was a closed table here until the marks declared it, and a mark
   the table had never heard of answered no. An extension that varied
   size per row was warned about and denied its legend while drawing
   correctly, with no way to say otherwise."
  [channel mark]
  (some? (layer-type/mark-varies mark channel)))

(defn- varies-aesthetic?
  "True of a resolved draft layer whose marks vary `aesthetic` from row
   to row through its scale -- a column mapped to it, no fixed value, a
   mark that declares it varies, and data to read. The one filter the
   legend and the marks are both chosen by."
  [aesthetic draft-layer]
  (let [fixed-key (keyword (str "fixed-" (name aesthetic)))
        drawn-key (keyword (str (name aesthetic) "-drawn?"))]
    (and (resolve/column-ref? (get draft-layer aesthetic))
         (nil? (get draft-layer fixed-key))
         ;; A column drawn as it stands passed through no scale, so
         ;; there is no scale to explain or to share.
         (not (get draft-layer drawn-key))
         ;; And a mark that draws one value for the whole layer never
         ;; read the column.
         (reads-per-row? aesthetic (:mark draft-layer))
         (:data draft-layer))))

(defn- reads-aesthetic?
  "Which layers a plot-wide extent is taken over.

   `:size` and `:alpha` are read by the marks that declare they vary
   them: a column mapped on the pose flows into every layer, and a mark
   drawing one size for the whole layer never reads it. `:color` has no
   such declaration -- a mark that paints at all paints through the
   gradient -- so every layer mapping a scaled numeric column to it is
   counted."
  [aesthetic draft-layer]
  (if (= :color aesthetic)
    (and (resolve/scaled-color-column? draft-layer)
         (= :numerical (:color-type draft-layer))
         (:data draft-layer))
    (varies-aesthetic? aesthetic draft-layer)))

(defn- plot-aesthetic-extent
  "The lowest and highest value `aesthetic` takes anywhere on the plot,
   as `[lo hi]`, or nil where no layer reads it.

   One extent for the whole plot, which is what makes a mark comparable
   with the legend that explains it and with the same mark in another
   panel. Each layer used to be scaled against its own values while the
   legend was built from all of them, so in a facet the smallest mark
   of every panel was drawn at the same radius whatever it measured,
   and a legend swatch stood for a size no particular mark had."
  [resolved-all aesthetic]
  (let [layers (filter #(reads-aesthetic? aesthetic %) resolved-all)]
    (when (seq layers)
      (when-let [vals (finite-vals (map #(aesthetic-col % aesthetic) layers))]
        [(dfn/reduce-min vals) (dfn/reduce-max vals)]))))

(defn- validate-drawn-color-marks
  "Refuse a `:scale false` color column on a mark that cannot draw one
   color per row.

   The same rule `:size` and `:alpha` have had: a column drawn as it
   stands holds one value per row, and a mark that draws one shape from
   many rows can read none of them. It is refused rather than warned
   because there is no reading for it at all -- the column is not a
   grouping, so there is no group whose color it could become.

   Asked of what the layers produced, as the gradient report beside it
   is: a mark that paints a per-row color carries the buffer, so the
   plan answers which marks can, and an extension is counted without
   registering anything."
  [resolved-all panels]
  (let [drawn (filter :color-drawn? resolved-all)
        painted? (fn [layer]
                   (some (fn [g] (or (:colors g) (some :color (:bars g))))
                         (:groups layer)))]
    (when (and (seq drawn) (not-any? painted? (mapcat :layers panels)))
      (let [marks (vec (sort (distinct (keep :mark drawn))))]
        (throw (ex-info (str "A :scale false on :color draws the column's own"
                             " values, one per row, and "
                             (str/join ", " marks)
                             " draws one shape from many rows, so it cannot"
                             " read one. For one color over the layer, write"
                             " the value itself. To split the data and color"
                             " the parts, drop the :scale so the column is"
                             " read through :color's scale.")
                        {:marks marks :aesthetic :color}))))))

(defn- warn-monochrome-numeric-color!
  "Warn once per plan when a numeric `:color` column reaches no mark that
   paints a gradient with it. The legend still shows the range the column
   covers, so without a word the picture claims an encoding the marks do
   not carry; `:color-type :categorical` splits the data into a group per
   category and gives each its own color instead.

   Asked of what the layers produced, not of a list of marks. A mark that
   varies color per row carries a `:colors` buffer on its plan layer, so
   the plan answers which marks did, and a mark taught to read one -- or
   an extension that arrives already reading one -- is counted without
   being registered anywhere. This replaced a closed `monochrome-marks`
   literal that named thirteen marks and went stale the moment six of
   them learned to read the buffer."
  [resolved-all panels]
  (let [;; Three shapes carry a per-row color: a `:colors` buffer beside
        ;; the group's `:xs`; a `:color` on each bar, where a mark draws
        ;; from bar maps rather than from parallel buffers; and a
        ;; `:color` on each tile, where a tile layer has no groups. The
        ;; third was missed, so a tile reading a numeric `:color` was
        ;; warned about while it drew the gradient.
        varies? (fn [layer]
                  (or (some :color (:tiles layer))
                      (some (fn [g] (or (:colors g) (some :color (:bars g))))
                            (:groups layer))))]
    ;; A layer of no rows keeps its columns' Plotje column types, and
    ;; draws nothing the warning could be about.
    (when-let [numeric (seq (filter #(and (= :numerical (:color-type %))
                                          (let [d (:data %)]
                                            (and (tc/dataset? d) (pos? (tc/row-count d)))))
                                    resolved-all))]
     (when (not-any? varies? (mapcat :layers panels))
      (let [marks (vec (sort (distinct (keep :mark numeric))))]
        (println (str "Warning: " marks " with a numeric :color draw one "
                      "color per group and do not read the column as a "
                      "gradient, though the legend shows one. Use "
                      ":color-type :categorical to give each category its "
                      "own color.")))))))

(def ^:private row-joining-marks
  "Marks that draw each group as one path through its rows, so a group of
   one row draws nothing a reader can see. A closed list: no mark
   declares whether it joins rows, and these three are the built-in
   marks that do."
  #{:line :step :area})

(defn- warn-single-row-groups!
  "Print a warning for each mark that joins rows where every group, in
   every panel, holds one row: the layer draws nothing visible, and
   nothing else on the plot says why. A column on `:color` or `:group`
   that takes a different value on every row of a panel does it --
   `(pj/lay-step data :week :units {:color :quarter})` faceted by
   region, where each region has one row per quarter. ggplot2 4.0.0
   prints \"Each group consists of only one observation\" for the same
   plot."
  [resolved-all panels]
  (doseq [mark (sort (distinct (keep :mark resolved-all)))
          :when (contains? row-joining-marks mark)
          :let [groups (for [panel panels
                             layer (:layers panel)
                             :when (= mark (:mark layer))
                             g (:groups layer)]
                         (count (:xs g)))]
          :when (and (seq groups) (every? #(= 1 %) groups))]
    (let [layers (filter #(= mark (:mark %)) resolved-all)
          split-by (->> layers (mapcat :group) distinct vec)
          ;; A key column a series pivot made is named by the columns
          ;; the writer wrote (`pose/pivot-mapping`).
          series-of (fn [c] (some #(when-let [d (:data %)]
                                     (when (tc/dataset? d)
                                       (some-> (get d c) meta :plotje/series-of)))
                                  layers))
          series (some series-of split-by)]
      (println (str "Warning: the " mark " mark joins the rows of each group, and every"
                    " group holds one row, so the layer draws nothing visible."
                    (cond
                      series
                      (str " The groups are the columns of the series " (pr-str series)
                           ", and each holds one row in a panel. Draw them with"
                           " pj/lay-point.")

                      (seq split-by)
                      (str " The groups come from " (str/join ", " split-by)
                           ", which takes a different value on each row of a panel."
                           " Group the rows by a column that several of them share,"
                           " or draw them with pj/lay-point.")

                      :else
                      " Draw a single row with pj/lay-point."))))))

(defn- warn-too-few-rows!
  "Warn once per plan about the groups a smooth drew nothing for because
   each held fewer rows than its fit needs (`stat/too-few-rows`). Without
   it a smooth coloured by a column with two rows per category drew no
   curve, a full legend, and -- alone on its panel -- \"no data\"."
  [panel-data]
  (let [drops (keep :too-few-rows (mapcat :stat-results panel-data))]
    (doseq [[[stat min-rows columns] ds] (group-by (juxt :stat :min-rows :columns) drops)]
      (let [fit (if (= :loess stat) "a curve" "a line")
            groups (mapcat :groups ds)
            counts (distinct (map second groups))
            label (fn [gv] (if (sequential? gv)
                             (str/join " / " (map defaults/fmt-category-label gv))
                             (defaults/fmt-category-label gv)))
            names (distinct (map (comp label first) groups))
            listed (if (next names)
                     (str (str/join ", " (butlast names)) " and " (last names))
                     (first names))
            rows (fn [n] (str n (if (= 1 n) " row" " rows")))]
        ;; Under a facet the stat runs once per panel, so a group can
        ;; be dropped in one panel and drawn in another; the counts are
        ;; then left out rather than given for one panel.
        (println
         (str "Warning: a smooth with :stat " stat " fits " fit " from at least "
              min-rows " rows"
              (cond
                (and (empty? columns) (= 1 (count panel-data)))
                (str ", and the layer has " (rows (first counts))
                     ", so it draws nothing.")
                (empty? columns)
                (if (= 1 (count ds))
                  ", so it draws nothing in the panel that has fewer."
                  (str ", so it draws nothing in the " (count ds)
                       " panels that have fewer."))
                :else
                (str " per group, so it draws nothing for "
                     (if (next names) "the groups " "the group ") listed
                     " of " (str/join ", " (map pr-str columns))
                     (if (or (next counts) (next panel-data))
                       " where they have fewer."
                       (str ", which " (if (next names) "have " "has ")
                            (rows (first counts))
                            (when (next names) " each") "."))))))))))

(def ^:private fill-drawing-marks
  "Marks that paint an interior through the `:fill` aesthetic, and so
   read a `:fill` scale spec.

   Every other mark that computes a fill range draws through `:color`
   instead: a contour builds its levels from the `:color` scale alone,
   and `warn-fill-scale-without-fill!` tells a user who wrote `:fill`
   on one that `:color` is the key it reads. A legend is built through
   whichever of the two its marks were drawn through, so the bar and
   the marks cannot answer differently."
  #{:tile})

(defn- warn-fill-scale-without-fill!
  "Warn once when a fill scale is set but no draft layer reads `:fill`.
   Most marks paint with `:color`, not `:fill`; this catches the common
   slip of writing `(pj/scale :fill ...)` when `:color` was meant.

   A layer reads `:fill` by mapping a column to it, and a tile reads it
   whether or not one was mapped -- the `:bin2d` and `:density-2d`
   stats compute the fill themselves, and the scale still decides the
   gradient and the domain those tiles are drawn against.

   Read off the draft layers rather than off `:opts`: `pj/scale` writes
   the mapping now, so the `:fill-scale` key this looked for stopped
   being written and the warning stopped firing. The generic
   orphan-mapping warning still caught the case, but without the
   fill-versus-colour guidance that is the whole point of this one."
  [resolved-all _opts]
  (when (and (some (defaults/channel->scale-key :fill) resolved-all)
             (not-any? #(or (:fill %) (contains? fill-drawing-marks (:mark %)))
                       resolved-all))
    (println (str "Warning: pj/scale :fill is set, and no mark on this plot is"
                  " drawn in a fill -- did you mean :color? :fill colours the"
                  " cells of a tile, a 2D density or a 2D histogram; every"
                  " other mark, a contour's lines included, is coloured"
                  " through :color."))))

(defn- continuous-legend-ticks
  "Tick values for a gradient bar, each with the fraction of the bar it
   sits at and the label printed beside it.

   Picked and formatted by the axis's own rules, so a legend reads the
   way the axis beside it reads: a linear bar through `compute-ticks`,
   a log bar through `scale/log-ticks-drawn` and `format-log-ticks`. A
   linear bar used to print its two ends as they stood, so a column
   reaching -0.606646 was labelled -0.606646 rather than at -0.5, 0,
   0.5 and 1.

   Stated once because both continuous legends need it: the fill legend
   had log ticks and the colour legend did not, so `pj/scale :color
   :log` spaced the marks and left the legend describing a linear
   scale.

   Only the ticks inside the domain. A generator may reach a little
   past it -- on an axis a bounding tick just outside the data is
   ordinary -- and a bar has no room past its own ends: on gapminder's
   gross domestic product per capita the tick at 100000 was drawn at
   1.14 of a bar that stops at 1.0, over the legend's title. Where fewer
   than two survive, no ticks are returned and the renderer labels the
   bar's two ends instead."
  [lo hi scale-type whole? cfg]
  (let [seps (defaults/number-separators cfg)
        lo (double lo)
        hi (double hi)]
    (when (< lo hi)
      (let [ticks (if (= :log scale-type)
                    (let [lo-l (Math/log10 (max 1e-300 lo))
                          hi-l (Math/log10 (max 1e-300 hi))
                          span (max 1e-6 (- hi-l lo-l))
                          vs (vec (:values (scale/log-ticks-drawn [lo hi] 5 whole?)))]
                      (map (fn [v label]
                             ;; Where on the bar, read in log space: that
                             ;; is where the colour for the value sits.
                             {:value v
                              :t (/ (- (Math/log10 (max 1e-300 (double v))) lo-l) span)
                              :label (defaults/fmt-number label seps)})
                           vs (scale/format-log-ticks vs)))
                    ;; The bar is 120 drawing units tall, and a tick every
                    ;; 30 of them gives about the five an axis that
                    ;; long would carry.
                    (let [{:keys [values labels]}
                          (compute-ticks [lo hi] [0.0 120.0] {:type :linear} 30
                                         nil seps whole? true)]
                      (map (fn [v label]
                             {:value v :t (/ (- (double v) lo) (- hi lo)) :label label})
                           values labels)))
            eps 1e-9
            inside (vec (filter #(<= (- eps) (:t %) (+ 1.0 eps)) ticks))]
        (when (<= 2 (count inside))
          inside)))))

(defn- gradient-stops
  "The colours along a continuous legend's bar, low end first.

   `:t` is the place on the bar, evenly spaced. `:gradient-t` is the
   place in the gradient a value there is drawn at -- the same number
   `normalize-continuous` gives the marks -- so the bar cannot show a
   colour no mark on the panel can take.

   The two agree wherever the domain covers the whole gradient, which
   is every scale without a midpoint, `:log` among them. A midpoint
   parts them: the gradient is centred on the midpoint and reaches its
   extremes at the further of the two domain ends, so the nearer end
   stops short, and the bar stops there with it."
  [grad-fn scale-type lo hi midpoint]
  (let [n 20
        lo-t (defaults/normalize-continuous scale-type lo lo hi midpoint)
        hi-t (defaults/normalize-continuous scale-type hi lo hi midpoint)]
    (vec (for [i (range n)
               :let [t (/ (double i) (dec n))
                     g (+ lo-t (* t (- hi-t lo-t)))]]
           {:t t :gradient-t g :color (grad-fn g)}))))

(def ^:dynamic *unread-option-warnings*
  "Where a composite collects its cells' unread-option warnings, as an
   atom of one set of lines per plan. Nil for a plot on its own, which
   prints them. A composite's options reach every cell, so a cell that
   draws no legend would warn about a `:color-label` its neighbour's
   legend reads; `compositor/composite-draft->plan` prints only the
   lines every cell raised."
  nil)

(defn- warn-unread-legend-options!
  "Warn about a colour or fill plot option written on this plot that
   nothing on it reads.

   Each was accepted and did nothing, with no message: `:fill-label`
   beside a legend built from `:color`, `:fill-range` on a plot with no
   tile, `:color-values` beside a gradient. Only options written on the
   plot are read here -- a configuration default applies to every plot
   and is not a request about this one -- and a plot whose legend is
   suppressed is not asked, since a composite draws that legend.

   `:color-label` titles a fill legend too, as the end of the fill
   chain, so it is unread only where there is no legend at all."
  [opts legend resolved-all all-colors]
  (let [;; A tile coloured by a categorical `:color` and no `:fill`
        ;; draws palette colours, as a categorical colour does on any
        ;; mark, and has no gradient for a fill setting to shape.
        fill-drawn? (some #(and (contains? fill-drawing-marks (:mark %))
                                (not (and (nil? (:fill %))
                                          (= :categorical (:color-type %)))))
                          resolved-all)
        ;; A colour gradient is read where a numeric colour is drawn, by
        ;; a mark drawn in a fill (its settings fall back to the colour
        ;; ones), and by a contour's lines.
        gradient? (or fill-drawn?
                      (some #(or (= :numerical (:color-type %)) (= :contour (:mark %)))
                            resolved-all))
        unread (cond-> []
                 (and (contains? opts :color-label) (nil? legend))
                 (conj [:color-label "titles a colour or fill legend, and this plot draws none"])

                 (and (contains? opts :fill-label) (not fill-drawn?))
                 (conj [:fill-label "titles the legend of a mark drawn in a fill -- a tile, a 2D density or a 2D histogram -- and this plot has none; :color-label titles its legend"])

                 (and (contains? opts :fill-range) (not fill-drawn?))
                 (conj [:fill-range "is the gradient of a mark drawn in a fill, and this plot has none; :color-range sets the gradient its marks read"])

                 (and (contains? opts :fill-midpoint) (not fill-drawn?))
                 (conj [:fill-midpoint "centres the gradient of a mark drawn in a fill, and this plot has none; :color-midpoint centres the gradient its marks read"])

                 (and (contains? opts :color-values) (empty? all-colors))
                 (conj [:color-values "is the palette categories are drawn in, and this plot colours no categories; :color-range sets a gradient"])

                 (and (contains? opts :color-range) (not gradient?))
                 (conj [:color-range "is the gradient a numeric colour is read through, and this plot draws no gradient; :color-values sets the palette its categories are drawn in"])

                 (and (contains? opts :color-midpoint) (not gradient?))
                 (conj [:color-midpoint "centres the gradient a numeric colour is read through, and this plot draws no gradient"]))
        ;; The same settings written in a `:color` scale spec, which
        ;; the option-only checks above cannot see.
        spec-unread (let [specs (keep :color-scale resolved-all)]
                      (cond-> []
                        (and (not gradient?) (some #(contains? % :range) specs))
                        (conj "a :color scale spec's :range shapes a gradient, and this plot draws none; :values sets the palette its categories are drawn in")
                        (and (not gradient?) (some #(contains? % :midpoint) specs))
                        (conj "a :color scale spec's :midpoint centres a gradient, and this plot draws none")
                        (and (empty? all-colors) (some #(contains? % :values) specs))
                        (conj "a :color scale spec's :values is the palette categories are drawn in, and this plot colours no categories; :range sets a gradient")))]
    (let [lines (into (mapv (fn [[k why]] (str "Warning: " k " " (pr-str (get opts k)) " " why "."))
                            unread)
                      (map #(str "Warning: " % ".") spec-unread))]
      (if-let [sink *unread-option-warnings*]
        (swap! sink conj (set lines))
        (run! println lines)))))

(defn- build-legend
  "Build legend from resolved draft layers and color info. Returns nil when the
   legend would be empty (no data, or all nil/NaN in the color column).
   `opts-title` overrides the inferred column-name title (from a
   user-supplied `:color-label` plot option).

   A color column that is drawn as it stands earns no legend, the way
   ggplot2's `scale_colour_identity()` defaults to none. A legend
   explains a scale by pairing each category with the color chosen for
   it; where the value already is the color there is no choice to
   explain, and rows reading `#FF0000` beside a red dot tell a reader
   nothing they cannot see. `collect-colors` has already left
   those layers out of `all-colors` and `color-cols`, so a plot whose
   every color column is drawn arrives here with nothing to list --
   and a plot that mixes the two legends only the scaled half, rather
   than all of it or none."
  [resolved-all numeric-color? all-colors color-cols cfg opts-title]
  (let [;; Two layers coloured by different columns share one colour
        ;; scale, so the legend lists both columns' values and is
        ;; titled by both, as an axis drawing two columns is.
        title (or opts-title
                  (if (next color-cols) (columns-title color-cols) (first color-cols)))]
    (cond
      numeric-color?
      (let [color-draft-layers (filter #(and (resolve/scaled-color-column? %)
                                             (:data %)) resolved-all)]
        (when-let [[c-lo c-hi] (plot-aesthetic-extent resolved-all :color)]
          (let [;; A tile reads a numeric `:color` as its fill, and its
                ;; cells are painted through the fill settings -- the
                ;; `:fill` spec, then the `:color` one, then the plot
                ;; options. The bar reads the same chain, or a
                ;; `:fill-range :viridis` painted viridis cells beside a
                ;; bar in the default blues.
                fill-layer (first (filter #(contains? fill-drawing-marks (:mark %))
                                          color-draft-layers))
                spec (if fill-layer
                       (extract/fill-spec fill-layer)
                       (some :color-scale color-draft-layers))
                color-range (if fill-layer
                              (extract/fill-setting :range fill-layer cfg)
                              (defaults/scale-setting :color :range spec cfg))
                ;; Through the same function the marks read, so the bar
                ;; a reader matches a colour against spans what the
                ;; marks were drawn against.
                grad-fn (if fill-layer
                          (defaults/resolve-gradient-fn color-range)
                          (defaults/scale-gradient-fn :color spec cfg))
                [c-min c-max] (scale/numeric-color-domain spec c-lo c-hi)
                scale-type (or (:type spec)
                               (some #(:type (:color-scale %)) color-draft-layers)
                               :linear)
                ;; The midpoint the marks were drawn around, read the
                ;; way they read it, so the bar is centred where they
                ;; are.
                midpoint (if fill-layer
                           (extract/fill-setting :midpoint fill-layer cfg)
                           (defaults/scale-setting :color :midpoint spec cfg))
                ticks (continuous-legend-ticks
                       c-min c-max scale-type
                       (whole-aesthetic-values? color-draft-layers :color spec)
                       cfg)]
            (cond-> {:title title
                     :type :continuous
                     :min c-min :max c-max
                     :scale-type scale-type
                     :color-range color-range
                     :range-from-spec? (if fill-layer
                                         (extract/fill-setting-from-spec? :range fill-layer cfg)
                                         (contains? spec :range))
                     :stops (gradient-stops grad-fn scale-type c-min c-max midpoint)}
              ticks (assoc :ticks ticks)))))
      (seq all-colors)
      {:title title
       :entries (vec (for [cat all-colors]
                       {:label (defaults/fmt-category-label cat)
                        :color (defaults/color-for
                                all-colors cat
                                (defaults/scale-setting
                                 :color :values
                                 (some :color-scale resolved-all) cfg))}))})))

(defn- nice-legend-values
  "Generate ~n nicely-rounded tick-like values spanning [lo, hi].
   Delegates to wadogo's linear scale so the breaks are 1/2/5-aligned
   (e.g., [17, 83] -> [20 40 60 80] rather than [17.0 33.5 50.0 66.5 83.0]).
   Falls back to evenly-spaced rounded values when wadogo returns fewer
   than two ticks.

   `whole?` says whether the aesthetic reads whole numbers, and goes
   through `scale/linear-ticks` -- the same function an axis reads, so
   one column gives a legend and the axis beside it the same values.
   A log scale is the same story through `scale/log-ticks-drawn`."
  [lo hi n whole?]
  (let [lo (double lo) hi (double hi)]
    (if (= lo hi)
      [lo]
      (let [s (ws/scale :linear {:domain [lo hi] :range [0.0 1.0]})
            nice (vec (scale/linear-ticks s n whole?))]
        (if (>= (count nice) 2)
          nice
          ;; Fallback: evenly-spaced with enough decimals to distinguish
          ;; adjacent values. Preserves backward-compatible behavior for
          ;; pathological inputs (tiny spans, NaN-ish).
          (let [step (/ (- hi lo) (dec n))
                decimals (if (pos? step)
                           (min 6 (max 1 (+ 1 (long (Math/ceil (- (Math/log10 step)))))))
                           1)
                factor (Math/pow 10.0 decimals)]
            (mapv (fn [i]
                    (let [v (+ lo (* i step))]
                      (/ (Math/round (* v factor)) factor)))
                  (range n))))))))

(def ^:private channel-mapper
  "The legend's half of the size and alpha mapping. `render.mark` draws
   the marks from the same function, which is why it lives in
   `impl.scale` rather than here."
  scale/channel-mapper)

(defn- continuous-channel-ticks
  "Pick `n` tick values across [d-min, d-max] for a continuous
   aesthetic's legend. Log scale uses the shared 1-2-5 log-tick
   generator; linear falls through to nice-legend-values.

   Only values the data reaches are kept. A legend entry pairs a value
   with the quantity a mark of that value is drawn at, so a value
   outside the domain is a swatch nothing on the panel can match. The
   log generator reaches a little past the domain on purpose -- on an
   axis a bounding power of ten just outside the data is an ordinary
   tick -- and on a narrow domain every tick it picks can land outside:
   values from 6 to 9 gave the single tick 10. Where fewer than two
   survive, the domain's own ends stand in.

   Which ticks are inside is `scale/ticks-inside-domain`, as it is on an
   axis; what to do when too few survive is the part a legend answers
   differently."
  [scale-type d-min d-max n whole?]
  (if (= scale-type :log)
    (:values (scale/log-ticks-drawn [d-min d-max] n whole?))
    (let [inside (scale/ticks-inside-domain (nice-legend-values d-min d-max n whole?)
                                            [d-min d-max])]
      (if (>= (count inside) 2)
        inside
        (vec (sort (distinct (concat [d-min d-max] inside))))))))

(defn- channel-quantity
  "The quantity a draft layer's mark draws `channel` as, and how ink
   grows with it, as `[quantity ink-exponent]`."
  [draft-layer channel]
  [(or (layer-type/mark-varies (:mark draft-layer) channel)
       (layer-type/default-quantities channel))
   (layer-type/ink-exponent (:mark draft-layer) channel)])

(def ^:private per-row-buffer-keys
  "Where a plan layer carries the per-row values for an appearance
   channel, keyed by channel. What `warn-undrawn-varies!` looks for to
   tell a declaration that is drawn from one that is only made."
  {:size :sizes :alpha :alphas})

(defn- warn-undrawn-varies!
  "Warn when a mark declares that it varies a channel from row to row,
   a column is mapped to that channel, and the layer carries no per-row
   values for it.

   The declaration is what earns the legend and silences the
   nothing-on-this-plot-varies warning, so a mark that declares one and
   draws a single value for the whole layer produces a plot advertising
   an encoding it does not apply. `register!` checks that the layer
   types sharing a mark agree with each other; only the extracted layer
   can say whether the mark carries the values through to the renderer.

   Reported once per mark and channel, however many panels drew it."
  [panel-data]
  (let [drawn? (fn [layer buffer-key]
                 (some (fn [g] (let [b (get g buffer-key)]
                                 (and (some? b) (pos? (count b)))))
                       (:groups layer)))
        offenders (for [pd panel-data
                        [rv layer] (map vector (:resolved pd) (:layers pd))
                        [channel buffer-key] per-row-buffer-keys
                        :when (and (resolve/column-ref? (get rv channel))
                                   (:data rv)
                                   (seq (:groups layer))
                                   (layer-type/mark-varies (:mark rv) channel)
                                   (not (drawn? layer buffer-key)))]
                    [(:mark rv) channel])]
    (doseq [[mark channel] (distinct offenders)]
      (println (str "Warning: the " mark " mark declares that it varies "
                    channel " from row to row, and drew no per-row "
                    (name channel) " values. Its legend explains an encoding"
                    " the panel does not show. Either draw " channel
                    " per row in the mark's extractor, or take " channel
                    " out of the layer type's :varies.")))))

(defn- thin-to
  "At most `k` of `vs`, evenly spaced, keeping the first and the last.

   The tick generators answer with nicely-rounded values rather than
   with exactly the count they are asked for -- wadogo reads `n` as a
   target and returns whatever the 1-2-5 step gives -- so a hard limit
   has to be applied after the fact."
  [vs k]
  (let [n (count vs)]
    (if (or (<= n k) (< k 2))
      (vec vs)
      (mapv #(nth vs %)
            (distinct (map #(long (Math/round (* (/ (double %) (dec k))
                                                 (dec n))))
                           (range k)))))))

(defn- size-legend-rows-that-fit
  "How many rows of swatches the canvas has room for at this range.

   While the range was fixed at 2 to 8 every row was eighteen tall and
   the question never arose -- the tick generator's seven rows fit any
   plot worth drawing. A range the writer widens makes each row as
   tall as the mark it draws, and seven rows of forty-two ran off the
   bottom of the canvas. The tick generator is still asked for the
   same five; this only takes rows away when they would not fit."
  [height range-hi]
  (let [row-h (max 18.0 (+ 2.0 (* 2.0 (double range-hi))))
        ;; What is left of the canvas under the title, the axis and the
        ;; legends above this one -- measured against the standard
        ;; chrome rather than the layout, which has not run yet.
        room (- (double height) 120.0)]
    (max 2 (long (Math/floor (/ room row-h))))))

(defn- build-size-legend
  "Build size legend when :size maps to a numerical column. Returns nil
   when all values are nil/NaN (suppressing the legend).
   `opts-title` overrides the inferred column-name title (from a
   user-supplied `:size-label` plot option). `height` is the plot's, so
   that a wide range takes fewer rows rather than more room than there
   is."
  [resolved-all opts-title height]
  (let [size-draft-layers (filter #(varies-aesthetic? :size %) resolved-all)]
    (when (seq size-draft-layers)
      (let [size-col (:size (first size-draft-layers))
            spec (:size-scale (first size-draft-layers))
            scale-type (or (:type spec) :linear)
            [quantity ink-exponent] (channel-quantity (first size-draft-layers) :size)]
        (when-let [[s-min s-max] (plot-aesthetic-extent resolved-all :size)]
          (let [;; The values the legend labels span the scale's own
                ;; domain, not the data's, so a `:domain` that widens
                ;; what a size means is what the reader is told.
                [dom-lo dom-hi] (scale/channel-domain spec s-min s-max)
                [_ range-hi] (or (:range spec) (:size defaults/channel-ranges))
                values (thin-to (continuous-channel-ticks
                                 scale-type dom-lo dom-hi 5
                                 (whole-aesthetic-values?
                                  size-draft-layers :size spec))
                                (size-legend-rows-that-fit height range-hi))
                magnitude-fn (channel-mapper spec s-min s-max
                                             (:size defaults/channel-ranges)
                                             ink-exponent)]
            {:title (or opts-title size-col)
             :type :size
             :min s-min :max s-max
             :scale-type scale-type
             ;; What the mark draws the channel as, so the swatch beside
             ;; a value is the shape the panel varies. Graduated circles
             ;; beside a width encoding have the reader comparing
             ;; diameters while the panel shows thicknesses.
             :quantity quantity
             :swatch (:swatch (layer-type/quantities quantity))
             ;; A row whose swatch has no size explains nothing, and
             ;; `:from-zero` puts one there: the domain starts at zero
             ;; and zero draws nothing, so the legend read "0" beside
             ;; an empty space.
             :entries (vec (for [v values
                                 :let [magnitude (magnitude-fn v)]
                                 :when (> magnitude 0.001)]
                             {:value v
                              :magnitude magnitude}))}))))))

(defn- build-alpha-legend
  "Build alpha legend when :alpha maps to a numerical column. Returns nil
   when all values are nil/NaN (suppressing the legend).
   `opts-title` overrides the inferred column-name title (from a
   user-supplied `:alpha-label` plot option)."
  [resolved-all opts-title]
  (let [alpha-draft-layers (filter #(varies-aesthetic? :alpha %) resolved-all)]
    (when (seq alpha-draft-layers)
      (let [alpha-col (:alpha (first alpha-draft-layers))
            spec (:alpha-scale (first alpha-draft-layers))
            scale-type (or (:type spec) :linear)
            [_ ink-exponent] (channel-quantity (first alpha-draft-layers) :alpha)]
        (when-let [[a-min a-max] (plot-aesthetic-extent resolved-all :alpha)]
          (let [[dom-lo dom-hi] (scale/channel-domain spec a-min a-max)
                values (continuous-channel-ticks
                        scale-type dom-lo dom-hi 5
                        (whole-aesthetic-values?
                         alpha-draft-layers :alpha spec))
                alpha-fn (channel-mapper spec a-min a-max
                                         (:alpha defaults/channel-ranges)
                                         ink-exponent)]
            {:title (or opts-title alpha-col)
             :type :alpha
             :min a-min :max a-max
             :scale-type scale-type
             ;; A row drawn at no opacity explains nothing, as a row
             ;; with no size does not: `:from-zero` anchors the domain
             ;; at zero, and a value of zero is drawn invisible.
             :entries (vec (for [v values
                                 :let [alpha (alpha-fn v)]
                                 :when (> alpha 0.001)]
                             {:value v
                              :alpha alpha}))}))))))

(defn- build-shape-legend
  "Build the shape legend from the category-to-symbol assignment
   `collect-shapes` already made. Returns nil when no draft layer maps
   `:shape` to a column.
   `opts-title` overrides the inferred column-name title (from a
   user-supplied `:shape-label` plot option)."
  [{:keys [all-shapes shape-cols shape-map]} opts-title]
  (when (seq all-shapes)
    {:title (or opts-title
                (if (next shape-cols) (columns-title shape-cols) (first shape-cols)))
     :type :shape
     :entries (vec (for [cat all-shapes]
                     {:label (defaults/fmt-category-label cat)
                      :shape (shape-map cat)}))}))

(defn- merge-shape-into-color-legend
  "When one column drives both `:color` and `:shape`, the two legends
   would repeat the same categories under the same title. Fold the
   symbols into the color legend's entries instead, so each key draws
   its own symbol in its own color, and drop the separate shape legend.
   This is what ggplot2 does with matching guides.

   Merges only when both legends carry the same title and the same
   labels in the same order -- a user who titled one of them with a
   `:label` of its own asked for two distinct legends.

   Returns [legend shape-legend], one of which may be nil."
  [legend shape-legend]
  (if (and (:entries legend)
           (:entries shape-legend)
           (= (:title legend) (:title shape-legend))
           (= (mapv :label (:entries legend))
              (mapv :label (:entries shape-legend))))
    [(update legend :entries
             (fn [entries]
               (mapv (fn [entry shape-entry]
                       (assoc entry :shape (:shape shape-entry)))
                     entries (:entries shape-legend))))
     nil]
    [legend shape-legend]))

;; ---- Main Entry Point ----

(def ^:private polar-supported-marks
  "Marks that render correctly under polar coordinates."
  #{:point :bar :rect :text :rug})

(defn- validate-polar-marks
  "Check that all resolved draft layers use marks compatible with polar coordinates.
   Throws an ex-info with details when an unsupported mark is found."
  [resolved-draft-layers coord-type]
  (when (= coord-type :polar)
    (doseq [v resolved-draft-layers
            :let [m (:mark v)]
            :when (and m (not (polar-supported-marks m)))]
      (throw (ex-info (str "Mark :" (name m) " is not supported with polar coordinates. "
                           "Supported polar marks: " (sort polar-supported-marks))
                      {:mark m :supported polar-supported-marks})))))

(def ^:private drawn-axis-marks
  "The marks that measure an axis told not to scale in drawing units.

   Most of them do it by placing through the panel's `coord-fn`, which
   is where the measurement from the panel corner lives. The four rules
   and bands place a written value rather than a row, so each asks the
   same question of its own axis and measures from the same corner.

   The rest read the oriented scales (`sx` / `sy`) directly, so the
   request never reaches them: `:bar` drew full-height bars and
   `:boxplot` drew an empty panel, both in silence. Deriving this from
   the renderer is not possible at plan time, so it is a list -- a new
   mark that places through the oriented scales belongs on the other
   side of it, and the test below renders both sides to keep the list
   honest."
  #{:area :contour :errorbar :line :point :pointrange :rug :step :text :tile
    :rule-h :rule-v :band-h :band-v})

(defn- validate-unscaled-axis-marks
  "Refuse a request to measure an axis in drawing units on a mark that
   cannot honour one, by either route.

   Both routes reach the same place. `{:in :drawing-area}` says it of
   the whole layer and a per-axis `{:scale false}` says it of one, and
   a mark that reads the oriented scales directly ignores either: a
   bar drew one rectangle across half the panel and a histogram drew
   an empty panel, both without a word. The whole-layer route used to
   die on `Number.doubleValue() because \"x\" is null` instead, so
   refusing it costs no working plot -- and leaving it drawing while
   refusing the per-axis form would be the same request answered two
   ways in one release."
  [resolved-draft-layers]
  (doseq [v resolved-draft-layers
          :let [whole-layer? (= :drawing-area (:in v))
                axes (cond-> []
                       (or whole-layer? (:x-drawn? v)) (conj :x)
                       (or whole-layer? (:y-drawn? v)) (conj :y))
                m (:mark v)]
          :when (and (seq axes) m (not (drawn-axis-marks m)))]
    (throw (ex-info (str (if whole-layer?
                           "{:in :drawing-area} places a whole layer in drawing units"
                           (str "A :scale false on " (str/join " and " axes)
                                " measures in drawing units"))
                         " from the top left of the panel background, and the "
                         m " mark places through the axis scales instead, so it"
                         " cannot read one. The marks that can: "
                         (str/join ", " (sort drawn-axis-marks)) "."
                         " A " m " layer is placed by its data.")
                    {:mark m :axes axes :in (:in v) :supported drawn-axis-marks}))))

(defn- validate-drawn-channel-marks
  "Refuse a column told not to scale on a mark that draws one value for
   the whole layer.

   `{:size {:column :r :scale false}}` asks for the column's own values
   as radii -- ggplot2's `scale_size_identity()`. A mark that draws one
   radius has none to give, and answered by drawing exactly what it
   drew before: `pj/save` of a lollipop with and without the option
   produced byte-identical PNGs.

   This is the appearance twin of `validate-unscaled-axis-marks`, and
   is refused rather than warned for the same reason: the spelling is
   new, so no plot can break, and it asks for something the mark cannot
   do rather than something it merely ignores."
  [resolved-draft-layers]
  (doseq [v resolved-draft-layers
          channel [:size :alpha]
          :let [m (:mark v)
                drawn? (get v (keyword (str (name channel) "-drawn?")))]
          :when (and m drawn? (not (reads-per-row? channel m)))]
    (throw (ex-info (str "A :scale false on " channel " draws the column's own"
                         " values, one per row, and the " m " mark draws one "
                         (name channel) " for the whole layer, so it cannot read"
                         " one. The marks that can: "
                         (str/join ", " (sort (layer-type/marks-varying channel)))
                         ". For one " (name channel) " over the layer, write the"
                         " value itself.")
                    {:mark m :channel channel
                     :supported (layer-type/marks-varying channel)}))))

(defn- warn-unread-channel-columns
  "Warn when a channel names a column and no mark in the plot varies it.

   The scaled spelling, unlike the drawn one above, has been accepted
   since before 0.8.1, so refusing it would break plots that draw --
   badly, but they draw. What it must not do is stay silent: the layer
   ignored the column and the plot grew a legend for it, so the picture
   advertised an encoding it did not contain.

   Asked of the whole plot rather than of each layer, because a column
   mapped on the pose flows into every layer: a point layer beside a
   line layer is the case the channel exists for, and warning about the
   line there would be noise. The legend is suppressed per layer --
   see `build-size-legend`."
  [resolved-all]
  (doseq [channel [:size :alpha]
          :let [named (filter #(and (resolve/column-ref? (get % channel))
                                    (:data %))
                              resolved-all)
                marks (into #{} (keep :mark named))]
          :when (and (seq named) (not-any? #(reads-per-row? channel %) marks))]
    (println (str "Warning: " channel " names the column "
                  (pr-str (get (first named) channel))
                  ", and no mark on this plot varies " (name channel)
                  " from row to row"
                  (when (seq marks) (str " -- " (str/join ", " (sort marks))))
                  ". The marks that do: "
                  (str/join ", " (sort (layer-type/marks-varying channel)))
                  ". For one " (name channel) " over the layer, write the value"
                  " itself; the column is ignored and earns no legend."))))

(defn- warn-undrawn-tile-color
  "Warn, once per plot, about a colour a tile does not draw: `:color`
   beside `:fill`, where the cells are painted from `:fill` and
   `resolve` dropped the `:color`, or a written colour with no `:fill`,
   where the tile bins. `resolve` marks either with
   `:undrawn-tile-color`."
  [resolved-all]
  (doseq [[fill color] (distinct (keep :undrawn-tile-color resolved-all))]
    (println
     (if fill
       (str "Warning: lay-tile was given :fill " (pr-str fill)
            " and :color " (pr-str color) ". The cells are painted"
            " from :fill, and :color is not drawn on a tile that"
            " has one.")
       (str "Warning: lay-tile was given the colour " (pr-str color)
            " as :color, and a written colour is not drawn on a tile."
            " A tile's cells are coloured from :fill, from a :color"
            " column, or, with neither, by the count of rows in each bin.")))))

(defn- warn-undrawn-rule-color
  "Warn, once per plot, about a colour column written on a rule or a
   band, which is drawn once from written values; `pose` dropped the
   column and marked the layer with `:undrawn-rule-color`."
  [resolved-all]
  (doseq [[lt col] (distinct (keep :undrawn-rule-color resolved-all))]
    (println (str "Warning: lay-" (name (or lt :rule)) " was given the column "
                  (pr-str col) " as :color, and it is not drawn: a rule or a band"
                  " is drawn once, from written values, so :color takes a"
                  " written colour such as \"red\"."))))

(defn- warn-unread-rule-columns
  "Warn, once per plot, about columns written on a rule or a band of a
   leaf that the panel does not draw; `pose/leaf->draft` left them out
   of the layer and marked it with `:unread-rule-columns`."
  [resolved-all]
  (doseq [[lt pairs] (distinct (keep :unread-rule-columns resolved-all))
          :let [mark (if (keyword? lt) (:mark (layer-type/lookup lt)) (:mark lt))
                noun (if (#{:band-h :band-v} mark) "band" "rule")]]
    (println (str "Warning: "
                  (if (keyword? lt) (str "pj/lay-" (name lt)) (str "A " noun " layer"))
                  " names "
                  (str/join " and " (map (fn [[axis col]] (str (pr-str col) " on " axis)) pairs))
                  (if (next pairs) ", columns" ", a column")
                  " the panel does not draw, so " (if (next pairs) "they are" "it is")
                  " not read, and the " noun " is drawn on the panel with its other layers."
                  " Name the panel's own columns, or none."))))

(defn- warn-undrawn-density-color
  "Warn, once per plot, about a `:color` on a 2D density or a contour.
   The density is computed from all rows together, so the colour
   changes nothing drawn; `resolve` dropped it and marked the layer
   with `:undrawn-density-color`."
  [resolved-all]
  (doseq [[lt color] (distinct (keep :undrawn-density-color resolved-all))]
    (println (str "Warning: lay-" (name (or lt :density-2d)) " was given :color "
                  (pr-str color) ", and it is not drawn: one density is"
                  " computed from all the rows, and it is coloured by its"
                  " own level."))))

(defn- warn-unread-tooltip-mappings
  "Warn when a `:tooltip` mapping reaches no mark that draws hover text.

   Asked of the whole plot, as the channel warning above is, because a
   `:tooltip` written on the pose flows into every layer: a point layer
   beside a line layer is the case the aesthetic exists for, and warning
   about the line there would be noise.

   Asked of what the layers produced rather than of a table of marks. A
   mark that attaches hover text puts it on the plan layer, so the plan
   answers which marks did, and an extension that starts attaching one
   is counted without declaring itself. `extract/tooltip-drawing-marks`
   is read for the message alone.

   Silent until this check: the mapping was accepted, the stylesheet and
   the browser script were injected, and nothing was drawn."
  [resolved-all panels]
  (let [asked (filter #(or (:tooltip-col %) (:fixed-tooltip %)) resolved-all)
        drawn? (fn [layer] (or (:fixed-tooltip layer)
                               (some :tooltips (:groups layer))))]
    (when (and (seq asked)
               (not-any? drawn? (mapcat :layers panels)))
      (let [marks (into #{} (keep :mark asked))]
        (println (str "Warning: :tooltip is mapped, and no mark on this plot"
                      " draws hover text"
                      (when (seq marks)
                        (str " -- " (str/join ", " (sort marks))))
                      ". The marks that do: "
                      (str/join ", " (sort extract/tooltip-drawing-marks))
                      ". The mapping is accepted and draws nothing."))))))

(defn- validate-unscaled-axis-coord
  "Refuse a per-axis `:scale false` under a coord that rearranges the
   axes.

   An unscaled `:x` or `:y` is a distance measured from the panel
   background's top left, which names one screen direction. `:coord
   :flip` swaps which screen direction the mapping's `:y` reaches and
   `:polar` gives it no straight direction at all, so the distance no
   longer says where the mark goes -- and the renderer drew every mark
   into one corner rather than saying so.

   Which screen direction an unscaled axis should mean once the coord
   has moved it is an open question, not an oversight. Refusing keeps
   it open. The whole-layer `{:in :drawing-area}` does not face it:
   both of its coordinates are drawing units from the same corner, so
   there is no axis to follow through the swap."
  [resolved-draft-layers coord-type]
  (when (contains? #{:flip :polar} coord-type)
    (doseq [v resolved-draft-layers
            :let [axes (cond-> []
                         (:x-drawn? v) (conj :x)
                         (:y-drawn? v) (conj :y))]
            :when (seq axes)]
      (throw (ex-info (str "A :scale false on " (str/join " and " axes)
                           " measures in drawing units from the top left of the"
                           " panel background, and :coord " coord-type
                           " moves that axis elsewhere, so the two cannot be"
                           " combined. Either drop the :coord, or place the whole"
                           " layer with {:in :drawing-area}, whose two coordinates"
                           " are drawing units from that corner whatever the coord.")
                      {:coord coord-type :axes axes})))))

(defn- describe-spec
  "A scale spec as it should read in a message. A layer that names none
   still reads a scale -- the default one -- and printing `nil` for it
   said nothing useful."
  [spec]
  (if (nil? spec) "the default" (pr-str spec)))

(defn- validate-axis-spec-agreement
  "Refuse two layers of one panel that name different scales for an
   axis.

   A panel has one x axis and one y axis, and every layer is drawn
   against them, so the panel can carry only one spec per axis. A layer
   that names none is no disagreement -- it is drawn against whichever
   axis the panel has -- which is where this differs from the
   appearance channels below, where each layer scales its own values.

   Nothing could reach this before a mapping could name an axis scale:
   the spec came from the pose's options, so every layer carried the
   same one."
  [draft-layers]
  (doseq [[channel scale-key] [[:x :x-scale] [:y :y-scale]]
          :let [named (distinct (keep scale-key draft-layers))]
          :when (> (count named) 1)]
    (throw (ex-info (str "Layers name different scales for the " channel
                         " axis: " (pr-str (vec named)) ". A panel has one "
                         (name channel) " axis, and every layer is drawn"
                         " against it, so it can carry only one. Set it once"
                         " with (pj/scale pose " channel " ...), or write the"
                         " same :scale in each mapping.")
                    {:channel channel :specs (vec named)}))))

(defn- settle-channel-specs
  "Refuse two layers that read one appearance aesthetic through
   different scales, or draw it as different quantities. Return the
   draft layers with the one settled scale written onto every layer
   that reads the aesthetic.

   One legend explains one scale. Two layers whose sizes run through a
   log scale and a linear one need two, and so do a point layer and a
   width-varying layer sharing a size column -- the legend can draw
   circles or strokes, not both. Until a plot can carry two legends for
   one channel, drawing the picture would mean labelling one of the two
   encodings wrongly.

   A layer that names no scale has no opinion about it, as on an axis,
   and only the layers that named one are compared. A layer that writes
   the type the default already has agrees with one that names the same
   thing, so both are resolved to a whole spec before they are
   compared -- otherwise `{:scale :linear}` beside `{:scale :linear}`
   written differently was refused for disagreeing with itself.

   Settling is the other half, and an axis needs no equivalent: a panel
   carries one axis scale and draws every layer against it, while each
   layer here scales its own values through the spec written on it.
   Without writing the settled spec onto the silent layers, dropping
   them from the comparison would leave them drawn through the default
   while the plot's legend explained the named scale -- the error
   removed and the disagreement left in place.

   Only layers that read the channel are asked, and what counts as
   reading it differs. `:size` and `:alpha` are read by the marks that
   declare they vary them: a column mapped on the pose flows into every
   layer, and a mark that draws one size for the whole layer has no
   scale to disagree about. `:color` and `:fill` have no such
   declaration -- a mark that paints at all paints through the palette
   or the gradient -- so every layer mapping a scaled column to them is
   asked instead.

   The two colour aesthetics went unchecked until now, so the first
   layer's scale silently decided for both and a log scale written on
   the second changed nothing."
  [draft-layers]
  (reduce
   (fn [layers [channel reads?]]
     (let [scale-key (defaults/channel->scale-key channel)
           reads-it? #(and (reads? %) (:data %))
           varying (filter reads-it? layers)
           named (filter #(seq (get % scale-key)) varying)
           resolve-spec #(merge {:type (defaults/default-scale-type channel)}
                                (get % scale-key))
           specs (distinct (map resolve-spec named))
           drawn-as (distinct (map #(layer-type/mark-varies (:mark %) channel)
                                   varying))]
       (when (> (count specs) 1)
         (throw (ex-info (str "Layers read " channel " through different scales: "
                              (str/join ", " (map describe-spec specs))
                              ". One legend explains one"
                              " scale, so the plot cannot say which of the two a"
                              " mark's " (name channel) " means. Set the scale"
                              " once with (pj/scale pose " channel " ...), or"
                              " write the same :scale in each mapping.")
                         {:channel channel :specs (vec specs)})))
       (when (> (count drawn-as) 1)
         (throw (ex-info (str "Layers draw " channel " as different quantities: "
                              (pr-str (vec drawn-as)) ", so one legend cannot"
                              " explain both -- a swatch is a circle or a stroke,"
                              " not both at once. Map " channel " on the layer"
                              " that should carry it rather than on the pose.")
                         {:channel channel :quantities (vec drawn-as)})))
       (if-let [settled (first specs)]
         (mapv #(cond-> % (reads-it? %) (assoc scale-key settled)) layers)
         layers)))
   (vec draft-layers)
   [[:size #(and (resolve/column-ref? (:size %))
                 (reads-per-row? :size (:mark %)))]
    [:alpha #(and (resolve/column-ref? (:alpha %))
                  (reads-per-row? :alpha (:mark %)))]
    [:color resolve/scaled-color-column?]
    [:fill #(resolve/column-ref? (:fill %))]
    ;; The symbols a category draws are decided once per plan
    ;; (`collect-shapes`), from the first layer's scale, so a second
    ;; scale was drawn through the first with no message.
    [:shape #(resolve/column-ref? (:shape %))]]))

(defn- warn-conflicting-specs
  "Warn when draft layers disagree about the coord.

   The axis scales were warned about here too, and using the first
   layer's; they are refused by `validate-axis-spec-agreement` now that
   a mapping can name one."
  [draft-layers]
  (let [coords (distinct (keep :coord draft-layers))]
    (when (> (count coords) 1)
      (println (str "Warning: Layers have conflicting coord types " (vec coords)
                    ". Using first layer's coord: " (first coords) ".")))))

;; ================================================================
;; Grid Layout
;; ================================================================

(defn- axis-columns
  "The columns of the data as written a draft layer draws on `axis`: the
   columns a series reads, which `pose/leaf->draft` records where the
   layer draws one, else the layer's one column. Nil where it draws none."
  [draft-layer axis]
  (when-let [c (get draft-layer axis)]
    (or (get draft-layer ({:x :__x-columns :y :__y-columns} axis))
        [c])))

(defn- infer-grid
  "Infer grid structure from panel groups (one panel per group).
   Grid position determined by:
   - Faceted draft layers: :facet-col -> grid col, :facet-row -> grid row
   - Non-faceted draft layers: :x column -> grid col, :y column -> grid row
   Returns {:grid-cols N :grid-rows N :panels [{:draft-layers [...] :row R :col C ...}]}"
  [panel-groups {:keys [grid-cols grid-rows] :as user-grid}]
  (let [;; Detect faceting: check if any panel group has :facet-col or :facet-row
        first-draft-layers (mapv #(first (:draft-layers %)) panel-groups)
        overlay-labelled (filterv :overlay-labelled
                                  (mapcat :draft-layers panel-groups))
        has-facet-col? (some :facet-col first-draft-layers)
        has-facet-row? (some :facet-row first-draft-layers)
        faceted? (or has-facet-col? has-facet-row?)

        ;; Collect grid axis values
        ;; What distinguishes the panels in each direction of the grid.
        ;; Two things can divide a pose at once: a facet, which slices
        ;; one column's values, and the columns the layers draw. A
        ;; facet claims the direction it was written for. The columns
        ;; claim `:x` across and `:y` down, and where a facet has taken
        ;; that direction they move to the other one if it is free.
        ;;
        ;; Read per direction. `faceted?`, true when either direction
        ;; is faceted, sent both directions down the facet branch, so a
        ;; pose faceted across and divided by column down looked for
        ;; facet-row values, found none, and lost the columns that were
        ;; labelling its rows.
        x-varies? (> (count (distinct (map :x first-draft-layers))) 1)
        y-varies? (> (count (distinct (map :y first-draft-layers))) 1)
        col-key (cond has-facet-col? :facet-col
                      (and has-facet-row? y-varies? (not x-varies?)) :y
                      :else :x)
        row-key (cond has-facet-row? :facet-row
                      (and has-facet-col? x-varies? (not y-varies?)) :x
                      :else :y)
        facet-key? #{:facet-col :facet-row}
        ;; One reading for both directions. The two used to be written
        ;; out separately and had drifted: only the column branch
        ;; guarded its label on there being more than one value.
        axis-vals (fn [k user-grid-vals]
                    (let [vals (if (facet-key? k)
                                 (vec (distinct (keep k first-draft-layers)))
                                 (or user-grid-vals
                                     (vec (distinct (map k first-draft-layers)))))]
                      ;; A direction that divides nothing still needs one
                      ;; slot, and nil is the sentinel standing in it.
                      (if (empty? vals) [nil] vals)))
        col-vals (axis-vals col-key grid-cols)
        row-vals (axis-vals row-key grid-rows)
        place (fn [k vals v]
                (let [val (get v k)
                      i (.indexOf ^java.util.List vals val)]
                  [(max 0 i)
                   (cond (nil? val) nil
                         (facet-key? k) (defaults/value-text val)
                         ;; A single column needs no strip -- the axis
                         ;; title already names it.
                         (> (count vals) 1) (defaults/fmt-name val))]))

        ;; Position each panel
        stack-counts (atom {})
        panels (vec
                (for [pg panel-groups
                      :let [v (first (:draft-layers pg))
                            [ci col-label] (place col-key col-vals v)
                            [ri row-label] (place row-key row-vals v)
                            ;; Stacking: when multiple panel groups share the same
                            ;; grid position, offset each by one row below the base.
                            ;; sub=0 -> base position; sub>0 -> stacked below.
                            stack-key [ri ci]
                            sub (get @stack-counts stack-key 0)
                            _ (swap! stack-counts update stack-key (fnil inc 0))]]
                  {:draft-layers (:draft-layers pg)
                   :row (if (> sub 0) (+ (* ri (count col-vals)) sub) ri)
                   :col ci
                   :col-label col-label
                   :row-label row-label}))
        ;; Compute actual grid dimensions
        max-row (if (seq panels) (inc (apply max (map :row panels))) 1)
        max-col (if (seq panels) (inc (apply max (map :col panels))) 1)
        layout-type (cond
                      faceted? :facet-grid
                      (and (= 1 max-row) (= 1 max-col)) :single
                      ;; A leaf draws one panel, and a facet over columns
                      ;; is drawn as a composite, so no other grid reaches
                      ;; here.
                      :else (throw (ex-info (str "Internal: a leaf without a facet"
                                                 " laid out " max-row "x" max-col
                                                 " panels; a leaf draws one panel.")
                                            {:rows max-row :cols max-col})))]
    {:grid-cols max-col
     :grid-rows max-row
     :layout-type layout-type
     :x-vars (vec (distinct (map :x first-draft-layers)))
     ;; On `:y` the first layer of a panel that draws a column: a
     ;; histogram or a density computes what it draws there and holds
     ;; no `:y`, and points after it on the panel do.
     :y-vars (vec (distinct (map #(some :y (:draft-layers %)) panel-groups)))
     ;; The columns drawn by layers overlaid on one panel whose
     ;; columns disagree. They share an axis, so the axis has to name
     ;; all of them -- naming the first titled it after whichever
     ;; layer came first while the rest were drawn under it unnamed.
     ;; Kept apart from `:x-vars` because those differ per panel in an
     ;; ordinary multi-panel plot, where each panel's own strip
     ;; already names its column and the axis should not list them.
     ;; The columns the axis title names: those of the panel's first
     ;; layer, then those of the overlaid layers, each once, in the
     ;; order written. A series counts as the columns it reads, as
     ;; one-column layers drawing them do (`axis-columns`).
     :x-title-columns (vec (distinct (concat (axis-columns (first first-draft-layers) :x)
                                             (mapcat #(axis-columns % :x) overlay-labelled))))
     :y-title-columns (vec (distinct (concat (some #(axis-columns % :y)
                                                   (:draft-layers (first panel-groups)))
                                             (mapcat #(axis-columns % :y) overlay-labelled))))
     :facet-col-vals (when has-facet-col? col-vals)
     :facet-row-vals (when has-facet-row? row-vals)
     :panels panels}))

(defn order-categories-by
  "`items` in the order `data-order` lists the category `(category-of
   item)` names, the ones it does not list after, as they came. See
   `order-categories`, which is this with the items the categories
   themselves."
  [category-of items data-order]
  (if (seq data-order)
    (let [rank (zipmap data-order (range))
          n (count rank)]
      (vec (sort-by #(get rank (category-of %) n) items)))
    (vec items)))

(defn order-categories
  "`categories` in the order `data-order` lists them, the ones it does
   not list after, as they came. `data-order` is the categories in the
   order of the rows of the dataset the sharing panels all read, or nil
   where they read no one dataset.

   Panels sharing a categorical axis pool their categories panel by
   panel, which is the order of the panels and not of the data: bars of
   `:class` split by `:drv` listed the first panel's classes, then what
   the second added. Ordered by the data, the split has the axis of the
   same plot unsplit, whatever order its panels come in."
  [categories data-order]
  (order-categories-by identity categories data-order))

(defn- coordinate-facet-domains
  "Replace each panel's :x-dom and/or :y-dom with the cross-panel
   aggregate so faceted layouts share scales. Numeric domains
   merge as `[min(lows), max(highs)]`; categorical domains union
   their distinct values. Controlled by the `:share-scales` option,
   read through `defaults/share-scales-axes`: an axis it names is
   coordinated, an axis it leaves out is per-panel, and with nothing
   written both are coordinated.

   Only applied when the layout is `:facet-grid`, and aggregated among
   the panels drawing the same column, which `:x-var` and `:y-var`
   name. A facet shares a scale across the slices of one column, and
   panels holding different columns are not slices of one another --
   aggregating across them merges a count with a temperature. A pose
   faceted across and divided by column down is both faceted and
   multi-variable, so the layout alone cannot say which panels belong
   together; grouping by the column says it for every layout at once,
   and where each panel draws its own column every group holds one
   panel and nothing is merged.

   Shared categories are listed in the order of the data
   (`order-categories`), which a panel carries as `:x-order` and
   `:y-order`."
  [panel-domains share-scales-opt]
  (let [shared (or (defaults/share-scales-axes share-scales-opt) #{:x :y})
        share-x? (contains? shared :x)
        share-y? (contains? shared :y)
        axis-name (fn [k] (if (= k :x-dom) "x" "y"))
        ;; The whole option, not the value on its own, and the value
        ;; that keeps the other axis shared.
        free-opt (fn [k] (if (= k :x-dom)
                           "{:share-scales #{:y}}"
                           "{:share-scales #{:x}}"))
        ;; A panel with no domain of its own -- a facet cell with no
        ;; rows, drawn on the `[0 1]` fallback -- does not vote, so it
        ;; does not pull the shared domain to zero.
        agg (fn [k pds]
              (let [votes-k (if (= k :x-dom) :x-votes? :y-votes?)
                    doms (filter seq (keep #(when (get % votes-k true) (k %)) pds))]
                (when (seq doms)
                  (let [numeric? #(number? (first %))
                        kinds (group-by numeric? doms)]
                    ;; Every panel has to agree what kind of axis this
                    ;; is. Read from the first panel alone, a
                    ;; categorical domain beside a numeric one took the
                    ;; categorical branch and concatenated the two --
                    ;; the categories followed by the range endpoints,
                    ;; drawn as a band axis with no word said.
                    (when (and (seq (get kinds true)) (seq (get kinds false)))
                      (throw (ex-info
                              (str "The panels disagree about what the " (axis-name k)
                                   " axis holds, so they cannot share it: "
                                   (pr-str (first (get kinds false)))
                                   " holds categories and "
                                   (pr-str (first (get kinds true)))
                                   " holds numbers. Draw each panel to its own"
                                   " domain with (pj/options " (free-opt k)
                                   "), or give the panels a column of one type.")
                              {:axis (axis-name k)
                               :categorical (vec (get kinds false))
                               :numerical (vec (get kinds true))})))
                    (if (numeric? (first doms))
                      [(reduce min (map first doms))
                       (reduce max (map second doms))]
                      (order-categories (distinct (mapcat seq doms))
                                        (some (if (= k :x-dom) :x-order :y-order) pds)))))))
        ;; One aggregate per column drawn on the axis, keyed by that
        ;; column, so a panel reads the aggregate of the panels it is a
        ;; slice of.
        aggs-by-column (fn [dom-k var-k]
                         (into {}
                               (map (fn [[column pds]] [column (agg dom-k pds)]))
                               (group-by var-k panel-domains)))
        x-aggs (when share-x? (aggs-by-column :x-dom :x-var))
        y-aggs (when share-y? (aggs-by-column :y-dom :y-var))
        ;; Whether a shared axis reads whole numbers is decided once,
        ;; over every panel that votes on its domain, as the domain is.
        ;; Decided per panel, one axis range was ticked 1 2 3 on the
        ;; panels holding whole numbers and 1.0 1.2 ... 3.0 on a panel
        ;; holding 1.5 and 2.5, so the gridlines of panels sharing the
        ;; axis disagreed.
        wholes-by-column (fn [whole-k votes-k var-k]
                           (into {}
                                 (map (fn [[column pds]]
                                        [column (every? #(get % whole-k)
                                                        (filter #(get % votes-k true) pds))]))
                                 (group-by var-k panel-domains)))
        x-wholes (when share-x? (wholes-by-column :x-whole? :x-votes? :x-var))
        y-wholes (when share-y? (wholes-by-column :y-whole? :y-votes? :y-var))]
    (mapv (fn [pd]
            (let [x-agg (get x-aggs (:x-var pd))
                  y-agg (get y-aggs (:y-var pd))]
              (cond-> pd
                x-agg (assoc :x-dom x-agg
                             :x-whole? (get x-wholes (:x-var pd)))
                y-agg (assoc :y-dom y-agg
                             :y-whole? (get y-wholes (:y-var pd))))))
          panel-domains)))

;; ---- Fitting text marks into the panel ----

;; A text mark is sized in pixels, not in data units, so a data label
;; sitting at the largest value runs past the drawing area however wide
;; the axis is -- the classic cut-off bar label. The fix is to give the
;; axis a little more data range. Everything below computes how much.

(def ^:private text-fit-slack
  "Pixels of clearance left between a fitted text mark and the panel
   edge, so a fitted label is not shaved by antialiasing and so a
   second fitting pass over an already-fitted domain finds nothing to
   do."
  1.0)

(defn- text-fit-items
  "Room the text marks among `plan-layers` need on one axis.

   Returns a seq of [value low high]: the value the mark is anchored at
   on this axis, and the pixel offsets from that anchor to the near and
   far edges of what the mark draws, measured in the direction the axis
   values increase. `value-key` names the group buffer this axis scales
   (:xs or :ys, swapped under :coord :flip) and `axis` is :x or :y --
   screen y grows downward while y data grows upward, so the y offsets
   are the negated screen ones."
  [plan-layers value-key axis]
  (for [layer plan-layers
        ;; A drawing-space text mark is placed on the panel, not in the
        ;; data, so widening the domain would not move it -- and its
        ;; position is a page measurement that has no business being read
        ;; as a data value. The same holds one axis at a time, which is
        ;; why the buffer rather than `axis` decides: `value-key` names
        ;; the mapping axis this pass measures, and `:coord :flip` has
        ;; already swapped which panel axis that lands on.
        :when (and (= :text (:mark layer))
                   (contains? #{nil :data} (:in layer))
                   (not (if (= :xs value-key) (:x-drawn? layer) (:y-drawn? layer))))
        :let [style (:style layer)
              ;; An offset moves the drawn text away from its anchor, so
              ;; the room it needs moves with it. Screen y grows downward
              ;; while y data grows upward, which is why the y offset is
              ;; negated along with the extents.
              off (double (or (if (= axis :x) (:offset-x layer) (:offset-y layer)) 0))
              off (if (= axis :x) off (- off))]
        g (:groups layer)
        :let [labels (:labels g)
              vs (value-key g)]
        :when (and labels vs)
        i (range (min (count labels) (count vs)))
        :let [v (nth vs i)]
        :when (number? v)
        :let [[left right top bottom] (text/extent style (nth labels i))
              pad text/fit-pad]]
    (if (= axis :x)
      [v (- (+ off left) pad) (+ off right pad)]
      [v (- (+ off (- bottom)) pad) (+ off (- top) pad)])))

(defn- fit-domain
  "Widen the numeric domain [d0 d1] until every item fits inside an axis
   `w` pixels long. `items` come from text-fit-items.

   Returns the domain unchanged when nothing overflows, and also when a
   single item is wider than the whole axis -- no amount of widening
   fits that one, and trying would grow the domain without bound.

   Iterates because widening lowers the pixels-per-data-unit rate, so
   the room just added is worth slightly less than it was measured at.
   Each pass only widens and only by the overflow it still measures, so
   the sequence converges from below."
  [[d0 d1] items w log? baseline?]
  (let [;; On a panel of bars or areas, an end at zero is the baseline
        ;; they rest on (`compute-global-y-domain` puts it there
        ;; unpadded). Widening past it for a label on a short bar lifted
        ;; every bar off the bottom of the panel; the renderer moves such
        ;; a label onto the baseline instead (`render.mark`, the :text
        ;; method, which reads the same `text/baseline-marks`). Only where every
        ;; label is anchored on the bars' side of zero: one shifted past
        ;; it with `:dy` still widens the axis.
        keep-low? (and baseline? (not log?) (zero? (double d0))
                       (every? (fn [[v _ _]] (>= (double v) 0.0)) items))
        keep-high? (and baseline? (not log?) (zero? (double d1))
                        (every? (fn [[v _ _]] (<= (double v) 0.0)) items))
        ->space (if log? #(Math/log (double %)) double)
        <-space (if log? #(Math/exp %) identity)
        w (double w)
        items (->> items
                   (filter (fn [[v _ _]] (or (not log?) (pos? (double v)))))
                   (mapv (fn [[v low high]]
                           [(->space v)
                            (- (double low) text-fit-slack)
                            (+ (double high) text-fit-slack)])))]
    (if (or (empty? items)
            (not (pos? w))
            (some (fn [[_ low high]] (>= (- high low) w)) items))
      [d0 d1]
      (let [a0 (->space d0)
            b0 (->space d1)]
        (loop [a a0 b b0 k 0]
          (let [rate (/ w (- b a))
                px (fn [v] (* (- v a) rate))
                low-over (if keep-low? 0.0 (reduce max 0.0 (map (fn [[v low _]] (- (+ (px v) low))) items)))
                high-over (if keep-high? 0.0 (reduce max 0.0 (map (fn [[v _ high]] (- (+ (px v) high) w)) items)))]
            (if (or (>= k 10) (and (< low-over 0.25) (< high-over 0.25)))
              (if (and (== a a0) (== b b0))
                [d0 d1]
                [(<-space a) (<-space b)])
              (recur (- a (/ low-over rate))
                     (+ b (/ high-over rate))
                     (inc k)))))))))

(defn- fit-panel-text
  "Widen one panel's numeric domains so its text marks are drawn in
   full. Leaves alone a domain the user pinned with pj/scale, a
   categorical domain, and any panel under :coord :polar, where the
   value-to-pixel mapping is not a straight line and this arithmetic
   would not describe it. Nor a domain in `settled` (`:x-dom`,
   `:y-dom`): one the cells of a composite sharing the axis have
   already agreed on."
  [pd pw ph m settled]
  (if (= :polar (:coord pd))
    pd
    (let [flip? (= :flip (:coord pd))
          baseline? (boolean (some (comp zero-baseline-marks :mark) (:layers pd)))
          fit (fn [pd dom-key scale-key value-key axis length]
                (let [dom (dom-key pd)
                      spec (scale-key pd)]
                  (if (or (:domain spec)
                          (contains? settled dom-key)
                          (not (and (sequential? dom)
                                    (= 2 (count dom))
                                    (number? (first dom)))))
                    pd
                    (assoc pd dom-key
                           (fit-domain dom
                                       (text-fit-items (:layers pd) value-key axis)
                                       (- (double length) m m)
                                       (= :log (:type spec))
                                       baseline?)))))]
      (-> pd
          (fit :x-dom :x-scale (if flip? :ys :xs) :x pw)
          (fit :y-dom :y-scale (if flip? :xs :ys) :y ph)))))

(defn- check-written-places
  "Report a rule or a band written past the ends of a categorical axis.

   The four marks whose geometry is written on the layer contribute the
   axis's own categories as their domain rather than the value they
   were written with, because a number is a place among categories and
   cannot join a list of them. So `parse-axis-domains` never sees an
   intercept: `(pj/lay-rule-v {:x-intercept 99})` on three categories
   was scaled to a place far to the right of the panel and clipped away
   without a word, where `(pj/lay-label {:x 99 ...})` beside it was
   refused by name.

   Asked here because this is where the panel's categories are known:
   every layer has contributed, and a `:domain` written with `pj/scale`
   has put them in its order. A layer in a drawing-space frame writes a
   distance across the panel rather than a data value and is left out,
   as it is left out of the domain itself.

   `domain` is in data order, before the `:coord :flip` swap, which is
   the order `resolve/written-values` speaks in."
  [aesthetic domain draft-layers]
  (when (and (seq domain) (not (number? (first domain))))
    (doseq [layer draft-layers]
      (scale/check-places "pj/plan" aesthetic domain
                          (resolve/written-values layer aesthetic)))))

(defn- resolve-panel-domains
  "Given a panel-data map (with :stat-results, :layers, and :draft-layers),
   compute the oriented x/y domains, scale specs, and temporal extents.
   Applies the :coord :flip swap so downstream code doesn't have to.
   Does NOT compute ticks -- that happens after panel dimensions are
   known.

   `shared-domains` is `{:x [lo hi] :y [lo hi]}` where a composite's
   `:share-scales` gave this cell an extent to use, and nil otherwise.
   It is read before the flip swap, because a shared extent is decided
   from the pose's mapping and a flip is applied to the plan."
  [pd default-x-scale default-y-scale default-coord padding shared-domains]
  (let [;; A layer placed in a drawing-space frame is on the panel, not in
        ;; the data: its numbers are drawing units, so letting them reach a
        ;; domain would stretch the axis to a page measurement. It is left
        ;; out of the domain computation and kept in the panel -- it still
        ;; has to be drawn. Stat results are index-aligned with the draft
        ;; layers they came from.
        data-space? (fn [layer] (contains? #{nil :data} (:in layer)))
        ;; A value that does not go through a scale cannot inform that
        ;; scale's domain -- it is a distance across the panel, and
        ;; letting it in would stretch the axis to a page measurement.
        ;; Asked per axis, because `{:y {:column :b :scale false}}`
        ;; leaves x scaled and only y out.
        x-informs? (fn [layer] (and (data-space? layer) (not (:x-drawn? layer))))
        y-informs? (fn [layer] (and (data-space? layer) (not (:y-drawn? layer))))
        local-plan-layers (:layers pd)
        ;; Stat results are index-aligned with the resolved layers they
        ;; came from, so a result counts for an axis when its layer
        ;; informs that axis.
        srs-for (fn [informs?]
                  (->> (map vector (:resolved pd) (:stat-results pd))
                       (filter (comp informs? first))
                       (mapv second)))
        ;; A stat that found no rows answers placeholder domains, which
        ;; are no extent of the data (`:no-rows`); they still say, as
        ;; before, that an empty panel's ticks are whole numbers.
        whole-srs (srs-for x-informs?)
        whole-srs-y (srs-for y-informs?)
        local-srs (filterv (complement :no-rows) whole-srs)
        local-srs-y (filterv (complement :no-rows) whole-srs-y)
        domain-layers (->> (map vector local-plan-layers (:stat-results pd))
                           (remove (comp :no-rows second))
                           (map first)
                           (filterv y-informs?))
        first-draft-layer (first (:draft-layers pd))
        ;; The first layer that *names* a spec, not the first layer's
        ;; value. A spec can now come from a mapping, so it may sit on
        ;; the second layer while the first says nothing; taking the
        ;; first layer's value dropped it in silence. Two layers naming
        ;; different specs are refused before this runs.
        ;;
        ;; Merged over the default so the spec carries a `:type`
        ;; whatever was written: a mapping may name `:domain` alone,
        ;; and `plan-schema/ScaleSpec` requires the type.
        x-scale-spec (merge default-x-scale (some :x-scale (:draft-layers pd)))
        y-scale-spec (merge default-y-scale (some :y-scale (:draft-layers pd)))
        coord-type (or (:coord first-draft-layer) default-coord)
        ;; The same `[0 1]` fallback `y-dom` has carried all along. A
        ;; panel where nothing informs the x domain -- every layer in a
        ;; drawing-space frame, or on an unscaled x -- left `x-dom` nil,
        ;; and a nil domain is not a domain: `lay-bar`, `lay-histogram`
        ;; and `lay-interval-h` died on
        ;; `Number.doubleValue() because "x" is null`, and the marks
        ;; that survived drew no x ticks at all.
        ;; Read before the domains, because a written `:domain` on a
        ;; temporal axis is spelled in dates and the axis holds
        ;; epoch-ms.
        resolved-draft-layers (:resolved pd)
        ;; A temporal axis picks its ticks over the extent the data
        ;; covers rather than over the padded domain, so a shared axis
        ;; has to share that extent too. Sharing the domain alone gave
        ;; two cells one range and two sets of labels -- the same span
        ;; ticked Jan to May on one cell and Apr to Oct on the other.
        ;; The shared extent arrives in the epoch milliseconds an axis
        ;; holds, and is read back as the tick generators want it.
        shared-temporal (fn [ext dom]
                          (if (and ext dom)
                            (mapv resolve/epoch-ms->local-date-time dom)
                            ext))
        x-col-exts (map :x-temporal-extent resolved-draft-layers)
        y-col-exts (map :y-temporal-extent resolved-draft-layers)
        ;; The written value reaches the tick extent only from a layer
        ;; that informs the axis, which is the same test the domain
        ;; above applies. A rule in a drawing-space frame writes a
        ;; distance across the panel, so reading it as a date put every
        ;; label of a 2024 axis somewhere between 1975 and 2020.
        x-temp-ext (shared-temporal
                    (merge-temporal-extents
                     (cons (written-temporal-extent (filter x-informs? resolved-draft-layers)
                                                    :x x-col-exts)
                           x-col-exts))
                    (:x shared-domains))
        y-temp-ext (shared-temporal
                    (merge-temporal-extents
                     (cons (written-temporal-extent (filter y-informs? resolved-draft-layers)
                                                    :y y-col-exts)
                           y-col-exts))
                    (:y shared-domains))
        ;; Whether each axis reads whole numbers, taken where the raw
        ;; extents are still visible. `finalize-panel` cannot ask this
        ;; of the padded domain it holds.
        ;; `:fill` rewrites the values it draws: whole counts become
        ;; proportions between 0 and 1, and the stat's own values say
        ;; nothing about them. A fill axis ticked at whole numbers reads
        ;; 0 and 1 with nothing between.
        fills? (boolean (some #(= :fill (:position %)) local-plan-layers))
        ;; A share group decides it over all its members, as it pools
        ;; their extents: decided per cell, two cells sharing one
        ;; domain were ticked at whole numbers on one and in tenths on
        ;; the other.
        ;; A fill rescales `:y` alone, to shares of 1; the places
        ;; along `:x` keep their values, and their ticks.
        x-whole? (and (get shared-domains :x-whole? true)
                      (whole-axis-values? whole-srs :x-domain :xs x-scale-spec))
        y-whole? (and (not fills?)
                      (get shared-domains :y-whole? true)
                      (whole-axis-values? whole-srs-y :y-domain :ys y-scale-spec))
        ;; Nil where nothing on the panel gives the axis a domain -- a
        ;; facet cell with no rows -- which then falls back to `[0 1]`.
        ;; Such a panel does not vote on a shared facet domain.
        x-found (axis-domain :x x-scale-spec
                             (collect-domain local-srs :x-domain x-scale-spec padding
                                             (some? x-temp-ext) (:x shared-domains)
                                             (concat
                                              (when (and (not= :log (:type x-scale-spec))
                                                         (some baseline-along-x?
                                                               (filter x-informs? local-plan-layers)))
                                                [0.0])
                                              (:x-anchors shared-domains)))
                             (some? x-temp-ext))
        x-dom (or x-found [0 1])
        y-found (axis-domain :y y-scale-spec
                               (or (compute-global-y-domain domain-layers y-scale-spec padding
                                                            (some? y-temp-ext)
                                                            (:y shared-domains)
                                                            (:y-anchors shared-domains))
                                   ;; A panel whose every layer sits in a
                                   ;; drawing-space frame has no layer to
                                   ;; read a y extent from.
                                   ;; A panel of no rows takes the shared
                                   ;; extent, anchored at zero as the
                                   ;; others are where its layer is a bar.
                                   (when (empty? domain-layers)
                                     (collect-domain local-srs-y :y-domain y-scale-spec padding
                                                     (some? y-temp-ext)
                                                     (:y shared-domains)
                                                     (concat
                                                      (when (and (not= :log (:type y-scale-spec))
                                                                 (some #(and (zero-baseline-marks (:mark %))
                                                                             (not (baseline-along-x? %)))
                                                                       (filter y-informs? local-plan-layers)))
                                                        [0.0])
                                                      (:y-anchors shared-domains)))))
                               (some? y-temp-ext))
        y-dom (or y-found [0 1])
        ;; Whether anything on this panel gives the axis a meaning in
        ;; the data. Where nothing does, the `[0 1]` fallback above is
        ;; a coordinate function and nothing more -- drawing ticks off
        ;; it wrote numbers no mark stands for. `{:y {:column :b :scale
        ;; false}}` on values of 10, 50 and 90 drew a y axis reading
        ;; 0.0 to 1.0 labelled `b`, beside a real x axis, and nothing
        ;; about the picture looked wrong. A domain the writer set with
        ;; `pj/scale` counts as a meaning.
        informed? (fn [informs? spec]
                    (boolean (or (:domain spec)
                                 (some informs? (:resolved pd)))))
        x-informed? (informed? x-informs? x-scale-spec)
        y-informed? (informed? y-informs? y-scale-spec)
        [x-dom' y-dom'] (if (= coord-type :flip)
                          [y-dom x-dom]
                          [x-dom y-dom])
        ;; A facet cell with no rows reads a domain at zero off its
        ;; empty stat, and the `[0 1]` fallback where it reads none;
        ;; neither is a domain of the data, so the cell does not vote.
        ;; A domain written with `pj/scale` always votes.
        ;; A layer whose rows its stat dropped, as for a missing
        ;; colour, has none either (`:no-rows` on the stat result).
        has-rows? (boolean (some (fn [[l sr]]
                                   (when-let [d (:data l)]
                                     (and (pos? (tc/row-count d))
                                          (not (:no-rows sr)))))
                                 (map vector (:resolved pd) (:stat-results pd))))
        x-votes (boolean (or (:domain x-scale-spec) (and has-rows? x-found)))
        y-votes (boolean (or (:domain y-scale-spec) (and has-rows? y-found)))
        [x-votes? y-votes?] (if (= coord-type :flip)
                              [y-votes x-votes]
                              [x-votes y-votes])
        [x-informed?' y-informed?'] (if (= coord-type :flip)
                                      [y-informed? x-informed?]
                                      [x-informed? y-informed?])
        [x-sspec' y-sspec'] (if (= coord-type :flip)
                              [y-scale-spec x-scale-spec]
                              [x-scale-spec y-scale-spec])
        [x-te y-te] (if (= coord-type :flip)
                      [y-temp-ext x-temp-ext]
                      [x-temp-ext y-temp-ext])
        [x-whole?' y-whole?'] (if (= coord-type :flip)
                                [y-whole? x-whole?]
                                [x-whole? y-whole?])]
    ;; `x-dom` and `y-dom` are the domains before the flip swap, so
    ;; they are in data order -- the order a rule's intercept and a
    ;; band's edges are written in.
    (check-written-places :x x-dom (filter x-informs? resolved-draft-layers))
    (check-written-places :y y-dom (filter y-informs? resolved-draft-layers))
    {:x-dom x-dom'
     :y-dom y-dom'
     :x-informed? x-informed?'
     :y-informed? y-informed?'
     :x-votes? x-votes?
     :y-votes? y-votes?
     :x-scale x-sspec'
     :y-scale y-sspec'
     :coord coord-type
     :x-te x-te
     :y-te y-te
     :x-whole? x-whole?'
     :y-whole? y-whole?'
     :layers (or local-plan-layers [])
     :row (:row pd)
     :col (:col pd)
     :row-label (:row-label pd)
     :col-label (:col-label pd)}))

(defn- finalize-panel
  "Given a pre-tick panel domain map and pixel dimensions, compute the
   tick sets for both axes and assemble the final panel map."
  [{:keys [x-dom y-dom x-scale y-scale coord x-te y-te
           x-informed? y-informed? x-whole? y-whole?
           row col row-label col-label]
    plan-layers :layers}
   pw ph m cfg]
  (let [x-px [m (- pw m)]
        y-px [(- ph m) m]
        seps (defaults/number-separators cfg)
        ;; An axis nothing gives a data meaning gets no ticks. The
        ;; domain stays -- the coordinate function needs one -- but
        ;; numbers drawn off it would name values no mark carries.
        ;; The spec names a tick spacing where the writer set one, and
        ;; the `:x-tick-spacing` / `:y-tick-spacing` plot option names
        ;; it one scope further out.
        ;; Under :polar the angle runs around the circle, so the count
        ;; follows the circle's size: half its circumference, or the
        ;; panel's width where that is longer, as on a wide panel. A
        ;; tall, narrow panel of a facet holds a circle as wide as
        ;; itself, and its width alone gave two labels around it.
        x-tick-px (if (= :polar coord)
                    (let [r (double (coord/polar-radius pw ph m))]
                      [0.0 (max (- (double pw) (* 2.0 m)) (* Math/PI r))])
                    x-px)
        x-ticks (when (and x-dom x-informed?)
                  (compute-ticks x-dom x-tick-px x-scale
                                 (defaults/scale-setting :x :tick-spacing x-scale cfg)
                                 x-te seps x-whole?))
        ;; Under :polar the radius runs from the centre to the outer
        ;; circle, so as many ticks are picked as that length holds.
        y-tick-px (if (= :polar coord)
                    [(coord/polar-radius pw ph m) 0.0]
                    y-px)
        y-ticks (when (and y-dom y-informed?)
                  (compute-ticks y-dom y-tick-px y-scale
                                 (defaults/scale-setting :y :tick-spacing y-scale cfg)
                                 y-te seps y-whole? true))]
    (cond-> {:x-domain (vec (if (sequential? x-dom) x-dom [x-dom]))
             :y-domain (vec (if (sequential? y-dom) y-dom [y-dom]))
             :x-scale x-scale
             :y-scale y-scale
             :coord coord
             :x-ticks (or x-ticks {:values [] :labels [] :categorical? false})
             :y-ticks (or y-ticks {:values [] :labels [] :categorical? false})
             :layers plan-layers
             :row row
             :col col}
      row-label (assoc :row-label row-label)
      col-label (assoc :col-label col-label))))

(defn- build-fill-fallback-legend
  "If no color legend was built (no :color column), check for layers
   with computed fill ranges (:bin2d, :density-2d, or identity tiles
   with :fill). Returns a continuous legend map or nil.
   When the scale the marks read is {:type :log}, the gradient
   stops sample colors in log-space and the legend carries log-spaced
   ticks for the renderer to label.
   `opts` is the plot's own options, where `:fill-label` and
   `:color-label` are written. A title written there or in a scale spec
   overrides the inferred one (`:count`, `:relative-density`, or the
   name of the column a tile fills from)."
  [panel-data resolved-all cfg opts]
  (let [fill-stat (some (fn [pd]
                          (some #(when (:fill-range %) %) (:stat-results pd)))
                        panel-data)
        stat-fill-range (:fill-range fill-stat)
        stat-kind (when stat-fill-range
                    (some (fn [rv]
                            (when (#{:bin2d :density-2d} (:stat rv))
                              (:stat rv)))
                          resolved-all))
        ;; The tile that gave the range also names the column, which
        ;; titles the bar the way a colour column titles a colour
        ;; legend. The title was the word `fill` wherever a tile read a
        ;; column of its own.
        [tile-fill-column draft-layer-fill-range]
        (when-not stat-fill-range
          (some (fn [rv]
                  (when (and (= :tile (:mark rv)) (:fill rv) (:data rv))
                    (let [vals ((:data rv) (:fill rv))]
                      (when (seq vals)
                        [(:fill rv) [(dfn/reduce-min vals) (dfn/reduce-max vals)]]))))
                resolved-all))
        [data-lo data-hi] (or stat-fill-range draft-layer-fill-range)
        ;; Which aesthetic the marks read decides which the bar reads.
        fill-mark? (boolean (some #(contains? fill-drawing-marks (:mark %))
                                  resolved-all))
        ;; One layer answers, so the gradient, the domain and the scale
        ;; type cannot arrive from three different scales.
        fill-draft-layer (or (when fill-mark?
                               (some #(when (:fill-scale %) %) resolved-all))
                             (some #(when (:color-scale %) %) resolved-all)
                             {})
        ;; Through the same resolver the marks were drawn with: a tile
        ;; reads :color as a synonym for :fill, a contour reads :color
        ;; alone (its lines read the same spec, range, midpoint and
        ;; `fill-domain` in `extract-layer :contour`). The provenance is that resolver's own answer, so
        ;; render-time configuration repaints a bar built from a plot
        ;; option and leaves one the spec decided.
        spec (if fill-mark?
               (extract/fill-spec fill-draft-layer)
               (:color-scale fill-draft-layer))
        color-range (if fill-mark?
                      (extract/fill-setting :range fill-draft-layer cfg)
                      (defaults/scale-setting :color :range spec cfg))
        midpoint (if fill-mark?
                   (extract/fill-setting :midpoint fill-draft-layer cfg)
                   (defaults/scale-setting :color :midpoint spec cfg))
        range-from-spec? (if fill-mark?
                           (extract/fill-setting-from-spec? :range fill-draft-layer cfg)
                           (= :spec (defaults/scale-setting-source spec :range)))
        scale-type (or (:type spec) :linear)
        ;; The bar spans what the marks were drawn against, through the
        ;; resolver that decided their domain, so a :domain that moved
        ;; them moves it too. `extract/fill-domain` is that resolver
        ;; where a stat computed the fill -- it is what replaces the
        ;; stat's zero floor on a log scale, and the bar has to span
        ;; what the tiles were painted from.
        [f-lo f-hi] (if fill-stat
                      (extract/fill-domain fill-stat spec scale-type)
                      (or (scale/numeric-color-domain spec data-lo data-hi)
                          [data-lo data-hi]))]
    (when f-lo
      (let [grad-fn (defaults/resolve-gradient-fn color-range)
            ;; The title is read through the aesthetic the marks were
            ;; drawn through, as the range and the midpoint are: the
            ;; fill chain for a tile, which ends at `:color-label`, and
            ;; the colour settings for a contour, whose levels are
            ;; coloured from `:color`.
            written-title (if fill-mark?
                            (extract/fill-setting :label fill-draft-layer opts)
                            (defaults/scale-setting :color :label spec opts))
            title (or written-title
                      (cond
                        (= stat-kind :bin2d) :count
                        (= stat-kind :density-2d) :relative-density
                        :else (or tile-fill-column :fill)))
            log? (= :log scale-type)
            stops (gradient-stops grad-fn scale-type f-lo f-hi midpoint)
            ticks (continuous-legend-ticks
                   f-lo f-hi scale-type
                   ;; A stat's fill has no column to read: a count is
                   ;; whole, as a histogram's count axis is, and a
                   ;; density is not.
                   (case stat-kind
                     :bin2d true
                     :density-2d false
                     (whole-aesthetic-values? (when fill-draft-layer [fill-draft-layer])
                                              :fill spec))
                   cfg)]
        (cond-> {:title title
                 :type :continuous
                 :min f-lo :max f-hi
                 :scale-type scale-type
                 :color-range color-range
                 :range-from-spec? range-from-spec?
                 :stops stops}
          ticks (assoc :ticks ticks))))))

(defn pool-extents
  "One extent from the extents several panels draw on an axis: the
   lowest low and the highest high of numeric ones, the categories of
   categorical ones in the order they come. Nil where there is none.
   Panels holding numbers beside panels holding categories cannot be
   pooled, and the caller says so in its own terms: this answers
   `::mixed` for them."
  [extents]
  (let [extents (filter seq extents)
        numeric? #(number? (first %))]
    (cond
      (empty? extents) nil
      (every? numeric? extents) [(reduce min (map first extents))
                                 (reduce max (map second extents))]
      (not-any? numeric? extents) (vec (distinct (mapcat seq extents)))
      :else ::mixed)))

(defn- drawn-extents
  "What the panels of one plan draw on each axis, as `{:x e :y e}` in
   data order: `fitted` is their domains measured unpadded, which are
   the drawn axes -- swapped back here under a flip or a ridgeline. A
   panel with no rows does not vote. An axis with no extent, or whose
   panels hold numbers and categories both, is left out."
  [fitted padded has-ridgeline?]
  (let [swap? (fn [p] (not= (boolean has-ridgeline?) (= :flip (:coord p))))
        per-panel (for [p fitted
                        :let [x (when (:x-votes? p true) (:x-dom p))
                              y (when (:y-votes? p true) (:y-dom p))]]
                    (if (swap? p) [y x] [x y]))
        pooled (fn [f] (let [e (pool-extents (map f per-panel))]
                         (when-not (= ::mixed e) e)))
        x (pooled first)
        y (pooled second)
        ;; An end of a numeric extent that padding leaves where it is
        ;; is an anchor: a bar's zero, an `:include`. Compared panel by
        ;; panel, the unpadded domain against the padded one.
        numeric-dom? (fn [d] (and (sequential? d) (= 2 (count d)) (number? (first d))))
        ends (fn [u q]
               (when (and (numeric-dom? u) (numeric-dom? q) (not= (vec u) (vec q)))
                 (cond-> []
                   (== (first u) (first q)) (conj (double (first u)))
                   (== (second u) (second q)) (conj (double (second u))))))
        per-panel-anchors (for [[u q] (map vector fitted padded)
                                :let [ax (when (:x-votes? u true) (ends (:x-dom u) (:x-dom q)))
                                      ay (when (:y-votes? u true) (ends (:y-dom u) (:y-dom q)))]]
                            (if (swap? u) [ay ax] [ax ay]))
        x-anchors (not-empty (vec (distinct (mapcat first per-panel-anchors))))
        y-anchors (not-empty (vec (distinct (mapcat second per-panel-anchors))))
        ;; Whether each axis reads whole numbers (`whole-axis-values?`),
        ;; so a share group can decide it once, as it pools the extent.
        per-panel-whole (for [p fitted
                              :let [x (when (:x-votes? p true) (:x-whole? p))
                                    y (when (:y-votes? p true) (:y-whole? p))]]
                          (if (swap? p) [y x] [x y]))]
    (cond-> {:x-whole? (every? #(not (false? %)) (map first per-panel-whole))
             :y-whole? (every? #(not (false? %)) (map second per-panel-whole))}
      x (assoc :x x)
      y (assoc :y y)
      x-anchors (assoc :x-anchors x-anchors)
      y-anchors (assoc :y-anchors y-anchors))))

(declare draft->extents)

(defn draft->plan
  "Pipeline: convert a draft into a plan using panel-based grid layout.
   Grid position from structural columns.

   New layout pipeline (2026-04-11): stats first, then scene -> padding ->
   dimensions, then per-panel ticks at the now-known panel dimensions.
   `:width`/`:height` are total SVG dimensions; panel dimensions are
   derived by subtracting layout overhead. `:panel-width`/`:panel-height`
   in opts are escape hatches that pin panel size on their axis."
  ([draft] (draft->plan draft {}))
  ([draft {:keys [x-label y-label title subtitle caption
                  scales legend-position grid-cols grid-rows] :as opts}]
   ;; The weights share out the cells of a composite, and are removed
   ;; there before any cell is planned (`pose/apply-track-weights`). On
   ;; a plot planned as one -- a single panel, or a facet over
   ;; categories, whose panels are drawn at one size -- nothing reads
   ;; them.
   ;; The layer type is chosen before the plan -- by `pj/elaborate`, or
   ;; by `pj/pose->draft` for a pose given to it without that step -- and
   ;; the plan draws the `:mark` each draft layer holds.
   (when-let [layer (first (remove :mark draft))]
     (throw (ex-info (str "A draft layer has no :mark, and pj/draft->plan does not choose one:"
                          " pj/elaborate and pj/pose->draft choose a layer's type from its"
                          " columns. On a draft written or edited by hand, write the :mark,"
                          " as in {:mark :point}.")
                     {:caller "pj/draft->plan"
                      :layer (select-keys layer [:layer-type :mark :stat :x :y])})))
   (when-let [k (first (filter #(contains? opts %) [:col-weights :row-weights]))]
     (throw (ex-info (str (pr-str k) " shares out the columns and rows of panels of an"
                          " arrangement, or of a facet over columns such as a"
                          " scatter plot matrix. This plot is planned as one: a"
                          " panel, or a facet over categories, whose panels are"
                          " drawn at one size.")
                     {:caller "pj/options" :key k})))
   (when-let [k (first (filter #(sequential? (get opts %)) [:panel-width :panel-height]))]
     (throw (ex-info (str (pr-str k) " given a vector pins the panels of each column or"
                          " row of an arrangement, or of a facet over columns. This plot"
                          " is planned as one -- a panel, or a facet over categories,"
                          " whose panels are drawn at one size -- so give it one number.")
                     {:caller "pj/options" :key k :value (get opts k)})))
   (let [cfg (defaults/resolve-config opts)
         validate? (:validate cfg true)
         ;; Effective width/height: user opts override cfg. These are
         ;; total SVG dimensions under the new semantics.
         width (or (:width opts) (:width cfg))
         height (or (:height opts) (:height cfg))
         ;; Build the opts map that layout/compute-dims sees. It must
         ;; contain the effective :width, :height, and any explicit
         ;; :panel-width / :panel-height escape-hatch keys.
         layout-opts (assoc opts :width width :height height)
         draft-layers (if (map? draft) [draft] draft)

         ;; Group draft layers by source panel index.
         draft-layer-groups (vec
                             (for [[idx vs] (sort-by key (group-by :__panel-idx draft-layers))]
                               {:panel-idx idx :draft-layers (vec vs)}))

         ;; Infer grid from draft layer groups
         grid (infer-grid draft-layer-groups
                          (cond-> {}
                            grid-cols (assoc :grid-cols grid-cols)
                            grid-rows (assoc :grid-rows grid-rows)))
         ;; The panels keep their grid places and lose their strip
         ;; labels. Written by `pj/marginal`, where two cells of one
         ;; composite are divided by the same column and stacked, so
         ;; the lower cell would repeat the labels standing above it.
         grid (cond-> grid
                (:suppress-strip-labels opts)
                (update :panels (fn [ps]
                                  (mapv #(assoc % :col-label nil :row-label nil)
                                        ps))))
         ;; Under `:strip-labels :both` a facet's strip names its
         ;; column before the category (`defaults/strip-text`). A strip
         ;; that names a column, or labels a cell on its own, is left.
         strip-mode (or (:strip-labels opts) (:strip-labels cfg))
         grid (cond-> grid
                (= :both strip-mode)
                (update :panels
                        (fn [ps]
                          (mapv (fn [p]
                                  (let [fl (first (:draft-layers p))]
                                    (cond-> p
                                      (and (:col-label p) (:__facet-col-column fl))
                                      (update :col-label #(defaults/strip-text strip-mode (:__facet-col-column fl) %))
                                      (and (:row-label p) (:__facet-row-column fl))
                                      (update :row-label #(defaults/strip-text strip-mode (:__facet-row-column fl) %)))))
                                ps))))
         {:keys [layout-type x-vars y-vars x-title-columns y-title-columns]} grid
         grid-rows-n (:grid-rows grid)
         grid-cols-n (:grid-cols grid)

         ;; Whether every panel draws the same column on an axis. The
         ;; grid already carries the distinct columns per axis, and
         ;; three decisions below need this one answer: whether a
         ;; shared axis title is correct, and whether two panels'
         ;; domains may be merged. Each used to work it out again from
         ;; the grid's shape -- `(> grid-cols 1)` and `(> grid-rows 1)`
         ;; for the title, `layout-type` for the domains -- and neither
         ;; shape can say that a pose is divided by slice and by column
         ;; at once.
         one-column? (fn [vars] (< (count (remove nil? vars)) 2))
         mergeable {:x (one-column? x-vars) :y (one-column? y-vars)}

         ;; Colors + warnings
         {:keys [resolved-all numeric-color? all-colors color-domain color-cols tagged-draft-layers]}
         (collect-colors draft-layers)
         _ (warn-palette-wrap! all-colors
                               (defaults/scale-setting
                                :color :values
                                (some :color-scale resolved-all) cfg))
         _ (warn-fill-scale-without-fill! resolved-all opts)

         ;; Shape symbols. Decided here, once per plan, so every panel's
         ;; marks and the legend agree on which symbol a category draws.
         shape-info (collect-shapes resolved-all)

         ;; Representative scale/coord (first draft layer) for plot-level decisions
         ;; What `:share-scales` decided for this cell: the extent its
         ;; share group draws, pooled by the compositor
         ;; (`compositor/shared-extents`) and put on the cell's opts --
         ;; a low and a high, or the categories. It is an extent
         ;; the panel's domain is computed from, not a domain written
         ;; by the writer: a `:domain` says use exactly this, while a
         ;; shared extent is padded and anchored as the cell's own
         ;; values would be. Without the difference a shared axis lost
         ;; its padding and drew its outermost marks on the panel edge.
         shared-domains (let [x (:x-scale-domain opts)
                              y (:y-scale-domain opts)]
                          (when (or x y)
                            (cond-> {} x (assoc :x x) y (assoc :y y)
                                    ;; The anchors of the share group
                                    ;; (`compositor/shared-extents`):
                                    ;; ends of the pooled extent that a
                                    ;; member keeps unpadded, kept so by
                                    ;; every member.
                                    (:x-shared-anchors opts) (assoc :x-anchors (:x-shared-anchors opts))
                                    (:y-shared-anchors opts) (assoc :y-anchors (:y-shared-anchors opts))
                                    ;; Whether the share group reads whole
                                    ;; numbers, decided over every member.
                                    (contains? opts :x-shared-whole?) (assoc :x-whole? (:x-shared-whole? opts))
                                    (contains? opts :y-shared-whole?) (assoc :y-whole? (:y-shared-whole? opts)))))
         ;; A `:domain` one member of a share group specified is the
         ;; domain of every member (`compositor/shared-extents`), read
         ;; here as though this cell had specified it: exact, unpadded,
         ;; not widened for text.
         default-x-scale (cond-> {:type :linear}
                           (:x-shared-domain opts) (assoc :domain (:x-shared-domain opts)))
         default-y-scale (cond-> {:type :linear}
                           (:y-shared-domain opts) (assoc :domain (:y-shared-domain opts)))
         default-coord :cartesian
         ;; As in `resolve-panel-domains`: the first layer that names a
         ;; spec, merged over the default so a `:type` is always there.
         rep-x-scale (merge default-x-scale (some :x-scale draft-layers))
         rep-y-scale (merge default-y-scale (some :y-scale draft-layers))
         rep-coord (or (:coord (first draft-layers)) default-coord)
         _ (validate-polar-marks resolved-all rep-coord)
         _ (validate-unscaled-axis-coord resolved-all rep-coord)
         _ (validate-unscaled-axis-marks resolved-all)
         _ (validate-drawn-channel-marks resolved-all)
         _ (warn-unread-channel-columns resolved-all)
         _ (warn-undrawn-tile-color resolved-all)
         _ (warn-undrawn-density-color resolved-all)
         _ (warn-undrawn-rule-color resolved-all)
         _ (warn-unread-rule-columns resolved-all)
         _ (warn-conflicting-specs draft-layers)
         _ (validate-axis-spec-agreement resolved-all)
         resolved-all (settle-channel-specs resolved-all)
         ;; The panels are built from the tagged draft layers, whose
         ;; `:__resolved` was attached before the scales were settled.
         ;; Re-tagging is what carries the settled spec to the marks;
         ;; without it a layer that named no scale would still be drawn
         ;; through the default while the legend explained the named
         ;; one.
         tagged-draft-layers (mapv (fn [v rv] (assoc v :__resolved rv))
                                   tagged-draft-layers resolved-all)
         ;; One extent per aesthetic for the whole plot, computed from
         ;; the same layers and by the same function the legends are
         ;; built from, so a mark and the swatch explaining it cannot
         ;; be read against different values.
         aesthetic-extents (into {} (for [a [:size :alpha :color]
                                          :let [e (plot-aesthetic-extent resolved-all a)]
                                          :when e]
                                      [a e]))
         ;; `:color` is applied while the layer is extracted rather than
         ;; while it is drawn, so its extent travels on the draft layer
         ;; the extractor reads, not on the plan layer the renderer
         ;; does. One extent either way.
         tagged-draft-layers
         (if-let [e (:color aesthetic-extents)]
           (mapv #(update % :__resolved assoc :color-extent e) tagged-draft-layers)
           tagged-draft-layers)

         ;; --- Phase 1: compute stats for every panel (no pixel math) ---
         tagged-by-idx (group-by :__panel-idx tagged-draft-layers)
         panel-data (mapv
                     (fn [pg]
                       (let [dls (:draft-layers pg)
                             pidx (:__panel-idx (first dls))
                             panel-tagged (or (get tagged-by-idx pidx) dls)
                             pre-resolved (mapv :__resolved panel-tagged)]
                         (if (seq panel-tagged)
                           (merge pg (resolve-panel-draft-layers panel-tagged all-colors cfg
                                                                 :resolved pre-resolved
                                                                 :shape-map (:shape-map shape-info)
                                                                 :extents aesthetic-extents))
                           pg)))
                     (:panels grid))

         _ (warn-undrawn-varies! panel-data)
         _ (warn-too-few-rows! panel-data)

         ;; --- Phase 2: per-panel domains (still no pixel math) ---
         ;; `:x-var` and `:y-var` name the column each panel draws, which
         ;; is what tells the panels that are slices of one column from
         ;; the panels that hold different columns. Read from the first
         ;; draft layer, as the grid reads it.
         has-ridgeline? (some #(= :ridgeline (:mark %)) draft-layers)
         ;; Ridgeline swap: categories go on y, density on x. Swap
         ;; per-panel domains/scales/temporal extents before anything
         ;; reads them for layout or rendering.
         swap-ridgeline (fn [d]
                          (if has-ridgeline?
                            (assoc d :x-dom (:y-dom d) :y-dom (:x-dom d)
                                   :x-var (:y-var d) :y-var (:x-var d)
                                   :x-order (:y-order d) :y-order (:x-order d)
                                   :x-scale (:y-scale d) :y-scale (:x-scale d)
                                   :x-informed? (:y-informed? d)
                                   :y-informed? (:x-informed? d)
                                   :x-te (:y-te d) :y-te (:x-te d))
                            d))
         drawn-panels (filterv #(seq (:draft-layers %)) panel-data)
         ;; `padding` nil asks for the extent each panel's layers draw,
         ;; unpadded (`pad-domain-anchored`). `shared-of` gives the
         ;; extent that stands in for a panel's own, by panel index.
         domains-with (fn [padding shared-of]
                        (vec
                         (map-indexed
                          (fn [i pd]
                            (let [v (first (:draft-layers pd))
                                  d (resolve-panel-domains pd default-x-scale default-y-scale
                                                           default-coord
                                                           padding
                                                           (shared-of i))
                                  ;; The data's order of the categories,
                                  ;; written by `pose/leaf->draft` in
                                  ;; data order; the domains are the
                                  ;; drawn axes, which a flip swaps.
                                  ox (some :__x-order (:draft-layers pd))
                                  oy (some :__y-order (:draft-layers pd))
                                  [ox oy] (if (= :flip (:coord d)) [oy ox] [ox oy])]
                              (swap-ridgeline
                               (assoc d
                                      :x-var (:x v)
                                      :y-var (:y v)
                                      :x-order ox
                                      :y-order oy))))
                          drawn-panels)))]
     ;; Asked only what its panels draw (`draft->extents`), the plan
     ;; stops here: the cells of a composite sharing an axis are measured
     ;; before any of them is given the pooled extent.
     (if (::extents-only opts)
       (binding [*out* (java.io.StringWriter.)
                 *err* (java.io.StringWriter.)]
         (drawn-extents (domains-with nil (constantly nil))
                        (domains-with (:domain-padding cfg) (constantly nil))
                        has-ridgeline?))
             ;; Facet scale coordination: by default, faceted layouts share
             ;; one x-domain and one y-domain across all panels so panels
             ;; are visually comparable. The :share-scales opt controls which axes
             ;; coordinate. Multi-variable layouts (different x/y vars per
             ;; panel) skip this -- aggregating across different columns
             ;; would be meaningless.
             ;;
             ;; A shared numeric axis pools the extents the panels draw and
             ;; is padded once, so it reads as the same panels drawn on one
             ;; panel would. Padding each panel before pooling padded by a
             ;; share of each panel's own, narrower, extent: `displ` from
             ;; 1.6 to 7.0, split three ways, ran `[1.415 7.16]` where the
             ;; unsplit plot runs `[1.33 7.27]`, and a panel holding one row
             ;; voted with the plus and minus one a lone value is padded by.
             ;; So the panels are measured first, unpadded; the pooled
             ;; extent then stands in for each panel's own, as the extent a
             ;; composite shares does, and is padded and anchored there.
       (let [panel-domains
             (if-not (= layout-type :facet-grid)
               (domains-with (:domain-padding cfg) (constantly shared-domains))
               (let [;; A measurement: whatever this pass would print, the
                     ;; pass below prints.
                     fitted (binding [*out* (java.io.StringWriter.)
                                      *err* (java.io.StringWriter.)]
                              (domains-with nil (constantly shared-domains)))
                     pooled (coordinate-facet-domains fitted (:share-scales opts))
                     numeric (fn [d] (when (and (seq d) (number? (first d))) (vec d)))
                     shared-of (fn [i]
                                 (let [p (nth pooled i)
                                       x (when (:x-votes? p true) (numeric (:x-dom p)))
                                       y (when (:y-votes? p true) (numeric (:y-dom p)))
                                       ;; The pooled domains describe the
                                       ;; drawn axes; a shared extent is
                                       ;; read in data order.
                                       [x y] (if (not= (boolean has-ridgeline?) (= :flip (:coord p)))
                                               [y x]
                                               [x y])]
                                   ;; An extent a composite stamped on this
                                   ;; leaf already covers its cells.
                                   (not-empty (merge (cond-> {} x (assoc :x x) y (assoc :y y))
                                                     shared-domains))))]
                 ;; Pooled again for what the stand-in does not carry: the
                 ;; union of categories, and a panel with no rows, which
                 ;; takes the others' domain.
                 (coordinate-facet-domains (domains-with (:domain-padding cfg) shared-of)
                                           (:share-scales opts))))

             ;; --- Phase 3: labels, legends, and the three layout fns ---
             ;; An axis carries a shared title only where every panel draws
             ;; the same column on it; where the panels differ, each one's
             ;; strip names its own column and a shared title would name
             ;; one of them over all of them. Asked per axis, because a
             ;; plot can share its x column across panels that disagree
             ;; about y. Under `:polar`, which draws no tick labels, the
             ;; axis title is the one text naming the column, so it is
             ;; drawn there too.
             {:keys [eff-title eff-x-label eff-y-label]}
             (resolve-labels x-title-columns y-title-columns color-domain
                             rep-x-scale rep-y-scale
                             title x-label y-label
                             (:x mergeable)
                             (:y mergeable))
             ;; An axis no layer draws a column on, whose every layer
             ;; computes the same thing for it (`stat/computes`), is
             ;; titled by that thing: a histogram's count axis reads
             ;; `count`, a density's `density`. Layers computing
             ;; different things -- a count beside a density -- leave
             ;; it untitled, as does a column drawn beside a count,
             ;; which titles the axis itself. A rule or a band, drawn
             ;; from written values, a layer placed in the drawing area,
             ;; and a rug drawing no ticks on `:y` are not asked.
             eff-y-label (or eff-y-label
                             (let [ls (remove #(or (resolve/written-position-marks (:mark %))
                                                   (= :drawing-area (:in %))
                                                   (and (= :rug (:mark %))
                                                        (not (#{:y :both} (:side %)))))
                                              resolved-all)
                                   computed (distinct (map #(:y (stat/computes %)) ls))]
                               (when (and (seq ls)
                                          (every? #(nil? (:y %)) ls)
                                          (= 1 (count computed))
                                          (keyword? (first computed)))
                                 (name (first computed)))))
             ;; An empty title is no title: `{:y-label ""}` removes
             ;; the one inferred above, and reserves no room for it.
             eff-x-label (when-not (= "" eff-x-label) eff-x-label)
             eff-y-label (when-not (= "" eff-y-label) eff-y-label)
             swap-labels? (or (= rep-coord :flip) has-ridgeline?)
             [eff-x-label eff-y-label] (if swap-labels?
                                         [eff-y-label eff-x-label]
                                         [eff-x-label eff-y-label])
             ;; :suppress-x-label / :suppress-y-label on opts drop the axis
             ;; label text. Used by the compositor on grid-composite inner
             ;; cells so only the edge cells carry labels -- reduces chart
             ;; junk in a SPLOM.
             eff-x-label (if (:suppress-x-label opts) nil eff-x-label)
             eff-y-label (if (:suppress-y-label opts) nil eff-y-label)
             ;; An axis no panel gives a data meaning carries no ticks (see
             ;; `finalize-panel`), and naming it after the column would be
             ;; the same false claim one line lower: the marks are placed by
             ;; a distance across the panel, not by that column's values.
             eff-x-label (if (some :x-informed? panel-domains) eff-x-label nil)
             eff-y-label (if (some :y-informed? panel-domains) eff-y-label nil)

             ;; Legends -- depend on resolved draft layers + cfg, not on pixel math.
             ;; :suppress-legend on opts skips ALL legend construction; used
             ;; by the compositor on sub-plots (e.g. SPLOM cells) so the legend
             ;; doesn't eat the per-cell render rectangle. The per-channel
             ;; flags (:suppress-color-legend, :suppress-size-legend,
             ;; :suppress-alpha-legend, :suppress-shape-legend) are set by
             ;; the aware-chrome path when
             ;; only some aesthetics are unanimous across composite cells --
             ;; the per-leaf legend renders for the non-unanimous aesthetics
             ;; while the unanimous ones get one shared legend at composite
             ;; level.
             suppress-legend? (:suppress-legend opts)
             suppress-color? (or suppress-legend? (:suppress-color-legend opts))
             suppress-size? (or suppress-legend? (:suppress-size-legend opts))
             suppress-alpha? (or suppress-legend? (:suppress-alpha-legend opts))
             suppress-shape? (or suppress-legend? (:suppress-shape-legend opts))
             ;; A legend title is one setting at two scopes, as an axis
             ;; title is: `:label` in the aesthetic's scale spec, and the
             ;; `<aesthetic>-label` plot option one scope out. The spec is
             ;; written further in, so it wins.
             legend-title (fn [aesthetic]
                            (defaults/scale-setting
                             aesthetic :label
                             (some (defaults/channel->scale-key aesthetic) resolved-all)
                             opts))
             ;; A tile reading a numeric `:color` paints its cells through
             ;; the fill settings, so its legend is titled through them too
             ;; -- `:fill-label` before `:color-label`, as the range is read.
             colour-fill-layer (when numeric-color?
                                 (first (filter #(and (contains? fill-drawing-marks (:mark %))
                                                      (resolve/scaled-color-column? %)
                                                      (:data %))
                                                resolved-all)))
             legend (when-not suppress-color?
                      (build-legend resolved-all numeric-color? all-colors color-cols cfg
                                    (if colour-fill-layer
                                      (extract/fill-setting :label colour-fill-layer opts)
                                      (legend-title :color))))
             legend (or legend
                        (when-not suppress-color?
                          (build-fill-fallback-legend panel-data resolved-all cfg opts)))
             _ (when-not suppress-color?
                 (warn-unread-legend-options! opts legend resolved-all all-colors))
             size-legend (when-not suppress-size?
                           (build-size-legend resolved-all (legend-title :size) height))
             alpha-legend (when-not suppress-alpha?
                            (build-alpha-legend resolved-all (legend-title :alpha)))
             shape-legend (when-not suppress-shape?
                            (build-shape-legend shape-info (legend-title :shape)))
             [legend shape-legend] (merge-shape-into-color-legend legend shape-legend)

             ;; Scene: everything compute-padding + compute-dims need to
             ;; know about the data and options, all data-derived or
             ;; opts-derived. No pixel math yet. Taken as a function of the
             ;; panel domains because the text fit below revises them and
             ;; then needs the layout those revised domains imply.
             layout-for
             (fn [pds]
               (let [scene (layout/compute-scene
                            {:layout-type layout-type
                             :grid-rows grid-rows-n
                             :grid-cols grid-cols-n
                             :eff-title eff-title
                             :subtitle subtitle
                             :caption caption
                             :eff-x-label eff-x-label
                             :eff-y-label eff-y-label
                             :facet-row-vals (:facet-row-vals grid)
                             :facet-col-vals (:facet-col-vals grid)
                             :coord-type rep-coord
                             :panel-x-domains (mapv :x-dom pds)
                             :panel-y-domains (mapv :y-dom pds)
                             ;; The panel domains above are the drawn axes,
                             ;; which a flip swaps, so the specs follow them:
                             ;; `:breaks []` on data x empties the vertical
                             ;; axis's labels under `:coord :flip`.
                             :x-scale-spec (if (= rep-coord :flip) rep-y-scale rep-x-scale)
                             :y-scale-spec (if (= rep-coord :flip) rep-x-scale rep-y-scale)
                             :x-temporal (some :x-te pds)
                             :y-temporal (some :y-te pds)
                             :panel-row-labels (mapv :row-label pds)
                             :panel-col-labels (mapv :col-label pds)
                             :legend legend
                             :size-legend size-legend
                             :alpha-legend alpha-legend
                             :shape-legend shape-legend})
                     padding (->> (layout/compute-padding scene cfg layout-opts)
                                  (#(layout/fit-axis-titles scene % cfg layout-opts)))]
                 {:padding padding
                  :dims (try
                          (layout/compute-dims scene padding cfg layout-opts)
                          (catch clojure.lang.ExceptionInfo e
                            ;; Panels too small, in a direction a facet
                            ;; fills: say which facet, and that it does
                            ;; not wrap.
                            (let [[k n] (cond
                                          (contains? (ex-data e) :panel-width)
                                          [:__facet-col-column grid-cols-n]
                                          (contains? (ex-data e) :panel-height)
                                          [:__facet-row-column grid-rows-n])
                                  column (when k (some k draft-layers))
                                  ;; Measurement columns written as a
                                  ;; facet's key read as one category per
                                  ;; combination of their values; a panel
                                  ;; per column is the likelier intent.
                                  cols (when (vector? column) column)
                                  ds (some (fn [dl] (when (k dl) (:data dl))) draft-layers)
                                  numerical? (and ds
                                                  (vector? column)
                                                  (every? #(and (resolve/resolve-col-name ds %)
                                                                (ds (resolve/resolve-col-name ds %))
                                                                (= :numerical (resolve/column-type ds {k %} k)))
                                                          cols))]
                              (throw (if (some? column)
                                       (ex-info
                                        (str (ex-message e)
                                             " The panels are those of a facet by "
                                             (pr-str column) ", which holds " n
                                             " values and draws them in one "
                                             (if (= k :__facet-col-column) "row" "column")
                                             "."
                                             (when numerical?
                                               (str " For a panel per column, write"
                                                    " (pj/facet pose {:x " (pr-str cols) "})."))
                                             " For"
                                             " several rows of panels, give the facet"
                                             " across a number of panels per row with"
                                             " :cols, and the plot a height its rows"
                                             " fit in: (pj/facet pose " (pr-str column)
                                             " {:cols 4 :height "
                                             ;; 120 for each row of four: the
                                             ;; rows divide the plot's height,
                                             ;; which does not grow with them.
                                             (* 120 (long (Math/ceil (/ n 4.0))))
                                             "}).")
                                        (assoc (ex-data e) :facet column :values n)
                                        e)
                                       e)))))}))

             m (:margin cfg)

             ;; --- Phase 3b: fit text marks into the panel ---
             ;; A text mark is sized in pixels, so a data label at the edge of
             ;; the data is drawn past the edge of the drawing area and cut
             ;; off there. Widen the domains until the labels fit. A widened
             ;; domain can print wider tick labels, which moves the panel
             ;; width the fit was measured against, so layout and fit
             ;; alternate until the domains settle. Ridgeline panels are
             ;; skipped: their domains have already been swapped away from
             ;; the axes their layers were extracted on.
             fit-text? (and (:fit-text-domain cfg) (not has-ridgeline?))
             ;; The cells of a composite sharing an axis are each fitted
             ;; to their own labels, which leaves them on different
             ;; domains, so the compositor plans them again with the
             ;; widest as a floor (`:domain-floors`, by data axis), and
             ;; once more with the fit switched off on that axis
             ;; (`:domains-settled`) -- see `compositor/settle-shared`.
             drawn-key (fn [pd axis]
                         (let [swap? (not= (boolean has-ridgeline?) (= :flip (:coord pd)))]
                           (if (= (= axis :x) (not swap?)) :x-dom :y-dom)))
             cover (fn [pd]
                     (reduce (fn [pd [axis [lo hi]]]
                               (let [k (drawn-key pd axis)
                                     d (get pd k)
                                     spec (get pd (if (= k :x-dom) :x-scale :y-scale))]
                                 (if (and (not (:domain spec))
                                          (sequential? d) (= 2 (count d)) (number? (first d)))
                                   (assoc pd k [(min (first d) lo) (max (second d) hi)])
                                   pd)))
                             pd
                             (:domain-floors opts)))
             settled-keys (fn [pd] (set (map #(drawn-key pd %) (:domains-settled opts))))
             [panel-domains {:keys [padding dims]}]
             (loop [pds (mapv cover panel-domains) k 0]
               (let [lay (layout-for pds)
                     fitted (if fit-text?
                              (cond-> (mapv #(cover (fit-panel-text % (:pw (:dims lay))
                                                                    (:ph (:dims lay)) m
                                                                    (settled-keys %)))
                                            pds)
                                (= layout-type :facet-grid)
                                (coordinate-facet-domains (:share-scales opts)))
                              pds)]
                 (if (or (= fitted pds) (>= k 2))
                   [pds lay]
                   (recur fitted (inc k)))))
             {:keys [pw ph total-w total-h]} dims

             ;; --- Phase 4: :coord :fixed aspect adjustment ---
             ;; When the user asked for a 1:1 data-unit aspect ratio, shrink
             ;; the larger panel axis so that one data unit on x equals one
             ;; data unit on y. This runs AFTER compute-dims so we have real
             ;; pw/ph to adjust. If the adjustment fires we also recompute
             ;; total-w/total-h to reflect the shrink.
             fixed-result (when (and (= rep-coord :fixed) (seq panel-domains))
                            (let [p1 (first panel-domains)
                                  gx (:x-dom p1)
                                  gy (:y-dom p1)]
                              (when (and (sequential? gx) (= 2 (count gx)) (number? (first gx))
                                         (sequential? gy) (= 2 (count gy)) (number? (first gy)))
                                (adjust-fixed-aspect pw ph m gx gy))))
             [pw ph] (if fixed-result
                       [(:pw fixed-result) (:ph fixed-result)]
                       [pw ph])
             total-w (if fixed-result
                       (+ (:horiz-overhead dims) (* grid-cols-n pw))
                       total-w)
             total-h (if fixed-result
                       (+ (:vert-overhead dims) (* grid-rows-n ph))
                       total-h)

             ;; --- Phase 5: compute ticks at the final panel dimensions ---
             panels (mapv #(finalize-panel % pw ph m cfg) panel-domains)
             ;; :suppress-x-ticks / :suppress-y-ticks on opts blank the
             ;; tick set for the corresponding axis. Compositor sets these
             ;; on inner cells of grid-composites (SPLOM) so only the
             ;; bottom row carries x-tick numbers and only the leftmost
             ;; column carries y-tick numbers -- matches the legacy SPLOM
             ;; chrome and avoids visual noise from per-cell tick text.
             empty-ticks {:values [] :labels [] :categorical? false}
             panels (cond-> panels
                      (:suppress-x-ticks opts)
                      (->> (mapv #(assoc % :x-ticks empty-ticks)))
                      (:suppress-y-ticks opts)
                      (->> (mapv #(assoc % :y-ticks empty-ticks))))

             plan
             (resolve/map->Plan
              {:width width :height height :margin m
               :total-width total-w :total-height total-h
               :panel-width pw :panel-height ph
               :grid {:rows grid-rows-n :cols grid-cols-n}
               :layout-type layout-type
               :title eff-title :subtitle subtitle :caption caption
               :x-label eff-x-label :y-label eff-y-label
               :x-label-lines (:x-label-lines padding)
               :y-label-lines (:y-label-lines padding)
               :legend legend :size-legend size-legend :alpha-legend alpha-legend
               :shape-legend shape-legend
               :legend-position (:legend-position padding)
               :panels panels
               ;; A `:tooltip` mapping is a request for tooltips. Writing
               ;; the column and then having to write `{:tooltip true}`
               ;; beside it asks the same thing twice, and leaving the
               ;; second out drew a plot whose hover text was computed and
               ;; never shown.
               :tooltip (or (:tooltip opts)
                            (boolean (some #(or (:tooltip-col %) (:fixed-tooltip %))
                                           resolved-all)))
               :layout (select-keys padding [:x-label-pad :y-label-pad :title-pad
                                             :subtitle-pad :caption-pad
                                             :legend-w :legend-h :strip-h :strip-w
                                             :legend-columns])})]
         (validate-drawn-color-marks resolved-all panels)
         (warn-unread-tooltip-mappings resolved-all panels)
         (warn-monochrome-numeric-color! resolved-all panels)
         (warn-single-row-groups! resolved-all panels)
         (when validate?
           (when-let [explanation (ss/explain plan)]
             (throw (ex-info "Plan does not conform to schema" {:explanation explanation}))))
         plan)))))

(defn draft->extents
  "What a draft's panels draw on each axis, as `{:x e :y e}` in data
   order -- a low and a high for a numeric axis, the categories for a
   categorical one -- unpadded, and reaching whatever the marks are
   measured from. The stats run, so this is what is drawn and not what
   the columns hold: the top of a stack, the ends of an error bar, a
   count. Nothing is printed. `compositor/composite-draft->plan` asks
   this of every cell sharing an axis, pools the answers, and plans
   each cell with the pooled extent."
  [draft opts]
  (draft->plan draft (assoc opts ::extents-only true)))
