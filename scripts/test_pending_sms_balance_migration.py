"""Migration keeps existing drafts excluded and allows new drafts to opt in."""
import sqlite3
from pathlib import Path
source=Path('app/src/main/java/ir/kharjyar/app/data/db/KharjYarDatabase.kt').read_text()
statement='ALTER TABLE transactions ADD COLUMN affectsBalanceWhilePending INTEGER NOT NULL DEFAULT 0'
assert 'Migration(31, 32)' in source and statement in source
con=sqlite3.connect(':memory:')
con.execute('CREATE TABLE transactions(id INTEGER PRIMARY KEY, status INTEGER, amountRial INTEGER)')
con.execute('INSERT INTO transactions VALUES(1,0,100)')
con.execute(statement)
assert con.execute('SELECT affectsBalanceWhilePending FROM transactions WHERE id=1').fetchone()==(0,)
con.execute('INSERT INTO transactions(id,status,amountRial,affectsBalanceWhilePending) VALUES(2,0,200,1)')
assert con.execute('SELECT SUM(amountRial) FROM transactions WHERE status=0 AND affectsBalanceWhilePending=1').fetchone()==(200,)
print('pending SMS balance migration SQL: OK')

# Duplicate matching must not silently discard two equal purchases when their
# bank balance or transaction reference distinguishes them.
import re
source=Path('app/src/main/java/ir/kharjyar/app/data/db/Daos.kt').read_text()
query=re.search(r'@Query\("(SELECT \* FROM transactions WHERE deletedAt IS NULL AND accountId=:accountId.*?LIMIT 1)"\)',source).group(1)
con=sqlite3.connect(':memory:')
con.execute('CREATE TABLE transactions(id INTEGER PRIMARY KEY, deletedAt INTEGER, accountId INTEGER, amountRial INTEGER, direction INTEGER, occurredAt INTEGER, refNumber TEXT NOT NULL, balanceAfterRial INTEGER)')
con.execute("INSERT INTO transactions VALUES(1,NULL,1,100,1,1000,'ABC',900)")
def duplicate(ref='',balance=None):
    return con.execute(query,dict(accountId=1,amount=100,direction=1,at=1000,**{'from':0,'to':2000},ref=ref,balance=balance)).fetchone()
assert duplicate('ABC',900)[0]==1
assert duplicate('DEF',900) is None
assert duplicate('ABC',800) is None
assert duplicate('',None)[0]==1
print('SMS duplicate matching SQL: OK')
