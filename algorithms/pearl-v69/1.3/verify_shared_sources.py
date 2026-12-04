from pathlib import Path
root = Path(__file__).resolve().parent
shared = root.parents[1] / "pearl-v75" / "1.3" / "src"
for name in ("p13.h", "p569.c", "p569.h", "p635.c", "p635.h", "p646.h"):
    assert (root / "src" / name).read_bytes() == (shared / name).read_bytes(), name
print("V69/V75 1.3 shared P13 C/H snapshots PASS")
