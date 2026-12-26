# TestPilot — local test orchestration

AI-assisted educational project, not professional experience or physical hardware validation.

## Run
Python 3.11+, no third-party packages. From this directory:
```sh
python -m unittest -v
python runner.py demo.json --workers 4 --out reports
```
The manifest describes trusted Python subprocess arguments, a unique case name, a logical device ID and a timeout in seconds (0–300). The demo uses synthetic sensor assertions. Exit 0 means every case passed; 1 means at least one failed, timed out or could not launch; invalid configuration exits 2.

## Architecture and tradeoffs
JSON manifest -> validation -> bounded thread pool -> per-device mutex -> Python subprocess -> ordered results -> JSON and JUnit XML. Different device IDs may run concurrently; one device is exclusive within a single runner process. Results preserve manifest order, not execution order. Timeouts start after acquiring the device lock. No retry hides failures. Output is discarded to avoid unbounded capture; this sacrifices diagnostic detail. Only trusted manifests may be executed: no sandbox, process-tree cleanup, cross-process device leases, real hardware adapter, distributed scheduling or production deployment. Reports overwrite prior files; use a fresh output directory per run. Worker threads waiting on a busy device can reduce utilization.

Tests cover real subprocess success, failure and timeout, XML counts, device exclusivity and parallelism with a mocked subprocess, invalid manifests and launch errors. CI configuration is included; hosted and local test results are not yet verified at authoring time.

[Back to portfolio](../../README.md)
