# Local financial integrity regression verification — 28 December 2026

Source: terminal output supplied by the portfolio author from their Windows machine. Standalone Java executed using Java 21.0.13; Maven compiler release 17. Tested feature commit `a352427735de4860b8e5eb13ad89c5a31a16a359` (merged in PR #1). This log is an excerpt of the author's local console output, not a GitHub Actions result or a new remote execution.

## Standalone Java

```text
Java 21.0.13
ID | Decimal input | Math.round | Decimal HALF_UP | Comparison
T01 | 1.005 | 1.00 | 1.01 | DIFFERENCE
T02 | 2.675 | 2.68 | 2.68 | MATCH
T03 | 100.005 | 100.01 | 100.01 | MATCH
T04 | 100.00499999999998 | 100.00 | 100.00 | MATCH
T05 | -1.125 | -1.12 | -1.13 | DIFFERENCE
T06 | 0.00 | 0.00 | 0.00 | MATCH
T07 | 100.0049 | staged=100.01 | direct=100.00 | DIFFERENCE
T08 | 3 x 100.005 | per-line=300.03 | aggregate=300.02 | DIFFERENCE
8/8 assertions passed. Synthetic standalone Java only; no database connection.
```

## Maven/JUnit

Command: `mvn clean test` from the financial-integrity-audit directory.

```text
[INFO] Running portfolio.finance.PrecisionAuditTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.057 s -- in portfolio.finance.PrecisionAuditTest
[INFO] Results:
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  2.637 s
[INFO] Finished at: 2026-12-28T14:20:27+05:30
```

The tests compare synthetic values under a sample rounding policy. The original migration cause remains unverified; PostgreSQL and JDBC integration tests have not been executed. Standalone and JUnit scenarios overlap and must not be double-counted.
