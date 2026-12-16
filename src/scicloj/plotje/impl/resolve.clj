(ns scicloj.plotje.impl.resolve
  (:require [clojure.string :as str]
            [tablecloth.api :as tc]
            [tablecloth.api.utils :as tcu]
            [tablecloth.column.api :as tcc]
            [tech.v3.dataset.column :as ds-col]
            [tech.v3.datatype :as dtype]
            [tech.v3.datatype.datetime :as dt-dt]
            [java-time.api :as jt]
            [scicloj.plotje.impl.aesthetics :as aes]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.temporal :as temporal]))

;; ---- Helpers ----

(defn column-ref?
  "True if v is a column reference (keyword or string).
   Both keyword and string column names are valid references."
  [v]
  (or (keyword? v) (string? v)))

(defn scaled-color-column?
  "True of a resolved draft layer whose `:color` names a column that
   passes through the color scale.

   A column drawn as it stands holds colors, not categories: it takes
   no palette entry and explains no scale, so it belongs in neither
   the category list nor the legend title. Left in, its values took
   palette slots away from a scaled layer beside it -- so a two-layer
   plot drew its categories in the wrong colors -- and earned legend
   rows pairing `#00FF00` with the palette blue that drew nothing.

   Two readers ask this, and they have to agree: `impl/plan.clj`
   collects the category list from the layers it answers for, and
   `impl/extract.clj` gives a group a palette colour only for those
   layers. Where they disagreed, a layer grouped by `:group` alone
   drew every group in the palette's first colour while contributing
   no category and no legend."
  [resolved-layer]
  (and (column-ref? (:color resolved-layer))
       (not (:color-drawn? resolved-layer))))

(def positional-aesthetics
  "The aesthetics whose literal value becomes a constant column before
   anything else reads the mapping. Derived from
   `defaults/aesthetic-registry`, which is where a new one is added.

   Narrower than the glossary's positional aesthetics: the band bounds
   place a mark too, but their marks read the value straight from the
   mapping, so turning it into a column would take it from the only
   code that wants it."
  defaults/literal-to-column-aesthetics)

(def temporal-value?
  "True of a value a temporal axis reads as a date.
   `impl.temporal/temporal-value?`, named here because this namespace is
   where most callers already look."
  temporal/temporal-value?)

(defn literal-position?
  "True of a value that places a mark on its own, as `{:x 6.5}` does,
   rather than naming a column to read one from. Numbers are the whole of
   it today; a temporal value is coerced by the scale like any other, so
   it counts too."
  [v]
  (or (number? v) (temporal-value? v)))

;; The fields declared on the records below are a minimal subset for
;; ergonomic construction; instances carry more keys, and the
;; canonical contract for each record is a Malli schema. See:
;;
;; - Plan           -> `LeafPlanSchema`      in `impl.plan-schema`
;; - CompositePlan  -> `CompositePlanSchema` in `impl.plan-schema`
;; - PlanLayer      -> `PlanLayer`           in `impl.plan-schema`
;; - LeafDraft      -> `LeafDraftSchema`     in `impl.draft-schema`
;; - CompositeDraft -> `CompositeDraftSchema` in `impl.draft-schema`

(defrecord Plan [panels width height])

(defrecord CompositePlan [width height sub-plots chrome])

(defrecord CompositeDraft [width height sub-drafts chrome-spec layout])

(defrecord LeafDraft [layers opts])

(defn leaf-plan?
  "True if x is a leaf plan (single-pose resolved geometry)."
  [x]
  (instance? Plan x))

(defn composite-plan?
  "True if x is a composite plan (a tree of sub-plots with chrome)."
  [x]
  (instance? CompositePlan x))

(defn plan?
  "True if x is a plan (leaf or composite)."
  [x]
  (or (leaf-plan? x) (composite-plan? x)))

(defn composite-draft?
  "True if x is a composite draft (a tree of sub-drafts with chrome-spec)."
  [x]
  (instance? CompositeDraft x))

(defn leaf-draft?
  "True if x is a leaf draft (a vector of draft layers + pose-level opts)."
  [x]
  (instance? LeafDraft x))

(defn draft?
  "True if x is a draft (leaf or composite)."
  [x]
  (or (leaf-draft? x) (composite-draft? x)))

(defrecord PlanLayer [mark style])

(defn plan-layer?
  "True if x is a plan-layer (resolved geometry for one mark)."
  [x]
  (instance? PlanLayer x))

(defrecord LayerType [mark stat])

(defn layer-type?
  "True if x is a layer-type (mark + stat + position bundle)."
  [x]
  (instance? LayerType x))

;; ---- Layer ----

(def written-position-marks
  "The marks whose data-space extent is written on the layer rather
   than read from its rows: the two rules and the two bands. A rule-h
   covers its `:y-intercept` and nothing else; a band-v covers
   `:x-min` to `:x-max`. Every other mark reads its extent from the
   columns its mapping names, which is what `stat/prepare-points`
   computes.

   Read by `stat/compute-stat :identity`, which sends these four to
   `written-extent` rather than `prepare-points`, and by the x-only
   guard below, which exempts them for the same reason: a mark that
   writes its extent never reads a row, so a missing y column is not
   the fabricated-zero hazard the guard is for. Everything after the
   stat -- the extract, the plan layer, the renderer -- treats these
   four as it treats any other mark."
  #{:rule-h :rule-v :band-h :band-v})

(defn written-values
  "The values a rule or a band writes on `axis` -- `:x` or `:y` -- or
   nil where the layer writes none there.

   Each of the four marks whose extent is written on the layer names
   its own keys: an intercept for a rule, two edges for a band. One
   table, because three readers ask this question: `stat/written-extent`
   asks it to widen the axis domain, `plan` asks it to widen a temporal
   axis's tick extent, and `pose/shared-axis-groups` asks it so a
   shared axis reaches a rule the way an unshared one does. An axis
   whose domain reached a written date while its ticks stopped at the
   data drew labels across the first sixth of itself and left the rest
   bare; a shared axis that never saw the written value put the rule
   thousands of drawing units off the panel.

   Lives here beside `written-position-marks` because the set and the
   table say the same thing about the same four marks, and a reader
   that has one needs the other."
  [{:keys [mark y-intercept x-intercept y-min y-max x-min x-max]} axis]
  (case [mark axis]
    [:rule-v :x] (when (number? x-intercept) [x-intercept])
    [:band-v :x] (when (and (number? x-min) (number? x-max)) [x-min x-max])
    [:rule-h :y] (when (number? y-intercept) [y-intercept])
    [:band-h :y] (when (and (number? y-min) (number? y-max)) [y-min y-max])
    nil))

;; ---- Cross ----

(defn cross
  "Cartesian product of two sequences."
  [xs ys]
  (for [x xs, y ys] [x y]))

;; ---- Faceting ----

(defn resolve-col-name
  "Look up a column name in a dataset. Returns the name unchanged
   whether or not the dataset contains it; the existence check is
   informational. Matching is strict: `:x` does not match a column
   literally named `\"x\"`. The reference and the dataset column name
   must be identical (same type, same characters)."
  [_ds ref]
  ref)

;; ---- Column Types ----

(defn mapping-source
  "What a mapping value names, with the full form unwrapped: the
   `:column`, the `:value` or the `:from`. A mapping that names only a
   scale names no source, and answers nil.

   Identity is decided on this rather than on the written value, so
   that `{:x {:from :a :scale ...}}` and a plain `{:x :a}` name the same
   column -- which they do, since `pj/scale` produces the first from the
   second.

   Lives here rather than in `impl.pose`, which reads it under the same
   name, so that `column-type` reads a mapping value as every other
   reader does."
  [v]
  (if (map? v)
    (cond
      (contains? v :column) (:column v)
      (contains? v :value)  (:value v)
      (contains? v :from)   (:from v)
      :else                 nil)
    v))

(defn series-columns
  "The columns a mapping value reads as a series, as a vector, or nil
   where it reads none: a vector of column references, or the same
   written out as `{:series [...]}`.

   Every element a column reference, which is what keeps a dash
   pattern, a colour range and a list of breaks from being read as
   columns to pivot. A vector whose elements are themselves sequential
   is not a series -- `pj/pose` reports it, naming `pj/arrange`.
   `impl.pose/series-mapping` reads a series through this, so the
   pivot and `column-type` agree about which values are series."
  [v]
  (cond
    (and (sequential? v)
         (not (map? v))
         (seq v)
         (every? column-ref? v))
    (vec v)

    (and (map? v) (contains? v :series))
    (vec (:series v))

    :else nil))

(def ^:private time-of-day-dtypes
  "The `:datetime` dtypes holding a time of day: a time with no date,
   which a temporal axis cannot place on a calendar."
  #{:local-time :packed-local-time})

(def ^:private length-of-time-dtypes
  "The `:datetime` dtypes holding a length of time rather than a
   moment, which a temporal axis cannot place on a calendar."
  #{:duration :packed-duration})

(defn- dtype-order-key
  "Sorts dtypes by name, with the width a name ends in read as a number,
   so `:int8` comes before `:int16`."
  [dt]
  (let [[_ letters digits] (re-matches #"(.*?)([0-9]*)" (name dt))]
    [letters (if (seq digits) (parse-long digits) 0)]))

(defn- tablecloth-dtypes
  "The dtypes Tablecloth's general type `general` holds, as
   `tablecloth.api.utils/type?` answers, those `keep?` accepts, in
   `dtype-order-key` order."
  [general keep?]
  (vec (sort-by dtype-order-key
                (filter #(and (tcu/type? general %) (keep? %)) (tcu/types)))))

(def dtype-column-types
  "How a column's type is read from the column's dtype -- the element
   type tech.ml.dataset gives a column when a dataset is made -- as a
   vector of rows in display order. A column's type is `:numerical`,
   `:temporal` or `:categorical`.

   Each row carries:

   - `:general-type` -- the Tablecloth general type its dtypes belong
     to (`tcc/typeof?`), or nil for dtypes that belong to none;
   - `:dtypes` -- a vector of dtypes, or `:other` in the last row,
     which answers every dtype no row above names;
   - `:column-type` -- the column type;
   - `:warns` -- whether reading the type of such a column prints a
     warning naming a conversion, or reports an error under `:strict`.

   Tablecloth's general types decide wherever they give a plotting
   answer. Plotje's own rules are the rows that split `:datetime` --
   a time of day and a length of time have no place on a calendar --
   and the rows of dtypes in no general type: `:decimal` is numerical,
   and `:object`, the dtype of values the dataset has no type for, such
   as `#inst` dates and ratios, is categorical with a warning.

   No value is read. A dtype is the same in every subset of a dataset,
   one of no rows included, so a column has one type wherever it is
   read. `column-type` answers from this table."
  (let [placed? #(not (or (time-of-day-dtypes %) (length-of-time-dtypes %)))]
    [{:general-type :numerical
      :dtypes (tablecloth-dtypes :numerical any?)
      :column-type :numerical
      :warns false}
     {:general-type :datetime
      :dtypes (tablecloth-dtypes :datetime placed?)
      :column-type :temporal
      :warns false}
     {:general-type :datetime
      :dtypes (tablecloth-dtypes :datetime time-of-day-dtypes)
      :column-type :categorical
      :warns true}
     {:general-type :datetime
      :dtypes (tablecloth-dtypes :datetime length-of-time-dtypes)
      :column-type :categorical
      :warns true}
     {:general-type :textual
      :dtypes (tablecloth-dtypes :textual any?)
      :column-type :categorical
      :warns false}
     {:general-type :logical
      :dtypes (tablecloth-dtypes :logical any?)
      :column-type :categorical
      :warns false}
     {:general-type nil
      :dtypes [:decimal]
      :column-type :numerical
      :warns false}
     {:general-type nil
      :dtypes [:object]
      :column-type :categorical
      :warns true}
     {:general-type nil
      :dtypes :other
      :column-type :categorical
      :warns false}]))

(def ^:private dtype-rows
  "Each dtype `dtype-column-types` names, and its row."
  (into {}
        (for [row dtype-column-types
              :when (vector? (:dtypes row))
              dt (:dtypes row)]
          [dt row])))

(defn- dtype-row
  "The row of `dtype-column-types` that reads dtype `dt`."
  [dt]
  (or (dtype-rows dt) (peek dtype-column-types)))

(defn no-values?
  "True where column `col` of `ds` holds no value: `ds` has no such
   column, the column has no rows, or every row is missing. Read from
   tech.ml.dataset's record of missing values, so a column of `nil` and
   one of `##NaN` both answer true. Such a column has the dtype
   `:boolean` whatever it was meant to hold, so a message about it says
   that it holds nothing (`column-phrase`) rather than naming a type."
  [ds col]
  (let [c (when (and ds (some? col)) (get ds col))]
    (or (nil? c)
        (= (count c) (dtype/ecount (ds-col/missing c))))))

(def ^:dynamic *type-warnings*
  "The column-type warnings already printed while one pose is drawn, as
   an atom holding `[writer message]` pairs, so a column whose type
   several readers ask is reported once. The writer is `*out*`: a
   measuring pass prints into a writer of its own, and the pass that
   prints still reports. Nil outside `with-type-warnings`, where each
   warning is printed."
  nil)

(defn with-type-warnings
  "Call `f` with each column-type warning printed once
   (`*type-warnings*`), unless a call around this one already collects
   them. `pj/plan`, `pj/draft` and the other functions that draw a pose
   call it."
  [f]
  (if *type-warnings*
    (f)
    (binding [*type-warnings* (atom #{})]
      (f))))

(defn conversion-hint
  "The sentence naming a Tablecloth conversion for column `col`, whose
   values are `c`, or nil where there is none to name. The first value
   chooses the wording, and the column's values cannot change its type.
   One mix is named by its classes: `LocalDate` beside `Instant`, each
   of which has a tech.ml.dataset column dtype of its own, draws dates
   once every value is an `Instant`."
  [col c]
  (let [v (first (remove nil? c))
        convert-each (fn [f] (str "(tc/map-columns ds " (pr-str col) " [" (pr-str col) "] " f ")"))
        convert-to (fn [dt] (str "(tc/convert-types ds {" (pr-str col) " " dt "})"))]
    (cond
      ;; Converted at the start of the day in UTC, as an axis reads a
      ;; LocalDate (`temporal->epoch-ms`), so the dates draw where they
      ;; would in a column of LocalDate values alone.
      (= #{java.time.LocalDate java.time.Instant}
         (into #{} (comp (remove nil?) (map class)) c))
      (str "To draw these as dates, convert each LocalDate to an Instant: "
           (convert-each (str "#(if (instance? java.time.LocalDate %)"
                              " (.toInstant (.atStartOfDay % java.time.ZoneOffset/UTC)) %)"))
           "; otherwise convert them to text: " (convert-to :string) ".")

      (instance? java.sql.Date v)
      (str "To draw these as dates, convert them to LocalDate: "
           (convert-each "#(.toLocalDate %)") ".")

      (or (instance? java.util.Date v) (instance? java.time.OffsetDateTime v))
      (str "To draw these as dates, convert them to Instant: "
           (convert-each "#(.toInstant %)") ".")

      (number? v)
      (str "Where every value is a number, convert them to draw a quantity: "
           (convert-to :float64) "; otherwise convert them to text: "
           (convert-to :string) ".")

      :else
      (str "To draw them as categories with no warning, convert them to text: "
           (convert-to :string) "."))))

(defn- unread-temporal-message
  "The warning for a column of `java.time` values, `v` among them, that
   a temporal axis cannot place on a calendar, or nil where `v` is not
   one.

   A `YearMonth` is the one a reader meets: grouping by month is what
   `->year-month` is for, and the column that comes back was drawn with
   one tick per value -- a hundred and eighty of them over fifteen
   years -- rather than on a calendar axis. `Year` and `MonthDay` are
   the same shape. A `LocalTime` has no date, and a `Duration` is a
   length rather than a moment.

   Reported rather than converted. Which instant such a value stands
   for, or which unit a length is counted in, is a decision, and one
   the writer can make in a line. The suggested line differs by kind,
   since `.atDay` exists on `YearMonth` and `Year` only.
   `dev-notes/backlog.md` holds the question of whether Plotje should
   make it."
  [aesthetic col v]
  (when-let [kind (temporal/unread-kind v)]
    (let [cls (.getSimpleName (class v))
          convert (fn [f] (str "(tc/map-columns ds " (pr-str col) " [" (pr-str col) "] " f ")"))
          [what hint]
          (case kind
            :time-of-day
            ["a time of day with no date"
             (str "To place these on a calendar, join each to a date: "
                  (convert "#(.atDate % (java.time.LocalDate/of 2000 1 1))") ".")]
            :duration
            ["a length of time rather than a moment"
             (str "To place these on a numerical axis, count each in one unit: "
                  (convert (if (instance? java.time.Duration v)
                             "#(.toMinutes %)"
                             "#(.toTotalMonths %)")) ".")]
            :period
            ["a stretch of time rather than a moment"
             (if (or (instance? java.time.YearMonth v) (instance? java.time.Year v))
               (str "To place these on a calendar, map each to the day it starts: "
                    (convert "#(.atDay % 1)") ".")
               "To place these on a calendar, map each to a date.")])]
      (str aesthetic " names the column " (pr-str col)
           ", which holds " cls ". That is " what ", so"
           " it has no place on a calendar axis and is drawn as one"
           " tick per value. A temporal axis reads a column of"
           " LocalDate, LocalDateTime, Instant or ZonedDateTime values. "
           hint))))

(defn- type-warning
  "The warning for reading the type of column `col` of `ds` on
   `aesthetic`, where its row of `dtype-column-types` warns, or nil."
  [aesthetic ds col row]
  (when (:warns row)
    (let [c (ds col)
          v (first (remove nil? c))]
      (or (unread-temporal-message aesthetic col v)
          (when (= [:object] (:dtypes row))
            (str aesthetic " names the column " (pr-str col)
                 ", whose tech.ml.dataset column dtype is :object -- the dtype"
                 " tech.ml.dataset gives a column whose values share no other"
                 " tech.ml.dataset column dtype."
                 (when (some? v) (str " The first value of " (pr-str col) " is a "
                                      (.getName (class v)) "."))
                 " Plotje reads a column's Plotje column type from its tech.ml.dataset"
                 " column dtype, not from its values, so it draws an :object"
                 " column as categories."
                 (when (some? v) (str " " (conversion-hint col c)))))))))

(defn- report-type-warning!
  "Print `msg` as a warning, once while a pose is drawn
   (`*type-warnings*`), or report it as an error under `:strict`."
  [msg data]
  (if (:strict (defaults/config))
    (throw (ex-info (str msg
                         "\n  (Set :strict false in plotje.edn or via"
                         " with-config to downgrade to a warning.)")
                    data))
    (if-let [printed *type-warnings*]
      (let [k [*out* msg]]
        (when-not (contains? @printed k)
          (swap! printed conj k)
          (println (str "Warning: " msg))))
      (println (str "Warning: " msg)))))

(defn- own-type
  "The column type of column `col` of `ds`, read through
   `dtype-column-types`, or nil where `ds` has no such column. The
   value column of a series has the type the series' columns share,
   which the pivot writes on it (`:plotje/series-type`), whatever dtype
   the pivot gave it.

   Where `aesthetic` is given and the column's row warns, the warning
   is reported (`report-type-warning!`)."
  ([ds col] (own-type ds col nil))
  ([ds col aesthetic]
   (when-let [c (and ds (some? col) (get ds col))]
     (or (:plotje/series-type (meta c))
         (let [row (dtype-row (dtype/elemwise-datatype c))]
           (when aesthetic
             (when-let [msg (type-warning aesthetic ds col row)]
               (report-type-warning! msg {:aesthetic aesthetic
                                          :column col
                                          :dtype (dtype/elemwise-datatype c)})))
           (:column-type row))))))

(defn- series-type
  "The column type the columns `cols` of a series on `aesthetic` share,
   or nil where `ds` lacks one of them. Throws where they read as
   different column types: the series draws its columns on one axis,
   as one layer per column draws them, and those layers could not share
   an axis either. A column whose row warns is reported, as reading any
   column's type on `aesthetic` reports it.

   Asked where a series is pivoted (`impl.pose/pivot-mapping`), not
   where it is written: a series faceted by its own key is a facet over
   its columns, which draws each on an axis of its own."
  [ds aesthetic cols]
  (let [names (set (tc/column-names ds))]
    (when (every? names cols)
      (let [types (mapv #(own-type ds % aesthetic) cols)]
        (if (apply = types)
          (first types)
          (let [empty (filterv #(no-values? ds %) cols)]
            (throw (ex-info (str "The series " (pr-str (vec cols)) " on " aesthetic
                                 " reads columns of different Plotje column types: "
                                 (str/join ", " (map (fn [c t] (str (pr-str c) " is " (name t)))
                                                     cols types))
                                 ". A series draws its columns on one axis, so they"
                                 " share one Plotje column type, as layers drawing each column"
                                 " on one axis would."
                                 (if (seq empty)
                                   (str " " (str/join ", " (map pr-str empty))
                                        (if (next empty) " hold" " holds")
                                        " no values, and tech.ml.dataset gives a column"
                                        " of missing values the tech.ml.dataset column dtype :boolean,"
                                        " which Plotje reads as categorical;"
                                        (if (next empty) " convert them" " convert it")
                                        " -- (tc/convert-types ds {"
                                        (str/join " " (map #(str (pr-str %) " :float64") empty))
                                        "}) for numbers.")
                                   (str " Convert them with tc/convert-types,"
                                        " or draw each on a panel of its own with pj/facet.")))
                            {:aesthetic aesthetic
                             :columns (vec cols)
                             :column-types (zipmap cols types)}))))))))

(def written-type-keys
  "The aesthetics a column type can be written beside, each with the
   key it is written under. A written type is the type of the
   aesthetic it is written beside, so an end column such as `:x-end`
   keeps its column's own type."
  {:x :x-type :y :y-type :color :color-type})

(defn column-type
  "The column type `aesthetic` reads under `mapping`, from `data`:
   `:numerical`, `:temporal` or `:categorical`, or nil where the
   aesthetic names no column of the data and no type is written beside
   it.

   The type written beside the aesthetic -- `:x-type`, `:y-type` or
   `:color-type` -- where there is one, and otherwise the type of the
   column it names, read from the column's dtype through
   `dtype-column-types`. A series is read as the column type its
   columns share, and its columns reading as different types is an
   error.

   Every reader of a column type calls this, so a written type is read
   alike by the choice of layer type, the axes, the colours and the
   checks. Where the column's row warns, the warning is printed here,
   and so only where a column's type is used; a tooltip column, whose
   type nothing reads, never warns."
  [data mapping aesthetic]
  (let [ds (if (or (nil? data) (tc/dataset? data)) data (tc/dataset data))
        v (get mapping aesthetic)
        written (some->> (written-type-keys aesthetic) (get mapping))]
    ;; With no data there is no column to read, and a written type is
    ;; still the type the aesthetic reads.
    (if-not ds
      written
      (if-let [cols (series-columns v)]
        (let [shared (series-type ds aesthetic cols)]
          (or written shared))
        (or written
            (when-not (and (map? v) (contains? v :value))
              (own-type ds (mapping-source v) aesthetic)))))))

(def type-override-values
  "What `:x-type`, `:y-type` and `:color-type` accept."
  #{:categorical :numerical :temporal})

(defn check-type-override!
  "Report a type override the column cannot carry out, naming the
   option and the column rather than dying in the scale several stages
   later.

   `:categorical` is the override that does something: every value can
   be the name of a group, so a column of numbers, dates or strings can
   all be read as categories, and reading numbers that way -- hours,
   years, identifiers -- is why the option exists.

   The other two only ever confirm what the column already holds. There
   is no number in \"setosa\" and no instant either, so `:numerical` on
   a column of strings has nothing to read, and neither has `:temporal`
   on a column of numbers. Both used to reach the cast, which reported
   a String or a LocalDate and named neither the column nor the option
   that sent it there."
  [option-key written ds col]
  (when (some? written)
    (when-not (type-override-values written)
      (throw (ex-info (str option-key " " (pr-str written) " is not a Plotje column type. "
                           "Accepted: " (vec (sort type-override-values)) ".")
                      {:option option-key :written written
                       :accepted (vec (sort type-override-values))})))
    (let [actual (when (and ds col) (own-type ds col))]
      (when (and actual
                 (not= :categorical written)
                 (not= written actual))
        (let [aesthetic (keyword (str/replace (name option-key) #"-type$" ""))
              c (ds col)
              v (first (remove nil? c))
              object? (= :object (dtype/elemwise-datatype c))]
          (throw (ex-info (str option-key " " written " names column " (pr-str col)
                               ", whose Plotje column type is " (name actual) "."
                               " Only :categorical can be asked of a column of"
                               " another Plotje column type, because every value"
                               " can name a group. Write :categorical, or map " aesthetic
                               " to a " (name written) " column."
                               (cond
                                 (and object? (some? v))
                                 (str " " (pr-str col) " has the tech.ml.dataset column"
                                      " dtype :object, which Plotje draws as categories. "
                                      (conversion-hint col c))

                                 ;; Categorical for holding nothing, not for
                                 ;; what it holds (`column-phrase`). A
                                 ;; column of missing values converts to
                                 ;; :float64 with tc/convert-types; to
                                 ;; :instant or :local-date it reports
                                 ;; "Cast fn must be provided", so the
                                 ;; :temporal case names no conversion.
                                 (no-values? ds col)
                                 (str " " (pr-str col) " has no values, and tech.ml.dataset"
                                      " gives a column of missing values the tech.ml.dataset"
                                      " column dtype :boolean, which Plotje reads as categorical"
                                      (if (= :numerical written)
                                        (str "; convert it -- (tc/convert-types ds {"
                                             (pr-str col) " :float64}).")
                                        "."))))
                          {:option option-key :written written
                           :aesthetic aesthetic
                           :column col :column-type actual}))))))
  nil)

(def temporal->local-date-time
  "A temporal value as the `LocalDateTime` the tick generators read.
   `impl.temporal/->local-date-time`."
  temporal/->local-date-time)

(defn temporal->epoch-ms
  "Convert a temporal value to epoch-milliseconds (double), through the
   one reading `temporal-readings` gives it. Returns ##NaN for nil, and
   coerces a number as it stands.

   Every type goes by way of `LocalDateTime` at UTC rather than by a
   shortcut of its own: two routes to one number are two things to keep
   in step, and this list has already grown past the four it started
   with."
  [v]
  (cond
    (nil? v) ##NaN
    (temporal-value? v) (double (jt/to-millis-from-epoch
                                 (jt/instant (temporal->local-date-time v)
                                             (jt/zone-offset 0))))
    :else (double v)))

(defn epoch-ms->local-date-time
  "The inverse of `temporal->epoch-ms`, read at UTC -- the offset that
   function converts with, so a value round-trips.

   Needed wherever an epoch-ms number has to be shown as a date again:
   an axis holds epoch-ms, and wadogo's `:datetime` scale formats
   `LocalDateTime` and refuses a `LocalDate`."
  [ms]
  (java.time.LocalDateTime/ofInstant
   (java.time.Instant/ofEpochMilli (long (double ms)))
   java.time.ZoneOffset/UTC))

(defn format-local-date-time
  "A `LocalDateTime` as a date string, dropping a midnight time of day so
   a value that began life as a `LocalDate` reads back as one."
  [^java.time.LocalDateTime ldt]
  (if (= 0 (.getHour ldt) (.getMinute ldt) (.getSecond ldt))
    (str (.toLocalDate ldt))
    (.toString ldt)))

(defn- temporalize-column
  "Replace a temporal column in a dataset with its epoch-ms numeric equivalent.
   Uses vectorized dt-dt/datetime->epoch for typed temporal columns;
   falls back to scalar map-columns for a temporal column whose
   tech.ml.dataset column dtype is not a datetime one: the :object
   value column of a series pivoted from temporal columns of different
   tech.ml.dataset column dtypes, such as LocalDate beside Instant.
   Casts to :float64 so NaN from nil temporal values is recognized as missing."
  [ds col]
  (if (dt-dt/datetime-datatype? (dtype/elemwise-datatype (ds col)))
    (tc/add-column ds col (dtype/elemwise-cast
                           (dt-dt/datetime->epoch :epoch-milliseconds (ds col))
                           :float64))
    (tc/map-columns ds col [col] temporal->epoch-ms)))

(defn- temporal-extent
  "Return [min max] of original temporal values in a column, as LocalDateTime.
   All temporal types are normalized to LocalDateTime for wadogo :datetime scale."
  [ds col]
  (let [vals (vec (remove nil? (ds col)))]
    (when (seq vals)
      (let [ldts (mapv temporal->local-date-time vals)]
        [(apply jt/min ldts) (apply jt/max ldts)]))))

;; ---- Resolve Draft Layer ----

(defn infer-column-types
  "Detect x and y column types (`:categorical`, `:numerical`, `:temporal`).
   Temporal columns are converted to epoch-ms numbers; their original
   extents (as `LocalDateTime`) are preserved for wadogo `:datetime` ticks.
   Returns a map with keys `:ds`, `:x-type`, `:y-type`, `:x-temporal?`,
   `:y-temporal?`, `:x-temporal-extent`, `:y-temporal-extent`,
   `:x-resolved`, `:y-resolved`."
  [ds v]
  (let [x-res (resolve-col-name ds (:x v))
        y-res (resolve-col-name ds (:y v))
        x-end-res (resolve-col-name ds (:x-end v))
        _ (check-type-override! :x-type (:x-type v) ds x-res)
        _ (check-type-override! :y-type (:y-type v) ds y-res)
        ;; Read by the one function, so a written type is read here as
        ;; the choice of layer type and the checks read it. A layer
        ;; naming no `:x` column is read as numerical, for want of
        ;; anything to read.
        x-type (or (column-type ds v :x) :numerical)
        ;; When x and y reference the same column, propagate x-type to y-type
        ;; rather than returning nil -- callers (e.g., `validate-numeric-column`)
        ;; rely on y-type being populated for validation.
        y-type (if (and (some? y-res) (= x-res y-res) (nil? (:y-type v)))
                 x-type
                 (column-type ds v :y))
        ;; An end column (`:x-end`, `:y-end`) shares an axis with the
        ;; column it ends, so it has the same column type. Caught here so
        ;; the writer does not see a downstream NaN or cast crash.
        y-end-res (resolve-col-name ds (:y-end v))
        check-end! (fn [end-k end-res axis-k axis-type]
                     (let [end-type (when end-res (column-type ds v end-k))]
                       (when (and end-type (not= end-type axis-type))
                         (throw (ex-info (str (if (= (get v end-k) end-k)
                                                ;; A written value is broadcast
                                                ;; into a column named after its key.
                                                (str "The value written for " end-k)
                                                (str end-k " column " (pr-str (get v end-k))))
                                              " has type " end-type
                                              " but " axis-k " " (pr-str (get v axis-k))
                                              " has type " axis-type
                                              ". They must share the same axis type "
                                              "(both numerical, both temporal or both"
                                              " categorical).")
                                         {axis-k (get v axis-k) end-k (get v end-k)
                                          :axis-type axis-type :end-type end-type})))))
        _ (check-end! :x-end x-end-res :x x-type)
        _ (check-end! :y-end y-end-res :y y-type)
        x-temporal? (= x-type :temporal)
        y-temporal? (= y-type :temporal)
        ;; If x is temporal, x-end (when present) is implicitly temporal too --
        ;; they must share an axis. Extend the temporal extent across both.
        x-temp-extent (when x-temporal?
                        (let [xe (temporal-extent ds x-res)
                              xee (when x-end-res (temporal-extent ds x-end-res))]
                          (if (and xe xee)
                            [(jt/min (first xe) (first xee))
                             (jt/max (second xe) (second xee))]
                            xe)))
        y-temp-extent (when y-temporal?
                        (let [ye (temporal-extent ds y-res)
                              yee (when y-end-res (temporal-extent ds y-end-res))]
                          (if (and ye yee)
                            [(jt/min (first ye) (first yee))
                             (jt/max (second ye) (second yee))]
                            ye)))
        ds (cond-> ds
             x-temporal? (temporalize-column x-res)
             (and x-temporal? x-end-res) (temporalize-column x-end-res)
             y-temporal? (temporalize-column y-res)
             (and y-temporal? y-end-res) (temporalize-column y-end-res))]
    {:ds ds
     :x-type (if x-temporal? :numerical x-type)
     :y-type (if y-temporal? :numerical y-type)
     :x-temporal? x-temporal?
     :y-temporal? y-temporal?
     :x-temporal-extent x-temp-extent
     :y-temporal-extent y-temp-extent
     :x-resolved x-res
     :y-resolved y-res}))

(defn resolve-aesthetics
  "Classify each aesthetic channel (:color, :size, :alpha, :text) as either
   a column reference or a fixed value it is drawn as.

   **The data decides**, uniformly: a value is a column reference when
   the layer's data carries a column of that exact name, and is drawn
   as it stands otherwise. That one rule replaces three that disagreed
   -- `:color` looked the value up, `:size` and `:alpha` called anything
   keyword-or-string a column without checking, and each was written
   out separately here. `impl.aesthetics/source` is where it now lives,
   and `impl.pose/validate-columns` reports a value that is neither a
   column nor something the aesthetic can draw, so nothing arrives here
   having failed both readings.

   `:text` keeps the older test on purpose. Its drawn reading exists
   only on a layer with no data -- `impl.pose/resolve-positional-values`
   holds it -- and this function is only ever called with a dataset, so
   asking the data here would turn a reported mistake into a layer that
   draws no labels.

   Returns a map with keys :color, :color-is-col?, :color-type, :fixed-color,
   :size, :size-is-col?, :fixed-size, :alpha, :alpha-is-col?, :fixed-alpha,
   :text-col, :tooltip-col, :fixed-tooltip."
  [ds v]
  (let [col-names (set (tc/column-names ds))
        ;; `:__source` and `:__scale` carry what an explicit mapping
        ;; said out loud; both are absent where one was written plainly,
        ;; which is what leaves the conventions in charge there.
        said-source (fn [k] (get-in v [:__source k]))
        said-scale  (fn [k] (get-in v [:__scale k]))
        column? (fn [k x] (and x (= :column (aes/source x col-names (said-source k)))))
        color-val (:color v)
        color-is-col? (column? :color color-val)
        ;; A color column drawn as it stands -- ggplot2's
        ;; `scale_colour_identity()`, spelled `{:scale false}`. Only
        ;; reachable by saying so: a column passes through its scale by
        ;; convention whatever it holds, so a column of hex codes is
        ;; three categories until the writer says otherwise.
        color-drawn? (and color-is-col?
                          (not (aes/scaled? :color {:source :column
                                                    :value color-val
                                                    :scale (said-scale :color)})))
        ;; Still classified, and still grouped by: a drawn color column
        ;; splits the layer into one group per distinct color exactly as
        ;; a category column does. All that changes is where each
        ;; group's color comes from.
        c-type (when color-is-col?
                 (check-type-override! :color-type (:color-type v) ds color-val)
                 (column-type ds v :color))
        ;; A colour reads a number as a place on a gradient and anything
        ;; else as a category; a date is neither yet, and failed on a
        ;; cast naming neither the aesthetic nor the column. Asked of
        ;; the colour's type, so `{:color-type :categorical}` on a date
        ;; column draws one colour per date, as the dates written as
        ;; text do.
        _ (when (and color-is-col? (not color-drawn?)
                     (= :temporal c-type))
            (throw (ex-info (str ":color names the date column " (pr-str color-val)
                                 ", and a colour does not read dates yet. For one colour"
                                 " per date, write :color-type :categorical; for a"
                                 " gradient, map a numeric column derived from it,"
                                 " such as the year.")
                            {:aesthetic :color :column color-val :column-type :temporal})))
        fixed-color (when (and color-val (not color-is-col?)) color-val)
        size-val (:size v)
        size-is-col? (column? :size size-val)
        fixed-size (when (and size-val (not size-is-col?)) size-val)
        ;; A column told not to scale holds radii already --
        ;; `scale_size_identity()`. Reachable only by saying so, as
        ;; every identity reading is.
        size-drawn? (and size-is-col?
                         (not (aes/scaled? :size {:source :column
                                                  :value size-val
                                                  :scale (said-scale :size)})))
        alpha-val (:alpha v)
        alpha-is-col? (column? :alpha alpha-val)
        fixed-alpha (when (and alpha-val (not alpha-is-col?)) alpha-val)
        alpha-drawn? (and alpha-is-col?
                          (not (aes/scaled? :alpha {:source :column
                                                    :value alpha-val
                                                    :scale (said-scale :alpha)})))
        text-val (:text v)
        text-col (when (and text-val (column-ref? text-val)) text-val)
        ;; What a mark says on hover, read exactly as `:text` is: a
        ;; column names one value per row, and anything else is one
        ;; value for every mark of the layer. A value is a string or a
        ;; hiccup vector; the renderer decides which attribute carries
        ;; it.
        tooltip-val (:tooltip v)
        ;; Through `column?`, as `:color` and `:size` are, rather than
        ;; through `column-ref?` as `:text` is: a tooltip is written as
        ;; a string more often than not, and a string is column-shaped.
        ;; The data decides, which is the rule everywhere else.
        tooltip-is-col? (column? :tooltip tooltip-val)
        tooltip-col (when tooltip-is-col? tooltip-val)
        fixed-tooltip (when (and (some? tooltip-val) (not tooltip-is-col?))
                        tooltip-val)]
    {:color (when color-is-col? color-val)
     :color-is-col? color-is-col?
     :color-drawn? color-drawn?
     :color-type c-type
     :fixed-color fixed-color
     :size (when size-is-col? size-val)
     :size-is-col? size-is-col?
     :size-drawn? size-drawn?
     :fixed-size fixed-size
     :alpha (when alpha-is-col? alpha-val)
     :alpha-is-col? alpha-is-col?
     :alpha-drawn? alpha-drawn?
     :fixed-alpha fixed-alpha
     :text-col text-col
     :tooltip-col tooltip-col
     :fixed-tooltip fixed-tooltip}))

(defn validate-continuous-aesthetics
  "Throw a clear error when `:size`, `:alpha` or `:fill` names a
   categorical column. Without it the column reaches the encoder and
   dies casting a string to a number, naming neither the aesthetic nor
   the column.

   Whether a value names a column is asked as `resolve-aesthetics` asks
   it, through `aes/source`, so a column whose name is a number is
   checked too, and a value written `{:value ...}` is not."
  [ds v]
  (let [col-names (set (tc/column-names ds))]
    (doseq [k defaults/continuous-column-aesthetics
            :let [col (get v k)]
            :when (and col (= :column (aes/source col col-names
                                                  (get-in v [:__source k]))))]
      (when (= :categorical (column-type ds v k))
        (throw (ex-info (if (no-values? ds col)
                          ;; A column of missing values has the dtype
                          ;; `:boolean`, so it reads as categories; what
                          ;; is wrong with it is that it holds nothing.
                          (str "Aesthetic " k " needs a numerical column, but "
                               (pr-str col) " has no values, and tech.ml.dataset"
                               " gives a column of missing values the tech.ml.dataset column dtype"
                               " :boolean, which Plotje reads as categorical."
                               " Convert it --"
                               " (tc/convert-types ds {" (pr-str col) " :float64})"
                               " -- or leave " k " out.")
                          (str "Aesthetic " k " needs a numerical column, but the"
                               " Plotje column type of " (pr-str col) " is categorical. " k
                               " draws a magnitude, so there is nothing for a"
                               " category to be. To tell categories apart, map"
                               " the column to :color (a palette) or to :group"
                               " (one drawn group each)."))
                        {:aesthetic k :column col :column-type :categorical}))))))

(defn infer-grouping
  "Build the grouping vector from explicit :group and categorical color column.
   Explicit groups are passed through; categorical color columns are appended.
   Returns a vector of column references (keywords or strings).

   A color column drawn as it stands -- `{:color {:column :c :scale
   false}}`, where the column already holds colors -- is not a grouping.
   Reading a column through its scale turns each distinct value into a
   category and splits the rows into a group per category: the stat is
   computed once per group, the legend says which group is which, and a
   bar divides its band between them. `:scale false` says the values are
   drawn rather than read, and the library already acts on that by
   drawing no legend for them, so no categories come out of the column
   and the rows are not split. `:size` and `:alpha` have never grouped in
   either spelling."
  [v color-type color-col color-drawn?]
  (let [explicit-group (let [g (:group v)]
                         (cond (nil? g) nil
                               (column-ref? g) [g]
                               (sequential? g) (vec g)
                               :else [g]))
        color-group (when (and (= color-type :categorical) (not color-drawn?))
                      [color-col])
        group (vec (distinct (concat (or explicit-group color-group [])
                                     (when (and color-group explicit-group) color-group))))]
    group))

(defn infer-layer-type
  "Choose mark and stat from column types when the user hasn't specified them.
   Rules:
     - x only, categorical       -> :rect    + :count    (bar chart)
     - x only, non-categorical   -> :bar     + :bin      (histogram)
     - temporal x + numerical y  -> :line    + :identity (time-series line)
     - categorical x + numerical y -> :boxplot + :boxplot (vertical)
     - numerical x + categorical y -> :boxplot + :boxplot (horizontal)
     - otherwise                 -> :point   + :identity (scatter)
   `x-type`/`y-type` come from `infer-column-types`, which reports
   temporal columns as `:numerical` (they're stored as epoch-ms);
   `x-temporal?`/`y-temporal?` flag the original temporal classification.
   When the user provides an explicit mark, stat defaults to :identity
   unless they also provided an explicit stat."
  [v x-type y-type x-temporal? y-temporal?]
  (let [diagonal? (= (:x v) (:y v))
        [default-mark default-stat]
        (cond
          ;; x only (or diagonal): count categories or bin numbers
          (or diagonal? (nil? (:y v)))
          (if (= x-type :categorical) [:rect :count] [:bar :bin])
          ;; temporal x + numerical y -> time-series line
          (and x-temporal? (= y-type :numerical) (not y-temporal?))
          [:line :identity]
          ;; categorical x + numerical y -> boxplot
          (and (= x-type :categorical) (= y-type :numerical))
          [:boxplot :boxplot]
          ;; numerical x + categorical y -> horizontal boxplot
          (and (= x-type :numerical) (= y-type :categorical))
          [:boxplot :boxplot]
          ;; everything else: scatter
          :else [:point :identity])
        mark (or (:mark v) default-mark)
        ;; When the user fixed a mark (e.g. via lay-bar -> :rect) but not a
        ;; stat, default the stat. A :rect mark is a bar: with no y column it
        ;; counts categories (:count), with a y column it uses the y as the
        ;; bar height (:identity). Any other fixed mark defaults to :identity.
        ;; An explicit :stat always overrides this -- the same infer-then-
        ;; override rule the rest of the pipeline follows.
        stat (or (:stat v)
                 (cond
                   (nil? (:mark v))                        default-stat
                   (and (= (:mark v) :rect) (nil? (:y v))) :count
                   ;; One column named on both axes -- the diagonal of
                   ;; a matrix -- is one column, and a bar of one column
                   ;; counts, as it does with no `:y` named. Read as two
                   ;; columns, the bar drew the column against itself.
                   ;; A numerical column is then reported by the count,
                   ;; as `(pj/lay-bar data :col)` is.
                   (and (= (:mark v) :rect) diagonal? (some? (:x v))) :count
                   :else                                   :identity))]
    {:mark mark :stat stat}))

(defn column-phrase
  "How to describe a column in an error message: what it holds, or that
   it holds nothing. Public so the counting bar's own check, which is
   raised in `impl.stat`, describes a column as the checks here do.

   An empty column and an all-missing one are both typed `:boolean` by
   tech.ml.dataset, which is categorical (`dtype-column-types`). Naming
   that type of either states something about the data that is not
   true, and sends the reader to check a column type that is not the
   problem, so the phrase says the column holds nothing (`no-values?`)."
  [ds col]
  (let [c (when (and ds (some? col)) (get ds col))]
    (cond
      (nil? c) "is not in the data"
      (zero? (count c)) "has no rows"
      (no-values? ds col) "has no values"
      :else (str "is " (name (own-type ds col))))))

(defn empty-facet-panel?
  "True of a draft layer drawn in a panel of a facet, or in a cell of a
   split written as row filters, that holds no rows of `ds`, the
   panel's data."
  [v ds]
  (boolean (and (or (contains? v :facet-col) (contains? v :facet-row)
                    (:__filtered v))
                (tc/dataset? ds)
                (zero? (tc/row-count ds)))))

(defn- missing-colors-as-category
  "The resolved draft layer `v` with each missing value of its
   categorical colour column replaced by `defaults/missing-category`, so
   those rows are drawn as one more category -- grey, labelled NA, last
   in the legend -- rather than removed, as ggplot2 draws them.

   A colour column also named on `:x` or `:y` is left as it is: there a
   missing value is a missing place on the axis, and the row is removed
   and reported, as on an axis alone. A column drawn as it stands holds
   colours rather than categories, and a numerical one is a quantity;
   neither is touched."
  [v]
  (let [ds (:data v)
        col (:color v)]
    (if (and (= :categorical (:color-type v))
             (not (:color-drawn? v))
             (some? col)
             (tc/dataset? ds)
             (contains? (set (tc/column-names ds)) col)
             (not= col (:x v))
             (not= col (:y v))
             (some nil? (ds col)))
      (assoc v :data (tc/add-or-replace-column
                      ds col (mapv #(if (nil? %) defaults/missing-category %) (ds col))))
      v)))

(defn resolve-draft-layer
  "Resolve a single draft layer: infer column types, aesthetics, grouping, and layer type.
   Delegates to `infer-column-types`, `resolve-aesthetics`, `infer-grouping`,
   and `infer-layer-type` -- each named for the inference step it performs.
   Also normalizes user-facing shorthand options:
     - `:bandwidth` -> `:cfg {:<stat>-bandwidth ...}` (routed per stat)
     - `:tile` with `:fill` -> stat `:identity`

   `computes` answers what a layer's stat computes for an axis: a stat
   computing `:y` needs no `:y` column. It is `stat/computes`, which the
   plan passes in; `impl.stat` requires this namespace, so called
   without it the var is looked up when first needed."
  ([v] (resolve-draft-layer v (requiring-resolve 'scicloj.plotje.impl.stat/computes)))
  ([v computes]
  (if-not (:data v)
    v
    (let [ds (let [d (:data v)] (if (tc/dataset? d) d (tc/dataset d)))
          {:keys [x-type y-type x-temporal? y-temporal?
                  x-temporal-extent y-temporal-extent
                  x-resolved y-resolved]
           resolved-ds :ds} (infer-column-types ds v)
          ;; Update v with resolved column names so downstream code
          ;; (stat.clj, extract.clj) can use (ds (:x v)) directly.
          v (cond-> v
              x-resolved (assoc :x x-resolved)
              y-resolved (assoc :y y-resolved))
          ;; Also resolve aesthetic column refs
          v (cond-> v
              (and (:size v) (column-ref? (:size v)))
              (assoc :size (resolve-col-name resolved-ds (:size v)))
              (and (:alpha v) (column-ref? (:alpha v)))
              (assoc :alpha (resolve-col-name resolved-ds (:alpha v)))
              (and (:text v) (column-ref? (:text v)))
              (assoc :text (resolve-col-name resolved-ds (:text v)))
              (and (:group v) (column-ref? (:group v)))
              (assoc :group (resolve-col-name resolved-ds (:group v)))
              ;; A `:shape` naming no column is one symbol for the whole
              ;; layer, so it moves to `:fixed-shape` and leaves `:shape`
              ;; empty -- `collect-shapes` reads categories out of a
              ;; column, and there is no column and no category here.
              ;; Same shape of move as `:size` 7 becoming `:fixed-size`.
              ;; `:__source` is passed for the same reason every other
              ;; reading consults it: `{:value :circle}` on data that
              ;; carries a column called `:circle` is the symbol.
              (and (:shape v)
                   (= :value (aes/source (:shape v)
                                         (set (tc/column-names resolved-ds))
                                         (get-in v [:__source :shape]))))
              (-> (assoc :fixed-shape (:shape v)) (dissoc :shape))
              (and (:x-end v) (column-ref? (:x-end v)))
              (assoc :x-end (resolve-col-name resolved-ds (:x-end v)))
              (and (:y-end v) (column-ref? (:y-end v)))
              (assoc :y-end (resolve-col-name resolved-ds (:y-end v))))
          _ (validate-continuous-aesthetics resolved-ds v)
          {:keys [color color-type color-drawn? fixed-color
                  size size-drawn? fixed-size
                  alpha alpha-drawn? fixed-alpha text-col
                  tooltip-col fixed-tooltip]} (resolve-aesthetics resolved-ds v)
          group (infer-grouping v color-type color color-drawn?)
          {:keys [mark stat]} (infer-layer-type v x-type y-type x-temporal? y-temporal?)
          ;; Validate that category-grouping marks have a categorical axis.
          ;; :boxplot and :violin accept a categorical axis on either x or y
          ;; (boxplot renders horizontally when y is categorical). The others
          ;; currently only support categorical x; they will crash the plan
          ;; otherwise, so the pre-check produces a friendlier error.
          both-axes-marks  {:boxplot :boxplot :violin :violin}
          x-only-cat-marks {:lollipop :identity :summary :summary
                            :ridgeline :violin :pointrange :summary}
          ;; A panel of a facet that holds no rows -- a combination of a
          ;; grid the data does not hold -- keeps its columns' Plotje
          ;; column types, but holds no row to compute from. Its stat
          ;; draws "no data", as every other
          ;; layer type draws in that panel. Data of no rows as a whole
          ;; is still reported: a filter upstream matched nothing.
          no-rows?         (empty-facet-panel? v resolved-ds)
          both-numerical?  (and (not no-rows?)
                                (= x-type :numerical) (= y-type :numerical))
          ;; Prefer the user-facing layer-function name (:layer-type) over the
          ;; internal :mark for error messages. The :layer-type key is stamped
          ;; onto the draft layer by resolve-layer-type-info in pose.clj;
          ;; fall back to :mark if it is missing (e.g. a raw layer-type map).
          user-fn-name (or (:layer-type v) mark)
          _ (when (and (contains? both-axes-marks mark)
                       (= stat (both-axes-marks mark))
                       both-numerical?)
              (throw (ex-info (str "pj/lay-" (name user-fn-name) " requires a categorical column on either :x or :y, "
                                   "but " (pr-str (:x v)) " " (column-phrase resolved-ds (:x v))
                                   " and " (pr-str (:y v)) " " (column-phrase resolved-ds (:y v)) ". "
                                   (if (or (no-values? resolved-ds (:x v))
                                           (no-values? resolved-ds (:y v)))
                                     (str "A layer that groups by category needs at least one row "
                                          "carrying a category.")
                                     (str "Override with {:x-type :categorical} or "
                                          "{:y-type :categorical} to treat a numeric column "
                                          "as categorical.")))
                              {:mark mark :x (:x v) :y (:y v)})))
          _ (when (and (contains? x-only-cat-marks mark)
                       (= stat (x-only-cat-marks mark))
                       (not no-rows?)
                       (= x-type :numerical))
              (throw (ex-info (str "pj/lay-" (name user-fn-name) " requires a categorical :x column, but "
                                   (pr-str (:x v)) " " (column-phrase resolved-ds (:x v)) ". "
                                   (if (no-values? resolved-ds (:x v))
                                     (str "A layer that groups by category needs at least one row "
                                          "carrying a category.")
                                     (str "Use a categorical column (e.g., species names) for the "
                                          "x-axis, or pass {:x-type :categorical} to treat a "
                                          "numeric column as categorical.")))
                              {:mark mark :x (:x v) :x-type x-type})))
          _ (when (and (contains? x-only-cat-marks mark)
                       (= stat (x-only-cat-marks mark))
                       (= y-type :categorical))
              (throw (ex-info (if (some? (:y-type v))
                                (str "pj/lay-" (name user-fn-name) " requires a numerical :y column, "
                                     "but :y-type was declared :categorical. Drop the :y-type "
                                     "override; to flip the chart so categories appear on the "
                                     "visual y-axis, add (pj/coord :flip).")
                                ;; Categorical by its column: text, or a
                                ;; column holding nothing, which has the
                                ;; dtype `:boolean` (`column-phrase`).
                                (str "pj/lay-" (name user-fn-name) " requires a numerical :y column, "
                                     "but " (pr-str (:y v)) " " (column-phrase resolved-ds (:y v)) ". "
                                     (if (no-values? resolved-ds (:y v))
                                       "A layer that summarizes needs at least one row carrying a number."
                                       (str "Name the categorical column on :x; to draw its categories"
                                            " on the visual y-axis, add (pj/coord :flip)."))))
                              {:mark mark :y (:y v) :y-type y-type})))
          ;; A bar reads its length from a numerical column and stands on
          ;; a category of the other. Two categorical columns leave it no
          ;; length: the plan was built, and the renderer then failed on
          ;; a nil coordinate.
          _ (when (and (= mark :rect) (= stat :identity)
                       (:x v) (:y v)
                       (= x-type :categorical) (= y-type :categorical))
              (throw (ex-info (str "pj/lay-" (name user-fn-name) " reads the length of a bar from a"
                                   " numerical column, but " (pr-str (:x v)) " and " (pr-str (:y v))
                                   " are both categorical. To count the rows of each category,"
                                   " name one column: (pj/lay-bar data " (pr-str (:x v)) "), with"
                                   " {:color " (pr-str (:y v)) "} to split each bar by the other."
                                   " To mark which pairs of categories occur, use pj/lay-point"
                                   " or pj/lay-tile.")
                              {:mark mark :x (:x v) :y (:y v)
                               :x-type x-type :y-type y-type})))
          ;; Reject x-only draft-layers (no :y) for layer types that require y.
          ;; Otherwise prepare-points silently fabricates y=0 for every
          ;; point and renders a flat line at the bottom of a [0, 1] domain.
          ;; That is a hazard for a mark that reads its extent from rows;
          ;; a mark that writes its extent never calls prepare-points.
          ;; Four sources of x-only permission:
          ;;   1. :x-only true from the layer-type registry (e.g., :histogram, :rug)
          ;;   2. the stat computes y itself (`stat/computes`) -- a
          ;;      count or a density, from x alone (covers the :rect
          ;;      mark + bar stat too)
          ;;   3. mark is :rug, which is structurally x-only even when
          ;;      constructed without the layer-type registry
          ;;   4. the mark is one of `written-position-marks` -- a rule or a
          ;;      band, whose value is written on the layer. Adding one to a
          ;;      histogram, density, count-bar or rug pose is the ordinary
          ;;      reason to draw a threshold, and requiring a y column there
          ;;      asks for a column the pose does not have.
          _ (when (and (nil? y-resolved)
                       (not (:x-only v))
                       (not (:y (when computes (computes (assoc v :stat stat)))))
                       (not= :rug mark)
                       (not (written-position-marks mark)))
              (throw (ex-info (str ":" (name mark) " requires both :x and :y columns. "
                                   "Either pass a y column (e.g., (pj/lay-" (name mark)
                                   " data :x :y)) or use an x-only mark like histogram, "
                                   "density, bar, or rug.")
                              {:mark mark :x (:x v)})))
          resolved (cond-> (assoc v :data resolved-ds :x-type x-type :y-type y-type
                                  :color-type color-type :group group :mark mark :stat stat
                                  :color color :fixed-color fixed-color
                                  :color-drawn? color-drawn?
                                  :size size :fixed-size fixed-size
                                  :size-drawn? size-drawn?
                                  :alpha alpha :fixed-alpha fixed-alpha
                                  :alpha-drawn? alpha-drawn?
                                  :text-col text-col
                                  :tooltip-col tooltip-col
                                  :fixed-tooltip fixed-tooltip)
                     x-temporal? (assoc :x-temporal? true)
                     y-temporal? (assoc :y-temporal? true)
                     x-temporal-extent (assoc :x-temporal-extent x-temporal-extent)
                     y-temporal-extent (assoc :y-temporal-extent y-temporal-extent))
          resolved (missing-colors-as-category resolved)
          ;; Normalize :bandwidth shorthand to the stat-specific cfg key.
          ;; :loess -> :loess-bandwidth; :density-2d -> :kde2d-bandwidth;
          ;; :density and :violin read :kde-bandwidth.
          bw (:bandwidth resolved)
          resolved (if bw
                     (let [cfg-key (case (:stat resolved)
                                     :loess :loess-bandwidth
                                     :density-2d :kde2d-bandwidth
                                     :kde-bandwidth)]
                       (-> resolved (dissoc :bandwidth)
                           (assoc-in [:cfg cfg-key] bw)))
                     resolved)
          ;; Tile + default bin2d stat with a user-supplied :fill (or
          ;; :color as a synonym) -> override stat to :identity so the
          ;; pre-computed fill values drive the tile colors directly.
          ;; Only applies to lay-tile (which defaults to :bin2d) -- NOT
          ;; to lay-density-2d (:density-2d) or lay-contour, which intentionally
          ;; compute their own fill values from x/y.
          ;; Accepting :color keeps lay-tile friendly for users who
          ;; reach for :color by habit from the other marks. :fill wins
          ;; when both are set.
          ;;
          ;; A categorical :color also draws one cell per row, coloured
          ;; from the palette of the cell's group, as every mark reads a
          ;; categorical colour. Only a numeric one is a magnitude, so
          ;; only a numeric one becomes :fill: promoting a column of
          ;; categories died in extract, taking the minimum of strings.
          tile-override? (and (= (:mark resolved) :tile)
                              (= (:stat resolved) :bin2d)
                              (or (:fill resolved) (:color resolved)))
          ;; `:color` beside `:fill` on a tile is not drawn: the cells
          ;; are painted from `:fill`. Kept, it grouped the cells and
          ;; built a legend of palette colours no cell used, in place of
          ;; the gradient legend of the fill. Cell borders drawn from
          ;; `:color` are planned (the backlog's `:fill` as an interior
          ;; override).
          both? (and tile-override? (:fill resolved)
                     (or (:color resolved) (:fixed-color resolved)))
          ;; The warning is printed once per plot by
          ;; `plan/warn-undrawn-tile-color`, which reads this marker: a
          ;; layer is resolved once per panel.
          ;; A written colour and no `:fill`: the tile bins as it would
          ;; with neither, and the colour is not drawn. Marked for the
          ;; same once-per-plot warning.
          resolved (if (and (= (:mark resolved) :tile)
                            (= (:stat resolved) :bin2d)
                            (not (:fill resolved)) (not (:color resolved))
                            (:fixed-color resolved))
                     (assoc resolved :undrawn-tile-color [nil (:fixed-color resolved)])
                     resolved)
          ;; A 2D density and its contours are computed from all rows
          ;; together, so a `:color` changes nothing drawn; kept, it
          ;; replaced the density legend with one describing nothing on
          ;; the panel. Per-group densities are in the backlog.
          resolved (if (and (= (:stat resolved) :density-2d)
                            (or (:color resolved) (:fixed-color resolved)))
                     (-> resolved
                         (assoc :undrawn-density-color
                                [(:layer-type resolved)
                                 (or (:color resolved) (:fixed-color resolved))])
                         (dissoc :color :color-type :fixed-color :color-drawn?))
                     resolved)
          resolved (if both?
                     (-> resolved
                         (assoc :undrawn-tile-color
                                [(:fill resolved) (or (:color resolved) (:fixed-color resolved))])
                         (dissoc :color :color-type :fixed-color :color-drawn?))
                     resolved)
          resolved (if tile-override?
                     (cond-> (assoc resolved :stat :identity)
                       ;; Promote a numeric :color to :fill when :fill is
                       ;; absent so the downstream extract path finds
                       ;; the data.
                       (and (not (:fill resolved)) (:color resolved)
                            (= :numerical (:color-type resolved)))
                       (assoc :fill (:color resolved)))
                     resolved)]
      resolved))))
