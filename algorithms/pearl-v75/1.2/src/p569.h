#pragma once
#include <stdint.h>
#include <hexagon_types.h>
#ifdef __cplusplus
extern "C" {
#endif
/* All vector buffers must have the alignment and layout expected by the v75 HMX/HVX kernels. The caller must own the HMX resource and initialize its accumulator, configure VTCM and dispatch workers. These are low-level building blocks, not a standalone miner. */
void andromining_p569_hmx_group(uint8_t *base,int c,int q,const uint8_t *act,uint8_t *raw);
void andromining_p569_stage4(const uint8_t *a0,const uint8_t *a1,const uint8_t *a2,const uint8_t *a3,const HVX_Vector *pos,const HVX_Vector *neg,HVX_Vector *out,const HVX_Vector *f);
/* 192 KiB input; 16 x 128B transcript vectors output; separate buffers. */
void andromining_p569_fold(const uint8_t *raw,HVX_Vector *out);
#ifdef __cplusplus
}
#endif
