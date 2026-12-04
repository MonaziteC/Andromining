#!/usr/bin/env python3
"""Verify that the published V75 versioned C/H snapshots match shared sources."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SHARED = ROOT / "src"

def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")

for version in ("1.2", "1.3"):
    dst = ROOT / version / "src"
    assert read(dst / "p569.c") == read(SHARED / "p569.c"), f"{version}: p569.c drift"
    assert read(dst / "p569.h") == read(SHARED / "p569.h"), f"{version}: p569.h drift"
    expected_p635 = read(SHARED / "p635_pipeline.inc").replace(
        '#include "p646_schedule.h"', '#include "p635.h"'
    )
    assert read(dst / "p635.c") == expected_p635, f"{version}: p635.c drift"
    assert read(dst / "p646.h") == read(SHARED / "p646_schedule.h"), f"{version}: p646.h drift"
    assert (dst / "p635.h").is_file(), f"{version}: missing p635.h"

p13_expected = read(SHARED / "p13_stage_prefetch.h").replace(
    '#include "p646_schedule.h"', '#include "p646.h"'
)
assert read(ROOT / "1.3" / "src" / "p13.h") == p13_expected, "1.3: p13.h drift"
assert not (ROOT / "1.2" / "src" / "p13.h").exists(), "1.2 must not contain P13"
print("V75 1.2/1.3 versioned C/H source snapshots PASS")
