# PHANTOM / Reliability laboratory

A browser-based research prototype for evaluating synthetic industrial equipment failure scenarios. No external API, account or model download is required.

## Run locally

From the project directory: `python3 -m http.server 8000`, then open http://localhost:8000. To run engine tests: `npm test` (Node.js 22 recommended).

## What works

- Fixed-step deterministic simulation (3 equipment units, 60 seconds, 200 ms increments).
- Five scenarios: normal operation, communication outage, thermal overload, low battery, combined failure.
- Two illustrative controller policies; compare unsafe unit-seconds, protective hold and availability.
- Isometric equipment state view, live telemetry, event log, JSON run and benchmark export.
- Responsive layout, keyboard focus, reduced-motion CSS, CI tests.

## Architecture

`src/engine.mjs` contains pure deterministic simulation and metric functions. `src/app.mjs` binds the browser interface, draws telemetry and isometric equipment illustrations, and exports results. `tests/engine.test.mjs` exercises the engine. A seeded generator controls normal communication variation.

## Scientific limits

The model is intentionally simplified and uses illustrative thresholds, not certified equipment limits. Unsafe time is defined as time operating with a modeled threshold violation; the guarded policy eliminates this by construction, not by proving real-world safety. The isometric floor is an equipment-state visualization, not a physical digital twin. No equipment-control hardware connection, human tracking, hidden-position estimates, trained AI or physical validation. Do not use for actual safety-critical control.

## Roadmap

1. More realistic synthetic equipment models and validation against public non-personal equipment datasets.
2. Scenario schema and independently reproducible batch experiments.
3. Sensitivity analysis, baseline comparison and research report.
4. Integration with an offline industrial simulation environment.

## Design credit

Design methodology informed by Unslop by Damir Sokolovsky (https://github.com/heydamir/unslop, CC BY 4.0). This project applies its visual principles to a new interface; the original skill is not installed or bundled.

## Camera lab (v0.2)

Use Camera lab > Enable camera on localhost or HTTPS, or Run demo. Place a bright green test card in the fixed inspection region, then cover it with opaque paper. The lab measures aggregate color coverage, holds on loss, and requires three valid samples to recover. It does not locate or track a subject, estimate hidden positions, record or upload video. The demo is synthetic. Color coverage is a limited optical test, not safety certification. Export measurements as JSON. The stream is stopped when leaving the camera tab.
