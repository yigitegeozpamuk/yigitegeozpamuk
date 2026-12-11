# GestureLab

**Reality, in your hands.** A browser-based spatial interaction playground that turns hand gestures into real-time visual effects. Built as a creative computing portfolio project.

## Features

- Two-hand region selection with MediaPipe Hand Landmarker (21 landmarks per hand)
- Six visual treatments: chromatic, pixelation, magnification, negative, glass panel, monochrome
- Intensity control, smoothed region coordinates, optional landmark overlay
- Camera-free pointer demo and PNG export
- Local processing of camera frames; no backend or API key

## Run locally

```sh
python3 -m http.server 8000
```

Open <http://localhost:8000>. Drag to experiment in demo mode, or choose **Enable camera**, grant camera permission, and move your two index fingers to define the effect region. Chrome or Edge recommended. Camera mode needs internet to download the pinned MediaPipe runtime and model from external hosts. Deploy via any HTTPS static host.

## Architecture

```mermaid
flowchart LR
  Camera --> MediaPipe --> Geometry --> Canvas
  Pointer --> Geometry
  Camera --> Canvas
  DemoScene --> Canvas
  Canvas --> PNG
```

`app.mjs` handles rendering, input and lifecycle. `geometry.mjs` implements bounded regions, mirroring and smoothing as pure functions. `style.css` provides responsive layout.

## Tests

```sh
node --check app.mjs
node --test tests/*.test.mjs
```

CI checks JavaScript syntax and geometry logic. These tests do not validate camera hardware, tracking accuracy or visual performance. The authoring environment has no webcam, so live hand tracking requires a manual smoke test.

## Privacy and limitations

Camera frames are processed locally; ordinary network requests fetch the runtime and model. PNG exports are generated in the browser. The demo is an original implementation inspired by gesture-based visual interaction, not a reproduction of any reference video. Tracking depends on illumination, camera and device performance. The FPS readout is render-loop FPS, not independent inference throughput. The fixed 16:9 canvas may stretch a non-16:9 camera feed.

## Roadmap

- Pinch-based freeze and drag of captured image panels
- GPU shaders and particle fields
- Recorded interaction demos and browser/device benchmarks
- Accessibility improvements for non-pointer input

## v2 — Dual-hand stability

- Adaptive time-based smoothing; stable spatial ordering for opposite corners.
- 220 ms hold on short detection gaps; amber outline marks held (not measured) coordinates.
- Tuned detection/presence/tracking thresholds; GPU initialization with CPU fallback.
- Frame-aligned inference and rendering, native camera aspect ratio, separate inference diagnostics.
- Inference still runs on the main thread; thresholds trade sensitivity for possible false positives. Real camera performance depends on device and lighting. Automated tests cover geometry and simulated detection sequences, not camera accuracy.

Run all tests: `node --test tests/*.test.mjs`.
