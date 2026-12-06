(ns ababanov.my-repo.memory
  (:require [ababanov.my-repo.result :as result]))

(defn store
  "Создаёт хранилище и возвращает его операции."
  [initial-state]
  (let [state (atom initial-state)]
    {:snapshot (fn [] @state)
     :transact!
     (fn [decide]
       (loop []
         (let [current @state
               outcome (decide current)]
           (if (= :rejected (:status outcome))
             outcome
             (let [{next-state :state loan :loan} (:value outcome)]
               (if (compare-and-set! state current next-state)
                 (result/ok loan)
                 (recur)))))))}))
