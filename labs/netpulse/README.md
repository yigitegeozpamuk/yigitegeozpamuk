# NetPulse — TCP health monitor

AI-assisted educational implementation. Python 3.11+, standard library only.

## Run locally

Start a local service in one terminal: `python -m http.server 8000 --bind 127.0.0.1`.

In another terminal:

```sh
cd labs/netpulse
python netpulse.py targets.json
python -m unittest -v
```

The CLI outputs JSON and exits 1 if any target fails. Only monitor systems you are authorized to check.

## Architecture

JSON configuration → validated targets → bounded asyncio worker pool → TCP connection with deadline → ordered results → JSON report.

TaskGroup manages worker lifetime; a shared iterator distributes work without creating one task per target. Monotonic time measures connection latency including DNS resolution. The result list preserves input order.

## Tradeoffs

TCP reachability does not prove application health. Availability is the fraction of successful probes in one batch, not historical uptime. The pool bounds concurrent probes but the configuration and results occupy O(n) memory. No TLS verification, HTTP checks, historical storage, scheduling, or distributed agents. CI runs seven test cases including loopback integration and mocked failure paths; hosted results are not yet verified.

[Back to portfolio](../../README.md)
