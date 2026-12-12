# OrderFlow — transactional order API

AI-assisted educational implementation, not professional experience or a deployed service.

## Run
Requires Java 21, Maven 3.9+ and Docker with Compose. Set a local development password in your shell (do not commit it):
```sh
export DB_PASSWORD="$(openssl rand -hex 24)"
docker compose up -d
mvn spring-boot:run
```
Wait for PostgreSQL to accept connections before starting the application. Reuse the same password for an existing database volume. In another terminal:
```sh
curl -i -X PUT http://127.0.0.1:8080/orders/11111111-1111-4111-8111-111111111111 -H 'Content-Type: application/json' -d '{"sku":"demo","quantity":3}'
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
Single-SKU orders only; no payment, authentication, TLS, OpenAPI, stock administration or distributed messaging. Loopback-only demo. JDBC makes transaction semantics visible rather than hiding them behind ORM. The schema deliberately omits a foreign key so unknown SKUs can be rejected by the conditional update; a future stock administration feature should enforce referential integrity. The initial migration seeds demo stock. Failed orders do not reserve their UUID. No production security or performance claims. Docker image tags and dependencies are not digest-pinned.

## Verification
Source and test suite authored with AI assistance on 2026-12-11. The original implementation's hosted [CI run](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/48768989671) reported success. Cancellation was added with AI assistance on 2026-12-12; its test execution is tracked separately in CI.

[Back to portfolio](../../README.md)
