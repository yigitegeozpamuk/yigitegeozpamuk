"""AI-assisted local test orchestration; trusted manifests only."""
import argparse
import concurrent.futures
import json
import math
import subprocess
import os
import signal
import sys
from collections import deque
import time
import xml.etree.ElementTree as ET
from pathlib import Path

def validate(data):
    if not isinstance(data, list) or not data:
        raise ValueError("expected nonempty case list")
    seen = set()
    for c in data:
        if not isinstance(c, dict):
            raise ValueError("invalid case")
        name, device, args, timeout = (c.get(k) for k in ("name", "device", "args", "timeout"))
        if not isinstance(name, str) or not name or name in seen:
            raise ValueError("invalid or duplicate name")
        if not isinstance(device, str) or not device:
            raise ValueError("invalid device")
        if not isinstance(args, list) or not args or not all(isinstance(a, str) for a in args):
            raise ValueError("invalid args")
        if type(timeout) not in (int, float) or not math.isfinite(timeout) or not 0 < timeout <= 300:
            raise ValueError("invalid timeout")
        seen.add(name)
    return data

def execute(case, cwd):
    start = time.monotonic()
    status, code = "error", None
    try:
        if os.name == "posix":
            with subprocess.Popen([sys.executable, *case["args"]], cwd=cwd,
                                  stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                                  stderr=subprocess.DEVNULL, start_new_session=True) as p:
                try:
                    code = p.wait(timeout=case["timeout"])
                finally:
                    # Clean up descendants in the original group even on normal exit.
                    try:
                        os.killpg(p.pid, signal.SIGKILL)
                    except ProcessLookupError:
                        pass
                    finally:
                        p.wait()
        else:
            p = subprocess.run([sys.executable, *case["args"]], cwd=cwd,
                               stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL,
                               stderr=subprocess.DEVNULL, timeout=case["timeout"])
            code = p.returncode
        status = "passed" if code == 0 else "failed"
    except subprocess.TimeoutExpired:
        status = "timeout"
    except OSError:
        pass
    return dict(name=case["name"], device=case["device"], status=status,
                returncode=code, seconds=round(time.monotonic()-start, 6))

def run(cases, workers, cwd):
    validate(cases)
    if type(workers) is not int or not 1 <= workers <= 32:
        raise ValueError("workers must be 1..32")
    queues = {}
    for index, case in enumerate(cases):
        queues.setdefault(case["device"], deque()).append((index, case))
    ready = deque(queues)
    results = [None] * len(cases)
    active = {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
        while ready or active:
            while ready and len(active) < workers:
                device = ready.popleft()
                index, case = queues[device].popleft()
                active[pool.submit(execute, case, cwd)] = (device, index)
            done, _ = concurrent.futures.wait(active, return_when=concurrent.futures.FIRST_COMPLETED)
            for future in sorted(done, key=lambda f: active[f][1]):
                device, index = active.pop(future)
                results[index] = future.result()
                if queues[device]:
                    ready.append(device)
    return results

def report(results, out):
    out.mkdir(parents=True, exist_ok=True)
    (out/"results.json").write_text(json.dumps(results, indent=2)+"\n", encoding="utf-8")
    suite = ET.Element("testsuite", name="testpilot", tests=str(len(results)),
                       failures=str(sum(r["status"]=="failed" for r in results)),
                       errors=str(sum(r["status"] in ("timeout","error") for r in results)))
    for r in results:
        node = ET.SubElement(suite, "testcase", name=r["name"], classname=r["device"], time=str(r["seconds"]))
        if r["status"] != "passed":
            ET.SubElement(node, "failure" if r["status"]=="failed" else "error", message=r["status"])
    ET.ElementTree(suite).write(out/"junit.xml", encoding="utf-8", xml_declaration=True)

def main():
    p = argparse.ArgumentParser()
    p.add_argument("manifest", type=Path)
    p.add_argument("--workers", type=int, default=4)
    p.add_argument("--out", type=Path, default=Path("reports"))
    a = p.parse_args()
    try:
        cases = json.loads(a.manifest.read_text(encoding="utf-8"))
        results = run(cases, a.workers, a.manifest.resolve().parent)
        report(results, a.out)
    except (ValueError, OSError) as e:
        p.error(str(e))
    print(json.dumps(results, indent=2))
    return int(any(r["status"] != "passed" for r in results))

if __name__ == "__main__":
    sys.exit(main())
