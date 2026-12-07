import sqlite3
import unittest
from test_service import ContractTests


class OperationsTests(unittest.TestCase):
    setUp = ContractTests.setUp
    tearDown = ContractTests.tearDown
    request = ContractTests.request

    def test_health(self):
        self.assertEqual(self.request('GET', path='/health/live'), (200, None, {'status': 'alive'}))
        self.assertEqual(self.request('GET', path='/health/ready'), (200, None, {'status': 'ready'}))

    def test_schema_failure(self):
        with sqlite3.connect(self.tmp.name + '/test.db') as db:
            db.execute('DROP TABLE stock')
        self.assertEqual(self.request('GET', path='/health/ready')[0], 503)
        self.assertEqual(self.request('GET', path='/health/live')[0], 200)

del ContractTests
