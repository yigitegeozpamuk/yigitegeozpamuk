"""Tenant-scoped document access with transactional audit; educational lab."""
import hashlib
import secrets
import sqlite3
from contextlib import contextmanager, closing


class Denied(Exception):
    pass


class Store:
    def __init__(self, path):
        self.path = path
        with self.tx() as c:
            for sql in (
                'CREATE TABLE IF NOT EXISTS keys (digest TEXT PRIMARY KEY, tenant TEXT NOT NULL, role TEXT NOT NULL CHECK(role IN (\'reader\',\'writer\'))) ',
                'CREATE TABLE IF NOT EXISTS docs (tenant TEXT, name TEXT, body TEXT NOT NULL, PRIMARY KEY(tenant,name))',
                'CREATE TABLE IF NOT EXISTS audit (id INTEGER PRIMARY KEY, tenant TEXT NOT NULL, action TEXT NOT NULL, name TEXT NOT NULL)'):
                c.execute(sql)

    @contextmanager
    def tx(self):
        with closing(sqlite3.connect(self.path, timeout=5)) as c, c:
            c.execute('BEGIN IMMEDIATE')
            yield c

    @staticmethod
    def digest(token):
        return hashlib.sha256(token.encode()).hexdigest()

    def issue(self, tenant, role):
        # Trusted operator only; never expose as an unauthenticated endpoint.
        if not tenant or role not in ('reader', 'writer'):
            raise ValueError('invalid tenant or role')
        token = secrets.token_urlsafe(32)
        with self.tx() as c:
            c.execute('INSERT INTO keys VALUES (?,?,?)', (self.digest(token), tenant, role))
        return token

    def revoke(self, token):
        with self.tx() as c:
            c.execute('DELETE FROM keys WHERE digest=?', (self.digest(token),))

    def access(self, token, name, body=None):
        if not isinstance(name, str) or not 1 <= len(name) <= 128:
            raise ValueError('invalid name')
        if body is not None and (not isinstance(body, str) or len(body) > 65536):
            raise ValueError('invalid body')
        with self.tx() as c:
            principal = c.execute('SELECT tenant,role FROM keys WHERE digest=?', (self.digest(token),)).fetchone()
            if principal is None:
                raise Denied('invalid credential')
            tenant, role = principal
            if body is not None:
                if role != 'writer':
                    raise Denied('write forbidden')
                c.execute('INSERT INTO docs VALUES (?,?,?) ON CONFLICT(tenant,name) DO UPDATE SET body=excluded.body', (tenant,name,body))
                c.execute('INSERT INTO audit(tenant,action,name) VALUES (?,\'write\',?)', (tenant,name))
                return body
            row = c.execute('SELECT body FROM docs WHERE tenant=? AND name=?', (tenant,name)).fetchone()
            return row[0] if row else None


if __name__ == '__main__':
    import tempfile
    from pathlib import Path
    with tempfile.TemporaryDirectory() as tmp:
        s = Store(Path(tmp)/'demo.db')
        writer = s.issue('demo','writer')
        reader = s.issue('demo','reader')
        s.access(writer,'example','hello')
        print(s.access(reader,'example'))
