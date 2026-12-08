import sqlite3
import tempfile
import unittest
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from access import Store, Denied

class Tests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.path = Path(self.tmp.name)/'test.db'
        self.s = Store(self.path)
        self.a = self.s.issue('a','writer')
        self.b = self.s.issue('b','writer')
        self.r = self.s.issue('a','reader')

    def test_isolation(self):
        self.s.access(self.a,'same','A')
        self.assertIsNone(self.s.access(self.b,'same'))
        self.s.access(self.b,'same','B')
        self.assertEqual(self.s.access(self.r,'same'),'A')
        self.assertEqual(self.s.access(self.b,'same'),'B')

    def test_role(self):
        with self.assertRaises(Denied): self.s.access(self.r,'x','bad')
        self.assertIsNone(self.s.access(self.a,'x'))

    def test_revocation(self):
        self.s.revoke(self.a)
        with self.assertRaises(Denied): self.s.access(self.a,'x')

    def test_unknown(self):
        with self.assertRaises(Denied): self.s.access('fake','x')

    def test_hash_storage(self):
        with self.s.tx() as c:
            keys = [r[0] for r in c.execute('SELECT digest FROM keys')]
        self.assertNotIn(self.a,keys)
        self.assertIn(self.s.digest(self.a),keys)

    def test_audit_rollback(self):
        self.s.access(self.a,'x','old')
        with self.s.tx() as c:
            c.execute("CREATE TRIGGER fail BEFORE INSERT ON audit BEGIN SELECT RAISE(ABORT,'failure'); END")
        with self.assertRaises(sqlite3.IntegrityError): self.s.access(self.a,'x','new')
        self.assertEqual(self.s.access(self.a,'x'),'old')

    def test_concurrent_audit(self):
        with ThreadPoolExecutor(max_workers=8) as pool:
            list(pool.map(lambda i:self.s.access(self.a,str(i),str(i)),range(20)))
        with self.s.tx() as c:
            self.assertEqual(c.execute('SELECT count(*) FROM audit').fetchone()[0],20)
            self.assertEqual(c.execute('SELECT count(*) FROM docs').fetchone()[0],20)

    def test_validation(self):
        with self.assertRaises(ValueError): self.s.access(self.a,'','x')
        with self.assertRaises(ValueError): self.s.issue('a','admin')
