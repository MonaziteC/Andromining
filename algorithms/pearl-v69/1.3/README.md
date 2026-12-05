# Pearl V69 1.3 — P13 Preview3-A
Official 1.3 algorithm identity selected by the maintainer. Native target: SM8450 / SM8475, Hexagon v69, four 128-byte HVX contexts. The C/H source snapshot in src/ is byte-identical to the shared V75 1.3 production arithmetic and scheduling snapshot. See [V75 1.3](../../pearl-v75/1.3/README.md) for the fixed P558 BS producer, P567 Stage 10+6, P568/P631 Fold, P646 owner rotation, cfg1 prefetch, P669 M4 every-eight-poll cadence, and full32-only fail-closed policy.

## V69 native adaptation
- Compile genuine v69 ELF, never reuse V75 DSP binary.
- Legacy HAP_power_set_HMX power vote, retained-byte export independently of newer cvt instructions; DUAL, SWAP and P12_EXACT must pass.
- Require four HVX contexts; preserve CPU exactness, proof and share validation. The historical DSP directory name is an ABI convention, not an architecture label.
- The host boundary fix checks the current ping-pong batch count, not the buffer that may already contain the zero-count next batch.
- The included build-dsp-v69.sh is the exact target adaptation wrapper, not a complete build tree; it requires the separate native runtime generator.

Provenance: V75 algorithm a5389bcc241442f9c486cac4ad2d3a7dfac0b50e; V69 preview CI source db38a7322da01ab466d2627779ac2e657b025e4e; official V69 release build 005c02a610b1c6eb482b151158990688db40fe87. V69 preview native DSP compilation, P13 assembly audit, Host build and AMP packaging passed. Official private CI run 47417501908 also passed, including packaging and Release. No V69 1.3 sustained performance or accepted-share claim. This public source snapshot is not an independently buildable AMP runtime. Public binary distribution is tracked separately on [Releases](https://github.com/MonaziteC/Andromining/releases).
