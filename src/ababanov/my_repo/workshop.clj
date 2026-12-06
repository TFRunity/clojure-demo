(ns ababanov.my-repo.workshop
  (:require [ababanov.my-repo.http-helpers :as http]
            [ababanov.my-repo.loans :as loans]
            [ababanov.my-repo.memory :as memory]
            [ababanov.my-repo.notifications :as notifications]
            [ababanov.my-repo.reports :as reports]
            [ababanov.my-repo.result :as result]
            [cheshire.core :as json]
            [iapetos.core :as metrics]
            [iapetos.export :as metric-export]
            [java-time :as time]
            [malli.core :as m]))

(def checkout-request
  [:map
   [:loan-id pos-int?]
   [:tool-id simple-keyword?]
   [:borrower [:string {:min 1}]]
   [:email [:re #"^[^\s@]+@[^\s@]+$"]]
   [:due-on [:fn time/local-date?]]])

(defn registry []
  (metrics/register (metrics/collector-registry)
                    (metrics/counter :workshop/checkouts
                                     {:description "Checkout attempts"
                                      :labels [:outcome]})))

(defn issue! [{:keys [transact! notify! registry]} request today]
  (let [outcome (if (m/validate checkout-request request)
                  (loans/checkout! transact! request today)
                  (result/rejected :invalid-request
                                   {:fields (mapv :in (:errors (m/explain checkout-request request)))}))]
    (metrics/inc registry :workshop/checkouts {:outcome (name (:status outcome))})
    (cond-> {:checkout outcome}
      (= :ok (:status outcome))
      (assoc :delivery (notify! (:email request) (:value outcome))))))

(defn- demo-transports []
  (let [preview (fn [_] (result/ok :preview))
        smtp-host (System/getenv "WORKSHOP_SMTP_HOST")
        smtp-port (some-> (System/getenv "WORKSHOP_SMTP_PORT") Integer/parseInt)
        webhook-url (System/getenv "WORKSHOP_WEBHOOK_URL")]
    {:send-mail! (if smtp-host
                   (notifications/smtp-sender {:host smtp-host :port (or smtp-port 25)}
                                              "workshop@example.test")
                   preview)
     :post-webhook! (if webhook-url (partial http/post-json! webhook-url) preview)}))

(defn- demo! []
  (let [today (time/local-date 2025 1 15)
        request {:loan-id 101 :tool-id :drill :borrower "Саша"
                 :email "sasha@example.test" :due-on (time/plus today (time/days 7))}
        {:keys [snapshot] :as store}
        (memory/store {:tools {:drill {:available 1}} :loans {}})
        registry (registry)
        system (assoc store :registry registry
                      :notify! (partial notifications/notify! (demo-transports)))]
    (doseq [id [101 102]]
      (let [{:keys [checkout delivery]} (issue! system (assoc request :loan-id id) today)]
        (println (json/generate-string
                  (cond-> {:checkout checkout}
                    delivery (assoc :delivery @delivery))))))
    (let [issued-loans (vals (:loans (snapshot)))]
      (reports/write-csv! *out* issued-loans)
      (println (reports/render-html issued-loans)))
    (print (metric-export/text-format registry))))

(defn -main [& args]
  (case (count args)
    0 (demo!)
    2 (let [[jdbc-url date] args
            db (merge {:jdbcUrl jdbc-url}
                      (when-let [user (System/getenv "WORKSHOP_DB_USER")] {:user user})
                      (when-let [password (System/getenv "WORKSHOP_DB_PASSWORD")] {:password password}))]
        (reports/write-csv! *out* (reports/overdue-loans db (time/local-date date))))
    (throw (ex-info "Usage: clojure -M:stack [jdbc-url YYYY-MM-DD]" {}))))
