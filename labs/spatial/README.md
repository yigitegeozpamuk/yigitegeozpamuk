# Spatial Intelligence Portfolio

Four AI-assisted learning prototypes in browser-based spatial computing, optics and industrial reliability.

| Project | Version | Focus | Local numerical tests |
| --- | --- | --- | ---: |
| [GestureLab](./gesturelab) | 2.0 | Gesture-controlled visual effects with two-hand smoothing | 11 |
| [PHANTOM](./phantom) | 0.2 | Industrial failure simulation and fixed-region visual fixture inspection | 14 |
| [AETHER](./aether) | 0.1 | Relative depth maps and single-frame point cloud export | 9 |
| [SPECTRA](./spectra) | 0.1 | RGB optical image analysis and measurement exports | 12 |

## Run locally

Clone the portfolio repository, then navigate to one project directory. Run:

```sh
python3 -m http.server 8000
```

Open http://localhost:8000. Camera access needs permission and localhost or HTTPS. The demo scenes are synthetic. GestureLab and AETHER need internet access to obtain their pinned model runtimes and weights.

## Tests

From each project directory, with Node.js 20+:

```sh
node --test tests/*.test.mjs
```

All 46 numerical tests passed against the local source release before publication. This does not establish real-camera performance, hardware safety certification, calibrated depth accuracy or production readiness. See each project's README for details.
