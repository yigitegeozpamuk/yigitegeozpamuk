# ContractLab — Versioned Inventory API

AI-assisted educational implementation. Python 3.11+, standard library only.

## Run

```sh
cd labs/contractlab
python -m unittest -v
python service.py --db inventory.db --port 8080
```

In another terminal:

```sh
curl -i -X PUT http://127.0.0.1:8080/stock/demo -H 'If-None-Match: *' -d '{"quantity":5}'
curl -i http://127.0.0.1:8080/stock/demo
curl -i -X PUT http://127.0.0.1:8080/stock/demo -H 'If-Match: "1"' -d '{"quantity":8}'
```

## Architecture

```mermaid
flowchart TD
 A[HTTP client] --> B[Threaded HTTP handler]
 B --> C[Validate SKU and quantity]
 C --> D[SQLite BEGIN IMMEDIATE]
 D --> E{Version matches?}
 E -->|Yes| F[Write and commit]
 E -->|No| G[412 response]
 F --> H[Return new ETag]
```

GET returns 200 with a version ETag or 404. PUT creates with If-None-Match: * (201), or updates with the exact current quoted version in If-Match (200). Missing required precondition returns 428; conflicting versions return 412. Invalid quantities return 400. Each request uses a separate database connection; serialized SQLite writers make the read/check/write atomic. The eight-client race test demonstrates prevention of lost updates.

## Tradeoffs and limits

Loopback by default teaching server, not production-ready. No authentication, TLS, full HTTP conditional-header grammar, request deadlines, bounded worker pool, or database lock-error mapping. Only a single SQLite file; no distributed consistency. No OpenAPI yet. Future work: framework integration, PostgreSQL and load testing.

## Verification

Seven local integration tests passed on 2026-12-06 (3.592 seconds), using actual loopback HTTP connections and temporary databases. Hosted CI results not verified.

[Back to portfolio](../../README.md)

## Operational packaging (AI-assisted, 2026-12-07)

From this directory, with Docker and Compose v2:

```sh
docker compose up --build --wait
curl -f http://127.0.0.1:8080/health/ready
docker compose down
```

The image runs as UID 10001, with a read-only root filesystem in Compose and a named writable volume at /data. The container listens on all interfaces internally; Compose publishes only on host loopback. Liveness checks the HTTP process; readiness checks that the stock table can be queried (not writeability or full integrity). A failed readiness query returns 503 without leaking database errors. The volume survives ordinary down/up; down -v deletes it. No secrets are required. The base image tag is mutable; no production security certification or deployment is claimed.

Architecture: host loopback -> container HTTP handler -> SQLite named volume. Health checks probe readiness inside the container. A separate CI workflow builds the image and checks persistence across container recreation.

Verification: nine local Python tests passed (4.606 seconds), including readiness failure after dropping the table. Docker was unavailable locally; image build, Compose behavior and hosted CI remain unverified.
