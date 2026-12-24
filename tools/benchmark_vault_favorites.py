"""Matched SQLite planner probe. No private records or encrypted pages."""
import sqlite3
import statistics
import time
for n in (1000, 10000, 50000):
    db = sqlite3.connect(':memory:')
    db.executescript("""CREATE TABLE item(id TEXT PRIMARY KEY,state TEXT,mime TEXT,taken INTEGER,favorite INTEGER);
    CREATE INDEX global_date ON item(state,taken,id);""")
    db.executemany("INSERT INTO item VALUES(?,'ready','image/jpeg',?,?)",
                   ((str(i), i//8, int(i%100==0)) for i in range(n)))
    query = "SELECT * FROM item WHERE state='ready' AND mime!='album' AND favorite=1 ORDER BY taken DESC,id DESC LIMIT 49"
    before = db.execute(query).fetchall()
    for mode in ('base','partial'):
        if mode == 'partial':
            db.execute("CREATE INDEX favorites_date ON item(state,taken,id) WHERE favorite=1")
        assert db.execute(query).fetchall() == before
        samples = []
        for _ in range(51):
            t = time.perf_counter_ns()
            db.execute(query).fetchall()
            samples.append(time.perf_counter_ns()-t)
        print(n, mode, round(statistics.median(samples)/1000,1), 'us', db.execute('EXPLAIN QUERY PLAN '+query).fetchone()[3])
    db.close()
