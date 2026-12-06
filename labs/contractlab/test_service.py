import unittest
import tempfile
import threading
import http.client
import json
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from service import server

class ContractTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.http = server(Path(self.tmp.name)/'test.db', 0)
        self.thread = threading.Thread(target=self.http.serve_forever)
        self.thread.start()
    def tearDown(self):
        self.http.shutdown()
        self.http.server_close()
        self.thread.join()
        self.tmp.cleanup()
    def request(self, method='PUT', quantity=5, headers=None, path='/stock/a'):
        c = http.client.HTTPConnection('127.0.0.1', self.http.server_port, timeout=5)
        try:
            c.request(method, path, json.dumps({'quantity':quantity}) if method=='PUT' else None, headers or {})
            r=c.getresponse()
            return r.status, r.getheader('ETag'), json.loads(r.read())
        finally: c.close()
    def create(self):
        return self.request(headers={'If-None-Match':'*'})
    def test_create_read(self):
        self.assertEqual(self.create()[:2], (201,'"1"'))
        self.assertEqual(self.request('GET'), (200,'"1"',{'sku':'a','quantity':5}))
    def test_missing(self):
        self.assertEqual(self.request('GET')[0],404)
    def test_duplicate(self):
        self.create()
        self.assertEqual(self.create()[0],412)
    def test_update(self):
        self.create()
        self.assertEqual(self.request(quantity=9,headers={'If-Match':'"1"'})[:2],(200,'"2"'))
        self.assertEqual(self.request(headers={'If-Match':'"1"'})[0],412)
        self.assertEqual(self.request('GET')[2]['quantity'],9)
    def test_required(self):
        self.assertEqual(self.request()[0],428)
    def test_invalid(self):
        for q in (-1,True,1.5,10**10):
            self.assertEqual(self.request(quantity=q,headers={'If-None-Match':'*'})[0],400)
    def test_race(self):
        self.create()
        with ThreadPoolExecutor(max_workers=8) as pool:
            statuses=list(pool.map(lambda q:self.request(quantity=q,headers={'If-Match':'"1"'})[0],range(8)))
        self.assertEqual(sorted(statuses),[200]+[412]*7)
        self.assertEqual(self.request('GET')[1],'"2"')
