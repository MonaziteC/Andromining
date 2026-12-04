#!/usr/bin/env bash
# Run from an authenticated maintainer workstation. No token stored here.
set -euo pipefail
PRIVATE=MonaziteC/CPPminer-Android
PUBLIC=MonaziteC/Andromining
TAG=pearl-1.3
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
command -v gh >/dev/null
gh auth status
if gh release view "$TAG" --repo "$PUBLIC" >/dev/null 2>&1; then
  echo "Public release already exists; refusing to overwrite." >&2
  exit 1
fi
for arch in v69 v75; do
  upper=${arch^^}
  file="Pearl-$upper-1.3.amp"
  mkdir -p "$WORK/$arch"
  gh release download "$arch-1.3-release" --repo "$PRIVATE" --dir "$WORK/$arch" --pattern "$file" --pattern SHA256.txt --pattern "$arch-p13-audit.txt"
  (cd "$WORK/$arch" && sha256sum -c SHA256.txt)
  grep -q 'P13_STATIC_GATE PASS' "$WORK/$arch/$arch-p13-audit.txt"
  grep -q 'P653_STATIC_GATE PASS' "$WORK/$arch/$arch-p13-audit.txt"
  python3 - "$WORK/$arch/$file" "$arch" <<'PY'
import hashlib,json,sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
    assert z.testzip() is None
    m=json.loads(z.read("manifest.json"))
    assert m["version"]=="1.3" and m["id"]=="pearl-"+sys.argv[2] and m["dsp_arch"]==sys.argv[2]
    assert m["algorithm_policy"]["production_preview"] is False
    expected={"v69":"005c02a610b1c6eb482b151158990688db40fe87","v75":"8db169c565a7b120649d00eb61c1831fb697597d"}
    assert m["source_commit"]==expected[sys.argv[2]]
    for name,digest in m["files"].items():
        assert hashlib.sha256(z.read(name)).hexdigest()==digest,name
    # SDK worker-pool binaries require separate redistribution review.
    assert not any(n.endswith("/libworker_pool.so") for n in z.namelist()),"Separate SDK worker-pool redistribution review required"
PY
  cp "$WORK/$arch/$file" "$WORK/$file"
  cp "$WORK/$arch/$arch-p13-audit.txt" "$WORK/"
done
(cd "$WORK" && sha256sum Pearl-V69-1.3.amp Pearl-V75-1.3.amp > SHA256.txt)
# Explicit authorization of third-party redistribution is required before publishing.
if [[ "${REDISTRIBUTION_REVIEWED:-}" != yes ]]; then
  echo "Verified both packages. Set REDISTRIBUTION_REVIEWED=yes only after module-level license review." >&2
  exit 1
fi
gh release create "$TAG" "$WORK/Pearl-V69-1.3.amp" "$WORK/Pearl-V75-1.3.amp" "$WORK/SHA256.txt" "$WORK/v69-p13-audit.txt" "$WORK/v75-p13-audit.txt" --repo "$PUBLIC" --target 930d27100ae38e1002b7dceb94cd1158db67ac74 --title "Pearl 1.3 — V69 / V75" --notes "Official P13 Preview3-A algorithm. Native V69 and V75 builds, P13 and P653 assembly gates, SHA256 checks. V69 1.3 device verification and sustained thermal validation pending. Existing universal APK required; no APK update."
