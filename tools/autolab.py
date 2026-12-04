#!/usr/bin/env python3
"""ADB AutoLab client, USB and wireless. Python 3 stdlib only."""
import argparse, hashlib, json, os, pathlib, socket, subprocess, time, uuid

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--serial")
    p.add_argument("--adb",default="adb")
    p.add_argument("--token",default=os.environ.get("ANDROMINING_AUTOLAB_TOKEN"))
    p.add_argument("--out",type=pathlib.Path,default=pathlib.Path("logs"))
    p.add_argument("--id")
    p.add_argument("--resume",action="store_true")
    p.add_argument("--status",action="store_true",help="print current active task ID")
    p.add_argument("amp",type=pathlib.Path,nargs="?")
    a=p.parse_args()
    if not a.token: p.error("set ANDROMINING_AUTOLAB_TOKEN from app")
    if a.resume and not a.id: p.error("--resume requires --id")
    if not a.resume and not a.status and not a.amp: p.error("AMP path required")
    task=a.id or (("amp-"+uuid.uuid4().hex) if a.amp else "status")
    adb=[a.adb]+(["-s",a.serial] if a.serial else [])
    def forward():
        return int(subprocess.check_output(adb+["forward","tcp:0","localabstract:org.andromining.mobile.autolab"],text=True).strip())
    port=forward()
    def request(op,*args):
        conn=socket.create_connection(("127.0.0.1",port),timeout=30)
        conn.sendall(("AL1 "+a.token+" "+op+(" "+" ".join(map(str,args)) if args else "")+"\n").encode())
        return conn,conn.makefile("rb")
    def header(f):
        line=f.readline(65537)
        if not line or len(line)>65536: raise OSError("missing/oversized response")
        return line.decode().rstrip("\n")
    def status():
        c,f=request("STATUS",task)
        with c,f:
            reply=header(f)
            if not reply.startswith("OK "): raise RuntimeError(reply)
            return json.loads(reply[3:])
    try:
        if a.status:
            c,f=request("PING")
            with c,f: print(header(f))
            return 0
        if not a.resume:
            digest=hashlib.sha256()
            with a.amp.open("rb") as src:
                for block in iter(lambda:src.read(65536),b""):digest.update(block)
            c,f=request("PUT",task,a.amp.stat().st_size,digest.hexdigest())
            with c,f:
                if header(f)!="READY":raise RuntimeError("PUT refused")
                with a.amp.open("rb") as src:
                    for block in iter(lambda:src.read(65536),b""):c.sendall(block)
                result=header(f)
                if not result.startswith("OK "):raise RuntimeError(result)
        print("AUTOLAB_TASK",task,flush=True)
        previous=None
        while True:
            try:j=status()
            except (OSError,subprocess.SubprocessError):
                time.sleep(2)
                subprocess.run(adb+["forward","--remove",f"tcp:{port}"],capture_output=True)
                try:port=forward()
                except (OSError,subprocess.SubprocessError):pass
                continue
            state=j["state"]
            if state!=previous:print(state,task,flush=True);previous=state
            if state=="EXPORT_ERROR":raise RuntimeError(j)
            if state in ("COMPLETED","FAILED","PARTIAL"):break
            time.sleep(1)
        a.out.mkdir(parents=True,exist_ok=True)
        dest=a.out/(task+".log");tmp=dest.with_suffix(".log.part")
        c,f=request("GET",task)
        with c,f,tmp.open("wb") as out:
            result=header(f)
            if not result.startswith("OK "):raise RuntimeError(result)
            remaining=int(result[3:])
            if remaining!=j["log_bytes"]:raise RuntimeError("log size mismatch")
            while remaining:
                b=f.read(min(65536,remaining))
                if not b:raise OSError("incomplete log")
                out.write(b);remaining-=len(b)
        tmp.replace(dest)
        dest.with_suffix(".json").write_text(json.dumps(j,ensure_ascii=False,indent=2),encoding="utf-8")
        print("AUTOLAB_LOG_READY",dest,flush=True)
        return 0 if state=="COMPLETED" else 2
    finally:subprocess.run(adb+["forward","--remove",f"tcp:{port}"],capture_output=True)
if __name__=="__main__":raise SystemExit(main())
