#!/usr/bin/env python3
"""P16: V79 1.6 pure ID10 production, Stage 6+5+5 and Poll32."""
from pathlib import Path
import sys
p=Path(sys.argv[1])
s=p.read_text()
def one(a,b):
    global s
    assert s.count(a)==1,(a[:160],s.count(a))
    s=s.replace(a,b,1)
# Fixed winner: preview1 ID10, wire policy 15. All other recipes rejected.
one("if(((ctl[73]>>21)&1023u)!=5u||!stream||!ctx->p646_active||ctx->p512_profile)return AEE_EBADPARM;",
    "if(((ctl[73]>>21)&1023u)!=15u||!stream||!ctx->p646_active||ctx->p512_profile)return AEE_EBADPARM;")
# Independent cache-line-padded task words. Main owner publishes both
# slices before its own six quartets, waits for both exact generations.
one("uint32 p523_sf[3],p523_sr[3],p523_task;",
    "uint32 p523_sf[3],p523_sr[3],p523_task;\n    uint32 p16_stage_task[2][32] __attribute__((aligned(128)));")
a=s.index("static int p523_wait_raw(")
b=s.index("/* Same isolated arithmetic function boundary",a)
s=s[:a]+r'''
static __attribute__((noinline)) int p16_stage_slice(p14_state *s,unsigned j,unsigned id,uint32 task){
    if((task&3u)!=1u)return 0;
    uint32 expected=task;
    uint32 *word=&s->p16_stage_task[j][0];
    if(!__atomic_compare_exchange_n(word,&expected,task+1,0,__ATOMIC_ACQ_REL,__ATOMIC_ACQUIRE))return 0;
    unsigned rb=task>>2;
    unsigned first=j?11u:6u,end=j?16u:11u;
    uint64 t=p523_tick(s);
    p521_stage_range(s,rb,(HVX_Vector *)p523_act(s,rb),first,end);
    p13_sync();p523_add(s,&s->p523_phase[id][0],t);
    // Preserve the original per-band assistant counter: first slice only.
    if(id<5u&&j==0u)++s->p517_helped[id];
    __atomic_store_n(word,task+2,__ATOMIC_RELEASE);
    return 1;
}
static int p523_wait_raw(p14_state *s,int id,uint32 *slot,uint32 want){
    unsigned spins=0;
    while(__atomic_load_n(slot,__ATOMIC_ACQUIRE)!=want){
        if(!p523_poll(s,&spins,id))return 0;
        if((spins&31u)!=0)continue;
        if(__atomic_load_n(slot,__ATOMIC_ACQUIRE)==want)continue;
        // Vary first probe to reduce simultaneous CAS contention; no helper
        // can write a slice it did not win. Never take both on one poll.
        unsigned j=(unsigned)id&1u;
        uint32 task=__atomic_load_n(&s->p16_stage_task[j][0],__ATOMIC_ACQUIRE);
        if(p16_stage_slice(s,j,(unsigned)id,task))continue;
        j^=1u;
        task=__atomic_load_n(&s->p16_stage_task[j][0],__ATOMIC_ACQUIRE);
        p16_stage_slice(s,j,(unsigned)id,task);
    }
    return !__atomic_load_n(&s->abort,__ATOMIC_ACQUIRE);
}
static int p523_stage_coop(p14_state *s,unsigned rb){
    uint64 pre=p523_tick(s);
    if(rb+1u<(unsigned)s->nrow){
        unsigned next=p644_logical(s,rb+1u);
        const uint8 *rec=p20_record(s,next/32u);
        const HVX_Vector *f=(const HVX_Vector *)(rec+P20_FACTORS);
        l2fetch(f+(next%32u)*64u,128,128,64);
    }
    p523_add(s,&s->p523_phase[5][0],pre);
    uint32 task=(rb<<2)|1u;
    HVX_Vector *dst=(HVX_Vector *)p523_act(s,rb);
    __atomic_store_n(&s->p16_stage_task[0][0],task,__ATOMIC_RELEASE);
    __atomic_store_n(&s->p16_stage_task[1][0],task,__ATOMIC_RELEASE);
    uint64 t=p523_tick(s);
    p521_stage_range(s,rb,dst,0,6);
    p13_sync();p523_add(s,&s->p523_phase[5][0],t);
    // Finish all still-unclaimed slices before waiting on either claimed
    // slice. Avoid a needless dependency when a helper is slow.
    for(unsigned j=0;j<2;++j){
        if(__atomic_load_n(&s->abort,__ATOMIC_ACQUIRE))return 0;
        p16_stage_slice(s,j,5u,task);
    }
    for(unsigned j=0;j<2;++j)
        if(!p523_wait(s,&s->p16_stage_task[j][0],task+2,5))return 0;
    p13_sync();
    return !__atomic_load_n(&s->abort,__ATOMIC_ACQUIRE);
}
'''+s[b:]
assert "p568_fold(raw,part);" in s and "if(half)p631_merge(a,b,msg);" in s
assert "p523_rawseq[6][32]" in s and "return 2u;" in s
assert "s->p523_origin>2000000u" in s
assert "p13_sync();" in s
assert "p16_recipe" not in s and "p16_main(" not in s and "p16_mid(" not in s
assert "if((spins&31u)!=0)continue;" in s
assert "cursor=(unsigned)owner+1u;if(cursor==6u)cursor=0u;" in s
p.write_text(s)
print("V79_P16_SOURCE PASS: fixed ID10 Stage6+5+5 RR Poll32 cfg1, six-owner D2/16x16 arithmetic")
