#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GEN="$ROOT/scripts/.build-dsp-v69-generated.sh"
trap 'rm -f "$GEN"' EXIT
python3 - "$ROOT/scripts/build-dsp-v75.sh" "$GEN" <<'PY'
import sys
from pathlib import Path
s=Path(sys.argv[1]).read_text()
def change(a,b,n=1):
 global s
 assert s.count(a)==n,(a,s.count(a))
 s=s.replace(a,b)
change("computev75*","computev69*")
change("Missing v75 QuRT headers","Missing v69 QuRT headers (cannot substitute v75)")
change("dsp-build-v75","dsp-build-v69")
change('DEST="$ROOT/app/src/main/assets/dsp-v75"','DEST="$ROOT/app/src/main/assets/dsp-v69"')
change("*v75*/libworker_pool.so","*v69*/libworker_pool.so")
change("Using SDK v75 worker pool","Using SDK v69 worker pool")
change("-mv75 -mhmx -mhvx=v75","-mv69 -mhmx -mhvx=v69",3)
change("/lib/v75/G0/pic","/lib/v69/G0/pic")
# P12 exact export uses the older retained byte-store intrinsic, NOT
# the v73+ cvt.ub / mxmem=cvt instruction. Test it independently.
change(' && [[ " ${flags[*]} " == *" -DP11_NATIVE=1 "* ]]','')
# Shared deterministic integer reference helpers were incorrectly hidden
# under the newer conversion instruction guard. Expose only these helpers
# for P12, never the unsupported inline assembler.
change("static inline int p11_a_index(", "#endif\n#if P11_NATIVE || P12_EXACT\nstatic inline int p11_a_index(")
change("static void p11_run(", "#endif\n#if P11_NATIVE\nstatic void p11_run(")
change("# Single code generation, as in the Lab branch.",
'''for cap in P11_DUAL P11_SWAP P12_EXACT; do
  if [[ " ${flags[*]} " != *" -D$cap=1 "* ]]; then
    echo "V69_PORT_BLOCKED required HMX primitive $cap unavailable"; exit 69
  fi
done
echo "V69_PORT_CAPS retained-byte-export=1 dual=1 swap=1 native-cvt-not-required=1"
# Single code generation, as in the Lab branch.''')
# V69 runtime uses legacy power API; mode 203 propagates the real return code.
change("    req.type=HAP_power_set_HMX_v2;\n    req.hmx_v2.set_power=TRUE;\n    req.hmx_v2.power_up=on ? TRUE : FALSE;\n    if(on) {\n        req.hmx_v2.set_clock=TRUE;\n        req.hmx_v2.min_corner=HAP_DCVS_EXP_VCORNER_MAX;\n        req.hmx_v2.max_corner=HAP_DCVS_EXP_VCORNER_MAX;\n        req.hmx_v2.target_corner=HAP_DCVS_EXP_VCORNER_MAX;\n        req.hmx_v2.perf_mode=HAP_CLK_PERF_HIGH;\n    }","    /* V69 firmware: legacy HMX power vote; never require a V75 clock vote. */\n    req.type=HAP_power_set_HMX;\n    req.hmx.power_up=on ? TRUE : FALSE;")
change("FARF(ERROR,\"CPPMiner HMX power on=%d rc=%d\",on,rc);","FARF(ERROR,\"V69_P13 legacy HMX power on=%d rc=%d\",on,rc);")
# P13 exact production generator chain, no geometry fallback.
for stage in ('p569','p570','p631','p633','p634','p637','p640'):
 assert 'prepare_v75_'+stage+'.py' in s,stage
# Refuse unsupported topology rather than silently run a different algorithm.
change("||num_hvx128_contexts<3||","||num_hvx128_contexts<4||")
s=s.replace("dsp-v75-","dsp-v69-")
Path(sys.argv[2]).write_text(s)
print("V69_P13_WRAPPER PASS all V69 compatibility anchors; complete P13 generator chain")
PY
bash "$GEN" "$1"
