(ns scicloj.plotje.render.mark
  (:require [clojure.string :as str]
            [membrane.ui :as ui]
            [scicloj.plotje.render.dash :as dash]
            [scicloj.plotje.impl.coord :as coord]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.resolve :as resolve]
            [scicloj.plotje.impl.scale :as scale]
            [scicloj.plotje.impl.text :as text]
            [scicloj.plotje.layer-type :as layer-type]
            [fastmath.random :as rng]
            [tech.v3.datatype :as dtype]
            [tech.v3.datatype.functional :as dfn]
            [wadogo.scale :as ws]))

;; ---- Helpers ----

(defn maybe-dash
  "Wrap a stroked drawable in a stroke-dash pattern when `dash` is set
   (a `[dash gap ...]` vector); otherwise return it unchanged. Placed
   outside the stroke-width wrapper so both backends apply the dash."
  [dash drawable]
  (if dash
    (dash/with-stroke-dash dash drawable)
    drawable))

(defn orient-scales
  "Extract oriented scales from rendering context.
   For categorical marks that need band positioning, returns the
   categorical (band) scale and numeric scale, swapped when flipped.
   Flipped means either `:coord :flip` is in effect, or the panel's
   y-axis is itself a band scale (numerical x + categorical y).
   Returns {:flipped? :band-s :num-s}.

   Both scales come back raw, because `band-position` and the
   `:bandwidth` reads beside it need the scale object itself rather
   than what it answers. A mark scaling a *value* through either calls
   `scale/forward`, as `impl.coord` does, so that a number on a
   categorical axis is read as a place among its categories."
  [ctx]
  (let [sx (:sx ctx) sy (:sy ctx)
        coord-flipped? (= (:coord-type ctx) :flip)
        y-is-band? (boolean (try (ws/data sy :bandwidth) (catch Exception _ nil)))
        flipped? (or coord-flipped? y-is-band?)]
    {:flipped? flipped?
     :band-s (if flipped? sy sx)
     :num-s (if flipped? sx sy)}))

(defn arc-interpolate
  "Subdivide a line segment in pixel space through coord-px reprojection.
   Given two pixel-space endpoints (already in Cartesian panel coords),
   interpolates n intermediate points, projects each through coord-px,
   and returns a seq of [x y] pairs. Used for smooth wedge edges in polar."
  [coord-px px1 py1 px2 py2 n-seg]
  (mapv (fn [i]
          (let [t (/ (double i) (double n-seg))
                px (+ px1 (* t (- px2 px1)))
                py (+ py1 (* t (- py2 py1)))]
            (coord-px px py)))
        (range (inc n-seg))))

(defn bar-polygon
  "Compute polygon points for a rectangular bar, with arc interpolation
   when coord-px is provided (polar). In cartesian/flip, produces a
   simple 4-corner closed polygon.
   - coord-px: pixel-space reprojection fn, or nil for cartesian
   - flipped?: true when axes are swapped
   - cat-lo, cat-hi: pixel range along the categorical (band) axis
   - val-lo, val-hi: pixel range along the numeric (value) axis"
  [coord-px flipped? cat-lo cat-hi val-lo val-hi]
  (if (and coord-px (not flipped?))
    (let [arc-seg 20
          top (arc-interpolate coord-px cat-lo val-hi cat-hi val-hi arc-seg)
          bottom (arc-interpolate coord-px cat-hi val-lo cat-lo val-lo arc-seg)]
      (concat top bottom))
    (let [[x1 y1 x2 y2 x3 y3 x4 y4]
          (if flipped?
            [val-lo cat-lo val-hi cat-lo val-hi cat-hi val-lo cat-hi]
            [cat-lo val-lo cat-hi val-lo cat-hi val-hi cat-lo val-hi])]
      [[x1 y1] [x2 y2] [x3 y3] [x4 y4] [x1 y1]])))

(defn- band-extent
  "The two ends of the band a mark occupies, in drawing units.

   A category has a band of its own and the scale reports it. A number
   is a place among the categories, and the band around a place is the
   one place wide centred on it -- half a place either side, put
   through the scale -- which is the same extent a bar written at a
   place already spans.

   The scale's own `rstart` and `rend` stay the source for a category
   even though the place arithmetic reproduces them. The two are the
   same distance and not the same double: on three categories over
   `[10.0 547.5]`, category A starts at `10.0` and half a place before
   place 1 is `9.999999999999986`. Routing a category through the
   place arithmetic would move every drawn band in the last bit."
  [band-s v]
  (if (number? v)
    [(scale/forward band-s (- (double v) 0.5))
     (scale/forward band-s (+ (double v) 0.5))]
    (let [{:keys [rstart rend]} (band-s v true)]
      [rstart rend])))

(defn band-position
  "Where one dodged group sits inside a categorical band, in drawing
   units. Returns `{:lo :hi :mid :sub-bw}` for that sub-band.

   `category` is a category the scale carries, or a number, which is a
   place among the categories counted from one.

   The first group is placed at the start of the band as a reader meets
   it: leftmost on a categorical x axis, topmost on a categorical y
   axis. Those are opposite directions in drawing units -- an x band
   scale runs left to right, and a y band scale places its first
   category at the foot of the panel, so its bandwidth is negative --
   and the index is counted from the far end in that second case.
   Without it a horizontal dodge drew its groups bottom-up while the
   legend listed them top-down, so matching one against the other meant
   reading them in opposite directions.

   - band-s: wadogo band scale
   - category: category value to look up
   - group-idx: index of this group within n-groups
   - n-groups: total number of dodge groups
   - frac: fraction of band width to use (e.g. 0.8)"
  [band-s category group-idx n-groups frac]
  (let [bw (ws/data band-s :bandwidth)
        n (max 1 n-groups)
        idx (if (neg? bw) (- n 1 group-idx) group-idx)
        [band-start band-end] (band-extent band-s category)
        band-mid (/ (+ band-start band-end) 2.0)
        sub-bw (/ (* bw frac) n)
        group-start (- band-mid (/ (* n sub-bw) 2.0))
        lo (+ group-start (* idx sub-bw))
        hi (+ lo sub-bw)]
    {:lo lo :hi hi :mid (/ (+ lo hi) 2.0) :sub-bw sub-bw}))

(defn numeric-baseline
  "The value in data space that a mark drawn from a baseline measures
   from -- the foot of a bar, the closing edge of an area, the bottom of
   a lollipop stem.

   Zero on a linear axis, where `plan/compute-global-y-domain` has
   already pulled the domain out to cover it. A log axis has no reading
   for zero, so the baseline is the panel's own smallest value and the
   mark rests on the axis rather than being drawn from an infinity.

   One function because five marks ask one question. `:area` and
   `:lollipop` each answered it with a literal zero, so on a log value
   axis `sy` of that zero was `-Infinity`: it reached the SVG as the
   word `Infinity` inside a coordinate, Java2D clipped it without a
   word, and Skia refused the drawing. An area drew a bowtie and a
   lollipop lost every stem, on data with no zero in it at all.

   `flipped?` says which axis carries the value: x on a horizontal
   chart, y otherwise. Marks that read the band and value scales get it
   from `orient-scales`. Marks that read `coord-fn` get it from the
   coord, since `:flip` swaps the domains and passes the baseline
   through `sx` -- passing false there closed a flipped area at the
   column's minimum instead of at zero."
  [ctx flipped?]
  (max 0.0 (double (if flipped?
                     (:x-domain-min ctx 0)
                     (:y-domain-min ctx 0)))))

(defn- closed-path
  "A filled polygon through `pts`, closed by repeating the first point."
  [pts]
  (ui/with-style ::ui/style-fill
    (apply ui/path (conj (vec pts) (first pts)))))

(defn- plus-points
  "Vertices of a plus sign centered on (cx, cy), with arms reaching
   `arm` from the center and `t` as the arm's half-thickness."
  [cx cy arm t]
  [[(- cx t) (- cy arm)] [(+ cx t) (- cy arm)]
   [(+ cx t) (- cy t)]   [(+ cx arm) (- cy t)]
   [(+ cx arm) (+ cy t)] [(+ cx t) (+ cy t)]
   [(+ cx t) (+ cy arm)] [(- cx t) (+ cy arm)]
   [(- cx t) (+ cy t)]   [(- cx arm) (+ cy t)]
   [(- cx arm) (- cy t)] [(- cx t) (- cy t)]])

(defn- rotate-45
  "Rotate `pts` a half-quarter turn about (cx, cy). Turns a plus into
   an x."
  [cx cy pts]
  (let [k (/ (Math/sqrt 2.0) 2.0)]
    (mapv (fn [[x y]]
            (let [dx (- x cx)
                  dy (- y cy)]
              [(+ cx (* k (- dx dy)))
               (+ cy (* k (+ dx dy)))]))
          pts)))

(defn- open-stroke-width
  "How thick to draw an unfilled symbol's outline, for a symbol of
   radius `r`.

   Proportional so the ring stays visible when `:size` scales a point
   down and does not swell into a disc when it scales one up, with a
   floor so the smallest points keep a drawable line. At the default
   radius of 3 this is one drawing unit."
  [r]
  (max 1.0 (* 0.28 (double r))))

(defn draw-shape
  "Draw a shape symbol on a 2r-by-2r box whose top-left corner is the
   origin. Public so the legend renderer draws the same symbol the
   marks do.

   `nil` means no symbol was named and draws a circle, which is what
   every point mark without a `:shape` gets. A symbol this cannot draw
   is reported. The two used to be one answer -- anything unrecognized
   drew a circle -- so a caller outside the library got a circle where
   the pose boundary would have refused the same symbol by name.

   `:circle-open` is drawn as an outline rather than a disc, so
   overlapping points stay countable -- each ring shows through the
   ones on top of it, where filled discs merge into one blob. Requested
   on the issue tracker (#46). It is inset by half its own stroke width
   so it covers the same 2r-by-2r box a filled circle does: a stroke
   straddles the path it is drawn on, so a ring drawn at radius r would
   otherwise reach r plus half the stroke and read as the larger
   symbol. It is deliberately not in the default palette
   (`defaults/shape-palette`), which would change which symbol every
   existing plot gives each category."
  [shape-kw r]
  (let [d (* 2 r)]
    (case shape-kw
      :circle-open (let [w (open-stroke-width r)]
                     (ui/translate
                      (* 0.5 w) (* 0.5 w)
                      (ui/with-style ::ui/style-stroke
                        (ui/with-stroke-width w
                          (ui/rounded-rectangle (- d w) (- d w)
                                                (- r (* 0.5 w)))))))
      :square (ui/with-style ::ui/style-fill
                (ui/rounded-rectangle d d 0))
      :triangle (let [h (* r 1.73)] ;; equilateral triangle height
                  (ui/with-style ::ui/style-fill
                    (ui/path [r 0] [(+ r r) h] [(- r r) h] [r 0])))
      :triangle-down (let [h (* r 1.73)]
                       (ui/with-style ::ui/style-fill
                         (ui/path [0 (- d h)] [d (- d h)] [r d] [0 (- d h)])))
      :diamond (ui/with-style ::ui/style-fill
                 (ui/path [r 0] [d r] [r d] [0 r] [r 0]))
      :plus (closed-path (plus-points r r r (* 0.32 r)))
      :cross (closed-path (rotate-45 r r (plus-points r r r (* 0.32 r))))
      (nil :circle) (ui/with-style ::ui/style-fill
                      (ui/rounded-rectangle d d r))
      ;; The symbol being refused is left out of the list, which is
      ;; built from what may be written rather than from this `case`.
      ;; The two agree for every symbol the library ships, and a
      ;; sentence that named the refused symbol among the drawable ones
      ;; would be nonsense the moment they did not.
      (throw (ex-info (str "Cannot draw the shape " (pr-str shape-kw)
                           ". Plotje draws "
                           (str/join ", " (map pr-str (remove #{shape-kw}
                                                              (defaults/drawable-shapes))))
                           ".")
                      {:shape shape-kw
                       :drawable (defaults/drawable-shapes)})))))

(defn- fmt-val
  "Format a value for tooltip display."
  [v]
  (cond
    (float? v) (defaults/fmt-root "%.4g" (double v))
    (double? v) (defaults/fmt-root "%.4g" (double v))
    :else (str v)))

(defn- make-tooltip
  "Build a tooltip text string from context and point data."
  [ctx x-val y-val color-label]
  (let [{:keys [x-col-name y-col-name]} ctx
        parts (cond-> [(str x-col-name ": " (fmt-val x-val))
                       (str y-col-name ": " (fmt-val y-val))]
                color-label (conj (str "color: " color-label)))]
    (str/join ", " parts)))

(defn tooltip-value
  "What one mark says on hover.

   A `:tooltip` mapping is the writer's own answer and wins: a column
   gives one string per row, a written value gives the same string for
   every mark of the layer. Formatting a tooltip is formatting a
   column, which the data language already does better than a plotting
   option could -- a currency sign, a thousands separator, `1.7M`, a
   value from a column the layer does not draw.

   Where nothing was mapped, `built-in` is called to describe the mark
   from what its layer read.

   The value is returned as the writer wrote it -- a string, or a
   hiccup vector for a tooltip with markup in it. Which of the two it
   is decides how the writer carries it to the page, so the decision is
   made once, there, rather than by every mark.

   Returns nil when the layer draws no tooltip at all, which is what
   leaves the attribute off the element."
  [group layer i built-in]
  (let [tooltips (:tooltips group)
        fixed (:fixed-tooltip layer)
        keep-shape (fn [v] (if (vector? v) v (str v)))]
    (cond
      tooltips (let [v (nth tooltips i nil)] (when (some? v) (keep-shape v)))
      (some? fixed) (keep-shape fixed)
      :else (built-in))))

(defn- fmt-temporal-val
  "Format a temporalized x value (epoch-ms) as a date string."
  [v]
  (try
    ;; The same two steps the axis labels take, so a tooltip and a tick
    ;; cannot spell one instant two ways.
    (-> v resolve/epoch-ms->local-date-time resolve/format-local-date-time)
    (catch Exception _ (fmt-val v))))

(defn- make-interval-tooltip
  "Build a tooltip for a horizontal interval bar -- shows the lane (y),
   the start, the end, and the optional color label. When the x-axis is
   temporal, x-start and x-end are formatted as date strings rather than
   raw epoch-ms doubles."
  [ctx x-temporal? y-cat x-start x-end color-label]
  (let [{:keys [x-col-name y-col-name]} ctx
        fmt-x (if x-temporal? fmt-temporal-val fmt-val)
        ;; The one non-ASCII character in src, and it stays. The ASCII
        ;; rule keeps source prose grep-friendly; this arrow is text a
        ;; reader sees in a browser, where the glyph is what belongs.
        ;; A sweep replaced it with "->" once, which changed rendered
        ;; output rather than a comment.
        parts (cond-> [(str y-col-name ": " (str y-cat))
                       (str x-col-name ": " (fmt-x x-start) " → " (fmt-x x-end))]
                color-label (conj (str "color: " color-label)))]
    (str/join ", " parts)))

;; ---- layer->membrane multimethod ----
;; layer->membrane takes plan layer descriptors (data-space geometry,
;; resolved colors) and renders them as membrane drawable primitives.

(defmulti layer->membrane
  "Convert a plan layer into membrane drawable primitives.
   `layer` is a plan layer map with data-space geometry and resolved colors.
   `ctx` contains :coord-fn, :sx, :sy, :coord-type.
   Dispatches on (:mark layer)."
  (fn [layer ctx] (:mark layer)))

;; ---- Doc defmethods ----
(defmethod layer->membrane [:point :doc] [_ _] "Translated colored rounded-rectangles")
(defmethod layer->membrane [:bar :doc] [_ _] "Filled polygons (histogram bars)")
(defmethod layer->membrane [:line :doc] [_ _] "Stroked polylines")
(defmethod layer->membrane [:rect :doc] [_ _] "Filled polygons (categorical/value bars)")
(defmethod layer->membrane [:text :doc] [_ _] "Translated text labels, on a rounded background box when one is asked for")
(defmethod layer->membrane [:area :doc] [_ _] "Closed filled polygons with baseline")
(defmethod layer->membrane [:boxplot :doc] [_ _] "Box + whiskers + median line + outlier points")
(defmethod layer->membrane [:violin :doc] [_ _] "Mirrored filled density polygon")
(defmethod layer->membrane [:errorbar :doc] [_ _] "Vertical lines with caps")
(defmethod layer->membrane [:lollipop :doc] [_ _] "Stems with dots at category positions")
(defmethod layer->membrane [:tile :doc] [_ _] "Translated colored rectangles (heatmap cells)")
(defmethod layer->membrane [:ridgeline :doc] [_ _] "Overlapping filled density curves")
(defmethod layer->membrane [:rug :doc] [_ _] "Short stroked tick marks at axis margins")
(defmethod layer->membrane [:interval-h :doc] [_ _] "Filled rectangles spanning x to x-end at categorical y")
(defmethod layer->membrane [:segment :doc] [_ _] "Straight lines from (x, y) to (x-end, y-end), with optional arrow heads")
(defmethod layer->membrane [:step :doc] [_ _] "Stroked step polylines")
(defmethod layer->membrane [:pointrange :doc] [_ _] "Point at mean + vertical SE line")
(defmethod layer->membrane [:contour :doc] [_ _] "Stroked iso-density polylines")
(defmethod layer->membrane [:rule-h :doc] [_ _] "One stroked line across the panel at a written y")
(defmethod layer->membrane [:rule-v :doc] [_ _] "One stroked line down the panel at a written x")
(defmethod layer->membrane [:band-h :doc] [_ _] "One filled rectangle across the panel between two written y values")
(defmethod layer->membrane [:band-v :doc] [_ _] "One filled rectangle down the panel between two written x values")
(defmethod layer->membrane [:default :doc] [_ _] "Generic layer fallback")

;; ---- Clip region ----

(defmulti mark-clip-region
  "Names the panel region a mark's geometry is clipped to -- bounded so
   it cannot paint outside the region. The panel renderer resolves the
   name to a rectangle and clips the mark to it. Two regions exist:

   - :drawing-area (the default) -- the grey panel background. The
     right choice for data marks: geometry past the domain is hidden
     at the plotting edge, and nothing spills into the axis margin (the
     band around the plot where ticks and labels sit).
   - :panel-box -- the wider panel rectangle, including that margin.
     For marks that draw in the margin on purpose (rug ticks), so they
     are not cut off at the drawing-area edge.

   This keeps the clip decision with each mark rather than hardcoded
   in the panel renderer. An extension whose mark draws in the margin
   registers (defmethod mark-clip-region :my-mark [_] :panel-box).
   Dispatches on the mark keyword."
  (fn [mark] mark))

(defmethod mark-clip-region :default [_] :drawing-area)
(defmethod mark-clip-region :rug [_] :panel-box)

;; ---- Jitter ----

(defn- jitterer
  "How a layer's `:jitter` moves its marks: a function of a group that
   returns a function of a mark's data values and its drawn place,
   `[x y px py]`, giving the place to draw it.

   The point and the text marks call this one function, and seed one
   random sequence per group from the group's colour, so a label
   written with the same `:jitter` over the same rows as its points
   moves with them.

   `true` and a number (`stat/resolve-jitter`) move along each axis
   drawn with bands, by a third of the band for `true` or by the number
   in drawing units; with no band on the panel they move along both,
   by 5 for `true`. A map, resolved, moves only the aesthetics it
   names: a band reach is a fraction of the step between categories,
   on whichever side `:coord :flip` draws that aesthetic; a data reach
   moves the value itself, through a log10 step on a log axis, and the
   mark is drawn at the moved value. Each reach is the most a mark
   moves either way, uniformly."
  [jitter ctx]
  (let [{:keys [coord-fn sx sy]} ctx
        x-bandwidth (try (ws/data sx :bandwidth) (catch Exception _ nil))
        y-bandwidth (try (ws/data sy :bandwidth) (catch Exception _ nil))
        flip? (= :flip (:coord-type ctx))
        spread (fn [rng reach] (* (double reach) (- (* 2.0 (rng/drandom rng)) 1.0)))]
    (cond
      (or (not jitter) (and (map? jitter) (empty? jitter)))
      nil

      (map? jitter)
      (let [;; The drawn scale and side of each aesthetic.
            drawn {:x (if flip? [sy :vertical] [sx :horizontal])
                   :y (if flip? [sx :horizontal] [sy :vertical])}
            band-reach (fn [aes {:keys [band band-third]}]
                         (let [[s _] (drawn aes)
                               data (try (ws/data s) (catch Exception _ nil))]
                           (when data
                             (if band-third
                               (/ (Math/abs (double (:bandwidth data))) 3.0)
                               (* (double band) (Math/abs (double (:step data))))))))
            moved (fn [v d log?]
                    (if log? (* (double v) (Math/pow 10.0 d)) (+ (double v) d)))]
        (fn [group]
          (let [rng (rng/rng :jdk (hash (:color group)))]
            (fn [x y px py]
              (let [draws (into {}
                                (for [aes [:x :y]
                                      :let [spec (get jitter aes)]
                                      :when spec]
                                  [aes [spec (spread rng 1.0)]]))
                    ;; Values moved in data units, drawn where they land.
                    x' (if-let [[{:keys [data log?]} u] (draws :x)]
                         (if data (moved x (* data u) log?) x)
                         x)
                    y' (if-let [[{:keys [data log?]} u] (draws :y)]
                         (if data (moved y (* data u) log?) y)
                         y)
                    [px py] (if (and (identical? x x') (identical? y y'))
                              [px py]
                              (let [[ax ay] (coord-fn x y)
                                    [bx by] (coord-fn x' y')]
                                [(+ (double px) (- (double bx) (double ax)))
                                 (+ (double py) (- (double by) (double ay)))]))]
                ;; Categories moved along their bands, in drawing units.
                (reduce (fn [[px py] aes]
                          (if-let [[spec u] (draws aes)]
                            (if (:data spec)
                              [px py]
                              (let [d (* u (double (or (band-reach aes spec) 0.0)))]
                                (if (= :horizontal (second (drawn aes)))
                                  [(+ (double px) d) py]
                                  [px (+ (double py) d)])))
                            [px py]))
                        [px py]
                        [:x :y]))))))

      :else
      (let [amount (fn [bandwidth]
                     (cond (number? jitter) (double jitter)
                           ;; The vertical scale's range runs downward, so
                           ;; its bandwidth is negative.
                           bandwidth (/ (Math/abs (double bandwidth)) 3.0)
                           :else 5.0))
            any-band? (or x-bandwidth y-bandwidth)
            ;; Along each drawn axis with bands only, never along a value
            ;; axis, where it would draw the mark off its value; with no
            ;; band on the panel, along both.
            jitter-x (if (or x-bandwidth (not any-band?)) (amount x-bandwidth) 0.0)
            jitter-y (if (or y-bandwidth (not any-band?)) (amount y-bandwidth) 0.0)]
        (when (or (pos? jitter-x) (pos? jitter-y))
          (fn [group]
            (let [rng (rng/rng :jdk (hash (:color group)))]
              (fn [_ _ px py]
                [(if (pos? jitter-x) (+ (double px) (spread rng jitter-x)) px)
                 (if (pos? jitter-y) (+ (double py) (spread rng jitter-y)) py)]))))))))

;; ---- Point ----

(defmethod layer->membrane :point [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [coord-fn tooltip sx sy]} ctx
        {:keys [opacity radius jitter stroke stroke-width]
         layer-shape :shape} style
        stroke-rgba (when stroke (defaults/hex->rgba stroke))
        stroke-w (when stroke (or stroke-width 1))
        ;; `sx` is the drawn horizontal scale, so a band on it is a
        ;; categorical axis as drawn.
        x-bandwidth (try (ws/data sx :bandwidth) (catch Exception _ nil))
        jitter-for (jitterer jitter ctx)
        ;; Dodge support: when dodge-ctx present and x is categorical band scale
        {:keys [n-groups]} (:dodge-ctx layer)
        dodge? (and n-groups x-bandwidth)
        ;; The same function the size and alpha legends are built from,
        ;; so the mark drawn beside a value in the legend is the size a
        ;; mark of that value is drawn at on the panel.
        ;; A column told not to scale holds radii and opacities already.
        ;; The public function an extension mark calls for the same
        ;; purpose, so the built-in point mark and an extension read one
        ;; implementation and cannot drift from the legend or from each
        ;; other.
        size-scale (layer-type/aesthetic-magnitude-fn layer :size (keep :sizes groups))
        alpha-scale (layer-type/aesthetic-magnitude-fn layer :alpha (keep :alphas groups))
        ;; The category-to-symbol assignment is decided at plan time so
        ;; the legend and the marks show the same symbol for a category.
        shape-map (:shape-map layer)]
    (vec
     (for [{:keys [color colors xs ys sizes alphas shapes row-indices label dodge-idx] :as group} groups
           :let [jitter-at (when jitter-for (jitter-for group))]
           i (range (clojure.core/count xs))
           :let [[px py] (coord-fn (xs i) (ys i))
                 ;; For dodged points on categorical axis, override px
                 px (if dodge?
                      (:mid (band-position sx (xs i) (or dodge-idx 0) n-groups 0.8))
                      px)
                 [px py] (if jitter-at
                           (jitter-at (xs i) (ys i) px py)
                           [px py])
                 pt-r (if sizes (size-scale (sizes i)) radius)
                 pt-alpha (if alphas (alpha-scale (alphas i)) (or opacity 1.0))
                 ;; A per-row shape column wins; failing that the
                 ;; layer's own symbol, which defaults to a circle.
                 pt-shape (if shapes
                            (get shape-map (shapes i) :circle)
                            (or layer-shape :circle))
                 [cr cg cb _] (if colors (colors i) color)]]
       (-> (ui/translate (- (double px) pt-r) (- (double py) pt-r)
                         [(ui/with-color [cr cg cb pt-alpha]
                            (draw-shape pt-shape pt-r))
                          (when stroke-rgba
                            (let [d (* 2 pt-r)]
                              (ui/with-color stroke-rgba
                                (ui/with-stroke-width stroke-w
                                  (ui/with-style ::ui/style-stroke
                                    (ui/rounded-rectangle d d pt-r))))))])
           (cond-> row-indices (assoc :row-idx (row-indices i))
                   tooltip (as-> $ (if-let [t (tooltip-value
                                               group layer i
                                               #(make-tooltip ctx (xs i) (ys i) label))]
                                     (assoc $ :tooltip t)
                                     $))))))))

;; ---- Text ----

(defn- text-font
  "Membrane Font for a text or label mark. `ui/font` takes only a name and a
   size, so weight and slant are assoc'd onto the record it returns: the
   Java2D backend reads :weight :bold and :slant :italic (see
   membrane.java2d/get-java-font) and the SVG backend maps them to the
   font-weight and font-style attributes."
  [fsize font-weight font-style]
  (cond-> (ui/font nil fsize)
    (= :bold font-weight) (assoc :weight :bold)
    (= :italic font-style) (assoc :slant :italic)))

(defn- text-box
  "The two drawables behind a text mark carrying a `:box`: a white panel and
   its border. Sized from the text's estimated extent plus padding, and
   placed relative to the already-anchored text origin."
  [text-w fsize radius op pad-x pad-y]
  [(ui/translate (- pad-x) (- pad-y)
                 (ui/with-color [1.0 1.0 1.0 (* 0.85 op)]
                   (ui/with-style ::ui/style-fill
                     (ui/rounded-rectangle (+ text-w (* 2 pad-x))
                                           (+ fsize (* 2 pad-y)) radius))))
   ;; The border must say ::ui/style-stroke: a bare ui/rectangle paints
   ;; filled in both backends, so this rect used to cover the white box in
   ;; flat grey instead of outlining it.
   (ui/translate (- pad-x) (- pad-y)
                 (ui/with-color [0.7 0.7 0.7 (* 0.5 op)]
                   (ui/with-style ::ui/style-stroke
                     (ui/rounded-rectangle (+ text-w (* 2 pad-x))
                                           (+ fsize (* 2 pad-y)) radius))))])

(defmethod layer->membrane :text [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [coord-fn]} ctx
        {:keys [font-size opacity align-x align-y font-weight font-style box jitter]} style
        fsize (or font-size 10)
        op (or opacity 1.0)
        font (text-font fsize font-weight font-style)
        radius (double (or (:corner-radius box) 3.0))
        pad-x text/box-pad-x
        pad-y text/box-pad-y
        ;; A label naming a dodged bar has to sit over that bar rather than at
        ;; the band centre, so it takes its band-axis position from the same
        ;; band-position the bar marks use, on the same dodge context. The
        ;; convention the bar renderers set holds here too: :xs carries the
        ;; category, :ys the value.
        {:keys [flipped? band-s]} (orient-scales ctx)
        {:keys [n-groups]} (:dodge-ctx layer)
        dodge? (boolean (and n-groups
                             (try (ws/data band-s :bandwidth)
                                  (catch Exception _ nil))))
        ;; Where bars or areas rest on a zero end of the value axis --
        ;; which the text fit leaves in place (`plan/fit-domain`, reading
        ;; the same `text/baseline-marks`) -- a label on the bars' side of
        ;; zero whose drawn box, offsets included, would reach past that
        ;; edge is moved onto the drawing area, so the label on a short
        ;; bar sits on the baseline rather than being cut off. Not a label
        ;; placed in drawing units, and not under polar coordinates,
        ;; where zero on the radius is the centre.
        coord-flip? (= :flip (:coord-type ctx))
        keep? (and (:baseline? ctx)
                   (not= :polar (:coord-type ctx))
                   (contains? #{nil :data} (:in layer))
                   (not (:x-drawn? layer))
                   (not (:y-drawn? layer)))
        zero-start? (and keep?
                         (zero? (double (if flipped?
                                          (:x-domain-min ctx 1)
                                          (:y-domain-min ctx 1)))))
        zero-end? (and keep?
                       (let [mx (if flipped? (:x-domain-max ctx) (:y-domain-max ctx))]
                         (and (number? mx) (zero? (double mx)))))
        off-x (double (or (:offset-x layer) 0))
        off-y (double (or (:offset-y layer) 0))
        value-of (fn [x y] (if (and flipped? (not coord-flip?)) x y))
        zero-fn (or (:panel-coord-fn ctx) coord-fn)
        at-zero (fn [x y] (if (and flipped? (not coord-flip?))
                            (zero-fn 0.0 y)
                            (zero-fn x 0.0)))
        jitter-for (jitterer jitter ctx)]
    (vec
     (for [{:keys [color colors xs ys labels dodge-idx] :as group} groups
           :let [jitter-at (when jitter-for (jitter-for group))]
           i (range (count xs))
           :let [[px py] (coord-fn (xs i) (ys i))
                 ;; The category is on `:y` when the categories are drawn
                 ;; down the side without `(pj/coord :flip)`.
                 [px py] (if dodge?
                           (let [category (if (and flipped? (not coord-flip?)) (ys i) (xs i))
                                 mid (:mid (band-position band-s category
                                                          (or dodge-idx 0)
                                                          n-groups 0.8))]
                             (if flipped? [px mid] [mid py]))
                           [px py])
                 [px py] (if jitter-at
                           (jitter-at (xs i) (ys i) px py)
                           [px py])
                 label (if labels (labels i) "")
                 [left right top bottom] (text/extent style label)
                 v (value-of (xs i) (ys i))
                 [px py] (cond
                           (and zero-start? (number? v) (>= (double v) 0.0))
                           (let [[zx zy] (at-zero (xs i) (ys i))]
                             (if flipped?
                               [(max (double px) (- (double zx) (double left) off-x)) py]
                               [px (min (double py) (- (double zy) (double bottom) off-y))]))
                           (and zero-end? (number? v) (<= (double v) 0.0))
                           (let [[zx zy] (at-zero (xs i) (ys i))]
                             (if flipped?
                               [(min (double px) (- (double zx) (double right) off-x)) py]
                               [px (max (double py) (- (double zy) (double top) off-y))]))
                           :else [px py])
                 [cr cg cb _] (if colors (colors i) color)
                 text-w (text/text-width fsize label)
                 [dx dy] (text/anchor-offset align-x align-y text-w fsize)
                 glyphs (ui/with-color [cr cg cb op] (ui/label label font))]]
       (ui/translate (+ (double px) dx) (+ (double py) dy)
                     (if box
                       (conj (text-box text-w fsize radius op pad-x pad-y) glyphs)
                       glyphs))))))

(defn- in-drawn-x-order
  "The `[x y]` pairs of a group in the order their `:x` is drawn along
   its axis. Sorted after projection, so a categorical `:x` keeps the
   order of its band, as the axis draws it; `:x` is drawn vertically
   under `:coord :flip`, horizontally otherwise. Sorting the data values
   instead put category names in dictionary order while the axis drew
   them in data order. The line, the step and the area are joined in
   this one order."
  [ctx xs ys]
  (let [coord-fn (:coord-fn ctx)
        along (if (= :flip (:coord-type ctx)) second first)]
    (sort-by (fn [[x y]] (along (coord-fn x y))) (map vector xs ys))))

;; ---- Area ----

(defn- area-outline
  "Optional stroked polyline over an area's top curve (opt-in via :stroke).
   Strokes only the curve, not the baseline -- like ggplot outline.type
   \"upper\" and the requested fill+outline look. Returns nil when no
   :stroke-color is set."
  [style top-pts]
  (let [{:keys [stroke-color stroke-width dash]} style]
    (when (and stroke-color (>= (count top-pts) 2))
      (let [[sr sg sb sa] stroke-color]
        (maybe-dash dash
                    (ui/with-color [sr sg sb (or sa 1.0)]
                      (ui/with-stroke-width (or stroke-width 2)
                        (ui/with-style ::ui/style-stroke
                          (apply ui/path top-pts)))))))))

(defmethod layer->membrane :area [layer ctx]
  (let [{:keys [style groups position]} layer
        {:keys [coord-fn]} ctx
        {:keys [opacity]} style
        ;; The baseline is passed to `coord-fn` as its second argument,
        ;; and under `:coord :flip` that argument is scaled by `sx` --
        ;; `make-coord :flip` is `(fn [dx dy] [(sx dy) (sy dx)])`. The
        ;; plan has already swapped the domains for a flip, so the value
        ;; axis is x there, and reading the y domain gave the column's
        ;; minimum instead: a density closed at 4.12 on a 0-to-0.42
        ;; scale ran about ten panel widths wide.
        baseline (or (:baseline layer) (numeric-baseline ctx (= :flip (:coord-type ctx))))]
    (if (and (#{:stack :fill} position) (some :y0s groups))
      ;; Stacked: use pre-computed y0s from position/apply-positions
      (vec
       (mapcat
        (fn [{:keys [color xs ys y0s]}]
          (let [top-pts (map (fn [x y] (coord-fn x y)) xs ys)
                base-pts (reverse (map (fn [x y0] (coord-fn x y0)) xs y0s))
                all-pts (concat top-pts base-pts)
                [cr cg cb _] color]
            (keep identity
                  [(ui/with-color [cr cg cb (or opacity 0.5)]
                     (ui/with-style ::ui/style-fill
                       (apply ui/path all-pts)))
                   (area-outline style top-pts)])))
        groups))
      ;; Non-stacked: each group is closed at the numeric baseline
      (vec
       (mapcat
        (fn [{:keys [color xs ys]}]
          (let [sorted (in-drawn-x-order ctx xs ys)
                top-pts (map (fn [[x y]] (coord-fn x y)) sorted)
                x-first (ffirst sorted)
                x-last (first (last sorted))
                [bx-right by-right] (coord-fn x-last baseline)
                [bx-left by-left] (coord-fn x-first baseline)
                all-pts (concat top-pts [[bx-right by-right] [bx-left by-left]])
                [cr cg cb _] color]
            (keep identity
                  [(ui/with-color [cr cg cb (or opacity 0.5)]
                     (ui/with-style ::ui/style-fill
                       (apply ui/path all-pts)))
                   (area-outline style top-pts)])))
        groups)))))

;; ---- Errorbar ----

(defmethod layer->membrane :errorbar [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [coord-fn sx sy]} ctx
        {:keys [flipped?]} (orient-scales ctx)
        {:keys [stroke-width cap-width opacity]} style
        sw (or stroke-width 1.5)
        op (or opacity 1.0)
        cap-hw (/ (or cap-width 6) 2.0)
        ;; Dodge support: when dodge-ctx is present, use band-position on
        ;; the categorical axis. Under flip the categorical axis is y.
        {:keys [n-groups]} (:dodge-ctx layer)
        cat-scale (if flipped? sy sx)
        band-scale? (and n-groups (try (ws/data cat-scale :bandwidth) (catch Exception _ nil)))]
    (vec
     (for [{:keys [color colors xs ys ymins ymaxs dodge-idx]} groups
           i (range (clojure.core/count xs))
           :let [x (xs i)
                 ymin-val (ymins i)
                 ymax-val (ymaxs i)
                 ;; Pixel coords of the endpoints: coord-fn already
                 ;; swaps x and y under :coord :flip, so we just read
                 ;; the two ends from coord-fn and use them directly.
                 [px-min py-min] (coord-fn x ymin-val)
                 [px-max py-max] (coord-fn x ymax-val)
                 ;; For dodged errorbars on the categorical band, override
                 ;; the category coordinate with band-position.
                 [px-min py-min px-max py-max]
                 (if band-scale?
                   (let [bp (:mid (band-position cat-scale x (or dodge-idx 0) n-groups 0.8))]
                     (if flipped?
                       [px-min bp px-max bp]
                       [bp py-min bp py-max]))
                   [px-min py-min px-max py-max])
                 [cr cg cb _] (if colors (colors i) color)]]
       (ui/with-color [cr cg cb op]
         (if flipped?
           ;; Horizontal range bar: line from (px-min, py) to (px-max, py),
           ;; caps at each end drawn as short vertical segments.
           [(ui/with-style ::ui/style-stroke
              (ui/with-stroke-width sw
                (ui/path [px-min py-min] [px-max py-max])))
            (ui/with-style ::ui/style-stroke
              (ui/with-stroke-width sw
                (ui/path [px-min (- (double py-min) cap-hw)]
                         [px-min (+ (double py-min) cap-hw)])))
            (ui/with-style ::ui/style-stroke
              (ui/with-stroke-width sw
                (ui/path [px-max (- (double py-max) cap-hw)]
                         [px-max (+ (double py-max) cap-hw)])))]
           ;; Vertical range bar (normal orientation).
           [(ui/with-style ::ui/style-stroke
              (ui/with-stroke-width sw
                (ui/path [px-min py-min] [px-max py-max])))
            (ui/with-style ::ui/style-stroke
              (ui/with-stroke-width sw
                (ui/path [(- (double px-min) cap-hw) py-min]
                         [(+ (double px-min) cap-hw) py-min])))
            (ui/with-style ::ui/style-stroke
              (ui/with-stroke-width sw
                (ui/path [(- (double px-max) cap-hw) py-max]
                         [(+ (double px-max) cap-hw) py-max])))]))))))

;; ---- Lollipop ----

(defmethod layer->membrane :lollipop [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [flipped? band-s num-s]} (orient-scales ctx)
        {:keys [radius stroke-width opacity]} style
        {:keys [n-groups] :or {n-groups (clojure.core/count groups)}} (:dodge-ctx layer)
        r (or radius 4)
        op (or opacity 1.0)
        base (numeric-baseline ctx flipped?)]
    (vec
     (for [group groups
           i (range (clojure.core/count (:xs group)))
           :let [[cr cg cb _] (if-let [cs (:colors group)] (nth cs i) (:color group))
                 cat (nth (:xs group) i)
                 val (nth (:ys group) i)
                 dodge-idx (or (:dodge-idx group) 0)
                 bp (band-position band-s cat dodge-idx n-groups 0.8)
                 cat-pos (:mid bp)
                 val-base (num-s base)
                 val-top (num-s val)]]
       [(ui/with-color [cr cg cb op]
          (ui/with-style ::ui/style-stroke
            (ui/with-stroke-width (or stroke-width 1.5)
              (if flipped?
                (ui/path [val-base cat-pos] [val-top cat-pos])
                (ui/path [cat-pos val-base] [cat-pos val-top])))))
        (ui/translate (if flipped? (- (double val-top) r) (- (double cat-pos) r))
                      (if flipped? (- (double cat-pos) r) (- (double val-top) r))
                      (ui/with-color [cr cg cb op]
                        (ui/with-style ::ui/style-fill
                          (ui/rounded-rectangle (* 2 r) (* 2 r) r))))]))))

;; ---- Boxplot ----

(defmethod layer->membrane :boxplot [layer ctx]
  (let [{:keys [style boxes color-categories]} layer
        {:keys [flipped? band-s num-s]} (orient-scales ctx)
        {:keys [box-width stroke-width opacity]} style
        box-frac (or box-width 0.6)
        sw (or stroke-width 1.5)
        op (or opacity 1.0)
        ;; n-groups comes from dodge-ctx (set by position.clj when dodge is active).
        ;; When dodge-ctx is absent (position = :identity), use 1 -- the mark
        ;; should fill the full band, not subdivide by color-categories.
        {:keys [n-groups] :or {n-groups 1}}
        (:dodge-ctx layer)]
    (vec
     (mapcat
      (fn [{:keys [category color dodge-idx color-category median q1 q3 whisker-lo whisker-hi outliers]}]
        (let [[cr cg cb _] color
              ci (or dodge-idx 0)
              bp (band-position band-s category ci n-groups box-frac)
              box-lo (:lo bp)
              box-hi (:hi bp)
              box-mid (:mid bp)
              sub-bw (:sub-bw bp)
              ;; Y positions via numeric scale
              py-q1 (num-s q1)
              py-q3 (num-s q3)
              py-med (num-s median)
              py-wlo (num-s whisker-lo)
              py-whi (num-s whisker-hi)
              ;; Build primitives depending on orientation
              mk-box (fn [x1 y1 x2 y2 x3 y3 x4 y4]
                       [(ui/with-color [cr cg cb (* 0.7 op)]
                          (ui/with-style ::ui/style-fill
                            (ui/path [x1 y1] [x2 y2] [x3 y3] [x4 y4] [x1 y1])))
                        (ui/with-color [cr cg cb op]
                          (ui/with-stroke-width sw
                            (ui/with-style ::ui/style-stroke
                              (ui/path [x1 y1] [x2 y2] [x3 y3] [x4 y4] [x1 y1]))))])
              mk-line (fn [xa ya xb yb]
                        (ui/with-color [cr cg cb op]
                          (ui/with-stroke-width sw
                            (ui/with-style ::ui/style-stroke
                              (ui/path [xa ya] [xb yb])))))
              mk-point (fn [px py]
                         (let [r 2.5 d (* 2 r)]
                           (ui/translate (- (double px) r) (- (double py) r)
                                         (ui/with-color [cr cg cb op]
                                           (ui/with-style ::ui/style-fill
                                             (ui/rounded-rectangle d d r))))))]
          (if flipped?
            (concat
             (mk-box py-q1 box-lo py-q3 box-lo py-q3 box-hi py-q1 box-hi)
             [(mk-line py-med box-lo py-med box-hi)
              (mk-line py-wlo box-mid py-q1 box-mid)
              (mk-line py-whi box-mid py-q3 box-mid)
              (mk-line py-wlo (- box-mid (* sub-bw 0.15))
                       py-wlo (+ box-mid (* sub-bw 0.15)))
              (mk-line py-whi (- box-mid (* sub-bw 0.15))
                       py-whi (+ box-mid (* sub-bw 0.15)))]
             (for [o outliers] (mk-point (num-s o) box-mid)))
            (concat
             (mk-box box-lo py-q3 box-hi py-q3 box-hi py-q1 box-lo py-q1)
             [(mk-line box-lo py-med box-hi py-med)
              (mk-line box-mid py-q1 box-mid py-wlo)
              (mk-line box-mid py-q3 box-mid py-whi)
              (mk-line (- box-mid (* sub-bw 0.15)) py-wlo
                       (+ box-mid (* sub-bw 0.15)) py-wlo)
              (mk-line (- box-mid (* sub-bw 0.15)) py-whi
                       (+ box-mid (* sub-bw 0.15)) py-whi)]
             (for [o outliers] (mk-point box-mid (num-s o)))))))
      boxes))))

;; ---- Violin ----

(defmethod layer->membrane :violin [layer ctx]
  (let [{:keys [style violins color-categories]} layer
        {:keys [flipped? band-s num-s]} (orient-scales ctx)
        {:keys [opacity stroke-width]} style
        ;; See boxplot comment -- n-groups defaults to 1 when no dodge-ctx.
        {:keys [n-groups] :or {n-groups 1}}
        (:dodge-ctx layer)]
    (vec
     (mapcat
      (fn [{:keys [category color dodge-idx color-category ys densities]}]
        (let [[cr cg cb _] color
              ci (or dodge-idx 0)
              bp (band-position band-s category ci n-groups 0.8)
              viol-mid (:mid bp)
              half-w (/ (:sub-bw bp) 2.0)
              ;; Normalize densities so max density fills half the band width
              max-d (max 0.001 (dfn/reduce-max densities))
              norm (/ half-w max-d)
              ;; Build mirrored polygon points
              n (count ys)
              right-pts (mapv (fn [i]
                                (let [y-val (ys i)
                                      d (densities i)
                                      py (num-s y-val)
                                      px (+ viol-mid (* d norm))]
                                  (if flipped? [py px] [px py])))
                              (range n))
              left-pts (mapv (fn [i]
                               (let [y-val (ys (- n 1 i))
                                     d (densities (- n 1 i))
                                     py (num-s y-val)
                                     px (- viol-mid (* d norm))]
                                 (if flipped? [py px] [px py])))
                             (range n))
              all-pts (concat right-pts left-pts)]
          [(ui/with-color [cr cg cb (or opacity 0.7)]
             (ui/with-style ::ui/style-fill
               (apply ui/path all-pts)))
           (ui/with-color [cr cg cb 1.0]
             (ui/with-stroke-width (or stroke-width 1.0)
               (ui/with-style ::ui/style-stroke
                 (apply ui/path all-pts))))]))
      violins))))

;; ---- Tile (heatmap) ----

(defn- category-span
  "The `[lo hi]` a tile on a categorical axis spans, as places `scale/forward`
   reads: half a place either side of the category's own, so neighbouring
   tiles meet with no gap, as they do on a numeric axis. Nil when `sc` does
   not carry `category`."
  [sc category]
  (when-let [idx (scale/category-index sc category)]
    [(- idx 0.5) (+ idx 0.5)]))

(defmethod layer->membrane :tile [layer ctx]
  (let [{:keys [style tiles]} layer
        {:keys [coord-fn panel-width panel-height margin]} ctx
        {:keys [opacity]} style
        ;; A category is looked up in the scale that reads its data axis,
        ;; which a flip swaps -- see `coord/data-axis-scales`.
        [dsx dsy] (coord/data-axis-scales (:coord-type ctx) (:sx ctx) (:sy ctx))
        m (double (or margin 0))
        ;; Drawing area bounds for clamping
        x-lo-clip m
        y-lo-clip m
        x-hi-clip (- (double panel-width) m)
        y-hi-clip (- (double panel-height) m)]
    (vec
     (for [tile tiles
           :let [[x-lo x-hi] (if (contains? tile :x)
                               (category-span dsx (:x tile))
                               [(:x-lo tile) (:x-hi tile)])
                 [y-lo y-hi] (if (contains? tile :y)
                               (category-span dsy (:y tile))
                               [(:y-lo tile) (:y-hi tile)])
                 color (:color tile)]
           :when (and x-lo y-lo)
           :let [[px1 py1] (coord-fn x-lo y-lo)
                 [px2 py2] (coord-fn x-hi y-hi)
                 ;; Clamp to drawing area
                 rx1 (max x-lo-clip (min px1 px2))
                 ry1 (max y-lo-clip (min py1 py2))
                 rx2 (min x-hi-clip (max px1 px2))
                 ry2 (min y-hi-clip (max py1 py2))
                 w (- rx2 rx1)
                 h (- ry2 ry1)
                 [cr cg cb _] color]
           :when (and (pos? w) (pos? h))]
       (ui/translate rx1 ry1
                     (ui/with-color [cr cg cb (or opacity 1.0)]
                       (ui/with-style ::ui/style-fill
                         (ui/rectangle w h))))))))

(defmethod layer->membrane :contour [layer ctx]
  (let [{:keys [levels style]} layer
        {:keys [coord-fn]} ctx
        {:keys [stroke-width opacity]} style]
    (vec
     (for [{:keys [color polylines]} levels
           :let [[cr cg cb _] color]
           polyline polylines
           :let [pts (mapv (fn [[x y]] (coord-fn x y)) polyline)]
           :when (>= (count pts) 2)]
       (ui/with-color [cr cg cb (or opacity 0.8)]
         (ui/with-stroke-width (or stroke-width 1.5)
           (ui/with-style ::ui/style-stroke
             (apply ui/path pts))))))))

;; ---- Ridgeline ----

(defn ridgeline-positions
  "Compute ridgeline band positions for a list of categories.
   Returns a vector of [category-name {:mid pixel-y :bw band-width}]
   pairs, preserving the input category order. Used by both the
   ridgeline renderer and panel tick label placement.

   Returns a vector (not a map) so iteration order is deterministic
   regardless of category count -- `(into (array-map) ...)` quietly
   promotes to PersistentHashMap on the 9th key, scrambling the
   order via Clojure hash. Callers do `(get pos cat)` style lookup
   so they need to convert to a map locally if random access matters."
  [categories panel-height margin]
  (let [n-cats (count categories)
        m (or margin 25)
        ph (or panel-height 400)
        overlap 1.5
        usable (- (double ph) (* 2.0 m))
        bw (/ usable (+ (double n-cats) (* 2.0 overlap) -1.0))
        pad (* bw (- overlap 0.5))]
    (vec (map-indexed
          (fn [i cat]
            [cat {:mid (+ m pad (* bw (+ (double i) 0.5)))
                  :bw bw}])
          categories))))

(defmethod layer->membrane :ridgeline [layer ctx]
  (if (empty? (:ridges layer))
    []
    (let [{:keys [style ridges categories]} layer
          {:keys [sx sy margin panel-height]} ctx
          {:keys [opacity]} style
          m (or margin 25)
          ph (or panel-height 400)
          cat-pos-pairs (ridgeline-positions categories ph m)
          cat-positions (into {} cat-pos-pairs)
          ;; Overlap factor and normalization
          overlap 1.5
          bw (or (:bw (second (first cat-pos-pairs))) 1.0)
          ;; Max density across all ridges for normalization
          all-densities (seq (keep #(when (seq (:densities %)) (:densities %)) ridges))
          max-d (if all-densities
                  (max 0.001 (dfn/reduce-max (dtype/concat-buffers all-densities)))
                  0.001)
          norm (* bw overlap (/ 1.0 max-d))
          ;; After domain swap in plan, sx is the numeric scale (maps to x-pixels)
          ;; and sy is categorical. Use sx for numeric value -> pixel mapping.
          num-scale sx]
      (vec
       ;; Render from back (last category) to front (first category)
       ;; so that front ridges overlap back ones
       (for [ridge (reverse ridges)
             :let [{:keys [category color ys densities]} ridge
                   {:keys [mid]} (get cat-positions category)
                   n (count ys)
                   [cr cg cb _] color
                   ;; Build polygon: baseline at mid, curve goes upward (toward lower px)
                   curve-pts (mapv (fn [i]
                                     (let [y-val (ys i)
                                           d (densities i)
                                           py (num-scale y-val)
                                           px (- (double mid) (* d norm))]
                                       [py px]))
                                   (range n))
                   ;; Baseline points (flat line at mid)
                   base-pts [(let [py (num-scale (ys (dec n)))] [py mid])
                             (let [py (num-scale (ys 0))] [py mid])]
                   all-pts (concat curve-pts base-pts)]]
         [(ui/with-color [cr cg cb (or opacity 0.7)]
            (ui/with-style ::ui/style-fill
              (apply ui/path all-pts)))
          (ui/with-color [cr cg cb 1.0]
            (ui/with-stroke-width 1.0
              (ui/with-style ::ui/style-stroke
                (apply ui/path curve-pts))))])))))

;; ---- Rug ----

(defmethod layer->membrane :rug [layer ctx]
  (let [{:keys [style groups side]} layer
        {:keys [coord-fn panel-width panel-height margin]} ctx
        {:keys [length stroke-width opacity]} style
        len (or length 6)]
    (vec
     (for [{:keys [color colors xs ys]} groups
           i (range (count xs))
           :let [[cr cg cb _] (if colors (colors i) color)
                 [px py] (coord-fn (xs i) (ys i))]
           tick (cond-> []
                  (#{:x :both} (or side :x))
                  (conj (ui/with-color [cr cg cb (or opacity 0.5)]
                          (ui/with-stroke-width (or stroke-width 1.0)
                            (ui/with-style ::ui/style-stroke
                              (ui/path [px (- (double panel-height) (double margin))]
                                       [px (- (double panel-height) (double margin) (- len))])))))
                  (#{:y :both} (or side :x))
                  (conj (ui/with-color [cr cg cb (or opacity 0.5)]
                          (ui/with-stroke-width (or stroke-width 1.0)
                            (ui/with-style ::ui/style-stroke
                              (ui/path [(double margin) py]
                                       [(+ (double margin) len) py]))))))]
       tick))))

;; ---- Pointrange (dot + vertical line from ymin to ymax) ----

(defmethod layer->membrane :pointrange [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [coord-fn sx sy]} ctx
        {:keys [flipped?]} (orient-scales ctx)
        {:keys [radius stroke-width opacity]} style
        r (or radius 3.5)
        sw (or stroke-width 1.5)
        op (or opacity 1.0)
        ;; Dodge support: band scale is on the categorical axis, which
        ;; is y under :coord :flip.
        {:keys [n-groups]} (:dodge-ctx layer)
        cat-scale (if flipped? sy sx)
        band-scale? (and n-groups (try (ws/data cat-scale :bandwidth) (catch Exception _ nil)))]
    (vec
     (for [{:keys [color colors xs ys ymins ymaxs dodge-idx]} groups
           i (range (count xs))
           :let [[cr cg cb _] (if colors (colors i) color)
                 x (xs i)
                 y (ys i)
                 ymin-val (ymins i)
                 ymax-val (ymaxs i)
                 [px py] (coord-fn x y)
                 [px-min py-min] (coord-fn x ymin-val)
                 [px-max py-max] (coord-fn x ymax-val)
                 [px py px-min py-min px-max py-max]
                 (if band-scale?
                   (let [bp (:mid (band-position cat-scale x (or dodge-idx 0) n-groups 0.8))]
                     (if flipped?
                       [px bp px-min bp px-max bp]
                       [bp py bp py-min bp py-max]))
                   [px py px-min py-min px-max py-max])]]
       [(ui/with-color [cr cg cb op]
          (ui/with-stroke-width sw
            (ui/with-style ::ui/style-stroke
              (ui/path [px-min py-min] [px-max py-max]))))
        (ui/translate (- (double px) r) (- (double py) r)
                      (ui/with-color [cr cg cb op]
                        (ui/with-style ::ui/style-fill
                          (ui/rounded-rectangle (* 2 r) (* 2 r) r))))]))))

;; ---- Rules and bands ----
;;
;; The four marks that draw one shape at values written on the layer
;; rather than read from its rows. Each spans the panel on one axis and
;; is placed on the other.

(defn- written-place
  "How a rule or a band puts a written value on the panel, as
   `[place horizontal?]`: a function from the value to a drawing-unit
   distance, and whether the shape it draws runs across the panel.

   `:rule-h` and `:band-h` name a value on the y data axis, so they run
   across the panel and are placed with `sy`. Under `:coord :flip` the y
   data axis runs across the panel instead, so the value is placed with
   `sx` and the shape is drawn down the panel. `:rule-v` and `:band-v`
   name a value on the x data axis and are the mirror of that.

   A layer in a drawing-space frame -- `{:in :drawing-area}`, or the one
   axis under `{:scale false}` -- names no data value: the number is a
   distance from the panel background's corner, so it is measured from
   the margin rather than sent through a scale, and the shape keeps the
   orientation the mark's own name gives it.

   Through `scale/forward`, so that a written value on a categorical
   axis is read as a place among the categories, as it is everywhere
   else. Called on the scale directly, a band scale answered nil for
   every number and each of these four marks drew on the panel's left
   or bottom edge whatever intercept it was given."
  [layer ctx axis]
  (let [{:keys [sx sy coord-type margin]} ctx
        flip? (= coord-type :flip)
        drawn? (or (= :drawing-area (:in layer))
                   (if (= axis :y) (:y-drawn? layer) (:x-drawn? layer)))]
    (if drawn?
      [(fn [v] (+ (double margin) (double v))) (= axis :y)]
      (if (= axis :y)
        [(partial scale/forward (if flip? sx sy)) (not flip?)]
        [(partial scale/forward (if flip? sy sx)) flip?]))))

(defn- rule->membrane
  "One stroked line at `value` on `axis`, spanning the drawing area on
   the other axis.

   `:coord :polar` never arrives here: a polar rule would have to be a
   circle or a spoke, and `plan/validate-polar-marks` refuses these four
   marks there by name, beside every other mark polar cannot draw."
  [layer ctx axis value]
  (let [{:keys [panel-width panel-height margin]} ctx
        {:keys [dash stroke-width opacity]} (:style layer)
        [r g b _] (:color layer)
        [place horizontal?] (written-place layer ctx axis)
        m (double margin)
        pw (double panel-width)
        ph (double panel-height)
        pixel (place value)]
    [(maybe-dash dash
                 (ui/with-color [r g b opacity]
                   (ui/with-stroke-width stroke-width
                     (ui/with-style ::ui/style-stroke
                       (if horizontal?
                         (ui/path [m pixel] [(- pw m) pixel])
                         (ui/path [pixel m] [pixel (- ph m)]))))))]))

(defn- band->membrane
  "One filled rectangle between `lo` and `hi` on `axis`, spanning the
   drawing area on the other axis."
  [layer ctx axis lo hi]
  (let [{:keys [panel-width panel-height margin]} ctx
        {:keys [opacity]} (:style layer)
        [r g b _] (:color layer)
        [place horizontal?] (written-place layer ctx axis)
        m (double margin)
        pw (double panel-width)
        ph (double panel-height)
        p1 (double (place lo))
        p2 (double (place hi))
        thickness (Math/abs (- p2 p1))]
    [(ui/with-color [r g b opacity]
       (ui/with-style ::ui/style-fill
         (if horizontal?
           (ui/translate m (min p1 p2)
                         (ui/rectangle (- pw m m) thickness))
           (ui/translate (min p1 p2) m
                         (ui/rectangle thickness (- ph m m))))))]))

(defmethod layer->membrane :rule-h [layer ctx]
  (rule->membrane layer ctx :y (:y-intercept layer)))

(defmethod layer->membrane :rule-v [layer ctx]
  (rule->membrane layer ctx :x (:x-intercept layer)))

(defmethod layer->membrane :band-h [layer ctx]
  (band->membrane layer ctx :y (:y-min layer) (:y-max layer)))

(defmethod layer->membrane :band-v [layer ctx]
  (band->membrane layer ctx :x (:x-min layer) (:x-max layer)))

(defmethod layer->membrane :default [layer ctx]
  (let [m (:mark layer)]
    (if (and (vector? m) (= :doc (second m)))
      "(no description)"
      (throw (ex-info (str "No layer->membrane renderer for mark " (pr-str m)
                           ". Define (defmethod layer->membrane " (pr-str m) " [layer ctx] ...)")
                      {:mark m})))))

;; ---- Bar (histogram) ----

(defn- drawable-corner?
  "True where every coordinate of a bar is a finite number.

   A log scale has no reading for zero, so an empty histogram bin scales
   to an infinite top. Both the SVG and the Membrane drawables carried
   that infinity, giving `points=\"92.53,352.00 ... 149.45,Infinity\"`;
   Java2D clipped it without a word and Skia threw `Value out of range
   for float: Infinity` from inside its own renderer, naming nothing a
   reader could act on. ggplot2 drops the same bars, warning that the
   transformation introduced infinite values."
  [& coords]
  (every? #(and (number? %) (Double/isFinite (double %))) coords))

(defmethod layer->membrane :bar [layer ctx]
  (let [{:keys [style groups]} layer
        ;; A bin edge runs along one axis and its count along the other,
        ;; and `:coord :flip` swaps which is which: the plan has already
        ;; swapped the domains, so under a flip `sx` scales a count and
        ;; `sy` scales a bin edge. Read through `orient-scales`, as
        ;; every other mark measured from a baseline does -- scaling a
        ;; bin edge with the count scale drew every bar of a flipped
        ;; histogram inside the first few drawing units of the panel.
        {:keys [flipped? band-s num-s]} (orient-scales ctx)
        coord-px (:coord-px ctx)
        {:keys [opacity]} style
        ;; A matrix diagonal stands on its column's smallest value
        ;; (`plan/fit-diagonal`).
        base (or (:baseline layer) (numeric-baseline ctx flipped?))
        ;; Dodged: each group takes its slot of the bin's width, in the
        ;; order `position/apply-position :dodge` numbered the groups.
        n-dodge (long (or (get-in layer [:dodge-ctx :n-groups]) 1))
        scaled (for [{:keys [color bars dodge-idx]} groups
                     {:keys [count y0 y1] :as bar} bars
                     :let [[lo hi] (if (and (> n-dodge 1) dodge-idx)
                                     (let [lo (double (:lo bar))
                                           w (/ (- (double (:hi bar)) lo) n-dodge)
                                           l (+ lo (* w (long dodge-idx)))]
                                       [l (+ l w)])
                                     [(:lo bar) (:hi bar)])
                           ;; Stacked: the bounds `apply-position :stack`
                           ;; computed.
                           bottom (if (some? y0) y0 base)
                           top (if (some? y1) y1 count)]]
                 {:color (or (:color bar) color)
                  ;; Through `scale/forward`, because a bin edge here is a
                  ;; number and the band axis it lands on reads a number as a
                  ;; place among its categories. Called on the scale directly,
                  ;; `(pj/lay-bar {:x 1.5 :y 3.0})` beside a categorical x
                  ;; answered nil, the corner was dropped as non-finite, and
                  ;; the log-scale warning below named a cause that was not
                  ;; the one.
                  :corners [(scale/forward band-s lo) (scale/forward band-s hi)
                            (scale/forward num-s bottom) (scale/forward num-s top)]})
        drawable (filter #(apply drawable-corner? (:corners %)) scaled)
        dropped (- (clojure.core/count scaled) (clojure.core/count drawable))]
    (when (pos? dropped)
      (println (str "Warning: Removed " dropped
                    (if (= 1 dropped) " bar" " bars")
                    " whose height has no place on a log scale"
                    " (an empty bin counts zero, and a log scale has no"
                    " reading for it).")))
    (vec
     (for [{:keys [color corners]} drawable
           :let [[bin-lo bin-hi val-lo val-hi] corners
                 pts (bar-polygon coord-px flipped? bin-lo bin-hi val-lo val-hi)
                 [cr cg cb _] color]]
       (ui/with-color [cr cg cb (or opacity 1.0)]
         (ui/with-style ::ui/style-fill
           (apply ui/path pts)))))))

;; ---- Line ----

(defmethod layer->membrane :line [layer ctx]
  (let [{:keys [style groups ribbons position]} layer
        {:keys [coord-fn]} ctx
        {:keys [stroke-width opacity dash]} style
        op (or opacity 1.0)
        ;; Render ribbons first (behind lines)
        ribbon-elems
        (when ribbons
          (for [{:keys [color xs ymins ymaxs]} ribbons
                :let [[cr cg cb _] color
                      top-pts (mapv (fn [x y] (coord-fn x y)) xs ymaxs)
                      bot-pts (reverse (mapv (fn [x y] (coord-fn x y)) xs ymins))
                      all-pts (concat top-pts bot-pts)]]
            (ui/with-color [cr cg cb (* 0.2 op)]
              (ui/with-style ::ui/style-fill
                (apply ui/path all-pts)))))
        ;; Stacked fill areas (behind lines, when position is :stack/:fill)
        stack-fill-elems
        (when (and (#{:stack :fill} position) (some :y0s groups))
          (for [{:keys [color xs ys y0s]} groups
                :let [top-pts (map (fn [x y] (coord-fn x y)) xs ys)
                      base-pts (reverse (map (fn [x y0] (coord-fn x y0)) xs y0s))
                      all-pts (concat top-pts base-pts)
                      [cr cg cb _] color]]
            (ui/with-color [cr cg cb (* 0.3 op)]
              (ui/with-style ::ui/style-fill
                (apply ui/path all-pts)))))
        ;; Render lines on top
        line-elems
        (for [group groups
              :let [[cr cg cb _] (:color group)]]
          (if (:x1 group)
            ;; Regression line segment
            (let [{:keys [x1 y1 x2 y2]} group
                  [px1 py1] (coord-fn x1 y1)
                  [px2 py2] (coord-fn x2 y2)]
              (maybe-dash dash
                          (ui/with-color [cr cg cb op]
                            (ui/with-stroke-width (or stroke-width 2)
                              (ui/with-style ::ui/style-stroke
                                (ui/path [px1 py1] [px2 py2]))))))
            ;; Polyline (connected points), joined in the order its
            ;; `:x` is drawn (`in-drawn-x-order`).
            (let [{:keys [xs ys]} group
                  projected (map (fn [[x y]] (coord-fn x y))
                                 (in-drawn-x-order ctx xs ys))]
              (maybe-dash dash
                          (ui/with-color [cr cg cb op]
                            (ui/with-stroke-width (or stroke-width 2)
                              (ui/with-style ::ui/style-stroke
                                (apply ui/path projected))))))))]
    (vec (concat ribbon-elems stack-fill-elems line-elems))))

;; ---- Step Line ----

(defmethod layer->membrane :step [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [coord-fn]} ctx
        {:keys [stroke-width opacity dash]} style
        op (or opacity 1.0)]
    (vec
     (for [{:keys [color xs ys]} groups
           :let [[cr cg cb _] color
                 sorted (in-drawn-x-order ctx xs ys)
                 ;; Build step path: for each pair of consecutive points,
                 ;; go horizontal first, then vertical
                 step-pts (loop [pts []
                                 remaining sorted]
                            (if (empty? remaining)
                              pts
                              (let [[x y] (first remaining)
                                    [px py] (coord-fn x y)]
                                (if (empty? pts)
                                  (recur [[px py]] (rest remaining))
                                  (let [[prev-px _prev-py] (last pts)]
                                    ;; Horizontal to new x at old y, then vertical to new y
                                    (recur (conj pts [px (second (last pts))] [px py])
                                           (rest remaining)))))))]]
       (when (>= (count step-pts) 2)
         (maybe-dash dash
                     (ui/with-color [cr cg cb op]
                       (ui/with-stroke-width (or stroke-width 2)
                         (ui/with-style ::ui/style-stroke
                           (apply ui/path step-pts))))))))))

;; ---- Rect (categorical bars / value bars) ----

(defn layer->membrane-categorical-bars
  "Render categorical count bars from a plan :rect layer.
   Stack: reads pre-computed :y0/:y1 from position adjustment.
   Dodge: reads :dodge-idx/:dodge-ctx from position adjustment."
  [layer ctx]
  (let [{:keys [style groups position categories]} layer
        {:keys [flipped? band-s num-s]} (orient-scales ctx)
        {:keys [opacity bar-width]} style
        ;; On a categorical axis a bar has no data units to be wide in, so
        ;; `:bar-width` is read as the fraction of the band it fills --
        ;; the same quantity `:box-width` names for a box.
        frac (or bar-width 0.8)
        coord-px (:coord-px ctx)
        position (or position :dodge)
        num-base (numeric-baseline ctx flipped?)
        mk-rect (fn [[cr cg cb _] cat-lo cat-hi val-lo val-hi]
                  (let [pts (bar-polygon coord-px flipped? cat-lo cat-hi val-lo val-hi)]
                    (ui/with-color [cr cg cb (or opacity 1.0)]
                      (ui/with-style ::ui/style-fill
                        (apply ui/path pts)))))]
    (if (#{:stack :fill} position)
      ;; Stacked: positions pre-computed by position/apply-positions
      (vec
       (for [group groups
             {:keys [category y0 y1]} (:counts group)
             :when (and y0 y1 (not= y0 y1))]
         (let [bp (band-position band-s category 0 1 frac)
               y0' (max num-base (double y0))]
           (mk-rect (:color group) (:lo bp) (:hi bp)
                    (num-s y0') (num-s y1)))))
      ;; Dodged: use dodge-ctx annotations from position/apply-positions
      (let [{:keys [n-groups] :or {n-groups 1}} (:dodge-ctx layer)]
        (vec
         (for [group groups
               {:keys [category count]} (:counts group)
               :when (pos? count)]
           (let [dodge-idx (or (:dodge-idx group) 0)
                 bp (band-position band-s category dodge-idx n-groups frac)]
             (mk-rect (:color group) (:lo bp) (:hi bp)
                      (num-s num-base) (num-s count)))))))))

(defn layer->membrane-value-bars
  "Render value bars from a plan :rect layer."
  [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [flipped? band-s num-s]} (orient-scales ctx)
        {:keys [opacity bar-width]} style
        coord-px (:coord-px ctx)
        ;; No dodge context means nothing asked for a dodge, so a bar
        ;; fills its whole band. Defaulting to the group count divided
        ;; the band by the number of colour categories and drew every
        ;; group in the first slot, so naming a colour column narrowed
        ;; the bars and pushed them off centre. `:boxplot` and the
        ;; counted-bar branch already default to 1.
        {:keys [n-groups] :or {n-groups 1}} (:dodge-ctx layer)
        frac (or bar-width 0.8)
        num-base (numeric-baseline ctx flipped?)]
    (vec
     (for [group groups
           i (range (clojure.core/count (:xs group)))
           :let [[cr cg cb _] (if-let [cs (:colors group)] (nth cs i) (:color group))
                 cat (nth (:xs group) i)
                 val (nth (:ys group) i)
                 base (max num-base
                           (double (if-let [y0s (:y0s group)] (nth y0s i) 0)))
                 dodge-idx (or (:dodge-idx group) 0)
                 bp (band-position band-s cat dodge-idx n-groups frac)
                 pts (bar-polygon coord-px flipped? (:lo bp) (:hi bp) (num-s base) (num-s val))]]
       (ui/with-color [cr cg cb (or opacity 1.0)]
         (ui/with-style ::ui/style-fill
           (apply ui/path pts)))))))

(defmethod layer->membrane :rect [layer ctx]
  (if (:categories layer)
    (layer->membrane-categorical-bars layer ctx)
    (layer->membrane-value-bars layer ctx)))

;; ---- Interval-h (Gantt-style horizontal bars) ----

(defn- arrow-head
  "A filled triangle with its tip at `[tx ty]`, pointing away from
   `[fx fy]`, sized from the stroke width. Answers the triangle and the
   point where the stroke should stop, so the line ends inside the head
   rather than poking through its tip."
  [[fx fy] [tx ty] stroke-width]
  (let [dx (- (double tx) (double fx))
        dy (- (double ty) (double fy))
        len (Math/sqrt (+ (* dx dx) (* dy dy)))]
    (when (pos? len)
      (let [ux (/ dx len) uy (/ dy len)
            head (min (* 0.9 len) (max 7.0 (* 4.0 (double stroke-width))))
            half (* 0.45 head)
            bx (- (double tx) (* head ux))
            by (- (double ty) (* head uy))]
        {:triangle [[tx ty]
                    [(+ bx (* half uy)) (- by (* half ux))]
                    [(- bx (* half uy)) (+ by (* half ux))]]
         :stop [(+ bx (* 0.5 head ux)) (+ by (* 0.5 head uy))]}))))

(defmethod layer->membrane :segment [layer ctx]
  (let [{:keys [style groups]} layer
        {:keys [coord-fn tooltip]} ctx
        {:keys [stroke-width opacity dash arrow]} style
        sw (or stroke-width 1.5)
        op (or opacity 1.0)]
    (vec
     (for [{:keys [color colors xs ys x-ends y-ends row-indices label] :as group} groups
           i (range (clojure.core/count xs))
           :let [p1 (coord-fn (xs i) (ys i))
                 p2 (coord-fn (x-ends i) (y-ends i))
                 [cr cg cb _] (if colors (colors i) color)
                 end-head (when (contains? arrow :end) (arrow-head p1 p2 sw))
                 start-head (when (contains? arrow :start) (arrow-head p2 p1 sw))
                 a (or (:stop start-head) p1)
                 b (or (:stop end-head) p2)]]
       (-> (ui/translate 0 0
                         (into [(maybe-dash dash
                                            (ui/with-color [cr cg cb op]
                                              (ui/with-stroke-width sw
                                                (ui/with-style ::ui/style-stroke
                                                  (ui/path a b)))))]
                               (for [h [start-head end-head]
                                     :when h]
                                 (ui/with-color [cr cg cb op]
                                   (ui/with-style ::ui/style-fill
                                     (apply ui/path (conj (:triangle h) (first (:triangle h)))))))))
           (cond->
            row-indices (assoc :row-idx (row-indices i))
            tooltip (as-> $ (if-let [t (tooltip-value
                                        group layer i
                                        #(make-tooltip ctx (xs i) (ys i) label))]
                              (assoc $ :tooltip t)
                              $))))))))

(defmethod layer->membrane :interval-h [layer ctx]
  (let [{:keys [style groups x-temporal?]} layer
        {:keys [sx sy tooltip]} ctx
        coord-px (:coord-px ctx)
        ;; Under default coords the lane is on sy; under :coord :flip
        ;; the panel has already swapped domains so the lane lives on sx.
        ;; Detect either way by looking for which scale carries a band.
        sy-band? (try (ws/data sy :bandwidth) (catch Exception _ nil))
        sx-band? (try (ws/data sx :bandwidth) (catch Exception _ nil))
        band-s (cond sy-band? sy sx-band? sx :else nil)
        num-s (if (= band-s sy) sx sy)
        ;; bar-polygon's `flipped?` means "cat axis is vertical pixels".
        bp-flipped? (= band-s sy)
        {:keys [opacity interval-thickness]} style
        op (or opacity 0.85)
        frac (or interval-thickness 0.7)]
    (when-not band-s
      (throw (ex-info (str "lay-interval-h requires a categorical :y column "
                           "(use a string/keyword column, or pass {:y-type :categorical}).")
                      {:mark :interval-h})))
    (vec
     (for [{:keys [color colors xs ys x-ends row-indices label] :as group} groups
           i (range (clojure.core/count xs))
           :let [x-start (xs i)
                 x-end (x-ends i)
                 y-cat (ys i)
                 ;; Per-row :colors (numeric color gradient) wins; otherwise
                 ;; the group's resolved fixed/categorical color applies.
                 [cr cg cb _] (if colors (nth colors i) color)
                 bp (band-position band-s y-cat 0 1 frac)
                 pts (bar-polygon coord-px bp-flipped?
                                  (:lo bp) (:hi bp)
                                  (num-s x-start) (num-s x-end))]]
       (-> (ui/translate 0 0
                         [(ui/with-color [cr cg cb op]
                            (ui/with-style ::ui/style-fill
                              (apply ui/path pts)))])
           (cond->
            row-indices (assoc :row-idx (row-indices i))
            tooltip     (as-> $ (if-let [t (tooltip-value
                                            group layer i
                                            #(make-interval-tooltip
                                              ctx x-temporal? y-cat x-start x-end label))]
                                  (assoc $ :tooltip t)
                                  $))))))))
