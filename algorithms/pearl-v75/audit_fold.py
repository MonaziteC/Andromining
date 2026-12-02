#!/usr/bin/env python3
"""Audit the released Fold's *dynamic* packet stream; not a device oracle."""
import re
from pathlib import Path
s=Path(__file__).with_name("src").joinpath("p569.c").read_text()
# A source export may contain only the three approved entry points and their
# exact supporting functions. Reject dormant retired kernels as well.
definitions=re.findall(r'^(?:static\s+)?(?:inline\s+)?(?:__attribute__\(\(\w+\)\)\s+)?(?:void|unsigned)\s+([A-Za-z_]\w*)\(',s,re.M)
approved={"p13_sync","p558_offset","p558_export","andromining_p569_hmx_group","andromining_p569_stage4","andromining_p569_fold"}
assert set(definitions)==approved and len(definitions)==len(approved),definitions
assert s.count("loop0(")==1 and s.count(":endloop0")==1
print("P569 release function allowlist PASS",sorted(definitions))
s=s[s.index("void andromining_p569_fold("):]
p=re.findall(r'"\{ (.*?) \}( *:endloop0)?\\n"',s)
a=[i for i,(x,e) in enumerate(p) if "loop0(" in x]
b=[i for i,(x,e) in enumerate(p) if e]
assert len(a)==len(b)==1
a,b=a[0],b[0]
n=int(re.search(r',#(\d+)\)',p[a][0]).group(1))
assert n==7
d=p[:a+1]+p[a+1:b+1]*n+p[b+1:]
reads=sum(x.count("vmem(%0++#1)") for x,_ in d)
writes=sum(x.count("vmem(%1++#1)") for x,_ in d)
assert (len(d),reads,writes)==(1546,1536,16),(len(d),reads,writes)
print("P569 source audit: 1546 packets, 1536 reads (192 KiB), 16 stores (2 KiB), seven loop iterations PASS")
