# Pearl V75 algorithm source snapshots

This directory contains the shared P569 arithmetic kernels and the versioned production scheduling extracts for Snapdragon 8 Gen 3 / SM8650 / Hexagon v75.

| Version | Algorithm | Production identity | Publication scope |
|---|---|---|---|
| 1.1 | P569 | HMX pair-plane producer + P567 Stage + P568 Fold | Shared arithmetic kernels |
| 1.2 | P646 Pure | P635 early half-Fold + P646 fixed full32 logical mapping | Versioned C/H source snapshot |
| 1.3 | P13 Preview3-A | P646/P635 + fixed Stage prefetch + P669 M4 every-eight-poll cadence | Versioned C/H source snapshot |

## Versioned C/H snapshots

- `1.2/src/` contains the P569 compute core (`.c/.h`), P635 worker fragment (`.c/.h`) and P646 header-only schedule.
- `1.3/src/` contains the same shared core and P635/P646 source plus the P13 Preview3-A header-only prefetch/schedule helpers.
- P646 and P13 are header-only in the production path; no empty or invented `.c` files are added. P635 is a native worker integration fragment stored as `.c`, not an independently compilable translation unit.
- Verify the versioned copies against the shared sources with `python3 algorithms/pearl-v75/tests/verify_source_snapshots.py`.

## Shared source

- src/p569.c — P558 HMX pair-plane export, P567 Stage and P568 Fold arithmetic.
- src/p569.h — low-level declarations.
- src/p635_pipeline.inc — P635 early half-Fold, raw-slot release and exact late merge fragment.
- src/p646_schedule.h — P646 activation guard, full32 logical permutation and ordered retirement helpers.
- src/p13_stage_prefetch.h — P13 fixed prefetch policy and every-eight-poll helper cadence.
- audit_fold.py — host-side source accounting regression for the P569 Fold.

The 1.2 and 1.3 files are algorithm-source extracts from the selected production paths. They depend on native runtime state, HMX resource management, VTCM layout, worker/RPC/proof helpers and Hexagon SDK intrinsics. They are not complete native runtimes, standalone miners or AMP build trees. This source publication did not compile or package an AMP.

The shared P569 kernels can still be built as an independent object with a licensed Qualcomm Hexagon SDK:

    python3 algorithms/pearl-v75/audit_fold.py
    hexagon-clang -mv75 -mhmx -mhvx=v75 -mhvx-length=128B -O3 -fPIC -c algorithms/pearl-v75/src/p569.c -o p569.o

That command builds only the shared P569 compute-kernel object. It does not build P646/P13 scheduling, a native runtime or an AMP. See the version-specific notes in 1.2/README.md and 1.3/README.md, and the device measurements in docs/BENCHMARKS.md.
