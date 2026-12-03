;; # Known Limitations
;;
;; Gaps in the current Plotje release. None produce crashes on
;; canonical inputs; each is documented and tracked for post-alpha
;; work.

(ns plotje-book.known-limitations
  (:require
   ;; Plotje -- the configuration whose defaults this chapter names
   [scicloj.plotje.api :as pj]
   ;; Kindly -- notebook rendering protocol
   [scicloj.kindly.v4.kind :as kind]))

;; ## Layout and Visuals
;;
;; - Layers that draw the same columns are drawn in one color with no
;;   legend entry per layer. A pose with a `pj/lay-point`, a
;;   `pj/lay-smooth` with `{:stat :linear-model}` and a `pj/lay-smooth`
;;   with `{:stat :loess}` on the same two columns draws two curves that
;;   cannot be told apart. Layers that draw different columns are each
;;   given a color and a legend entry. Workaround: color each layer
;;   explicitly.
;;
;; - A scatter plot matrix of many variables at the default
;;   `:width` and `:height` has tight panels. Increase `:width`/`:height` or pin
;;   `:panel-width`/`:panel-height`.
;;
;; - Horizontal bars from `(pj/coord :flip)` render the first row of
;;   data at the bottom of the chart, so a dataset sorted descending
;;   (natural "top N" order) produces the biggest bar at the bottom.
;;   ggplot2's `coord_flip()` also runs bottom to top, in the order of
;;   the factor levels rather than of the data. Workaround: give the
;;   category axis a `:domain` in the order to draw, bottom to top.
;;   Under `(pj/coord :flip)` the categories are still the data's `:x`,
;;   so the scale is written on `:x`, as in
;;   `(pj/scale pose :x {:domain ["C" "B" "A"]})`, which draws `"A"` at
;;   the top. Sorting the dataset ascending before plotting, as in
;;   `(tc/order-by data [:value] [:asc])`, puts the biggest bar at the
;;   top.
;;
;; - `:fit-text-domain` widens a numeric domain so that text and label
;;   marks near its edge are drawn in full. Nothing widens the domain
;;   for a mark whose size is in drawing units for another reason: a
;;   `pj/lay-point` given a large `:size` at the extreme of its domain is
;;   cut at the panel edge, as is a long rug tick. The domain padding
;;   (`:domain-padding`) absorbs
;;   this at ordinary radii, and a scale given a wide `:range` -- say
;;   `(pj/scale pose :size {:range [3 20]})` -- reaches past it.
;;   Workaround: widen the domain with `pj/scale`.
;;
;; - Rotated tick labels are given room at the canvas edges, but not
;;   room from one another. Y-tick labels at 90 or -90 (`:y-tick-angle`)
;;   run along the axis, and a label longer than the space between two
;;   ticks is drawn over its neighbours. The room a rotated label is
;;   given has a ceiling, a fixed share of the plot's width or height,
;;   so a label longer than that is clipped at the edge. Workaround: shorten the labels, choose
;;   another angle, or thin the ticks with `:n-ticks`.
;;
;; - A mark that occupies a band cannot be drawn at a place between two
;;   categories. `pj/lay-boxplot` and `pj/lay-violin` require a category
;;   column and report an error without one; `pj/lay-bar` given a written place
;;   draws the histogram bar instead, one place wide and centred there,
;;   rather than a bar in a band of its own. Workaround: none -- a mark
;;   between two bands would need a band the axis does not have.
;;
;; - Only a straight segment carries an arrow head. `pj/lay-segment`
;;   takes `:arrow`, as the
;;   [Cookbook](./plotje_book.cookbook.html#an-annotation-arrow) shows;
;;   `pj/lay-line`, which runs through several points, draws a plain
;;   stroke and ends bluntly.
;;
;; - Nothing moves a label out of the way of another label. Two text
;;   marks at nearby `:x` and `:y` values are drawn on top of each other, and
;;   labelling every point of a dense scatter produces an unreadable
;;   pile. Workarounds: label a subset, or separate them by hand with
;;   `:offset-x`/`:offset-y`. Automatic placement, as in R's `ggrepel`,
;;   is designed but not implemented.
;;
;; - A long label at the right edge of a panel costs axis range.
;;   `:fit-text-domain` makes room for the label by widening the
;;   domain. There is no way to reserve
;;   drawing-space room for labels outside the drawing area. Several
;;   sentence-length labels at the line ends can push the axis well
;;   past the data. Workarounds: shorten the end labels and put the
;;   sentences in a callout, or turn the widening off with
;;   `{:fit-text-domain false}` and accept the clipping.
;;
;; - `:in` places a layer in the data or on the panel
;;   (`:in :drawing-area`), and nothing places one on the canvas as a
;;   whole. A note outside every panel -- beside the legend, or under
;;   the title -- cannot be placed. Workaround: `:caption`
;;   and `:subtitle` for text below and above the panels.
;;
;; - `pj/marginal` draws on `:top` and `:right`. `:bottom` and `:left`
;;   would put the strip between the panel and the axis that describes
;;   it, so they report an error.
;;
;; - `pj/marginal` adds one marginal to a leaf pose. `pj/marginal`
;;   returns a composite, and a composite has no single panel to put a
;;   second strip beside. For a scatter with a histogram above it and
;;   another to its right, write
;;   `(pj/matrix data [:a nil] [nil :b] {:col-weights [3 1] :row-weights [1 3]})`:
;;   a panel where a column meets `nil` draws that column alone, as a
;;   histogram, and the corner where two `nil`s meet is left empty.
;;
;; - `(pj/marginal pose :top :histogram)` draws its tallest bar close to
;;   the top of the marginal panel. The value axis is padded by the same
;;   fraction any axis is, and the strip is much shorter than the
;;   panel, so the gap comes to a few drawing units -- which a density hides,
;;   since its tail approaches zero, and a histogram does not.
;;   Workaround: `pj/marginal` builds a composite whose marginal cell is
;;   the first sub-pose for `:top` and the second for `:right`, so
;;   `(update-in m [:poses 0] pj/scale :y {:include n})` with `n` above
;;   the tallest count gives the strip more room over the bars.
;;
;; - The pose's `:color` mapping does not reach its marginal. A
;;   marginal describes one whole column, so one undivided curve or set
;;   of bars is drawn beside however many colored groups the panel
;;   carries. Workaround: facet instead of
;;   coloring -- faceting does reach the marginal, giving one
;;   distribution per panel.
;;
;; The default size and the domain padding named above are
;; configuration values:

(select-keys (pj/config) [:width :height :domain-padding])

(kind/test-last
 [(fn [m]
    (and (= {:width 600 :height 400 :domain-padding 0.05} m)
         ;; "Marks": which layer types draw a dodge of their own
         (let [visits {:day ["mon" "tue" "mon" "tue"] :count [2 3 1 4]
                       :lo [1 2 0 3] :hi [3 4 2 5] :site ["p" "p" "q" "q"]}
               dodges? (fn [lay-fn extra]
                         (let [draw (fn [position]
                                      (str (pj/plot (lay-fn visits :day :count
                                                            (merge {:color :site :position position}
                                                                   extra)))))]
                           (not= (draw :identity) (draw :dodge))))]
           (and (not-any? #(dodges? % {})
                          [pj/lay-line pj/lay-step pj/lay-area pj/lay-tile pj/lay-summary
                           pj/lay-ridgeline])
                (let [measured {:n [1 2 3 4 5 6 7 8]
                                :v [2 3 1 4 3 5 2 6]
                                :site ["p" "p" "q" "q" "p" "p" "q" "q"]}
                      same? (fn [lay & columns]
                              (apply = (for [position [:identity :dodge]]
                                         (pj/plot (apply lay measured
                                                         (concat columns
                                                                 [{:group :site
                                                                   :position position}]))))))]
                  (and (same? pj/lay-rug :n)
                       (same? pj/lay-histogram :n)
                       (same? pj/lay-density :n)
                       (same? pj/lay-smooth :n :v)
                       (same? pj/lay-density-2d :n :v)
                       (same? pj/lay-contour :n :v)))
                (not (dodges? pj/lay-text {:text :site}))
                (not (dodges? pj/lay-label {:text :site}))
                (dodges? pj/lay-point {})
                (dodges? pj/lay-errorbar {:y-min :lo :y-max :hi})))
         ;; "Marks": a path in row order, drawn as segments
         (= 3 (:lines (pj/svg-summary
                       (pj/lay-segment {:price [1.0 1.6 1.2] :sales [10 14 12]
                                        :next-price [1.6 1.2 0.9] :next-sales [14 12 8]}
                                       :price :sales
                                       {:x-end :next-price :y-end :next-sales}))))))])

;; ## Marks
;;
;; - **Aesthetic-gate versus mark-consumer asymmetry.** Several
;;   aesthetics are accepted at the universal pose-mapping gate but
;;   consumed only by one or two mark extractors. Setting them on
;;   other marks does not vary the picture.
;;
;;   | Aesthetic | Consumed on | Elsewhere |
;;   |:----------|:------------|:------------------|
;;   | `:size` (a column) | `lay-point` | warned, and no legend is drawn for it |
;;   | `:alpha` (a column) | `lay-point` | warned, and no legend is drawn for it (a written `:alpha N` works on most via `:fixed-alpha`) |
;;   | numeric (continuous) `:color` | every mark drawn once per row | a mark drawn once for many rows -- a line, an area, a histogram bin, a box -- draws one color and prints a warning that the column is not painted on it |
;;   | `:tooltip`, and the row index written beside it | `lay-point`, `lay-interval-h`, `lay-segment` | warned, and no tooltip is drawn |
;;
;;   Only `lay-point` varies a radius or an opacity from row to row, so
;;   `{:size {:column :r :scale false}}` -- the column's own values as
;;   radii -- reports an error on any other layer type that accepts
;;   `:size`, rather than a warning: there is no reading for it at all. The warning and the
;;   error both name the `:point` mark. The marks that vary a radius or
;;   an opacity per row are read from the registry,
;;   where each layer type declares what its mark varies under
;;   `:varies`, so an extension that draws a per-row size says so and is
;;   named alongside `lay-point`.
;;
;;   `:shape` is not in this table: it is drawn only by `lay-point`.
;;   Passing it to any other layer type prints a warning naming the
;;   `:point` layer type, and the setting is ignored. `:text` is the
;;   same, and the warning names the `:label` and `:text` layer types.
;;
;;   Workaround for `:size` and `:alpha`: use `lay-point` where the
;;   aesthetic must vary per row. For a numeric `:color` on a mark drawn
;;   once for many rows, pre-bin the column into categories, or draw the
;;   quantity with a mark that stands for one row.
;;
;; - **A 2D density is computed from all the rows.** `lay-density-2d`
;;   and `lay-contour` draw one density per panel, coloured by its own
;;   level. Given a `:color` column, they warn that the colour is not
;;   drawn and keep the density legend. Workaround: facet by the column,
;;   as in `(pj/facet my-pose :species)`, so that each panel draws the
;;   density of one group.
;;
;; - **Interaction reaches a reader only through SVG.** A tooltip and a
;;   brush are behaviours a browser runs over the figure, so a plot
;;   rendered to `:bufimg`, or saved as a PNG, carries neither. Writing
;;   a tooltip or a brush for such a format prints a warning
;;   naming the format and the formats that draw interaction, and the
;;   figure still renders.
;;   [Interactivity](./plotje_book.interactivity.html#formats-that-draw-interaction)
;;   covers it. Workaround: render to SVG, and save the SVG rather than
;;   a PNG where the reader is meant to hover.
;;
;; - `pj/lay-rule-h` rendered under `(pj/coord :flip)` becomes a
;;   vertical line; `pj/lay-rule-v` becomes a horizontal line. The
;;   mark name still reflects the unflipped semantics. Add a
;;   one-line note in the surrounding prose if the chart's flipped
;;   state is non-obvious.
;;
;; - `pj/lay-line` joins each group's points in order of their `:x`,
;;   and no built-in layer type joins them in the order of the rows, as a
;;   connected scatter plot does -- two measures drawn against each other
;;   and joined in time order. Workaround: add columns holding the next
;;   row's `:x` and `:y`, and draw a segment from each row to the next
;;   with `pj/lay-segment` and its `:x-end` and `:y-end`.
;;
;; - `:position :dodge` is accepted and draws no offset on `lay-line`,
;;   `lay-step`, `lay-area`, `lay-tile`, `lay-rug`, `lay-summary`,
;;   `lay-ridgeline`, `lay-histogram`, `lay-density`, `lay-smooth`,
;;   `lay-density-2d` and `lay-contour`.
;;   `lay-text` and `lay-label` are dodged along with a dodged layer of
;;   the same panel, such as bars, and not on their own. `lay-point`
;;   honours it on a categorical x, and ignores it on a numeric x,
;;   which has no bands to divide. `lay-bar` dodges by default, so
;;   asking for it there changes nothing rather than failing.
;;   Workarounds: in place of `lay-summary`, compute the means and their
;;   bounds with `tc/group-by` and `tc/aggregate`, and draw them with
;;   `lay-point` and `lay-errorbar`, which both dodge. For `lay-line`,
;;   `lay-text` and `lay-label`, draw each group as a layer of its own,
;;   and use `:dx` to shift the layer by a fraction of its band.
;;
;; - Stacked bars don't split positive and negative values;
;;   all-positive data works, but mixed-sign data stacks
;;   incorrectly.
;;
;; - `pj/lay-tile` with neither `:fill` nor `:color` counts rows in
;;   two-dimensional bins (the `:bin2d` stat), which needs numeric x and
;;   y columns; a categorical axis reports the error "Stat :bin2d requires a
;;   numeric column". Given `:fill` or `:color`, a tile draws one cell
;;   per row and takes categorical axes -- see
;;   [Troubleshooting](./plotje_book.troubleshooting.html#heatmap-with-categorical-axes).
;;
;; - Horizontal value bars (`pj/lay-bar` with the category on `:y`)
;;   support plain and dodged layouts, but not `:position :stack` or
;;   `:position :fill` -- stacking accumulates along the y-axis, which
;;   is the categorical band for a horizontal bar. Workaround: put the
;;   category on `:x` and add `(pj/coord :flip)`, where stacking works.
;;
;; - Bars on a numeric or temporal `:x` (`pj/lay-bar` with both axes
;;   numeric or temporal) draw one bar per row at its `:x` value; grouped
;;   bars (via `:color`) overlap rather than dodge, and `:position
;;   :stack` is not applied. Pre-aggregate, or jitter the `:x` values, to
;;   separate groups.
;;
;; - Value bars (`pj/lay-bar` with a value column) cannot use a log scale
;;   on the value axis: a bar is measured from zero, so its axis always
;;   reaches zero, and a log scale has no reading for zero. Plotje reports
;;   an error that names the alternatives -- a linear value axis, or a mark that
;;   is not measured from a baseline (`pj/lay-point`, `pj/lay-line`). Count
;;   bars and histograms do support a log axis, as do the other marks that
;;   are measured from a baseline: `pj/lay-area` and `pj/lay-lollipop` rest
;;   on the panel's smallest value there, as a count bar does.
;;
;; - Rules and bands report an error under `(pj/coord :polar)`. A polar
;;   rule would need to draw as a circle (fixed radius) or a spoke
;;   (fixed angle); those shapes are not implemented, and the message
;;   names the marks polar does draw. Use Cartesian or flipped
;;   coordinates for annotated plots.
;;
;; - Large scatters produce large SVGs, since each point is an
;;   element of its own. For many thousands of points, use
;;   `:format :bufimg` for raster output.
;;
;; - LOESS with a confidence band fits the curve again on many
;;   resamples of the rows, so it is slow on large data. Subsample
;;   large data before smoothing it.

;; ## Scales
;;
;; - One pose reads an aesthetic through one scale. Two layers asking
;;   for different scales on `:size`, `:alpha`, `:color` or `:fill`
;;   report an error rather than draw, since a plot has one legend per
;;   aesthetic. Two layers asking for different scales on `:shape` are
;;   drawn with no message, and the legend shows the symbols of the
;;   first. Two layers naming different scales for `:x` or `:y`
;;   report an error as well, because a panel has one of each axis.
;;   Workaround in every case: put the layers in separate poses with
;;   `pj/arrange`, and write each cell's scale on that cell. A cell
;;   that writes its own scale keeps it and draws its own legend;
;;   cells that map the same column and write no scale share one
;;   scale and one legend.
;;
;; - Facet panels share their scale *types*. `{:share-scales #{}}` gives
;;   each panel its own domain, but there is no equivalent for giving
;;   one panel a log axis and another a linear one. Workaround:
;;   `pj/arrange` again.
;;

;; ## Options and Configuration
;;
;; - The `:width` key on a `pj/plan` result preserves the user's
;;   original request even when `:panel-width` pins the real size --
;;   inspect `:total-width`/`:total-height` for the rendered canvas.

;; ## Mixing Keyword and String Column References
;;
;; - Mapping the same column with a keyword in one place and a
;;   string in another (as in `(pj/pose ds {:color :group})` then
;;   `(pj/lay-point :x :y {:color "group"})`) is not normalized: the
;;   scope hierarchy treats them as different keys. The mismatch
;;   reports an error rather than drawing -- the spelling that does not
;;   match a column name is looked up, found missing, and named
;;   alongside the columns the data does carry. The exception is a string that
;;   happens to name something the aesthetic can draw: `"red"` on
;;   `:color` is that color, so the mapping quietly stops grouping
;;   instead. Workaround: pick one form (keyword or string) and use it
;;   consistently within a pose.

;; ## Integer Column Names
;;
;; - A dataset built without column names gets integer column names,
;;   and Plotje reads integer column names wherever a mapping is written:
;;   `(pj/lay-point ds {:x 0 :y 1})`, `(pj/lay-point ds 0 1)` and
;;   `(pj/pose ds {:x 0 :y 1})` all plot those two columns, and the
;;   derived axis titles read as the names.
;;
;;   A number has two possible readings on `:x` and `:y`, and the data
;;   decides between them: a number the data carries as a column name
;;   is that column, and any other number is a value to place a mark
;;   at. So the same code can change meaning on a dataset whose column
;;   names differ. Where that matters, write the mapping out in full
;;   -- `{:x {:column 0}}` and `{:x {:value 0}}` are each unambiguous
;;   -- or rename with `(tc/rename-columns ds [:x :y])` as shown in
;;   the [Datasets](./plotje_book.datasets.html#column-names) chapter.
;;
;;   The appearance aesthetics work the same way. `{:size 1}` reads
;;   column 1 where the data has one, and is a radius where it does
;;   not; `{:size {:value 1}}` insists on the radius.

;; ## ggplot2 Features Not Yet Implemented
;;
;; - The `:fill` aesthetic is currently consumed only by `lay-tile`
;;   (and the `:density-2d` output beneath `lay-density-2d`). On filled
;;   marks like `lay-bar`, `lay-area`, and `lay-violin`, `:color`
;;   paints the interior; there is no separate stroke aesthetic.
;;
;; - The `:linetype` aesthetic (ggplot2's `aes(linetype=...)` for
;;   solid versus dashed lines) is not implemented. Workaround: encode
;;   the same distinction via `:color` instead.
;;
;; - A layer's own `:data` is not split by `pj/facet`. The pose's data
;;   is divided among the panels, but a layer carrying its own dataset
;;   is drawn whole in every panel, whether or not that dataset has the
;;   facet column. ggplot2 divides a layer's data the same way it
;;   divides the plot's, so `geom_hline(data = means, aes(yintercept =
;;   m))` puts one line in each panel where Plotje puts all of them in
;;   each. Nothing errors; every panel shows every group's mark.
;;   Workaround: build the panels with `pj/arrange` rather than
;;   `pj/facet`, so each cell is its own pose with its own layer data.
;;
;; - No general `after_stat()` analog: a mapping cannot name a value that
;;   a layer's stat computes. Two common uses have a spelling of their
;;   own. `{:stat :count}` on a label layer labels bars with their counts
;;   (see the
;;   [Cookbook](./plotje_book.cookbook.html#labelling-counted-bars-with-their-counts)),
;;   and `{:normalize :density}` draws a histogram's density (see
;;   [Distributions](./plotje_book.distributions.html#density-normalized-histogram)).
;;   Workaround for other computed values: aggregate the data first via
;;   `tc/group-by` + `tc/aggregate`, then map the computed column.
;;
;; - Theme support is shallow versus ggplot2: the theme map
;;   carries `:bg`, `:grid` and `:font-size`. Named theme presets
;;   (`theme_minimal`, `theme_bw`, `theme_classic`), panel borders, and
;;   `legend.position` by coordinate are not available. The size of strip
;;   text is the `:strip-font-size` option; its color and weight cannot
;;   be set. Rotating
;;   tick labels is available, but as the `:x-tick-angle` and
;;   `:y-tick-angle` plot options rather than through the theme -- see
;;   [Customization](./plotje_book.customization.html#rotating-tick-labels).
;;
;; - `guides()` for per-aesthetic legend control, and a square-root
;;   axis (`scale_*_sqrt`). Both are tracked in the backlog. The axis
;;   types are `:linear`, `:log` and `:categorical`. ggplot2's
;;   `scale_x_reverse()` is a `:domain` written high to low, as in
;;   `{:domain [100 0]}` -- see
;;   [Scales](./plotje_book.scales.html#making-an-axis-reach-a-value) --
;;   and a date column gives a date axis without a separate scale.
;;   (`pj/scale :size {:by :sqrt}` is a different setting -- it says
;;   how a size spreads across the radii, not how an axis is
;;   transformed.)

