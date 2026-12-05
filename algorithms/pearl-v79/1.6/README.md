# Pearl V79 1.6 — pure P16 ID10

Snapdragon 8 Elite / SM8750, Hexagon v79, six HVX contexts, 16×16 period64. Fixed ID10, wire policy 15, Stage 6+5+5, RR producer, Poll32, cfg1, D2, full32 only. No alternate recipes, runtime sweep or silent fallback.

## Source scope

- src/p569.c/.h, p635.c/.h, p646.h: shared production extracts byte-identical to V75 1.3.
- src/p16.c: exact six-owner rotation, Stage and RR selection extracts from final native generators. src/p16.h: adapted fixed request/prefetch/cadence helper extract (policy 15, Poll32).
- integration/: exact final V79 DSP and Host generator source (not preview selector); requires preceding native runtime generator.
- tests/: fixed recipe model and snapshot verifier.

These files are integration extracts; no standalone native runtime, AMP, SDK, proprietary binary, candidate code or private logs. Runtime must supply p14_state, HVX_Vector, record and VTCM helpers, producer/consumer, generation arrays, worker/RPC/proof and SDK intrinsics. Shared source licenses and upstream notices apply. Final source 6ef8c69358fc9da534bedc5f88008637669b5f57; upstream CPPminer v1.1 69fdb9f643ef6030ba13b020d48f97d2094db579 (MIT). Public source publication does not compile or package an AMP.

## V79 1.6 — P16 ID10 (2026-12-05)

SM8750, 6 HVX contexts, 8 MiB VTCM, Q6 2111 MHz at startup, batch 32, 16×16 period64, 8192 hash tiles per attempt. Preview1 automatic-selection source 759acc39e500f0d7e5fa17994eedd4655e5b58ff; pure formal source 6ef8c69358fc9da534bedc5f88008637669b5f57. ID10 won the 32-recipe sweep, then passed six forced-owner fixtures (1408,1408,1440,1472,1440,1024), FULL/DELTA, forced-hit independent CPU XOR and invalidation.

| Scope | TMAC/s |
|---|---:|
| Synthetic DELTA DSP, six samples | 14.4283 |
| Synthetic DELTA RPC wall, six samples | 11.3827 |
| Real mining local peak (~0.51 s) | 12.365761 |
| First complete live window, 32768 attempts / 12.799804 s | 10.995285 |
| Same window DSP-only (11.369020 s) | 12.379034 |
| Cumulative logged rate including startup/preparation | 6.52 |
| Final live sample | 10.340145 |

1024 completed RPCs (1 FULL, 1023 DELTA); 99.76% first auxiliary slice assist. Q6 window 2112.1 MHz. Manually stopped about 24 s after launch; 29 local rate samples. HMX max 104.9°C, HVX max 98.4°C. No accepted share recorded; long-term thermal stability not established. Do not disable thermal protection; stop on overheating. No continuous HMX frequency record establishes the cause of the late rate decline. All figures are measurements of the selected preview path, not an independently tested recompiled 1.6 binary. Local MAC/s is not pool hashrate.


See [BENCHMARKS](../../../docs/BENCHMARKS.md).
