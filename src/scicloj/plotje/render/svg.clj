(ns scicloj.plotje.render.svg
  "Convert membrane drawable trees to SVG hiccup."
  (:require [clojure.string :as str]
            [clojure.walk :as walk]
            [membrane.ui :as ui]
            [scicloj.kindly.v4.kind :as kind]
            [scicloj.plotje.impl.defaults :as defaults]
            [scicloj.plotje.render.membrane :as membrane]
            [scicloj.plotje.render.dash]
            [scicloj.plotje.impl.render :as render])
  (:import [scicloj.plotje.render.dash WithStrokeDash])
  (:import [membrane.ui Translate WithColor WithStyle WithStrokeWidth
            Path RoundedRectangle Rectangle Label Rotate ScissorView]
           [scicloj.plotje.impl.membrane PlotjeMembrane]))

;; ---- Color helpers ----

(defn rgba->css
  "Convert [r g b] or [r g b a] to CSS rgb string and opacity."
  [[r g b a]]
  {:color (str "rgb(" (int (* 255 (double r))) ","
               (int (* 255 (double g))) ","
               (int (* 255 (double b))) ")")
   :opacity (if a (double a) 1.0)})

;; ---- Drawing context ----

(def default-ctx
  {:color [0.2 0.2 0.2 1.0]
   :style :fill
   :stroke-width 1})

(defn- clip-id
  "Id for a clip region, derived from the region's own geometry.

   clipPath ids must be unique within the HTML DOCUMENT, not merely within
   one plot: a notebook page embeds many independent SVGs and `url(#id)`
   resolves across the whole page, so an id cannot restart per plot.
   Geometry satisfies that -- ids differ wherever the regions differ, and
   coincide only where the regions are identical, in which case sharing a
   definition clips exactly the same way.

   This replaced a process-global counter, which met the uniqueness
   requirement but made every render depend on how many plots the JVM had
   drawn before it: re-rendering the readme rewrote each SVG with a new
   `plotje-clip-N` and no visual change, so a real rendering change could
   not be told from counter drift in review."
  [ox oy w h]
  (str "plotje-clip-" (Integer/toUnsignedString (hash [ox oy w h]) 36)))

;; ---- Membrane -> SVG conversion ----

(defn- fmt
  "Format a numeric value to 2 decimal places for SVG coordinates."
  [v]
  (if v
    (String/format java.util.Locale/ROOT "%.2f" (to-array [(double v)]))
    "0.00"))

(defn- points->str
  "Convert a seq of [x y] pairs to SVG points attribute string."
  [pts]
  (str/join " " (map (fn [[x y]] (str (fmt x) "," (fmt y))) pts)))

(defn- dash->str
  "Convert a `[dash gap ...]` pattern to an SVG stroke-dasharray string."
  [dash]
  (str/join " " (map #(fmt %) dash)))

(def ^:private crisp-edges-min-extent
  "The smallest extent, in drawing units, at which a filled shape is drawn
   with `crispEdges`.

   One is the measured floor. Sweeping a shape across 32 sub-pixel
   offsets in headless Chromium, `crispEdges` never erased one a whole
   drawing unit wide at device scale factor 1, and never erased one half
   a unit wide at scale factor 2; erasures begin at 0.95 units and are
   common by 0.90.

   Set to two at first, on the reasoning that a two-unit extent moves by
   at most half a unit when it snaps. That is true and cost more than it
   bought: it left every shape between one and two units anti-aliased,
   so 120 touching bars in a band 1.68 units wide showed seams -- ink
   across the row varying 145 to 177 where snapping gives a uniform 177.
   Seam removal is the whole reason this exists, and the band it was
   giving up is a band where snapping is safe."
  1.0)

(defn- crisp-edges?
  "Whether a filled polygon should be drawn with `shape-rendering
   crispEdges`.

   `crispEdges` turns off anti-aliasing and snaps edges to whole device
   pixels. On adjacent bars that is what is wanted -- it removes the
   hairline seam anti-aliasing leaves between two bars that share an edge,
   which is why it was turned on for every filled shape in the first
   place. On a shape thinner than a device pixel it is destructive: the
   two edges snap to the same pixel and the shape is drawn as nothing.

   Measured 2026-09-09 in headless Chromium, twelve bars sweeping 0.3 to
   1.4 units wide: with `crispEdges`, two vanished outright and the ten
   that survived were all drawn one device pixel wide at full opacity, so
   a bar four times wider than its neighbour looked identical to it.
   Without it, each bar painted the one or two device pixels it touches
   at an opacity totalling its width -- ink over that of a solid device
   pixel came to the bar's own width, within one percent across the whole
   sweep. That is the honest drawing of a shape smaller than the grid it
   is drawn on.

   The threshold is in drawing units while the snapping is to device
   pixels, and the two coincide only at the plot's natural size on a
   standard-resolution display. The writer knows the first and cannot
   know the second, so the threshold is the floor measured at the worst
   of the two: scale factor 1, where one drawing unit is one device
   pixel. A high-resolution display only makes the same shape wider in
   device pixels and safer to snap.

   So the rule is by extent, not by mark: any filled shape at least
   `crisp-edges-min-extent` in both directions is snapped, and anything
   thinner is left to anti-alias. A long diagonal or curved fill differs
   little either way -- measured in the same run, an anti-aliased slope
   and a `crispEdges` one differ by one shade over a two-pixel band.

   A triangle is the exception, and is never snapped. It shares no edge
   with a neighbour, so it has no seam to remove, and at the size of an
   arrow head or a triangle marker -- a few units across, every edge
   diagonal -- snapping draws it as a block of whole pixels: measured
   2026-09-26, an arrow head ten times enlarged was a jagged block beside
   the smooth line it ends."
  [pts]
  (let [xs (map first pts)
        ys (map second pts)]
    (and (seq pts)
         (> (count (distinct pts)) 3)
         (>= (- (double (apply max xs)) (double (apply min xs)))
             crisp-edges-min-extent)
         (>= (- (double (apply max ys)) (double (apply min ys)))
             crisp-edges-min-extent))))

(defn- apply-style-attrs
  "Generate SVG attributes from drawing context for a shape element."
  [ctx]
  (let [{:keys [color opacity]} (rgba->css (:color ctx))
        style (:style ctx)]
    (case style
      :fill {:fill color :fill-opacity opacity :stroke "none"}
      :stroke {:fill "none" :stroke color :stroke-opacity opacity
               :stroke-width (:stroke-width ctx)}
      :stroke-and-fill {:fill color :fill-opacity opacity
                        :stroke color :stroke-opacity opacity
                        :stroke-width (:stroke-width ctx)}
      {:fill color :fill-opacity opacity :stroke "none"})))

(declare membrane->svg)

(defprotocol ToSVG
  "Convert a membrane drawable element to SVG hiccup."
  (-to-svg [elem ctx]))

(declare hiccup->html)

(defn- data-attrs
  "Extract data-* attributes from extra keys on a membrane element.

   A tooltip written as hiccup travels under its own attribute. Two
   attributes rather than one flag, so that the page can tell markup
   from text by which key it found: only what went through
   `hiccup->html` is ever inserted as markup, and a plain string stays
   text however it is spelled."
  [elem]
  (let [tip (:tooltip elem)]
    (cond-> {}
      (:row-idx elem) (assoc :data-row-idx (:row-idx elem))
      (and tip (vector? tip)) (assoc :data-tooltip-html (hiccup->html tip))
      (and tip (not (vector? tip))) (assoc :data-tooltip tip)
      (:legend elem) (assoc :data-legend "true"))))

(extend-protocol ToSVG
  Translate
  (-to-svg [elem ctx]
    (let [{:keys [x y drawable]} elem
          inner (membrane->svg drawable ctx)
          attrs (merge {:transform (str "translate(" (fmt x) "," (fmt y) ")")}
                       (data-attrs elem))]
      (when inner
        [:g attrs inner])))

  Rotate
  (-to-svg [elem ctx]
    (let [{:keys [degrees drawable]} elem
          inner (membrane->svg drawable ctx)]
      (when inner
        [:g {:transform (str "rotate(" (fmt degrees) ")")}
         inner])))

  WithColor
  (-to-svg [elem ctx]
    (let [{:keys [color drawables]} elem
          ctx' (assoc ctx :color color)
          children (keep #(membrane->svg % ctx') drawables)]
      (when (seq children)
        (into [:g] children))))

  WithStyle
  (-to-svg [elem ctx]
    (let [{:keys [style drawables]} elem
          style-key (case style
                      :membrane.ui/style-fill :fill
                      :membrane.ui/style-stroke :stroke
                      :membrane.ui/style-stroke-and-fill :stroke-and-fill
                      :fill)
          ctx' (assoc ctx :style style-key)
          children (keep #(membrane->svg % ctx') drawables)]
      (when (seq children)
        (into [:g] children))))

  WithStrokeWidth
  (-to-svg [elem ctx]
    (let [{:keys [stroke-width drawables]} elem
          ctx' (assoc ctx :stroke-width stroke-width)
          children (keep #(membrane->svg % ctx') drawables)]
      (when (seq children)
        (into [:g] children))))

  WithStrokeDash
  (-to-svg [elem ctx]
    (let [{:keys [dash drawables]} elem
          ctx' (assoc ctx :dash dash)
          children (keep #(membrane->svg % ctx') drawables)]
      (when (seq children)
        (into [:g] children))))

  Path
  (-to-svg [elem ctx]
    (let [pts (:points elem)
          dash (:dash ctx)
          attrs (cond-> (apply-style-attrs ctx)
                  dash (assoc :stroke-dasharray (dash->str dash)))]
      (if (= :stroke (:style ctx))
        [:polyline (assoc attrs :points (points->str pts))]
        [:polygon (cond-> (assoc attrs :points (points->str pts))
                    (crisp-edges? pts)
                    (assoc :shape-rendering "crispEdges"))])))

  RoundedRectangle
  (-to-svg [elem ctx]
    (let [{:keys [width height border-radius]} elem
          attrs (apply-style-attrs ctx)]
      [:rect (merge attrs {:x 0 :y 0 :width width :height height
                           :rx border-radius :ry border-radius})]))

  Rectangle
  (-to-svg [elem ctx]
    ;; A filled rectangle -- a heatmap tile -- is snapped by the rule a
    ;; filled polygon is (`crisp-edges?`), so neighbouring tiles of one
    ;; colour meet with no seam, as neighbouring bars do.
    (let [{:keys [width height]} elem
          attrs (apply-style-attrs ctx)]
      [:rect (cond-> (merge attrs {:x 0 :y 0 :width width :height height})
               (and (not= :stroke (:style ctx))
                    (crisp-edges? [[0 0] [width 0] [width height] [0 height]]))
               (assoc :shape-rendering "crispEdges"))]))

  Label
  (-to-svg [elem ctx]
    (let [{:keys [text font]} elem
          {:keys [color opacity]} (rgba->css (:color ctx))
          font-size (if font (:size font) 14)
          font-name (when font (:name font))
          text-anchor (:text-anchor elem)]
      [:text (cond-> {:fill color :fill-opacity opacity
                      :font-size font-size
                      :dominant-baseline "hanging"}
               font-name (assoc :font-family font-name)
               ;; Membrane's Font carries weight and slant; only the styled
               ;; values are emitted so plain text keeps its current attributes.
               (= :bold (:weight font)) (assoc :font-weight "bold")
               (= :italic (:slant font)) (assoc :font-style "italic")
               text-anchor (assoc :text-anchor text-anchor))
       text]))

  ScissorView
  (-to-svg [elem ctx]
    (let [{:keys [offset bounds drawable]} elem
          [ox oy] offset
          [w h] bounds
          inner (membrane->svg drawable ctx)]
      (when inner
        (let [id (clip-id ox oy w h)]
          [:g {}
           [:clipPath {:id id}
            [:rect {:x (fmt ox) :y (fmt oy)
                    :width (fmt w) :height (fmt h)}]]
           [:g {:clip-path (str "url(#" id ")")} inner]]))))

  PlotjeMembrane
  (-to-svg [elem ctx]
    (membrane->svg (ui/children elem) ctx))

  Object
  (-to-svg [_ _ctx] nil))

(defn membrane->svg
  "Convert a membrane drawable element to SVG hiccup.
   ctx tracks inherited drawing state (color, style, stroke-width)."
  ([elem] (membrane->svg elem default-ctx))
  ([elem ctx]
   (cond
     (nil? elem) nil
     (sequential? elem)
     (let [children (keep #(membrane->svg % ctx) elem)]
       (when (seq children)
         (if (= 1 (count children))
           (first children)
           (into [:g] children))))
     :else (-to-svg elem ctx))))

;; ---- Wrap in SVG root ----

(defn wrap-svg
  "Wrap SVG hiccup body in an <svg> root element."
  ([width height body]
   (wrap-svg width height body nil))
  ([width height body title]
   (let [attrs (cond-> {:xmlns "http://www.w3.org/2000/svg"
                        :width width :height height
                        :viewBox (str "0 0 " width " " height)
                        :role "img"
                        :class "plotje-plot"
                        :font-family "system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif"}
                 title (assoc :aria-label title))]
     [:svg attrs body])))

;; ---- Plan -> Membrane (drawable tree) ----

;; Membrane-building code lives in render/membrane.clj.
;; This namespace handles membrane -> SVG conversion only.

;; ---- plan->plot :svg ----

;; ---- Tooltip interactivity ----

(def ^:private tooltip-css
  ".nsk-tooltip { display:none; position:absolute; pointer-events:none; background:rgba(0,0,0,0.8); color:#fff; padding:6px 10px; border-radius:4px; font-family:sans-serif; font-size:13px; white-space:pre-line; max-width:320px; z-index:10; }")

(defn- tooltip-script
  "Scittle script for tooltips on elements with data-tooltip attribute.
   Uses .closest() to walk up the DOM from the event target."
  [div-id]
  (list 'let ['container (list '.getElementById 'js/document div-id)
              'svg '(.querySelector container "svg")
              'tip-el '(.createElement js/document "div")]
        '(set! (.-className tip-el) "nsk-tooltip")
        '(.appendChild container tip-el)
        ;; Either attribute wakes the tooltip, and which one was found
        ;; decides how it is written: `data-tooltip-html` holds markup
        ;; the writer produced through `hiccup->html`, whose text was
        ;; escaped on the way; `data-tooltip` holds text and is written
        ;; as text, so a string spelling out a tag shows that tag.
        '(let [show! (fn [e]
                       (when-let [el (.closest (.-target e)
                                               "[data-tooltip],[data-tooltip-html]")]
                         (let [html (.getAttribute el "data-tooltip-html")
                               text (.getAttribute el "data-tooltip")]
                           (when (or html text)
                             (if html
                               (set! (.-innerHTML tip-el) html)
                               (set! (.-textContent tip-el) text))
                             (set! (.. tip-el -style -display) "block")))))
               hide! (fn [_]
                       (set! (.. tip-el -style -display) "none"))
               move! (fn [e]
                       (let [r (.getBoundingClientRect container)
                             x (+ (- (.-clientX e) (.-left r)) 12)
                             y (+ (- (.-clientY e) (.-top r)) 12)]
                         (set! (.. tip-el -style -left) (str x "px"))
                         (set! (.. tip-el -style -top) (str y "px"))))]
           (.addEventListener svg "mouseover" show!)
           (.addEventListener svg "mouseout" hide!)
           (.addEventListener svg "mousemove" move!))))

(def ^:private brush-css
  ".nsk-brush-sel { position:absolute; pointer-events:none; box-sizing:border-box; background:rgba(100,100,255,0.2); border:1px solid #66f; z-index:5; }")

(defn- brush-script
  "Scittle script for drag-to-select brush interaction on data points.
   Drag creates a selection rectangle; points inside are highlighted,
   others dimmed. Tiny drag (< 3px) resets all to default opacity.
   Cross-panel: selection by data-row-idx works across all panels.

   Every coordinate here is a CSS pixel measured from the container's top
   left -- the unit a mouse event reports, and the unit
   `getBoundingClientRect` answers in. The selection rectangle is an
   absolutely positioned div rather than an SVG rect because an SVG rect's
   `x`/`y`/`width`/`height` are user units, which equal CSS pixels only
   while the SVG renders at exactly its viewBox size: under a
   `max-width: 100%` that scaled the plot to half size, the marquee was
   drawn at half the drag, in the wrong place."
  [div-id]
  (list 'let ['container (list '.getElementById 'js/document div-id)
              'svg '(.querySelector container "svg")
              'pts '(.querySelectorAll svg "[data-row-idx]")
              'state '(atom {:drag false :x0 0 :y0 0 :x1 0 :y1 0 :sel nil})]
        '(.addEventListener svg "mousedown"
                            (fn [e]
                              (let [r (.getBoundingClientRect container)
                                    x0 (- (.-clientX e) (.-left r))
                                    y0 (- (.-clientY e) (.-top r))
                                    sel (.createElement js/document "div")]
                                (set! (.-className sel) "nsk-brush-sel")
                                (.appendChild container sel)
                                (reset! state {:drag true :x0 x0 :y0 y0 :x1 x0 :y1 y0 :sel sel}))))
        '(.addEventListener svg "mousemove"
                            (fn [e]
                              (when (:drag @state)
                                (let [r (.getBoundingClientRect container)
                                      x1 (- (.-clientX e) (.-left r))
                                      y1 (- (.-clientY e) (.-top r))
                                      {:keys [x0 y0 sel]} (swap! state assoc :x1 x1 :y1 y1)]
                                  (set! (.. sel -style -left) (str (min x0 x1) "px"))
                                  (set! (.. sel -style -top) (str (min y0 y1) "px"))
                                  (set! (.. sel -style -width) (str (js/Math.abs (- x1 x0)) "px"))
                                  (set! (.. sel -style -height) (str (js/Math.abs (- y1 y0)) "px"))))))
        '(.addEventListener svg "mouseup"
                            (fn [e]
                              (when (:drag @state)
                                (let [{:keys [x0 y0 x1 y1 sel]} (swap! state assoc :drag false)
                                      bx (min x0 x1)
                                      by (min y0 y1)
                                      bw (js/Math.abs (- x1 x0))
                                      bh (js/Math.abs (- y1 y0))]
                                  (.removeChild container sel)
                                  (if (and (< bw 3) (< bh 3))
                                    (.forEach pts (fn [p] (.setAttribute p "opacity" "0.7")))
                                    (let [cr (.getBoundingClientRect container)
                                          selected (atom #{})]
                                      (.forEach pts
                                                (fn [p]
                                                  (let [pr (.getBoundingClientRect p)
                                                        cx (- (+ (.-left pr) (/ (.-width pr) 2)) (.-left cr))
                                                        cy (- (+ (.-top pr) (/ (.-height pr) 2)) (.-top cr))]
                                                    (when (and (>= cx bx) (<= cx (+ bx bw))
                                                               (>= cy by) (<= cy (+ by bh)))
                                                      (swap! selected conj (.getAttribute p "data-row-idx"))))))
                                      (if (zero? (count @selected))
                                        (.forEach pts (fn [p] (.setAttribute p "opacity" "0.7")))
                                        (.forEach pts
                                                  (fn [p]
                                                    (if (contains? @selected (.getAttribute p "data-row-idx"))
                                                      (.setAttribute p "opacity" "1.0")
                                                      (.setAttribute p "opacity" "0.15")))))))))))))

(defmethod render/membrane->plot :svg [membrane-tree _ opts]
  (let [total-width (or (ui/width membrane-tree) (:total-width opts))
        total-height (or (ui/height membrane-tree) (:total-height opts))
        title (or (:plotje/title membrane-tree) (:title opts))
        ;; The membrane's own flag as well as the render options': a
        ;; `:tooltip` mapping turns tooltips on at plan time, and the
        ;; page needs the script and stylesheet either way.
        tooltip (or (:tooltip opts) (:plotje/tooltip membrane-tree))
        brush (:brush opts)
        svg-body (membrane->svg membrane-tree)
        svg (wrap-svg total-width total-height svg-body title)
        ;; `:plotje/standalone` is set by `pj/save`: a file holds one
        ;; `<svg>` element, and the wrapper below -- a `div` with a
        ;; stylesheet, and script siblings -- is a page fragment, which
        ;; written to a `.svg` file made it fail to parse (issue #64).
        interactive? (and (or tooltip brush)
                          (not (:plotje/standalone opts)))]
    (if interactive?
      (let [div-id (str "nsk-" (hash [total-width total-height title (count svg-body)]))
            css-parts (cond-> []
                        tooltip (conj tooltip-css)
                        brush (conj brush-css))]
        ;; The scripts are siblings of the plot rather than children of
        ;; it. `:kind/hiccup2` escapes every string it renders, which is
        ;; what carries a category named R&D to the page as text -- and a
        ;; script body is a string like any other, so a script nested in
        ;; that subtree reaches the browser with `&quot;` where it wrote
        ;; `"`. A script element's content is raw text in HTML, so nothing
        ;; decodes those entities back and Scittle never reads the form.
        ;; A fragment renders each part under its own kind: the plot
        ;; escapes, the scripts do not. `:kind/scittle` also has to be
        ;; asked for here, because Clay only recognizes a bare list as
        ;; script when walking inside hiccup.
        (kind/fragment
         (into [(kind/hiccup2
                 [:div {:id div-id
                        :style {:position "relative" :display "inline-block"}}
                  [:style (apply str css-parts)]
                  svg])]
               (cond-> []
                 tooltip (conj (kind/scittle (tooltip-script div-id)))
                 brush (conj (kind/scittle (brush-script div-id)))))))
      (kind/hiccup2 svg))))

(defmethod render/plan->plot :svg [plan fmt opts]
  (render/warn-interaction-ignored! plan fmt opts)
  ;; The whole opts map, not a select-keys list of it. The list dates
  ;; from a `plan->membrane` that took keyword arguments and was applied
  ;; over `(mapcat identity render-opts)`, where splatting arbitrary keys
  ;; into a fixed signature would not have worked. That signature became
  ;; a plain opts map, and `defaults/resolve-config` already forwards
  ;; only the keys it recognizes -- so the list stopped doing anything
  ;; but drop configuration nobody had thought to add to it.
  ;;
  ;; `pj/save` is the only caller, so what the list omitted was honored
  ;; on screen and silently missing from the file: `:thousands-separator`
  ;; grouped an axis and not the legend beside it, and a title asked for
  ;; at 30 was written at 15.
  (let [membrane-tree (membrane/plan->membrane plan opts)]
    (render/membrane->plot membrane-tree :svg
                           (assoc opts
                                  :total-width (:total-width plan)
                                  :total-height (:total-height plan)
                                  :title (:title plan)))))

;; ---- SVG inspection ----

(defn- collect-elements
  "Walk SVG hiccup and collect all elements matching a tag keyword."
  [svg tag]
  (let [result (atom [])]
    (walk/postwalk
     (fn [x]
       (when (and (vector? x) (= tag (first x)) (map? (second x)))
         (swap! result conj x))
       x)
     svg)
    @result))

(defn- collect-elements-excluding-legend
  "Walk SVG hiccup and collect elements matching a tag, excluding those
   inside <g data-legend=\"true\"> groups."
  [svg tag]
  (let [result (atom [])]
    (letfn [(walk-node [x in-legend?]
              (cond
                (and (vector? x) (= :g (first x)) (map? (second x))
                     (= "true" (get (second x) :data-legend)))
                nil ;; skip entire legend subtree

                (and (vector? x) (= :clipPath (first x)))
                nil ;; skip clip-path definitions -- their rect is a
                    ;; clip region, not a drawn shape

                (and (vector? x) (= tag (first x)) (map? (second x))
                     (not in-legend?))
                (do (swap! result conj x)
                    (doseq [child (rest (rest x))]
                      (walk-node child in-legend?)))

                (vector? x)
                (doseq [child x]
                  (walk-node child in-legend?))

                :else nil))]
      (walk-node svg false))
    @result))

(defn- escape-xml
  "Escape special characters for XML/SVG content."
  [s]
  (-> (str s)
      (str/replace "&" "&amp;")
      (str/replace "<" "&lt;")
      (str/replace ">" "&gt;")
      (str/replace "\"" "&quot;")))

(def ^:private void-html-tags
  "HTML elements that close themselves. `[:br]` is the one a tooltip
   reaches for; the rest are here so a writer who uses one is not given
   a stray closing tag."
  #{:area :base :br :col :embed :hr :img :input :link :meta :param
    :source :track :wbr})

(defn hiccup->html
  "A hiccup vector as an HTML string, for a tooltip that carries markup.

   **Text is escaped and structure is not.** The tags and attributes are
   the writer's, written in their own code; every string that reaches
   the page as content goes through `escape-xml` first. So a tooltip
   built from a column -- `[:b (:name row)]` -- carries a name holding
   `<script>` to the page as those eight characters, while the `:b` the
   writer typed is a bold element. That is the same boundary a hiccup
   library draws, and it is the one that matters here: the markup is
   code, the content is data.

   Handles a tag, an optional attribute map, and any nesting of
   vectors, seqs, strings and numbers. Nil children are dropped, as
   hiccup drops them."
  [node]
  (letfn [(attrs->str [m]
            (apply str (for [[k v] m
                             :when (some? v)]
                         (str " " (name k) "=\"" (escape-xml v) "\""))))
          (render [n]
            (cond
              (nil? n) ""
              (vector? n)
              (let [[tag & more] n
                    attrs (when (map? (first more)) (first more))
                    children (if attrs (rest more) more)
                    tag-name (name tag)]
                (if (contains? void-html-tags tag)
                  (str "<" tag-name (attrs->str attrs) ">")
                  (str "<" tag-name (attrs->str attrs) ">"
                       (apply str (map render children))
                       "</" tag-name ">")))
              (sequential? n) (apply str (map render n))
              :else (escape-xml n)))]
    (render node)))

(defn- format-num
  "Format a number for SVG output. Avoids floating-point noise like
   `300.00000000000006` while preserving legitimate small values like
   `0.0001` (which would lose precision under a 3-decimal rounding).
   Integer-valued doubles are emitted without a decimal point; other
   values use up to 6 decimals with trailing zeros stripped. The ROOT
   locale avoids the comma-as-decimal-separator issue some JVMs default
   to, which would produce invalid SVG."
  [^double x]
  (cond
    (or (Double/isNaN x) (Double/isInfinite x))
    (str x)

    ;; Collapse -0.0 to 0 so the string form is canonical.
    (zero? x)
    "0"

    ;; Integer-valued doubles that fit in a long: emit without decimal
    ;; point. Huge integer doubles fall through to the else branch and
    ;; use %f (no scientific notation in SVG).
    (and (== x (Math/floor x))
         (>= x Long/MIN_VALUE) (<= x Long/MAX_VALUE))
    (str (long x))

    :else
    (let [s (String/format java.util.Locale/ROOT "%.6f" (object-array [x]))]
      ;; Strip trailing zeros and, if present, the lone decimal point.
      (-> s
          (str/replace #"0+$" "")
          (str/replace #"\.$" "")))))

(defn- attr-val->str
  "Stringify an attribute value. Numbers go through `format-num`; strings
   are XML-escaped; everything else falls back to `str`."
  [v]
  (cond
    (string? v) (escape-xml v)
    (number? v) (format-num (double v))
    :else (str v)))

(defn- attrs->str
  "Convert a map of attributes to an SVG attribute string. Keys are
   sorted by name so the output is deterministic regardless of map type
   (PersistentArrayMap vs PersistentHashMap, which differs at >8 keys
   and depends on hash order)."
  [attrs]
  (when (seq attrs)
    (str/join " " (for [[k v] (sort-by (comp name key) attrs)
                        :when (some? v)]
                    (str (name k) "=\"" (attr-val->str v) "\"")))))

(defn hiccup->svg-str
  "Convert SVG hiccup to an SVG string.
   Handles the subset of hiccup used by plotje:
   vectors with tag + optional attrs map + children."
  [elem]
  (cond
    (nil? elem) ""
    (string? elem) (escape-xml elem)
    (number? elem) (str elem)
    (and (vector? elem) (keyword? (first elem)))
    (let [tag (name (first elem))
          has-attrs? (map? (second elem))
          attrs (when has-attrs? (second elem))
          children (if has-attrs? (drop 2 elem) (rest elem))
          attrs-s (attrs->str attrs)]
      (if (seq children)
        (str "<" tag (when attrs-s (str " " attrs-s)) ">"
             (str/join "" (map hiccup->svg-str children))
             "</" tag ">")
        (str "<" tag (when attrs-s (str " " attrs-s)) "/>")))
    (sequential? elem)
    (str/join "" (map hiccup->svg-str elem))
    :else (str elem)))

(defn svg-summary
  "Extract structural summary from SVG hiccup for testing.
   Returns a map with :width, :height, :panels, :points, :lines,
   :dashed-lines, :polygons, :tiles, :visible-tiles, :texts, :colors,
   :sizes, :alphas, :dash-patterns, and :shapes -- useful for asserting
   plot structure and that aesthetic mappings (color/size/alpha/shape)
   took effect.
   (svg-summary (plot pose))  -- summary of rendered SVG

   Structure counts:
   :panels  -- number of plot panels (large background rectangles)
   :points  -- number of data point markers drawn as small rounded rects:
              circle and `:square` shape symbols. The `:triangle` and
              `:diamond` symbols draw as paths and count under :polygons,
              so a shape-mapped scatter splits across the two counts.
              Every marker sits on a square bounding box, which is what
              distinguishes one from a label's background box
   :lines   -- number of non-grid polylines (data lines, rules, whiskers)
   :dashed-lines -- number of polylines with a stroke-dasharray (dashed/dotted
                   lines, dashed rules, dashed area outlines)
   :polygons -- number of filled polygons (bars, histogram bins, areas, violins)
   :tiles   -- number of heatmap tile rectangles (small rects without border-radius)
   :visible-tiles -- tiles with positive width and height (excludes degenerate zero-extent tiles)
   :clips   -- number of clipPath definitions (one per panel per clip region in use: the drawing area for data marks, plus the panel box when a margin mark such as rug is present)
   :texts   -- vector of all text content strings
   :bold-texts -- number of texts drawn with :font-weight :bold
   :italic-texts -- number of texts drawn with :font-style :italic
   :label-boxes -- number of text background boxes, one per boxed label
                  (from `pj/lay-label`, or `pj/lay-text` with `:box`)

   Aesthetic-coverage sets (extracted across data shapes only;
   theme/legend/axis chrome is excluded):
   :colors  -- sorted set of distinct fill/stroke colors
   :sizes   -- sorted set of distinct positive point :rx values. A `:square`
              marker draws with an :rx of 0 whatever its size, so squares
              are counted in :points but contribute nothing here
   :alphas  -- sorted set of distinct non-default opacity values
   :dash-patterns -- sorted set of distinct stroke-dasharray strings (the
                    dash/gap pattern, in pixels; :dashed and :dotted differ)
   :shapes  -- sorted set of distinct SVG element types used by data marks

   Accepts an optional theme map to detect grid-colored polylines correctly
   when a custom theme is used."
  ([svg] (svg-summary svg nil))
  ([svg theme]
   (let [attrs (when (and (vector? svg) (map? (second svg))) (second svg))
         ;; Grid color from theme -- used to filter grid polylines
         the-theme (or theme defaults/theme)
         grid-hex (:grid the-theme)
         grid-color (str "rgb(" (str/join ","
                                          (mapv #(int (* 255 (double %)))
                                                (take 3 (defaults/hex->rgba grid-hex)))) ")")
         ;; Background color from theme -- used to identify panel rects
         bg-hex (:bg the-theme)
         bg-color (str "rgb(" (str/join ","
                                        (mapv #(int (* 255 (double %)))
                                              (take 3 (defaults/hex->rgba bg-hex)))) ")")
         ;; Collect rects excluding those inside data-legend groups.
         ;; Every legend is drawn inside one, so this is what separates
         ;; a legend swatch from a mark. Telling them apart by the
         ;; swatch's size as well dropped every point drawn at that
         ;; size: `{:size 4}` gave `:points 0`.
         rects (collect-elements-excluding-legend svg :rect)
         ;; Polygons and polylines skip legend subtrees for the same
         ;; reason rects do: a legend key that draws a triangle, diamond,
         ;; plus or cross emits a polygon, and legend chrome is not data.
         polylines (collect-elements-excluding-legend svg :polyline)
         polygons (collect-elements-excluding-legend svg :polygon)
         texts (collect-elements svg :text)
         ;; Panels: rects filled with the theme's background color.
         ;; Under the total-dimensions layout semantics, panel inner
         ;; rects can be as small as 20-30px in dense facet grids, so
         ;; we no longer require a 50px minimum -- the bg-color match
         ;; is strong enough on its own, since no regular tile has
         ;; theme-bg color as its data-derived fill.
         panel-rects (filter #(let [a (second %)]
                                (and (nil? (:rx a))
                                     (number? (:width a))
                                     (number? (:height a))
                                     (= bg-color (:fill a))))
                             rects)
         panel-set (set panel-rects)
         ;; Points: rects carrying an rx. Point markers render as rounded
         ;; rectangles, which always emit an rx -- a circle's rx is its radius, a :square marker's rx
         ;; is 0. Tiles and panels render as plain rectangles and carry no
         ;; rx at all, so the presence of the attribute (not its sign) is
         ;; what separates a point from a tile. Testing pos? here dropped
         ;; every square marker from the summary: it failed this filter and
         ;; the nil? test in tile-rects below, landing in no bucket.
         ;; A point marker is always drawn on a square bounding box
         ;; (`ui/rounded-rectangle d d r` for every shape symbol), so
         ;; requiring width = height separates markers from a label's
         ;; background box, which also carries an rx but is wider than it
         ;; is tall.
         square-rect? (fn [a] (and (number? (:width a)) (number? (:height a))
                                   (== (double (:width a)) (double (:height a)))))
         data-rects (filter #(let [a (second %)]
                               (and (number? (:rx a))
                                    (square-rect? a)))
                            rects)
         ;; Label boxes: rounded rects that are not square. Each label draws
         ;; a filled box and a stroked border over it; counting only the
         ;; filled one reports one box per label.
         label-box-rects (filter #(let [a (second %)]
                                    (and (number? (:rx a))
                                         (not (square-rect? a))
                                         (not= "none" (:fill a))))
                                 rects)
         ;; Tiles: rects without rx that are not panels or legend swatches
         tile-rects (filter #(let [a (second %)]
                               (and (not (panel-set %))
                                    (nil? (:rx a))
                                    (number? (:width a))
                                    (number? (:height a))))
                            rects)
         ;; Visible tiles: tiles with positive width and height
         visible-tile-rects (filter #(let [a (second %)]
                                       (and (pos? (double (:width a)))
                                            (pos? (double (:height a)))))
                                    tile-rects)
         ;; Lines: filter out grid-colored polylines (theme-derived)
         data-polylines (remove #(= grid-color (get (second %) :stroke)) polylines)
         ;; Dashed strokes: any polyline carrying a stroke-dasharray
         ;; (dashed/dotted lines, rules, and area outlines). Grid lines
         ;; are never dashed, so no theme filtering is needed.
         dashed-polylines (filter #(:stroke-dasharray (second %)) polylines)
         dash-patterns (->> dashed-polylines
                            (map #(:stroke-dasharray (second %)))
                            (into (sorted-set)))
         ;; Aesthetic coverage: extract user-visible color/size/alpha/
         ;; shape variety across data shapes. Useful for asserting that
         ;; mapping a column to an aesthetic actually took effect (a
         ;; regression that silently dropped :color "#hex" or
         ;; :size 10 wouldn't change point counts but WOULD reduce
         ;; these sets to a single default value).
         data-shapes (concat data-rects data-polylines polygons
                             visible-tile-rects)
         data-attrs  (map second data-shapes)
         non-default-color? (fn [c] (and c (not= c grid-color) (not= c bg-color)))
         data-colors (->> data-attrs
                          (mapcat (juxt :fill :stroke))
                          (filter non-default-color?)
                          (into (sorted-set)))
         data-sizes  (->> data-rects
                          (map second)
                          (keep :rx)
                          (map double)
                          (filter pos?)
                          (into (sorted-set)))
         data-alphas (->> data-attrs
                          (mapcat (juxt :fill-opacity :stroke-opacity))
                          (keep identity)
                          (map double)
                          ;; Drop the default fully-opaque value so the
                          ;; set reports user-set alphas, not noise.
                          (remove #(== 1.0 %))
                          (into (sorted-set)))
         data-prims  (->> data-shapes
                          (map first)
                          (into (sorted-set)))]
     {:width (:width attrs)
      :height (:height attrs)
      :panels (count panel-rects)
      :points (count data-rects)
      :lines (count data-polylines)
      :dashed-lines (count dashed-polylines)
      :dash-patterns dash-patterns
      :polygons (count polygons)
      :tiles (count tile-rects)
      :visible-tiles (count visible-tile-rects)
      :clips (count (collect-elements svg :clipPath))
      :texts (mapv last texts)
      :bold-texts (count (filter #(= "bold" (:font-weight (second %))) texts))
      :italic-texts (count (filter #(= "italic" (:font-style (second %))) texts))
      :label-boxes (count label-box-rects)
      :colors data-colors
      :sizes data-sizes
      :alphas data-alphas
      :shapes data-prims})))
