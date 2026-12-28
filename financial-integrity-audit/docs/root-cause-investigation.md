# Planned regression investigation
1. Confirm compatible exact PostgreSQL and driver patch versions and supported Java runtime; isolate legacy systems from public networks and production.
2. Use synthetic positive, negative, zero, half-cent and aggregation cases in test-only floating point and NUMERIC columns.
3. Compare setString and setDouble with appropriate explicit casts, record binding types and unsupported combinations.
4. Compare getString (including parsing) with getDouble; log raw double bits, text, expected decimal reference and actual result.
5. Control text/binary transfer where supported, extra_float_digits and prepare threshold. Vary only one factor at a time.
6. Record versions, settings, exact inputs, errors, rounding policy, results and reproducibility before asserting cause.
7. Independently assess decimal/integer representations, rounding level and reconciliation. Test recovery and repeatability.

Status: not executed against PostgreSQL. Original exact versions and data are unavailable.

Technical reference: PostgreSQL 12 release notes (https://www.postgresql.org/docs/12/release-12.html), PostgreSQL 14 numeric types (https://www.postgresql.org/docs/14/datatype-numeric.html), pgJDBC query documentation (https://jdbc.postgresql.org/documentation/query/).
