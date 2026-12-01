import sqlite3
from contextlib import closing

class Ledger:
    def __init__(self, path):
        self.path = path
        with closing(self.connect()) as db, db:
            db.executescript('''CREATE TABLE IF NOT EXISTS accounts(id TEXT PRIMARY KEY, balance INTEGER NOT NULL CHECK(balance >= 0));
            CREATE TABLE IF NOT EXISTS transfers(id TEXT PRIMARY KEY, source TEXT NOT NULL REFERENCES accounts(id), destination TEXT NOT NULL REFERENCES accounts(id), amount INTEGER NOT NULL CHECK(amount > 0), CHECK(source != destination));''')

    def connect(self):
        db = sqlite3.connect(self.path, timeout=10)
        db.execute('PRAGMA foreign_keys=ON')
        return db

    def create_account(self, account, opening=0):
        if type(opening) is not int or not 0 <= opening <= 10**15:
            raise ValueError('invalid opening balance')
        with closing(self.connect()) as db, db:
            db.execute('INSERT INTO accounts VALUES (?,?)', (account, opening))

    def transfer(self, key, source, destination, amount):
        if not key or source == destination or type(amount) is not int or not 0 < amount <= 10**15:
            raise ValueError('invalid transfer')
        with closing(self.connect()) as db, db:
            db.execute('BEGIN IMMEDIATE')
            old = db.execute('SELECT source,destination,amount FROM transfers WHERE id=?',(key,)).fetchone()
            if old is not None:
                if old != (source,destination,amount):
                    raise ValueError('idempotency conflict')
                return False
            if db.execute('UPDATE accounts SET balance=balance-? WHERE id=? AND balance>=?',(amount,source,amount)).rowcount != 1:
                raise ValueError('unknown source or insufficient funds')
            if db.execute('UPDATE accounts SET balance=balance+? WHERE id=? AND balance<=?',(amount,destination,10**15-amount)).rowcount != 1:
                raise ValueError('unknown destination or balance limit')
            db.execute('INSERT INTO transfers VALUES (?,?,?,?)',(key,source,destination,amount))
            return True

    def balances(self):
        with closing(self.connect()) as db:
            return dict(db.execute('SELECT id,balance FROM accounts'))

    def journal(self):
        with closing(self.connect()) as db:
            return [(key,account,delta) for key,s,d,a in db.execute('SELECT id,source,destination,amount FROM transfers ORDER BY id') for account,delta in ((s,-a),(d,a))]
