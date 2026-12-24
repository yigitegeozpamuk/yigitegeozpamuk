# OrderFlow — transactional order API

AI-assisted educational implementation, not professional experience or a deployed service.

## Run
Requires Java 21, Maven 3.9+ and Docker with Compose. Set a local development password in your shell (do not commit it):
```sh
export DB_PASSWORD="$(openssl rand -hex 24)"
export ORDERFLOW_OPERATOR_PASSWORD="$(openssl rand -hex 24)"
export ORDERFLOW_READER_PASSWORD="$(openssl rand -hex 24)"
docker compose up -d
mvn spring-boot:run
```
Wait for PostgreSQL to accept connections before starting the application. Reuse the same password for an existing database volume. In another terminal:
```sh
curl -i -u "operator:$ORDERFLOW_OPERATOR_PASSWORD" -X PUT http://127.0.0.1:8080/orders/11111111-1111-4111-8111-111111111111 -H 'Content-Type: application/json' -d '{"sku":"demo","quantity":3}'
```
Repeat to replay without decrementing stock again. Change quantity with the same UUID to receive 409. Stop the app and run docker compose down; the volume persists.

## Architecture
HTTP PUT -> Spring MVC controller -> transactional service -> JDBC -> PostgreSQL.
Flyway initializes the schema. The caller supplies an order UUID as the idempotency key. A unique insert claims the key, then a conditional stock update prevents overselling. Both writes commit together; an unchecked exception rolls back both. Under PostgreSQL's default READ COMMITTED isolation, a competing insert waits for the winner, then a separate SELECT sees its committed order. A competing inventory update rechecks the stock predicate after waiting.

## Cancellation
`PUT /orders/{id}/cancellation` (empty body) returns the order with status CANCELLED; unknown IDs return 404. Repeat the request safely. Replaying the original placement returns the current cancelled order, never reserves stock again; use a new UUID for a new purchase.

V2 adds a constrained status column without editing the original migration. Cancellation locks the order row, restores inventory and updates status in one transaction. Concurrent cancellations serialize on that row; only the first restores stock. Placement and cancellation both acquire order before inventory locks. Orders are retained as idempotency records, not deleted. A cancellation arriving before an order exists can return 404 and must be retried by the caller.

## Tests
Run `mvn test` with Docker running. Testcontainers starts a real PostgreSQL instance; Spring starts a real HTTP server. The original five tests cover replay/conflict, rollback/retry, validation, concurrent overselling and concurrent duplicate requests. Three additional tests cover repeated cancellation, unknown IDs and eight concurrent cancellations. No mock database.

## Tradeoffs
Single-SKU orders only; no payment, TLS, OpenAPI, stock administration or distributed messaging. Loopback-only demo. JDBC makes transaction semantics visible rather than hiding them behind ORM. The schema deliberately omits a foreign key so unknown SKUs can be rejected by the conditional update; a future stock administration feature should enforce referential integrity. The initial migration seeds demo stock. Failed orders do not reserve their UUID. No production security or performance claims. Docker image tags and dependencies are not digest-pinned.

## Verification
Source and test suite authored with AI assistance on 2026-12-11. The original implementation's hosted [CI run](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/48768989671) reported success. Cancellation was added with AI assistance on 2026-12-12; [its hosted CI succeeded](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/48965847127). The security extension was AI-assisted on 2026-12-13; its build and tests are pending verification.

## Security and read API

Spring Security authenticates HTTP Basic credentials against two in-memory accounts with BCrypt hashes. Both passwords must be supplied at startup, distinct and 16–72 UTF-8 bytes. No default credentials. Use the same exported variables in the client shell (or enter the password interactively with curl -u operator).

| Endpoint | Reader | Operator |
| --- | --- | --- |
| GET /orders/{id} | allowed | allowed |
| PUT /orders/{id} | denied | allowed |
| PUT /orders/{id}/cancellation | denied | allowed |

Anonymous or invalid credentials receive 401; authenticated readers attempting writes receive 403. Unknown authenticated reads return 404. Other routes are denied. Three new HTTP integration tests check authentication, authorization, read results and unchanged inventory after denied writes; existing eight tests now authenticate as operator.

Architecture: HTTP -> Spring Security filter chain -> role check -> MVC -> transactional service -> PostgreSQL. This is a local CLI demonstration, not production authentication: Basic credentials travel without TLS on loopback; CSRF is disabled for this CLI-only design, which must not be exposed to browsers or external networks. Roles are global, not tenant or owner scoped. No account lifecycle, rate limiting, identity provider, audit trail or credential rotation endpoint. Passwords are environment inputs, not committed; test credentials are synthetic. A production version should use TLS, an identity provider, object-level authorization and appropriate CSRF protection for browser clients.

## Operational diagnostics (2026-12-15)

AI-assisted extension. The main-branch security CI failed on December 13 ([run](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/49101358122)); the password encoder and error-dispatch fix from the existing fix branch has now been applied to main. The new combined version is not yet verified.

With the application running locally as above:
```sh
curl -u operator http://127.0.0.1:8080/actuator/health
curl -u operator http://127.0.0.1:8080/actuator/prometheus
curl -i -u reader http://127.0.0.1:8080/orders/11111111-1111-4111-8111-111111111111
mvn verify
```
curl prompts for the appropriate password. Health and metrics are operator-only; health details and other actuator endpoints are not exposed.

Architecture: request -> correlation filter -> security -> MVC -> transaction -> PostgreSQL. Actuator checks database connectivity; Micrometer records HTTP request counts and latency histograms, exported in Prometheus format. The filter generates a fresh UUID per request and returns X-Request-ID; its key-value completion log contains the ID, status, duration and escaped-exception flag, not client headers, URLs or payloads.

Incident exercise: place an order, replay it with a different quantity (409), inspect the response ID and find the corresponding completion log. Compare HTTP counts and latency before and after the exercise. Example PromQL after configuring an authenticated external scraper:
```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket[5m])))
```
Metrics count HTTP attempts, not committed orders; retries are counted separately. No per-order or request-ID metric labels are intended. Histograms cost memory and series cardinality; no external scraper, dashboard, alerting, tracing or durable log storage is included. Health is not a full business-readiness check. Completion logs are synchronous servlet diagnostics, not distributed traces; escaped exceptions are recorded as 500 estimates. Other framework logs are outside this filter's privacy guarantee. Keep the service on loopback.

Two new integration tests cover endpoint access and request IDs/templated metric labels. Existing Maven CI covers the tests. Local Java 21 is available but Maven and Docker were unavailable in the authoring environment; no new test pass is claimed.

## Observability regression investigation (2026-12-16)

Hosted [CI](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/49524506327) ran 13 tests: 11 passed, two failed with HTTP 404 on monitoring requests. Startup reported only one exposed actuator endpoint. Spring Boot integration tests suppress external meter registries by default; the test class now opts into observability with @AutoConfigureObservability so the real Prometheus registry can be exercised. This is an AI-assisted candidate fix, not a verified pass. Production exposure and authorization are unchanged. The existing HTTP assertions remain intact. Run `mvn verify` with Java 21 and Docker to reproduce; inspect the endpoint exposure log and Surefire reports if it fails.

## Metric cardinality and privacy (2026-12-17)

The December 16 candidate fix exposed both endpoints, but [CI](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/49780574410) still failed: 12 of 13 tests passed; the remaining assertion found an order UUID in the Prometheus response. The exact originating series was not captured in the logs.

AI-assisted improvement: a Micrometer MeterFilter now allowlists URI labels for http.server.requests and maps other values to OTHER before registration. Known route templates remain distinct. This bounds URI cardinality and prevents raw path identifiers in that label, including paths rejected before MVC routing. Other meter names and labels are not covered by this policy. New routes must be explicitly added; unexpected paths lose per-route detail intentionally. No security rules or existing privacy assertions were relaxed.

Two new tests exercise the mapping policy and anonymous/denied HTTP paths with synthetic UUIDs. Run Java 21 and Docker with `mvn verify` as above; existing CI executes the suite. New build and tests are pending verification. No deployment or performance claim.

[Back to portfolio](../../README.md)

## Transactional outbox and local projection (2026-12-20)

AI-assisted learning extension. V3 adds a PostgreSQL trigger that records placement and status changes in the same transaction as the order. Rollback removes the event; replay without a state change does not emit another event. Existing orders are not backfilled.

Order transaction -> orders + order_outbox -> polling consumer -> order_projection.
Enable the optional local worker with `mvn spring-boot:run -Dspring-boot.run.arguments=--orderflow.outbox.enabled=true` after the setup above. Place and cancel an order, then inspect `SELECT * FROM order_outbox ORDER BY event_id;` and `SELECT * FROM order_projection;` using a local PostgreSQL client. Polling is off by default and in tests.

The worker locks up to 100 pending events with SKIP LOCKED, updates the projection only for newer event IDs, and acknowledges within the same database transaction. A failure rolls back the batch; the next poll retries. The projection is eventually consistent, not a public API. This demonstrates a database-local outbox, not external broker delivery or exactly-once distributed messaging. No dead-letter policy, retention, backfill, external broker or production deployment; a permanently failing event can impede progress. Trigger coupling trades explicit application events for database-enforced capture.

Three new integration tests cover rollback and duplicate requests, consumer transaction rollback, and older event replay. Existing CI runs Maven verify. The December 17 [CI run](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/50037583200) failed compilation because MeterFilter.forMeters is unavailable; this change replaces it with a scoped map override without relaxing privacy assertions. New build and tests are not yet verified.

## Cross-meter URI privacy (2026-12-22)

AI-assisted candidate regression fix. The [December 20 CI](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/50616350621) compiled and ran 18 tests, with 16 passing and two privacy assertions failing. The original filter only handled server meters; client or other instrumentation may also register raw URI labels. The originating meter family is not confirmed by the logs. The filter now applies the same finite URI allowlist to every meter with a URI tag, before registration. This intentionally collapses unknown client routes too, trading route-level detail for bounded cardinality. Other tag keys and logs are not covered. Existing HTTP assertions are unchanged. A new registry-level test exercises 100 distinct paths per meter family, checks aggregation and preservation of known routes and unrelated tags. Run `mvn -Dtest=MetricPrivacyTest test` without Docker, or `mvn verify` with Docker for the full suite. Existing CI is retained. Local Java 21 is available; Maven and Docker are absent, so the new tests have not been executed locally. No new CI pass or deployment is claimed.


## Verified metric privacy regression fix (2026-12-24)

AI-assisted maintenance. The [December 22 CI run](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/51039704914) failed during test compilation: `SimpleMeterRegistry` in the resolved Micrometer version is not `AutoCloseable`. The registry-level test now closes the registry explicitly in a `finally` block without changing any assertions or application authorization rules.

The [verified fix commit](https://github.com/yigitegeozpamuk/yigitegeozpamuk/commit/62ee726c7052c0841a533b9cc99443bcf135c4e1) ran `mvn --batch-mode verify` on Java 21 in [GitHub Actions](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/51570498494). All 19 tests passed (18 `OrdersTest` integration tests and 1 `MetricPrivacyTest` unit test), with zero failures, errors or skips. Maven reported BUILD SUCCESS in 19.949 seconds. The two previously failing HTTP privacy assertions now pass. This verifies the exercised scenarios, not comprehensive anonymity or production readiness; other metric tag keys, logs and deployment remain outside this guarantee. No local Maven/Docker run or production deployment is claimed.
