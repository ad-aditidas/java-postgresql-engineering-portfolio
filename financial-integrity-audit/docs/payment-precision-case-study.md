# Anonymized professional case study
A previous enterprise application migration moved PostgreSQL 9.x to 14 and the JDBC driver from 9.x to 42.x. Payment discrepancies typically amounted to one or two minor currency units. The floating-point column was FLOAT or DOUBLE PRECISION; the precise declaration is not retained.

Recalled correction: Java JDBC writes changed from setString() to setDouble(); reads from getString() to getDouble(). Java Math.round() was involved; no SQL rounding was added. The issue was corrected. Exact patch versions, original code, datasets, calculation expression, causal chain and quantified impact are not available.

Typed access avoids explicit application string conversions, but does not guarantee exact decimal calculations. This is historical recollection, distinct from the executed synthetic lab. Decimal types and an explicit rounding policy are prospective controls, not claims about the historical correction.
