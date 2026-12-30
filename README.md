![Yiğit Ege Özpamuk · Software engineering and product design](./assets/profile-banner.svg)

I study software engineering at the University of Europe for Applied Sciences in Potsdam. I design interfaces in Figma and build the services behind them in Python and Java. My projects range from helping a student start a study session to handling two clients updating the same inventory item.

**Berlin, Germany** · Seeking a software or product engineering internship from **late July 2027**.

## AI products

[**ProductLens AI**](./projects/productlens.md) helps product teams trace a recommendation back to customer feedback. [Read how a failed 120-row analysis changed the workflow](./projects/productlens.md#what-happens-when-analysis-fails).

[**AgentLedger**](https://github.com/yigitegeozpamuk/agentledger) estimates AI costs by work item from Mastra Factory events. The dashboard separates priced usage from runs with missing pricing data. [Try the local demo](https://github.com/yigitegeozpamuk/agentledger#quick-start).

## Selected engineering work

| Project | Design decision | See it in code |
| --- | --- | --- |
| [**ContractLab**](./labs/contractlab) · Python, HTTP, SQLite | An inventory update must include the version the client last read. When eight clients update that version at once, one succeeds and seven receive HTTP 412. | [Concurrent update test](./labs/contractlab/test_service.py) |
| [**RelayQueue**](./labs/relayqueue) · Python, SQLite | Each worker receives a lease token. If its lease expires and another worker claims the job, the original worker can no longer mark it complete. | [Lease expiry and recovery tests](./labs/relayqueue/test_queue.py) |
| [**HTTP Resilience**](./labs/http-resilience) · Java | A slow endpoint can occupy the probe's last slot. The next call reports saturation immediately, and the slot becomes available when the request finishes. | [Local HTTP integration test](./labs/http-resilience/ProbeTest.java) |
| [**OrderFlow**](./labs/orderflow) · Java 21, Spring Boot, PostgreSQL | Transactional stock reservation and idempotent cancellation ([CI passed](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/48965847127)); Spring Security reader/operator roles and [operational diagnostics](./labs/orderflow#operational-diagnostics-2026-12-15) (health, Prometheus, request correlation); [monitoring regression investigation](./labs/orderflow#observability-regression-investigation-2026-12-16); [bounded metric URI labels](./labs/orderflow#metric-cardinality-and-privacy-2026-12-17); [transactional outbox and local projection](./labs/orderflow#transactional-outbox-and-local-projection-2026-12-20); [Dec 20 CI: 16/18 tests passed](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/50616350621); [cross-meter URI privacy and regression fix](./labs/orderflow#verified-metric-privacy-regression-fix-2026-12-24) — [Dec 24 CI: 19/19 tests passed](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions/runs/51570498494). | [PostgreSQL integration tests](./labs/orderflow/src/test/java/lab/orderflow/OrdersTest.java) |

[**TestPilot**](./labs/testpilot) — Python test orchestration with [device-aware FIFO scheduling](./labs/testpilot#device-aware-scheduling-2026-12-28), [POSIX process-group cleanup](./labs/testpilot#posix-process-lifecycle-2026-12-30), timeouts and JUnit reports (AI-assisted; CI verification pending).

These are AI-assisted learning projects. Each project includes setup instructions and design tradeoffs. [Browse all engineering labs](./labs) · [View CI runs](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions)

## Product & design

<a href="./projects/crave.md"><img src="./assets/crave-card.svg" alt="Explore CRAVE, a food discovery app" width="48%"></a> <a href="./projects/mindbridge.md"><img src="./assets/mindbridge-card.svg" alt="Explore MindBridge, a student focus and reflection app" width="48%"></a>

[**CRAVE**](./projects/crave.md) lets viewers save dishes from a short-video feed into searchable collections. Built with Next.js, TypeScript and Supabase.

[**MindBridge**](./projects/mindbridge.md) helps students choose a first step, start a focus session and reflect on what helped. Built with JavaScript, Python and FastAPI.

[**CrowdShield**](./projects/crowdshield.md) is my academic systems design project on crowd monitoring and the information venue staff need during an event.

## Spatial computing & computer vision — prototype series

Four AI-assisted learning prototypes exploring local camera processing, industrial reliability and spatial interfaces. [Browse the source code, setup guides and tests](./labs/spatial). The four projects are maintained as independent directories in this portfolio repository.

| Project | Engineering focus | Validation |
| --- | --- | --- |
| [**GestureLab**](./labs/spatial/gesturelab) | Two-hand interaction, adaptive smoothing and browser-based image effects | 11 automated tests |
| [**PHANTOM**](./labs/spatial/phantom) | Synthetic industrial failure simulation and fixed visual-signal inspection | 14 automated tests |
| [**AETHER**](./labs/spatial/aether) | Relative depth visualization and single-frame point cloud export | 9 automated tests |
| [**SPECTRA**](./labs/spatial/spectra) | RGB image analysis, luminance histograms, focus peaking and color sampling | 12 automated tests |

These are research and learning prototypes, not production or safety-certified systems. Physical camera and model validation remain separate from automated numerical tests.

## Further engineering work

| Topic | Labs |
| --- | --- |
| Concurrency & resilience | [CacheForge · caching](./labs/cacheforge) · [CircuitForge · circuit breakers](./labs/circuitforge) · [SentinelGate · rate limiting](./labs/sentinelgate) |
| Data integrity & access control | [LedgerCore · atomic transfers](./labs/ledgercore) · [AccessLedger · tenant isolation and audit logs](./labs/accessledger) |
| Networking | [NetPulse · asynchronous TCP health checks](./labs/netpulse) |

Alongside these projects, I help organize student events with TSC Berlin. My [engineering notebook](./learning/engineering.md) covers coursework in software architecture, databases and networks.
