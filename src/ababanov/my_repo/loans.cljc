(ns ababanov.my-repo.loans
  (:require [ababanov.my-repo.result :as result]))

(defn- validate-request
  [state {:keys [loan-id tool-id due-on] :as request} today]
  (let [tool (get-in state [:tools tool-id])]
    (cond
      (contains? (:loans state) loan-id)
      (result/rejected :duplicate-loan {:loan-id loan-id})

      (nil? tool)
      (result/rejected :unknown-tool {:tool-id tool-id})

      (zero? (:available tool))
      (result/rejected :out-of-stock {:tool-id tool-id})

      (not #?(:clj (.isAfter ^java.time.LocalDate due-on today)
              :cljs (pos? (compare due-on today))))
      (result/rejected :invalid-due-date {:due-on (str due-on) :today (str today)})

      :else
      (result/ok request))))

(defn- record-loan
  [state {:keys [loan-id tool-id borrower due-on]} today]
  (let [loan {:id loan-id
              :tool-id tool-id
              :borrower borrower
              :issued-on (str today)
              :due-on (str due-on)}]
    (result/ok {:state (-> state
                           (update-in [:tools tool-id :available] dec)
                           (assoc-in [:loans loan-id] loan))
                :loan loan})))

(defn checkout
  "Вычисляет новое состояние мастерской и оформленную выдачу.
   Даты передаются как LocalDate на JVM и YYYY-MM-DD в браузере."
  [state request today]
  (-> (validate-request state request today)
      (result/and-then #(record-loan state % today))))

(defn checkout! [transact! request today]
  (transact! #(checkout % request today)))
