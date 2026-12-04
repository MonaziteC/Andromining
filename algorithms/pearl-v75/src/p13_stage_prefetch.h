/* Andromining V75 1.3 — fixed P13 Preview3-A prefetch/schedule extract.
 *
 * Requires the V75 DSP runtime declarations for p14_state, HVX_Vector,
 * p20_record, P20_POS/P20_NEG/P20_FACTORS and the Hexagon l2fetch intrinsic.
 * The public file is a source extract; no vendor SDK headers are redistributed.
 */
#pragma once
#include <stdint.h>
#include "p646_schedule.h"

/* P13 fixed request admission. p646_is_active already encodes the P646
 * count=32 / policy=2 / request=3 / split=2 / path=5 / fold=3 guard. */
static inline unsigned andromining_p13_request_supported(
    unsigned count,
    unsigned protocol_marker,
    unsigned streaming,
    unsigned p646_is_active,
    unsigned profile_enabled,
    unsigned arm,
    unsigned fold,
    unsigned split,
    unsigned path,
    unsigned policy)
{
    return count == 32u &&
           protocol_marker == 5u &&
           streaming != 0u &&
           p646_is_active != 0u &&
           profile_enabled == 0u &&
           arm == 3u &&
           fold == 3u &&
           split == 2u &&
           path == 5u &&
           policy == 2u;
}

/* cfg1 = {1, 0, 1, 8}: base-panel prefetch at physical positions
 * 0 and 8 modulo 16; first-band factor prefetch. */
static inline unsigned andromining_p13_prefetch_base_due(unsigned physical)
{
    return (physical & 15u) == 0u || (physical & 15u) == 8u;
}

static inline unsigned andromining_p13_prefetch_factor_due(unsigned physical)
{
    return physical == 0u;
}

/* P653: prefetch the positive and negative index panels. */
static inline void andromining_p13_index_prefetch(const uint8_t *record)
{
    l2fetch(record + P20_POS, 128, 128, 16);
    l2fetch(record + P20_NEG, 128, 128, 16);
}

/* P13 next-stage factor prefetch. Logical mapping is used for the record
 * and factor address; physical ring/producer order remains unchanged. */
static inline void andromining_p13_prefetch_next_stage(
    p14_state *s,
    unsigned physical_band)
{
    if (physical_band + 1u < (unsigned)s->nrow) {
        const unsigned next = andromining_p646_logical(
            physical_band + 1u, s->ctx->p646_active);
        const uint8_t *record = p20_record(s, next / 32u);
        const HVX_Vector *factors =
            (const HVX_Vector *)(record + P20_FACTORS);
        l2fetch(factors + (next % 32u) * 64u, 128, 128, 64);
    }
}

/* P669 M4 cadence: retry/poll the helper every eighth failed spin. */
static inline unsigned andromining_p13_helper_poll_due(unsigned spins)
{
    return (spins & 7u) == 0u;
}
