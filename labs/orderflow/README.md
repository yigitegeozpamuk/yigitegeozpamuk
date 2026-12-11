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

## Tests
Run `mvn test` with Docker running. Testcontainers starts a real PostgreSQL instance; Spring starts a real HTTP server. Five tests cover replay/conflict, rollback/retry, validation, concurrent overselling and concurrent duplicate requests. No mock database.

## Tradeoffs
Single-SKU orders only; no cancellation, payment, authentication, TLS, OpenAPI, stock administration or distributed messaging. Loopback-only demo. JDBC makes transaction semantics visible rather than hiding them behind ORM. The schema deliberately omits a foreign key so unknown SKUs can be rejected by the conditional update; a future stock administration feature should enforce referential integrity. The initial migration seeds demo stock. Failed orders do not reserve their UUID. No production security or performance claims. Docker image tags and dependencies are not digest-pinned.

## Verification
Source and test suite authored with AI assistance on 2026-12-11. Maven and Docker were unavailable in the local authoring environment, so compilation, integration tests and hosted CI are not yet verified.

[Back to portfolio](../../README.md)
