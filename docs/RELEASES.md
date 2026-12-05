# Release notes

## App 1.0.4

Engine-free Android runtime. Explicit AMP management, ELF and SHA-256 checks, SoC allowlist, user-initiated mining session, telemetry and complete log export. Loader recognizes v69/v75/v79 ELF tags; public algorithm availability is separate. Existing UI source was tested via the universal APK build.

## V75 algorithm 1.1

Fixed P569 production kernel combination (P567 Stage + compact P568 Fold) with HMX producer and unchanged proof semantics. No experimental candidate selection or ABBA in production. Correctness gates retained; fail closed. Private full build and AMP packaging succeeded. Device confirmation of the exact 1.1 artifact is not yet recorded; earlier P569 data in BENCHMARKS.md. No speedup beyond P569 claimed for the packaging-only release.

## V69 P569 1.1-preview1

Same fixed P569 compute core; v69 native target and legacy HMX power interface. Real-device startup checks and short real mining run passed. Long-duration and accepted-share verification pending. Public kernel source profile only.

## V79 P569 source target

Same already-public P569 compute source and explicit v79 compiler profile. Historical kernel-only target, superseded in production by V79 1.6.

## V75 algorithm 1.2 — P646 Pure (source-only)

Published the selected P646 Pure production source extracts: P635 early half-Fold and raw-slot release, P646 fixed full32 logical mapping, ordered retirement and the shared P569 arithmetic kernels. The Pure Host policy removes candidate dispatch, forced-hit fixtures, startup delta suite, diagnostic replay and live profiling while retaining the zero-target fail-closed health check and ordinary proof/share verification. The source record states that the P646-tested DSP binary/worker pool was reused and only Host was rebuilt. This public source snapshot contains no AMP and was not compiled as part of this publication. See the P646 Pure source note and device measurements in BENCHMARKS.md.

## V75 algorithm 1.3 — P13 Preview3-A (source-only)

Published the selected fixed P13 Preview3-A source extracts: P646/P635 scheduling, fixed Stage prefetch cfg1 {1,0,1,8}, P653 index/next-stage prefetch and P669 M4 every-eight-poll helper cadence. The production request is streaming Full32 only; unsupported shorter tails are rejected with no fallback. The real-device record shows a 10.384762 TMAC/s short-window peak and 9.336920 TMAC/s weighted throughput over 9.112 seconds; it is not a sustained-rate claim. This public source snapshot contains no AMP and was not compiled as part of this publication.

## V69 / V75 1.3 — official algorithm promotion

The maintainer selected Preview3-A for both architectures. V69 has its own native target adaptation and versioned C/H snapshot. V75 retains the existing snapshot and the production boundary fix is documented. Official private V69/V75 CI runs 47417501908 and 47417507618 passed, including packaging and private Release. Public AMP availability is separate from this source commit. No new V69 device-performance claim.

## V79 1.6 — pure P16 ID10

Fixed 6+5+5, RR, Poll32, cfg1, D2, six HVX, 16×16. No auto sweep or alternate recipes. All original six-owner and CPU lifecycle gates retained. Selected preview path: 14.4283 T synthetic DSP, 12.365761 T live peak, 10.995285 T full live window. Public source-only; pure binary requires separate device validation. See [source](../algorithms/pearl-v79/1.6/) and BENCHMARKS.
