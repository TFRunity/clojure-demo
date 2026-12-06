(ns ababanov.my-repo.ui.core
  (:require [ababanov.my-repo.ui.events :as events]
            [ababanov.my-repo.ui.views :as views]
            [re-frame.core :as rf]
            [reagent.dom.client :as dom]))

(defonce root (delay (dom/create-root (.getElementById js/document "app"))))

(defn ^:dev/after-load mount! []
  (rf/clear-subscription-cache!)
  (dom/render @root [views/page]))

(defn init! []
  (rf/dispatch-sync [::events/initialize (events/local-date 7)])
  (mount!))
