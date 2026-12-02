# Release notes

## App 1.0.4
Engine-free Android runtime. Explicit AMP management, ELF and SHA-256 checks, SoC allowlist, user-initiated mining session, telemetry and complete log export. Loader recognizes v69/v75/v79 ELF tags; public algorithm availability is separate. Existing UI source was tested via the universal APK build.

## V75 algorithm 1.1
Fixed P569 production kernel combination (P567 Stage + compact P568 Fold) with HMX producer and unchanged proof semantics. No experimental candidate selection or ABBA in production. Correctness gates retained; fail closed. Private full build and AMP packaging succeeded. Device confirmation of the exact 1.1 artifact is not yet recorded; earlier P569 data in BENCHMARKS.md. No speedup beyond P569 claimed for the packaging-only release.
