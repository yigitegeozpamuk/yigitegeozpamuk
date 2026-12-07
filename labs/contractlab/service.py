"""Versioned inventory API, standard library only."""
import json
import sqlite3
from contextlib import closing
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


def server(db, port=8080, host="127.0.0.1"):
    with closing(sqlite3.connect(db)) as c, c:
        c.execute('CREATE TABLE IF NOT EXISTS stock (sku TEXT PRIMARY KEY, quantity INTEGER NOT NULL CHECK(quantity >= 0), version INTEGER NOT NULL)')
    class Handler(BaseHTTPRequestHandler):
        def reply(self, status, data, version=None):
            body = json.dumps(data).encode()
            self.send_response(status)
            self.send_header('Content-Type', 'application/json')
            self.send_header('Content-Length', str(len(body)))
            if version is not None:
                self.send_header('ETag', f'"{version}"')
            self.end_headers()
            self.wfile.write(body)

        def sku(self):
            import re
            match = re.fullmatch(r'/stock/([A-Za-z0-9_-]{1,64})', self.path)
            return match.group(1) if match else None

        def do_GET(self):
            if self.path == "/health/live":
                return self.reply(200, {"status": "alive"})
            if self.path == "/health/ready":
                try:
                    with closing(sqlite3.connect(db, timeout=1)) as c:
                        c.execute("SELECT version FROM stock LIMIT 1").fetchall()
                except sqlite3.Error:
                    return self.reply(503, {"status": "unavailable"})
                return self.reply(200, {"status": "ready"})
            sku = self.sku()
            with closing(sqlite3.connect(db)) as c:
                row = c.execute('SELECT quantity, version FROM stock WHERE sku=?', (sku,)).fetchone()
            if row is None:
                return self.reply(404, {'error': 'not found'})
            self.reply(200, {'sku': sku, 'quantity': row[0]}, row[1])

        def do_PUT(self):
            sku = self.sku()
            if not sku:
                return self.reply(404, {'error': 'not found'})
            try:
                size = int(self.headers.get('Content-Length', '0'))
                if not 0 < size <= 4096:
                    return self.reply(400, {'error': 'invalid length'})
                data = json.loads(self.rfile.read(size))
                quantity = data['quantity']
                if type(quantity) is not int or not 0 <= quantity <= 10**9:
                    raise ValueError()
            except (ValueError, KeyError, TypeError, UnicodeError):
                return self.reply(400, {'error': 'invalid quantity'})
            expected = self.headers.get('If-Match')
            create = self.headers.get('If-None-Match') == '*'
            if (expected is None) == (not create):
                return self.reply(428, {'error': 'provide exactly one precondition'})
            with closing(sqlite3.connect(db)) as c, c:
                c.execute('BEGIN IMMEDIATE')
                row = c.execute('SELECT version FROM stock WHERE sku=?', (sku,)).fetchone()
                if create and row is None:
                    version, status = 1, 201
                    c.execute('INSERT INTO stock VALUES (?, ?, ?)', (sku, quantity, version))
                elif not create and row and expected == f'"{row[0]}"':
                    version, status = row[0]+1, 200
                    c.execute('UPDATE stock SET quantity=?, version=? WHERE sku=?', (quantity, version, sku))
                else:
                    version, status = None, 412
            self.reply(status, {'sku': sku, 'quantity': quantity} if version else {'error': 'precondition failed'}, version)
    return ThreadingHTTPServer((host, port), Handler)


if __name__ == '__main__':
    import argparse
    p = argparse.ArgumentParser()
    p.add_argument('--db', default='inventory.db')
    p.add_argument('--port', type=int, default=8080)
    p.add_argument("--host", default="127.0.0.1")
    args = p.parse_args()
    with server(args.db, args.port, args.host) as http:
        http.serve_forever()
