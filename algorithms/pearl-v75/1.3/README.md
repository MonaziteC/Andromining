# Pearl V75 1.3 — P13 Preview3-A

**Algorithm version:** official 1.3 (maintainer-selected Preview3-A). **Publication type:** source-only algorithm snapshot. No AMP/APK is included, and this publication did not run a build.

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

## C/H source package

The versioned source snapshot is in `src/`:

- `src/p569.c` / `src/p569.h` — shared P558 HMX producer, P567 Stage and P568 Fold compute kernels.
- `src/p635.c` / `src/p635.h` — P635 early half-Fold worker fragment and native-runtime integration contract.
- `src/p646.h` — fixed P646 logical mapping and ordered-retirement helpers (header-only).
- `src/p13.h` — P13 Preview3-A fixed request guard, Stage-prefetch policy, index prefetch and P669 M4 every-eight-poll helper cadence (header-only).

`p635.c` is included by the native DSP worker translation unit after the runtime declarations listed in `p635.h`; it is not a standalone C file. `p13.h` must be included after the native runtime has declared `p14_state`, `HVX_Vector`, record offsets and the Hexagon `l2fetch` intrinsic. Its functions are `static inline` because that is how the production path is integrated; there is intentionally no fabricated `p13.c` translation unit. The versioned files are source snapshots; the shared files under `../src/` remain the common reference copies. Run `python3 algorithms/pearl-v75/tests/verify_source_snapshots.py` from the repository root to verify the versioned copies.

This is a source-only algorithm snapshot, not a standalone native runtime, miner or AMP build tree.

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

## Production boundary hotfix

The official native runtime checks the current ping-pong batch count rather than the buffer assigned to the next batch, which can legitimately be zero at the window boundary. The DSP C/H snapshot is unchanged. The corrected production source is identified by a5389bcc241442f9c486cac4ad2d3a7dfac0b50e; official release CI source 8db169c565a7b120649d00eb61c1831fb697597d. The complete Host integration is not included in this kernel snapshot. Official private CI run 47417507618 passed, including packaging and Release. See [Releases](https://github.com/MonaziteC/Andromining/releases) for binary availability.

## Provenance

- P13 source snapshot commit: 37d52403be8b9fd2f057b6e6a49433a5c29e42b9.
- Preview3-A selection/reference commit: 8ca55aff14c96e77c0ec80acfde135437742ad94.
- Prior pure production infrastructure commit: ff603b88f1223e1c71a8861256924f10496440d3.
- Upstream CPPminer base: v1.1, commit 69fdb9f643ef6030ba13b020d48f97d2094db579 (MIT).

No compiler, SDK, AMP packager or release workflow was run for this public source snapshot.
