# SPECTRA / Optical Intelligence Laboratory

A local-first browser instrument for visualizing light, image structure and colors in live camera frames. AI-assisted portfolio learning project; all processing uses conventional image analysis, not a trained model.

## Run

Open this directory in VS Code and click Go Live, or run `python3 -m http.server 8000` and visit http://localhost:8000. Sample mode works offline. Camera requires localhost or HTTPS plus permission. Point the camera at objects and surfaces. Use the sample or an uploaded local image without a camera.

## Features

- Six analysis modes: RGB, false color, edge structure, focus peaking, monochrome and clipping map.
- 32-bin luminance histogram, mean luminance and clipped pixel fraction from the unmodified input.
- Adjustable display gain and focus edge threshold; sample averaged RGB from a 7×7 neighborhood.
- Export processed PNG and measurement JSON; no server or API key.
- Synthetic scene, responsive UI, keyboard-operable controls and CI tests.

## Architecture

`optics.mjs` contains pure image analysis functions; `app.mjs` manages capture, rendering, UI state and exports. `node --test tests/*.test.mjs` tests numerical invariants. Processing is throttled to roughly 15 updates per second, with performance dependent on hardware. Camera tracks are released when switching source or leaving the page.

## Limits

This is an uncalibrated RGB image analysis tool, not a spectrometer, thermal camera, precision colorimeter or physical material identifier. False color represents image brightness, not temperature. Focus peaking highlights local gradients, not optical focus ground truth. Camera auto-exposure and white balance affect measurements. No person tracking, identification or hidden-position prediction. The sample is synthetic, and real hardware results vary.
