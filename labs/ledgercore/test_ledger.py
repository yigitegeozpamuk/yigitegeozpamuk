import unittest
from tempfile import TemporaryDirectory
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from ledger import Ledger

class Tests(unittest.TestCase):
    def setUp(self):
        self.tmp=TemporaryDirectory(); self.addCleanup(self.tmp.cleanup)
        self.l=Ledger(Path(self.tmp.name)/'ledger.db')
        self.l.create_account('a',100); self.l.create_account('b')
    def test_transfer(self):
        self.assertTrue(self.l.transfer('1','a','b',30))
        self.assertEqual(self.l.balances(),{'a':70,'b':30})
        self.assertEqual(sum(x[2] for x in self.l.journal()),0)
    def test_replay(self):
        self.l.transfer('1','a','b',30)
        self.assertFalse(self.l.transfer('1','a','b',30))
        with self.assertRaises(ValueError): self.l.transfer('1','a','b',31)
        self.assertEqual(self.l.balances()['a'],70)
    def test_rollback(self):
        with self.assertRaises(ValueError): self.l.transfer('1','a','missing',30)
        self.assertEqual(self.l.balances()['a'],100)
        self.assertEqual(self.l.journal(),[])
    def test_overdraft(self):
        with self.assertRaises(ValueError): self.l.transfer('1','a','b',101)
    def test_invalid(self):
        for amount in (0,-1,1.5,True):
            with self.assertRaises(ValueError): self.l.transfer('1','a','b',amount)
    def test_concurrent(self):
        def attempt(i):
            try: return self.l.transfer(str(i),'a','b',10)
            except ValueError: return False
        with ThreadPoolExecutor(max_workers=8) as pool:
            self.assertEqual(sum(pool.map(attempt,range(20))),10)
        self.assertEqual(self.l.balances(),{'a':0,'b':100})
    def test_concurrent_replay(self):
        with ThreadPoolExecutor(max_workers=8) as pool:
            self.assertEqual(sum(pool.map(lambda _:self.l.transfer('same','a','b',10),range(16))),1)
        self.assertEqual(self.l.balances()['a'],90)
