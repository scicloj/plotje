(ns scicloj.plotje.render.panel
  (:require [membrane.ui :as ui]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.impl.scale :as scale]
            [scicloj.plotje.impl.coord :as coord]
            [scicloj.plotje.impl.text :as text]
            [scicloj.plotje.render.mark :as mark]))

;; ---- Grid Lines ----

(defn render-grid-from-ticks
  "Render grid lines using pre-computed tick values from a plan.
   Skips grid lines for categorical axes (like ggplot2)."
  [sx sy x-ticks y-ticks pw ph m cfg]
  (let [theme (:theme cfg)
        grid-rgba (defaults/hex->rgba (:grid theme))
        grid-w (:grid-stroke-width cfg)]
    (vec
     (concat
      (when-not (:categorical? x-ticks)
        (for [t (:values x-ticks) :let [px (sx t)]]
          (ui/with-color grid-rgba
            (ui/with-stroke-width grid-w
              (ui/with-style ::ui/style-stroke
                (ui/path [px m] [px (- ph m)]))))))
      (when-not (:categorical? y-ticks)
        (for [t (:values y-ticks) :let [py (sy t)]]
          (ui/with-color grid-rgba
            (ui/with-stroke-width grid-w
              (ui/with-style ::ui/style-stroke
                (ui/path [m py] [(- pw m) py]))))))))))

(defn render-polar-grid
  "Render a polar panel's grid: a circle at each tick of the radius
   (`:y`) and a spoke at each tick of the angle (`:x`), through the
   same projection the marks are drawn with (`coord-px`). With no ticks
   on an axis, five evenly spaced circles or eight spokes."
  [pw ph m cfg coord-px sx sy x-ticks y-ticks]
  (let [theme (:theme cfg)
        grid-rgba (defaults/hex->rgba (:grid theme))
        grid-w (:grid-stroke-width cfg)
        cx (/ pw 2.0) cy (/ ph 2.0)
        r-max (coord/polar-radius pw ph m)
        stroke (fn [pts] (ui/with-color grid-rgba
                           (ui/with-stroke-width grid-w
                             (ui/with-style ::ui/style-stroke
                               (apply ui/path pts)))))
        n-seg 40
        circle (fn [r] (stroke (for [j (range (inc n-seg))
                                     :let [a (* 2.0 Math/PI (/ (double j) n-seg))]]
                                 [(+ cx (* r (Math/cos a))) (+ cy (* r (Math/sin a)))])))
        ;; The radius a y tick stands at, read off the projection at
        ;; angle zero, where the point lies straight above the centre.
        radius-of (fn [t] (- cy (second (coord-px (double m) (sy t)))))
        radii (if (seq (:values y-ticks))
                (map radius-of (:values y-ticks))
                (for [i (range 1 6)] (* r-max (/ (double i) 5.0))))
        circles (for [r radii :when (< 0.5 r (+ r-max 0.5))] (circle r))
        spokes (if (seq (:values x-ticks))
                 (for [t (:values x-ticks)]
                   (stroke [[cx cy] (coord-px (sx t) (double m))]))
                 (for [i (range 8)
                       :let [a (* (double i) (/ Math/PI 4.0))]]
                   (stroke [[cx cy] [(+ cx (* r-max (Math/cos a))) (+ cy (* r-max (Math/sin a)))]])))]
    (vec (concat circles spokes))))

(defn render-polar-tick-labels
  "The angle (`:x`) tick labels of a polar panel, each just outside the
   outer circle, in line with its spoke. Ticks that fall at one angle
   -- the two ends of a numeric axis, which meet at the top -- are
   labelled once, their labels joined by a slash, as ggplot2 does.
   The radius labels are drawn at the left edge, `polar-radius-scale`."
  [pw ph m cfg coord-px sx x-ticks]
  (let [fsize (get-in cfg [:theme :font-size] (get-in defaults/defaults [:theme :font-size]))
        tick-color [0.4 0.4 0.4 1.0]
        cx (/ pw 2.0) cy (/ ph 2.0)
        r-max (coord/polar-radius pw ph m)
        gap 3.0
        placed (for [[t text] (map vector (:values x-ticks) (:labels x-ticks))
                     :let [[ex ey] (coord-px (sx t) (double m))]]
                 {:ux (/ (- ex cx) r-max) :uy (/ (- ey cy) r-max) :text text})
        same-angle? (fn [a b] (and (< (Math/abs (- (:ux a) (:ux b))) 0.02)
                                   (< (Math/abs (- (:uy a) (:uy b))) 0.02)))
        joined (reduce (fn [acc p]
                         (if-let [i (first (keep-indexed (fn [i q] (when (same-angle? p q) i)) acc))]
                           (update-in acc [i :text] #(str % "/" (:text p)))
                           (conj acc p)))
                       []
                       placed)]
    (vec
     (for [{:keys [ux uy text]} joined
           :let [r (+ r-max gap)
                 x (+ cx (* r ux))
                 y (+ cy (* r uy))
                 anchor (cond (< (Math/abs (double ux)) 0.3) "middle"
                              (pos? ux) "start"
                              :else "end")
                 ;; A label is drawn down from its top: above the circle
                 ;; it is raised by its height, at the sides centred.
                 y (cond (< uy -0.7) (- y fsize)
                         (> uy 0.7) y
                         :else (- y (/ fsize 2.0)))]]
       (ui/translate (double x) (double y)
                     (ui/with-color tick-color
                       (assoc (ui/label text (ui/font nil fsize)) :text-anchor anchor)))))))

(defn polar-radius-scale
  "Where a radius tick's label stands on a polar panel's left edge:
   level with the top of its circle, read off the projection at angle
   zero."
  [coord-px sy m]
  (fn [t] (second (coord-px (double m) (sy t)))))

;; ---- Tick Labels ----

(def ^:private tick-label-gap
  "Pixels of clearance left between a moved x-tick label and the edge it
   was moved away from. The right edge is the edge of the image, so a
   label placed flush against it keeps nothing in hand: the width the
   move is calculated from is an estimate, and a glyph drawn a fraction
   wider than estimated is cut by exactly that fraction."
  2.0)

(defn- clamp-x-tick-x
  "Horizontal position for a centered x-tick label, kept inside the panel
   box. A tick close to either end of the axis centers its label partly
   outside the panel: on the right that is the edge of the image itself,
   because layout gives the panel every pixel a legend does not take, so
   the label is cut in half; on the left it runs under the y-tick labels.
   Nothing reserves room for this overhang the way y-label-pad reserves
   it for y-tick labels, so the label moves instead -- by at most half
   its width, and only for the outermost ticks. A label wider than the
   whole panel is left where it is, since no position saves it.

   The width comes from `text/max-text-width` rather than the average
   estimate: every other caller draws its own box from the estimate and
   so stays consistent with it, while this one is measured against
   glyphs the backend draws with a font of its own choosing."
  [px pw fsize label]
  (let [half (/ (text/max-text-width fsize label) 2.0)
        lo (+ half tick-label-gap)
        hi (- (double pw) half tick-label-gap)]
    (if (> lo hi)
      (double px)
      (-> (double px) (max lo) (min hi)))))

(defn render-tick-labels
  "Render tick labels from pre-computed tick info in a plan.
   X-axis labels are emitted with `text-anchor=\"middle\"` so they
   center on the tick; Y-axis labels with `text-anchor=\"end\"` so
   they right-align against the panel margin. This delegates label
   width measurement to the renderer (browser for SVG) instead of
   guessing with a char-count heuristic."
  [axis tick-info scale pw ph m cfg]
  (let [{:keys [values labels]} tick-info
        fsize (get-in cfg [:theme :font-size] (get-in defaults/defaults [:theme :font-size]))
        tick-color [0.4 0.4 0.4 1.0]]
    (when (seq values)
      (vec
       (map (fn [t label]
              (if (= axis :x)
                (let [px (scale t)
                      angle (get cfg :x-tick-angle 0)
                      ;; A rotated label is anchored at its start or end
                      ;; rather than its middle and reserves its room
                      ;; through :x-tick-label-pad, so it is not clamped.
                      px (if (zero? angle)
                           (clamp-x-tick-x px pw fsize label)
                           px)]
                  (ui/translate (double px)
                                (+ (double ph) 2)
                                (ui/with-color tick-color
                                  (if (zero? angle)
                                    (assoc (ui/label label (ui/font nil fsize))
                                           :text-anchor "middle")
                                    (membrane.ui.Rotate. (double angle)
                                                         (assoc (ui/label label (ui/font nil fsize))
                                                                :text-anchor (if (neg? angle) "end" "start")))))))
                (let [py (scale t)
                      angle (get cfg :y-tick-angle 0)
                      lbl (ui/label label (ui/font nil fsize))]
                  (cond
                    (zero? angle)
                    (ui/translate (- (double m) 3)
                                  (- (double py) (/ fsize 2.0))
                                  (ui/with-color tick-color
                                    (assoc lbl :text-anchor "end")))

                    ;; Along the axis: the label is centred on its tick,
                    ;; and its band of one font size is set just left of
                    ;; the axis, as an unrotated label's is.
                    (== 90 (Math/abs (double angle)))
                    (ui/translate (- (double m) 3 (/ fsize 2.0))
                                  (double py)
                                  (ui/with-color tick-color
                                    (membrane.ui.Rotate. (double angle)
                                                         (ui/translate 0 (- (/ fsize 2.0))
                                                                       (assoc lbl :text-anchor "middle")))))

                    ;; Any other angle turns the label about its end,
                    ;; which stays where an unrotated label ends.
                    :else
                    (ui/translate (- (double m) 3)
                                  (double py)
                                  (ui/with-color tick-color
                                    (membrane.ui.Rotate. (double angle)
                                                         (ui/translate 0 (- (/ fsize 2.0))
                                                                       (assoc lbl :text-anchor "end")))))))))
            values labels)))))

(defn- shift-data-value
  "Shift `v` by `amount` on the axis `sc` scales.

   A number is already the place `scale/forward` reads, on any axis,
   so the amount is added straight to it. A category label has no
   number of its own until it is placed among the others, so it is
   first read as its 1-indexed place in `sc`'s domain order -- the
   same order `scale/forward` counts a bare number in -- and the
   amount is added to that place instead."
  [sc v amount]
  (cond
    (number? v) (+ (double v) amount)
    (nil? v) v
    :else (if-let [idx (scale/category-index sc v)]
            (+ idx amount)
            v)))

(defn- layer-ctx
  "The drawing context one layer is rendered with.

   A layer positioned in the data goes through the panel's scales and
   coord, as every layer always has. A value that does not go through a
   scale is already a drawing unit, and all that is left is to measure
   it from the right corner -- the panel background's top left, which
   is the panel's own origin plus its margin.

   Either axis may be the unscaled one. `{:in :drawing-area}` says it
   of both at once; `{:y {:column :b :scale false}}` says it of one, and
   then x is still read through its scale while y is a distance down
   the panel. The two are asked separately here so a layer can mix
   them.

   A layer shifted on a categorical axis (`extract/apply-shift` leaves
   `:dx`/`:dy` on the layer rather than folding it into `:xs`/`:ys`,
   since a category label carries no number to add to until it is
   placed) is shifted here instead, once the label can be read as a
   place -- see `shift-data-value`."
  [ctx layer m]
  (let [both?      (= :drawing-area (:in layer))
        x-drawn?   (or both? (:x-drawn? layer))
        y-drawn?   (or both? (:y-drawn? layer))
        nx         (:dx layer)
        ny         (:dy layer)]
    (if-not (or x-drawn? y-drawn? nx ny)
      ctx
      (let [base (:coord-fn ctx)
            ;; The scales *data* x and y are read through, which a flip
            ;; parts from the panel's drawn `:sx` and `:sy`. A shift is
            ;; written in data order, so it has to be read in data
            ;; order -- see `coord/data-axis-scales`.
            [dsx dsy] (coord/data-axis-scales (:coord-type ctx) (:sx ctx) (:sy ctx))
            shifted (if (or nx ny)
                      (fn [x y]
                        (base (if nx (shift-data-value dsx x nx) x)
                              (if ny (shift-data-value dsy y ny) y)))
                      base)]
        (if-not (or x-drawn? y-drawn?)
          (assoc ctx :coord-fn shifted)
          (let [md (double m)]
            (assoc ctx :coord-fn
                   (fn [x y]
                     (let [[bx by] (if (and x-drawn? y-drawn?)
                                     [nil nil]
                                     (shifted x y))]
                       [(if x-drawn? (+ md (double x)) bx)
                        (if y-drawn? (+ md (double y)) by)])))))))))

(defn- offset-drawables
  "Shift a layer's drawables by its `:offset-x` / `:offset-y`, in drawing
   units.

   A constant offset over a whole layer is a translation of what that
   layer drew, so it applies here, once, rather than inside each of the
   marks' renderers. The translation sits inside the clip region, so an
   offset mark is still clipped to the drawing area."
  [layer drawables]
  ;; Named for the option rather than `dx`/`dy`, which are the keys of
  ;; the shift in the axis's own units -- a different quantity applied
  ;; at a different stage.
  (let [off-x (double (or (:offset-x layer) 0))
        off-y (double (or (:offset-y layer) 0))]
    (if (and (zero? off-x) (zero? off-y))
      drawables
      [(ui/translate off-x off-y (vec drawables))])))

;; ---- Panel Rendering ----

(defn panel->membrane
  "Convert a plan panel into a membrane drawable tree.
   Takes a panel map from draft->plan and pixel dimensions.
   show-x? and show-y? control whether tick labels are drawn
   (grid lines always render). include-bg? controls whether the
   panel background rectangle is included; when the caller is
   rendering backgrounds in a separate pass (sparse grids), set
   it to false so foreground elements from earlier panels do not
   get painted over by later panels' backgrounds. cfg is the
   resolved config map."
  [panel pw ph m cfg & {:keys [show-x? show-y? include-bg? tooltip x-col-name y-col-name]
                        :or {show-x? true show-y? true include-bg? true}}]
  (let [{:keys [x-domain y-domain x-scale y-scale coord
                x-ticks y-ticks layers]} panel
        coord-type (or coord :cartesian)
        theme (:theme cfg)

        ;; Build wadogo scales from domains + pixel ranges
        x-px [m (- pw m)]
        y-px [(- ph m) m]
        sx (scale/make-scale x-domain x-px x-scale)
        sy (scale/make-scale y-domain y-px y-scale)

        ;; Coord function
        coord-fn (coord/make-coord coord-type sx sy pw ph m)

        ;; Pixel-space reprojection for arc interpolation (polar)
        coord-px (coord/make-coord-px coord-type sx sy pw ph m)

        ;; A polar panel draws its tick labels around the circle
        ;; (`render-polar-tick-labels`), not along the edges. The angle
        ;; is read around each panel's own circle, so its labels are
        ;; drawn in every panel of a facet, not on the bottom row only;
        ;; the radius, read off the left edge, keeps the outer-panel
        ;; rule, as in ggplot2.
        polar-x? (= :polar coord-type)
        polar-y? (and show-y? (= :polar coord-type))
        show-x? (and show-x? (coord/show-ticks? coord-type))
        show-y? (and show-y? (coord/show-ticks? coord-type))

        ;; Axis minimums in data space, used by bar/area marks to draw
        ;; their baseline. On linear axes with a zero-baseline mark in
        ;; play, the domain has already been extended to include zero
        ;; (compute-global-y-domain). On log axes the value is the
        ;; smallest positive value -- bars rest on the axis bottom
        ;; rather than vanishing at log(0).
        y-domain-min (if (number? (first y-domain))
                       (first y-domain)
                       0)
        x-domain-min (if (number? (first x-domain))
                       (first x-domain)
                       0)
        y-domain-max (when (number? (second y-domain)) (second y-domain))
        x-domain-max (when (number? (second x-domain)) (second x-domain))

        ;; Detect ridgeline layers and pre-compute positions (used for grid and ticks)
        ridgeline-layer (first (filter #(= :ridgeline (:mark %)) layers))
        has-ridgeline? (some? ridgeline-layer)
        ridge-pos (when has-ridgeline?
                    (mark/ridgeline-positions (:categories ridgeline-layer) ph m))

        ;; Rendering context for mark/layer->membrane
        ctx (cond-> {:coord-fn coord-fn :sx sx :sy sy
                     ;; Kept unshifted when a layer's `:dx`/`:dy` replaces
                     ;; `:coord-fn`, for where zero is drawn.
                     :panel-coord-fn coord-fn
                     :coord-type coord-type
                     :coord-px coord-px
                     :y-domain-min y-domain-min
                     :x-domain-min x-domain-min
                     :y-domain-max y-domain-max
                     :x-domain-max x-domain-max
                     ;; Whether bars or areas rest on a zero end of the
                     ;; value axis, where the text renderer keeps labels.
                     :baseline? (boolean (some (comp text/baseline-marks :mark) layers))
                     :panel-width pw :panel-height ph :margin m}
              tooltip (assoc :tooltip true
                             :x-col-name x-col-name
                             :y-col-name y-col-name))

        ;; Background
        bg-rgba (defaults/hex->rgba (:bg theme))
        background (ui/with-color bg-rgba
                     (ui/with-style ::ui/style-fill
                       (ui/translate m m (ui/rectangle (- pw m m) (- ph m m)))))

        ;; Grid -- polar gets circles + spokes; cartesian/flip get tick-aligned lines
        ;; For ridgeline panels, add horizontal guide lines at baseline positions
        grid (if (= coord-type :polar)
               (render-polar-grid pw ph m cfg coord-px sx sy x-ticks y-ticks)
               (let [base-grid (render-grid-from-ticks sx sy x-ticks y-ticks pw ph m cfg)]
                 (if has-ridgeline?
                   (let [grid-rgba (defaults/hex->rgba (:grid theme))
                         grid-w (:grid-stroke-width cfg)
                         ridge-lines (vec (for [[_ {:keys [mid]}] ridge-pos]
                                            (ui/with-color grid-rgba
                                              (ui/with-stroke-width grid-w
                                                (ui/with-style ::ui/style-stroke
                                                  (ui/path [m mid] [(- pw m) mid]))))))]
                     (vec (concat base-grid ridge-lines)))
                   base-grid)))

        ;; Data marks from plan layers, rendered once and grouped by the
        ;; clip region each mark declares (mark/mark-clip-region). Most
        ;; marks clip to the drawing area; rug-like margin marks clip to
        ;; the panel box. The decision lives with each mark, so a custom
        ;; margin mark from an extension opts in without touching this
        ;; renderer.
        marks-by-region
        (into {} (for [[region region-layers]
                       (group-by #(mark/mark-clip-region (:mark %)) layers)]
                   [region (vec (mapcat #(offset-drawables
                                          % (mark/layer->membrane % (layer-ctx ctx % m)))
                                        region-layers))]))
        marks (vec (mapcat val marks-by-region))

        ;; "No data" placeholder for cells where every layer
        ;; rendered nothing -- previously these rendered as a blank
        ;; grid with no visual indicator that the cell was empty by
        ;; design. Driving this off the rendered marks (rather than
        ;; known data slots) means custom mark types from extensions
        ;; are recognized whatever slot they store geometry in.
        no-data? (and (seq layers)
                      (empty? marks))
        no-data-label (when no-data?
                        (ui/translate (/ (double pw) 2.0)
                                      (/ (double ph) 2.0)
                                      (ui/with-color [0.5 0.5 0.5 1.0]
                                        (assoc (ui/label "no data" (ui/font nil 12))
                                               :text-anchor "middle"))))

        ;; Tick labels (conditional)
        ;; For ridgeline panels, y-tick labels must use ridgeline band positions
        ;; (with overlap padding) instead of the categorical scale positions.
        x-tick-labels (cond
                        show-x? (render-tick-labels :x x-ticks sx pw ph m cfg)
                        polar-x? (render-polar-tick-labels pw ph m cfg coord-px sx x-ticks))
        y-tick-labels (when show-y?
                        (if has-ridgeline?
                          (let [fsize (get-in cfg [:theme :font-size] (get-in defaults/defaults [:theme :font-size]))
                                tick-color [0.4 0.4 0.4 1.0]]
                            (vec (for [[cat {:keys [mid]}] ridge-pos]
                                   (let [label (defaults/fmt-category-label cat)]
                                     (ui/translate (- (double m) 3)
                                                   (- (double mid) (/ fsize 2.0))
                                                   (ui/with-color tick-color
                                                     (assoc (ui/label label (ui/font nil fsize))
                                                            :text-anchor "end")))))))
                          (render-tick-labels :y y-ticks sy pw ph m cfg)))
        y-tick-labels (if polar-y?
                        (render-tick-labels :y y-ticks (polar-radius-scale coord-px sy m) pw ph m cfg)
                        y-tick-labels)]
    ;; Clip marks so geometry extending past the domain -- a line beyond
    ;; a narrowed y-scale, say -- cannot paint outside the panel. Each
    ;; region the marks declared resolves to a rectangle, and the marks
    ;; in that region are wrapped in a scissor at it -- a Membrane
    ;; primitive (membrane.ui/scissor-view) that masks its contents to a
    ;; rectangle. :drawing-area (the grey panel background) matches
    ;; ggplot's default panel clip, so data marks do not spill into the
    ;; axis margin; :panel-box is the wider rectangle, for margin marks
    ;; like rug. Because
    ;; the scissor is a node in the membrane tree, every backend that
    ;; honours it clips identically; a single panel and a composite then
    ;; behave the same way.
    (let [region->rect (fn [region]
                         (case region
                           :panel-box [[0 0] [pw ph]]
                           ;; :drawing-area and any unknown region
                           [[m m] [(- pw m m) (- ph m m)]]))
          drawing-area-content (get marks-by-region :drawing-area [])
          other-regions (dissoc marks-by-region :drawing-area)
          scissor (fn [region content]
                    (let [[off bnd] (region->rect region)]
                      (ui/scissor-view off bnd (vec content))))
          clipped (vec
                   (concat
                    (when (seq drawing-area-content)
                      [(scissor :drawing-area drawing-area-content)])
                    (for [[region content] other-regions
                          :when (seq content)]
                      (scissor region content))))]
      (vec (concat (when include-bg? [background])
                   grid clipped
                   (when no-data-label [no-data-label])
                   x-tick-labels y-tick-labels)))))
