# Andromining

[English](README.md) · [应用构建](https://github.com/MonaziteC/Andromining/actions/workflows/build-app.yml)

Andromining 是面向 Android 的模块化挖矿与异构计算项目。主程序与算法载荷解耦，APK 负责交互、载荷管理、会话控制、监控及日志，AMP 负责具体币种、计算后端及原生计算逻辑。

**发布范围：** 当前公开完整 Android 应用源码（1.0.4）和已采纳的 Pearl V75 Release 1.1（P569）核心计算内核。完整原生运行时、可复现 AMP 构建树和正式 AMP 的公开分发仍待源码清理及第三方授权审查。实验版本及私有研发记录不公开。

## 基本功能

| 功能 | 说明 |
|---|---|
| 载荷管理 | 从设备存储导入 .amp、选择、删除；验证 SHA-256、ELF、SoC 与 ABI |
| 挖矿会话 | 用户主动填写矿池和钱包地址，开始或停止会话 |
| 实时监控 | 本地算力、60 秒均值、矿池接受/拒绝统计、硬件与温度 |
| 日志 | 查看、复制与导出完整日志 |
| 极限模式 | 用户主动启用熄屏或后台运行，提供停止通知 |

## 使用方法

1. 使用 Android 9（API 28）及以上的兼容 ARM64 手机，安装可信来源的 Andromining APK。应用本身不包含挖矿引擎。
2. 骁龙 8 Gen 3（SM8650）用户在正式 AMP 获准公开分发后，下载 Pearl-V75-1.1.amp，在设置中选择“从存储导入 .amp”，随后选择载荷。
3. 填写自己的 PRL 钱包地址和支持的矿池地址，保存配置。
4. 在仪表盘启动挖矿；检查正确性验证、实时算力、温度、接受和拒绝数量。
5. 如需提交问题，使用“导出完整 .log”；公开日志前删除钱包、设备标识及任务数据。

不要导入不可信的原生代码。SHA-256 校验是完整性校验，不代表发布者身份验证。仅在自己所有或获授权的设备上运行；高负载可能造成高温和电池损耗。出现异常温升或不稳定应停止，不得绕过系统温控。其他 SoC 的载荷支持不等于已有稳定版本。

## 正式算法与实测

| 组件 | Release 1.1 |
|---|---|
| 平台 | Snapdragon 8 Gen 3 / Hexagon v75 |
| 生产路径 | P569：HMX Producer + P567 Stage + P568 Fold |
| HVX 上下文 / VTCM | 4 / 8 MiB |
| Batch | 32 |
| 策略 | 固定算法，不运行候选自动择优 |

Samsung Galaxy S24 上此前已采纳 P569 的实际运行记录：

| 指标 | 数值 |
|---|---:|
| 41.78 秒加权端到端算力 | 7.566 TMAC/s |
| 首个完整窗口 | 8.010 TMAC/s |
| 同窗口 DSP 算力 | 8.867 TMAC/s |
| 最后约 10 秒 | 7.150 TMAC/s |
| 瞬时峰值 | 9.082 TMAC/s |

这些是本地计算吞吐，非矿池端算力或收益，不代表所有设备，也不属于新打包的 1.1 独立实测。此前等工作量 ABBA 验证相对上一生产路径取得端到端 +4.383%、DSP +2.229%。更完整的测量口径见 [BENCHMARKS](docs/BENCHMARKS.md)。

## P569 跨代平台

| 平台 | 源码 | 发布状态 |
|---|---|---|
| 骁龙 8 Gen 1 / SM8450 / v69 | [V69](algorithms/pearl-v69/) | 1.1-preview1 已通过实机启动自检；短时实测，未记录接受 Share |
| 骁龙 8 Gen 3 / SM8650 / v75 | [V75](algorithms/pearl-v75/) | 1.1 正式版，保持不变 |
| 骁龙 8 Gen 4（8 Elite）/ SM8750 / v79 | [V79](algorithms/pearl-v79/) | P569 公共源码编译目标；尚未完成编译及实机验证，不是正式 AMP |

三平台共用原有公开 P569 核心，包含 HMX pair-plane、P567 Stage、P568 Fold，不引入私有实验算法。使用合法 Hexagon SDK 后执行 `bash algorithms/build-p569.sh v69`（也可用 `v75`、`v79`）编译独立内核对象，而非完整 AMP。V79 既有六线程 P559 运行时不代表 P569 已完成适配。

## 编译

应用使用 JDK 17、Gradle 8.13、Android SDK 36.1。在仓库根目录执行：

```sh
gradle --no-daemon assembleDebug
```

构建输出为 app/build/outputs/apk/debug/app-debug.apk，也可查看公开 Actions 的构建产物（含 SHA-256 与许可证）。不同签名的 APK 不能直接覆盖更新。正式算法核心的 SDK 编译及接口说明见 [算法目录](algorithms/pearl-v75/README.md)；当前仅提供内核，不是完整 AMP 构建树。

## 开源与研发政策

本项目自主贡献采用 MIT，保留原始依赖许可和版权。详见 [第三方项目与授权](THIRD_PARTY_NOTICES.md)、[LICENSE](LICENSE) 及 [licenses](licenses/)。未获授权的第三方代码不得重新分发。

正式算法重大进步经独立正确性验证、受控性能对照、独立构建和授权审查后，更新公开正式版，并附实测数据和技术说明。实验算法、失败方案、实验载荷及内部研发历史不公开。

[AMP ABI](docs/AMP-ABI.md) · [版本说明](docs/RELEASES.md) · [正式版发布规范](docs/PUBLICATION.md)
