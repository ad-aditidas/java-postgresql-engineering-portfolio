# Financial Integrity & Payment Regression Testing
Aditi Das | Enterprise Java / PostgreSQL portfolio

A standalone synthetic precision lab complemented by an anonymized professional case study. No employer code, production records, secrets, or client systems are included.

## Run the dependency-free Java demonstration
From this module directory (Java 17+):
```sh
java src/main/java/portfolio/finance/PrecisionAudit.java
```
The program fails with AssertionError if any expected result differs. See evidence/run-log.txt for the actual execution. The eight scenarios compare Math.round-based floating-point rounding against an illustrative decimal HALF_UP policy and compare different rounding stages. HALF_UP is not universally the correct business rule.

## Run the JUnit equivalents
With JDK 17+ and Maven installed, from this module:
```sh
mvn test
```
Eight JUnit tests were executed successfully on the author's Windows machine on 28 December 2026 using JDK 21.0.13 and Maven (`mvn clean test`). The compiler targeted Java release 17. Results: 8 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS; total build time 2.637 seconds. The standalone Java demonstration also passed all eight corresponding checks. They are equivalent scenarios, not 16 independent test cases. See [local JUnit verification](evidence/local-junit-verification-2026-12-28.md).

## Documentation
- [Historical case study](docs/payment-precision-case-study.md)
- [Planned JDBC investigation](docs/root-cause-investigation.md)
- [Proposed audit methodology](docs/audit-methodology.md)
- [Verified standalone execution log](evidence/run-log.txt)
- [Local Maven/JUnit verification (28 Dec 2026)](evidence/local-junit-verification-2026-12-28.md)

No PostgreSQL or JDBC version-pair comparison has been executed. The original migration's root cause cannot be confirmed from this demonstration.
