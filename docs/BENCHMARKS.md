# P569 measured performance / 实测数据

## Hardware and workload

Samsung Galaxy S24, Snapdragon 8 Gen 3 (SM8650), Hexagon v75, 4 HVX contexts, 8192 KiB VTCM; max-clock vote accepted, sampled Q6 1938.7 MHz. Real PRL pool authorized, batch=32, Path5 hybrid mode 3. m=2048, n=1024, k=2048, r=128. Local throughput = attempts × m × n × k / elapsed time; count one multiply-accumulate as one MAC. Do not equate local MAC/s with accepted pool TH/s.

## 2026-12-02 device run (accepted P569 path)

The recorded build selected the fixed P569 path after its startup correctness gate and ran this same path throughout the mining samples. This is prior device evidence for the algorithm, not a test of the exact newly packaged Release 1.1. No controlled ambient-temperature measurement; initial HMX 36.6°C, maximum 95.4°C. 82 completed-RPC rate samples, 73,600 attempts, 41.779615 s (excluding startup), weighted 7.566120 TMAC/s, last 20 samples (~10 s) 7.149950 TMAC/s, peak 9.082335 TMAC/s. First complete 32,768-attempt window 17.570733 s; logged 8.009767 TMAC/s wall, 8.867377 TMAC/s DSP, 7.77 cumulative including preparation. Later pool job change cancels stale work; second partial window 23,616 attempts, 13.830785 s, 7.333636 wall / 8.062966 DSP. Different accounting scopes explain the distinct rate values. Battery telemetry is a rough device-total estimate, not isolated DSP power.

## Adoption comparison (previous production algorithm)

Repository's recorded P569 adoption run used 704 attempts per measured ABBA leg. A1/B1/B2/A2 wall microseconds: 355721/343230/345910/363626; DSP microseconds: 310190/305625/308827/317959. Recompute throughput improvement as mean baseline duration / mean candidate duration - 1: +4.383% wall, +2.229% DSP (rounded). Both arms passed device oracles; baseline drift below 3%; P569 selected. A longer temperature-matched steady-state improvement has not yet been established.

## Reproduction

Report exact APK/AMP version and SHA-256, SoC/firmware, initial temperature, battery/charging state and cooling, sample count, elapsed window, attempts, rate weighted by elapsed time, late-window rate, peak, temperature and accepted/rejected shares. Repeat baseline and candidate at comparable temperature; use equal completed work and independent CPU correctness validation before comparing. Do not publish wallet, credentials, pool job headers, device identifiers or raw private logs. Do not report the peak as sustained performance.
