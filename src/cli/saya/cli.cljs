(ns saya.cli
  (:require
   ["@opentui/core" :refer [createCliRenderer Renderable]]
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
   (super ctx options))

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
    #_[:box {:title "Hi"
             :height 1}
       #_[:input {:focused true
                  :cursor-style {:style "line"}
                  :placeholder "Test"}]]
    [:text "bottom"]
    [:cursor {:style :line}]
    [:text "two"]]])

(defonce root-promise (p/let [renderer (createCliRenderer)]
                        (createRoot renderer)))

(defn ^:dev/after-load mount-root []
  (p/let [^js root root-promise]
    (.render root
             (r/as-element [app]))))

(defn init []
  ; Still not 100%, but... better:
  (js/process.on
   "SIGINT"
   (fn []
     (js/process.stdin.setRawMode false)
     (js/process.exit 0)))

  #_{:clj-kondo/ignore [:unresolved-symbol]}
  (add-elements! #js {:cursor CursorRenderable})

  (mount-root))
