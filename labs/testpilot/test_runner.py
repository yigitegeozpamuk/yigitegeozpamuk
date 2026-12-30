import tempfile
import os
import sys
import time
import threading
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch
import runner

def case(name, device="a", code="pass", timeout=3):
    return dict(name=name, device=device, args=["-c", code], timeout=timeout)

class RunnerTests(unittest.TestCase):
    def test_real_process_outcomes(self):
        with tempfile.TemporaryDirectory() as d:
            results = runner.run([case("ok"), case("bad", code="raise SystemExit(7)"),
                                  case("slow", "b", "import time; time.sleep(5)", .1)], 3, d)
            self.assertEqual([r["status"] for r in results], ["passed","failed","timeout"])
            self.assertEqual(results[1]["returncode"], 7)
            runner.report(results, Path(d))
            root = ET.parse(Path(d)/"junit.xml").getroot()
            self.assertEqual((root.get("tests"),root.get("failures"),root.get("errors")), ("3","1","1"))
    def test_exclusive_device_and_parallel_devices(self):
        active = set()
        guard = threading.Lock()
        barrier = threading.Barrier(2)
        def fake(cmd, **kwargs):
            device = cmd[-1]
            with guard:
                self.assertNotIn(device, active)
                active.add(device)
            if device in ("a","b"):
                barrier.wait(timeout=3)
            with guard:
                active.remove(device)
            return type("Result", (), {"returncode":0})()
        with patch("runner.os.name", "nt"), patch("runner.subprocess.run", side_effect=fake):
            results = runner.run([case("a1","a","a"),case("b1","b","b"),
                                  case("a2","a","a"),case("b2","b","b")],4,".")
        self.assertTrue(all(r["status"]=="passed" for r in results))
    def test_busy_device_does_not_consume_worker_slots(self):
        started_b = threading.Event()
        order = []
        def fake(c, cwd):
            if c["name"] == "a1":
                self.assertTrue(started_b.wait(3), "idle device B was starved")
            if c["device"] == "b":
                started_b.set()
            else:
                order.append(c["name"])
            return dict(name=c["name"], status="passed")
        cases = [case("a1"), case("a2"), case("a3"), case("b1", "b")]
        with patch("runner.execute", side_effect=fake):
            results = runner.run(cases, 2, ".")
        self.assertEqual(order, ["a1", "a2", "a3"])
        self.assertEqual([r["name"] for r in results], [c["name"] for c in cases])

    def test_single_worker_round_robin(self):
        order = []
        def fake(c, cwd):
            order.append(c["name"])
            return dict(name=c["name"], status="passed")
        cases = [case("a1"), case("a2"), case("b1", "b"), case("b2", "b")]
        with patch("runner.execute", side_effect=fake):
            runner.run(cases, 1, ".")
        self.assertEqual(order, ["a1", "b1", "a2", "b2"])

    def test_validation(self):
        for cases in ([], [case("x"),case("x")], [case("x",timeout=float("nan"))], [case("x",timeout=0)]):
            with self.assertRaises(ValueError):
                runner.validate(cases)
        with self.assertRaises(ValueError):
            runner.run([case("x")],0,".")
    def test_launch_error(self):
        with patch("runner.os.name", "nt"), patch("runner.subprocess.run", side_effect=OSError):
            self.assertEqual(runner.run([case("x")],1,".")[0]["status"],"error")

    @unittest.skipUnless(os.name == "posix", "POSIX process groups")
    def test_timeout_cleans_descendant(self):
        with tempfile.TemporaryDirectory() as d:
            child = "import time; from pathlib import Path; Path('started').touch(); time.sleep(2); Path('leaked').touch()"
            parent = ("import subprocess, sys, time; "
                      "subprocess.Popen([sys.executable, '-c', " + repr(child) + "]); "
                      "time.sleep(10)")
            result = runner.execute(case("tree", code=parent, timeout=1), d)
            self.assertEqual(result["status"], "timeout")
            self.assertTrue((Path(d)/"started").exists())
            time.sleep(2)
            self.assertFalse((Path(d)/"leaked").exists())

if __name__ == "__main__":
    unittest.main()
