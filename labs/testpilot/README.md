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
JSON manifest -> validation -> per-device FIFO queues -> ready-device dispatcher -> bounded thread pool -> Python subprocess -> ordered results -> JSON and JUnit XML. Different device IDs may run concurrently; one device is exclusive within a single runner process. Results preserve manifest order, not execution order. Timeouts start when the subprocess is launched. No retry hides failures. Output is discarded to avoid unbounded capture; this sacrifices diagnostic detail. Only trusted manifests may be executed: no sandbox, complete process-tree containment, cross-process device leases, real hardware adapter, distributed scheduling or production deployment. Reports overwrite prior files; use a fresh output directory per run. The dispatcher submits at most one case per device and at most one per available worker slot. Completed devices return to the end of the ready queue; simultaneous completions are processed in manifest order. This avoids worker starvation caused by queued same-device jobs, preserves per-device FIFO, and keeps report order unchanged. It does not guarantee fairness across separate runner processes.

Tests cover real subprocess success, failure and timeout, XML counts, device exclusivity and parallelism with a mocked subprocess, invalid manifests and launch errors. CI configuration is included; hosted and local test results are not yet verified at authoring time.

[Back to portfolio](../../README.md)

## Device-aware scheduling (2026-12-28)

AI-assisted improvement. Previously, two workers could both be occupied by cases for device A while device B was idle. The dispatcher now owns device availability instead of blocking worker threads on locks. Two regression tests exercise this scenario with an event handshake and single-worker round-robin ordering. Existing subprocess and reporting tests are retained. Run `python -m unittest -v`; hosted and local verification pending. Process-tree cleanup and bounded diagnostic capture remain future work.

## POSIX process lifecycle (2026-12-30)

AI-assisted maintenance. Each POSIX case starts a new session; on timeout or normal exit the runner sends SIGKILL to the original process group and waits for the direct child. This prevents ordinary inherited-group descendants from continuing to use a logical device. Descendants that create a new session or group can escape; this is not a sandbox. Windows retains direct-child-only timeout behavior. Output remains discarded; bounded diagnostic capture is future work. A POSIX regression test starts a real child that writes a delayed marker and checks that timeout prevents that write. Run `python -m unittest -v`. Local and hosted verification pending.
