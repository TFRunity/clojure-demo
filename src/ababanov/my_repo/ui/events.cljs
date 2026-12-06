(ns ababanov.my-repo.ui.events
  (:require [ababanov.my-repo.loans :as loans]
            [ababanov.my-repo.result :as result]
            [clojure.string :as str]
            [re-frame.core :as rf]))

(def tools
  [{:id :drill :title "Дрель" :description "Сверление и крепёж" :initial-stock 1}
   {:id :sander :title "Шлифмашина" :description "Обработка дерева" :initial-stock 2}
   {:id :jigsaw :title "Лобзик" :description "Фигурный раскрой" :initial-stock 1}])

(defn local-date [days-ahead]
  (let [now (js/Date.)]
    (.setDate now (+ (.getDate now) days-ahead))
    (str (.getFullYear now) "-"
         (.padStart (str (inc (.getMonth now))) 2 "0") "-"
         (.padStart (str (.getDate now)) 2 "0"))))

(rf/reg-event-db
 ::initialize
 (fn [_ [_ due-on]]
   {:workshop {:tools (into {} (map (fn [{:keys [id initial-stock]}]
                                      [id {:available initial-stock}]))
                            tools)
               :loans {}}
    :request {:loan-id 1 :tool-id :drill :borrower "" :due-on due-on}}))

(rf/reg-event-db
 ::edit
 (fn [db [_ field value]]
   (-> db
       (assoc-in [:request field] value)
       (dissoc :outcome))))

(rf/reg-event-db
 ::checkout
 (fn [{:keys [workshop request] :as db} [_ today]]
   (let [request (update request :borrower str/trim)
         outcome (cond
                   (str/blank? (:borrower request))
                   (result/rejected :missing-borrower {})

                   (not (re-matches #"[0-9]{4}-[0-9]{2}-[0-9]{2}" (:due-on request)))
                   (result/rejected :invalid-due-date {})

                   :else (loans/checkout workshop request today))]
     (if (= :ok (:status outcome))
       (let [{:keys [state loan]} (:value outcome)]
         (-> db
             (assoc :workshop state :outcome (result/ok loan))
             (update-in [:request :loan-id] inc)
             (assoc-in [:request :borrower] "")))
       (assoc db :outcome outcome)))))
