(ns ababanov.my-repo.http-helpers
  (:require [ababanov.my-repo.result :as result]
            [cheshire.core :as json]
            [clj-http.client :as http])
  (:import [java.io IOException]))

(defn post-json!
  "Отправляет событие. Ответ с кодом 2xx подтверждает доставку."
  [url payload]
  (try
    (let [{:keys [status]}
          (http/post url {:content-type :json
                          :character-encoding "UTF-8"
                          :body (json/generate-string payload)
                          :connection-timeout 2000
                          :socket-timeout 2000
                          :redirect-strategy :none
                          :throw-exceptions false})]
      (if (<= 200 status 299)
        (result/ok {:status status})
        (result/rejected :webhook-http-error {:status status})))
    (catch IOException _
      (result/rejected :webhook-unreachable {}))))
