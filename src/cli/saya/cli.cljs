(ns saya.cli
  (:require
   ["@opentui/core" :refer [createCliRenderer Renderable BoxRenderable]]
   ["@opentui/react" :refer [createRoot] :rename {extend add-elements!}]
   [applied-science.js-interop :as j]
   [cognitect.transit]
   [promesa.core :as p]
   [reagent.core :as r]
   [shadow.cljs.modern :refer [defclass]]))

; TODO: Add a property to change the cursor shape
#_{:clj-kondo/ignore [:unresolved-symbol]}
(defclass CursorRenderable
  (extends Renderable)

  (constructor
   [this ctx options]
   (super ctx options)
   (js* "this[Symbol.for(\"@opentui/core/TextNodeRenderable\")] = true")
   #_(j/assoc! this  true))

  Object
  (renderSelf
   [this _ _]
   (j/call-in this [:_ctx :setCursorStyle]
              "line"
              false)
   (j/call-in this [:_ctx :setCursorPosition]
              (.-x this)
              (.-y this)
              true))

  (onRemove
   [this]
   (j/call-in this [:_ctx :setCursorPosition]
              0
              0
              false)))

; (def ^:private cursor-state (r/atom nil))

; (defclass RawCursorRenderable
;   (extends BoxRenderable)

;   (constructor
;    [this ctx options]
;    (super ctx options)
;    (js/Object.defineProperty
;     this
;     "cursorPosition"
;     #js {:get (fn []
;                 (.-_cursorPosition this))
;          :set (fn [v]
;                 (set! (.-_cursorPosition this) v))})
;    (js/Object.defineProperty
;     this
;     "cursorShape"
;     #js {:get (fn []
;                 (.-_cursorShape this))
;          :set (fn [v]
;                 (set! (.-_cursorShape this) v))}))

;   Object
;   (renderSelf
;    [this _ _]
;    (when-some [shape (:shape @cursor-state)]
;      (j/call-in this [:_ctx :setCursorStyle]
;                 (name shape)
;                 false))
;    (let [position (.-cursorPosition this)]
;      (j/call-in this [:_ctx :setCursorPosition]
;                 (inc (:x position -1))
;                 (inc (:y position -1))
;                 true)))

;   (onRemove
;    [this]
;    (when (.-_cursorPosition this)
;      (j/call-in this [:_ctx :setCursorPosition]
;                 0
;                 0
;                 false))))

(defonce ^:private cursor-state (atom nil))

#_{:clj-kondo/ignore [:unresolved-symbol]}
(defclass CursorBoxRenderable
  (extends BoxRenderable)

  (constructor
   [this ctx options]
   (super ctx options)
   (js/Object.defineProperty
    this
    "cursorPosition"
    #js {:get (fn []
                (.-_cursorPosition this)
                nil)
         :set (fn [v]
                (if v
                  (swap! cursor-state assoc (.-_id this) v)
                  (swap! cursor-state dissoc (.-_id this)))
                (set! (.-_cursorPosition this) v))})
   (js/Object.defineProperty
    this
    "cursorShape"
    #js {:get (fn []
                (.-_cursorShape this))
         :set (fn [v]
                (set! (.-_cursorShape this) v))}))

  Object
  (renderSelf
   [this _ _]
   ; (js* "super.renderSelf()")
   (let [state @cursor-state]
     (when-some [shape (.-_cursorShape this)]
       (when (some? (.-_cursorPosition this))
         (j/call-in this [:_ctx :setCursorStyle]
                    (name shape)
                    false)))
     (if-some [pos (.-_cursorPosition this)]
       (j/call-in this [:_ctx :setCursorPosition]
                  (+ (.-x this) pos 1)
                  (inc (.-y this))
                  true)
       (when-not (seq state)
         (j/call-in this [:_ctx :setCursorPosition]
                    0 0 false)))))

  (onRemove
   [this]
   (when (.-_cursorPosition this)
     (j/call-in this [:_ctx :setCursorPosition]
                0
                0
                false))))

(defn- app []
  [:box {:height :100%
         :align-items :center
         :justify-content :center}
   [:text "hi!"]
   [:box {:position :absolute
          :background-color :red
          :padding-left 1
          :padding-right 1
          :bottom 1}
    [:cursor-box {:cursor-position 4
                  :cursor-shape :line}
     [:text
      [:span "the"]
      " "
      [:span {:fg "blue"} "quick"]]]
    [:cursor-box {:cursor-position nil
                  :cursor-shape :line}
     [:text
      [:span "hi"]
      " "
      [:span {:fg "blue"} "there"]]]

    [:text "what"]

    ; #_[:box {:title "Hi"
    ;          :height 1}
    ;    #_[:input {:focused true
    ;               :cursor-style {:style "line"}
    ;               :cursor-position 4
    ;               :value [:span "The line"]
    ;               :placeholder ""}]
    ;    #_[:textarea {:initialValue "test\u001b[33marea"
    ;                  :focused true
    ;                  :cursor-position 4}]]

    [:text "hi"
     "bototm"
     ; [:cursor {:style :line}]
     "hi"
     ; [:text "bottom"]
     ; [:cursor {:style :line}]
     #_[:text "two"]]]])

(defonce root-promise (p/let [renderer (createCliRenderer)]
                        (createRoot renderer)))

(defn ^:dev/after-load mount-root []
  (p/let [^js root root-promise]
    (.render root
             (r/as-element [app]))))

(defn ^:export init []
  ; Still not 100%, but... better:
  (js/process.on
   "SIGINT"
   (fn []
     (js/process.stdin.setRawMode false)
     (js/process.exit 0)))

  #_{:clj-kondo/ignore [:unresolved-symbol]}
  (add-elements! #js {:cursor CursorRenderable
                      :cursor-box CursorBoxRenderable})

  (mount-root))
