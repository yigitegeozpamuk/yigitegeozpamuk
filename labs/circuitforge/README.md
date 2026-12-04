# CircuitForge — Java resilience lab

AI-assisted educational implementation of a thread-safe circuit breaker for unreliable downstream calls. Requires JDK 17+; no dependencies.

## Run

```sh
cd labs/circuitforge
javac CircuitBreaker.java CircuitBreakerTest.java
java CircuitBreaker
java CircuitBreakerTest
```

## Architecture

```mermaid
stateDiagram-v2
    CLOSED --> OPEN: consecutive failures reach threshold
    OPEN --> HALF_OPEN: cooldown elapsed and request admitted
    HALF_OPEN --> CLOSED: probe succeeds
    HALF_OPEN --> OPEN: probe fails
```

Admission and completion synchronize on the breaker; downstream calls execute outside the monitor. Generation tickets prevent late completions from a previous state from changing the current state. Only one recovery probe is admitted. The monotonic clock is injectable for deterministic tests.

## Tradeoffs

Failure counts follow completion order, not admission order. Every thrown exception or error counts as failure. The breaker is per process and per instance; it does not provide timeouts, retries, bulkheads, metrics, persistence or distributed coordination. A hung recovery probe blocks further admissions until it returns. Use a downstream timeout in real integrations. This is not a production library.

## Verification

Six executable test scenarios cover threshold, reset, recovery boundary, failed probe, concurrent probe exclusion and stale completion. Hosted CI results are not yet verified.

[Back to portfolio](../../README.md)
