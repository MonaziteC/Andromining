/* Andromining V75 P646/P13 — P635 early-Fold worker fragment.
 *
 * Include only after the native DSP runtime has declared p14_state,
 * HVX_Vector, P20_BANDS, P524_MSG_STRIDE and the referenced worker helpers.
 * This fragment intentionally exposes the production algorithm path only;
 * it does not vendor the full native runtime or Qualcomm SDK.
 *
 * The P569 shared arithmetic kernels remain in ../src/p569.c. The runtime
 * supplies the P568 half-Fold entry point and P631 exact merge/check helpers.
 */
#include "p646_schedule.h"

static void p631_merge(const HVX_Vector *, const HVX_Vector *, HVX_Vector *);

static __attribute__((noinline)) int p635_half(
    p14_state *s,
    int id,
    unsigned seq,
    unsigned rb,
    unsigned pair,
    unsigned half)
{
    const unsigned depth = p527_depth(s);
    HVX_Vector *msg = (HVX_Vector *)(s->base +
        p527_msg_base(s) + (unsigned)id * P524_MSG_STRIDE);
    HVX_Vector *a = msg + 16;
    HVX_Vector *b = msg + 32;
    HVX_Vector *part = half ? b : a;
    const uint8 *raw = p523_raw(s, (unsigned)id, seq);

    /* Physical production remains physical; proof record and hash commit
     * are addressed by the P646 logical attempt/band. */
    const unsigned logical =
        andromining_p646_logical(rb, s->ctx->p646_active);
    const uint32 *rec =
        (const uint32 *)p20_record(s, logical / P20_BANDS);

    uint64 t = p523_tick(s);
    p568_fold(raw, part);

    if (rec[15] == 0xffffffffu) {
        if (!p559_verify(raw, part)) {
            p43_error(s, 0x84, (uint32)id, seq);
            return 0;
        }
        p631_merge(part, part, msg);
        if (!p631_geometry_check(raw, msg, 0)) {
            p43_error(s, 0x85, (uint32)id, seq);
            return 0;
        }
    }

    /* No more reads from this raw slot after release. */
    p13_sync();
    __atomic_store_n(
        &s->p523_rawseq[id][seq % depth],
        seq + depth,
        __ATOMIC_RELEASE);

    if (half)
        p631_merge(a, b, msg);

    p523_add(s, &s->p523_phase[id][1], t);

    if (half) {
        t = p523_tick(s);
        /* Column/owner routing deliberately uses physical rb. */
        const unsigned col = p633_col(s, (unsigned)id, pair, rb);
        if ((!s->ctx->p511_owner_test ||
             s->ctx->p511_owner_test == (unsigned)id + 1u) &&
            (rec[15] == 0xffffffffu || !p33_reject(msg, rec, rec[15]))) {
            p16_native_hash(s, id, col, logical, 0, msg);
        }
        p523_add(s, &s->p523_phase[id][2], t);
    }

    return !__atomic_load_n(&s->abort, __ATOMIC_ACQUIRE);
}

static inline int p635_wait_half(
    p14_state *s,
    unsigned id,
    unsigned seq,
    unsigned depth)
{
    uint64 t = p523_tick(s);
    const uint64 stage = s->p523_phase[id][0];
    const int ok = p523_wait_raw(
        s, id, &s->p523_rawseq[id][seq % depth], seq + 1u);

    if (s->ctx->p512_profile) {
        const uint64 total = HAP_perf_get_pcycles() - t;
        const uint64 help = s->p523_phase[id][0] - stage;
        s->p634_wait[id] += total > help ? total - help : 0u;
    }
    return ok;
}
