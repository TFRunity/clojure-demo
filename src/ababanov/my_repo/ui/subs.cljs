(ns ababanov.my-repo.ui.subs
  (:require [ababanov.my-repo.ui.events :as events]
            [re-frame.core :as rf]))

(rf/reg-sub ::request :-> :request)
(rf/reg-sub ::outcome :-> :outcome)

(rf/reg-sub
 ::tools
 (fn [db _]
   (mapv (fn [{:keys [id] :as tool}]
           (assoc tool :available (get-in db [:workshop :tools id :available])))
         events/tools)))

(rf/reg-sub
 ::total-available
 :<- [::tools]
 (fn [tools _] (transduce (map :available) + 0 tools)))

(rf/reg-sub
 ::history
 (fn [db _]
   (let [titles (into {} (map (juxt :id :title)) events/tools)]
     (->> (get-in db [:workshop :loans])
          vals
          (sort-by :id >)
          (mapv #(assoc % :title (titles (:tool-id %))))))))
