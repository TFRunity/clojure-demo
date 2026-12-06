(ns ababanov.my-repo.result)

(defn ok [value]
  {:status :ok :value value})

(defn rejected [reason details]
  {:status :rejected :reason reason :details details})

(defn and-then
  "Передаёт значение следующему шагу только при успехе."
  [result step]
  (if (= :ok (:status result))
    (step (:value result))
    result))
