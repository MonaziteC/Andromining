# Stable release policy / 正式版发布规范

Andromining publishes the Android application and accepted stable compute kernels in an independent public repository. Private research history, failed or unaccepted algorithms, candidate AMP builds, raw logs and credentials are never included.

A new stable algorithm release requires an exact reference test, real-device correctness gates, controlled equal-work performance evidence, standalone packaging, a source allowlist review and a third-party license/provenance review. Major improvements are published as stable milestones with technical changes, reproducible measurements and verified artifact checksums.

Current scope: complete Android application source and the extracted P569 compute kernels. The full native runtime and reproducible AMP build remain pending public sanitization and module-level license review. Qualcomm SDK components are not distributed. Public AMP binaries are held pending the native redistribution review. Do not equate an extracted kernel with an independently buildable mining engine.
