from pathlib import Path
p=Path(__file__).resolve().parents[1]
v75=p.parents[1]/"pearl-v75"/"1.3"/"src"
for n in ("p569.c","p569.h","p635.c","p635.h","p646.h"):
    assert (p/"src"/n).read_bytes()==(v75/n).read_bytes(),n
c=(p/"src/p16.c").read_text()
h=(p/"src/p16.h").read_text()
assert "first=j?11u:6u,end=j?16u:11u;" in c and "spins&31u" in c
assert "protocol_marker == 15u" in h and "(spins & 31u)" in h
assert "p16_auto_select" not in c and "p16_recipe" not in c
print("V79_1.6_PUBLIC_SOURCE PASS")
