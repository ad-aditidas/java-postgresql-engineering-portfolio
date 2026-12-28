# Verification evidence — 26 November 2026

Historical local run of uploaded original source: JDK 21, PostgreSQL 17, Maven, Java release 8. Six Surefire XML reports inspected: CasesTest 5, ConcurrencyTest 5, InventoryConcurrencyTest 5, DeadlockTest 1, DeadlockPreventionTest 1, TransactionRollbackTest 1; total 18, zero failures/errors/skips. Build 20.463 s (user log).

Repeated claims: 3,600 requests, 1,050 created, 2,550 duplicates prevented. Repeated corrected transfers: 1,000/1,000 success, 20 workers per run, zero observed deadlocks, total stock 2,000 per run. Forced credit failure SQLSTATE 23514 restored 100/95, subsequent valid transfer 95/100.

SQL: one million synthetic rows, two warm-ups, ten measured runs per query, alternating order. Original average 40.501 ms, optimized 0.186 ms, reported speedup 218.10x, reduction 99.54%; buffers 5,406 vs 16, all shared hits. Both queries returned 1,440 identical rows for the tested UTC date (EXCEPT both ways zero). Local warmed-cache measurements, not production guarantees.

Final packaging changes: removed obsolete commented transfer, added local database guard, disabled parallel JUnit execution, renamed misleading test, tightened expected rejection checks. No change to core transfer algorithm. Final Maven regression and standalone SQL script passed on the user's laptop. No vulnerability audit performed.

## Final release evidence
18 tests passed, zero failures/errors/skips; build 11.346 s, 26 November 2026 16:48:11 IST. Final SQL: 1,000,000 rows; 1,440 identical matches; zero missing/extra; 10 runs per query; mean 40.6002 vs 0.2062 ms; median 39.1965 vs 0.1875 ms; 196.90x speedup, 99.49% time reduction; 5406 vs 16 shared hits, zero shared reads.


## Financial integrity extension — 28 December 2026

The author executed the new module locally on Windows using Java 21.0.13. Maven compiled the module with release 17 and ran eight JUnit tests: zero failures, errors or skips; BUILD SUCCESS, total 2.637 s. Eight equivalent standalone Java assertions passed as well. See [local execution evidence](../financial-integrity-audit/evidence/local-junit-verification-2026-12-28.md). Across the original 18-test run (26 November) and this independent eight-test run (28 December), 26 distinct JUnit tests passed. No combined 26-test build or PostgreSQL/JDBC version-pair test has been performed. Original benchmark results and historical verification PDFs are unchanged.
