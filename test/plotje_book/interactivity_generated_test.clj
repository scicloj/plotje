(ns
 plotje-book.interactivity-generated-test
 (:require
  [tablecloth.api :as tc]
  [scicloj.metamorph.ml.rdatasets :as rdatasets]
  [scicloj.kindly.v4.kind :as kind]
  [scicloj.plotje.api :as pj]
  [clojure.test :refer [deftest is]]))


(def
 v3_l45
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:title "Hover over a point for column values",
    :tooltip true,
    :height 320})))


(deftest
 t4_l51
 (is
  ((fn
    [pose]
    (let
     [s (str (pj/plot pose))]
     (and
      (re-find #":data-tooltip" s)
      (re-find #"nsk-tooltip" s)
      (let
       [trips
        {:start [1 2], :end [3 4], :km [5 6], :name ["p" "q"]}
        tips
        (fn [p] (count (re-seq #":data-tooltip" (str (pj/plot p)))))]
       (=
        [2 2 0]
        [(tips
          (->
           trips
           (pj/lay-segment :start :km {:x-end :end})
           (pj/options {:tooltip true})))
         (tips
          (pj/lay-segment
           trips
           :start
           :km
           {:x-end :end, :tooltip :name}))
         (tips (pj/lay-line trips :start :km {:tooltip :name}))])))))
   v3_l45)))


(def
 v6_l71
 (with-out-str
  (pj/plot
   (pj/lay-line
    {:day [1 2 3], :visits [3 5 4], :note ["a" "b" "c"]}
    :day
    :visits
    {:tooltip :note}))))


(deftest
 t7_l75
 (is
  ((fn
    [out]
    (re-find #"The marks that do: :interval-h, :point, :segment" out))
   v6_l71)))


(def
 v9_l81
 (pj/arrange
  [(->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:tooltip :species}))
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :petal-length :petal-width {:tooltip :species}))]))


(deftest
 t10_l86
 (is
  ((fn
    [v]
    (let
     [s (str (pj/plot v))]
     (and
      (= 300 (count (re-seq #":data-tooltip" s)))
      (re-find #"nsk-tooltip" s))))
   v9_l81)))


(def
 v12_l103
 (def
  sales
  (tc/dataset
   {:month ["Jan" "Feb" "Mar" "Apr"],
    :revenue [1653346 2410880 987654 3120500],
    :margin [0.184 0.223 0.161 0.207]})))


(def v13_l108 sales)


(def
 v15_l113
 (def
  sales-labelled
  (tc/add-column
   sales
   :hover
   (fn*
    [p1__90318#]
    (map
     (fn
      [month revenue margin]
      (str
       month
       "\n"
       (format "%.1fM" (/ (double revenue) 1000000.0))
       " at "
       (format "%.1f%%" (* 100.0 margin))))
     (:month p1__90318#)
     (:revenue p1__90318#)
     (:margin p1__90318#))))))


(def v16_l121 sales-labelled)


(def
 v18_l125
 (->
  sales-labelled
  (pj/lay-point :margin :revenue {:tooltip :hover})
  (pj/options
   {:title "Hover for the month, revenue and margin", :height 320})))


(deftest
 t19_l130
 (is
  ((fn
    [pose]
    (let
     [s (str (pj/plot pose))]
     (and
      (re-find #"1.7M at 18.4%" s)
      (true? (:tooltip (pj/plan pose)))
      (re-find #"nsk-tooltip" s))))
   v18_l125)))


(def
 v21_l161
 (def
  sales-rich
  (tc/add-column
   sales
   :hover
   (fn*
    [p1__90319#]
    (map
     (fn
      [month revenue margin]
      [:div
       [:b month]
       [:br]
       "revenue "
       [:code (format "%.1fM" (/ (double revenue) 1000000.0))]
       [:br]
       "margin "
       [:code (format "%.1f%%" (* 100.0 margin))]])
     (:month p1__90319#)
     (:revenue p1__90319#)
     (:margin p1__90319#))))))


(def v22_l172 sales-rich)


(def
 v24_l176
 (->
  sales-rich
  (pj/lay-point :margin :revenue {:tooltip :hover})
  (pj/options {:title "Hover for a formatted label", :height 320})))


(deftest
 t25_l181
 (is
  ((fn
    [pose]
    (let
     [s (str (pj/plot pose))]
     (and (re-find #"<b>Jan</b>" s) (re-find #"<code>1.7M</code>" s))))
   v24_l176)))


(def
 v27_l190
 (->
  sales
  (pj/lay-point
   :margin
   :revenue
   {:tooltip [:b "one reading per point"]})
  (pj/options {:height 240})))


(deftest
 t28_l194
 (is
  ((fn
    [pose]
    (let
     [attrs
      (->>
       (tree-seq vector? seq (pj/plot pose))
       (filter
        (fn*
         [p1__90320#]
         (and (vector? p1__90320#) (map? (second p1__90320#)))))
       (map second))]
     (=
      ["<b>one reading per point</b>"]
      (distinct (keep :data-tooltip-html attrs)))))
   v27_l190)))


(def
 v30_l205
 (->
  sales
  (pj/lay-point :margin :revenue {:tooltip "<b>not bold</b>"})
  (pj/options {:height 240})))


(deftest
 t31_l209
 (is
  ((fn
    [pose]
    (let
     [attrs
      (->>
       (tree-seq vector? seq (pj/plot pose))
       (filter
        (fn*
         [p1__90321#]
         (and (vector? p1__90321#) (map? (second p1__90321#)))))
       (map second))]
     (and
      (some :data-tooltip attrs)
      (not-any? :data-tooltip-html attrs))))
   v30_l205)))


(def
 v33_l230
 (->
  (rdatasets/datasets-iris)
  (pj/lay-point :sepal-length :sepal-width {:color :species})
  (pj/options
   {:title "Drag a rectangle to highlight a region",
    :brush true,
    :height 320})))


(deftest
 t34_l236
 (is
  ((fn
    [pose]
    (let
     [s (str (pj/plot pose))]
     (and
      (re-find #"nsk-brush-sel" s)
      (re-find #"\"0\.15\"|0\.15\b" s)
      (re-find #"\(<\s*bw\s+3\)" s))))
   v33_l230)))


(def
 v36_l256
 (->
  (rdatasets/datasets-iris)
  (pj/pose {:x :sepal-length})
  pj/lay-point
  (pj/facet {:y [:sepal-width :petal-width]})
  (pj/options
   {:title "Brush on one panel, see linked points in the other",
    :brush true,
    :tooltip true,
    :height 420})))


(deftest
 t37_l265
 (is
  ((fn
    [pose]
    (let
     [s
      (str (pj/plot pose))
      ids
      (map second (re-seq #":data-row-idx (\d+)" s))]
     (and
      (re-find #"nsk-brush-sel" s)
      (= 300 (count ids))
      (= 150 (count (distinct ids))))))
   v36_l256)))


(def
 v39_l287
 (->
  {:start
   (mapv
    (fn* [p1__90322#] (.toInstant p1__90322#))
    [#inst "2024-01-01T00:00:00.000-00:00"
     #inst "2024-02-15T00:00:00.000-00:00"
     #inst "2024-04-01T00:00:00.000-00:00"
     #inst "2024-05-10T00:00:00.000-00:00"
     #inst "2024-06-20T00:00:00.000-00:00"]),
   :end
   (mapv
    (fn* [p1__90323#] (.toInstant p1__90323#))
    [#inst "2024-03-15T00:00:00.000-00:00"
     #inst "2024-04-20T00:00:00.000-00:00"
     #inst "2024-06-30T00:00:00.000-00:00"
     #inst "2024-07-10T00:00:00.000-00:00"
     #inst "2024-08-30T00:00:00.000-00:00"]),
   :task ["Design" "Build" "Test" "Deploy" "Document"],
   :team ["UX" "Eng" "QA" "Eng" "UX"]}
  (pj/lay-interval-h :start :task {:x-end :end, :color :team})
  (pj/options
   {:title "Hover for task: start -> end, team",
    :tooltip true,
    :height 320})))


(deftest
 t40_l298
 (is
  ((fn
    [pose]
    (let
     [s (str (pj/plot pose))]
     (and (re-find #":data-tooltip" s) (re-find #" → " s))))
   v39_l287)))


(def
 v42_l309
 (let
  [plot-svg
   (pj/plot
    (->
     (rdatasets/datasets-iris)
     (pj/lay-point :sepal-length :sepal-width {:color :species})
     (pj/options
      {:title "Click 'Save PNG' to download the rendering",
       :height 320})))
   attrs
   (second plot-svg)
   body
   (drop 2 plot-svg)
   plot-id
   (str "pj-png-" (System/nanoTime))
   btn-id
   (str plot-id "-save")
   script
   (str
    "document.getElementById('"
    btn-id
    "').addEventListener('click',function(){"
    "var svg=document.getElementById('"
    plot-id
    "');"
    "var w=svg.clientWidth||"
    (or (:width attrs) 600)
    ","
    "h=svg.clientHeight||"
    (or (:height attrs) 400)
    ";"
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
    [:button
     {:id btn-id, :style "margin-bottom:6px; padding:4px 12px;"}
     "Save PNG"]
    (into [:svg (assoc attrs :id plot-id)] body)
    [:script script]])))


(def
 v44_l353
 (with-out-str
  (->
   (rdatasets/datasets-iris)
   (pj/lay-point :sepal-length :sepal-width {:color :species})
   (pj/options {:tooltip true, :brush true})
   (pj/plot {:format :bufimg}))))


(deftest
 t45_l359
 (is
  ((fn
    [out]
    (and
     (re-find #":tooltip and :brush asked for" out)
     (re-find #":bufimg format draws no interaction" out)
     (re-find #"The formats that do: :svg" out)
     (= 1 (count (re-seq #"draws no interaction" out)))
     (let
      [drawn (atom nil)]
      (with-out-str
       (reset!
        drawn
        (->
         (rdatasets/datasets-iris)
         (pj/lay-point :sepal-length :sepal-width)
         (pj/options {:tooltip true})
         (pj/plot {:format :bufimg}))))
      (instance? java.awt.image.BufferedImage (deref drawn)))))
   v44_l353)))


(def
 v47_l383
 (let
  [path
   (str (java.io.File/createTempFile "plotje-interactive" ".svg"))]
  (with-out-str
   (->
    (rdatasets/datasets-iris)
    (pj/lay-point :sepal-length :sepal-width {:color :species})
    (pj/options {:tooltip true})
    (pj/save path)))))


(deftest
 t48_l390
 (is
  ((fn
    [out]
    (and
     (re-find #"a saved SVG file carries no hover script" out)
     (let
      [path
       (str (java.io.File/createTempFile "plotje-interactive" ".svg"))]
      (with-out-str
       (->
        (rdatasets/datasets-iris)
        (pj/lay-point :sepal-length :sepal-width)
        (pj/options {:tooltip true})
        (pj/save path)))
      (let
       [s (slurp path)]
       (and (re-find #"<svg" s) (not (re-find #"<script" s)))))))
   v47_l383)))
