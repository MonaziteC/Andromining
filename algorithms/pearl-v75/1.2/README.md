# Pearl V75 1.2 — P646 Pure

**Publication type:** source-only algorithm snapshot. No AMP/APK is included, and this publication did not run a build.

## Algorithm

P646 Pure is the fixed production form of the P646 V75 path. It retains the shared P569 arithmetic core and adds a fixed full-batch schedule:

- HMX producer: P558 pair-plane export and the existing accumulator/plane layout.
- HVX Stage: P567 10+6 Stage path.
- Fold: P568 arithmetic with P635 early independent half-Fold, immediate raw-slot release, and exact late P631 merge.
- Full32 scheduling: P645 mask14 logical permutation for two 16-attempt tiles. HMX production, raw ring and physical owner/column routing remain physical; Stage, record lookup, hash result and ordered retirement use the logical index.
- Tail requests: P646 mapping is not activated; the original P637 ordering is retained.
- Pure runtime: fixed policy 2, no candidate selector, no diagnostic replay, and no live ABBA. The selected path retains a zero-target fail-closed health check, ordinary share/proof verification, transport, cancellation, tail handling and RATE512 telemetry.

The P646 Pure source record states that the tested P646 DSP binary and worker pool were reused byte-for-byte from CI release 47165344337; only the Host side was rebuilt to remove forced-hit fixtures, the delta startup suite, diagnostic replay and live profiling. The source record also says the normal mining verification and fail-closed health check remain.

## C/H source package

The versioned source snapshot is in `src/`:

- `src/p569.c` / `src/p569.h` — shared P558 HMX producer, P567 Stage and P568 Fold compute kernels.
- `src/p635.c` / `src/p635.h` — P635 early half-Fold worker fragment and its native-runtime integration contract.
- `src/p646.h` — P646 Pure activation guard, fixed Full32 logical permutation, Stage owner rotation and ordered-retirement helpers. This module is header-only in the production implementation.

`p635.c` is included by the native DSP worker translation unit after the runtime declarations listed in `p635.h`; it is not a standalone C file and cannot be compiled independently. The P646 helpers are `static inline` by design. The versioned files are source snapshots; the shared files under `../src/` remain the common reference copies. Run `python3 algorithms/pearl-v75/tests/verify_source_snapshots.py` from the repository root to verify the versioned copies against those shared sources.

This publication does not include the native runtime, Qualcomm SDK headers, VTCM allocator, worker pool, transport or proof implementation. It is not a standalone miner or AMP build tree.

## Device measurements

Snapdragon 8 Gen 3 / SM8650, Hexagon v75, four HVX contexts, 8 MiB VTCM, batch 32, real mining mode:

| Run | Samples | Elapsed | Peak | Weighted local rate | Late-window rate |
|---|---:|---:|---:|---:|---:|
| First complete 32,768-attempt window | 31 | 16.063 s | 9.368 T | 8.762 T | not reported |
| Extended P646 Pure run | 480 | 244.225 s | 8.500 T | 7.091 T | 6.982 T (last 20 samples) |

9.368 T is a sample peak; the complete-window mean is 8.762 T. The extended session accumulated 403,200 attempts. Its sensor log reached 96.2 °C on the NSP/HMX sensor and 95.4 °C on the HVX sensor. The first-window peak must not be represented as sustained throughput. The longer run is the more relevant thermal-duration record, but it is still a single device session rather than a controlled thermal study. Local TMAC/s is not pool TH/s and does not establish profitability or accepted-share rate.

## Provenance

- P646 DSP/source implementation commit: 9f6e1449244d3a095c75cd9c1034785f6b229e47.
- P646 Pure Host/source snapshot: 2fa56b69b8af4dcba9c9b14f43cd3045c4476fc9.
- Upstream CPPminer base: v1.1, commit 69fdb9f643ef6030ba13b020d48f97d2094db579 (MIT).

No compiler, SDK, AMP packager or release workflow was run for this public source snapshot.
