
# Java & PostgreSQL Engineering Portfolio


[![Java](https://img.shields.io/badge/Java-Release%208%20%2B%2017-orange)](https://docs.oracle.com/javase/8/docs/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-blue)](https://www.postgresql.org/docs/17/)
[![Maven](https://img.shields.io/badge/Build-Maven-red)](https://maven.apache.org/guides/)
[![JUnit](https://img.shields.io/badge/JUnit-5-green)](https://junit.org/junit5/docs/current/user-guide/)
[![JUnit tests](https://img.shields.io/badge/JUnit%20tests-26%20passed-brightgreen)](docs/verification-results.md)

## Overview

A practical software engineering portfolio demonstrating
Java backend development, complex debugging, concurrency
control, transaction management, database performance
optimization and automated testing.

The project contains five engineering case studies based
on synthetic enterprise application scenarios.

## Verified Engineering Achievements

| Metric | Verified Result |
|---|---:|
| Original engineering regression tests (26 Nov 2026) | 18/18 passed |
| Financial integrity module JUnit tests (28 Dec 2026) | 8/8 passed |
| Combined verified JUnit tests across two separate runs | 26/26 passed |
| Test failures, errors and skips across those runs | 0 |
| Repeated claim requests | 3,600 |
| Duplicate claims prevented | 2,550 |
| Repeated bidirectional inventory transfers | 1,000 |
| Deadlocks observed in corrected repeated tests | 0 |
| SQL benchmark dataset | 1,000,000 records |
| Final observed SQL speedup | 196.90x |
| Query execution time reduction | 99.49% |
| Database buffer access reduction | 99.70% |

All results were obtained in controlled local test environments and are not production performance guarantees. The original 18-test baseline and the new eight-test module were verified in separate runs, not a single 26-test Maven build. The new module's eight standalone Java assertions cover equivalent scenarios and are not counted again.

## Engineering Case Studies

| Case | Engineering Challenge | Solution |
|---|---|---|
| 1 | Concurrent duplicate claim creation | Partial unique index and atomic conflict handling |
| 2 | Duplicate ERP requests after timeout | Idempotency key and simulated retry handling |
| 3 | Inefficient date-based SQL queries | Index-friendly UTC timestamp range |
| 4 | Monetary calculation precision | BigDecimal and explicit rounding |
| 5 | Inventory transaction consistency | Ordered row locks, conditional updates and rollback |

### Financial Integrity & Payment Regression Testing (standalone extension)

The [financial integrity audit module](financial-integrity-audit/README.md) contains an anonymized PostgreSQL/JDBC migration case study, a synthetic precision lab, JUnit equivalents and a proposed migration investigation matrix. Eight standalone Java assertions and eight corresponding Maven/JUnit tests passed locally on Java 21.0.13 on 28 December 2026. The Maven build completed in 2.637 seconds. [Execution evidence](financial-integrity-audit/evidence/local-junit-verification-2026-12-28.md). PostgreSQL/JDBC version-pair tests remain unexecuted. This module is independently runnable and does not change the existing 18-test baseline or require the original test database.

### Advanced Transaction Scenarios

- Concurrent inventory transfers
- Insufficient stock handling
- Invalid destination handling
- Deadlock reproduction using SQLSTATE 40P01
- Deadlock prevention through consistent lock ordering
- Forced credit failure using SQLSTATE 23514
- Transaction rollback and recovery verification

## SQL Performance Benchmark

The original and optimized queries were evaluated
against one million synthetic PostgreSQL records.

Both queries were measured with the timestamp index
present, using two warm-up rounds and ten measured
executions per query.

| Metric | Original | Optimized |
|---|---:|---:|
| Average execution time | 40.6002 ms | 0.2062 ms |
| Median execution time | 39.1965 ms | 0.1875 ms |
| Shared buffer accesses | 5,406 | 16 |
| Returned records | 1,440 | 1,440 |
| Missing or additional records | 0 | 0 |

The final benchmark demonstrated approximately 197x
average speedup under local warmed-cache conditions.

Functional equivalence was verified using EXCEPT
in both directions for the tested UTC date.

## Technology Stack

- Java (original module compiled with release 8; financial integrity extension compiled with release 17; both using JDK 21)
- JDBC
- PostgreSQL 17
- Apache Maven
- JUnit 5
- Docker
- SQL and PL/pgSQL

## Project Structure

```text
.
|-- README.md
|-- pom.xml
|-- .gitignore
|-- docs/
|   |-- technical-design.md
|   |-- verification-results.md
|   |-- Java_PostgreSQL_Technical_Portfolio_Final.pdf
|   `-- Verification_Results_Final.pdf
|-- sql/
|   `-- performance-benchmark.sql
|-- financial-integrity-audit/
|   |-- README.md
|   |-- pom.xml
|   |-- docs/
|   |-- evidence/
|   `-- src/
`-- src/
    |-- main/java/
    |   |-- Cases.java
    |   `-- Smoke.java
    `-- test/java/
        |-- CasesTest.java
        |-- ConcurrencyTest.java
        |-- InventoryConcurrencyTest.java
        |-- DeadlockTest.java
        |-- DeadlockPreventionTest.java
        `-- TransactionRollbackTest.java
```

## Prerequisites

- JDK 21
- Maven 3.9+
- Docker
- PostgreSQL 17 Docker image

## Setup and Execution

**WARNING:** The tests drop and recreate database tables.
Use only a dedicated disposable test database.
Never execute these tests against a production database.
Do not run multiple Maven test processes concurrently.

### 1. Create the test database

```powershell
docker run --name portfolio-final-db -e POSTGRES_DB=portfolio_test -e POSTGRES_USER=portfolio_test -e POSTGRES_PASSWORD=local_test_only -p 127.0.0.1:55432:5432 -d postgres:17
```

The credentials above are intentionally defined for
local disposable testing only.

If an existing portfolio test container occupies port
55432, stop that container first. If portfolio-final-db
already exists, inspect it and reuse it only if it is
the dedicated disposable test database.

### 2. Verify database readiness

```powershell
docker exec portfolio-final-db pg_isready -U portfolio_test -d portfolio_test
```

Wait until PostgreSQL reports accepting connections.

### 3. Execute the automated tests

```powershell
mvn clean test
```

Expected result:

```text
Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The final regression was successfully executed on
26 November 2026, with a build duration of 11.346 seconds.

The Maven configuration sets UTC and disposable
database credentials for the test process.

The database connection guard restricts the expected
local URL and username. It does not replace the need
for a dedicated disposable database.

### 4. Execute the SQL benchmark

From the project directory, using PowerShell:

```powershell
Get-Content -Raw sql/performance-benchmark.sql | docker exec -i portfolio-final-db psql -U portfolio_test -d portfolio_test -v ON_ERROR_STOP=1
```

The benchmark script creates a dedicated benchmark
table and removes it after successful completion.

If execution is interrupted, inspect the benchmark
table before removing it in the disposable database.

Execution times may vary depending on hardware,
database configuration, caching and query planning.

### 5. Execute the standalone financial integrity module

From the repository root (JDK 21 and Maven; no database required):

```powershell
mvn -f financial-integrity-audit/pom.xml clean test
```

Expected result: 8 tests, 0 failures, 0 errors, 0 skipped. This is separate from the original 18-test build.

## Technical Documentation

- [Technical Engineering Portfolio](docs/Java_PostgreSQL_Technical_Portfolio_Final.pdf)
- [Verification Results Report](docs/Verification_Results_Final.pdf)
- [Technical Design](docs/technical-design.md)
- [Detailed Verification Results](docs/verification-results.md)
- [Financial Integrity Module — Local JUnit Verification](financial-integrity-audit/evidence/local-junit-verification-2026-12-28.md)

## Engineering Practices Demonstrated

- Root cause analysis
- Defensive programming
- JDBC resource management
- Prepared statements
- Database constraint enforcement
- Idempotency
- Transaction atomicity
- Concurrency control
- Deadlock investigation
- SQL execution plan analysis
- Automated regression testing
- Reproducible performance benchmarking

## Scope and Limitations

- This is a technical demonstration, not a production
  application.
- Java release 8 compilation has been verified using
  JDK 21; actual Java 8 runtime execution has not
  been tested.
- ERP integration uses a sequential in-memory
  simulation. Production implementations require
  durable idempotency support.
- Monetary rounding follows an illustrative policy.
- Deadlock prevention has been verified only for
  the tested workloads.
- No production-scale load testing, dependency
  vulnerability audit or code coverage measurement
  is claimed.

## Author

Aditi Das

IT professional with over 15 years of enterprise
software development experience, specializing in
Java, PostgreSQL, complex debugging, enterprise
integrations and production troubleshooting.

## Transparency and Confidentiality

This is an original synthetic, AI-assisted technical
portfolio, reviewed and executed locally by the
portfolio author.

No proprietary former employer code, confidential
client information or production data is included.
