# Design notes

1. Duplicate open claims: partial unique index and atomic conflict handling.
2. ERP retry: sequential in-memory timeout-after-creation simulation; real ERP must support durable idempotency.
3. UTC date search: half-open range and prepared parameters.
4. Monetary calculations: BigDecimal and explicit HALF_UP rounding (illustrative policy).
5. Inventory: ordered row locks, conditional debit, atomic credit and rollback. Negative control deliberately reproduces a deadlock; corrected path avoids it in tested workload only.

See docs/verification-results.md for historical evidence and limitations. No coverage percentage or dependency security certification is claimed.
