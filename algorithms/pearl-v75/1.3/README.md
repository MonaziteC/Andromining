# Pearl V75 1.3 — P13 Preview3-A

**Publication type:** source-only algorithm snapshot. No AMP/APK is included, and this publication did not run a build.

## Algorithm

P13 is a fixed production policy selected from the Preview3-A comparison. It builds on the P646/P635 schedule and keeps the original P558 HMX producer, P567 Stage arithmetic and P568 Fold arithmetic.

The fixed path contains:

- Original P558 BS producer sequence: 96 Bias operations, 96 Retain operations, 16 deep MMA activations and 32 accumulator swaps.
- P567 Stage 10+6 arithmetic and the existing P568/P631 Fold/merge path.
- P646 logical record/hash/retirement mapping, with physical HMX producer and raw-ring order unchanged.
- Fixed Stage prefetch cfg1 = {1, 0, 1, 8}: base-panel prefetch at physical positions 0 and 8 modulo 16, first-band factor prefetch, positive/negative index prefetch, and next-logical-stage factor prefetch.
- P669 M4 helper cadence: retry/poll every eighth failed spin.
- Fixed protocol marker 5, streaming Full32-only admission, no candidate selector, no diagnostic replay, no active ABBA and no silent fallback.

Shorter tail requests are intentionally rejected by the P13 request guard. They are not redirected to P646 or P637. The startup lifecycle gate retains zero-target FULL, DELTA, forced-hit CPU XOR and invalidation checks; failure stops the path. The host continues normal proof and hit verification.

## Source map

- ../src/p569.c — shared HMX producer, P567 Stage and P568 Fold arithmetic.
- ../src/p635_pipeline.inc — P635 early half-Fold and exact merge path.
- ../src/p646_schedule.h — P646 logical mapping and ordered retirement.
- ../src/p13_stage_prefetch.h — fixed P13 prefetch and every-eight-poll helpers.

These are production algorithm source extracts, not the full native runtime. The runtime still provides worker state, HMX resource management, VTCM, RPC/transport, proof handling and internal helper definitions.

## Comparison evidence and device run

The Preview3-A selection record reports:

| Comparison | DSP | Wall |
|---|---:|---:|
| Preview3-A vs Preview1 | +0.4444% | -0.7411% |
| Preview3-A vs Preview2 | +6.0249% | +7.2313% |

The comparison record also reports 120/120 RPCs, 20/20 blocks, 120 MiB sampled Raw exact and 81,920 Stage quartets. Preview3-A was selected as the simpler fixed scheduling policy; this is not a claim that the previous numerical admission threshold passed, nor a claim of an 11 T result.

A subsequent real-device P13 run on SM8650 / Hexagon v75 / four HVX contexts / 8 MiB VTCM / batch 32 recorded 18 rate samples over 9.112 seconds:

| Metric | Observed |
|---|---:|
| Peak local throughput | 10.3848 TMAC/s |
| Elapsed-time-weighted local throughput | 9.3369 TMAC/s |
| Last four samples, weighted | 8.7520 TMAC/s |
| Maximum HMX/NSP sensor | 95.0 °C |
| Maximum HVX sensor | 90.0 °C |

The startup lifecycle gate passed in this run. The short snapshot does not establish 10–15 minute thermal stability or an accepted-share rate. The 1.3 short run and the 1.2 extended run are not an apples-to-apples performance comparison. Local TMAC/s is not pool TH/s.

## Provenance

- P13 source snapshot commit: 37d52403be8b9fd2f057b6e6a49433a5c29e42b9.
- Preview3-A selection/reference commit: 8ca55aff14c96e77c0ec80acfde135437742ad94.
- Prior pure production infrastructure commit: ff603b88f1223e1c71a8861256924f10496440d3.
- Upstream CPPminer base: v1.1, commit 69fdb9f643ef6030ba13b020d48f97d2094db579 (MIT).

No compiler, SDK, AMP packager or release workflow was run for this public source snapshot.
