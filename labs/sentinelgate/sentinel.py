"""Bounded per-client token bucket with monotonic time and atomic admission."""
from dataclasses import dataclass
from threading import Lock
from time import monotonic
import math

@dataclass(frozen=True)
class Decision:
    allowed: bool
    retry_after: int
    remaining: int

class Limiter:
    def __init__(self, capacity=10, rate=2.0, max_clients=1000, clock=monotonic):
        if type(capacity) is not int or capacity < 1 or not math.isfinite(rate) or rate <= 0 or type(max_clients) is not int or max_clients < 1:
            raise ValueError('invalid limits')
        self.capacity, self.rate, self.max_clients = capacity, rate, max_clients
        self.clock = clock
        self._clients = {}
        self._lock = Lock()

    def admit(self, client):
        if not isinstance(client, str) or not client or len(client) > 256:
            raise ValueError('invalid client identity')
        with self._lock:
            now = self.clock()
            if client not in self._clients:
                if len(self._clients) >= self.max_clients:
                    # Only discard fully replenished buckets: eviction cannot reset a quota.
                    for key, (tokens, last) in list(self._clients.items()):
                        if tokens + max(0, now-last)*self.rate >= self.capacity:
                            del self._clients[key]
                    if len(self._clients) >= self.max_clients:
                        return Decision(False, max(1, math.ceil(min((self.capacity-t)/self.rate-max(0, now-last) for t,last in self._clients.values()))), 0)
                self._clients[client] = (float(self.capacity), now)
            tokens, last = self._clients[client]
            tokens = min(self.capacity, tokens + max(0, now-last)*self.rate)
            allowed = tokens >= 1
            if allowed:
                tokens -= 1
            self._clients[client] = (tokens, max(now,last))
            return Decision(allowed, 0 if allowed else max(1, math.ceil((1-tokens)/self.rate)), int(tokens))

if __name__ == '__main__':
    limiter = Limiter(capacity=3)
    for _ in range(5): print(limiter.admit('demo'))
