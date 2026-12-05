#pragma once
/*
 * Andromining V75 P635 worker-fragment integration contract.
 *
 * p635.c is deliberately a native worker integration fragment, not a
 * standalone translation unit. Include it only after the Hexagon DSP worker
 * runtime has declared p14_state, HVX_Vector, uint8/uint32/uint64,
 * P20_BANDS, P524_MSG_STRIDE and the runtime helpers listed below.
 *
 * Runtime dependencies used by p635.c:
 *   p527_depth, p527_msg_base, p523_raw, p20_record, p523_tick,
 *   p568_fold, p559_verify, p631_merge, p631_geometry_check, p13_sync,
 *   p523_rawseq, p523_phase, p523_add, p633_col, p33_reject,
 *   p16_native_hash, p43_error, p523_wait_raw, HAP_perf_get_pcycles.
 *
 * The two worker helpers remain static to preserve the native worker's
 * internal linkage. P646's pure schedule mapping is provided by p646.h.
 */
#include "p646.h"
