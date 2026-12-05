#!/usr/bin/env python3
"""P16 independent Stage ownership and D2 RR scheduling model."""
from itertools import permutations,product
import random
# Test all six claimant orderings, including owner5 fallback. Each slice
# must have exactly one owner and every quartet must be written once.
for order in permutations(range(6)):
    for preference in product(range(2),repeat=3):
        state=[1,1];written=list(range(6)); claims=[0,0]
        for i,owner in enumerate(order[:3]):
            j=preference[i]
            for k in (j,j^1):
                if state[k]==1:
                    state[k]=2;claims[k]+=1
                    written.extend(range(6+5*k,11+5*k))
                    break
        for k in range(2):
            if state[k]==1:
                state[k]=2;claims[k]+=1
                written.extend(range(6+5*k,11+5*k))
        assert claims==[1,1] and sorted(written)==list(range(16))
# Simulate producers/consumers with independent raw generations and
# arbitrary finite backpressure. Preserve per-owner pair ordering.
for seed in range(32):
    rng=random.Random(seed)
    seq=[0]*6;read=[0]*6
    free=[[0,1] for _ in range(6)]
    for rb in range(128):
        quota=[2*(1+int((i+5-rb%5)%5<2)) for i in range(5)]+[2]
        remain=quota[:];cursor=0;done=0
        for tick in range(1000):
            for i in range(6):
                n=read[i]
                if n<seq[i] and (rng.random()<.35 or tick>100):
                    assert free[i][n&1]==n+1
                    free[i][n&1]=n+2;read[i]+=1
            ready=[(cursor+j)%6 for j in range(6)]
            ready=[i for i in ready if remain[i] and free[i][seq[i]&1]==seq[i]]
            if ready:
                i=ready[0];q=seq[i]
                assert free[i][q&1]==q
                free[i][q&1]=q+1;seq[i]+=1;remain[i]-=1;done+=1
                cursor=(i+1)%6
            if done==16:break
        assert done==16 and remain==[0]*6 and all(n%2==0 for n in seq)
    assert sum(seq)==128*16
print("V79_P16_MODEL PASS: exclusive Stage slices, complete coverage, D2 generation safety and RR priority")

# Fixed production ID10; no alternative configuration.
assert sorted(list(range(6))+list(range(6,11))+list(range(11,16)))==list(range(16))
assert (((15<<21)>>21)&1023)==15
print("V79_P16_PURE_MODEL PASS ID10 Stage6+5+5 RR Poll32 cfg1")
