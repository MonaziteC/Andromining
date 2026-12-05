# Andromining

[English](README.md) · [应用构建](https://github.com/MonaziteC/Andromining/actions/workflows/build-app.yml)

Andromining 是面向 Android 的模块化挖矿与异构计算项目。主程序与算法载荷解耦，APK 负责交互、载荷管理、会话控制、监控及日志，AMP 负责具体币种、计算后端及原生计算逻辑。

**发布范围：** 当前公开完整 Android 应用源码（1.0.4），以及 Pearl V75 1.1（P569）、1.2（P646 Pure）、1.3（P13 Preview3-A）、V69 1.3 及 V79 1.6（P16 ID10）算法源码快照。本次只公开算法源码片段与调度实现，不包含 AMP，也未执行编译。完整原生运行时和可复现 AMP 构建树仍待单独清理及第三方授权审查；实验版本、失败方案和私有研发记录不公开。

## Pearl 正式算法

维护者已将 Preview3-A 转正为 V69/V75 1.3。源码：[V69 1.3](algorithms/pearl-v69/1.3/) · [V75 1.3](algorithms/pearl-v75/1.3/)。二进制发布状态见 [Releases](https://github.com/MonaziteC/Andromining/releases)，本次源码提交本身不包含 AMP。

V79 1.6：[固定 ID10 源码](algorithms/pearl-v79/1.6/)。V69/V75 1.3 私有正式 CI 已通过，公开二进制分发另行审核。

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
2. 按设备架构导入可信 Pearl AMP（V69/SM8450、V75/SM8650、V79/SM8750）。源码快照不是 AMP 文件。
3. 填写自己的 PRL 钱包地址和支持的矿池地址，保存配置。
4. 在仪表盘启动挖矿；检查正确性验证、实时算力、温度、接受和拒绝数量。
5. 如需提交问题，使用“导出完整 .log”；公开日志前删除钱包、设备标识及任务数据。

不要导入不可信的原生代码。SHA-256 校验是完整性校验，不代表发布者身份验证。仅在自己所有或获授权的设备上运行；高负载可能造成高温和电池损耗。出现异常温升或不稳定应停止，不得绕过系统温控。其他 SoC 的载荷支持不等于已有稳定版本。

## 正式算法与实测

统一使用本地 TMAC/s（一次乘加计一次 MAC），非矿池接受算力。详见 [BENCHMARKS](docs/BENCHMARKS.md)。

| 平台 / 实测版本 | 实挖采样峰值 (T) | 完整实挖窗口墙钟平均 (T) | 加权记录 |
|---|---:|---:|---|
| V69 1.1-preview1（历史） | 5.032 | 3.707 | 约43秒 3.688 |
| V69 1.3 | — | — | 暂无可核验真机记录 |
| V75 1.1（既有 P569 路径） | 9.082 | 8.010 | 41.780秒 7.566 |
| V75 1.2 P646 Pure | 9.368 | 8.762 | 244.225秒 7.091 |
| V75 1.3 P13 | 10.385 | — | 9.112秒 9.337 |
| V79 1.6（preview1 选中路径） | 12.366 | 10.995 | 12.800秒 10.995 |

V79 ID10 合成 DELTA DSP 14.428 T、RPC 墙钟 11.383 T；实挖完整窗口 DSP 12.379 T。六 Owner 和 CPU 生命周期门禁通过。HMX 最高104.9°C，未记录 accepted share 或长期稳定性。纯净1.6重新编译后的二进制尚需真机验证。V75 1.2 的9.368 T是采样峰值而非完整窗口平均。不同温度和设备不构成严格代际性能对照。

## Pearl 跨代平台

| 平台 | 源码 | 发布状态 |
|---|---|---|
| 骁龙 8 Gen 1 / SM8450 / v69 | [V69](algorithms/pearl-v69/) | [1.3 P13](algorithms/pearl-v69/1.3/)；私有正式 CI 已通过，1.3 真机验证待完成 |
| 骁龙 8 Gen 3 / SM8650 / v75 | [V75](algorithms/pearl-v75/) | 1.1、1.2、1.3 算法源码快照；无 AMP 二进制 |
| 骁龙 8 Gen 4（8 Elite）/ SM8750 / v79 | [V79](algorithms/pearl-v79/) | [1.6 P16 ID10](algorithms/pearl-v79/1.6/)；选中 preview 路径已通过真机门禁，纯净二进制待验证 |

V69/V79 使用公开 P569 核心；V75 1.2/1.3 在共享 P569 算术内核上增加 P635/P646/P13 调度源码片段，不包含实验候选算法。使用合法 Hexagon SDK 后执行 bash algorithms/build-p569.sh v69（也可用 v75、v79）编译独立 P569 内核对象，而非完整 AMP。V79 1.6 增加六 Owner、6+5+5、RR、Poll32、cfg1 的固定 P16 调度。

## 编译

应用使用 JDK 17、Gradle 8.13、Android SDK 36.1。在仓库根目录执行 gradle --no-daemon assembleDebug。构建输出为 app/build/outputs/apk/debug/app-debug.apk，也可查看公开 Actions 的构建产物（含 SHA-256 与许可证）。不同签名的 APK 不能直接覆盖更新。

算法方面，当前公开的是 P569 共享内核和 P646/P13 调度源码片段，不是完整 AMP 构建树。本次公开源码提交未执行 AMP 编译或打包，私有 CI 另行记录。

## 开源与研发政策

本项目自主贡献采用 MIT，保留原始依赖许可和版权。详见 THIRD_PARTY_NOTICES.md、LICENSE 及 licenses/。

经维护者明确授权，正式算法可以 source-only 形式发布而不执行新编译；必须注明无 AMP、未编译、不是完整原生运行时，并公开源码来源、实测数据及限制。完整 AMP 二进制发布仍须独立构建和授权审查。实验算法、失败方案、实验载荷及内部研发历史不公开。

[AMP ABI](docs/AMP-ABI.md) · [版本说明](docs/RELEASES.md) · [正式版发布规范](docs/PUBLICATION.md)
