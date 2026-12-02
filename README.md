# Andromining

[简体中文](README.zh-CN.md) · [App build / 应用构建](https://github.com/MonaziteC/Andromining/actions/workflows/build-app.yml)

**Android modular mining runtime · Android 模块化挖矿与异构计算项目**

Andromining separates the Android application from native algorithm payloads. The universal APK contains the UI, monitor, log and payload loader; it contains no mining engine. A compatible, explicitly imported AMP supplies the mining implementation. The first public algorithm line is Pearl (PRL) for Snapdragon 8 Gen 3 / Hexagon v75.

> **Release status / 发布状态：** Android 主程序源码及正式 P569 计算核心已公开。完整可独立重建 AMP 的原生运行时仍在清理与第三方授权审查中；当前仓库不是完整的 AMP 源码构建树。

## Two components / 两部分

| Component | Version | Description |
|---|---|---|
| [Android app](app/) | 1.0.4 | Universal UI, compatible payload import/selection/removal, mining session control, dashboard, sensor data, full log export |
| [Stable algorithm core](algorithms/pearl-v75/) | 1.1 / P569 | SM8650 Hexagon v75 HMX/HVX Pearl fixed production core; no experimental candidate dispatch |

### 使用方法 / Quick start

1. On a compatible ARM64 Android device (Android 9/API 28 or later), install the Andromining APK from a verified public build. The APK alone cannot mine.
2. For Snapdragon 8 Gen 3 (SM8650), import **Pearl-V75-1.1.amp** (when its public distribution is approved) using Settings → 从存储导入 .amp (Import AMP). Select it in 选择 / 管理载荷.
3. Enter your own PRL wallet and a compatible pool endpoint (e.g. `stratum+tcp://prl-hk.kryptex.network:7048`, as used in a recorded test; verify current availability). Save configuration.
4. Start mining from the dashboard, observe the startup correctness checks, local rate, accepted/rejected shares and temperature. Stop manually when finished. Use 导出完整 .log to report reproducible results.
5. Extreme mode supports user-initiated background/screen-off execution with a stop notification. It is optional. Use only on hardware you own or are authorized to use; sustained compute heats devices and consumes battery. Stop if the device overheats or becomes unstable. Do not disable thermal protections.

Only import native code from a trusted publisher. SHA-256 and ELF checks verify file integrity/architecture, **not publisher identity**. The public UI does not bundle an engine, automatically fall back to an older backend, or begin mining without user action. Android firmware/vendor FastRPC access can differ. V69/v79 support in the loader is not a claim of an available stable payload for those chips.

### 实测 / Measurements

On a Samsung Galaxy S24, SM8650, four HVX contexts, 8 MiB VTCM, batch 32, earlier runs of the accepted **P569** production path measured:

| Metric | Measured |
|---|---:|
| 41.78 s weighted local throughput | 7.566 TMAC/s |
| First 32,768-attempt window | 8.010 TMAC/s |
| DSP-only first window | 8.867 TMAC/s |
| Last ~10 s weighted rate | 7.150 TMAC/s |
| Instant sample peak | 9.082 TMAC/s |
| Observed maximum HMX sensor | 95.4 °C |

A prior valid equal-work ABBA adoption run reported +4.383% end-to-end and +2.229% DSP throughput versus the preceding production path. These are local MAC/s measurements, **not pool hashrate or profitability**. Not independently verified on the exact Release 1.1 package; see [measurement protocol and limitations](docs/BENCHMARKS.md).

### Build / 构建

App: JDK 17, Gradle 8.13, Android SDK platform 36.1; run `gradle --no-daemon assembleDebug` at the repository root. The debug APK output is `app/build/outputs/apk/debug/app-debug.apk`. Successful GitHub Actions runs provide the APK, SHA-256 and notices as a build artifact. CI debug signing is not a stable release-signing key; Android may reject an update over an APK signed by another key. The APK is independent of the payload.

Algorithm: see [kernel source, interfaces and build requirements](algorithms/pearl-v75/README.md). No Qualcomm SDK, vendor firmware or proprietary binaries are redistributed as source.

### Open-source policy / 开源策略

- App source and accepted stable algorithm milestones are published after source and provenance review.
- Internal research branches, failed variants, raw private logs, candidate payloads, and historical Git objects stay private. A major measured breakthrough is promoted only after exactness checks, stable real-work comparison, and a standalone release build; the public snapshot is then updated.
- Third-party licenses and provenance must be retained; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Project license: MIT for original contributions only. This is not a grant of rights over upstream or vendor material.
- The public repository has independent Git history. No private development branch is mirrored.

[AMP ABI](docs/AMP-ABI.md) · [Release notes](docs/RELEASES.md) · [Publication review](docs/PUBLICATION.md)
