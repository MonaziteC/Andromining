# Stable release policy / 正式版发布规范

Andromining publishes the Android application and accepted stable compute kernels in an independent public repository. Private research history, failed or unaccepted algorithms, candidate AMP builds, raw logs and credentials are never included.

A new stable algorithm release normally requires an exact reference test, real-device correctness gates, controlled equal-work performance evidence, standalone packaging, a source allowlist review and a third-party license/provenance review. A maintainer may explicitly authorize a source-only algorithm snapshot without a new build; such a snapshot must be labelled source-only, state that no AMP was compiled or packaged, identify the exact source provenance, publish measured device evidence and disclose unsupported paths and duration/thermal limits. A source-only snapshot is not a standalone miner or a binary release. Major binary releases still require standalone packaging and verified artifact checksums.

Current scope: complete Android application source; shared P569 compute kernels; V75 1.2 P646 Pure and 1.3 P13 Preview3-A production scheduling source extracts. The full native runtime and reproducible AMP build remain pending public sanitization and module-level license review. Qualcomm SDK components are not distributed. No AMP binary is included in the 1.2/1.3 source-only publication. Do not equate an extracted kernel or scheduling fragment with an independently buildable mining engine.

V69 1.3 P13 C/H snapshot and native target adaptation wrapper are also public. The official 1.3 algorithm designation does not waive native binary redistribution review or imply sustained device validation. Public releases are tracked independently of source-only commits.

V79 1.6 fixed ID10 is authorized for source-only publication: shared production arithmetic and exact final V79 scheduling extracts/generators. No candidate selector, raw logs or SDK. Selected preview measurements do not establish pure binary device validation.
