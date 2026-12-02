import unittest
from concurrent.futures import ThreadPoolExecutor
from sentinel import Limiter

class Tests(unittest.TestCase):
    def setUp(self):
        self.now = 0
        self.l = Limiter(2, 1, 2, lambda: self.now)
    def test_burst(self):
        self.assertTrue(self.l.admit('a').allowed)
        self.assertTrue(self.l.admit('a').allowed)
        self.assertFalse(self.l.admit('a').allowed)
    def test_refill(self):
        self.l.admit('a'); self.l.admit('a')
        self.now = .5
        self.assertEqual(self.l.admit('a').retry_after, 1)
        self.now = 1
        self.assertTrue(self.l.admit('a').allowed)
    def test_isolation(self):
        self.l.admit('a'); self.l.admit('a')
        self.assertTrue(self.l.admit('b').allowed)
    def test_bounded(self):
        self.l.admit('a'); self.l.admit('b')
        self.assertFalse(self.l.admit('c').allowed)
        self.now = 1
        self.assertTrue(self.l.admit('c').allowed)
    def test_concurrent(self):
        with ThreadPoolExecutor(max_workers=16) as pool:
            self.assertEqual(sum(d.allowed for d in pool.map(self.l.admit, ['a']*100)), 2)
    def test_invalid(self):
        with self.assertRaises(ValueError): Limiter(rate=float('nan'))
        with self.assertRaises(ValueError): self.l.admit('')
    def test_refill_cap(self):
        self.l.admit('a'); self.now = 100
        self.assertEqual(self.l.admit('a').remaining, 1)
