"""Bounded asynchronous TCP health checks for explicitly configured targets."""
import asyncio
import json
import argparse
import time
from dataclasses import dataclass, asdict

@dataclass(frozen=True)
class Target:
    host: str
    port: int
    def __post_init__(self):
        if not self.host or not isinstance(self.port, int) or not 1 <= self.port <= 65535:
            raise ValueError("invalid target")

@dataclass(frozen=True)
class Result:
    host: str
    port: int
    status: str
    latency_ms: float

async def probe(target, timeout):
    start = time.monotonic()
    try:
        _, writer = await asyncio.wait_for(
            asyncio.open_connection(target.host, target.port), timeout)
        writer.close()
        status = "up"
    except TimeoutError:
        status = "timeout"
    except OSError:
        status = "unreachable"
    return Result(target.host, target.port, status,
                  round((time.monotonic()-start)*1000, 3))

async def monitor(targets, concurrency=8, timeout=2):
    if concurrency < 1 or timeout <= 0:
        raise ValueError("positive concurrency and timeout required")
    targets = list(targets)
    results = [None] * len(targets)
    pending = iter(enumerate(targets))
    async def worker():
        for index, target in pending:
            results[index] = await probe(target, timeout)
    async with asyncio.TaskGroup() as group:
        for _ in range(min(concurrency, len(targets))):
            group.create_task(worker())
    return results

def report(results):
    successful = [r.latency_ms for r in results if r.status == "up"]
    return {"total": len(results), "up": len(successful),
            "availability": len(successful)/len(results) if results else None,
            "mean_success_ms": sum(successful)/len(successful) if successful else None,
            "results": [asdict(r) for r in results]}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("config", help="JSON array of host/port objects")
    parser.add_argument("--concurrency", type=int, default=8)
    parser.add_argument("--timeout", type=float, default=2)
    args = parser.parse_args()
    with open(args.config, encoding="utf-8") as file:
        targets = [Target(**item) for item in json.load(file)]
    result = report(asyncio.run(monitor(targets, args.concurrency, args.timeout)))
    print(json.dumps(result, indent=2))
    return int(result["up"] != result["total"])

if __name__ == "__main__":
    raise SystemExit(main())
