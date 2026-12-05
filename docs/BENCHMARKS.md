# Pearl measured performance / 实测数据

## Hardware and workload

Samsung Galaxy S24, Snapdragon 8 Gen 3 (SM8650), Hexagon v75, 4 HVX contexts, 8192 KiB VTCM; max-clock vote accepted, sampled Q6 1938.7 MHz. Real PRL pool authorized, batch=32, Path5 hybrid mode 3. m=2048, n=1024, k=2048, r=128. Local throughput = attempts × m × n × k / elapsed time; count one multiply-accumulate as one MAC. Do not equate local MAC/s with accepted pool TH/s.

## 2026-12-02 device run (accepted P569 path)

The recorded build selected the fixed P569 path after its startup correctness gate and ran this same path throughout the mining samples. This is prior device evidence for the algorithm, not a test of the exact newly packaged Release 1.1. No controlled ambient-temperature measurement; initial HMX 36.6°C, maximum 95.4°C. 82 completed-RPC rate samples, 73,600 attempts, 41.779615 s (excluding startup), weighted 7.566120 TMAC/s, last 20 samples (~10 s) 7.149950 TMAC/s, peak 9.082335 TMAC/s. First complete 32,768-attempt window 17.570733 s; logged 8.009767 TMAC/s wall, 8.867377 TMAC/s DSP, 7.77 cumulative including preparation. Later pool job change cancels stale work; second partial window 23,616 attempts, 13.830785 s, 7.333636 wall / 8.062966 DSP. Different accounting scopes explain the distinct rate values. Battery telemetry is a rough device-total estimate, not isolated DSP power.

## Adoption comparison (previous production algorithm)

Repository's recorded P569 adoption run used 704 attempts per measured ABBA leg. A1/B1/B2/A2 wall microseconds: 355721/343230/345910/363626; DSP microseconds: 310190/305625/308827/317959. Recompute throughput improvement as mean baseline duration / mean candidate duration - 1: +4.383% wall, +2.229% DSP (rounded). Both arms passed device oracles; baseline drift below 3%; P569 selected. A longer temperature-matched steady-state improvement has not yet been established.

## Reproduction

Report exact APK/AMP version and SHA-256, SoC/firmware, initial temperature, battery/charging state and cooling, sample count, elapsed window, attempts, rate weighted by elapsed time, late-window rate, peak, temperature and accepted/rejected shares. Repeat baseline and candidate at comparable temperature; use equal completed work and independent CPU correctness validation before comparing. Do not publish wallet, credentials, pool job headers, device identifiers or raw private logs. Do not report the peak as sustained performance.

## V69 / 1.1-preview1 — 2026-12-03 device run

Snapdragon 8 Gen 1, four HVX contexts, 8192 KiB VTCM, initial Q6 1496 MHz, batch 32, same workload and P569 fixed dispatch. 84 completed-RPC samples over approximately 43 s. Peak 5.032 TMAC/s; weighted local rate approximately 3.688 TMAC/s; final ~12 s approximately 3.482 TMAC/s. First complete DSP window 3.808 TMAC/s, end-to-end 3.707 TMAC/s; logged cumulative 3.65 TMAC/s including preparation. Fixed, owner, thread and delta checks passed. Pool authorized; no accepted share observed in this short run. NSP sensor rose from 31.7 to 94.7°C; no separate HVX/HMX readings. Battery power is whole-device telemetry. These results do not establish sustained stability or controlled cross-platform performance.

## V79 historical kernel profile

See the actual V79 1.6 device record below.

## V75 1.2 — P646 Pure / 2026-12-03 device records

Samsung Galaxy S24, Snapdragon 8 Gen 3 (SM8650), Hexagon v75, four HVX contexts, 8 MiB VTCM, batch 32, real mining mode. Two P646 Pure sessions are recorded:

| Run | Samples | Elapsed | Peak local rate | Weighted local rate | Late-window rate |
|---|---:|---:|---:|---:|---:|
| First complete 32,768-attempt window | 31 | 16.063 s | 9.367727 TMAC/s | 8.761601 TMAC/s | not reported |
| Extended P646 Pure run | 480 | 244.225 s | 8.499744 TMAC/s | 7.090715 TMAC/s | 6.982204 TMAC/s (last 20 samples) |

The 9.367727 T value is a local sample peak, not the complete-window mean of 8.761601 T. The extended session accumulated 403,200 attempts. Its sensor log reached 96.2 °C on the NSP/HMX sensor and 95.4 °C on the HVX sensor. The first-window peak must not be represented as sustained throughput. The longer run is the more relevant thermal-duration record, but it is still a single device session rather than a controlled thermal study.

## V75 1.3 — P13 Preview3-A / 2026-12-04 device record

Samsung Galaxy S24, Snapdragon 8 Gen 3 (SM8650), Hexagon v75, four HVX contexts, 8 MiB VTCM, sampled Q6 1938 MHz, batch 32. The real mining snapshot contains 18 RATE512 samples, 19,808 attempts and 9.111647 seconds of completed-RPC intervals:

| Metric | Observed |
|---|---:|
| Peak local rate | 10.384762 TMAC/s |
| Elapsed-time-weighted local rate | 9.336920 TMAC/s |
| Last four samples, weighted | 8.751951 TMAC/s |
| Maximum HMX/NSP sensor | 95.0 °C |
| Maximum HVX sensor | 90.0 °C |

The P13 startup lifecycle gate passed in the recorded run. This is a roughly nine-second snapshot, not a 10–15 minute stability test. It does not establish a sustained 10.38 TMAC/s rate or accepted-share frequency.

## Comparing V75 1.2 and 1.3

Do not calculate a version-to-version percentage gain from the 1.2 extended run and the 1.3 short run: the sample durations and thermal histories are different. The Preview3-A equal-work comparison is reported separately in the V75 1.3 source note. All values above are local MAC/s accounting, not pool TH/s or profitability. Raw private logs, wallet identifiers, job headers and device identifiers are intentionally not included in this repository.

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

## Cross-platform reference

| Platform / recorded build | Live sample peak (T) | Complete live window wall (T) | Weighted record |
|---|---:|---:|---|
| V69 1.1-preview1 (historical) | 5.032 | 3.707 | ~3.688 / ~43 s |
| V69 1.3 | — | — | No verified device record |
| V75 1.1 (prior P569 path) | 9.082 | 8.010 | 7.566 / 41.780 s |
| V75 1.2 P646 Pure | 9.368 | 8.762 | 7.091 / 244.225 s |
| V75 1.3 P13 | 10.385 | — | 9.337 / 9.112 s |
| V79 1.6 (selected preview1 path) | 12.366 | 10.995 | 10.995 / 12.800 s |

Historical V69/V75 records retained from existing documented measurements; no new values inferred for untested artifacts. Different thermal histories prevent controlled cross-generation comparisons.
