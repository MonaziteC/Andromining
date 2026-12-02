# Pearl V75 / Release 1.1 (P569)

The accepted production algorithm consists of HMX matrix production/export with the pair-plane raw layout, four-tile HVX activation Stage, and compact hardware-loop HVX Fold. Stage uses 8-bit lookup and modulo-256 arithmetic; HMX exports three byte planes via retained accumulator state; Fold reads 1536 aligned 128-byte vectors (192 KiB) and writes 16 transcript vectors (2 KiB). It uses the original seven hardware iterations plus the initial block and final reductions, not an unrolled experimental variant.

- `src/p569.c` — actual release HMX export, raw offset, Stage and Fold kernels; public function names and minimal wrapper for HMX base pointer adapted from production source, inactive non-Hexagon fallback removed.
- `src/p569.h` — low-level function declarations.
- `audit_fold.py` — dynamic packet/read/write accounting regression for the release Fold (host Python, not a device oracle).

Build the core object on a licensed Qualcomm Hexagon SDK with v75 HMX/HVX128 compiler headers:
```sh
python3 algorithms/pearl-v75/audit_fold.py
hexagon-clang -mv75 -mhmx -mhvx=v75 -mhvx-length=128B -O3 -fPIC -c algorithms/pearl-v75/src/p569.c -o p569.o
```

These are **compute kernels**, not a loadable AMP. The caller must manage HMX resource locking, accumulator initialization, VTCM layout, data alignment, producer/consumer ownership, exact reference and pool proof verification. The full native engine and build recipe have not yet passed public-source sanitization. No claim that this snapshot rebuilds the official AMP byte-for-byte. The privately compiled Release 1.1 AMP includes fixed P569 plus its native runtime; public binary redistribution awaits complete notice and source review. Do not call these kernels on arbitrary buffers.

## Shared core
The source remains the single canonical P569 implementation for the [V69](../pearl-v69/) and [V79](../pearl-v79/) build profiles. V75 Release 1.1 is unchanged. Use `bash algorithms/build-p569.sh v75` for the equivalent object build.
