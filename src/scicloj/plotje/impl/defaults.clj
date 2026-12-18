(ns scicloj.plotje.impl.defaults
  (:require [clojure.string :as str]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure2d.color :as c]
            [scicloj.kindly.v4.api :as kindly]))

(def ^:dynamic *report-removed-rows?*
  "Whether `report-removed-rows!` prints. A composite plans its cells
   more than once -- measuring what each draws, then planning, then
   planning again to align them -- and drops the same rows each time;
   it reports them on one pass and binds this false for the others."
  true)

(defn report-removed-rows!
  "Say that rows were removed before the plot was drawn, and why.

   Plotje drops a row it cannot place -- no number on an axis, no
   category to belong to, no room on a log scale, no value to read as a
   series -- and every one of those is reported in the same sentence,
   counted in rows, with `reason` completing it. The `drawn_rows`
   chapter teaches the set, so a new reason belongs both here and
   there.

   `reason` completes \"Removed N rows \" (\"Removed 1 row \" for one):
   no leading space, no trailing full stop. Nothing is printed for a
   count of zero.

   Marks dropped at render time -- a bar with no height on a log scale
   -- are counted in bars rather than rows and say so themselves."
  [n reason]
  (when (and (pos? n) *report-removed-rows?*)
    (println (str "Warning: Removed " n (if (= 1 n) " row " " rows ") reason "."))))

;; ---- Palette and Theme ----

(defn c2d->rgba
  "Convert a clojure2d color (Vec4, 0-255 channels) to [r g b a] in 0-1 range."
  [color]
  (let [cc (c/to-color color)]
    [(/ (double (c/red cc)) 255.0)
     (/ (double (c/green cc)) 255.0)
     (/ (double (c/blue cc)) 255.0)
     (/ (double (c/alpha cc)) 255.0)]))

(def default-palette-name
  "Default categorical palette name (clojure2d palette keyword)."
  :set1)

(def ^:private palette-aliases
  "Short aliases for clojure2d palette names that differ from our old naming."
  {:tableau10 :tableau-10})

(defn resolve-palette
  "Resolve a keyword to a clojure2d palette, trying aliases.
   Returns a non-empty palette vector, falling back to the default palette."
  [k]
  (let [pal (c/palette (get palette-aliases k k))]
    (if (seq pal) pal (c/palette default-palette-name))))

(def theme
  "Default theme: background color, grid color, and font size."
  {:bg "#E8E8E8" :grid "#F5F5F5" :font-size 11})

;; ---- Visual Defaults ----

(def defaults
  "In-code fallback for keys not present in the EDN resource. The EDN
   file (`resources/plotje-defaults.edn`) is the canonical source;
   this map is consulted only when the EDN load fails or as a secondary
   lookup in `(or cfg defaults)` patterns in stat/layout code."
  {;; Layout -- must match EDN
   :width 600 :height 400
   :margin 10 :legend-width 100
   :min-panel-size 20
   ;; Ticks
   :x-tick-spacing 60 :y-tick-spacing 40
   ;; Points
   :point-radius 3.0 :point-opacity 0.75
   :point-stroke "none" :point-stroke-width 0
   ;; Bars and lines
   :bar-opacity 0.85 :line-width 2.5 :grid-stroke-width 0.6
   ;; Rules and bands
   :rule-color "#333" :band-color "#7F7F7F" :band-opacity 0.15
   ;; Statistics
   :bin-method :sturges
   :domain-padding 0.05
   ;; Labels and titles
   :label-font-size 13 :title-font-size 15
   :label-offset 38 :title-offset 18
   :fit-text-domain true
   ;; Facet strips
   :strip-font-size 11 :strip-height 16 :strip-labels :value
   ;; Legends
   :legend-font-size 10
   ;; Number separators
   :thousands-separator nil :decimal-separator nil
   ;; Fallback
   :default-color "#333"})

;; ---- Aesthetic Registry ----

(def aesthetic-registry
  "Per-aesthetic properties, and the single table the rest of the
   library derives its per-aesthetic sets from. One entry per
   aesthetic, each carrying everything any consumer needs to know about
   it, so a new aesthetic is added here and nowhere else.

   - `:role` -- what a distinction given to this aesthetic is put to
     work as. `:positional` places a mark, `:appearance` decides how it
     looks, `:grouping` splits the data and draws nothing of its own,
     `:panel` gives each of the distinction's values a panel of its
     own. The glossary's Aesthetic entry teaches the first three under
     those names.

     A role answers two questions at once: where the separated marks
     go, and how a reader tells them apart. `:appearance` puts them in
     one place and tells them apart by a legend, `:grouping` puts them
     in one place and tells them apart not at all, `:panel` gives each
     a panel and a strip label. It is a role rather than a category
     because a **category** is already a value a categorical column
     holds -- the thing a role is given, not the name for what is done
     with it.
   - `:column?` -- whether the aesthetic can name a dataset column at
     all. `:x-min` and `:x-max` cannot: only `lay-band-v` reads them,
     and it reads a value straight from the mapping. `:y-min` and
     `:y-max` can, because `lay-errorbar` reads them as columns -- see
     the note on layer-dependent readings at the end.
   - `:numeric?` -- whether the column it names, when it names one,
     holds numbers. Those are the keys eligible for finite-value
     filtering at plan time.
   - `:value?` -- whether a written value is accepted beside a column
     reference. `:fill` and `:group` take a column and nothing else
     today. For `:fill` that is a gap, and `:scale-default` below says
     what a value there would mean once it is closed; for `:group` it
     is not, since it splits the data and draws nothing of its own, so
     there is nothing a value could mean.
   - `:scale-default` -- which side of the scale a **written value**
     falls on when the mapping does not say. It has nothing to say
     about a column: a column passes through the aesthetic's scale
     wherever there is one, uniformly, and nothing reads its contents.
     `:by-source` draws it, and the aesthetic's vocabulary is what
     the gate refuses it against: `\"red\"` is a color and is drawn,
     `\"notacolor\"` is neither a column nor a color and is reported.
     `:always` scales it instead -- `{:x 6.5}` is a datum on the axis,
     not 6.5 drawing units. `:never` means no scale to pass through;
     `nil` means no scale at all. A `:scale` in the mapping overrides
     it in either direction, and is the only way to move a column off
     its scale or to read a written value as data.

     **The split is by category, not by aesthetic.** Every appearance
     aesthetic is `:by-source` and every positional one is `:always`,
     which is the same distinction the glossary draws and the
     `:role` entry above records. The reason the two differ is
     that position already has a second vocabulary for page geometry
     and appearance does not: `{:in :drawing-area}` says \"these
     coordinates are drawing units\", so a bare `{:x 6.5}` is free to
     mean the data value, while nothing but `{:size 7}` can say a
     radius of seven. Both readings stay reachable either way --
     `{:x {:value 6.5 :scale false}}` and
     `{:size {:value 7 :scale true}}`.
   - `:drawn-column?` -- whether a column of this aesthetic can be
     drawn as it stands, which is what `{:scale false}` on a column
     asks for. It is the only route to an identity scale now that a
     column never leaves its scale by convention. False where the
     reading is not written: `:shape` would draw a column of symbols
     and does not, and `:fill` derives its color through a gradient
     with no branch for a value that already is one. Kept as a flag
     rather than a silence for the same reason `:value?` is: **one
     entry says what a reading would mean and another says whether it
     exists, and a gate needs both.** See `dev-notes/backlog.md`.
   - `:compound-key?` -- whether several columns under this aesthetic
     are one distinction, united. A vector there is a **compound
     key**: one drawn thing per combination the data holds. Where it
     is false, several columns are reported, because the aesthetic
     has one thing to draw and a list of columns does not say which.
     `:x` and `:y` are false and read a vector as a series instead,
     which is a different reading again and is expanded before any
     check sees it.
   - `:categorical-column?` -- whether the column it names may hold
     categories. False on the three column-bearing aesthetics that
     encode a magnitude and have no categorical counterpart --
     `:alpha`, `:fill`, `:size`, which is `continuous-column-aesthetics`
     -- and on `:x-min` / `:x-max`, which name no column at all.
   - `:scale-key` -- the key a draft layer carries this channel's
     resolved scale spec under, for the aesthetics that have a scale.
     `pj/scale` writes the mapping rather than `:opts`, so this names
     where the spec arrives, not where it is written.
   - `:legend?` -- whether the compositor may hoist this aesthetic's
     legend to composite level when every leaf agrees on it. It is not
     which aesthetics draw a legend: `:fill` draws a continuous one and
     is not hoisted, so it carries no `:legend?`.

   - `:literal->column?` -- whether `impl.pose/resolve-positional-values`
     turns a literal value here into a constant column before anything
     else reads the mapping. True of the three the stat and the extract
     read; the band bounds are read straight from the mapping by their
     own marks instead, so normalizing them would take the value away
     from the only code that wants it.

   `:scale-default` says what a value means once the aesthetic accepts
   one, so `:fill` carries `:by-source` while `:value?` is still false.
   Setting `:value?` before the reading exists would make a value pass
   every check and then draw nothing, which is the defect this table is
   here to prevent.

   One pair records a reading that depends on the layer rather than on
   the value, which is a wart the table makes visible rather than
   hides: `:y-min` / `:y-max` are a column on `:errorbar` and a value
   on `:band-h`. `:text` is not such a pair -- a written label
   broadcasts over the layer's rows whether or not the layer has
   data. `:tooltip` reads the same way: a column names what each mark
   says on hover, and a written value says one thing for every mark of
   the layer. Either may be a string or a hiccup vector. Neither passes
   through a scale -- what the writer put in the column is what is
   shown."
  {:x     {:role :positional :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :always :drawn-column? true    :literal->column? true :scale-key :x-scale}
   :y     {:role :positional :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :always :drawn-column? true    :literal->column? true :scale-key :y-scale}
   :x-end {:role :positional :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :always :drawn-column? true    :literal->column? true}
   :y-end {:role :positional :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :always :drawn-column? true    :literal->column? true}
   :y-min {:role :positional :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :always :drawn-column? true}
   :y-max {:role :positional :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :always :drawn-column? true}
   :x-min {:role :positional :column? false :value? true  :numeric? true  :categorical-column? false :scale-default :always :drawn-column? true}
   :x-max {:role :positional :column? false :value? true  :numeric? true  :categorical-column? false :scale-default :always :drawn-column? true}
   :color {:role :appearance :column? true  :value? true  :numeric? true  :categorical-column? true  :scale-default :by-source :drawn-column? true  :scale-key :color-scale :legend? true}
   :size  {:role :appearance :column? true  :value? true  :numeric? true  :categorical-column? false :scale-default :by-source :drawn-column? true :scale-key :size-scale  :legend? true}
   :alpha {:role :appearance :column? true  :value? true  :numeric? true  :categorical-column? false :scale-default :by-source :drawn-column? true :scale-key :alpha-scale :legend? true}
   :fill  {:role :appearance :column? true  :value? false :numeric? true  :categorical-column? false :scale-default :by-source :drawn-column? false  :scale-key :fill-scale}
   :shape {:role :appearance :column? true  :value? true  :numeric? false :categorical-column? true  :scale-default :by-source :drawn-column? false  :scale-key :shape-scale :legend? true}
   :text  {:role :appearance :column? true  :value? true  :numeric? false :categorical-column? true  :scale-default :never :drawn-column? true}
   :tooltip {:role :appearance :column? true :value? true :numeric? false :categorical-column? true :scale-default :never :drawn-column? true}
   :group {:role :grouping   :column? true  :value? false :numeric? false :categorical-column? true  :scale-default nil :drawn-column? false :compound-key? true}
   :row   {:role :panel      :column? true  :value? false :numeric? false :categorical-column? true  :scale-default nil :drawn-column? false :compound-key? true}
   :col   {:role :panel      :column? true  :value? false :numeric? false :categorical-column? true  :scale-default nil :drawn-column? false :compound-key? true}})

(defn aesthetics-where
  "The aesthetics whose registry entry satisfies `pred`, in a stable
   order. Every per-aesthetic set in the library comes from here."
  [pred]
  (into [] (comp (filter (comp pred val)) (map key)) (sort aesthetic-registry)))

(def column-keys
  "Set of keywords that can reference dataset columns in mappings."
  (set (aesthetics-where :column?)))

(def numeric-aesthetic-keys
  "Aesthetics whose column values are numeric -- subject to finite-value
   filtering. Derived from aesthetic-registry."
  (aesthetics-where #(and (:numeric? %) (:column? %))))

(def compound-key-aesthetics
  "The aesthetics that read several columns as one distinction,
   united. Every other column-bearing aesthetic reports a vector."
  (set (aesthetics-where :compound-key?)))

(def panel-aesthetics
  "The aesthetics that send a column's values to panels of their own.
   `pj/facet` is sugar over these."
  (set (aesthetics-where #(= :panel (:role %)))))

(def panel-aesthetic-docs
  "Documentation for the panel aesthetics, the counterpart of
   `layer-type/layer-mapping-docs` for keys a layer does not accept.

   A panel aesthetic is written on a pose rather than on a layer,
   because it divides every layer of that pose alike. `pj/facet` writes
   them."
  {:col "A column of the pose's data, or a vector of them, giving each value a panel of its own, laid out across. A vector unites the columns into a compound key, so a panel is drawn for each combination the data holds. Written by (pj/facet my-pose col), and by (pj/facet my-pose {:col col :row ...}) for a grid, where the other entry may be categories or a map of columns."
   :row "A column of the pose's data, or a vector of them, giving each value a panel of its own, laid out down. The same readings as :col. Written by (pj/facet my-pose {:row col}), and by (pj/facet my-pose {:col ... :row col}) for a grid, where the other entry may be categories or a map of columns."})

(def positional-aesthetics
  "The aesthetics that place a mark, and so may be given as a value.
   Named for the glossary's sake: `:position` there is the dodge /
   stack / fill adjustment, which these have nothing to do with."
  (aesthetics-where #(= :positional (:role %))))

(def literal-to-column-aesthetics
  "The aesthetics whose literal value becomes a constant column in the
   draft. A subset of `positional-aesthetics` -- see `:literal->column?`."
  (aesthetics-where :literal->column?))

(def column-only-aesthetics
  "Aesthetics that read a column and have no reading for a value."
  (aesthetics-where #(and (:column? %) (not (:value? %)))))

(def continuous-column-aesthetics
  "Aesthetics whose column must hold numbers, because what they encode
   is a magnitude. `:color` is not among them: a categorical color
   column is a palette, which is the reading these three lack."
  (aesthetics-where #(and (:column? %) (not (:categorical-column? %)))))

(def channel->scale-key
  "Channel keyword to the key a draft layer holds its scale spec under."
  (into {} (for [[k {:keys [scale-key]}] aesthetic-registry
                 :when scale-key]
             [k scale-key])))

(def channel-scale-types
  "The scale types each channel accepts.

   `:categorical` places a value by which category it is, which the two
   channels drawn as an axis can do and `:shape` can only do. The
   continuous visual channels have no categorical reading: a size or an
   opacity is a magnitude, and a symbol is not."
  {:x     #{:linear :log :categorical}
   :y     #{:linear :log :categorical}
   :color #{:linear :log}
   :fill  #{:linear :log}
   :size  #{:linear :log}
   :alpha #{:linear :log}
   :shape #{:categorical}})

(defn default-scale-type
  "The scale type an aesthetic falls back on when no scope named one.

   Derived from `channel-scale-types` rather than listed again: an
   aesthetic with no continuous reading is placed by category, and
   every other one is linear.

   A spec that names no type is not an opinion that the scale is
   linear, so the fallback is applied once, after every scope has
   accumulated, rather than where a scale is written."
  [aesthetic]
  (let [accepted (get channel-scale-types aesthetic)]
    (if (and accepted (not (contains? accepted :linear)))
      :categorical
      :linear)))

(def channel-scale-options
  "The scale-spec keys each channel reads, beside `:type` and
   `:domain`, which every scale that has a type has.

   A key a channel does not read is refused where it is written rather
   than dropped in silence.

   `:range` and `:values` are the two shapes the output set takes.
   `:range` is spanned between two ends: an interval of radii for
   `:size`, an interval of opacities for `:alpha`, a gradient for the
   two colour channels. `:values` is enumerated and assigned by index:
   the marker symbols `:shape` draws, the colours a categorical
   `:color` column is drawn in. `:color` reads both, because a colour
   column may be of either type, and its type decides which is read;
   `:fill` takes only numbers, so it reads `:range` alone. An axis
   reads neither -- the panel decides what it spans.

   `:by` asks how a value spreads across a range in the quantity the
   mark draws it as, correcting for the way ink grows with that
   quantity. An opacity has no shape and so no area to correct for,
   which leaves the three methods one function: `:size` reads `:by`
   and `:alpha` does not.

   `:from-zero` asks a different question -- whether the drawn quantity
   is proportional to the value -- and an opacity can answer it, since
   zero opacity is absence the way zero area is. A colour cannot: the
   low end of a gradient is a colour rather than an absence, so there
   is no quantity there to be proportional to anything. `:midpoint` is
   what the two colour channels anchor with instead. It names the value
   the middle of the range is drawn at, which is what centres a
   diverging gradient on zero rather than halfway along the data.

   `:include` extends a domain to cover values the data does not reach,
   which is what puts zero on an axis so that lengths drawn along it
   are proportional to the values. It belongs to the two channels drawn
   as an axis, because it works on a domain the panel spans rather than
   on one a mark is scaled against, and it is the extending counterpart
   of `:domain`: a `:domain` says what the axis spans and replaces the
   data's own extent, `:include` says what the span must reach and adds
   to it. The two cannot both be written.

   `:breaks`, `:tick-labels`, `:n-ticks` and `:tick-spacing` place and
   word tick marks, so all four belong to the two channels drawn as an
   axis. `:n-ticks` asks for about that many ticks and `:tick-spacing`
   for about that much room each; a numeric axis reads whichever is
   named, and a categorical one is ticked at its categories, which
   `:n-ticks` thins.

   `:label` titles what explains the scale to a reader: the axis for
   `:x` and `:y`, the legend for the rest. Every channel with a scale
   reads it. (`:label` is that title; `:tick-labels` is the text drawn
   at the ticks of an axis.)"
  {:x     #{:include :breaks :tick-labels :n-ticks :tick-spacing :label}
   :y     #{:include :breaks :tick-labels :n-ticks :tick-spacing :label}
   :color #{:range :values :midpoint :label}
   :fill  #{:range :midpoint :label}
   :shape #{:values :label}
   :size  #{:range :by :from-zero :label}
   :alpha #{:range :from-zero :label}})

;; ---- What a scale takes, as one ordered table ----
;;
;; `channel-scale-types` and `channel-scale-options` are sets, so
;; neither carries an order to show a reader. These three vectors
;; supply one, and `aesthetic-scales` below joins the three tables into
;; the shape a reference table wants. The book builds its own table
;; from it rather than restating it by hand, which is how the two stay
;; agreed.

(def scale-type-order
  "Display order for scale types: the continuous readings, then the
   categorical one."
  [:linear :log :categorical])

(def scale-spec-key-order
  "Display order for the per-aesthetic scale spec keys: the output set
   an aesthetic is drawn from, then how a value spreads across it and
   where it is anchored, then what the domain must reach, then the keys
   that place and word tick marks, then the axis title."
  [:range :values :by :from-zero :midpoint :include
   :breaks :tick-labels :n-ticks :tick-spacing :label])

(def scale-bearing-aesthetic-order
  "Display order for the aesthetics that have a scale: the two drawn as
   an axis first, then the appearance aesthetics. Aesthetics sharing a
   set of capabilities are adjacent, so a table can group them."
  [:x :y :size :alpha :color :fill :shape])

(defn- in-canonical-order
  "Sort `items` by their place in `order`. Anything `order` does not
   list follows, by name, so a newly added entry shows up at the end
   rather than disappearing."
  [order items]
  (let [rank (zipmap order (range))]
    (vec (sort-by (juxt #(get rank % (count order)) str) items))))

(def aesthetic-scales
  "What each aesthetic's scale accepts, one entry per aesthetic that
   has a scale, in display order.

   Each entry carries `:aesthetic`, the `:types` it can be read
   through, and the spec `:keys` it reads beside `:type` and `:domain`,
   which belong to every scale. Both are ordered vectors.

   Derived from `channel-scale-types` and `channel-scale-options` so
   that documentation cannot drift from what the validators enforce.

   The panel aesthetics come last, with no `:types` and no `:keys`:
   `:col` and `:row` draw nothing through a scale, and the one setting
   they take is the `:domain` that orders their panels
   (`impl.pose/check-panel-domain!`). They are read from the registry's
   `:panel` role, as `panel-aesthetics` is."
  (into (vec (for [a (in-canonical-order scale-bearing-aesthetic-order
                                         (keys channel-scale-types))]
               {:aesthetic a
                :types (in-canonical-order scale-type-order (get channel-scale-types a))
                :keys  (in-canonical-order scale-spec-key-order
                                           (get channel-scale-options a #{}))}))
        (for [a (sort panel-aesthetics)]
          {:aesthetic a :types [] :keys []})))

(defn scale-option-key
  "The plot option that is the outer scope of scale spec key `k` on
   `aesthetic`: the two names joined by a hyphen. `:label` on `:x` is
   `:x-label`, `:values` on `:color` is `:color-values`, `:midpoint` on
   `:fill` is `:fill-midpoint`.

   Computed rather than listed, so an option and the spec key it is the
   outer scope of cannot drift apart, and so a new spec key gets its
   option spelling by being named."
  [aesthetic k]
  (keyword (str (name aesthetic) "-" (name k))))

(defn scale-setting-source
  "Which of the two scopes answers scale setting `k`: `:spec` when the
   scale spec names the key, `:option` otherwise.

   Stated once because a caller that needs the value and a caller that
   needs its provenance are answering the same question, and a legend
   built from one while its marks were drawn from the other paints a
   bar the plot does not match."
  [spec k]
  (if (contains? spec k) :spec :option))

(defn scale-setting
  "The effective value of scale setting `k` for `aesthetic`: what the
   scale spec says, and failing that what the plot option of the same
   name says.

   A setting belonging to one aesthetic is written in two places: in a
   scale spec, and as the plot option `scale-option-key` names. The
   spec is written further in, so it wins, and it wins by naming the
   key at all -- a spec giving the key the value nil means nil, and
   does not fall back to the option.

   `spec` is the resolved scale spec, nil where none was written.
   `options` is the map the plot option is looked up in: the resolved
   configuration for a setting that has a configuration level, and a
   pose's own options for one that is per-plot, such as a title."
  [aesthetic k spec options]
  (if (= :spec (scale-setting-source spec k))
    (get spec k)
    (get options (scale-option-key aesthetic k))))

(def drawn-range-options
  "The scale-spec keys that describe how a value spreads across what a
   mark draws it as. Only some channels read them; see
   `channel-scale-options`."
  #{:range :by :from-zero})

(def channel-ranges
  "What a continuous appearance channel spans when its scale names no
   `:range`, in the quantity the mark draws it as: `:size` in drawing
   units of radius, `:alpha` in opacity.

   Stated here because the marks and the legend both need it and each
   held its own copy -- the same defect the shared mapper exists to
   prevent, one level up. The alpha range is ggplot2's."
  {:size  [2.0 8.0]
   :alpha [0.1 1.0]})

(def legend-bearing-aesthetics
  "Aesthetics that produce a legend at render time."
  (set (aesthetics-where :legend?)))

;; ---- Shape Symbols ----

(def shape-syms
  "Shape symbols assigned to categorical shape values, in assignment
   order. A plot with more categories than symbols reuses them from the
   start of the list, which makes two categories indistinguishable --
   plan time warns before that happens."
  [:circle :square :triangle :diamond :triangle-down :plus :cross])

(def extra-shape-syms
  "Symbols a caller may name that the assignment palette does not hand
   out. `:circle-open` is drawn as a ring rather than a disc, so
   overlapping points stay countable; a plot wanting it says so.

   Kept apart from `shape-syms` because the two answer different
   questions. `shape-syms` is the order categories are assigned in, so
   adding to it changes which symbol every existing plot gives each
   category. This is the set a caller may write, which only grows."
  [:circle-open])

(def drawable-shape-syms
  "Every symbol `render.mark/draw-shape` can draw: the assignment
   palette plus the ones a caller has to ask for by name. This is what
   validates a written `:shape`, and what `pj/shape-symbols` publishes.

   Kept for callers that held this var directly; `drawable-shapes`
   below is the accessor, and it recomputes rather than reading this,
   so a change to the palette reaches both answers."
  (into shape-syms extra-shape-syms))

(defn shape-palette
  "The symbols categories are assigned, in order.

   Read through here rather than off `shape-syms` directly, by the
   plan that assigns them and by `pj/shape-palette` alike, so the two
   cannot answer differently. A `:shape-values` configuration key would
   be read here and nowhere else."
  []
  shape-syms)

(defn drawable-shapes
  "Every symbol a `:shape` mapping may name.

   Read through here rather than off `drawable-shape-syms` directly, by
   the validation, the error messages, the schema and
   `pj/shape-symbols` alike, so those four cannot disagree about what
   may be written. A registry an extension adds to would be read here,
   and none of those four would change -- but `render.mark/draw-shape`
   would, because it draws from a closed `case` and a registered symbol
   would pass every check here and then fail to draw. That is why the
   accessors are groundwork rather than the feature.

   Built from `shape-palette` on each call rather than read off the
   `drawable-shape-syms` value, which is fixed when the namespace
   loads. Reading the frozen value let the two answers drift: a symbol
   added to the palette was handed to a category and then refused by
   the schema that validates it and by the renderer that draws it."
  []
  (into (shape-palette) extra-shape-syms))

(def legend-swatch-size
  "Side length of the colored key drawn beside a legend entry (square)."
  8)

;; ---- Color Helpers ----

(defn ->c2d-color
  "A written colour as a clojure2d colour: a hex string (with or without
   `#`), a CSS name as a string or a keyword, or anything
   `clojure2d.color/to-color` reads. The one reader every written colour
   goes through -- `hex->rgba`, a gradient's `:low`/`:mid`/`:high`, a
   point's `:point-stroke` -- so a name that works in one place works in
   all of them. Read directly, `\"black\"` was taken for hex digits."
  [color]
  (if (and (string? color) (not (.startsWith ^String color "#")))
    ;; Non-# string: try as hex first, then as a named colour keyword
    (or (try (c/to-color color) (catch NumberFormatException _ nil))
        (c/to-color (keyword color))
        (throw (ex-info (str "Unknown color: \"" color
                             "\". Use a hex string like \"#FF0000\" or a CSS color name like \"red\".")
                        {:color color})))
    (c/to-color color)))

(defn hex->rgba
  "Convert any color representation to [r g b a] in 0-1 range.
   Accepts hex strings (#RGB, #RRGGBB, #RRGGBBAA, or without #),
   named color strings (\"red\", \"steelblue\"), keywords (:red, :darkblue),
   or any value that clojure2d.color/to-color understands.

   Converting is not deciding. `names-a-color?` answers the narrower
   question of whether a value was *meant* as a color, and refuses the
   bare hex this function accepts, because a three-letter string is a
   mistyped column name more often than it is a shade."
  [color]
  (c2d->rgba (->c2d-color color)))

(defn- spread-idx
  "Map category index `i` of `n` categories into a palette index across
   `p` palette entries, spreading evenly so that n categories against
   a p-entry palette pick values stretched across the whole range
   instead of the first n entries.

   Currently unused by `color-for` -- the canonical path for continuous
   color is a colour scale's `:range`, not its `:values` with a
   gradient name. This
   helper stays as a dormant utility in case we later expose a
   `:palette-sampling :spread` escape hatch."
  [^long i ^long n ^long p]
  (cond
    (<= p 0) 0
    (<= n 1) (mod i p)
    (>= n p) (mod i p)
    :else (mod (long (Math/round (* (double i) (/ (double (dec p)) (double (dec n))))))
               p)))

(declare fmt-category-label)

(defn- same-category?
  "Whether two category values name the same category once displayed.

   A categorical axis column is rewritten to its display labels before
   it reaches the palette (`format-category-column` in `impl/stat.clj`),
   while the category list and a map palette's keys keep the values as
   written. Comparing the display form of both sides is what lets a
   column mapped to an axis and to `:color` find its colour:
   `:sepal-length` arrives here as \"sepal length\", and
   `fmt-category-label` is the rule that put it in that form. Reusing
   that rule also covers the keyword and string spellings of one value,
   which display alike."
  [a b]
  (or (= a b) (= (fmt-category-label a) (fmt-category-label b))))

(deftype MissingCategory []
  Object
  (toString [_] "NA")
  (equals [_ o] (instance? MissingCategory o))
  (hashCode [_] (hash "plotje/missing-category")))

(defmethod print-method MissingCategory [_ ^java.io.Writer w]
  (.write w "NA"))

(def missing-category
  "The category a missing value in a categorical colour column is read
   as. `resolve/resolve-draft-layer` writes it in place of each missing
   value, so the rows are grouped, counted and drawn as every other
   category's are: grey50 (`color-for`), labelled \"NA\" (it prints as
   NA, and `fmt-name` formats through `str`), and last in the legend
   (`plan/collect-colors`), as ggplot2 draws a missing colour. A value
   of its own rather than the string \"NA\", so a column holding that
   string keeps it apart from the missing values."
  (MissingCategory.))

(defn missing-category?
  "Whether `v` is `missing-category`."
  [v]
  (instance? MissingCategory v))

(def missing-category-rgba
  "What `missing-category` is drawn in: ggplot2's grey50."
  [(/ 127.0 255.0) (/ 127.0 255.0) (/ 127.0 255.0) 1.0])

(defn sort-categories
  "`categories` sorted, with `missing-category` last. It compares with
   no other value, so it is set aside before the rest are sorted."
  [categories]
  (let [present (remove missing-category? categories)]
    (cond-> (vec (sort present))
      (not= (count present) (count categories)) (conj missing-category))))

(defn color-for
  "Look up the color for a categorical value from the palette.
   Returns [r g b a] in 0-1 range.
   palette can be: nil (default), a keyword (any clojure2d palette name),
   a vector of hex strings, or a map of {category-value color}.

   Map lookup is tolerant of string/keyword mismatch: {:setosa \"#F00\"}
   matches both :setosa and \"setosa\" data values.

   For keyword/vector palettes, the i-th category gets the i-th
   palette entry (wrapping modulo the palette size). This preserves
   the authorial ordering of designed-categorical palettes like
   :set1, :dark2, :tableau-10. If you want a continuous color ramp
   (viridis, inferno, etc.) for a numeric column, use the colour
   scale's `:range` instead -- that's the canonical gradient path and
   interpolates the full color range smoothly."
  ([categories val]
   (color-for categories val nil))
  ([categories val palette]
   (if (missing-category? val)
     missing-category-rgba
     (let [;; Match on the value as written first, and on the display form
           ;; second, as the map-palette branch below does. A categorical
           ;; axis column is rewritten to display strings before it reaches
           ;; here, while the category list keeps the raw values, so a
           ;; keyword column mapped to both the axis and to :color missed
           ;; on every lookup and every mark took the first palette entry.
           raw-idx (if categories
                     (let [i (.indexOf ^java.util.List categories val)]
                       (if (neg? i)
                         (or (first (keep-indexed
                                     (fn [idx cat] (when (same-category? cat val) idx))
                                     categories))
                             -1)
                         i))
                     -1)
           idx (if (neg? raw-idx) 0 raw-idx)]
       (if (map? palette)
         ;; Explicit mapping: look up value, try alternate string/keyword form,
         ;; fall back to index in default palette
         (let [cv (or (get palette val)
                      (cond
                        (keyword? val) (get palette (name val))
                        (string? val) (get palette (keyword val))
                        :else nil)
                      ;; A key written as the column holds it, against a
                      ;; value the axis has already put in display form.
                      (some (fn [[k c]] (when (same-category? k val) c)) palette))]
           (if cv
             (hex->rgba cv)
             (let [pal (resolve-palette default-palette-name)]
               (c2d->rgba (nth pal (mod idx (count pal)))))))
         ;; Index-based: keyword -> c/palette, vector -> use directly, nil -> default
         (cond
           (keyword? palette)
           (let [pal (resolve-palette palette)]
             (c2d->rgba (nth pal (mod idx (count pal)))))
           (sequential? palette)
           (hex->rgba (nth palette (mod idx (count palette))))
           :else
           (let [pal (resolve-palette default-palette-name)]
             (c2d->rgba (nth pal (mod idx (count pal)))))))))))

;; ---- Continuous Color ----

(defn- wrap-gradient
  "Wrap a clojure2d gradient function to return [r g b a] in 0-1 range."
  [g]
  (fn [t] (c2d->rgba (g t))))

(def gradient-color
  "Default gradient function (dark blue -> light blue, matching ggplot2).
   Takes t in [0,1], returns [r g b a] 0-1."
  (wrap-gradient (c/gradient [(c/to-color "#132B43") (c/to-color "#56B1F7")])))

(def diverging-color
  "Diverging gradient function (RdBu). Takes t in [0,1], returns [r g b a] 0-1."
  (wrap-gradient (c/gradient :grDevices/RdBu)))

(def ^:private gradient-aliases
  "Short aliases for common clojure2d gradient names."
  {:viridis :viridis/viridis :inferno :viridis/inferno
   :plasma :viridis/plasma :magma :viridis/magma
   :cividis :viridis/cividis :turbo :viridis/turbo
   :rocket :viridis/rocket :mako :viridis/mako
   :RdBu :grDevices/RdBu :RdYlBu :grDevices/RdYlBu
   :BrBG :grDevices/BrBG :coolwarm :pals/coolwarm})

(def gradient-palette-keywords
  "Set of keywords that resolve to a continuous gradient rather than a
   categorical palette. Users who pass one as a colour scale's
   `:values` almost always meant its `:range` with a numeric color
   column. `plan/warn-palette-wrap!` fires a warning when it sees one
   of these among the values."
  (set (keys gradient-aliases)))

(defn- resolve-gradient-name
  "Resolve a keyword to a clojure2d gradient, trying aliases then direct lookup."
  [k]
  (or (c/gradient (get gradient-aliases k k))
      (c/gradient k)))

(defn names-a-color?
  "True of a value that unmistakably names a color: a `#`-prefixed hex
   string, or a CSS color name as a string or a keyword.

   Deliberately narrower than what `hex->rgba` will convert, which also
   reads a bare `abc` as the hex `#aabbcc`. That extra latitude is fine
   once something has decided the value is a color, and wrong while
   deciding: `abc` and `fff` are far likelier to be mistyped column
   names than colors, and reading them as colors is exactly the silent
   failure asking the vocabulary was meant to prevent."
  [v]
  (boolean
   (cond
     (keyword? v) (some? (c/to-color v))
     (string? v) (if (.startsWith ^String v "#")
                   (try (some? (c/to-color v)) (catch Throwable _ false))
                   (some? (c/to-color (keyword v))))
     :else false)))

(defn gradient-map?
  "True of a map that describes a custom gradient -- one naming at least
   one of `:low`, `:mid` and `:high`.

   A gradient reaches `resolve-gradient-fn` as the `:range` of a colour
   scale, which holds a gradient and nothing else. The check remains
   because a map is also how a whole scale spec is written, and a spec
   read as a gradient would resolve to three default stops: a plot
   asking for a log colour scale would silently change its colours as
   well as its spacing."
  [m]
  (and (map? m)
       (boolean (some #(contains? m %) [:low :mid :high]))))

(defn resolve-gradient-fn
  "Resolve a colour scale's `:range` to a gradient function
   t->[r g b a] (0-1 range).
   nil or :sequential -> dark blue to light blue (ggplot2 default).
   :diverging -> RdBu.
   keyword -> clojure2d gradient name (:inferno, :viridis/plasma, etc.).
   map {:low hex :high hex} -> a two-stop gradient; with :mid, three stops.
   function -> used directly.
   Throws on an unrecognized keyword, and on a map naming none of the
   three stops -- that map is a whole scale spec written where a
   gradient belongs, and drawing it as three default stops would change
   a plot's colours without saying so."
  [gradient]
  (cond
    (nil? gradient) gradient-color
    (= :sequential gradient) gradient-color
    (= :diverging gradient) diverging-color
    (fn? gradient) gradient
    (keyword? gradient)
    (if-let [g (resolve-gradient-name gradient)]
      (wrap-gradient g)
      (throw (ex-info (str "Unknown colour :range " gradient
                           ". Use a clojure2d gradient name (e.g. :inferno, :viridis, :plasma)"
                           " or :sequential / :diverging.")
                      {:range gradient})))
    (gradient-map? gradient)
    ;; Two stops, `:low` to `:high`, unless a `:mid` is written: a
    ;; written middle is what makes a gradient diverge. An end left out
    ;; takes the red-blue default's end. A middle used to be filled in
    ;; with light grey, so `{:low "red" :high "blue"}` passed through
    ;; near-white on its way from one to the other.
    (let [{:keys [low mid high]
           :or {low "#B2182B" high "#2166AC"}} gradient
          g (c/gradient (mapv ->c2d-color (if mid [low mid high] [low high])))]
      (wrap-gradient g))
    (map? gradient)
    (throw (ex-info (str "A colour :range map names at least one of :low,"
                         " :mid and :high, and " (pr-str gradient)
                         " names none. A whole scale spec goes under"
                         " :scale, not under its own :range.")
                    {:range gradient}))
    :else (throw (ex-info (str "Invalid colour :range: " (pr-str gradient)
                               ". Expected nil, a keyword, a {:low :mid :high}"
                               " map, or a function.")
                          {:range gradient}))))

(defn scale-gradient-fn
  "The gradient function `aesthetic` reads a numeric column through.

   One resolution, used by the marks and by the legend alike, so the
   bar a reader matches a colour against is drawn from the same
   function the marks were. Takes the `:range` the scale spec names,
   and failing that the `:color-range` or `:fill-range` plot option."
  [aesthetic spec cfg]
  (resolve-gradient-fn (scale-setting aesthetic :range spec cfg)))

(defn normalize-midpoint
  "Remap a value v from [vmin, vmax] to [0,1], optionally around a
   midpoint. Without one: linear, (v-vmin)/(vmax-vmin).

   With one, the midpoint is drawn at 0.5 and the two sides are read
   against a single window centred there, half as wide as
   `2 * max(|vmin - mid|, |vmax - mid|)` -- ggplot2's `rescale_mid`. So
   equal deviations from the midpoint draw at equal saturation, and the
   shorter side stops short of the end of the gradient instead of
   reaching it. On the domain -40 to 60 around 0, -40 answers 0.167 and
   60 answers 1.0: sixty is the further from the midpoint, so it is
   sixty that takes the extreme.

   Stretching each side to its own extent instead would draw -40 as
   saturated as 60, which says the two are equally far from the middle
   when one is two thirds of the distance.

   The answer is not clamped here. A value outside [vmin, vmax] is
   given its place on the same window and clamped by
   `normalize-continuous`, so a midpoint at an end of the domain still
   answers 0.5 rather than being cut off before the formula runs."
  [v vmin vmax midpoint]
  (if midpoint
    (let [v (double v) vmin (double vmin) vmax (double vmax) mid (double midpoint)
          extent (* 2.0 (max (Math/abs (- vmin mid)) (Math/abs (- vmax mid))))]
      (if (<= extent 0.0)
        0.5
        (+ 0.5 (/ (- v mid) extent))))
    (let [span (- (double vmax) (double vmin))]
      (if (<= span 0) 0.5 (/ (- (double v) (double vmin)) span)))))

(defn normalize-continuous
  "Remap a value v from [vmin, vmax] to [0,1] using a scale-type aware
   transform. :linear (default) uses normalize-midpoint with the optional
   midpoint. :log uses log10 endpoints; midpoint is ignored under :log.

   The result is clamped to [0,1], which is the whole gradient. Every
   caller reads it as a place along one, and the endpoints used to come
   from the data itself, so nothing could fall outside. A `:domain`
   narrower than the data can, and a value beyond it is drawn at the
   nearer end of the gradient -- the same answer `:size` and `:alpha`
   give a value outside their domain."
  [scale-type v vmin vmax midpoint]
  (-> (if (= scale-type :log)
        (let [vl   (Math/log10 (max 1e-300 (double v)))
              minl (Math/log10 (max 1e-300 (double vmin)))
              maxl (Math/log10 (max 1e-300 (double vmax)))
              span (- maxl minl)]
          (if (<= span 0) 0.5 (/ (- vl minl) span)))
        (normalize-midpoint v vmin vmax midpoint))
      (max 0.0)
      (min 1.0)))

;; ---- Name Formatting ----

(defn value-text
  "A data value as text: `str`, except that a `java.util.Date` is
   written in UTC, as the `Instant` it converts to is --
   2024-01-01T00:00:00Z.

   `str` of a `Date` reads the JVM's default time zone, so one plot had
   different labels on different machines, and `#inst \"2024-01-01\"` was
   labelled as a day of 2023 west of UTC. `fmt-root` pins the locale for
   the same reason.

   `java.sql.Date` and `java.sql.Time` keep `str`: each names a calendar
   day or a time of day with no zone, which is what `str` writes, and
   `.toInstant` of either throws."
  [v]
  (if (and (instance? java.util.Date v)
           (not (instance? java.sql.Date v))
           (not (instance? java.sql.Time v)))
    (str (.toInstant ^java.util.Date v))
    (str v)))

(defn fmt-name
  "Format a column name for display: :sepal-length becomes sepal length.
   Hyphens and underscores turn into spaces in a keyword or a symbol,
   neither of which can hold a space, so a separator in one stands in for
   a word break. A string is left as written -- a string can hold a space,
   so a hyphen in one was chosen rather than substituted, as in
   Cost-Benefit Ratio. Any other name -- a dataset built without column
   names gets integer ones -- formats as its printed form, so
   auto-labelling does not crash on it."
  [k]
  (if (instance? clojure.lang.Named k)
    (str/replace (name k) #"[-_]" " ")
    (value-text k)))

(declare fmt-name)

(def strip-label-modes
  "What `:strip-labels` takes: `:value`, the default, prints a facet
   strip's category alone; `:both` prints the column's name before it."
  #{:value :both})

(defn strip-text
  "What a facet strip prints for the category `value-text` of the
   column `cols` (a column, or the columns of a compound key): the
   category alone under `:strip-labels :value`, the default, and the
   column's name before it under `:both`, as `drv: f`. One function for
   the panels of a facet (`plan`) and the cells of a split drawn as an
   arrangement (`pose/infer-strips`), which ask one question."
  [mode cols value-text]
  (let [cols (if (sequential? cols) cols [cols])]
    (if (and (= :both mode) (seq (remove nil? cols)) (some? value-text))
      (str (str/join " / " (map fmt-name (remove nil? cols))) ": " value-text)
      value-text)))

(defn fmt-category-label
  "Format a category value (keyword, string, number, etc.) for display.
   Used for axis tick labels, legend entries, facet strip labels, and any
   other user-visible category text.

   Formats by the same rule as `fmt-name`, so a keyword category reads as
   words: :not-applicable becomes not applicable. Hyphenated keyword
   categories are common and are nearly always meant as words, which is
   what makes the rule worth applying to data as well as to names.

   Two keyword categories differing only by separator -- :a-b and :a_b --
   therefore format alike. On a categorical axis that combines them, since
   `impl/stat.clj` maps the column through this function before grouping;
   `format-category-column` there warns when it happens. Convert such a
   column to strings to keep the values apart."
  [v]
  (fmt-name v))

(defn fmt-root
  "`format` pinned to `Locale/ROOT`.

   `clojure.core/format` reads the JVM's default locale, so a tick that
   read 1.2 here read 1,2 on a German JVM -- and beside a grouped axis
   the same comma then meant a decimal point on one axis and a thousands
   separator on the other. `render/svg.clj` pinned its coordinates in
   0.2.2 (PR #3); the label text is pinned for the same reason. Which
   glyph a plot draws for the point is chosen with `:decimal-separator`,
   not inherited from the machine."
  [fmt v]
  (String/format java.util.Locale/ROOT fmt (to-array [v])))

(defn- absent?
  "Only nil and the empty string count as no separator: a single space is
   a valid one, the convention in much of Europe."
  [separator]
  (or (nil? separator) (= "" (str separator))))

(defn- in-threes
  "Digits of an integer part, joined in groups of three from the right."
  [digits separator]
  (->> digits
       reverse
       (partition-all 3)
       (map (comp str/join reverse))
       reverse
       (str/join separator)))

;; A formatted number, split into the parts the two separators act on:
;; sign, integer digits, an optional fractional part, and whatever
;; follows (an exponent, or nothing). A string that does not start with
;; digits does not match at all, which is what lets a category name pass
;; through these functions untouched.
(def ^:private number-parts-re #"(-?)(\d+)(?:\.(\d+))?(.*)")

(defn number-separators
  "The two separators a plot writes its numbers with, read off a resolved
   config as `{:thousands ... :decimal ...}`. Threaded as one value
   rather than as two scalars, because it passes through six layers of
   tick layout on its way to the formatter."
  [cfg]
  {:thousands (:thousands-separator cfg)
   :decimal (:decimal-separator cfg)})

(defn fmt-number
  "Rewrite an already-formatted number string with a plot's separators:
   `:thousands` between each group of three digits in the integer part,
   `:decimal` in place of the point.

   Every number reaching here was formatted under `Locale/ROOT`, so its
   decimal point is always a `.` and the two separators can be chosen
   independently: `{:thousands \".\" :decimal \",\"}` turns 1234.5 into
   1.234,5. Either one absent leaves that part as it was, so the default
   of neither leaves the string alone.

   Returns `s` unchanged when it does not begin with digits, so a
   category name passes through."
  [s {:keys [thousands decimal]}]
  (if (and (absent? thousands) (absent? decimal))
    s
    (if-let [[_ sign digits frac tail] (re-matches number-parts-re (str s))]
      (str sign
           (if (absent? thousands) digits (in-threes digits thousands))
           (when frac (str (if (absent? decimal) "." decimal) frac))
           tail)
      s)))

(defn group-digits
  "Insert `separator` between three-digit groups in the integer part of an
   already-formatted number string: 462389 with a comma gives 462,389.
   A leading sign, a fractional part, and any exponent are left alone.

   The thousands half of `fmt-number`, for a caller that has only that
   separator to hand."
  [s separator]
  (fmt-number s {:thousands separator}))

(defn fmt-value-label
  "Format a data value for display as text on a plot, writing a number
   with the plot's `separators`. Non-numeric values format as
   `fmt-category-label` does."
  [v separators]
  (cond-> (fmt-category-label v)
    (number? v) (fmt-number separators)))


(defn whole-str
  "A whole number as a string with no decimal point. A value past the
   range of a long -- a colour column in the 1e20s -- is written out in
   full rather than cast, which threw \"Value out of range for long\"."
  [v]
  (let [d (double v)]
    (if (< (Math/abs d) 9.0E18)
      (str (long d))
      (.toPlainString (.stripTrailingZeros (java.math.BigDecimal/valueOf d))))))

(defn fmt-legend-number
  "Format a legend's numeric value: an integral value loses its trailing
   .0, and the digits are grouped per `:thousands-separator`, so a legend
   reads the same way as the axis ticks beside it.

   Here rather than beside the renderer because the layout has to
   measure the same string the renderer will draw. A size legend's
   entries carry a value and no label, so measuring the label read
   nothing and the column was sized as if the numbers were not there."
  [v cfg]
  (let [d (double v)
        s (if (== d (Math/floor d)) (whole-str d) (str v))]
    (fmt-number s (number-separators cfg))))

;; ---- Configuration Precedence Chain ----
;;
;; Resolved with precedence (highest to lowest):
;;   1. plot options (passed to pj/options, pj/plot, pj/plan, etc.)
;;   2. binding *config* (thread-local override)
;;   3. set-config! (global mutable state)
;;   4. plotje.edn (project root or classpath)
;;   5. library defaults (plotje-defaults.edn)

(def ^:private library-defaults
  "Library defaults loaded from plotje-defaults.edn on classpath.
   Falls back to the static `defaults` and `theme` maps if the resource is missing."
  (delay
    (if-let [r (io/resource "plotje-defaults.edn")]
      (edn/read-string (slurp r))
      (merge defaults {:theme theme}))))

(def ^:dynamic *config*
  "Dynamic var for thread-local config overrides.
   Bind to a map to override any config keys for the current thread.
   (binding [defaults/*config* {:theme {:bg \"#FFF\"}}] ...)"
  nil)

(defonce ^:private config-atom
  (atom nil))

;; Defined below, once `config-key-docs` -- the set it validates
;; against -- exists. Only ever called at runtime, so the forward
;; reference resolves.
(declare validate-config-keys!)

(defn set-config!
  "Set global config overrides. Persists across calls until reset.
   (set-config! {:color-values :dark2 :theme {:bg \"#FFFFFF\"}})
   (set-config! nil)  -- reset to defaults"
  [m]
  (validate-config-keys! "pj/set-config!" m)
  (reset! config-atom m))

(def ^:private edn-cache
  "TTL cache for plotje.edn (1 second)."
  (atom {:value nil :timestamp 0}))

;; The last plotje.edn content checked, so a file naming a key Plotje
;; does not read is reported when it changes rather than once a second
;; forever. `defonce` takes no docstring, hence the comment.
(defonce ^:private edn-validated
  (atom ::unread))

(defn- read-plotje-edn
  "Read plotje.edn from classpath or the current working directory.
   Returns nil if the file does not exist. Cached with 1-second TTL."
  []
  (let [{:keys [value timestamp]} @edn-cache
        now (System/currentTimeMillis)]
    (if (< (- now timestamp) 1000)
      value
      (let [from-cp (io/resource "plotje.edn")
            from-cwd (let [f (io/file "plotje.edn")]
                       (when (.exists f) f))
            source (or from-cp from-cwd)
            v (when source (edn/read-string (slurp source)))]
        (reset! edn-cache {:value v :timestamp now})
        (when (not= v @edn-validated)
          (reset! edn-validated v)
          (validate-config-keys! "plotje.edn" v))
        v))))

(def config-key-docs
  "Documentation metadata for configuration keys.
   Each entry maps a key to [category description]."
  {:width ["Layout" "Plot width"]
   :height ["Layout" "Plot height"]
   :margin ["Layout" "Space between the edge of each panel's drawing area and the range the scales place data values in, in every plot, with one panel or several"]
   :min-panel-size ["Layout" "Smallest width and height a panel is drawn at. A plot whose panels would be smaller reports an error naming the sizes; lower this for a sparkline-sized plot"]
   :legend-width ["Layout" "Width reserved for the legend column"]
   :legend-position ["Layout" "Legend placement -- :right, :bottom, :top, or :none"]
   :strip-labels ["Labels" "What a facet strip prints: :value (the default) for the category alone, or :both for the column's name and the category, as drv: f"]
   :theme ["Theme" "Nested map {:bg :grid :font-size} -- visual identity"]
   :label-font-size ["Typography" "Font size for axis labels"]
   :title-font-size ["Typography" "Font size for the plot title"]
   :strip-font-size ["Typography" "Font size for facet strip labels"]
   :legend-font-size ["Typography" "Font size for legend entries and numbers; a legend's title is one larger"]
   :point-radius ["Points" "Default point radius"]
   :point-opacity ["Points" "Default point opacity (0.0-1.0)"]
   :point-stroke ["Points" "Point border stroke color (\"none\" to disable)"]
   :point-stroke-width ["Points" "Point border stroke width"]
   :bar-opacity ["Bars & Lines" "Default bar fill opacity"]
   :line-width ["Bars & Lines" "Default line stroke width"]
   :grid-stroke-width ["Bars & Lines" "Grid line stroke width"]
   :rule-color ["Rules & Bands" "Stroke color a rule draws in where its layer names none"]
   :band-color ["Rules & Bands" "Fill color a band draws in where its layer names none"]
   :band-opacity ["Rules & Bands" "Fill opacity a band draws at where its layer names none"]
   :x-tick-spacing ["Ticks" "Target spacing, in drawing units, between ticks on the x axis"]
   :y-tick-spacing ["Ticks" "Target spacing, in drawing units, between ticks on the y axis"]
   :x-tick-angle ["Ticks" "Rotation angle for x-axis tick labels in degrees (0 = horizontal, -45 = common diagonal). A positive angle turns clockwise on screen, the opposite of ggplot2's element_text(angle =), so -45 here draws what angle = 45 draws there"]
   :y-tick-angle ["Ticks" "Rotation angle for y-axis tick labels in degrees (0 = horizontal, 90 or -90 = along the axis). A positive angle turns clockwise on screen, as :x-tick-angle does, so -90 reads from bottom to top"]
   :x-tick-label-pad ["Ticks" "Extra vertical space, in drawing units, reserved below panels for angled x-tick labels, added on top of :label-offset. When nil, computed from :x-tick-angle and the widest x-tick label, up to 30% of :height. When 0, no extra space is reserved and rotated labels may be clipped by the SVG boundary."]
   :bin-method ["Statistics" "Histogram bin count method (:sturges, :sqrt, :rice, :fd)"]
   :domain-padding ["Statistics" "Fractional padding added to numeric domains"]
   :label-offset ["Labels" "Offset of the axis labels from the axis"]
   :fit-text-domain ["Labels" "When true (the default), a numeric domain is widened so that text and label marks near its edge are drawn in full instead of being cut off at the panel boundary. A domain pinned with pj/scale is never widened"]
   :decimal-separator ["Labels" "String drawn in place of the decimal point of a number that measures, in the same text :thousands-separator groups (a comma, with a point for the thousands, gives the European 1.234,5). Numbers are formatted under Locale/ROOT, so the two separators are chosen here rather than inherited from the JVM's locale. nil (the default) leaves the point as a point"]
   :thousands-separator ["Labels" "String inserted between three-digit groups of a number that measures (a comma gives 462,389): numeric axis tick labels, text/label mark content, and the values a size or alpha legend prints. A number that names is left alone -- category names, colour and shape legend labels, facet strips, and a categorical axis whose categories happen to be numbers. nil (the default) leaves everything ungrouped"]
   :title-offset ["Labels" "Offset of the title from the top"]
   :strip-height ["Labels" "Height of facet strip label bars"]
   :validate ["Behavior" "When true, validate plans against Malli schema"]
   :strict ["Behavior" "When true, throw on unknown option keys instead of warning and stripping"]
   :default-color ["Behavior" "Fallback color when no color mapping is set"]
   :color-values ["Color" "The colours a categorical :color column is drawn in, as a palette name, a vector of colours, or a map from category to colour. The outermost scope of :values in a :color scale spec, so a spec written on a mapping or a layer wins over it"]
   :color-range ["Color" "The gradient a numeric :color column is read through -- :sequential, :diverging, a gradient name, a {:low :high} map (two stops, or three with :mid), or a function. The outermost scope of :range in a :color scale spec, so a spec written on a mapping or a layer wins over it"]
   :color-midpoint ["Color" "The value the middle of the :color gradient is drawn at, which centres a diverging gradient there rather than halfway along the data. The outermost scope of :midpoint in a :color scale spec"]
   :fill-range ["Color" "The gradient a numeric :fill column is read through, in the same forms as :color-range. The outermost scope of :range in a :fill scale spec"]
   :fill-midpoint ["Color" "The value the middle of the :fill gradient is drawn at. The outermost scope of :midpoint in a :fill scale spec"]
   :tooltip ["Interaction" "Enable hover tooltips (truthy value)"]
   :brush ["Interaction" "Enable drag-to-select brush (truthy value)"]
   :format ["Output" "Render format -- :svg (default)"]})

(def plot-option-docs
  "Documentation for plot-level option keys.
   These are accepted by pj/options, pj/plan, and pj/plot but are
   inherently per-plot (text content or nested config override).
   Each entry maps a key to [category description]."
  {:title ["Content" "Plot title string"]
   :subtitle ["Content" "Plot subtitle string"]
   :caption ["Content" "Plot caption string (bottom)"]
   :x-label ["Content" "X-axis title, overriding the inferred column name. The outermost scope of the same setting `:label` names in an `:x` scale spec, so a spec written on a mapping or a layer wins over it"]
   :y-label ["Content" "Y-axis title, overriding the inferred column name. The outermost scope of the same setting `:label` names in a `:y` scale spec, so a spec written on a mapping or a layer wins over it"]
   :color-label ["Content" "Color legend title, overriding the inferred column name. The outermost scope of the same setting `:label` names in a `:color` scale spec, so a spec written on a mapping or a layer wins over it. It also titles the legend of a mark drawn in a fill where `:fill-label` is not given, as the other fill settings fall back to their `:color` ones"]
   :fill-label ["Content" "Title of the legend of a mark drawn in a fill -- a tile reading `:fill` or a numeric `:color`, a 2D density or a 2D histogram -- overriding the inferred name. Read after a `:label` in a `:fill` or `:color` scale spec, and before `:color-label`, which is the order every fill setting is read in. A contour is coloured through `:color`, and so is a tile given a categorical `:color`; `:color-label` titles both legends"]
   :size-label ["Content" "Size legend title, overriding the inferred column name. The outermost scope of the same setting `:label` names in a `:size` scale spec, so a spec written on a mapping or a layer wins over it"]
   :alpha-label ["Content" "Alpha legend title, overriding the inferred column name. The outermost scope of the same setting `:label` names in an `:alpha` scale spec, so a spec written on a mapping or a layer wins over it"]
   :shape-label ["Content" "Shape legend title, overriding the inferred column name. The outermost scope of the same setting `:label` names in a `:shape` scale spec, so a spec written on a mapping or a layer wins over it"]
   :panel-width ["Layout" "Pin the panel width; the plot's :width is then worked out from it. On an arrangement or a facet over columns, a number pins every column's panels, and a vector one number per column, as in [300 100]"]
   :panel-height ["Layout" "Pin the panel height; the plot's :height is then worked out from it. On an arrangement or a facet over columns, a number pins every row's panels, and a vector one number per row, as in [100 300]"]
   :col-weights ["Layout" "The relative widths of the columns of panels of an arrangement or of a facet over columns: a vector with one positive number per column, so [3 1] draws the first column's panels three times as wide as the second's. The plot keeps its :width; the tick labels, strips and titles take their room first, and the weights share out the rest"]
   :row-weights ["Layout" "The relative heights of the rows of panels of an arrangement or of a facet over columns: a vector with one positive number per row, so [1 3] draws the second row's panels three times as tall as the first's. The plot keeps its :height; the tick labels, strips and titles take their room first, and the weights share out the rest"]
   :share-scales ["Layout" "The axes the panels of a facet, or the cells of an arrangement, share -- a set of axes (#{:x :y}, #{:x}, #{:y}, #{}), or a map from an axis to :same-column, :all, or groups of columns, as in {:y [[:hwy :cty]]}"]
   :config ["Config" "Nested config map merged into resolved config"]})

(def settings-options
  "Plot options whose value is a map of independent settings, combined
   key by key wherever two are given -- `{:theme {:bg ...}}` and
   `{:theme {:grid ...}}` give both. Every other option is one value,
   replaced whole: a `:share-scales` map says which axes are shared and
   an axis it leaves out is not, and a `:color-range` map is one
   gradient."
  #{:theme :config})

(defn- merge-settings [a b]
  (if (and (map? a) (map? b))
    (merge-with merge-settings a b)
    b))

(defn combine-options
  "Combine plot options given earlier, or further out, with `inner`:
   the inner value wins per key, and a `settings-options` map is
   combined key by key. `pj/options`, a composite's options reaching its
   cells, a pose arranged into cells, and the configuration chain
   (`config`) all combine with this."
  [outer inner]
  (reduce-kv (fn [acc k v]
               (assoc acc k (if (contains? settings-options k)
                              (merge-settings (get acc k) v)
                              v)))
             (or outer {})
             (or inner {})))

(defn config
  "Return the effective resolved configuration as a map.
   Combines, later winning: library defaults < plotje.edn < set-config!
   < *config*, with `combine-options` -- a `:theme` combines key by key,
   and every other key is replaced.
   Useful for inspecting which values are in effect."
  []
  (let [base @library-defaults
        from-edn (read-plotje-edn)
        from-atom @config-atom
        from-binding *config*]
    (cond-> base
      from-edn (combine-options from-edn)
      from-atom (combine-options from-atom)
      from-binding (combine-options from-binding))))

(defn- backfill-nil-theme-values
  "Replace any nil entries in the resolved theme with the library defaults.
   A user passing `{:theme {:bg nil}}` through `with-config`/plot-opts
   would otherwise see their nil merged on top of the default and reach
   renderers that call `hex->rgba`, causing NPEs. Backfilling keeps the
   baseline visible while still honoring non-nil overrides."
  [cfg]
  (let [default-theme (:theme @library-defaults)]
    (update cfg :theme
            (fn [t]
              (reduce-kv (fn [m k v] (if (nil? v) (assoc m k (get default-theme k)) m))
                         t
                         t)))))

(defn- config-strict?
  "Whether an unreadable configuration key throws rather than warns.

   Resolved without calling `config`, because `plotje.edn` is checked
   while `config` is building its answer and would recur."
  [m]
  (cond
    (contains? m :strict) (:strict m)
    (contains? *config* :strict) (:strict *config*)
    (contains? @config-atom :strict) (:strict @config-atom)
    :else (:strict @library-defaults)))

(def renamed-options
  "Options and configuration keys that were written under another name
   in an earlier release, the name they carry now, and what happens to
   a plot that still writes the old one.

   Without this an old name is reported as unrecognized, which reads as
   a typo: the writer looks for the misspelling and finds none, because
   the setting is there under another name. Naming the new key turns a
   dead end into a one-word edit.

   Each entry is `{:to <new key> :mode <:accept or :drop>}`.

   - `:accept` reads the old name as the new one, so the plot draws
     exactly as it did, and warns. For a setting that changes a
     picture this is the only safe mode: dropping `:nudge-x` moves a
     label back onto the mark it was written to clear, and the writer
     meets a wrong picture rather than a message.
   - `:drop` reports the old name and draws without the setting. Right
     for a key whose absence is visible on its own, or that nothing
     read by the time it was renamed.

   `:accept` entries stay through the 0.x line and are reconsidered at
   1.0, so a notebook written against an earlier release keeps drawing
   while it is migrated.

   Lives here rather than in `api` because a key can be written in two
   kinds of place -- an options map, checked by
   `api/warn-and-strip-unknown-opts`, and a configuration map, checked
   by `validate-config-keys!` below -- and a rename reported in only
   one of them sends half the writers looking for a typo. A
   configuration key's own home is the configuration path, so that is
   the half that must not be missed. Put the next rename here."
  {:annotation-stroke {:to :rule-color :mode :drop}
   :nudge-x {:to :dx :mode :accept}
   :nudge-y {:to :dy :mode :accept}})

(def retired-keys
  "Options and configuration keys a release retired with no one key to
   carry them on, and what to write instead. Reported where they are
   written, as configuration or as a plot option, and the plot draws
   without them -- nothing read them by the time they were retired.
   Beside `renamed-options`, for a key whose replacement is not a
   rename."
  {:panel-size "set :panel-width or :panel-height for the size of each panel, or :width and :height for the whole plot"
   :margin-multi "the margin of every plot, with one panel or several, is :margin"})

;; ---- Which axes cells share ----
;;
;; `:share-scales` is read by the composite path (`pose/shared-axis-groups`)
;; and by the facet plan (`plan/coordinate-facet-domains`). Both read it
;; through `share-scales-spec`, so a set and a map cannot come to mean
;; different things in the two.

(defn share-scales-spec
  "`:share-scales` in its full form: a map from an axis to which columns
   go together on that axis. Cells whose columns go together share the
   axis.

   - `:same-column` -- every column on its own: cells drawing the same
     column share.
   - a vector of groups, `[[:hwy :cty]]` -- the columns of a group go
     together; a column in no group stays on its own.
   - `:all` -- every column together: every cell shares.

   An axis the map leaves out is not shared. A set of axes, `#{:x :y}`,
   is the short form of `:same-column` on each. Nil stays nil: nothing
   was written."
  [v]
  (cond
    (nil? v) nil
    (map? v) v
    :else (zipmap v (repeat :same-column))))

(defn share-scales-axes
  "The axes `:share-scales` shares in some way, as a set; nil where
   nothing was written."
  [v]
  (when-some [spec (share-scales-spec v)]
    (set (keys spec))))

(defn check-share-scales!
  "Report a `:share-scales` value that is not a set of axes or a map
   from axis to `:same-column`, `:all` or a vector of groups of columns.
   Returns `v`."
  [caller v]
  (let [fail (fn [why]
               (throw (ex-info (str caller " :share-scales " why ", got "
                                    (pr-str v) ". Write a set of axes, as in"
                                    " #{:x :y}, or a map from an axis to"
                                    " :same-column, :all, or groups of columns,"
                                    " as in {:x :same-column :y [[:hwy :cty]]}.")
                               {:caller caller
                                :option :share-scales
                                :value v
                                :accepted #{:x :y}})))
        group? (fn [g] (and (sequential? g)
                            (< 1 (count g))
                            (every? #(or (keyword? %) (string? %)) g)))]
    (cond
      (map? v)
      (doseq [[axis how] v]
        (when-not (#{:x :y} axis)
          (fail "names an axis other than :x and :y"))
        (when-not (or (#{:same-column :all} how)
                      (and (sequential? how) (seq how) (every? group? how)))
          (fail (str "says " (pr-str how) " for " axis
                     ", which is not :same-column, :all, or a vector of"
                     " groups of two or more columns"))))

      (or (set? v) (sequential? v))
      (when-not (every? #{:x :y} v)
        (fail "must be a subset of #{:x :y}"))

      :else (fail "must be a set of axes or a map"))
    v))

(def retired-scales
  "The `:share-scales` value each value of the retired `:scales` option
   stands for. `:scales` named the axes left free; `:share-scales` names
   the axes shared.

   `:shared` stands for writing nothing. It was the default, and a
   specified `#{:x :y}` is not the same request: cells with data of
   their own share nothing by default, and share both axes under the
   set."
  {:shared nil
   :free-y #{:x}
   :free-x #{:y}
   :free #{}})

(defn renamed-to
  "The key `k` carries now, or nil if `k` was never renamed. One
   reader for both paths, so a message and a translation cannot
   disagree about what replaced a name."
  [k]
  (:to (renamed-options k)))

(defn rename-accepted?
  "Whether `k`'s rename is read rather than dropped -- see
   `renamed-options`."
  [k]
  (= :accept (:mode (renamed-options k))))

(defn apply-renames
  "Rewrite every `:accept`-mode old name in `m` to the key it carries
   now, and answer `[m renamed]` where `renamed` names the pairs that
   were rewritten, sorted, for the caller to report.

   A key already written under its new name wins: if a map carries
   both, the old one is dropped rather than overwriting the new, so
   adding the old name to a map that has the new one cannot change
   what the plot draws."
  [m]
  (if-not (map? m)
    [m nil]
    (let [pairs (keep (fn [k] (when (rename-accepted? k) [k (renamed-to k)]))
                      (keys m))]
      (if (empty? pairs)
        [m nil]
        [(reduce (fn [acc [from to]]
                   (cond-> (dissoc acc from)
                     (not (contains? m to)) (assoc to (get m from))))
                 m
                 pairs)
         (vec (sort-by first pairs))]))))

(defn renamed-key-message
  "The message for an old key read under the name it carries now, the
   same from every caller that reads one."
  [caller from to]
  (str caller ": " from " was renamed to " to
       ", and is read as " to " for now. Write " to "."))

(defn unknown-keys-message
  "The one message for keys a caller does not read, whether plot
   options, configuration or a `:theme`: the keys, a near spelling of
   an accepted key, a line per renamed or retired key, a line per other
   home the keys belong in, and the accepted keys.

   `noun` goes before the keys (\"configuration key(s): \"), or is nil.
   `home-of` names where a key belongs, as a phrase, or nil; renamed
   and retired keys are named here, from `renamed-options` and
   `retired-keys`, so every caller names them alike.

   Before this there were two builders, one for options and one for
   configuration, which agreed about the facts and differed in wording
   and layout: a rename read \"Renamed to :x: [:k]\" from `pj/options`
   and \":k was renamed to :x\" from `pj/with-config`."
  [caller noun unknown accepted home-of]
  (let [unknown (vec (sort-by str unknown))
        ;; `:xend` for `:x-end`, as ggplot2 spells it: a key that
        ;; differs from an accepted one only by hyphens, underscores and
        ;; case is named, so it need not be found in the list below.
        squash #(str/lower-case (str/replace (name %) #"[-_]" ""))
        by-squash (group-by squash (filter keyword? accepted))
        own-line (fn [k]
                   (if-let [to (renamed-to k)]
                     (str k " was renamed to " to)
                     (when-let [hint (retired-keys k)]
                       (str k " is retired: " hint))))
        near (for [k unknown
                   :when (and (keyword? k) (not (own-line k)))
                   :let [m (first (get by-squash (squash k)))]
                   :when m]
               (str "\n  Did you mean " m " for " k "?"))
        homes (->> unknown
                   (remove own-line)
                   (group-by #(when home-of (home-of %)))
                   (keep (fn [[home ks]] (when home (str home ": " (vec ks))))))
        lines (sort (concat (keep own-line unknown) homes))]
    (str caller " does not recognize " noun unknown "."
         (apply str near)
         (apply str (map #(str "\n  " %) lines))
         "\n  Accepted: " (vec (sort-by str accepted)))))

(defn report-unknown-keys!
  "Throw `msg` under `:strict`, otherwise print it as a warning."
  [msg data strict?]
  (if strict?
    (throw (ex-info (str msg
                         "\n  (Set :strict false in plotje.edn or via"
                         " with-config to downgrade to a warning.)")
                    data))
    (println (str "Warning: " msg))))

(defn validate-theme-keys!
  "Report keys in a `:theme` map that no part of Plotje reads, naming
   `where` the map was written. Warns, or throws when `strict?`. The
   accepted keys are the library default theme's. The map is returned
   unchanged: nothing reads the unknown keys either way."
  [where theme strict?]
  (when (map? theme)
    (let [accepted (set (keys (:theme @library-defaults)))
          unknown (vec (sort (remove accepted (keys theme))))]
      (when (seq unknown)
        (report-unknown-keys! (unknown-keys-message (str where " :theme") nil unknown accepted nil)
                              {:caller where :unknown unknown :accepted accepted}
                              strict?))))
  theme)

(defn validate-config-keys!
  "Report configuration keys Plotje does not read, naming `where` they
   were written. Warns, or throws under `:strict`.

   `pj/options` has always refused a key it does not read, and the
   configuration path did not. A key a release removed -- `:palette`,
   `:color-scale`, `:tick-spacing-x` -- written in `plotje.edn` or
   passed to `set-config!`, `with-config` or the `:config` option was
   merged into the resolved configuration, read by nothing, and drew
   the default without a word. Upgrading a project reverted its palette
   in silence.

   The key is left in the map rather than stripped: nothing reads it
   either way, and the resolved configuration is what `pj/config`
   reports, so removing entries there would hide what was written.

   A key whose rename is `:accept` is read as the key it carries now
   and warned about, so the configuration still takes effect. Returns
   the map with those keys rewritten, so it can sit in a threading
   position."
  [where m]
  (let [[m accepted-renames] (apply-renames m)]
    (doseq [[from to] accepted-renames]
      (let [msg (renamed-key-message where from to)]
        (if (config-strict? m)
          (throw (ex-info msg {:caller where :renamed from :to to}))
          (println (str "Warning: " msg)))))
    (when (map? m)
      (let [accepted (set (keys config-key-docs))
            unknown (remove accepted (keys m))]
        (when (seq unknown)
          (report-unknown-keys! (unknown-keys-message where "configuration key(s): "
                                                      unknown accepted nil)
                                {:caller where
                                 :unknown (vec (sort unknown))
                                 :accepted accepted}
                                (config-strict? m)))
        (validate-theme-keys! where (:theme m) (config-strict? m))))
    m))

(def ^:private flat-config-keys
  "Config keys that are forwarded as flat scalars from plot-opts to cfg.
   :theme is excluded (deep-merged separately) and :config is excluded
   (it's the nested escape hatch, not a config key itself)."
  (disj (set (keys config-key-docs)) :theme :config))

(defn resolve-config
  "Resolve config with plot options deep-merged on top of the precedence chain.
   Plot options have the highest priority. Any key from `config-key-docs`
   passed directly in plot-opts is forwarded to the resolved cfg. Nested
   maps (:theme) are merged recursively. The `:config` key is a deep-merge
   escape hatch for arbitrary overrides."
  [plot-opts]
  (let [cfg (config)]
    (-> (if (seq plot-opts)
          (let [;; Deep-merge the nested :config escape hatch first (lowest priority
                ;; among plot-opts, highest priority over the cfg chain).
                cfg (if-let [nested (:config plot-opts)]
                      (combine-options
                       cfg (validate-config-keys! "The :config option" nested))
                      cfg)
                ;; Deep-merge :theme (map value, not scalar)
                cfg (if-let [th (:theme plot-opts)]
                      (update cfg :theme kindly/deep-merge th)
                      cfg)]
            ;; Forward every flat config key the user passed.
            (reduce-kv (fn [m k v]
                         (if (and (contains? flat-config-keys k)
                                  (some? v))
                           (assoc m k v)
                           m))
                       cfg
                       plot-opts))
          cfg)
        backfill-nil-theme-values)))
