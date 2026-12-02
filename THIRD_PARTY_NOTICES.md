# Third-party notices / 开源项目致谢

| Project | Use / provenance | License status |
|---|---|---|
| [CPPminer](https://github.com/1640675651/CPPminer), foolzhz | Actual upstream native miner, v1.1, commit 69fdb9f643ef6030ba13b020d48f97d2094db579; Android and Hexagon integration derived from it | MIT; original copyright and license retained |
| [Pearl Research Labs / Pearl](https://github.com/pearl-research-labs/pearl) | PRL protocol, proof-related vendored code via CPPminer (pearl-blake3, zk-pow) | Mixed repository; no blanket license assumption; module-level notice review required |
| [BLAKE3](https://github.com/BLAKE3-team/BLAKE3), v1.8.5 C sources | Actual dependency in native build | CC0-1.0 OR Apache-2.0; both upstream texts retained |
| [Plonky2](https://github.com/0xPolygonZero/plonky2), Pearl-vendored version | Proof dependency via CPPminer | MIT OR Apache-2.0; original vendored notices retained |
| [Material Components for Android](https://github.com/material-components/material-components-android), 1.14.0 | Actual Android app UI dependency | Apache-2.0 |
| [Khronos OpenCL-Headers](https://github.com/KhronosGroup/OpenCL-Headers), v2024.10.24 | Native build/link-only header dependency; not a claim of a stable OpenCL AMP | Apache-2.0 |
| [llama.cpp / ggml](https://github.com/ggml-org/llama.cpp) | Hexagon HMX layout/control and DMA reference recorded in development documentation; reference commits include e0f884d4058d7acc117eb768a0a1c5290d0a8b94 and ca123ba76311290ec6ab041dd2058fed8d9f03d2 | MIT; retain upstream text; distinguish reference from linked dependency |
| [PRL-Hexagon](https://github.com/TriDefender/PRL-Hexagon), TriDefender | Earlier mobile mining project and research reference | No license file found at review; citation only, not permission to redistribute its code. The released kernel was checked for exact substantial-line matches against seven relevant reference files; none were found. This limited check is not a comprehensive provenance or legal review. Any copied portion must have permission or be replaced. |
| Qualcomm Hexagon SDK / QuRT / FastRPC | Proprietary toolchain and vendor runtime needed for DSP compilation/execution | Separate vendor terms; do not copy SDK, proprietary headers or vendor libraries into public source. Review any SDK worker-pool binary before redistribution. |

See `licenses/` for retrieved license texts. Rust and Gradle transitive dependencies, vendored Pearl modules and any copied source must be audited from exact locked build inputs before distributing a complete native payload or declaring license compliance. References are not necessarily linked code. The project MIT license applies only to original contributions with rights to license them, not these third-party components. No claim of affiliation or endorsement.
