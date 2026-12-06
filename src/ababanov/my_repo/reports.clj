(ns ababanov.my-repo.reports
  (:require [clojure.data.csv :as csv]
            [hiccup2.core :as html]
            [honey.sql :as sql]
            [next.jdbc :as jdbc]
            [next.jdbc.result-set :as rs]))

(def columns [:id :tool-id :borrower :issued-on :due-on])

(defn overdue-query [today]
  (sql/format {:select [:id :tool-id :borrower :issued-on :due-on]
               :from [:workshop-loans]
               :where [:and [:is :returned-on nil] [:< :due-on [:lift today]]]
               :order-by [[:due-on :asc] [:id :asc]]}))

(defn overdue-loans [db today]
  (jdbc/execute! db (overdue-query today)
                 {:builder-fn rs/as-unqualified-kebab-maps}))

(defn- row [loan]
  (mapv (fn [column]
          (let [value (get loan column)]
            (if (keyword? value) (name value) (str value))))
        columns))

(defn write-csv! [writer loans]
  (csv/write-csv writer
                 (cons (mapv name columns) (map row loans))))

(defn render-html [loans]
  (str (html/html
        [:table
         [:thead [:tr (for [column columns] [:th (name column)])]]
         [:tbody (for [loan loans]
                   [:tr (for [cell (row loan)] [:td cell])])]])))
