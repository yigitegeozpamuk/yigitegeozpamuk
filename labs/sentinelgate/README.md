# SentinelGate

AI-assisted educational Python token-bucket admission engine, not a production security gateway.

## Run
Python 3.11+, no dependencies.
```sh
cd labs/sentinelgate
python sentinel.py
python -m unittest -v
```

## Architecture
```mermaid
flowchart TD
 A[Trusted client identity] --> B[Acquire lock]
 B --> C[Refill or allocate bounded bucket]
 C --> D{Token available?}
 D -->|Yes| E[Consume token and admit]
 D -->|No| F[Deny with retry delay]
```
A monotonic clock and a single lock make admission atomic. Each identity gets a separate token bucket. New identities are denied when storage is full unless fully replenished buckets can be discarded. This avoids resetting active quotas. Existing identities take O(1) work; new identities at capacity require O(n) scanning. A single lock limits throughput; state is process-local and lost on restart. Identity must come from a trusted authentication layer, not arbitrary client headers. High-cardinality clients can deny new identities; this is a deliberate fail-closed tradeoff. Floating-point refill is approximate. No HTTP adapter, authentication, distributed storage, or DDoS protection is implemented. Those are future work.

## Verification
Seven local tests passed in 0.010 seconds on 2026-12-02, including 100 concurrent admissions, burst limit, refill, isolation, bounded state, invalid inputs and refill cap. Hosted CI not verified.

[Back to portfolio](../../README.md)
