# Usage

The command is `bvb`. Build it with `mvn -q -DskipTests package` and run the jar with the class `io.github.trysac.build_vs_buy_decision.Cli`.

## Commands

| Command | Purpose |
|---|---|
| `bvb tco <options.yaml> [--years N] [--format json\|md]` | 3-year TCO per option (default format json), ranking and findings |
| `bvb sensitivity <options.yaml> --var NAME --pct N [--years N] [--format json\|md]` | Re-computes TCO with the variable changed by minus and plus N percent |
| `bvb memo <options.yaml> [--years N] [--format json\|md]` | Decision memo (default format md) with every assumption, risks, exit criteria and robustness |
| `bvb rules [--format json\|md]` | Lists the rules |

`--years` accepts 1 to 30 (default 3). `--pct` is above 0 and at most 100.

## Sensitivity variables

`upfront`, `recurring`, `maintenance` and `discount_rate` change every option. Prefix an option name and a colon (`Buy:recurring`) to change one option. The memo tests each variable by the file's `uncertainty_pct`.

## Options file

A YAML subset: mappings, lists, plain or quoted scalars and `#` comments. Anchors, tags, flow collections other than `[]` and `{}`, and tabs are rejected.

```yaml
discount_rate: 0.10        # 0 to 1; absent triggers SK060-R07
uncertainty_pct: 3         # default 10
assumptions:
  - text: Team of three engineers
    source: Staffing plan 2025
options:
  - name: Build
    kind: build            # build, buy, open-source or do-nothing
    upfront: 100000        # paid in year 0
    recurring: 10000       # paid each year
    maintenance: 20000     # paid each year
    exit_cost: 30000       # reported separately
    exit_criteria: Migrate when maintenance exceeds 30000 per year
    risks:
      - name: Schedule slip
        severity: high     # low, medium or high
        mitigation: Phased delivery
```

Numbers are non-negative decimals (no signs, no exponents, at most 20 characters). The file is limited to 1 MiB and 20000 lines, nesting to 16 levels and options to 50.

## Arithmetic

All amounts are exact decimals. The upfront cost is paid in year 0 and not discounted. Recurring plus maintenance cost is paid at the end of each year and divided by (1 + rate) to the power of the year, each yearly value rounded half-up to cents. Exit cost is not part of the TCO. Without a discount rate, 0 is applied.

## Output

JSON has `tco[]`, `ranking`, `findings[]`; `sensitivity` and `memo` add `sensitivity[]` and `robust`; `memo` adds `assumptions`. Output is stable and byte-identical for the same input.

## Exit codes

0 no findings, 1 findings, 2 usage error or invalid input (message on standard error as `error[code]: message`; codes `usage`, `invalid_yaml`, `invalid_options`, `input_too_large`, `io`).
