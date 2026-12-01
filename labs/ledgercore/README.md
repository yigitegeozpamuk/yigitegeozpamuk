# LedgerCore

AI-assisted educational Python/SQLite transfer engine, not a production banking system.

## Run

Python 3.11+, no external dependencies.

```sh
cd labs/ledgercore
python -m unittest -v
```

```python
from ledger import Ledger
from tempfile import TemporaryDirectory
from pathlib import Path
with TemporaryDirectory() as tmp:
    ledger = Ledger(Path(tmp) / 'demo.db')
    ledger.create_account('alice', 1000)
    ledger.create_account('bob')
    ledger.transfer('order-1', 'alice', 'bob', 250)
    print(ledger.balances())
    print(ledger.journal())
```

Amounts are integer minor units of a single unspecified currency.

## Architecture

```mermaid
flowchart TD
 A[Transfer request] --> B[BEGIN IMMEDIATE]
 B --> C[Check idempotency key]
 C --> D[Conditional debit]
 D --> E[Conditional credit]
 E --> F[Insert transfer record]
 F --> G[Commit]
 D -->|Failure| H[Rollback]
 E -->|Failure| H
```

SQLite serializes writers; each operation opens and closes its own connection. A unique transfer key detects retries and rejects conflicting payloads. Debit, credit and transfer record share one transaction. The journal derives balanced signed entries from each transfer; opening balances are not journaled. This is not a full double-entry accounting system.

## Tradeoffs

Single database file, serialized writes, no distributed guarantees. No authentication, currency conversion, reconciliation, immutable audit enforcement or external payment integration. Direct database modifications can bypass application invariants. Journal ordering is by key, not chronological. Database lock timeouts propagate to callers. Account balances are capped at 10^15 minor units. Future work: PostgreSQL integration, append-only opening entries, reconciliation and load testing.

## Verification

Seven local unittest cases passed on 2026-12-01, including concurrent overdraft prevention and concurrent replay. Hosted CI results not verified.

[Back to portfolio](../../README.md)
