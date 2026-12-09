# HTTP Resilience — Java integration lab

AI-assisted educational implementation. Extends the portfolio's Java resilience and TCP monitoring themes into real HTTP integration. Requires JDK 17+; no external dependencies.

## Setup
```sh
cd labs/http-resilience
javac Probe.java ProbeTest.java
java ProbeTest
java Probe http://localhost:8080/health/ready
```
The last command requires a running service supporting HEAD.

## Architecture
Caller -> request validation -> nonblocking semaphore admission -> shared JDK HttpClient -> outcome classification -> concurrent counters. A finally block releases the permit even on interruption or failure. Saturated calls fail immediately instead of queuing. HEAD requests avoid downloading normal response bodies. Redirects are not followed.

## Tradeoffs
This is a trusted-target CLI/library, not an externally exposed URL checker. Do not accept arbitrary untrusted URLs (SSRF risk). HEAD support varies by server. The timeout is the JDK request timeout, not a hard end-to-end deadline for arbitrary DNS or body processing. Limits are per instance, not distributed. Counters are approximate during concurrent updates; interruption propagates without recording an outcome. No retries, circuit breaker integration, authentication, metrics exporter or production deployment. IO error classification is implemented but not covered by the current test.

## Verification
On 2026-12-09, compiled and ran the integration harness locally with OpenJDK 21.0.12.1. It passed HTTP 204/503 classification, concurrent saturation, timeout, permit recovery and counter assertions using a real loopback server. Hosted CI and Java 17 execution remain unverified. Timing-sensitive tests may fail on overloaded runners.

[Back to portfolio](../../README.md)
