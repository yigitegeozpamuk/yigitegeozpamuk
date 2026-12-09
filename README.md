![Yiğit Ege Özpamuk · Software engineering and product design](./assets/profile-banner.svg)

I'm a Software Engineering BSc student at the University of Europe for Applied Sciences in Potsdam. I prototype interfaces in Figma and build backend projects in Python and Java. One question I like to test in code is what happens when two requests arrive at the same time.

**Based in Berlin · Available for software or product engineering internships in Germany from late July 2027.**

## Selected engineering work

| Project | Design decision | See it in code |
| --- | --- | --- |
| [**ContractLab**](./labs/contractlab) · Python, HTTP, SQLite | An inventory update must include the version the client last read. When eight clients update that version at once, one succeeds and seven receive HTTP 412. | [Concurrent update test](./labs/contractlab/test_service.py) |
| [**RelayQueue**](./labs/relayqueue) · Python, SQLite | Each worker receives a lease token. If its lease expires and another worker claims the job, the original worker can no longer mark it complete. | [Lease expiry and recovery tests](./labs/relayqueue/test_queue.py) |
| [**HTTP Resilience**](./labs/http-resilience) · Java | A slow endpoint can occupy the probe's last slot. The next call reports saturation immediately, and the slot becomes available when the request finishes. | [Local HTTP integration test](./labs/http-resilience/ProbeTest.java) |

These are AI-assisted learning projects. Each project includes setup instructions and design tradeoffs. [Browse all engineering labs](./labs) · [View CI runs](https://github.com/yigitegeozpamuk/yigitegeozpamuk/actions)

## Product & design

**[CRAVE](./projects/crave.md)** — A mobile-first food discovery project. The design starts with a short video feed and explores how someone can find a dish again after scrolling past it. Web frontend and Supabase. Private project in development.

**[MindBridge](./projects/mindbridge.md)** — A student wellbeing project that brings reflection, planning and focus tools into one web experience. Python and FastAPI backend. Private project in development.

**[CrowdShield](./projects/crowdshield.md)** — An academic systems design project about crowd monitoring at events. The work focuses on operator needs, system requirements and how to divide responsibilities between components.

## Further engineering work

| Topic | Labs |
| --- | --- |
| Concurrency & resilience | [CacheForge · caching](./labs/cacheforge) · [CircuitForge · circuit breakers](./labs/circuitforge) · [SentinelGate · rate limiting](./labs/sentinelgate) |
| Data integrity & access control | [LedgerCore · atomic transfers](./labs/ledgercore) · [AccessLedger · tenant isolation and audit logs](./labs/accessledger) |
| Networking | [NetPulse · asynchronous TCP health checks](./labs/netpulse) |

Alongside these projects, I help organize student events with TSC Berlin. My [engineering notebook](./learning/engineering.md) covers coursework in software architecture, databases and networks.
