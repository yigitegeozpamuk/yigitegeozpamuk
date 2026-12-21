[← Portfolio](../README.md)

# ProductLens AI

A product manager reading a feature request needs to know who asked for it and what they actually said. ProductLens links each recommendation to feedback IDs and quotes so the team can check the evidence before moving an idea onto the roadmap.

## What happens when analysis fails?

In a December 2026 preview test, a 120-row submission failed validation. The app discarded the invalid response. That protected the roadmap, but the reviewer had no usable results after waiting for the entire batch.

The updated workflow processes 5, 10 or 20 records at a time. It keeps earlier successful batches, skips duplicate feedback and exports individual results for review. Smaller batches can require more model calls.

## What the tests established

| Test with synthetic English feedback | Observation |
| --- | --- |
| CSV import | All 60 rows appeared. Hiding 72 demo entries left the expected 60. |
| Live model check | All five inputs returned results. The sentiment totals matched expectations with two positive, one neutral and two negative. |
| Large batch regression | The automated test uses simulated model responses. Live performance at 120 rows remains unverified. |

Matching totals can hide individual mistakes. The next evaluation should compare each label with a human review, check whether every quote supports its recommendation and measure time and cost per completed batch.

**Stack** · React, TypeScript, TanStack Start, Zod and a server-side model gateway.
