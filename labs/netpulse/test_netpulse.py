import asyncio
import unittest
from unittest.mock import patch
from netpulse import Target, Result, monitor, probe, report

class Tests(unittest.IsolatedAsyncioTestCase):
    async def test_real_tcp(self):
        async def handler(reader, writer):
            writer.close()
            await writer.wait_closed()
        server = await asyncio.start_server(handler, "127.0.0.1", 0)
        async with server:
            result = await probe(Target("127.0.0.1", server.sockets[0].getsockname()[1]), 2)
            self.assertEqual(result.status, "up")

    async def test_timeout(self):
        async def slow(*args):
            await asyncio.sleep(10)
        with patch("netpulse.asyncio.open_connection", slow):
            self.assertEqual((await probe(Target("localhost", 80), .01)).status, "timeout")

    async def test_error(self):
        with patch("netpulse.asyncio.open_connection", side_effect=OSError()):
            self.assertEqual((await probe(Target("localhost", 80), 1)).status, "unreachable")

    async def test_pool_order_and_limit(self):
        active = peak = 0
        async def fake(target, timeout):
            nonlocal active, peak
            active += 1
            peak = max(active, peak)
            await asyncio.sleep(.001)
            active -= 1
            return Result(target.host, target.port, "up", 1)
        targets = [Target("localhost", i) for i in range(1, 21)]
        with patch("netpulse.probe", fake):
            results = await monitor(targets, 3)
        self.assertEqual(peak, 3)
        self.assertEqual([r.port for r in results], list(range(1, 21)))

    async def test_invalid(self):
        with self.assertRaises(ValueError):
            Target("localhost", 0)
        with self.assertRaises(ValueError):
            await monitor([], 0)

    async def test_empty(self):
        self.assertIsNone(report(await monitor([]))["availability"])

    async def test_report(self):
        data = report([Result("a", 80, "up", 4), Result("b", 80, "timeout", 10)])
        self.assertEqual(data["availability"], .5)
        self.assertEqual(data["mean_success_ms"], 4)
