# AccessLedger — tenant-scoped authorization lab

AI-assisted educational implementation, Python 3.11+, SQLite, no dependencies.

## Run

```sh
cd labs/accessledger
python access.py
python -m unittest -v
```

The demo creates temporary credentials and documents, prints hello, and removes the database.

## Architecture

```mermaid
flowchart TD
 A[Caller with opaque token] --> B[SHA-256 lookup]
 B --> C[Resolve tenant and role]
 C --> D{Authorized operation?}
 D -->|No| E[Deny]
 D -->|Yes| F[Tenant-scoped query]
 F --> G[Write and audit in same transaction]
 F --> H[Read document]
```

Trusted operators issue and revoke random 256-bit credentials. Only digests are stored; tenant identity comes from the credential, never from a caller-supplied tenant argument. Readers cannot write. Composite document keys isolate tenants. BEGIN IMMEDIATE serializes access with revocation and ensures write and audit commit together. Parameterized SQL avoids query injection.

## Tradeoffs and threat model

This is an in-process service layer, not an HTTP API. The trusted operator and database file must be protected; direct database access bypasses policy. Tokens are bearer credentials, with no expiry, rotation automation, transport protection or rate limiting. SHA-256 is appropriate here for high-entropy random tokens, not passwords. Audit records cover successful writes only, not reads, denials, actor identity or timestamps; they are not tamper-proof. All operations acquire a SQLite writer reservation, limiting throughput. No production deployment or security certification is claimed.

## Verification

Eight local tests passed in 0.192 seconds on 2026-12-08, including tenant isolation, role denial, revocation, unknown token, digest storage, forced audit failure rollback, concurrent writes and input validation. Demo printed hello. Hosted CI not verified.

[Back to portfolio](../../README.md)
