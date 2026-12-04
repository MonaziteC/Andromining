/* Andromining V75 1.2 — P646 Pure scheduling extract.
 *
 * This is an algorithm-source extract, not a standalone DSP translation unit.
 * It records the production mapping used by P646. The surrounding worker
 * state, HMX/HVX runtime, and P569 arithmetic remain in the native runtime.
 *
 * Upstream provenance: CPPminer v1.1, commit
 * 69fdb9f643ef6030ba13b020d48f97d2094db579 (MIT; see project notices).
 */
#pragma once
#include <stdint.h>

static inline unsigned andromining_p646_active(
    unsigned count,
    unsigned p634_policy,
    unsigned request,
    unsigned split,
    unsigned path,
    unsigned fold)
{
    return count == 32u &&
           p634_policy == 2u &&
           request == 3u &&
           split == 2u &&
           path == 5u &&
           fold == 3u;
}

/* P645 mask14 permutation, applied independently within each 512-band tile as a 16x32 index transpose.
 * The HMX producer, raw ring and physical owner/column route stay physical;
 * Stage, record lookup, hash result and ordered retirement use this index. */
static inline unsigned andromining_p646_logical(
    unsigned physical,
    unsigned p646_is_active)
{
    if (!p646_is_active)
        return physical;

    return (physical & ~511u) |
           ((physical & 15u) << 5) |
           ((physical & 511u) >> 4);
}

/* Full32 Stage owner rotation. The non-P646 path keeps P637's original
 * per-attempt rotation. bands_per_attempt is the runtime's P20_BANDS. */
static inline unsigned andromining_p646_stage_rotation(
    unsigned physical,
    unsigned p646_is_active,
    unsigned bands_per_attempt)
{
    if (p646_is_active)
        return physical % 3u;

    return bands_per_attempt
        ? (physical % bands_per_attempt) % 3u
        : 0u;
}

static inline unsigned andromining_p646_retire_ready(
    unsigned logical_band,
    unsigned bands_per_attempt)
{
    return bands_per_attempt != 0u &&
           ((logical_band + 1u) % bands_per_attempt) == 0u;
}

static inline unsigned andromining_p646_retire_attempt(
    unsigned logical_band,
    unsigned bands_per_attempt)
{
    return bands_per_attempt ? logical_band / bands_per_attempt : 0u;
}
