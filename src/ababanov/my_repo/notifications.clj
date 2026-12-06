(ns ababanov.my-repo.notifications
  (:require [ababanov.my-repo.result :as result]
            [postal.core :as postal]
            [promesa.core :as p]))

(defn smtp-sender [smtp from]
  (fn [{:keys [to subject text]}]
    (let [{:keys [error]} (postal/send-message
                           (merge {:host "localhost"
                                   :connectiontimeout "2000"
                                   :timeout "2000"
                                   :writetimeout "2000"}
                                  smtp)
                           {:from from :to to :subject subject
                            :body text :charset "UTF-8"})]
      (if (= :SUCCESS error)
        (result/ok :sent)
        (result/rejected :smtp-error {:error error})))))

(defn- dispatch! [channel send! message]
  (p/future
    (try
      (send! message)
      (catch Exception _
        (result/rejected :notification-failed {:channel channel})))))

(defn notify! [{:keys [send-mail! post-webhook!]} email loan]
  (let [mail (dispatch! :mail send-mail!
                       {:to email
                        :subject "Инструмент выдан"
                        :text (str "Выдача №" (:id loan) ". Вернуть до " (:due-on loan) ".")})
        webhook (dispatch! :webhook post-webhook! {:event :loan-issued :loan loan})]
    (p/let [[mail-result webhook-result] (p/all [mail webhook])]
      {:mail mail-result :webhook webhook-result})))
