(ns ababanov.my-repo.demo
  (:require [clojure.pprint :as pprint]
            [ababanov.my-repo.loans :as loans]
            [ababanov.my-repo.memory :as memory])
  (:import [java.time LocalDate]))

(defn -main [& _args]
  (let [today (LocalDate/parse "2025-01-15")
        {:keys [transact! snapshot]}
        (memory/store {:tools {:drill {:available 1}} :loans {}})
        request {:loan-id 101
                 :tool-id :drill
                 :borrower "Саша"
                 :due-on (.plusDays today 7)}]
    (doseq [outcome [(loans/checkout! transact! request today)
                     (loans/checkout! transact! (assoc request :loan-id 102) today)]]
      (pprint/pprint outcome))
    (pprint/pprint (get-in (snapshot) [:tools :drill]))))
