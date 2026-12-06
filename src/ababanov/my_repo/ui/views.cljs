(ns ababanov.my-repo.ui.views
  (:require [ababanov.my-repo.ui.events :as events]
            [ababanov.my-repo.ui.subs :as subs]
            [clojure.string :as str]
            [re-frame.core :as rf]))

(defn- display-date [date]
  (str/join "." (reverse (str/split date #"-"))))

(defn- stock-option [{:keys [id title description available]} selected-id]
  [:label.stock-option
   [:input {:type "radio" :name "tool" :checked (= id selected-id)
            :on-change #(rf/dispatch [::events/edit :tool-id id])}]
   [:span.stock-option__copy [:strong title] [:small description]]
   [:span.stock-option__count {:class (when (zero? available) "stock-option__count--empty")}
    (if (pos? available) (str available " шт.") "Выдано")]])

(defn- inventory []
  (let [tools @(rf/subscribe [::subs/tools])
        selected-id (:tool-id @(rf/subscribe [::subs/request]))]
    [:fieldset.inventory
     [:legend "Инвентарь"]
     [:div.stock-list (for [tool tools]
                        ^{:key (:id tool)} [stock-option tool selected-id])]]))

(def rejection-messages
  {:missing-borrower "Введите имя получателя."
   :invalid-due-date "Укажите дату возврата позже сегодняшнего дня."
   :out-of-stock "Этот инструмент уже выдан. Выберите другой из списка."
   :unknown-tool "Выберите инструмент из списка."
   :duplicate-loan "Такая выдача уже оформлена."})

(defn- feedback []
  (let [{:keys [status reason value]} @(rf/subscribe [::subs/outcome])]
    [:div.feedback {:role "status" :aria-live "polite"}
     (case status
       :ok [:p.feedback__ok (str "Выдача №" (:id value) " оформлена. Вернуть до "
                                 (display-date (:due-on value)) ".")]
       :rejected [:p.feedback__error (get rejection-messages reason "Не удалось оформить выдачу.")]
       nil)]))

(defn- checkout-form []
  (let [{:keys [borrower due-on]} @(rf/subscribe [::subs/request])]
    [:form.checkout {:on-submit (fn [event]
                                  (.preventDefault event)
                                  (rf/dispatch [::events/checkout (events/local-date 0)]))}
     [:h2 "Оформление выдачи"]
     [:div.form-fields
      [:label.field {:for "borrower"}
       "Получатель"
       [:input#borrower {:type "text" :value borrower :placeholder "Имя получателя"
                         :auto-complete "off" :required true
                         :on-change #(rf/dispatch [::events/edit :borrower (.. % -target -value)])}]]
      [:label.field {:for "due-on"}
       "Дата возврата"
       [:input#due-on {:type "date" :value due-on :required true
                       :on-change #(rf/dispatch [::events/edit :due-on (.. % -target -value)])}]]]
     [:button.submit {:type "submit"} "Выдать инструмент" [:span {:aria-hidden true} "↗"]]
     [feedback]]))

(defn- history []
  (let [loans @(rf/subscribe [::subs/history])]
    [:section#history.history {:aria-labelledby "history-title"}
     [:h2#history-title "Журнал выдач"]
     (if (seq loans)
       [:ul.history-list
        (for [{:keys [id title borrower due-on]} loans]
          ^{:key id}
          [:li
           [:div [:strong title] [:span borrower]]
           [:span.history-list__due (str "До " (display-date due-on))]])]
       [:p.history__empty "Здесь появятся оформленные выдачи."])]))

(defn page []
  [:<>
   [:header.topbar
    [:div.shell.topbar__content
     [:span.brand [:span.brand__mark {:aria-hidden true}] "Мастерская"]
     [:a.topbar__link {:href "#history"} "Журнал выдач"]]]
   [:main.shell
    [:div.heading
     [:h1 "Выдача инструментов"]
     [:div.available
      [:span.available__number @(rf/subscribe [::subs/total-available])]
      [:span "в наличии"]]]
    [:div.workspace [inventory] [checkout-form]]
    [history]]])
