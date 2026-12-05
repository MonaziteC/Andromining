#!/usr/bin/env python3
"""Patch the generated P13 ARM64 host for V79 six-owner admission."""
from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/"include/cp_native20.h"
s=p.read_text()
assert s.count("0x1fffu")>=1
s=s.replace("0x1fffu","0x7ffffu")
a=s.index("inline bool delta29_gate(")
b=s.index("/* Isolated transport benchmark",a)
k=s[a:b]
def one(x,y):
    global k
    assert k.count(x)==1,(x[:120],k.count(x))
    k=k.replace(x,y,1)
one("        bool ok=!rc&&done==expected",r'''        uint32_t expected_hits=hit>=0?M*N/256:0;
        if(hit>=0&&p511_owner_test){
            const unsigned id=p511_owner_test-1;
            unsigned pairs=0;
            for(unsigned band=0;band<32;++band){
                const unsigned logical=(unsigned)hit*32u+band;
                const unsigned physical=(logical&~511u)|((logical&31u)<<4)|((logical&511u)>>5);
                const unsigned rank=(id+5u-physical%5u)%5u;
                pairs+=id==5?1u:(rank<2u?2u:1u);
            }
            expected_hits=pairs*32u;
        }
        bool ok=!rc&&done==expected''')
one("ctl[CP_PEARLX_CTL_HITS]==(hit>=0?M*N/256:0)","ctl[CP_PEARLX_CTL_HITS]==expected_hits")
one('    fprintf(stderr,"[SUMMARY] DELTA512_GATE',r'''    // Each forced owner gets an independent full32 all-target fixture.
    // CPU checks the returned earliest XOR; count checks rotated ownership.
    if(ok&&triple==3&&p634_policy==2){
        for(unsigned owner=1;owner<=6&&ok;++owner){
            synth(a.data,base,count,41+(int)owner);
            memset(record(a.data,count-1)+32,255,32);
            p511_owner_test=owner;
            ok=run(a,true,count,5,count-1);
            fprintf(stderr,"[SUMMARY] V79_P15_OWNER_GATE owner=%u hits=%u oracle=%u\n",owner-1,ctl[CP_PEARLX_CTL_HITS],(unsigned)ok);
        }
        p511_owner_test=0;
    }
    fprintf(stderr,"[SUMMARY] DELTA512_GATE''')
s=s[:a]+k+s[b:]
# Wire policy is fixed at 5+10; no selector or alternate policy remains.
assert s.count("(5u<<21)")==1
s=s.replace("(5u<<21)","(15u<<21)",1)
assert "p16_auto_select" not in s and "p16_recipe" not in s
p.write_text(s)
w=root/"src/pearl/hexagon/cp_pearl_hexagon_worker.cpp"
t=w.read_text()
assert "P13_LIFECYCLE" in t and "current==32" in t and "P13_REQUEST" in t
# The production worker is separate from the startup gate header.
# The first real V79 RPC returned done=32, rc=0, then this legacy mask
# rejected its six-owner transcript. Keep strict exact-mask validation.
old="if(arm&&!sample&&!rc&&(ctl_load(7)!=(arm==3?0x1fffu:0x1777u)||ctl_load(59)||ctl_load(63)))rc=-2;"
assert t.count(old)==1, "missing unique production mask check"
t=t.replace(old,r'''if(arm&&!sample&&!rc&&(ctl_load(7)!=(arm==3?0x7ffffu:0x1777u)||ctl_load(59)||ctl_load(63))){
            fprintf(stderr,"[SUMMARY] V79_P15_LIVE_MASK_FAIL active=%u mask=%x expected=%x reason=%u lockerr=%x\n",(unsigned)arm,ctl_load(7),arm==3?0x7ffffu:0x1777u,ctl_load(59),ctl_load(63));
            rc=-2;
        }''',1)
assert "bool ok=!p535_mode&&gate();" in t
assert "0x1fffu" not in t and "0x1fffu" not in s
assert "arm==3?0x7ffffu:0x1777u" in t
live='fprintf(stderr,"[SUMMARY] P13_LIVE selected=Stage-prefetch+every8-BS full32_only=1 fallback=0 diagnostic_replay=0\n");'
# Correct inherited V75 banners to describe the actual fixed winner.
live=live.replace("\n","\\n")
assert t.count(live)==1,(live,t.count(live))
t=t.replace(live,r'''fprintf(stderr,"[SUMMARY] P13_LIVE platform=V79 owners=6 geometry=16x16 ring=D2 recipe=10 stage=6+5+5 pair=0 poll=32 base_prefetch=cfg1 full32_only=1 fallback=0 diagnostic_replay=0\n");''',1)
t=t.replace("P13_START selected=Stage-prefetch+every8-BS","P13_START selected=P16-ID10-6+5+5-RR-Poll32-cfg1")
t=t.replace("P13_REQUEST policy=5 count=32","P13_REQUEST policy=15 count=32")
t=t.replace("P13_ALGORITHM_LIVE algorithm=P13","P13_ALGORITHM_LIVE algorithm=P16-ID10")
assert "p16_auto_select" not in t and "p16_recipe" not in t
w.write_text(t)
print("V79_P15_HOST PASS: six-owner mask and forced owner fixtures, P13 full32")
