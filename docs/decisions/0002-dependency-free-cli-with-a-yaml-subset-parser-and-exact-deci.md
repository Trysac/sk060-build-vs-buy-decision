# Dependency-free CLI with a YAML subset parser and exact decimal TCO

Status: accepted (generated, pending human review)

## Context

The build-vs-buy tool must give reproducible figures that finance can recompute, run without network or environment reads, and be validated offline. No runtime dependencies are allowed, and Java has no YAML parser in its standard library.

## Decision

Implement a small YAML-subset parser (mappings, lists, plain and quoted scalars, comments, with size, line and depth limits) and use BigDecimal for all arithmetic: the upfront cost is undiscounted, each yearly cost is divided by (1 + rate)^year and rounded half-up to cents, and exit cost is reported outside the TCO. Output order is fixed and the CLI reads only the given file, so repeated runs are byte-identical. Findings from rules SK060-R01 to SK060-R07 set exit code 1 and usage or input errors set exit code 2. The memo flags the decision as not robust when the TCO gap is below the stated uncertainty or the winner changes under a plus or minus uncertainty change of any cost variable.

## Consequences

There are no third-party dependencies and results are exact and reproducible. Files using YAML features beyond the subset (anchors, flow collections, tabs) are rejected with exit code 2. Rounding each year to cents can differ by a cent from a single end-of-horizon rounding, which is stated in every memo. The lite shell script uses floating-point awk and therefore only approximates the exact CLI figures.
