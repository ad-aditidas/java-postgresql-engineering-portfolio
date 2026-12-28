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
Eight JUnit tests are supplied; Maven was unavailable in the preparation environment, so those tests have not been executed. The dependency-free Java run is the verified result.

## Documentation
- [Historical case study](docs/payment-precision-case-study.md)
- [Planned JDBC investigation](docs/root-cause-investigation.md)
- [Proposed audit methodology](docs/audit-methodology.md)
- [Verified execution log](evidence/run-log.txt)

No PostgreSQL or JDBC version-pair comparison has been executed. The original migration's root cause cannot be confirmed from this demonstration.
