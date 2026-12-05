# Pearl V69

Current official algorithm: [1.3 P13 Preview3-A](1.3/). Native official 1.3 private CI run 47417501908 passed; official binary distribution and V69 1.3 device validation are tracked separately.

## Historical P569 (1.1-preview1)

Target: Snapdragon 8 Gen 1 / SM8450, Hexagon v69. The production compute algorithm is the exact [shared P569 source](../pearl-v75/src/p569.c), with [interfaces](../pearl-v75/src/p569.h). The tested native runtime uses the v69 compiler target, 128-byte HVX, retained HMX byte-export (dual accumulator + swap), legacy HMX power API, 4 HVX contexts, 8 MiB VTCM and batch 32. It does not require newer native conversion instructions.

```sh
bash algorithms/build-p569.sh v69
```

This compiles the public kernel only; the caller must provide HMX locking, compatible VTCM buffers, legacy power management, independent CPU oracle and full proof/runtime. The full private wrapper and SDK are not redistributed. The 1.1-preview1 device run passed fixed, owner, full/delta and thread gates, and selected P569 only. See [benchmarks](../../docs/BENCHMARKS.md). No stable AMP or long-duration acceptance claim is made here.
