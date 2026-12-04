# Andromining

[简体中文](README.zh-CN.md) · [App build / 应用构建](https://github.com/MonaziteC/Andromining/actions/workflows/build-app.yml)

**Android modular mining runtime · Android 模块化挖矿与异构计算项目**

Andromining separates the Android application from native algorithm payloads. The universal APK contains the UI, monitor, log and payload loader; it contains no mining engine. A compatible, explicitly imported AMP supplies the mining implementation. The public Pearl (PRL) sources include V75 P569 (1.1), P646 Pure (1.2) and P13 Preview3-A (1.3), alongside V69 1.3 and the historical v69/v79 P569 source profiles.

> **Release status / 发布状态：** Android app source, V75 algorithm source snapshots 1.1, 1.2 and 1.3, and V69 1.3 are public. The complete native runtime and reproducible AMP build tree remain outside this source publication; this update contains no AMP binary and makes no standalone-build claim.

## Pearl 1.3

The maintainer promoted Preview3-A to 1.3 for V69 and V75. See [V69 source](algorithms/pearl-v69/1.3/) and [V75 source](algorithms/pearl-v75/1.3/). Binary release availability is tracked on [Releases](https://github.com/MonaziteC/Andromining/releases); the source commit does not itself contain AMP binaries.

## Two components / 两部分

| Component | Version | Description |
|---|---|---|
| [Android app](app/) | 1.0.4 | Universal UI, compatible payload import/selection/removal, mining session control, dashboard, sensor data, full log export |
| [Stable algorithm sources](algorithms/pearl-v75/) | 1.1 P569 · 1.2 P646 Pure · 1.3 P13 Preview3-A | SM8650 Hexagon v75 production algorithm snapshots; source-only, no AMP included |

### 使用方法 / Quick start

1. On a compatible ARM64 Android device (Android 9/API 28 or later), install the Andromining APK from a verified public build. The APK alone cannot mine.
2. For Snapdragon 8 Gen 3 (SM8650), import a compatible trusted Pearl V75 AMP if you already have an approved binary. The 1.2 and 1.3 source snapshots in this repository are not AMP files.
3. Enter your own PRL wallet and a compatible pool endpoint (e.g. prl-hk.kryptex.network:7048, as used in a recorded test; verify current availability). Save configuration.
4. Start mining from the dashboard, observe the startup correctness checks, local rate, accepted/rejected shares and temperature. Stop manually when finished. Use 导出完整 .log to report reproducible results.
5. Extreme mode supports user-initiated background/screen-off execution with a stop notification. It is optional. Use only on hardware you own or are authorized to use; sustained compute heats devices and consumes battery. Stop if the device overheats or becomes unstable. Do not disable thermal protections.

Only import native code from a trusted publisher. SHA-256 and ELF checks verify file integrity, not publisher identity. The public UI does not bundle an engine, automatically fall back to an older backend, or begin mining without user action. Android firmware/vendor FastRPC access can differ. Loader support is not a claim of stable AMP availability.

### Measurements

On a Samsung Galaxy S24, SM8650, four HVX contexts, 8 MiB VTCM, batch 32, earlier runs of the accepted P569 production path measured:

| Metric | Measured |
|---|---:|
| 41.78 s weighted local throughput | 7.566 TMAC/s |
| First 32,768-attempt window | 8.010 TMAC/s |
| DSP-only first window | 8.867 TMAC/s |
| Last ~10 s weighted rate | 7.150 TMAC/s |
| Instant sample peak | 9.082 TMAC/s |
| Observed maximum HMX sensor | 95.4 °C |

A prior valid equal-work ABBA adoption run reported +4.383% end-to-end and +2.229% DSP throughput versus the preceding production path. These are local MAC/s measurements, not pool hashrate or profitability. Not independently verified on the exact Release 1.1 package.

Additional V75 source-version records: P646 Pure 1.2 reached 9.368 TMAC/s in its first complete 32,768-attempt window, then averaged 7.091 TMAC/s over a 244.225 s extended session (last 20 samples 6.982 TMAC/s). P13 1.3 recorded a 10.385 TMAC/s peak and 9.337 TMAC/s weighted rate over only 9.112 s; it is not a sustained-rate result. These 1.2 and 1.3 sessions are not directly comparable. Full details and thermal limits are in docs/BENCHMARKS.md.

## Cross-generation P569 / 跨代 P569

| Platform | Source target | Status |
|---|---|---|
| Snapdragon 8 Gen 1 (SM8450), Hexagon v69 | [V69](algorithms/pearl-v69/) | [1.3 P13](algorithms/pearl-v69/1.3/); preview CI passed; 1.3 device verification pending |
| Snapdragon 8 Gen 3 (SM8650), Hexagon v75 | [V75](algorithms/pearl-v75/) | 1.1/1.2/1.3 source snapshots; no AMP included |
| Snapdragon 8 Gen 4 / 8 Elite (SM8750), Hexagon v79 | [V79](algorithms/pearl-v79/) | P569 source target; compilation and device validation pending; not a stable AMP |

The v69 and v79 profiles use the shared P569 compute source (HMX pair-plane export, P567 Stage, P568 Fold). V75 1.2 and 1.3 add the versioned P635/P646/P13 scheduling extracts documented in the V75 directory. No experimental candidate branches are published. Build the standalone P569 kernel object with bash algorithms/build-p569.sh v69 (or v75, v79) using a compatible licensed Hexagon SDK. This does not build an AMP. V79's existing six-owner P559 runtime is not a verified P569 port.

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
