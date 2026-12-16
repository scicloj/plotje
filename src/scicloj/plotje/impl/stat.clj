(ns scicloj.plotje.impl.stat
  (:require [clojure.string :as str]
            [scicloj.plotje.impl.rowid :as rowid]
            [tablecloth.api :as tc]
            [tech.v3.datatype :as dtype]
            [tech.v3.datatype.functional :as dfn]
            [tech.v3.datatype.argops :as argops]
            [tech.v3.tensor :as tensor]
            [fastmath.ml.regression :as regr]
            [fastmath.stats :as stats]
            [fastmath.kernel :as kernel]
            [fastmath.random :as frand]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.resolve :as resolve]
            [scicloj.plotje.impl.scale :as scale]))

;; ---- Helpers ----

(defn- format-category-column
  "Replace a categorical column with its display labels, so the band scale
   and the tick labels key on the same strings.

   `defaults/fmt-category-label` turns the separators of a keyword into
   spaces, which is what a reader wants of :not-applicable but which two
   values differing only by separator survive alike. Here that is a data
   transform rather than a label, so such a pair is combined into one
   category and one band. Warn rather than let a bar quietly go missing --
   the case is rare, so the warning costs nothing until it matters."
  [ds col]
  (let [distinct-vals (distinct (ds col))
        collisions (->> distinct-vals
                        (group-by defaults/fmt-category-label)
                        (filter (fn [[_ vs]] (next vs))))]
    (doseq [[label vs] collisions]
      (println (str "Warning: categories " (str/join " and " (map pr-str vs))
                    " both display as " (pr-str label)
                    " and have been combined into one."
                    " Convert column " (pr-str col)
                    " to strings to keep them apart.")))
    (tc/map-columns ds col [col] defaults/fmt-category-label)))

(defn numeric-extent
  "Min/max pair from a numeric column."
  [col]
  [(dfn/reduce-min col) (dfn/reduce-max col)])

(defn- quantile-r7
  "R type 7 quantile (ggplot2/R default). Uses linear interpolation:
   h = (n-1)*p + 1, Q = x[floor(h)] + (h - floor(h)) * (x[ceil(h)] - x[floor(h)]).
   This matches R's quantile(x, p, type=7) and ggplot2's boxplot quartiles."
  [sorted-arr p]
  (let [n (alength sorted-arr)
        h (+ (* (dec n) (double p)) 1.0)
        lo-idx (max 0 (min (dec n) (dec (long (Math/floor h)))))
        hi-idx (max 0 (min (dec n) (dec (long (Math/ceil h)))))
        frac (- h (Math/floor h))]
    (+ (aget sorted-arr lo-idx)
       (* frac (- (aget sorted-arr hi-idx) (aget sorted-arr lo-idx))))))

(defn- near-constant?
  "True if the span of the column is numerically negligible. Used to detect
   degenerate inputs (single point, or near-identical x values like
   [1.0000001 1.0000002]) that would otherwise make OLS try to invert a
   singular matrix or LOESS divide by a tiny step.
   Empirically, fastmath OLS becomes singular when span/scale < ~1e-4
   in double precision, so we use that as the cutoff."
  [col]
  (let [lo (double (dfn/reduce-min col))
        hi (double (dfn/reduce-max col))
        span (- hi lo)
        scale (max (Math/abs lo) (Math/abs hi) 1.0)]
    (<= span (* 1e-4 scale))))

(defn- drop-missing-reported
  "Drop rows with a missing value in any of `cols`, and say how many went
   and which column they were missing from.

   The numeric aesthetics are filtered a stage earlier, by
   `plan/filter-infinities`, which reports them in its own words; by the
   time a stat runs, its numeric columns hold no nils and this removes
   nothing more. What it does remove is a row whose *category* is
   missing -- a nil among the values of a string or keyword column,
   which until now took its mark, its band and its legend entry with it
   and said nothing.

   Only the columns that actually held a missing value are named, so a
   message points at the column to look at rather than at every column
   the stat happens to read."
  [ds cols]
  ;; A faithful wrapper: `cols` reaches `tc/drop-missing` exactly as it
  ;; was given, so which rows go is unchanged and only the message is new.
  (let [before (tc/row-count ds)
        out (tc/drop-missing ds cols)
        removed (- before (tc/row-count out))]
    (when (pos? removed)
      (let [culprits (filterv #(pos? (- before (tc/row-count (tc/drop-missing ds [%]))))
                              cols)
            ;; A column holding strings or keywords is missing a
            ;; *category*; one holding nothing but nils -- an all-nil
            ;; :size, say -- is missing a value, and calling that a
            ;; category would name something the data never had.
            categories? (fn [col] (some #(or (string? %) (keyword? %)) (ds col)))]
        (defaults/report-removed-rows!
         removed
         (str "with a missing "
              (if (every? categories? culprits) "category" "value")
              " in " (str/join ", " (map pr-str culprits))))))
    out))

(defn- drawable-rows
  "The rows of `ds` a layer draws: the rows holding a value in every
   column of `cols` and in every grouping column of the layer (`:group`,
   and a categorical `:color`). The rows removed are reported.

   A missing value of a categorical colour column does not reach here:
   `resolve/resolve-draft-layer` reads it as `defaults/missing-category`,
   a category drawn grey like any other. Removed here are the rows whose
   colour column is also an axis column, and the rows with no `:group`.

   One reader for every stat. A row whose group is missing has no group
   to be computed with, so it is removed here whatever the stat
   -- the rule `prepare-points`, `:count` and the per-category stats
   already followed, and `:bin`, `:density`, `:linear-model`, `:loess`
   and `:summary` did not: those computed a group of their own for the
   rows with no colour and drew it in the default colour, with no legend
   entry and no message."
  [{:keys [group]} ds cols]
  (let [names (set (tc/column-names ds))
        group-cols (filter #(contains? names %) group)]
    (drop-missing-reported ds (vec (distinct (concat cols group-cols))))))

(defn group-color
  "The value of the colour column for the group `group-val` names, which
   is what a group is coloured by and what its legend entry prints.

   A group is split by every grouping column -- `:group`, and the
   categorical `:color` -- so where there are several, `group-val` holds
   one value per column and the colour is one of them; where `:color`
   is not among them the group has no colour of its own. With a single
   grouping column `group-val` is that column's value.

   One reader for every stat. The model stats used to write the whole
   `group-val` as the colour, so a layer grouped by one column and
   coloured by another looked its colour up under a pair, found none,
   and drew every group in the first colour of the palette."
  [{:keys [group color]} group-val]
  (cond
    (nil? group-val) nil
    (= 1 (count group)) group-val
    :else (let [i (if color (.indexOf ^java.util.List group color) -1)]
            (when (>= i 0) (nth group-val i)))))

(defn group-by-columns
  "Split dataset by grouping columns, apply f to each group.
   Iterates groups in the order they first appear in the dataset, so
   results are deterministic regardless of `tc/group-by`'s underlying
   map type (which is a PersistentHashMap, scrambled by murmur3 hash
   for >8 groups). This also preserves user-visible stacking and
   draw order."
  [ds group-cols f]
  (if (seq group-cols)
    (let [grouped (tc/group-by ds group-cols {:result-type :as-map})
          ;; Determine canonical order: zip the group columns and walk
          ;; the dataset rows in order, taking the first occurrence of
          ;; each composite key.
          canonical-keys
          (let [n (tc/row-count ds)
                cols (mapv #(get ds %) group-cols)]
            (loop [i 0, seen #{}, out (transient [])]
              (if (>= i n)
                (persistent! out)
                (let [k (zipmap group-cols (mapv #(nth % i) cols))]
                  (if (contains? seen k)
                    (recur (inc i) seen out)
                    (recur (inc i) (conj seen k) (conj! out k)))))))]
      (for [gk canonical-keys
            :let [gds (get grouped gk)]
            :when gds]
        (f gds (if (= 1 (count group-cols))
                 (get gk (first group-cols))
                 (mapv gk group-cols)))))
    [(f ds nil)]))

;; ---- Prepare Points ----

(def ^:private temporal-datatypes
  "The datatypes to offer for a column of text dates, finest spelling
   last. `tc/convert-types` reads each shape of text as one of these and
   refuses the others, so the order is the order they are tried in."
  [:local-date :local-date-time :instant])

(defn- temporal-datatype-for
  "The datatype `tc/convert-types` reads `values` as, or nil where none
   of them does.

   The answer is measured by running the conversion the error message
   is about to recommend, on one value, rather than by matching the text
   against a pattern. A GitHub timestamp such as
   `2015-03-21T10:00:00Z` is an `:instant` and refuses `:local-date`, so
   a message naming `:local-date` for every column told the reader to
   run a call that throws on the data that produced the message."
  [values]
  (when-let [sample (first (remove nil? values))]
    (some (fn [dt]
            (let [converted (try (-> (tc/dataset {:c [sample]})
                                     (tc/convert-types :c dt)
                                     :c
                                     meta
                                     :datatype)
                                 (catch Throwable _ nil))]
              (when (= dt converted) dt)))
          temporal-datatypes)))

(defn- validate-numeric-column
  "Report a column the stat cannot read, and say what to do about it.

   The column name is printed with `pr-str` rather than `name`: a
   dataset built without column names gets integer ones, and `name`
   threw `Long cannot be cast to clojure.lang.Named` on those -- a cast
   exception in place of the clear error this function exists to give.

   A column arrives here categorical in one of four ways, and the
   message differs for each: it holds no values (`resolve/column-phrase`);
   a `:categorical` type is written beside a numerical or temporal
   column, which dropping the type undoes; its tech.ml.dataset column
   dtype is `:object`, and the message names the conversion; or it holds
   text. For text, dates written as text name the conversion and the
   datatype this column's own text converts to. A `:bin` stat also
   names the layer that counts categories instead, which is what a
   categorical column usually wants."
  [draft-layer col-key stat-name]
  (let [type-key (keyword (str (name col-key) "-type"))
        col-type (get draft-layer type-key)
        col (get draft-layer col-key)]
    (when (= col-type :categorical)
      (let [data (:data draft-layer)
            dt (temporal-datatype-for (get data col))
            ds? (tc/dataset? data)
            ;; The column as its tech.ml.dataset column dtype reads it,
            ;; with no type written beside it -- the phrase the checks
            ;; in `impl.resolve` describe a column with. Where that is
            ;; not categorical, a written type made the column so.
            own (when ds? (resolve/column-phrase data col))
            head (str "Stat :" (name stat-name) " requires a numeric column for :"
                      (name col-key) ", but ")
            count-instead (when (= stat-name :bin)
                            " To count the rows in each category instead of binning them, use pj/lay-bar.")]
        (throw (ex-info (cond
                          (and ds? (resolve/no-values? data col))
                          ;; A column of missing values has the dtype
                          ;; `:boolean`, so it reads as categories; what is
                          ;; wrong with it is that it holds nothing
                          ;; (`resolve/column-phrase`).
                          (str head (pr-str col) " " own ". The stat computes from"
                               " numbers, and needs at least one row carrying one.")

                          (and own (not= "is categorical" own))
                          (let [what (if (= "is temporal" own) "dates" "numbers")]
                            (str head type-key " :categorical is written beside "
                                 (pr-str col) "."
                                 (if (= stat-name :bin)
                                   (str " Drop the " type-key " to bin the " what
                                        ", or use pj/lay-bar to count the rows in each category.")
                                   (str " Drop the " type-key " for the stat to read the "
                                        what "."))))

                          ;; The conversion is named here, not left to the
                          ;; warning: a `:categorical` written beside the
                          ;; column turns the warning off, and the draft
                          ;; writes the type either way, so the two cannot
                          ;; be told apart here.
                          (and ds? (= :object (dtype/elemwise-datatype (get data col))))
                          (str head "the Plotje column type of " (pr-str col) " is categorical:"
                               " its tech.ml.dataset column dtype is :object, which Plotje"
                               " draws as categories."
                               (some->> (resolve/conversion-hint col (get data col)) (str " "))
                               count-instead)

                          :else
                          (str head (pr-str col) " is categorical. "
                               (if dt
                                 (str "Dates written as text stay categorical until they are "
                                      "parsed: (tc/convert-types ds " (pr-str col) " " dt
                                      ") makes the column temporal, which this stat can read.")
                                 (str "A stat that bins or smooths reads numbers; a column of "
                                      "text names groups instead. Dates written as text stay "
                                      "categorical until they are parsed with "
                                      "tc/convert-types."))
                               count-instead))
                        (cond-> {:stat stat-name :column col :column-type col-type}
                          dt (assoc :convert-to dt))))))))

(defn numeric-axes
  "The axes `draft-layer`'s stat reads as numbers, in the order it checks
   them, each with the name its error gives the stat: `[[:x :loess] [:y
   :loess]]` for a smooth, the value axis alone for a boxplot or a
   violin -- `:y`, or `:x` where only `:y` is categorical. Empty for a
   stat that reads a column of either type.

   The stats' own check (`validate-numeric-columns`) and the cells a
   composite's layer is left out of (`unreadable-columns`) both read
   it, so the two cannot disagree about which stat reads numbers where."
  [{:keys [stat x-type y-type]}]
  (let [value-axis (if (and (= y-type :categorical) (not= x-type :categorical)) :x :y)]
    (case stat
      :bin [[:x :bin]]
      :linear-model [[:x :linear-model] [:y :linear-model]]
      :loess [[:x :loess] [:y :loess]]
      :density [[:x :kde]]
      :boxplot [[value-axis :boxplot]]
      :violin [[value-axis :violin]]
      :summary [[:y :summary]]
      :bin2d [[:x :bin2d] [:y :bin2d]]
      :density-2d [[:x :kde2d] [:y :kde2d]]
      [])))

(defn- validate-numeric-columns
  "Report the first column `draft-layer`'s stat reads as numbers
   (`numeric-axes`) and cannot read (`validate-numeric-column`)."
  [draft-layer]
  (doseq [[axis stat-name] (numeric-axes draft-layer)]
    (validate-numeric-column draft-layer axis stat-name)))

(defn unreadable-columns
  "The columns of a resolved draft layer that its stat reads as numbers
   and cannot read, as `{axis column}`: those `validate-numeric-columns`
   reports. Empty where the stat can compute."
  [draft-layer]
  (into {}
        (for [[axis _] (numeric-axes draft-layer)
              :when (= :categorical (get draft-layer (if (= axis :x) :x-type :y-type)))]
          [axis (get draft-layer axis)])))

(defn- min-adjacent-gap
  "Smallest gap between adjacent distinct values, or nil when fewer than two
   distinct values exist. Used to size bars on a numeric/temporal axis where
   there is no categorical band to provide a width."
  [xs]
  (let [sorted (vec (sort (distinct (remove nil? xs))))]
    (when (> (count sorted) 1)
      (reduce min (map (fn [a b] (- (double b) (double a)))
                       sorted (rest sorted))))))

(defn- check-range-columns
  "Report a written value on `:y-min` or `:y-max`, which every mark
   reaching `prepare-points` reads as a column.

   Both keys have two readings, and the layer type decides which: a
   column on `:errorbar`, where every row carries its own bounds, and a
   written value on `:band-h`, which shades one region between two of
   them. Only the column reading reaches `prepare-points`, and a number
   fell through to a column lookup by that name -- the dataset has no
   column called `2.0`, so the extent arithmetic below it died on
   `Cannot invoke \"Object.getClass()\" because \"x\" is null`, naming
   neither the option nor the mark. A keyword or a string that names no
   column is reported earlier, where the pose's columns are listed.

   What counts is whether the data has a column of that name, not what
   the name is made of. A dataset built without column names has
   integer ones, and `pj/lay-point` places `:x 0` against such a column
   -- the data decides. Testing for a keyword or a string here refused
   `{:y-min 2}` on a dataset whose columns are `[0 1 2 3]` while
   listing `2` among the ones available."
  [mark ds-cols y-min y-max]
  (let [available (vec (sort-by str (remove #{:__row-idx :__pos-idx rowid/row-key} ds-cols)))]
    (doseq [[k v] [[:y-min y-min] [:y-max y-max]]]
      (when (and (some? v) (not (contains? ds-cols v)))
        (throw (ex-info (str "pj/lay-" (name mark) " " k " " (pr-str v) " is not a column of this "
                             "layer's data. lay-" (name mark) " reads " k " as a column, one "
                             "bound per row: (pj/lay-" (name mark)
                             " data :x-column :y-column {:y-min :lo-column :y-max :hi-column}). "
                             "Available columns: " available
                             ". On pj/lay-band-h these two keys take a written number instead, "
                             "and shade one region between them.")
                        {:mark mark :aesthetic k :value v
                         :columns available}))))))

(defn prepare-points
  "Clean data, compute domains, group by columns.
   Drops rows with missing values in x/y AND in any referenced numeric
   aesthetic column (color/size/alpha/y-min/y-max/fill) so downstream code
   never sees nil/NaN values where it tries to coerce to double.

   For a `:rect` mark with both axes numeric (a bar at a numeric or temporal
   position), returns a `:bar-width` in data units and widens the x-domain by
   half a bar on each side so edge bars are not clipped."
  [draft-layer]
  (let [{:keys [data x y color color-type color-drawn? size alpha shape
                text-col tooltip-col x-type y-type group mark y-min y-max
                x-end y-end fill bar-width]} draft-layer
        ;; A layer with no `:y` of its own: a histogram, a density, a
        ;; rug. The stat computes what the other axis draws, so the ys
        ;; buffer is synthesized further down.
        ;;
        ;; This used to read `(or (nil? y) (= x y))`, so a layer naming
        ;; one column for both axes was taken to have no `:y` and every
        ;; y came out 0.0 -- a y = x reference diagonal drawn flat along
        ;; the axis, with nothing said. Naming the same column twice is
        ;; a request, not an omission.
        x-only? (nil? y)
        ;; The identity is attached at the leaf, before a facet splits
        ;; the data or a series pivots it, so a row index here says
        ;; which row of the pose's dataset it is rather than which row
        ;; of this panel. An untagged dataset -- a draft layer built by
        ;; hand, in a test or an extension -- falls back to its own
        ;; row numbers.
        data-idx (-> data
                     (tc/add-column :__row-idx (rowid/rows data))
                     ;; Where each row sits in this layer's own data, for a
                     ;; reader indexing the data with it (`extract`'s tiles).
                     (tc/add-column :__pos-idx (range (tc/row-count data))))
        ds-cols (set (tc/column-names data-idx))
        col-ref? (fn [v] (and v (or (keyword? v) (string? v)) (contains? ds-cols v)))
        ;; Referenced numeric aesthetic columns that exist in the dataset
        aesthetic-cols (cond-> []
                         (col-ref? color) (conj color)
                         (col-ref? size)  (conj size)
                         (col-ref? alpha) (conj alpha)
                         (col-ref? y-min)  (conj y-min)
                         (col-ref? y-max)  (conj y-max)
                         (col-ref? x-end)  (conj x-end)
                         (col-ref? y-end)  (conj y-end)
                         (col-ref? fill)  (conj fill))
        drop-cols (vec (distinct (concat (if x-only? [x] [x y]) aesthetic-cols)))
        clean (cond-> (drawable-rows draft-layer data-idx drop-cols)
                (= x-type :categorical) (format-category-column x)
                ;; An end column on a categorical axis names categories
                ;; too, formatted as the column it ends is.
                (and (= x-type :categorical) (col-ref? x-end)) (format-category-column x-end)
                (and (not x-only?) (= y-type :categorical) (col-ref? y-end))
                (format-category-column y-end)
                ;; Format the categorical axis whichever side it is on, so a
                ;; horizontal value bar's category labels (on y) match its band
                ;; scale -- keyword/number categories become display strings.
                (and (not x-only?) (= y-type :categorical))
                (format-category-column y))]
    (check-range-columns mark ds-cols y-min y-max)
    (if (zero? (tc/row-count clean))
      {:points [] :x-domain [0 1] :y-domain [0 1] :no-rows true}
      (let [xs-col (clean x)
            ys-col (if x-only? nil (clean y))
            cat-x? (= x-type :categorical)
            cat-y? (= y-type :categorical)
            ;; A :rect bar with neither axis categorical sits at a numeric (or
            ;; temporal) x position and needs a width in data units: the
            ;; explicit :bar-width, else 0.9 of the smallest gap between
            ;; adjacent x positions, else 1.0 for a lone bar.
            numeric-bar? (and (= mark :rect) (not x-only?) (not cat-x?) (not cat-y?))
            w (when numeric-bar?
                (double (or bar-width
                            (some-> (min-adjacent-gap xs-col) (* 0.9))
                            1.0)))
            ;; A tile spans half the smallest step either side of its
            ;; value on a numeric axis (`scale/tile-span`). The domain
            ;; has to reach the outer tiles' edges, and `extract` draws
            ;; the tiles with the same span, which it reads from here.
            log-axis? (fn [k] (= :log (get-in draft-layer [k :type])))
            ;; The step is read from every row that has a place, before
            ;; rows with a missing fill are dropped: read after, a
            ;; missing cell widened its neighbours to close the gap, and
            ;; the heatmap looked complete.
            ;; `plan/filter-infinities` drops those rows first and keeps
            ;; their places as `:tile-places`.
            placed (fn [axis col] (or (get-in draft-layer [:tile-places axis])
                                      (remove nil? (data-idx col))))
            tile-half-x (when (and (= mark :tile) (not cat-x?))
                          (scale/tile-span (placed :x x) (log-axis? :x-scale)))
            tile-half-y (when (and (= mark :tile) (not x-only?) (not cat-y?))
                          (scale/tile-span (placed :y y) (log-axis? :y-scale)))
            widen-tiles (fn [[lo hi] span]
                          [(first (scale/tile-edges lo span))
                           (second (scale/tile-edges hi span))])
            x-dom (if cat-x?
                    (distinct (concat xs-col (when (col-ref? x-end) (clean x-end))))
                    (let [[lo hi] (numeric-extent xs-col)]
                      (cond
                        (col-ref? x-end)
                        (let [[lo2 hi2] (numeric-extent (clean x-end))]
                          [(min lo lo2) (max hi hi2)])
                        ;; Horizontal value bars (categorical y, numeric x):
                        ;; the bar runs along x, so anchor the x-domain at 0,
                        ;; mirroring the vertical bar's y-domain anchoring below.
                        ;; Not on a log axis, which has no zero: there the bar
                        ;; is drawn from the panel's smallest value
                        ;; (`render.mark/numeric-baseline`), as a counted bar is.
                        (and (= mark :rect) cat-y? (not (log-axis? :x-scale)))
                        [(min 0 lo) (max 0 hi)]
                        ;; Numeric-position bars: widen by half a bar each side
                        ;; so the first and last bars are not clipped.
                        numeric-bar?
                        [(- lo (/ w 2.0)) (+ hi (/ w 2.0))]
                        tile-half-x
                        (widen-tiles [lo hi] tile-half-x)
                        :else [lo hi])))
            y-dom (cond
                    x-only? nil
                    cat-y? (distinct (concat ys-col (when (col-ref? y-end) (clean y-end))))
                    (col-ref? y-end)
                    (let [[lo hi] (numeric-extent ys-col)
                          [lo2 hi2] (numeric-extent (clean y-end))]
                      [(min lo lo2) (max hi hi2)])
                    tile-half-y
                    (widen-tiles (numeric-extent ys-col) tile-half-y)
                    :else (let [[lo hi] (numeric-extent ys-col)]
                            ;; A bar is measured from zero, except on a log
                            ;; axis, as above.
                            (if (and (= mark :rect) (not (log-axis? :y-scale)))
                              [(min 0 lo) (max 0 hi)]
                                ;; Extend domain to include y-min/y-max if present
                                (if (and y-min y-max)
                                  [(min lo (dfn/reduce-min (clean y-min)))
                                   (max hi (dfn/reduce-max (clean y-max)))]
                                  [lo hi]))))
            numeric-color? (and color (= color-type :numerical))
            extract-color (fn [group-val] (group-color draft-layer group-val))
            zero-ys (fn [ds] (dtype/const-reader 0.0 (tc/row-count ds)))
            point-group (fn [ds group-val]
                          (cond-> {:xs (ds x) :ys (if x-only? (zero-ys ds) (ds y))
                                   :row-indices (ds :__row-idx)
                                   :data-positions (ds :__pos-idx)}
                            ;; What separated these rows, kept whole.
                            ;; `:color` is the colour column's value
                            ;; alone, which is what the legend prints;
                            ;; where the grouping is compound the two
                            ;; differ, and a cohort reading the colour
                            ;; put every group sharing a colour in one
                            ;; slot.
                            (some? group-val) (assoc :group-key group-val)
                            (some? group-val) (assoc :color (extract-color group-val))
                            (or numeric-color? color-drawn?)
                            (assoc :color-values (ds color))
                            size (assoc :sizes (ds size))
                            alpha (assoc :alphas (ds alpha))
                            shape (assoc :shapes (ds shape))
                            text-col (assoc :labels (ds text-col))
                            tooltip-col (assoc :tooltips (ds tooltip-col))
                            y-min (assoc :ymins (ds y-min))
                            y-max (assoc :ymaxs (ds y-max))
                            (col-ref? x-end) (assoc :x-ends (ds x-end))
                            (col-ref? y-end) (assoc :y-ends (ds y-end))))
            groups (group-by-columns clean (or group []) point-group)]
        (cond-> {:points groups :x-domain x-dom :y-domain y-dom}
          numeric-bar? (assoc :bar-width w
                              ;; The half bar each side is padding for
                              ;; the axis, as a tile's half step is, so
                              ;; whole-number ticks are judged on the
                              ;; bars' own places: bars at 9 to 12 are
                              ;; ticked 9 10 11 12, not 8.5 9.0 ... 12.5.
                              :x-data-extent (numeric-extent xs-col))
          tile-half-x (assoc :tile-half-x tile-half-x
                             ;; The extent before the half-step, which
                             ;; is padding for the axis: `plan` judges
                             ;; whole-number ticks on it.
                             :x-data-extent (numeric-extent xs-col))
          tile-half-y (assoc :tile-half-y tile-half-y
                             :y-data-extent (numeric-extent ys-col)))))))

;; ---- compute-stat multimethod ----

(defmulti compute-stat
  "Compute a statistical transform for a draft-layer."
  (fn [draft-layer] (or (:stat draft-layer) :identity)))

(defmethod compute-stat :default [draft-layer]
  (let [stat-key (or (:stat draft-layer) :identity)
        registered (sort (filter keyword?
                                 (remove #(or (vector? %) (= :default %))
                                         (keys (methods compute-stat)))))]
    (throw (ex-info (str "Unknown stat: " (pr-str stat-key)
                         ". Supported stats: " (vec registered))
                    {:stat stat-key :supported (vec registered)}))))

;; ---- Doc methods (dispatching on [stat-key :doc]) ----

(defn computes
  "What a layer's stat computes for an axis, as `{axis name}` -- `{:y
   :count}` for a histogram -- or nil where it draws the columns it is
   given.

   A stat declares it with a method on `[stat :computes]`, beside its
   `[stat :doc]`, taking the layer: one stat may compute different
   things by its options, as `:bin` computes a density under
   `:normalize :density`. The names are open keywords; an extension
   names what it computes.

   An axis holding something computed is not the axis of the column it
   was computed from. Two such axes hold the same thing where the name
   and the source column agree, which is what sharing an axis between
   panels asks (`pose/shared-axis-groups`); layers of one panel that
   disagree get a Note (`pose/check-shared-panel!`); and a stat that
   computes `:y` needs no `:y` column (`resolve/resolve-draft-layer`).
   Each of the three read a list of stat names before."
  [layer]
  (let [k (or (:stat layer) :identity)]
    (when (contains? (methods compute-stat) [k :computes])
      (compute-stat (assoc layer :stat [k :computes])))))

(defmethod compute-stat [:bin :computes] [layer]
  {:y (if (= :density (:normalize layer)) :density :count)})
(defmethod compute-stat [:count :computes] [_] {:y :count})
(defmethod compute-stat [:density :computes] [_] {:y :density})

(defmethod compute-stat [:identity :doc] [_] "Pass-through -- no transform")
(defmethod compute-stat [:bin :doc] [_] "Bin numerical values into ranges")
(defmethod compute-stat [:count :doc] [_] "Count occurrences per category")
(defmethod compute-stat [:linear-model :doc] [_] "Linear model -- OLS regression line + optional confidence band")
(defmethod compute-stat [:loess :doc] [_] "LOESS (local regression) smoothing")
(defmethod compute-stat [:density :doc] [_] "Density -- 1D kernel density estimation (KDE)")
(defmethod compute-stat [:boxplot :doc] [_] "Five-number summary + outliers")
(defmethod compute-stat [:violin :doc] [_] "KDE per category (density profile)")
(defmethod compute-stat [:summary :doc] [_] "Mean +/- standard error per category")
(defmethod compute-stat [:bin2d :doc] [_] "2D grid binning (heatmap counts)")
(defmethod compute-stat [:density-2d :doc] [_] "Density 2D -- 2D Gaussian kernel density estimation (KDE)")

(defn written-extent
  "The data-space extent a rule or a band covers, for the four marks
   whose extent is written on the layer rather than read from its rows.

   Two axes, answered separately. The axis the mark names a value on --
   y for `:rule-h` and `:band-h`, x for `:rule-v` and `:band-v` --
   covers what was written, so a rule written outside everything the
   data reaches widens the axis until the line is on the panel. The
   axis the mark spans covers whatever column the layer's mapping names
   there, which is what gives a panel holding nothing but a rule an
   axis to draw against.

   Where the mapping names no column, the spanned axis reports nothing
   and `plan/resolve-panel-domains` falls back to `[0 1]` for a panel
   that has no other extent for it. Reporting `[0 1]` from here instead
   put the rule's own floor and ceiling into the merge, and a layer
   whose values stay under 1 was flattened by it: a rule added beside
   `pj/lay-density` drew the density along the bottom of a y axis
   running 0 to 1. Reported in #plotje > lay-rule-v regression ?

   Both readings apply to the axis the value is written on: the column
   the mapping names there is covered too, so a pose carrying `:x` and
   `:y` and nothing but a rule draws the axes its mapping describes,
   with the rule somewhere on them.

   A categorical axis reports the categories its column holds, as
   `prepare-points` does, and not the written value beside them: a
   number written for a categorical axis is a place among its
   categories rather than a category of its own, so it has nothing to
   add to a list of them and cannot widen one. Whether that place is on
   the axis is asked in `plan/check-written-places`, once every layer
   has contributed and the panel's categories are known.

   The shape returned is a stat result: `:x-domain` and `:y-domain`,
   read by `plan/collect-domain` and `plan/compute-global-y-domain` the
   same way every other mark's is. There are no `:points`, because
   these four marks draw no rows -- `extract-layer` reads the written
   values straight from the draft layer."
  [{:keys [mark data x y x-type y-type] :as draft-layer}]
  (let [col-of (fn [col]
                 (when (and data col (tc/dataset? data))
                   (try (data col) (catch Exception _ nil))))
        numbers (fn [c] (->> c (remove nil?) (filter number?) seq))
        axis (fn [col cat? written]
               (let [c (col-of col)]
                 (if (and cat? (some? c))
                   (distinct c)
                   (let [ns (numbers c)
                         vals (cond-> []
                                ns (into ns)
                                written (into written))]
                     (when (seq vals)
                       [(reduce min vals) (reduce max vals)])))))
        x-written (resolve/written-values draft-layer :x)
        y-written (resolve/written-values draft-layer :y)
        x-dom (axis x (= x-type :categorical) x-written)
        y-dom (axis y (= y-type :categorical) y-written)]
    (cond-> {}
      (seq x-dom) (assoc :x-domain (vec x-dom))
      (seq y-dom) (assoc :y-domain (vec y-dom)))))

(defn- finite-reach?
  "A reach a point can be moved by: a finite number, zero or more."
  [v]
  (and (number? v)
       (not (Double/isNaN (double v)))
       (not (Double/isInfinite (double v)))
       (>= (double v) 0.0)))

(defn- jitter-error
  "The error for a `:jitter` value Plotje does not read, naming the
   forms it does."
  [written why]
  (ex-info (str ":jitter is true, false, a reach in drawing units such as 5, or a map"
                " from :x and :y to true or to a reach in data units, such as {:y 0.4}. "
                (when (seq why) (str why " ")) "Got " (pr-str written) ".")
           {:jitter written}))

(defn- data-resolution
  "The smallest gap between two distinct values in `vs`, or nil when
   they hold fewer than two -- the resolution ggplot2 reads a jitter's
   default reach from."
  [vs]
  (let [sorted (vec (sort (distinct (map double vs))))]
    (when (> (count sorted) 1)
      (reduce min (map - (rest sorted) sorted)))))

(defn resolve-jitter
  "The `:jitter` a layer draws, checked, with `true` and the map form
   resolved into reaches the renderer applies.

   `false` passes through, and so does a number: a reach in drawing
   units, by which a mark moves along both axes.

   A map names the aesthetics that move, `:x` and `:y`; an aesthetic it
   leaves out does not move. Its values are in data units. On a
   categorical axis a number is a fraction of the step between two
   categories. On a numerical axis a number is read in the axis's own
   units -- log10 units on a log axis, as a `:binwidth` is. `true` is
   0.4 of the axis's resolution: the smallest gap between two distinct
   values, or 1 where there is one value, and one step on a categorical
   axis -- ggplot2's `geom_jitter` default. A temporal axis takes only
   `true`, since its data units are milliseconds.

   `true` alone is `{:x true :y true}`: every axis moves by 0.4 of its
   resolution, whatever its type, so a moved mark stays nearer its own
   value than any other value of its column.

   Each resolved aesthetic is `{:band r}` (a fraction of the step) or
   `{:data r :log? b}`; one with nothing to move is left out. `stat` is
   the identity stat's result, whose `:points` give the resolution."
  [draft-layer stat]
  (let [j (:jitter draft-layer)]
    (cond
      (or (nil? j) (false? j)) j

      (true? j) (resolve-jitter (assoc draft-layer :jitter {:x true :y true}) stat)

      (number? j)
      (if (finite-reach? j) j (throw (jitter-error j "A reach is a finite number, zero or more.")))

      (map? j)
      (do
        (when-let [bad (seq (remove #{:x :y} (keys j)))]
          (throw (jitter-error j (str "A map names the aesthetics :x and :y, and "
                                      (pr-str (vec bad)) " is neither."))))
        (doseq [[_ v] j]
          (when-not (or (boolean? v) (finite-reach? v))
            (throw (jitter-error j "Each value in the map is true, false, or a finite reach, zero or more."))))
        (into {}
              (keep (fn [[aes v]]
                      (let [categorical? (= :categorical (get draft-layer (if (= aes :x) :x-type :y-type)))
                            temporal? (get draft-layer (if (= aes :x) :x-temporal? :y-temporal?))
                            log? (= :log (get-in draft-layer [(if (= aes :x) :x-scale :y-scale) :type]))
                            values (fn [] (mapcat (if (= aes :x) :xs :ys) (:points stat)))]
                        (cond
                          (or (false? v) (and (number? v) (zero? (double v)))) nil

                          (and temporal? (number? v))
                          (throw (jitter-error j (str "On a temporal axis, as " aes " is here, the map takes only true:"
                                                      " its data units are milliseconds.")))

                          ;; The resolution of a categorical axis is one step.
                          categorical?
                          [aes {:band (if (true? v) 0.4 (double v))}]

                          (true? v)
                          (let [vs (cond->> (filter number? (values))
                                     log? (keep #(when (pos? (double %)) (Math/log10 (double %)))))]
                            [aes {:data (* 0.4 (double (or (data-resolution vs) 1.0)))
                                  :log? log?}])

                          :else [aes {:data (double v) :log? log?}]))))
              j))

      :else (throw (jitter-error j "")))))

(defn- widen-by-jitter
  "`result`'s numerical domains widened by the data reach a resolved
   `:jitter` map moves values by, so a moved value is drawn inside the
   panel, as ggplot2 trains its scales on the jittered values. A reach
   on a log axis is a log10 step, so the ends are divided and
   multiplied by a power of 10."
  [result jitter]
  (reduce (fn [r aes]
            (let [{:keys [data log?]} (get jitter aes)
                  k (if (= aes :x) :x-domain :y-domain)
                  [lo hi :as dom] (get r k)]
              (if (and data (pos? data) (= 2 (count dom)) (number? lo) (number? hi))
                (assoc r k (if log?
                             [(/ (double lo) (Math/pow 10.0 data)) (* (double hi) (Math/pow 10.0 data))]
                             [(- (double lo) data) (+ (double hi) data)]))
                r)))
          result
          [:x :y]))

(defmethod compute-stat :identity [{:keys [mark x y x-type] :as draft-layer}]
  (when (and (#{:lollipop :errorbar :pointrange} mark)
             (or (nil? y) (= x y))
             (= x-type :categorical))
    (throw (ex-info (str "Mark :" (name mark) " requires both :x and :y columns with numeric :y.")
                    {:mark mark :x x :y y})))
  (if (resolve/written-position-marks mark)
    (written-extent draft-layer)
    (let [result (prepare-points draft-layer)]
      (if (contains? draft-layer :jitter)
        (let [jitter (resolve-jitter draft-layer result)]
          (cond-> (assoc result :jitter jitter)
            (map? jitter) (widen-by-jitter jitter)))
        result))))

;; ---- Binning ----

(defn- log-axis?
  "Whether the layer's `k` axis -- `:x-scale` or `:y-scale` -- is a log
   scale, on which a stat computes in base-10 logarithms."
  [draft-layer k]
  (= :log (get-in draft-layer [k :type])))

(defn- in-log10
  "`ds` with `col` replaced by its base-10 logarithm. The rows reach a
   stat already holding positive values there: `plan/filter-log-nonpositive`
   removes the others, and reports them, before any stat runs."
  [ds col]
  (tc/add-or-replace-column ds col (dtype/clone (dfn/log10 (ds col)))))

(defn- from-log10
  "A value, a vector or a buffer of values in base-10 logarithms, read
   back as data values, in the same kind of collection."
  [v]
  (cond
    (number? v) (Math/pow 10.0 (double v))
    (vector? v) (mapv #(Math/pow 10.0 (double %)) v)
    :else (dtype/clone (dfn/pow 10.0 v))))

(defn- tiles-from-log10
  "A tile dataset whose `:x-lo`/`:x-hi` (where `log-x?`) and
   `:y-lo`/`:y-hi` (where `log-y?`) are in base-10 logarithms, read back
   as data values."
  [tiles log-x? log-y?]
  (cond-> tiles
    log-x? (tc/update-columns [:x-lo :x-hi] from-log10)
    log-y? (tc/update-columns [:y-lo :y-hi] from-log10)))

(defn- widen-degenerate-bins
  "Give a bin of zero width a real one, so a histogram of a column
   holding a single distinct value draws a bar a reader can see.

   `fastmath.stats/histogram` answers such a column with one bin whose
   `:min` and `:max` are both the value, and a bar of zero width is a
   shape `svg-summary` counts and nobody sees. ggplot2 draws a visible
   bar for the same data, and so does the `:binwidth` path here, which
   builds its own edges -- only the bin counts fastmath picks were
   affected, which is `:bins` and the default alike.

   A written `:x` reaches this too: `{:x 2}` is broadcast into a
   constant column before any stat runs, so a value written on a
   histogram and a column that happens to be constant are the same
   thing by the time the binning sees them, and one rule covers both.

   The width is the padding `scale/pad-domain` gives that same
   degenerate extent, halved, so the bar fills half the panel the axis
   builds around it. Reusing the domain's own rule keeps a bar and the
   axis it is drawn on from drifting apart -- and it is relative, so a
   column of a constant million is not given a bar a millionth of its
   panel wide."
  [bin-maps padding]
  (mapv (fn [b]
          (let [lo (double (:min b))
                hi (double (:max b))]
            (if (== lo hi)
              (let [[pad-lo _] (scale/pad-domain [lo lo] nil padding)
                    half (/ (- lo (double pad-lo)) 2.0)]
                (assoc b
                       :min (- lo half)
                       :max (+ lo half)
                       :step (* 2.0 half)))
              b)))
        bin-maps))

(defn- exact-width-bins
  "Build exact-`bw`-wide bin maps for a numeric column, in the ggplot2
   style (bins anchored at `lo`, extending in both directions to cover
   the data). Returns a vector of maps `{:min :max :count}`. Each bin
   covers the half-open interval `[min, max)` except for the last bin,
   which is closed on the right so the max value is included.
   `lo-anchor` is the anchor of the first bin's left edge -- typically
   the column's min value, so bin 0 starts exactly at the minimum."
  [col lo-anchor bw]
  (let [lo (double lo-anchor)
        bw (double bw)
        [data-lo data-hi] (numeric-extent col)
        dlo (double data-lo)
        dhi (double data-hi)
        ;; Pick the lowest bin index that covers data-lo.
        i0 (long (Math/floor (/ (- dlo lo) bw)))
        ;; And the highest bin index that covers data-hi. When data-hi
        ;; sits exactly on a boundary, fold it into the previous bin
        ;; (right-closed on the last bin).
        raw-i1 (long (Math/floor (/ (- dhi lo) bw)))
        i1 (if (and (> raw-i1 i0)
                    (== (+ lo (* bw raw-i1)) dhi))
             (dec raw-i1)
             raw-i1)
        n-bins (inc (- i1 i0))
        edges (mapv (fn [k] (+ lo (* bw (double (+ i0 k))))) (range (inc n-bins)))
        counts (long-array n-bins)
        n (dtype/ecount col)]
    (dotimes [k n]
      (let [v (double (col k))
            idx (long (Math/floor (/ (- v lo) bw)))
            idx (min (dec n-bins) (max 0 (- idx i0)))]
        (aset counts idx (inc (aget counts idx)))))
    (mapv (fn [k]
            {:min (nth edges k)
             :max (nth edges (inc k))
             :count (aget counts k)})
          (range n-bins))))

(defmethod compute-stat :bin [{:keys [data x x-type group cfg normalize] :as draft-layer}]
  (validate-numeric-columns draft-layer)
  (when-let [b (:bins draft-layer)]
    (when-not (and (number? b) (pos? b))
      (throw (ex-info (str ":bins must be a positive number, got: " (pr-str b))
                      {:bins b}))))
  (when-let [bw (:binwidth draft-layer)]
    (when-not (and (number? bw) (pos? bw))
      (throw (ex-info (str ":binwidth must be a positive number, got: " (pr-str bw))
                      {:binwidth bw}))))
  (let [log-x? (log-axis? draft-layer :x-scale)
        ;; On a log axis the bins are equal in log units, as the axis
        ;; draws them, and a `:binwidth` is read in log units; the edges
        ;; are read back as data values at the end.
        clean (cond-> (drawable-rows draft-layer data [x])
                (= x-type :categorical) (format-category-column x)
                log-x? (in-log10 x))
        xs-col (clean x)
        user-binwidth (:binwidth draft-layer)
        ;; Compute a shared anchor when :binwidth is supplied, so every
        ;; group uses the same bin boundaries (important for stacked and
        ;; colored histograms -- otherwise groups with different minima
        ;; produce misaligned bars).
        shared-lo (when user-binwidth
                    (when (pos? (tc/row-count clean))
                      (double (dfn/reduce-min xs-col))))]
    (if (zero? (tc/row-count clean))
      {:bins [] :max-count 0 :x-domain [0 1] :y-domain [0 1] :no-rows true}
      (let [;; Determine bin method: :bins (exact count) > :binwidth
            ;; (exact width) > cfg heuristic.
            bin-arg (or (:bins draft-layer)
                        (:bin-method (or cfg defaults/defaults)))
            ;; The edges every group is counted on, chosen once over the
            ;; whole layer, as ggplot2 bins a layer: a bar of one group
            ;; then covers the same interval as the bar of another, so
            ;; the two can be stacked, dodged, or compared where they
            ;; overlap. The `:binwidth` path shares edges through
            ;; `shared-lo` instead.
            [layer-lo layer-hi] (numeric-extent xs-col)
            layer-bins (when (and (not user-binwidth) (< (double layer-lo) (double layer-hi)))
                         (:size (stats/histogram xs-col bin-arg)))
            all-bin-data (group-by-columns
                          clean (or group [])
                          (fn [ds gv]
                            (let [bin-maps (if user-binwidth
                                             ;; Exact-width path: respects the
                                             ;; user's :binwidth literally.
                                             (exact-width-bins (ds x) shared-lo user-binwidth)
                                             ;; Equal-count path (default or
                                             ;; explicit :bins): lets fastmath
                                             ;; pick bin edges.
                                             (widen-degenerate-bins
                                              (:bins-maps (if layer-bins
                                                            (stats/histogram (ds x) layer-bins [layer-lo layer-hi])
                                                            (stats/histogram (ds x) bin-arg)))
                                              (:domain-padding (or cfg defaults/defaults))))
                                  ;; Counted on the layer's edges, a group
                                  ;; is given the empty bins past its own
                                  ;; values too; they draw nothing, and
                                  ;; are left out. A layer of one group
                                  ;; has a value in its first and last
                                  ;; bin, so it keeps every bin.
                                  bin-maps (->> bin-maps
                                                (drop-while #(zero? (:count %)))
                                                reverse
                                                (drop-while #(zero? (:count %)))
                                                reverse
                                                vec)]
                              (cond-> {:bin-maps bin-maps}
                                ;; What separated these rows, kept whole,
                                ;; for a dodge to tell the groups apart
                                ;; by, as `cohort-key` reads it.
                                (some? gv) (assoc :group-key gv)
                                ;; A group of one value is drawn as a bin
                                ;; widened around it. It reports the
                                ;; extent that, padded as every extent
                                ;; is, gives the axis `scale/pad-domain`
                                ;; builds around the value alone -- the
                                ;; axis the bin was sized for.
                                ;; Only where the whole layer is one value:
                                ;; a group of one value inside a wider
                                ;; layer is counted on the layer's edges.
                                (and (not user-binwidth)
                                     (nil? layer-bins)
                                     (pos? (tc/row-count ds))
                                     (== (dfn/reduce-min (ds x)) (dfn/reduce-max (ds x))))
                                (assoc :reach (let [v (double (dfn/reduce-min (ds x)))
                                                    padding (double (:domain-padding (or cfg defaults/defaults)))
                                                    [lo _] (scale/pad-domain [v v] nil padding)
                                                    half (/ (- v (double lo)) (+ 1.0 (* 2.0 padding)))]
                                                [(- v half) (+ v half)]))
                                (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
            ;; When normalize=:density, convert counts to density (area integrates to 1)
            all-bin-data (if (= normalize :density)
                           (mapv (fn [bd]
                                   (let [n (reduce + 0 (map :count (:bin-maps bd)))
                                         bin-maps' (mapv (fn [b]
                                                           (let [bw (- (double (:max b)) (double (:min b)))
                                                                 density (if (and (pos? n) (pos? bw))
                                                                           (/ (double (:count b)) (* n bw))
                                                                           0.0)]
                                                             (assoc b :count density)))
                                                         (:bin-maps bd))]
                                     (assoc bd :bin-maps bin-maps')))
                                 all-bin-data)
                           all-bin-data)
            ;; Floor at 1 for raw counts; floor at 0 for density (values are typically < 1)
            floor (if (= normalize :density) 0 1)
            all-counts (for [{:keys [bin-maps]} all-bin-data
                             b bin-maps]
                         (:count b))
            max-count (reduce max floor all-counts)
            ;; Truthful y-domain: range of values that produce visible bars.
            ;; Zero-count bins emit no bar, so they don't contribute. Lower
            ;; bound = min positive count; bar's visual baseline-at-zero is
            ;; a mark concern, applied at the global-domain stage.
            positive-counts (filter pos? all-counts)
            min-y (if (seq positive-counts) (reduce min positive-counts) floor)]
        (cond-> {:bins all-bin-data
                 :max-count max-count
                 ;; A group of one value is drawn as a bin widened around it
                 ;; (`widen-degenerate-bins`), past the values, and an axis
                 ;; shared with other panels has to reach it.
                 :x-domain (let [[lo hi] (numeric-extent xs-col)
                                 reach (mapcat :reach all-bin-data)
                                 edges (when user-binwidth
                                         (for [bd all-bin-data
                                               b (:bin-maps bd)
                                               e [(:min b) (:max b)]]
                                           (double e)))]
                             ;; Bins of a written width start at the
                             ;; smallest value and end past the largest,
                             ;; so the axis reaches the last bin's far
                             ;; edge and the bar is drawn whole. The
                             ;; values and a degenerate group's reach are
                             ;; kept, so one value's bar stays its width.
                             (if (or (seq edges) (seq reach))
                               (let [ends (concat edges reach)]
                                 [(reduce min (double lo) ends)
                                  (reduce max (double hi) ends)])
                               [lo hi]))
                 :y-domain [min-y max-count]}
          log-x? (-> (update :x-domain #(mapv from-log10 %))
                     (update :bins (fn [bds]
                                     (mapv (fn [bd]
                                             (update bd :bin-maps
                                                     (fn [ms] (mapv #(-> %
                                                                         (update :min from-log10)
                                                                         (update :max from-log10))
                                                                    ms))))
                                           bds)))))))))

;; ---- Counting ----

(defn- counts->points
  "The same counts read as points -- one per bar, at (category, count), with
   the count as its label. This is what makes a computed count available to a
   text mark: `(pj/lay-label {:stat :count})` labels each bar with its own
   height without the caller pre-aggregating (issue #14). Derived from the
   bars rather than counted again, so a label cannot disagree with the bar it
   names."
  [bars]
  (mapv (fn [{:keys [color counts]}]
          {:color color
           :xs (mapv :category counts)
           :ys (mapv :count counts)
           :labels (mapv :count counts)})
        bars))

(defmethod compute-stat :count [draft-layer]
  ;; A facet panel of no rows draws "no data" whatever its column's
  ;; type, which nothing could be read from (`resolve/resolve-draft-layer`).
  (when-not (or (= (:x-type draft-layer) :categorical)
                (resolve/empty-facet-panel? draft-layer (:data draft-layer)))
    ;; The column is on `:x` here whichever axis it was written on:
    ;; `pose/side-on` moves a column named on `:y` alone to `:x` and
    ;; flips the coordinates, so the message names the column and both
    ;; spellings of its type, and not an axis.
    (let [{:keys [data x x-type layer-type mark]} draft-layer
          ;; Named as the writer called it: a line given `{:stat :count}`
          ;; is not a bar.
          lay (if (keyword? layer-type) (str "pj/lay-" (name layer-type)) "pj/lay")]
      ;; An empty column and an all-missing one have the tech.ml.dataset
      ;; column dtype :boolean, so they read as categorical whatever
      ;; they were meant to hold, and pass this check. Data filtered to
      ;; no rows keeps its columns' tech.ml.dataset column dtypes, so a
      ;; numerical column of no rows arrives here, and the type is not
      ;; what is wrong with it. Described as the other layers that group
      ;; by category describe it (`resolve/column-phrase`).
      (throw (ex-info (if (and (tc/dataset? data) (resolve/no-values? data x))
                        (str lay " (counting) requires a categorical column, "
                             "but " (pr-str x) " " (resolve/column-phrase data x) ". "
                             "A layer that groups by category needs at least one row "
                             "carrying a category.")
                        (str lay " (counting) requires a categorical column, "
                             "but " x " is " (name (or x-type :unknown))
                             ". Use pj/lay-histogram to bin numeric data, convert " x
                             " to a string column, or treat the numeric column as categorical"
                             " by writing the type of the axis it is named on: {:x-type :categorical}"
                             " for a column on :x, {:y-type :categorical} for a column on :y."
                             (when (= :rect mark)
                               " For horizontal bars, name the column on :y or add (pj/coord :flip).")))
                      {:stat :count :x x :x-type x-type}))))
  (let [{:keys [data x x-type group]} draft-layer
        group-cols (or group [])
        clean (cond-> (drop-missing-reported data [x])
                (= x-type :categorical) (format-category-column x))
        categories (distinct (clean x))]
    (if (empty? categories)
      {:categories [] :bars [] :max-count 0 :x-domain [] :y-domain [0 1] :no-rows true}
      ;; Use tc/group-by for efficient counting
      (let [color-col (first group-cols)
            has-color? (seq group-cols)
            clean-c (if has-color? (drawable-rows draft-layer clean []) clean)
            color-cats (when has-color? (defaults/sort-categories (distinct (clean-c color-col))))
            ;; Single tc/group-by handles both colored and uncolored cases
            grouped (tc/group-by clean-c
                                 (if has-color? [x color-col] [x])
                                 {:result-type :as-map})]
        (if has-color?
          (let [count-fn (fn [cat cc]
                           ;; When color column == x column, cat must equal cc
                           ;; (otherwise the combination is impossible)
                           (if (and (= x color-col) (not= cat cc))
                             0
                             (if-let [ds (get grouped (zipmap [x color-col] [cat cc]))]
                               (tc/row-count ds) 0)))
                all-counts (for [cat categories, cc color-cats] (count-fn cat cc))
                max-count (reduce max 1 all-counts)
                positive-counts (filter pos? all-counts)
                min-y (if (seq positive-counts) (reduce min positive-counts) 1)
                bars (vec (for [cc color-cats]
                            {:color cc
                             :counts (mapv (fn [cat] {:category cat :count (count-fn cat cc)})
                                           categories)}))]
            {:categories categories
             :bars bars
             :points (counts->points bars)
             :max-count max-count
             :x-domain categories
             :y-domain [min-y max-count]})
          (let [counts-by-cat (mapv (fn [cat]
                                      {:category cat
                                       :count (if-let [ds (get grouped {x cat})]
                                                (tc/row-count ds) 0)})
                                    categories)
                all-counts (map :count counts-by-cat)
                max-count (reduce max 1 all-counts)
                positive-counts (filter pos? all-counts)
                min-y (if (seq positive-counts) (reduce min positive-counts) 1)
                bars [{:counts counts-by-cat}]]
            {:categories categories
             :bars bars
             :points (counts->points bars)
             :max-count max-count
             :x-domain categories
             :y-domain [min-y max-count]}))))))

;; ---- Linear Regression ----

(defn- too-few-rows
  "The groups a smooth draws nothing for because each holds fewer rows
   than its fit needs, as `{:stat :min-rows :columns :groups}` with
   `:groups` a vector of `[group-value row-count]` -- the whole layer as
   one group of value nil where `group` is empty. Nil where no group is
   dropped, and for a layer of no rows, which draws \"no data\"
   already. Read by `plan/warn-too-few-rows!`, which prints one warning
   per plan rather than one per panel."
  [stat clean group min-rows]
  (when (pos? (tc/row-count clean))
    (let [small (filterv #(< (second %) min-rows)
                         (group-by-columns clean (or group [])
                                           (fn [ds gv] [gv (tc/row-count ds)])))]
      (when (seq small)
        {:stat stat :min-rows min-rows :columns (vec group) :groups small}))))

(defn fit-lm
  "Fit a linear model, return {:x1 :y1 :x2 :y2}."
  [xs-col ys-col]
  (let [model (regr/lm ys-col xs-col)
        x-min (dfn/reduce-min xs-col)
        x-max (dfn/reduce-max xs-col)]
    {:x1 x-min :y1 (regr/predict model [x-min])
     :x2 x-max :y2 (regr/predict model [x-max])}))

(defn fit-lm-with-se
  "Fit a linear model and compute confidence band on a grid of x-values.
   Returns {:xs [...] :ys [...] :ymins [...] :ymaxs [...] :x1 :y1 :x2 :y2}."
  [xs-col ys-col n-grid level]
  (let [model (regr/lm ys-col xs-col)
        sigma (double (:sigma model))
        xtxinv (:xtxinv model)
        df-resid (long (get-in model [:df :residual]))
        ;; t critical value for confidence level
        t-dist (frand/distribution :t {:degrees-of-freedom df-resid})
        t-val (frand/icdf t-dist (+ 0.5 (/ (double level) 2.0)))
        ;; Matrix entries for se computation: [1, x] * xtxinv * [1, x]^T
        a00 (.getEntry xtxinv 0 0)
        a01 (.getEntry xtxinv 0 1)
        a11 (.getEntry xtxinv 1 1)
        x-min (dfn/reduce-min xs-col)
        x-max (dfn/reduce-max xs-col)
        step (if (<= n-grid 1) 0.0 (/ (- x-max x-min) (dec (double n-grid))))
        grid-xs (dtype/clone (dfn/+ x-min (dfn/* step (range n-grid))))
        ;; Realized: the fitted values are read three times below (the
        ;; curve and the two edges of the band) and again by every
        ;; consumer of the result. A lazy reader predicts again on each
        ;; read.
        grid-ys (dtype/clone (dtype/emap #(regr/predict model [%]) :float64 grid-xs))
        h (dfn/+ a00 (dfn/* 2.0 a01 grid-xs) (dfn/* a11 grid-xs grid-xs))
        se (dfn/* sigma (dfn/sqrt h))
        grid-ymins (dtype/clone (dfn/- grid-ys (dfn/* t-val se)))
        grid-ymaxs (dtype/clone (dfn/+ grid-ys (dfn/* t-val se)))]
    {:xs grid-xs :ys grid-ys
     :ymins grid-ymins :ymaxs grid-ymaxs
     :x1 x-min :y1 (regr/predict model [x-min])
     :x2 x-max :y2 (regr/predict model [x-max])}))

(defn- in-axis-units
  "`fit` -- a function of the x and y columns returning the keys below --
   run in the units each axis draws: on a log axis the column is fitted
   as its base-10 logarithm, and what the fit returns is read back as
   data values. The renderer draws a line straight between its ends and
   a curve straight between its grid points, and on a log axis those are
   straight in log units. ggplot2 computes every stat after the scale's
   transformation too; `:bin` and `:density` follow the same rule."
  [fit log-x? log-y?]
  (if-not (or log-x? log-y?)
    fit
    (fn [xs ys & args]
      (let [to-log #(dtype/clone (dfn/log10 %))
            r (apply fit (if log-x? (to-log xs) xs) (if log-y? (to-log ys) ys) args)
            back (fn [m ks] (reduce (fn [m k] (cond-> m (some? (m k)) (update k from-log10))) m ks))]
        (cond-> r
          log-x? (back [:x1 :x2 :xs])
          log-y? (back [:y1 :y2 :ys :ymins :ymaxs]))))))

(defmethod compute-stat :linear-model [{:keys [data x y group cfg] :as draft-layer}]
  (validate-numeric-columns draft-layer)
  (let [se (:confidence-band draft-layer)
        level (or (:level draft-layer) 0.95)
        n-grid (or (:se-n-grid (or cfg defaults/defaults)) 80)
        fit-lm (in-axis-units fit-lm (log-axis? draft-layer :x-scale) (log-axis? draft-layer :y-scale))
        fit-lm-with-se (in-axis-units fit-lm-with-se (log-axis? draft-layer :x-scale) (log-axis? draft-layer :y-scale))
        clean (drawable-rows draft-layer data [x y])
        n (tc/row-count clean)
        dropped (too-few-rows :linear-model clean group 3)]
    (cond->
     (if (or (< n 3)
             (near-constant? (clean x)))
      (cond-> {:lines []
               :x-domain (if (pos? n) (numeric-extent (clean x)) [0 1])
               :y-domain (if (pos? n) (numeric-extent (clean y)) [0 1])}
        (zero? n) (assoc :no-rows true)
        se (assoc :ribbons []))
      (if se
        ;; With confidence band
        (let [results (group-by-columns
                       clean (or group [])
                       (fn [ds gv]
                         (when (and (>= (tc/row-count ds) 3)
                                    (not (near-constant? (ds x))))
                           (cond-> (fit-lm-with-se (ds x) (ds y) n-grid level)
                             (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
              results (remove nil? results)
              lines (mapv (fn [{:keys [x1 y1 x2 y2 color]}]
                            (cond-> {:x1 x1 :y1 y1 :x2 x2 :y2 y2}
                              (some? color) (assoc :color color)))
                          results)
              ribbons (mapv (fn [{:keys [xs ys ymins ymaxs color]}]
                              (cond-> {:xs xs :ys ys :ymins ymins :ymaxs ymaxs}
                                (some? color) (assoc :color color)))
                            results)
              ymin-bufs (seq (map :ymins results))
              ymax-bufs (seq (map :ymaxs results))
              y-ext (numeric-extent (clean y))
              y-lo (min (first y-ext) (if ymin-bufs (dfn/reduce-min (dtype/concat-buffers ymin-bufs)) (first y-ext)))
              y-hi (max (second y-ext) (if ymax-bufs (dfn/reduce-max (dtype/concat-buffers ymax-bufs)) (second y-ext)))]
          {:lines lines
           :ribbons ribbons
           :x-domain (numeric-extent (clean x))
           :y-domain [y-lo y-hi]})
        ;; Without confidence band (original behavior)
        (let [lines (group-by-columns
                     clean (or group [])
                     (fn [ds gv]
                       (when (and (>= (tc/row-count ds) 3)
                                  (not (near-constant? (ds x))))
                         (cond-> (fit-lm (ds x) (ds y))
                           (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
              lines (vec (remove nil? lines))
              ;; A fitted line can end above or below every row, so the
              ;; axis covers its ends as well as the data.
              [y-lo y-hi] (numeric-extent (clean y))
              ends (mapcat (juxt :y1 :y2) lines)]
          {:lines lines
           :x-domain (numeric-extent (clean x))
           :y-domain [(reduce min y-lo ends) (reduce max y-hi ends)]})))
      dropped (assoc :too-few-rows dropped))))

;; ---- LOESS Smoothing ----

(defn- dedup-xy
  "Average y-values for duplicate x-values in sorted arrays.
   Returns [unique-xs averaged-ys] as double arrays.
   Inputs must be sorted double arrays of the same length."
  [^doubles xs ^doubles ys]
  (let [n (alength xs)]
    (if (zero? n)
      [(double-array 0) (double-array 0)]
      (let [;; worst case: all unique -> n entries
            out-x (double-array n)
            out-y (double-array n)]
        (loop [i 1
               run-start 0
               y-sum (aget xs 0) ;; will be overwritten below
               out-idx 0]
          (let [cur-x (aget xs run-start)
                y-sum (if (== i 1) (aget ys 0) y-sum)]
            (if (< i n)
              (let [xi (aget xs i)]
                (if (== xi cur-x)
                  (recur (inc i) run-start (+ y-sum (aget ys i)) out-idx)
                  (do
                    (aset out-x out-idx cur-x)
                    (aset out-y out-idx (/ y-sum (double (- i run-start))))
                    (recur (inc i) i (aget ys i) (inc out-idx)))))
              ;; flush last run
              (let [cnt (- i run-start)]
                (aset out-x out-idx cur-x)
                (aset out-y out-idx (/ y-sum (double cnt)))
                (let [total (inc out-idx)]
                  [(java.util.Arrays/copyOf out-x total)
                   (java.util.Arrays/copyOf out-y total)])))))))))

(def ^:private loess-fn-impl
  "fastmath's LOESS smoother, found where the fastmath on the classpath
   keeps it.

   Up to the October 2026 snapshots of 3.0.0-alpha10 it is
   `fastmath.interpolation.acm/loess`, on Apache Commons Math; after
   them it is `fastmath.interpolation.loess/loess`, written in fastmath,
   and `acm` no longer has it. Both take `[xs ys {:bandwidth :iters}]`
   and return a function of one x. Resolved at first use rather than
   required, so Plotje loads against either fastmath: requiring the
   old namespace's var made Plotje fail to load wherever a project
   resolved a newer fastmath. The old location is tried first, so the
   fastmath Plotje pins draws the same curves it always has."
  (delay
    (or (try (requiring-resolve 'fastmath.interpolation.acm/loess)
             (catch Exception _ nil))
        (try (requiring-resolve 'fastmath.interpolation.loess/loess)
             (catch Exception _ nil))
        (throw (ex-info (str "No LOESS smoother found in this fastmath: neither"
                             " fastmath.interpolation.acm/loess nor"
                             " fastmath.interpolation.loess/loess resolves.")
                        {:tried '[fastmath.interpolation.acm/loess
                                  fastmath.interpolation.loess/loess]})))))

(defn- loess
  "A LOESS smoother through `xs` and `ys`, as a function of one x."
  [xs ys opts]
  ((deref loess-fn-impl) xs ys opts))

(defn fit-loess
  "Fit a LOESS curve, return {:xs ... :ys ...} evaluated on a grid."
  [xs-col ys-col n-grid bandwidth]
  (let [order (dtype/->int-array (argops/argsort xs-col))
        sorted-xs (dtype/->double-array (dtype/indexed-buffer order xs-col))
        sorted-ys (dtype/->double-array (dtype/indexed-buffer order ys-col))
        [uxs uys] (dedup-xy sorted-xs sorted-ys)
        ;; iters 4 matches R's loess default; Apache Commons' default of 2
        ;; is less robust against outliers.
        loess-fn (loess uxs uys {:bandwidth bandwidth :iters 4})
        x-min (dfn/reduce-min xs-col)
        x-max (dfn/reduce-max xs-col)
        step (if (<= n-grid 1) 0.0 (/ (- x-max x-min) (dec (double n-grid))))
        grid-xs (dtype/clone (dfn/+ x-min (dfn/* step (range n-grid))))
        ;; Realized once: a lazy reader runs the fit again on every read,
        ;; and the result is read for its extent, by the plan and by the
        ;; renderer.
        grid-ys (dtype/clone (dtype/emap loess-fn :float64 grid-xs))]
    {:xs grid-xs :ys grid-ys}))

(defn fit-loess-with-se
  "Fit LOESS with bootstrap confidence band. Returns
   {:xs :ys :ymins :ymaxs} evaluated on a grid."
  [xs-col ys-col n-grid bandwidth level n-boot]
  (let [;; Original fit (with dedup for duplicate x-values)
        order (dtype/->int-array (argops/argsort xs-col))
        sorted-xs (dtype/->double-array (dtype/indexed-buffer order xs-col))
        sorted-ys (dtype/->double-array (dtype/indexed-buffer order ys-col))
        [uxs uys] (dedup-xy sorted-xs sorted-ys)
        ;; iters 4 matches R's loess default; Apache Commons' default of 2
        ;; is less robust against outliers.
        loess-fn (loess uxs uys {:bandwidth bandwidth :iters 4})
        x-min (dfn/reduce-min xs-col)
        x-max (dfn/reduce-max xs-col)
        step (if (<= n-grid 1) 0.0 (/ (- x-max x-min) (dec (double n-grid))))
        grid-xs (dtype/clone (dfn/+ x-min (dfn/* step (range n-grid))))
        ;; Realized once, as in `fit-loess`.
        grid-ys (dtype/clone (dtype/emap loess-fn :float64 grid-xs))

        ;; Bootstrap: resample via tensor, fit LOESS, evaluate on grid
        t (tensor/->tensor [xs-col ys-col] :datatype :float64)
        n (long (second (dtype/shape t)))
        rng-inst (frand/rng :jdk 42)
        boot-grid-ys (for [_ (range n-boot)]
                       (let [indices (int-array (repeatedly n #(frand/irandom rng-inst (int n))))
                             sampled (tensor/select t :all indices)
                             order (argops/argsort (tensor/select sampled 0 :all))
                             sorted (tensor/select sampled :all order)
                             sorted-xs (dtype/->double-array (tensor/select sorted 0 :all))
                             sorted-ys (dtype/->double-array (tensor/select sorted 1 :all))
                             [bsx bsy] (dedup-xy sorted-xs sorted-ys)]
                         (when (>= (alength bsx) 4)
                           (try
                             (let [bfn (loess bsx bsy {:bandwidth bandwidth :iters 4})]
                               ;; Realized: each resampled curve is
                               ;; read once for the lower edge of the
                               ;; band and once for the upper.
                               (dtype/clone (dtype/emap bfn :float64 grid-xs)))
                             (catch Exception _ nil)))))
        valid-boots (vec (remove nil? boot-grid-ys))
        n-valid (count valid-boots)]
    (if (zero? n-valid)
      ;; No valid bootstrap samples -- fall back to the point estimate curve
      ;; with zero-width ribbons so downstream code has shape stability.
      {:xs grid-xs :ys grid-ys
       :ymins (vec grid-ys) :ymaxs (vec grid-ys)}
      (let [alpha (- 1.0 (double level))
            lo-idx (max 0 (long (* (/ alpha 2.0) n-valid)))
            hi-idx (min (dec n-valid)
                        (long (* (- 1.0 (/ alpha 2.0)) n-valid)))
            ymins (mapv (fn [i]
                          (let [vals (sort (map #(% i) valid-boots))]
                            (nth vals lo-idx)))
                        (range n-grid))
            ymaxs (mapv (fn [i]
                          (let [vals (sort (map #(% i) valid-boots))]
                            (nth vals hi-idx)))
                        (range n-grid))]
        {:xs grid-xs :ys grid-ys :ymins ymins :ymaxs ymaxs}))))

(defmethod compute-stat :loess [{:keys [data x y group cfg] :as draft-layer}]
  (validate-numeric-columns draft-layer)
  (let [se (:confidence-band draft-layer)
        level (or (:level draft-layer) 0.95)
        clean (drawable-rows draft-layer data [x y])
        n (tc/row-count clean)
        ;; Adaptive bootstrap count: LOESS fits are O(n^1.7), so running
        ;; 200 bootstraps on 100k rows is prohibitive. Scale the sample
        ;; count down for large inputs while preserving good CI coverage
        ;; on small/medium datasets. Clamp to at least 20 so the
        ;; quantile estimates remain usable. Users can still override
        ;; via an explicit `:bootstrap-resamples N` on the draft-layer.
        n-boot (or (:bootstrap-resamples draft-layer)
                   (cond
                     (<= n 500)    200
                     (<= n 2000)   100
                     (<= n 10000)  50
                     :else         30))
        n-grid (or (:loess-n-grid (or cfg defaults/defaults)) 80)
        bandwidth (or (:loess-bandwidth (or cfg defaults/defaults)) 0.75)
        fit-loess (in-axis-units fit-loess (log-axis? draft-layer :x-scale) (log-axis? draft-layer :y-scale))
        fit-loess-with-se (in-axis-units fit-loess-with-se (log-axis? draft-layer :x-scale) (log-axis? draft-layer :y-scale))
        dropped (too-few-rows :loess clean group 4)]
    (cond->
     (if (or (< n 4)
             (near-constant? (clean x)))
      (cond-> {:points []
               :x-domain (if (pos? n) (numeric-extent (clean x)) [0 1])
               :y-domain (if (pos? n) (numeric-extent (clean y)) [0 1])}
        (zero? n) (assoc :no-rows true)
        se (assoc :ribbons []))
      (if se
        ;; With confidence band (bootstrap)
        (let [results (group-by-columns
                       clean (or group [])
                       (fn [ds gv]
                         (when (and (>= (tc/row-count ds) 4)
                                    (not (near-constant? (ds x))))
                           (cond-> (fit-loess-with-se (ds x) (ds y)
                                                      n-grid bandwidth level n-boot)
                             (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
              results (remove nil? results)
              curves (mapv (fn [{:keys [xs ys color]}]
                             (cond-> {:xs xs :ys ys}
                               (some? color) (assoc :color color)))
                           results)
              ribbons (mapv (fn [{:keys [xs ys ymins ymaxs color]}]
                              (cond-> {:xs xs :ys ys :ymins ymins :ymaxs ymaxs}
                                (some? color) (assoc :color color)))
                            results)
              ymin-bufs (seq (map :ymins results))
              ymax-bufs (seq (map :ymaxs results))
              y-ext (numeric-extent (clean y))
              y-lo (min (first y-ext) (if ymin-bufs (dfn/reduce-min (dtype/concat-buffers ymin-bufs)) (first y-ext)))
              y-hi (max (second y-ext) (if ymax-bufs (dfn/reduce-max (dtype/concat-buffers ymax-bufs)) (second y-ext)))]
          {:points curves
           :ribbons ribbons
           :x-domain (numeric-extent (clean x))
           :y-domain [y-lo y-hi]})
        ;; Without confidence band (original behavior)
        (let [curves (group-by-columns
                      clean (or group [])
                      (fn [ds gv]
                        (when (and (>= (tc/row-count ds) 4)
                                   (not (near-constant? (ds x))))
                          (cond-> (fit-loess (ds x) (ds y) n-grid bandwidth)
                            (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
              curves (remove nil? curves)
              ys-bufs (seq (map :ys curves))
              y-min (if ys-bufs (dfn/reduce-min (dtype/concat-buffers ys-bufs)) (dfn/reduce-min (clean y)))
              y-max (if ys-bufs (dfn/reduce-max (dtype/concat-buffers ys-bufs)) (dfn/reduce-max (clean y)))]
          {:points curves
           :x-domain (numeric-extent (clean x))
           :y-domain [y-min y-max]})))
      dropped (assoc :too-few-rows dropped))))

;; ---- KDE (kernel density estimation) ----

(defn- bw-nrd0
  "R's `bw.nrd0`, the bandwidth rule `stats::density` and so ggplot2 use:
   `0.9 * min(sd, IQR/1.34) * n^(-1/5)`, with R type-7 quantiles for the
   IQR.

   Fastmath offers `:nrd0` too, but its interquartile range comes from a
   different quantile estimator -- on iris virginica it reads 0.75 where
   R reads 0.675, which is enough to widen the bandwidth by 11% and
   visibly flatten that group's peak. The boxplot summary in this file
   already settled on type-7 for the same reason, so reuse it and the two
   agree."
  [col]
  (let [arr (double-array (sort col))
        n (alength arr)
        sd (double (stats/stddev arr))
        iqr (- (quantile-r7 arr 0.75) (quantile-r7 arr 0.25))
        lo (min sd (/ iqr 1.34))
        ;; R falls back through sd, then |x1|, then 1 when the spread
        ;; degenerates -- e.g. a column where over half the values tie.
        lo (cond (pos? lo) lo
                 (pos? sd) sd
                 (pos? (Math/abs (aget arr 0))) (Math/abs (aget arr 0))
                 :else 1.0)]
    (* 0.9 lo (Math/pow n -0.2))))

(defn- fit-kde
  "Compute KDE for a numeric column. Returns {:xs [...] :ys [...]}.

   A density estimate is defined everywhere, so drawing one means picking
   an interval to evaluate it on. By default that is the column's own
   extent, so the curve ends where the data ends. Two overrides, both
   mirroring what `trim` selects in ggplot2:

   - `:interval` evaluates over an explicit `[lo hi]` instead -- a
     density layer passes the whole layer's range so every group spans
     the same axis, which is `geom_density`'s default.
   - `:pad-bandwidths` extends the interval by that many bandwidths on
     each side, letting the tails fall away -- `geom_violin(trim =
     FALSE)` uses 3. Padding is expressed in bandwidths, not in a
     fraction of the data span, because it is the smoothing that decides
     how far a tail reaches.

   Without an explicit bandwidth the smoothing follows `nrd0`, the rule
   R's `density()` and so ggplot2 use. Fastmath's own default is `nrd`,
   which scales by 1.06 where `nrd0` scales by 0.9 and therefore smooths
   about 18% wider -- enough to visibly lower and broaden a peak against
   the same plot drawn in ggplot2."
  ([col n-grid bandwidth] (fit-kde col n-grid bandwidth nil))
  ([col n-grid bandwidth {:keys [interval pad-bandwidths]}]
   (let [xs (double-array col)
         h (or bandwidth (bw-nrd0 col))
         info (kernel/kernel-density :gaussian xs h true)
         kd (:kde info)
         pad (* (double (or pad-bandwidths 0)) (double (:h info)))
         [lo0 hi0] (or interval (numeric-extent col))
         lo (- (double lo0) pad)
         hi (+ (double hi0) pad)
         step (if (<= n-grid 1) 0.0 (/ (- hi lo) (double (dec n-grid))))
         grid-xs (dtype/clone (dfn/+ lo (dfn/* step (range n-grid))))
         ;; Realized once: `kd` sums a kernel over every row, and a lazy
         ;; reader runs that sum again on every read -- for the extent,
         ;; by the plan, and by the renderer.
         grid-ys (dtype/clone (dtype/emap kd :float64 grid-xs))]
     {:xs grid-xs :ys grid-ys})))

(defmethod compute-stat :density [draft-layer]
  (validate-numeric-columns draft-layer)
  (let [{:keys [data x group cfg]} draft-layer
        log-x? (log-axis? draft-layer :x-scale)
        ;; On a log axis the kernel is applied to the base-10 logarithm,
        ;; on a grid even in log units, so the curve is a density per
        ;; log unit; the grid is read back as data values at the end.
        clean (cond-> (drawable-rows draft-layer data [x])
                log-x? (in-log10 x))
        n (tc/row-count clean)
        ;; 512 grid points, matching ggplot2. 100 looked identical at a
        ;; default 600px plot but drew a visibly faceted peak once the
        ;; plot was enlarged, since the segments between grid points grow
        ;; with it.
        n-grid (or (:kde-n-grid (or cfg defaults/defaults)) 512)
        bandwidth (:kde-bandwidth (or cfg defaults/defaults))
        ;; Untrimmed by default, matching ggplot2's geom_density: every
        ;; group is estimated across the whole layer's values, so grouped
        ;; curves share one interval and each falls away to nothing
        ;; instead of being cut off at its own group's extremes. `:trim
        ;; true` estimates each group over its own values, which ends the
        ;; curves abruptly but shows where each group's data lies.
        trim? (get draft-layer :trim false)
        back (fn [r]
               (cond-> r
                 log-x? (-> (update :x-domain #(mapv from-log10 %))
                            (update :points (fn [cs] (mapv #(update % :xs from-log10) cs))))))]
    (back
     (if (or (< n 2)
             (near-constant? (clean x)))
       (cond-> {:points []
                :x-domain (if (pos? n) (numeric-extent (clean x)) [0 1])
                :y-domain [0 1]}
         (zero? n) (assoc :no-rows true))
       (let [layer-interval (numeric-extent (clean x))
             curves (group-by-columns
                     clean (or group [])
                     (fn [ds gv]
                       (when (>= (tc/row-count ds) 2)
                         (cond-> (fit-kde (ds x) n-grid bandwidth
                                          (when-not trim? {:interval layer-interval}))
                           (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
             curves (remove nil? curves)
             ys-bufs (seq (map :ys curves))
             y-max (if ys-bufs (dfn/reduce-max (dtype/concat-buffers ys-bufs)) 1)
             xs-bufs (seq (map :xs curves))
             ;; The curve is estimated over exactly the interval the axis
             ;; reports, so the reported domain is the curve's own extent.
             ;; Either way that comes to the observed range -- untrimmed
             ;; every group already spans it, trimmed the per-group extents
             ;; union to it -- which is why the curve ends where the data
             ;; ends instead of running off the panel.
             curve-domain (when xs-bufs
                            (let [all-xs (dtype/concat-buffers xs-bufs)]
                              [(dfn/reduce-min all-xs) (dfn/reduce-max all-xs)]))]
         {:points curves
          :x-domain (or curve-domain (numeric-extent (clean x)))
          :y-domain [0 y-max]})))))

;; ---- Boxplot ----

(defn- per-category-stat
  "Shared iteration for boxplot/violin: clean data, group by category and
   optional color, apply per-group-fn to each subset's numeric column.
   Works in both orientations -- categorical x + numerical y (vertical,
   the traditional shape) and numerical x + categorical y (horizontal).
   The returned :x-domain / :y-domain are swapped accordingly so the
   downstream panel layout picks the right scale type on each axis.
   per-group-fn: (fn [num-col category color-or-nil]) -> map
   min-n: minimum row count to include a group.
   back-keys: the keys of per-group-fn's map holding values on the
   numeric axis. On a log axis per-group-fn receives the base-10
   logarithms, and these keys are read back as data values."
  [draft-layer min-n back-keys per-group-fn]
  (let [{:keys [data x y x-type y-type group]} draft-layer
        ;; Pick the categorical axis. When y is categorical (and x isn't),
        ;; the plot is horizontal; otherwise default to x as the cat axis.
        flipped? (and (= y-type :categorical) (not= x-type :categorical))
        cat-col (if flipped? y x)
        num-col (if flipped? x y)
        clean (-> (drop-missing-reported data [x y])
                  (format-category-column cat-col))
        all-nums (clean num-col)
        log-num? (log-axis? draft-layer (if flipped? :x-scale :y-scale))
        clean (cond-> clean log-num? (in-log10 num-col))
        per-group-fn (if log-num?
                       (fn [col cat cc]
                         (reduce (fn [m k] (cond-> m (some? (m k)) (update k from-log10)))
                                 (per-group-fn col cat cc)
                                 back-keys))
                       per-group-fn)
        categories (distinct (clean cat-col))]
    (if (empty? categories)
      {:items [] :categories [] :color-categories nil
       :x-domain (if flipped? [0 1] [])
       :y-domain (if flipped? [] [0 1])
       :no-rows true}
      (let [group-cols (or group [])
            color-col (first group-cols)
            has-color? (and (seq group-cols) color-col)
            clean-c (if has-color? (drawable-rows draft-layer clean []) clean)
            color-cats (when has-color? (defaults/sort-categories (distinct (clean-c color-col))))
            ;; Single tc/group-by replaces O(cats x colors) select-rows calls
            group-keys (if has-color? [cat-col color-col] [cat-col])
            grouped (tc/group-by clean-c group-keys {:result-type :as-map})
            ;; When cat-col == color-col, each category IS its own color group
            ;; (no cross-product -- a "setosa" category can only have "setosa" color)
            cat-is-color? (and has-color? (= cat-col color-col))
            items (vec
                   (cond
                     cat-is-color?
                     (for [cat categories
                           :let [gk {cat-col cat}
                                 ds (get grouped gk)]
                           :when (and ds (>= (tc/row-count ds) min-n))]
                       (per-group-fn (ds num-col) cat cat))

                     has-color?
                     (for [cat categories
                           cc color-cats
                           :let [gk (zipmap group-keys [cat cc])
                                 ds (get grouped gk)]
                           :when (and ds (>= (tc/row-count ds) min-n))]
                       (per-group-fn (ds num-col) cat cc))

                     :else
                     (for [cat categories
                           :let [gk {cat-col cat}
                                 ds (get grouped gk)]
                           :when (and ds (>= (tc/row-count ds) min-n))]
                       (per-group-fn (ds num-col) cat nil))))
            num-min (dfn/reduce-min all-nums)
            num-max (dfn/reduce-max all-nums)]
        {:items items
         :categories categories
         :color-categories color-cats
         :x-domain (if flipped? [num-min num-max] categories)
         :y-domain (if flipped? categories [num-min num-max])}))))

(defn- five-number-summary
  "Compute boxplot five-number summary for a numeric column.
   Uses R type 7 quantiles (ggplot2/R default) for Q1, median, Q3.
   Returns {:median :q1 :q3 :whisker-lo :whisker-hi :outliers}."
  [col]
  (let [sorted (double-array (sort col))
        q1 (quantile-r7 sorted 0.25)
        median (quantile-r7 sorted 0.5)
        q3 (quantile-r7 sorted 0.75)
        iqr (- (double q3) (double q1))
        fence-lo (- (double q1) (* 1.5 iqr))
        fence-hi (+ (double q3) (* 1.5 iqr))
        ;; Whiskers: closest data values within fences
        ;; Outliers: data values outside fences
        whisker-lo (atom (double q1))
        whisker-hi (atom (double q3))
        outliers (java.util.ArrayList.)]
    (dotimes [i (count col)]
      (let [v (double (col i))]
        (cond
          (< v fence-lo) (.add outliers v)
          (> v fence-hi) (.add outliers v)
          :else (do (when (< v @whisker-lo) (reset! whisker-lo v))
                    (when (> v @whisker-hi) (reset! whisker-hi v))))))
    {:median median :q1 q1 :q3 q3
     :whisker-lo @whisker-lo :whisker-hi @whisker-hi
     :outliers (vec outliers)}))

(defmethod compute-stat :boxplot [draft-layer]
  ;; The value axis is validated -- y in vertical orientation, x in
  ;; horizontal (`numeric-axes`). Two categorical columns failed with a
  ;; cast exception.
  (validate-numeric-columns draft-layer)
  (let [result (per-category-stat draft-layer 1
                                  [:median :q1 :q3 :whisker-lo :whisker-hi :outliers]
                                  (fn [y-col cat cc]
                                    (cond-> (merge (five-number-summary y-col)
                                                   {:category cat})
                                      cc (assoc :color cc))))]
    (cond-> {:boxes (:items result)
             :categories (:categories result)
             :color-categories (:color-categories result)
             :x-domain (:x-domain result)
             :y-domain (:y-domain result)}
      (:no-rows result) (assoc :no-rows true))))

;; ---- Violin ----

(defmethod compute-stat :violin [draft-layer]
  ;; Validate the value axis -- y in vertical orientation, x in
  ;; horizontal (`numeric-axes`).
  (validate-numeric-columns draft-layer)
  (let [{:keys [cfg]} draft-layer
        ;; 80 rather than the density's 512: a violin compresses the
        ;; density onto a narrow band, so the same grid buys far less
        ;; smoothness. Measured at 512 the outline is indistinguishable
        ;; even enlarged, while the SVG grows fivefold.
        n-grid (or (:kde-n-grid (or cfg defaults/defaults)) 80)
        bandwidth (:kde-bandwidth (or cfg defaults/defaults))
        ;; Trimmed by default, matching ggplot2's geom_violin: each body
        ;; ends at its category's values rather than tapering into a long
        ;; needle past them. `:trim false` lets the tails fall away by
        ;; three bandwidths on each side, which is what geom_violin does
        ;; when untrimmed -- note this differs from an untrimmed density,
        ;; where ggplot2 widens to the whole scale instead.
        trim? (get draft-layer :trim true)
        result (per-category-stat draft-layer 2
                                  [:ys]
                                  (fn [y-col cat cc]
                                    (let [kde (fit-kde y-col n-grid bandwidth
                                                       (when-not trim? {:pad-bandwidths 3}))]
                                      (cond-> {:category cat
                                               :ys (:xs kde) :densities (:ys kde)}
                                        cc (assoc :color cc)))))
        ;; Cover the estimated curves on the numeric axis. Trimmed, each
        ;; category's curve spans that category's own values, so this comes
        ;; to the overall data range; untrimmed it widens by the padded
        ;; tails. Which axis is numeric depends on orientation: y for
        ;; vertical, x for horizontal.
        flipped? (and (= (:y-type draft-layer) :categorical)
                      (not= (:x-type draft-layer) :categorical))
        kde-nums-bufs (seq (map :ys (:items result)))
        kde-num-domain (when kde-nums-bufs
                         (let [all (dtype/concat-buffers kde-nums-bufs)]
                           [(dfn/reduce-min all) (dfn/reduce-max all)]))
        x-domain (if (and flipped? kde-num-domain)
                   kde-num-domain
                   (:x-domain result))
        y-domain (if (and (not flipped?) kde-num-domain)
                   kde-num-domain
                   (:y-domain result))]
    (cond-> {:violins (:items result)
             :categories (:categories result)
             :color-categories (:color-categories result)
             :x-domain x-domain
             :y-domain y-domain}
      (:no-rows result) (assoc :no-rows true))))

;; ---- 2D Binning (for heatmap/tile) ----

;; ---- Summary (mean +/- SE per category) ----

(defmethod compute-stat :summary [{:keys [data x y x-type group] :as draft-layer}]
  (validate-numeric-columns draft-layer)
  (let [log-y? (log-axis? draft-layer :y-scale)
        ;; On a log axis the mean and its standard error are taken of the
        ;; base-10 logarithms, and read back as data values below.
        clean (cond-> (drawable-rows draft-layer data [x y])
                (= x-type :categorical) (format-category-column x)
                log-y? (in-log10 y))
        categories (distinct (clean x))]
    (if (empty? categories)
      {:points [] :x-domain [] :y-domain [0 1] :no-rows true}
      (let [group-cols (or group [])
            ;; Use tc/group-by for O(n) grouping instead of per-category select-rows
            all-groups (group-by-columns
                        clean group-cols
                        (fn [ds gv]
                          (let [cat-grouped (tc/group-by ds [x] {:result-type :as-map})
                                per-cat (for [cat categories
                                              :let [cat-ds (get cat-grouped {x cat})]
                                              :when (and cat-ds (pos? (tc/row-count cat-ds)))
                                              :let [ys-col (cat-ds y)
                                                    n (tc/row-count cat-ds)
                                                    mean-val (stats/mean ys-col)
                                                    se (if (>= n 2)
                                                         (/ (stats/stddev ys-col) (Math/sqrt (double n)))
                                                         0.0)]]
                                          {:cat cat :mean mean-val :se se})]
                            (cond-> {:xs (mapv :cat per-cat)
                                     :ys (mapv :mean per-cat)
                                     :ymins (mapv #(- (:mean %) (:se %)) per-cat)
                                     :ymaxs (mapv #(+ (:mean %) (:se %)) per-cat)}
                              log-y? (-> (update :ys from-log10)
                                         (update :ymins from-log10)
                                         (update :ymaxs from-log10))
                              (some? (group-color draft-layer gv)) (assoc :color (group-color draft-layer gv))))))
            all-ys (mapcat (fn [g] (concat (:ymins g) (:ymaxs g))) all-groups)
            y-min (if (seq all-ys) (reduce min all-ys) 0)
            y-max (if (seq all-ys) (reduce max all-ys) 1)]
        {:points all-groups
         :x-domain categories
         :y-domain [y-min y-max]}))))

(defmethod compute-stat :bin2d [{:keys [data x y cfg] :as draft-layer}]
  (validate-numeric-columns draft-layer)
  (let [cfg (or cfg defaults/defaults)
        log-x? (log-axis? draft-layer :x-scale)
        log-y? (log-axis? draft-layer :y-scale)
        ;; On a log axis the bins are equal in log units, and their
        ;; edges are read back as data values below.
        clean (cond-> (drop-missing-reported data [x y])
                log-x? (in-log10 x)
                log-y? (in-log10 y))
        n (tc/row-count clean)]
    (if (zero? n)
      {:tiles [] :x-domain [0 1] :y-domain [0 1] :fill-range [0 1] :no-rows true}
      (let [xs-col (clean x)
            ys-col (clean y)
            [x-min x-max] (numeric-extent xs-col)
            [y-min y-max] (numeric-extent ys-col)
            n-bins (or (:tile-bins cfg) 15)
            x-step (/ (- (double x-max) (double x-min)) n-bins)
            y-step (/ (- (double y-max) (double y-min)) n-bins)
            ;; Count points in each bin
            counts (reduce (fn [acc i]
                             (let [xv (double (xs-col i))
                                   yv (double (ys-col i))
                                   xi (min (int (/ (- xv x-min) (max 1e-10 x-step)))
                                           (dec n-bins))
                                   yi (min (int (/ (- yv y-min) (max 1e-10 y-step)))
                                           (dec n-bins))
                                   k [xi yi]]
                               (assoc acc k (inc (get acc k 0)))))
                           {}
                           (range n))
            max-count (reduce max 1 (vals counts))
            ;; Build tile dataset -- each tile is an observation with bounds and fill.
            ;; Iterate in row-major order (yi, xi) so the output is deterministic
            ;; regardless of the hash map's internal key ordering.
            tile-data (reduce (fn [acc [xi yi]]
                                (let [cnt (get counts [xi yi])]
                                  (if cnt
                                    (-> acc
                                        (update :x-lo conj (+ x-min (* xi x-step)))
                                        (update :x-hi conj (+ x-min (* (inc xi) x-step)))
                                        (update :y-lo conj (+ y-min (* yi y-step)))
                                        (update :y-hi conj (+ y-min (* (inc yi) y-step)))
                                        (update :fill conj cnt))
                                    acc)))
                              {:x-lo [] :x-hi [] :y-lo [] :y-hi [] :fill []}
                              (for [yi (range n-bins) xi (range n-bins)] [xi yi]))
            tiles (tc/dataset tile-data)]
        {:tiles (tiles-from-log10 tiles log-x? log-y?)
         :x-domain (cond->> [x-min x-max] log-x? (mapv from-log10))
         :y-domain (cond->> [y-min y-max] log-y? (mapv from-log10))
         :fill-range [0 max-count]}))))

(defmethod compute-stat :density-2d [{:keys [data x y cfg] :as draft-layer}]
  (validate-numeric-columns draft-layer)
  (let [cfg (or cfg defaults/defaults)
        log-x? (log-axis? draft-layer :x-scale)
        log-y? (log-axis? draft-layer :y-scale)
        ;; On a log axis the kernel is applied to the base-10 logarithm.
        ;; The tiles and the domains are read back as data values below;
        ;; the grid stays in log units, marked for the contour lines.
        clean (cond-> (drop-missing-reported data [x y])
                log-x? (in-log10 x)
                log-y? (in-log10 y))
        n (tc/row-count clean)]
    (if (< n 2)
      ;; Empty-data branch: return :grid nil explicitly so downstream
      ;; contour extraction (which reads :grid) has shape stability.
      {:tiles [] :x-domain [0 1] :y-domain [0 1] :fill-range [0 1] :grid nil}
      (let [xs-col (clean x)
            ys-col (clean y)
            xs (double-array xs-col)
            ys (double-array ys-col)
            [x-min x-max] (numeric-extent xs-col)
            [y-min y-max] (numeric-extent ys-col)
            x-range (- (double x-max) (double x-min))
            y-range (- (double y-max) (double y-min))
            ;; Extend domain by 30% for smooth falloff at edges
            x-lo (- (double x-min) (* 0.3 x-range))
            x-hi (+ (double x-max) (* 0.3 x-range))
            y-lo (- (double y-min) (* 0.3 y-range))
            y-hi (+ (double y-max) (* 0.3 y-range))
            ;; Grid resolution
            n-grid (or (:density-2d-grid cfg) 25)
            x-step (max 1e-10 (/ (- x-hi x-lo) n-grid))
            y-step (max 1e-10 (/ (- y-hi y-lo) n-grid))
            ;; Bandwidth: Silverman's rule for 2D product-kernel KDE.
            ;; h_j = sigma_j * n^(-1/6), matching the d=2 case of the general
            ;; formula h = (4/(d+2))^(1/(d+4)) * sigma * n^(-1/(d+4)).
            ;; ggplot2 uses MASS::bandwidth.nrd which is slightly different
            ;; (Sheather-Jones plug-in), but Silverman-2D is a good default.
            bw-cfg (:kde2d-bandwidth cfg)
            x-std (stats/stddev xs)
            y-std (stats/stddev ys)
            n-pow (Math/pow (double n) (/ -1.0 6.0))
            bw-x (max 1e-10 (if bw-cfg (first bw-cfg) (* x-std n-pow)))
            bw-y (max 1e-10 (if bw-cfg (second bw-cfg) (* y-std n-pow)))
            inv-bwx2 (/ 1.0 (* 2.0 bw-x bw-x))
            inv-bwy2 (/ 1.0 (* 2.0 bw-y bw-y))
            ;; Compute density at each grid cell center
            densities (double-array (* n-grid n-grid))
            _ (dotimes [gi n-grid]
                (dotimes [gj n-grid]
                  (let [gx (+ x-lo (* (+ gi 0.5) x-step))
                        gy (+ y-lo (* (+ gj 0.5) y-step))
                        d (loop [k 0 acc 0.0]
                            (if (< k n)
                              (let [dx (- gx (aget xs k))
                                    dy (- gy (aget ys k))
                                    w (Math/exp (- (+ (* dx dx inv-bwx2)
                                                      (* dy dy inv-bwy2))))]
                                (recur (inc k) (+ acc w)))
                              acc))]
                    (aset densities (+ (* gi n-grid) gj) d))))
            max-d (dfn/reduce-max densities)
            ;; Build tile dataset with density as fill value
            tile-data (reduce (fn [acc [gi gj]]
                                (let [d (aget densities (+ (* gi n-grid) gj))]
                                  (if (> d (* 0.01 max-d))
                                    (-> acc
                                        (update :x-lo conj (+ x-lo (* gi x-step)))
                                        (update :x-hi conj (+ x-lo (* (inc gi) x-step)))
                                        (update :y-lo conj (+ y-lo (* gj y-step)))
                                        (update :y-hi conj (+ y-lo (* (inc gj) y-step)))
                                        (update :fill conj d))
                                    acc)))
                              {:x-lo [] :x-hi [] :y-lo [] :y-hi [] :fill []}
                              (for [gi (range n-grid) gj (range n-grid)] [gi gj]))
            tiles (tc/dataset tile-data)]
        {:tiles (tiles-from-log10 tiles log-x? log-y?)
         :x-domain (cond->> [x-lo x-hi] log-x? (mapv from-log10))
         :y-domain (cond->> [y-lo y-hi] log-y? (mapv from-log10))
         :fill-range [0 max-d]
         ;; Raw grid data for contour extraction
         :grid {:densities densities
                :n-grid n-grid
                :x-lo x-lo :x-hi x-hi
                :y-lo y-lo :y-hi y-hi
                :x-step x-step :y-step y-step
                :max-d max-d
                :log-x? log-x? :log-y? log-y?}}))))
