/* V79 1.6 fixed P16 ID10. Exact native scheduling extracts from final generator 6ef8c69358fc9da534bedc5f88008637669b5f57.
 * Requires native p14_state, HVX, VTCM and worker helpers; not standalone.
 * See integration generators for allocation, producer publication and retirement.
 */
#include "p16.h"

static inline unsigned p634_rank(","static inline int p634_wait_pair(",lambda k:r'''
static inline unsigned p634_rank(p14_state *s,unsigned id,unsigned rb){
    return (id+5u-(rb%5u))%5u;
}
static inline unsigned p633_pairs(p14_state *s,unsigned id,unsigned rb){
    return id==5?1u:(p634_rank(s,id,rb)<2u?2u:1u);
}
static inline unsigned p633_col(p14_state *s,unsigned id,unsigned pair,unsigned rb){
    return id==5?7u:p634_rank(s,id,rb)+5u*pair;
}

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

/* RR producer advances cursor=(owner+1)%6 in surrounding runtime. */
static inline int p634_pick(","static __attribute__((noinline)) int p523_produce_band(",lambda k:r'''
static inline int p634_pick(p14_state *s,const uint8 remaining[6],unsigned cursor,unsigned done){
    if(done>=16)return -1;
    for(unsigned off=0;off<6;++off){
        unsigned id=cursor+off;if(id>=6)id-=6;
        unsigned q=s->p523_seq[id];
        if(remaining[id]&&__atomic_load_n(&s->p523_rawseq[id][q&1u],__ATOMIC_ACQUIRE)==q)return (int)id;
    }
    return -1;
}
