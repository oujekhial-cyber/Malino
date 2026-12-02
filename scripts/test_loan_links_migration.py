"""Exercise the additive Room migration against existing loan/payment rows."""
import sqlite3
from pathlib import Path

source = Path('app/src/main/java/ir/kharjyar/app/data/db/KharjYarDatabase.kt').read_text()
assert 'MIGRATION_30_31' in source and 'Migration(30, 31)' in source
con = sqlite3.connect(':memory:')
con.executescript('''
CREATE TABLE loans(id INTEGER PRIMARY KEY, title TEXT);
CREATE TABLE loan_installments(id INTEGER PRIMARY KEY, loanId INTEGER, paid INTEGER);
INSERT INTO loans VALUES (7, 'legacy');
INSERT INTO loan_installments VALUES (11, 7, 1);
''')
for table, column in [('loans', 'principalTransactionId'), ('loan_installments', 'paymentTransactionId')]:
    statement = f'ALTER TABLE {table} ADD COLUMN {column} INTEGER'
    assert statement in source
    con.execute(statement)
assert con.execute('SELECT id,title,principalTransactionId FROM loans').fetchone() == (7, 'legacy', None)
assert con.execute('SELECT id,loanId,paid,paymentTransactionId FROM loan_installments').fetchone() == (11, 7, 1, None)
print('loan links migration SQL: OK')
