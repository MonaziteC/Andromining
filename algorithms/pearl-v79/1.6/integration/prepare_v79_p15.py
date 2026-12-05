#!/usr/bin/env python3
"""V79 1.5: native six-owner P13, 16x16 proof geometry, D2 raw rings."""
from pathlib import Path
import sys,re
p=Path(sys.argv[1])
s=p.read_text()
def one(a,b):
    global s
    assert s.count(a)==1,(a[:160],s.count(a))
    s=s.replace(a,b,1)
def many(a,b):
    global s
    assert a in s,a
    s=s.replace(a,b)
def region(a,b,fn):
    global s
    x=s.index(a);y=s.index(b,x+len(a))
    s=s[:x]+fn(s[x:y])+s[y:]
def sub(k,a,b):
    assert k.count(a)==1,(a[:160],k.count(a))
    return k.replace(a,b,1)
# Keep old unused helpers compilable; production requires all six contexts.
one("uint32 drained[4];","uint32 drained[6];")
one("p517_helped[3],p518_task[2]","p517_helped[5],p518_task[2]")
one("p511_progress[5],p511_snapshot[10],p512_counts[5],p512_us[5];","p511_progress[7],p511_snapshot[10],p512_counts[7],p512_us[7];")
one("p523_rawseq[4][32] __attribute__","p523_rawseq[6][32] __attribute__")
one("p523_seq[4] __attribute__","p523_seq[6] __attribute__")
one("p523_phase[4][3];","p523_phase[6][3];")
one("uint64 p634_wait[4];","uint64 p634_wait[6];")
many("attempt_hits[4*","attempt_hits[6*")
one("calloc((size_t)ctx->p20_count*4,sizeof(jp_result))","calloc((size_t)ctx->p20_count*6,sizeof(jp_result))")
one("static inline unsigned p527_depth(const p14_state *s){return s->ctx->p525_path==4||s->ctx->p525_path==5?3u:2u;}",
    "static inline unsigned p527_depth(const p14_state *s){return 2u;}")
one("return P523_RAW+4*p527_depth(s)*p527_stride(s);","return P523_RAW+6*p527_depth(s)*p527_stride(s);")
one('_Static_assert(P523_RAW+12*P523_GROUP+4*P524_MSG_STRIDE<=950272+4718592,"527 D3 VTCM bounds");',
    '_Static_assert(P523_RAW+12*P523_GROUP+6*P524_MSG_STRIDE<=950272+4718592,"V79 six D2 VTCM bounds");')
one("const unsigned producer=s->ctx->p525_path==8?6u:4u;","const unsigned producer=6u;")
# Seven column pairs across five compute owners; one fixed pair on Stage owner 5.
# Two heavy ranks rotate continuously across the five helpers.
region("static inline unsigned p634_rank(","static inline int p634_wait_pair(",lambda k:r'''
static inline unsigned p634_rank(p14_state *s,unsigned id,unsigned rb){
    return (id+5u-(rb%5u))%5u;
}
static inline unsigned p633_pairs(p14_state *s,unsigned id,unsigned rb){
    return id==5?1u:(p634_rank(s,id,rb)<2u?2u:1u);
}
static inline unsigned p633_col(p14_state *s,unsigned id,unsigned pair,unsigned rb){
    return id==5?7u:p634_rank(s,id,rb)+5u*pair;
}
''')
def stage(k):
    k=k.replace("p523_phase[3][0]","p523_phase[5][0]")
    k=sub(k,"p523_wait(s,&s->p523_task,task+2,3)","p523_wait(s,&s->p523_task,task+2,5)")
    return k
region("static int p523_stage_coop(","static __attribute__((noinline)) void p524_fold(",stage)
def worker(k):
    k=sub(k,"if(id<3){","if(id<5){")
    k=k.replace("p523_rawseq[3]","p523_rawseq[5]").replace("p635_half(s,3,","p635_half(s,5,").replace("p523_consume(s,3,","p523_consume(s,5,").replace("p633_pairs(s,3,","p633_pairs(s,5,").replace("p44_retire(s,3,","p44_retire(s,5,").replace("p523_poll(s,&spins,3)","p523_poll(s,&spins,5)").replace("p634_wait[3]","p634_wait[5]")
    return k
region("static __attribute__((noinline)) void p523_worker(","static void p14_worker(",worker)
region("static inline int p634_pick(","static __attribute__((noinline)) int p523_produce_band(",lambda k:r'''
static inline int p634_pick(p14_state *s,const uint8 remaining[6],unsigned cursor,unsigned done){
    if(done>=16)return -1;
    for(unsigned off=0;off<6;++off){
        unsigned id=cursor+off;if(id>=6)id-=6;
        unsigned q=s->p523_seq[id];
        if(remaining[id]&&__atomic_load_n(&s->p523_rawseq[id][q&1u],__ATOMIC_ACQUIRE)==q)return (int)id;
    }
    return -1;
}
''')
def producer(k):
    k=sub(k,"p523_wait(s,&s->p523_sr[rb%3],rb+1,4)","p523_wait(s,&s->p523_sr[rb%3],rb+1,6)")
    k=sub(k,"uint8 remaining[4];for(unsigned i=0;i<4;++i)remaining[i]=2*p633_pairs(s,i,rb);","uint8 remaining[6];for(unsigned i=0;i<6;++i)remaining[i]=2*p633_pairs(s,i,rb);")
    k=sub(k,"p523_poll(s,&spins,4)","p523_poll(s,&spins,6)")
    k=sub(k,"cursor=((unsigned)owner+1u)&3u;","cursor=(unsigned)owner+1u;if(cursor==6u)cursor=0u;")
    return k
region("static __attribute__((noinline)) int p523_produce_band(","static int p14_batch(",producer)
one("p14_arg args[4];","p14_arg args[6];")
one("pthread_t private_threads[4];","pthread_t private_threads[6];")
one("ctx->p42_request==3&&num_hvx128_contexts>=4","ctx->p42_request==3&&num_hvx128_contexts>=6")
one("||num_hvx128_contexts<3||","||num_hvx128_contexts<6||")
one("for(int i=0;i<4;++i)for(unsigned j=0;j<p527_depth(s);++j)s->p523_rawseq[i][j]=(uint32)j;","for(int i=0;i<6;++i)for(unsigned j=0;j<p527_depth(s);++j)s->p523_rawseq[i][j]=(uint32)j;")
one("for(int i=0;i<4;++i){\n            int id=ids[i];args[id]=(p14_arg){s,id};","for(int i=0;i<6;++i){\n            int id=i;args[id]=(p14_arg){s,id};")
one("while(__atomic_load_n(&s->p43_locked,__ATOMIC_ACQUIRE)!=15){","while(__atomic_load_n(&s->p43_locked,__ATOMIC_ACQUIRE)!=63){")
one("p43_error(s,2,15,__atomic_load_n(&s->p43_locked","p43_error(s,2,63,__atomic_load_n(&s->p43_locked")
one("s->ctx->p42_active==1?7:15,__atomic_load_n(&s->p43_locked","s->ctx->p42_active==1?7:63,__atomic_load_n(&s->p43_locked")
one("(ctx->p42_active==2&&__atomic_load_n(&s->drained[3],__ATOMIC_ACQUIRE)<first+1)){",
    "(ctx->p42_active==2&&(__atomic_load_n(&s->drained[3],__ATOMIC_ACQUIRE)<first+1||__atomic_load_n(&s->drained[4],__ATOMIC_ACQUIRE)<first+1||__atomic_load_n(&s->drained[5],__ATOMIC_ACQUIRE)<first+1))){")
one("p512_pause(s,++retire_spins,4)","p512_pause(s,++retire_spins,6)")
one("s->completed=(int)complete;","if(ctx->p42_active==2)for(unsigned id=4;id<6;++id){uint32 n=__atomic_load_n(&s->drained[id],__ATOMIC_ACQUIRE);if(n<complete)complete=n;}\n        s->completed=(int)complete;")
one("if(r[0].hits||r[1].hits||r[2].hits||r[3].hits){","if(r[0].hits||r[1].hits||r[2].hits||r[3].hits||r[4].hits||r[5].hits){")
one("for(int owner=2;owner<4;++owner)if(r[owner].hits){","for(int owner=2;owner<6;++owner)if(r[owner].hits){")
one("ctx->p43_masks=s.p43_entered|(s.p43_locked<<4)|(s.p43_finished<<8)|(s.p43_start<<12);",
    "ctx->p43_masks=s.p43_entered|(s.p43_locked<<6)|(s.p43_finished<<12)|(s.p43_start<<18);")
one("for(int i=0;i<3;++i)ctx->p517_helped+=s.p517_helped[i];","for(int i=0;i<5;++i)ctx->p517_helped+=s.p517_helped[i];")
# Profile is rejected by P13 admission; keep the historical ten-word ABI
# without expanding it. Only role-local storage must cover all seven roles.
assert "p635_half" in s and "p644_logical" in s and "p651_stage_checked" in s
assert "if(half)p631_merge(a,b,msg);" in s and "p13_sync();" in s
assert "num_hvx128_contexts>=6" in s and "p523_rawseq[6][32]" in s
assert "if((spins&7u)!=0)continue;" in s and "p634_policy==2?10u:12u" in s
p.write_text(s)
print("V79_P15_SOURCE PASS: six owners, D2, 16x16 P13, rotating paired columns, six-way retirement")
