(ns saya.build.hooks
  (:require
   [clojure.string :as str]
   [shadow.build.data :as data]))

(def ^:private transitjs-source-id
  [:shadow.build.classpath/resource "com/cognitect/transit.js"])

(defn- perform-fixup [state {:keys [file] {:keys [js]} :output}]
  (let [js' (str/replace
             js
             #"(?s)  if \(TRANSIT_NODE_TARGET\) \{.+  \}"
             "")]
    (spit file js'))
  state)

(defn- detect [state]
  (let [{:keys [last-modified output-name] :as src}
        (data/get-source-by-id state transitjs-source-id)

        {:keys [compiled-at] :as output}
        (data/get-output! state src)

        js-file
        (if-some [sub-path (get-in state [:build-options :cljs-runtime-path])]
          (data/output-file state sub-path output-name)
          (data/output-file state output-name))]

    (cond-> state
      (or (not (.exists js-file))
          (zero? last-modified)
          ;; js is not compiled but maybe modified
          (> (or compiled-at last-modified)
             (.lastModified js-file)))
      (assoc ::fixup {:file js-file
                      :output output}))))

(defn fix-transit
  {:shadow.build/stages #{:compile-finish :flush}}
  [{:shadow.build/keys [stage] :as state}]
  (cond-> state
    (= :compile-finish stage)
    (detect)

    (and (= :flush stage)
         (::fixup state))
    (perform-fixup (::fixup state))))
