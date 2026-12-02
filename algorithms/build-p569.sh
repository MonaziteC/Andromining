#!/usr/bin/env bash
# Compile only the already-published stable P569 compute core.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
arch="${1:-}"
case "$arch" in v69|v75|v79) ;; *) echo "Usage: $0 {v69|v75|v79} [output-directory]" >&2; exit 2;; esac
out="${2:-$ROOT/build/$arch}"
compiler="${HEXAGON_CLANG:-hexagon-clang}"
command -v "$compiler" >/dev/null || { echo "Hexagon SDK compiler not found; set HEXAGON_CLANG" >&2; exit 1; }
python3 "$ROOT/pearl-v75/audit_fold.py"
mkdir -p "$out"
"$compiler" "-m$arch" -mhmx "-mhvx=$arch" -mhvx-length=128B -O3 -fPIC -c "$ROOT/pearl-v75/src/p569.c" -o "$out/p569-$arch.o"
echo "Built kernel object: $out/p569-$arch.o (not an AMP)"
