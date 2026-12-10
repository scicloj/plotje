;; # Interactivity
;;
;; Plotje produces SVG hiccup, and offers interaction in two ways:
;;
;; - **Built-in**: pass `:tooltip true` or `:brush true` in the plot
;;   options. Plotje injects `data-tooltip` / `data-row-idx`
;;   attributes on the points, interval bars and segments it draws, and
;;   includes the matching browser-side script automatically.
;; - **Custom wrappers**: wrap the SVG output with `kind/hiccup`
;;   plus a small `[:script ...]` form for behaviours not built in
;;   (for example, a save-as-PNG button).
;;
;; The static Markdown render of this notebook shows the SVGs as
;; flat images. Open the HTML rendering to see the interactions
;; live.
;;
;; Both kinds of interaction run in a browser reading the figure, so SVG
;; is the only format that carries them -- see
;; [Formats that draw interaction](#formats-that-draw-interaction) at
;; the end of the chapter.

(ns plotje-book.interactivity
  (:require
   ;; Tablecloth -- dataset manipulation
   [tablecloth.api :as tc]
   ;; rdatasets -- bundled R datasets
   [scicloj.metamorph.ml.rdatasets :as rdatasets]
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]
   ;; Plotje -- composable plotting
   [scicloj.plotje.api :as pj]))

;; ## Tooltips
;;
;; Pass `:tooltip true` to `pj/options` and every point gets
;; a `data-tooltip` attribute holding its column values. A small
;; embedded script renders the tooltip on hover -- no extra setup.
;; The layers of `pj/lay-point`, `pj/lay-interval-h` and
;; `pj/lay-segment` carry a tooltip, whether the text is the built-in one
;; or a mapped column. A tooltip written on any other layer type is
;; accepted and draws none, which
;; [Known Limitations](./plotje_book.known_limitations.html#marks)
;; records.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:title "Hover over a point for column values"
                 :tooltip true
                 :height 320}))

(kind/test-last [(fn [pose]
                   (let [s (str (pj/plot pose))]
                     (and (re-find #":data-tooltip" s)
                          (re-find #"nsk-tooltip" s)
                          ;; a segment carries the built-in text and a
                          ;; mapped column, and a line carries neither
                          (let [trips {:start [1 2] :end [3 4] :km [5 6] :name ["p" "q"]}
                                tips (fn [p] (count (re-seq #":data-tooltip" (str (pj/plot p)))))]
                            (= [2 2 0]
                               [(tips (-> trips
                                          (pj/lay-segment :start :km {:x-end :end})
                                          (pj/options {:tooltip true})))
                                (tips (pj/lay-segment trips :start :km
                                                      {:x-end :end :tooltip :name}))
                                (tips (pj/lay-line trips :start :km
                                                   {:tooltip :name}))])))))])

;; A tooltip written on a layer that draws none warns, and the warning
;; lists the marks that do:

(with-out-str
  (pj/plot (pj/lay-line {:day [1 2 3] :visits [3 5 4] :note ["a" "b" "c"]}
                        :day :visits {:tooltip :note})))

(kind/test-last
 [(fn [out] (re-find #"The marks that do: :interval-h, :point, :segment" out))])

;; The cells of `pj/arrange` carry their tooltips as a pose alone does.
;; Hover over a point in either cell:

(pj/arrange [(-> (rdatasets/datasets-iris)
                 (pj/lay-point :sepal-length :sepal-width {:tooltip :species}))
             (-> (rdatasets/datasets-iris)
                 (pj/lay-point :petal-length :petal-width {:tooltip :species}))])

(kind/test-last
 [(fn [v] (let [s (str (pj/plot v))]
            (and (= 300 (count (re-seq #":data-tooltip" s)))
                 (re-find #"nsk-tooltip" s))))])

;; ### Writing the tooltip yourself
;;
;; The built-in text names the columns the layer drew and their values,
;; which is right for exploring and wrong as soon as the numbers need
;; presenting -- a currency sign, a thousands separator, a percentage,
;; 1,653,346 read as 1.7M, or a column the plot does not draw at all.
;;
;; Rather than a formatting option per case, `:tooltip` is an aesthetic
;; like any other, mapped to a column whose values are the text each
;; point shows. Building that column is ordinary data work, with the whole
;; language available.

(def sales
  (tc/dataset {:month   ["Jan" "Feb" "Mar" "Apr"]
               :revenue [1653346 2410880 987654 3120500]
               :margin  [0.184 0.223 0.161 0.207]}))

sales

;; The tooltip column is built with the same tools any other column is.
;; A newline in the string breaks the line on the page.

(def sales-labelled
  (tc/add-column sales :hover
                 #(map (fn [month revenue margin]
                         (str month "\n"
                              (format "%.1fM" (/ (double revenue) 1e6))
                              " at " (format "%.1f%%" (* 100.0 margin))))
                       (:month %) (:revenue %) (:margin %))))

sales-labelled

;; Map that column to `:tooltip`:

(-> sales-labelled
    (pj/lay-point :margin :revenue {:tooltip :hover})
    (pj/options {:title "Hover for the month, revenue and margin"
                 :height 320}))

(kind/test-last
 [(fn [pose]
    (let [s (str (pj/plot pose))]
      (and (re-find #"1.7M at 18.4%" s)
           ;; The mapping is the request -- there is no
           ;; `{:tooltip true}` in the options above.
           (true? (:tooltip (pj/plan pose)))
           (re-find #"nsk-tooltip" s))))])

;; Three things follow from `:tooltip` being an aesthetic rather than
;; a plot option.
;;
;; - **The month is in the tooltip and on neither axis.** A tooltip
;;   column is built from whatever the dataset holds.
;; - **Writing it turns tooltips on.** `{:tooltip true}` in `pj/options`
;;   is the switch for the built-in text, and is not needed beside a
;;   mapping.
;; - **It scopes like every mapping.** On the pose it covers each layer;
;;   on one layer it covers that layer, and the nearer one wins.
;;
;; A written string rather than a column gives every mark of the layer
;; the same tooltip: `{:tooltip "one reading per bar"}`.

;; ### Tooltips with markup
;;
;; A tooltip may hold hiccup instead of a string, for a label that
;; carries a heading, an emphasis or a table rather than a line of
;; text. A column of hiccup gives each mark its own markup, and a
;; written hiccup vector gives every mark of the layer the same
;; markup, exactly as a column of strings and a written string do.

(def sales-rich
  (tc/add-column sales :hover
                 #(map (fn [month revenue margin]
                         [:div
                          [:b month]
                          [:br]
                          "revenue " [:code (format "%.1fM" (/ (double revenue) 1e6))]
                          [:br]
                          "margin " [:code (format "%.1f%%" (* 100.0 margin))]])
                       (:month %) (:revenue %) (:margin %))))

sales-rich

;; The column holds hiccup vectors, one per row.

(-> sales-rich
    (pj/lay-point :margin :revenue {:tooltip :hover})
    (pj/options {:title "Hover for a formatted label"
                 :height 320}))

(kind/test-last
 [(fn [pose]
    (let [s (str (pj/plot pose))]
      (and (re-find #"<b>Jan</b>" s)
           (re-find #"<code>1.7M</code>" s))))])

;; A written hiccup vector covers the layer, the way a written string
;; does:

(-> sales
    (pj/lay-point :margin :revenue {:tooltip [:b "one reading per point"]})
    (pj/options {:height 240}))

(kind/test-last
 [(fn [pose]
    (let [attrs (->> (tree-seq vector? seq (pj/plot pose))
                     (filter #(and (vector? %) (map? (second %))))
                     (map second))]
      (= ["<b>one reading per point</b>"]
         (distinct (keep :data-tooltip-html attrs)))))])

;; A string tooltip stays text, so a string that happens to spell out a
;; tag is shown as that text rather than rendered:

(-> sales
    (pj/lay-point :margin :revenue {:tooltip "<b>not bold</b>"})
    (pj/options {:height 240}))

(kind/test-last
 [(fn [pose]
    ;; Read the attributes off the tree rather than the printed form:
    ;; the hover script names both keys, so a text search finds them
    ;; whatever the marks carry.
    (let [attrs (->> (tree-seq vector? seq (pj/plot pose))
                     (filter #(and (vector? %) (map? (second %))))
                     (map second))]
      (and (some :data-tooltip attrs)
           (not-any? :data-tooltip-html attrs))))])

;; ## Brush selection
;;
;; `:brush true` enables drag-to-select. While dragging, a shaded
;; rectangle follows the cursor; on release, points inside keep
;; full opacity and points outside dim to 0.15. A short drag
;; (less than 3 CSS pixels each side -- the unit a mouse event
;; reports, not a drawing unit) clears the selection. Selection
;; is keyed by row index, so it tracks the same rows across every
;; panel in the pose.

(-> (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:title "Drag a rectangle to highlight a region"
                 :brush true
                 :height 320}))

(kind/test-last
 [(fn [pose]
    (let [s (str (pj/plot pose))]
      (and (re-find #"nsk-brush-sel" s)
           ;; Outside-selection points dim to 0.15 opacity.
           (re-find #"\"0\.15\"|0\.15\b" s)
           ;; Drags shorter than 3 pixels each side clear the
           ;; selection.
           (re-find #"\(<\s*bw\s+3\)" s))))])

;; ## Cross-panel linked highlighting
;;
;; Brush selection is keyed by `data-row-idx`, the row of the pose's
;; dataset a mark was drawn from. A facet keeps that number when it
;; splits the data, so a row drawn in several panels carries one number
;; in all of them, and selecting it in one panel highlights it in the
;; others. Below, each flower is drawn twice, once against its sepal
;; width and once against its petal width. Drag over the setosa cluster
;; in the top panel, and the same flowers light up in the bottom one.

(-> (rdatasets/datasets-iris)
    (pj/pose {:x :sepal-length})
    pj/lay-point
    (pj/facet {:y [:sepal-width :petal-width]})
    (pj/options {:title "Brush on one panel, see linked points in the other"
                 :brush true
                 :tooltip true
                 :height 420}))

(kind/test-last [(fn [pose]
                   (let [s (str (pj/plot pose))
                         ids (map second (re-seq #":data-row-idx (\d+)" s))]
                     (and (re-find #"nsk-brush-sel" s)
                          ;; 300 marks, each of the 150 rows twice
                          (= 300 (count ids))
                          (= 150 (count (distinct ids))))))])

;; A series links its columns the same way: both points drawn from one
;; row carry that row's number. The cells of an arrangement drawn from
;; one dataset link the same way, and so do the panels of a scatter plot
;; matrix, which is a facet over columns. A facet over the categories of a
;; column draws each row in one panel only, so there a selection stays
;; in the panel it was made in.

;; ## Interval (Gantt) tooltips
;;
;; `lay-interval-h` participates in the same tooltip/brush system.
;; Each rectangle's tooltip names the lane, the start, the end,
;; and the color label; on temporal axes the start and end are
;; formatted as date strings rather than raw epoch-milliseconds.

(-> {:start (mapv #(.toInstant %) [#inst "2024-01-01" #inst "2024-02-15" #inst "2024-04-01"
                                   #inst "2024-05-10" #inst "2024-06-20"])
     :end   (mapv #(.toInstant %) [#inst "2024-03-15" #inst "2024-04-20" #inst "2024-06-30"
                                   #inst "2024-07-10" #inst "2024-08-30"])
     :task  ["Design" "Build" "Test" "Deploy" "Document"]
     :team  ["UX" "Eng" "QA" "Eng" "UX"]}
    (pj/lay-interval-h :start :task {:x-end :end :color :team})
    (pj/options {:title "Hover for task: start -> end, team"
                 :tooltip true
                 :height 320}))

(kind/test-last [(fn [pose]
                   (let [s (str (pj/plot pose))]
                     (and (re-find #":data-tooltip" s)
                          (re-find #" → " s))))])

;; ## Custom wrapper: save as PNG
;;
;; Browsers can serialize an SVG element to a PNG via a `<canvas>`
;; round-trip. The wrapper below adds a "Save PNG" button that
;; renders the current SVG into a canvas and triggers a download.

(let [plot-svg (pj/plot
                (-> (rdatasets/datasets-iris)
                    (pj/lay-point :sepal-length :sepal-width {:color :species})
                    (pj/options {:title "Click 'Save PNG' to download the rendering"
                                 :height 320})))
      attrs (second plot-svg)
      body (drop 2 plot-svg)
      plot-id (str "pj-png-" (System/nanoTime))
      btn-id (str plot-id "-save")
      script (str "document.getElementById('" btn-id "').addEventListener('click',function(){"
                  "var svg=document.getElementById('" plot-id "');"
                  "var w=svg.clientWidth||" (or (:width attrs) 600) ","
                  "h=svg.clientHeight||" (or (:height attrs) 400) ";"
                  "var data=new XMLSerializer().serializeToString(svg);"
                  "var img=new Image();"
                  "img.onload=function(){"
                  "var c=document.createElement('canvas');c.width=w;c.height=h;"
                  "c.getContext('2d').drawImage(img,0,0,w,h);"
                  "var a=document.createElement('a');"
                  "a.href=c.toDataURL('image/png');a.download='plotje.png';"
                  "document.body.appendChild(a);a.click();a.remove();};"
                  "img.src='data:image/svg+xml;base64,'+btoa(unescape(encodeURIComponent(data)));"
                  "});")]
  (kind/hiccup
   [:div
    [:button {:id btn-id
              :style "margin-bottom:6px; padding:4px 12px;"}
     "Save PNG"]
    (into [:svg (assoc attrs :id plot-id)] body)
    [:script script]]))

;; ## Formats that draw interaction
;;
;; A tooltip and a brush are behaviours a browser runs over the figure,
;; so they reach a reader only where the figure is SVG. A plot rendered
;; to `:bufimg`, or saved as a PNG, carries neither: a raster image is
;; finished before anyone hovers over it, and has no elements for a
;; script to attach to.
;;
;; A tooltip or a brush requested on such a format prints a warning, and
;; the figure still renders without them. One warning covers the plot,
;; naming both requests where both were written, the format, and the
;; formats that draw interaction:

(with-out-str
  (-> (rdatasets/datasets-iris)
      (pj/lay-point :sepal-length :sepal-width {:color :species})
      (pj/options {:tooltip true :brush true})
      (pj/plot {:format :bufimg})))

(kind/test-last
 [(fn [out]
    (and (re-find #":tooltip and :brush asked for" out)
         (re-find #":bufimg format draws no interaction" out)
         (re-find #"The formats that do: :svg" out)
         ;; One message for the plot, not one per request.
         (= 1 (count (re-seq #"draws no interaction" out)))
         ;; The figure is drawn whatever was asked of it: an image
         ;; comes back, and the warning is all that the request cost.
         (let [drawn (atom nil)]
           (with-out-str
             (reset! drawn (-> (rdatasets/datasets-iris)
                               (pj/lay-point :sepal-length :sepal-width)
                               (pj/options {:tooltip true})
                               (pj/plot {:format :bufimg}))))
           (instance? java.awt.image.BufferedImage (deref drawn)))))])

;; `pj/save` to a PNG prints the same warning, since a PNG file is that
;; format written to disk. `pj/save` to an SVG file writes the `<svg>`
;; element alone, so that the file opens as an image anywhere. The hover
;; script is part of the page around the figure, not of the figure, so
;; the file carries no tooltip or brush, and saving prints a warning that
;; says so:

(let [path (str (java.io.File/createTempFile "plotje-interactive" ".svg"))]
  (with-out-str
    (-> (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width {:color :species})
        (pj/options {:tooltip true})
        (pj/save path))))

(kind/test-last
 [(fn [out]
    (and (re-find #"a saved SVG file carries no hover script" out)
         ;; The file is the <svg> element, with no <script> in it.
         (let [path (str (java.io.File/createTempFile "plotje-interactive" ".svg"))]
           (with-out-str
             (-> (rdatasets/datasets-iris)
                 (pj/lay-point :sepal-length :sepal-width)
                 (pj/options {:tooltip true})
                 (pj/save path)))
           (let [s (slurp path)]
             (and (re-find #"<svg" s)
                  (not (re-find #"<script" s)))))))])

;; To keep the tooltips, show the plot in a notebook or an HTML page,
;; where Plotje writes the script beside the figure.

;; ## See Also
;;
;; - [**Options and Scopes**](./plotje_book.options_and_scopes.html) -- where `:tooltip`, `:brush`, and other plot options live in the pose

;; ## What's Next
;;
;; - [**Troubleshooting**](./plotje_book.troubleshooting.html) -- common issues and how to fix them
;; - [**Timelines**](./plotje_book.timelines.html) -- interval charts, whose tooltips are shown above
;; - [**Customization**](./plotje_book.customization.html) -- titles, labels, palettes, themes and legend placement
;; - [**Architecture**](./plotje_book.architecture.html) -- how the pipeline produces the SVG
