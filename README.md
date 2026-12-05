# Andromining

[简体中文](README.zh-CN.md) · [App build / 应用构建](https://github.com/MonaziteC/Andromining/actions/workflows/build-app.yml)

**Android modular mining runtime · Android 模块化挖矿与异构计算项目**

Andromining separates the Android application from native algorithm payloads. The universal APK contains the UI, monitor, log and payload loader; it contains no mining engine. A compatible, explicitly imported AMP supplies the mining implementation. The public Pearl (PRL) sources include V75 P569 (1.1), P646 Pure (1.2) and P13 Preview3-A (1.3), alongside V69 1.3 and V79 1.6 (fixed P16 ID10).

> **Release status / 发布状态：** Android app source, V75 algorithm source snapshots 1.1, 1.2 and 1.3, V69 1.3 and V79 1.6 are public. The complete native runtime and reproducible AMP build tree remain outside this source publication; this update contains no AMP binary and makes no standalone-build claim.

## Pearl production algorithms

The maintainer promoted Preview3-A to 1.3 for V69 and V75. See [V69 source](algorithms/pearl-v69/1.3/) and [V75 source](algorithms/pearl-v75/1.3/). Binary release availability is tracked on [Releases](https://github.com/MonaziteC/Andromining/releases); the source commit does not itself contain AMP binaries.

V79 1.6: [fixed ID10 source](algorithms/pearl-v79/1.6/), six HVX, 16×16, Stage 6+5+5, RR, Poll32, cfg1, D2. V69/V75 1.3 private official CI succeeded; public binary distribution is separate.

## Two components / 两部分

| Component | Version | Description |
|---|---|---|
| [Android app](app/) | 1.0.4 | Universal UI, compatible payload import/selection/removal, mining session control, dashboard, sensor data, full log export |
| Stable algorithm sources | [V69 1.3](algorithms/pearl-v69/1.3/) · [V75 1.1–1.3](algorithms/pearl-v75/) · [V79 1.6](algorithms/pearl-v79/1.6/) | Production source snapshots; no AMP included |

### 使用方法 / Quick start

1. On a compatible ARM64 Android device (Android 9/API 28 or later), install the Andromining APK from a verified public build. The APK alone cannot mine.
2. Import an approved trusted Pearl AMP matching V69/SM8450, V75/SM8650 or V79/SM8750. Source snapshots are not AMP files.
3. Enter your own PRL wallet and a compatible pool endpoint (e.g. prl-hk.kryptex.network:7048, as used in a recorded test; verify current availability). Save configuration.
4. Start mining from the dashboard, observe the startup correctness checks, local rate, accepted/rejected shares and temperature. Stop manually when finished. Use 导出完整 .log to report reproducible results.
5. Extreme mode supports user-initiated background/screen-off execution with a stop notification. It is optional. Use only on hardware you own or are authorized to use; sustained compute heats devices and consumes battery. Stop if the device overheats or becomes unstable. Do not disable thermal protections.

Only import native code from a trusted publisher. SHA-256 and ELF checks verify file integrity, not publisher identity. The public UI does not bundle an engine, automatically fall back to an older backend, or begin mining without user action. Android firmware/vendor FastRPC access can differ. Loader support is not a claim of stable AMP availability.

### Measurements

Local TMAC/s, one MAC per multiply-accumulate; not pool hashrate. See [BENCHMARKS](docs/BENCHMARKS.md).

| Platform / recorded build | Live sample peak (T) | Complete live window wall (T) | Weighted record |
|---|---:|---:|---|
| V69 1.1-preview1 (historical) | 5.032 | 3.707 | ~3.688 / ~43 s |
| V69 1.3 | — | — | No verified device record |
| V75 1.1 (prior P569 path) | 9.082 | 8.010 | 7.566 / 41.780 s |
| V75 1.2 P646 Pure | 9.368 | 8.762 | 7.091 / 244.225 s |
| V75 1.3 P13 | 10.385 | — | 9.337 / 9.112 s |
| V79 1.6 (selected preview1 path) | 12.366 | 10.995 | 10.995 / 12.800 s |

V79 synthetic DELTA DSP 14.428 T, synthetic RPC wall 11.383 T; complete live-window DSP 12.379 T. HMX max 104.9°C. Selected preview path passed six-owner and CPU lifecycle checks; pure rebuilt binary and sustained stability not yet device-verified. V75 1.2 9.368 T is a sample peak, not the window mean. Different devices and temperatures do not support controlled generational speedup claims.

## Cross-generation Pearl / 跨代 Pearl

| Platform | Source target | Status |
|---|---|---|
| Snapdragon 8 Gen 1 (SM8450), Hexagon v69 | [V69](algorithms/pearl-v69/) | [1.3 P13](algorithms/pearl-v69/1.3/); private official CI passed; 1.3 device verification pending |
| Snapdragon 8 Gen 3 (SM8650), Hexagon v75 | [V75](algorithms/pearl-v75/) | 1.1/1.2/1.3 source snapshots; no AMP included |
| Snapdragon 8 Gen 4 / 8 Elite (SM8750), Hexagon v79 | [V79](algorithms/pearl-v79/) | [1.6 P16 ID10](algorithms/pearl-v79/1.6/); selected preview device gates passed; pure binary verification pending |

The v69 and v79 profiles use the shared P569 compute source (HMX pair-plane export, P567 Stage, P568 Fold). V75 1.2 and 1.3 add the versioned P635/P646/P13 scheduling extracts documented in the V75 directory. No experimental candidate branches are published. Build the standalone P569 kernel object with bash algorithms/build-p569.sh v69 (or v75, v79) using a compatible licensed Hexagon SDK. This does not build an AMP. V79 1.6 adds the six-owner fixed P16 scheduling extracts.

### Build

App: JDK 17, Gradle 8.13, Android SDK platform 36.1; run gradle --no-daemon assembleDebug at the repository root. The debug APK output is app/build/outputs/apk/debug/app-debug.apk. Successful GitHub Actions runs provide the APK, SHA-256 and notices as a build artifact. CI debug signing is not a stable release-signing key; Android may reject an update over an APK signed by another key. The APK is independent of the payload.

Algorithm: see the V75 algorithm directory for source notes and build requirements. The shared P569 source can be compiled as an independent object; the P646/P13 scheduling extracts are not a standalone AMP build tree. No Qualcomm SDK, vendor firmware or proprietary binaries are redistributed as source.

### Open-source policy / 开源策略

- App source and accepted stable algorithm milestones are published after source and provenance review.
- Internal research branches, failed variants, raw private logs, candidate payloads, and historical Git objects stay private. A major measured breakthrough is promoted only after exactness checks, stable real-work comparison, and a source allowlist/provenance review.
- Explicit maintainer-authorized source-only snapshots may be published without a new build. They must state that no AMP was compiled or packaged, avoid standalone-build claims, and include exact source provenance plus device measurements and limitations. A binary AMP release still requires separate build and redistribution review.
- Third-party licenses and provenance must be retained; see THIRD_PARTY_NOTICES.md. Project license: MIT for original contributions only. This is not a grant of rights over upstream or vendor material.
- The public repository has independent Git history. No private development branch is mirrored.

[AMP ABI](docs/AMP-ABI.md) · [Release notes](docs/RELEASES.md) · [Publication review](docs/PUBLICATION.md)
