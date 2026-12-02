# Pearl V79 / P569 source target

Target: Snapdragon 8 Elite (also called 8 Gen 4) / SM8750, Hexagon v79. The [shared P569 source](../pearl-v75/src/p569.c) and [interfaces](../pearl-v75/src/p569.h) are the same as V75 Release 1.1. No alternative algorithm or experimental candidate is included.

```sh
bash algorithms/build-p569.sh v79
```

This is an explicit standalone kernel build target, **not yet a compiled or device-validated V79 port**. The existing V79 six-owner P559 runtime is a different algorithm milestone and is not published here. Before a stable V79 P569 AMP, integrate these exact Stage/Fold/producer kernels with the six-owner runtime, verify HMX instructions/resource support, VTCM layout and owner retirement, then pass fixed/full/delta/forced-owner and independent CPU proof gates and real-device sustained measurements. No estimated throughput is reported as measurement.
