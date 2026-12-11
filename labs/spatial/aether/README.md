# AETHER — Spatial Imaging Laboratory

A local-first research prototype for inspecting the visible surfaces of a static scene. The interface combines RGB input, relative inverse-depth visualization and an orbitable, exportable point cloud.

## Run

Open this directory in VS Code and click **Go Live** (Live Server), or run:

```sh
python3 -m http.server 8000
```

Open http://localhost:8000. The sample scene works offline. To use AI, choose **Enable camera → Scan frame** (or Open room image). The first scan downloads the model and runtime from public CDNs; an internet connection and sufficient memory are required. Use a static scene with no people. Camera access requires localhost or HTTPS. The camera stops on capture; this is intentionally a still-frame workflow, not live tracking.

## Architecture

- `src/geometry.mjs`: deterministic synthetic room renderer, depth normalization, projection and PLY export.
- `src/model-worker.mjs`: Transformers.js v3.7.2 / Depth Anything V2 Small, quantized WASM inference in a worker. Actual images are processed locally; model downloads are network requests.
- `src/app.mjs`: camera lifecycle, source selection, visualizations, controls and status reporting.
- `tests/geometry.test.mjs`: deterministic geometry tests. `npm test` requires Node 20+ and no dependencies.

## Scope and limitations

The sample is synthetic, not an AI prediction. The AI output is relative inverse depth, not metres. The point cloud is a heuristic single-view backprojection with an assumed focal length, so it is not a calibrated 3D scan, SLAM system or hidden-surface reconstruction. No person tracking, identification or prediction. The browser UI and synthetic path are testable offline; real model download, camera compatibility and inference time depend on the user's machine. Segmentation, gesture controls and spatial anchors are future work.

## Credits

Depth Anything V2 Small / ONNX Community: https://huggingface.co/onnx-community/depth-anything-v2-small — consult model terms before redistribution. Transformers.js: https://huggingface.co/docs/transformers.js/. Visual direction informed by Damir Sokolovsky's Unslop design guide (CC BY 4.0): https://github.com/heydamir/unslop.
