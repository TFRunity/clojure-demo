# ababanov/my-repo

**Workshop tool lending in Clojure and ClojureScript**

Over two years of working with Clojure, I got into the habit of expressing business rules as data transformations. A checkout takes the current inventory, a request, and the checkout date. It returns either the updated state or a reason to decline the request. This demo follows two requests for the workshop's last drill.

## How I model a checkout

| Code | Responsibility |
| --- | --- |
| [`loans.cljc`](src/ababanov/my_repo/loans.cljc) | `checkout` checks stock and the due date, then builds a new state map. I pass in the current date so I can reproduce the same scenario in the REPL. |
| [`result.cljc`](src/ababanov/my_repo/result.cljc) | Success and rejection are plain maps. `and-then` passes the successful value to the next step or returns the original rejection. |
| [`memory.clj`](src/ababanov/my_repo/memory.clj) | The store commits the state change. If another checkout changes the state first, the store runs the decision again against the latest snapshot. That keeps two requests from claiming the same last item. |

The domain function returns both the updated stock and the loan record. The store commits them in a single update and returns the loan or the rejection to the caller.

## Run the demos

### re-frame interface

```sh
npm ci
clojure -M:ui watch browser
```

Open [localhost:8080](http://localhost:8080), select a tool, and check it out. The Russian-language interface updates the stock count, shows the result, and adds a successful checkout to the loan history. Reloading the page resets the browser state.

The re-frame event handlers call the same pure `checkout` function as the CLI. Subscriptions derive stock counts and loan history, and Reagent renders them. [Events](src/ababanov/my_repo/ui/events.cljs) · [Subscriptions](src/ababanov/my_repo/ui/subs.cljs) · [Views](src/ababanov/my_repo/ui/views.cljs)

### Backend demo

Run from the project root with the Clojure CLI installed.

```sh
clojure -M:stack
```

The first request returns `:ok`. The second returns `:rejected` with the reason `:out-of-stock`. The demo prints JSON results, a loan report in CSV and HTML, and a Prometheus counter for checkout attempts. The default run requires a JVM and the Clojure CLI. For a shorter demo that prints Clojure maps, run `clojure -M:demo`.

## How I use the libraries

| Libraries | Where I use them |
| --- | --- |
| Malli, clojure.java-time | I validate the request and pass a date to the domain function. [workshop.clj](src/ababanov/my_repo/workshop.clj) |
| Cheshire, clj-http | I encode the checkout event as JSON and map the HTTP status to a delivery result. [http_helpers.clj](src/ababanov/my_repo/http_helpers.clj) |
| Postal, Promesa | After the store commits a loan, I send the email and webhook concurrently and report each delivery result separately. [notifications.clj](src/ababanov/my_repo/notifications.clj) |
| HoneySQL, next.jdbc | I build a parameterized query for overdue loans and run it against PostgreSQL. [reports.clj](src/ababanov/my_repo/reports.clj) |
| data.csv, Hiccup | I render the same report rows as CSV and as an HTML table. [reports.clj](src/ababanov/my_repo/reports.clj) |
| Iapetos | I count successful and rejected checkouts using an `outcome` label. [workshop.clj](src/ababanov/my_repo/workshop.clj) |

### Notifications

Both channels return `:preview` by default. To try delivery with test receivers, set `WORKSHOP_SMTP_HOST` and `WORKSHOP_SMTP_PORT` for SMTP, and `WORKSHOP_WEBHOOK_URL` for the webhook. The mail adapter uses `workshop@example.test` as the sender and `sasha@example.test` as the recipient.

### PostgreSQL report

Create the table and insert a sample overdue loan in a test database.

```sql
CREATE TABLE workshop_loans (
    id bigint PRIMARY KEY,
    tool_id text,
    borrower text,
    issued_on date,
    due_on date,
    returned_on date
);
INSERT INTO workshop_loans
    (id, tool_id, borrower, issued_on, due_on)
VALUES (101, 'drill', 'Саша', '2025-01-15', '2025-01-22');
```

Pass the JDBC URL and the date to report on. If the database requires credentials, set `WORKSHOP_DB_USER` and `WORKSHOP_DB_PASSWORD`. The command prints a CSV of tools that are still checked out and were due before the specified date.

```sh
clojure -M:stack 'jdbc:postgresql://localhost:5432/workshop' 2025-01-23
```

The project at work loaded `libox` from a local JAR. For this portfolio example, I used HoneySQL and next.jdbc to demonstrate data access with public dependencies. I explain the domain functions and I/O boundaries in the [Clojure guide (in Russian)](clj-guide.md).

## Origin and rights

These examples reflect patterns I used during my two years at Alkona. Alkona owns all rights to the original production code. For this portfolio, I kept the techniques I use in my own work and rewrote the implementation around a fictional workshop with sample data.
