# Rules

Every rule reports a finding and makes the exit code 1. All checks are heuristics on the options file.

## SK060-R01

**What:** an option has no `maintenance` cost (options of kind `do-nothing` are exempt).
**Why:** maintenance is usually the largest part of a build option and a missing value understates its TCO.
**Fix:** add `maintenance`, or write `0` when it is truly nil.
**Caveat:** an explicit `0` is accepted without checking that it is plausible.

## SK060-R02

**What:** an option has no `exit_cost` (do-nothing is exempt).
**Why:** without an exit cost the lock-in of an option is invisible.
**Fix:** estimate the cost of leaving and add `exit_cost`.
**Caveat:** the exit cost is reported but not added to the TCO.

## SK060-R03

**What:** an assumption has no `source`.
**Why:** an assumption nobody can trace cannot be defended to finance.
**Fix:** add `source` (a document, a quote, a measurement).
**Caveat:** any non-blank text counts as a source.

## SK060-R04

**What:** the TCO gap between the two cheapest options is below `uncertainty_pct` percent of the cheapest TCO, or is zero.
**Why:** a difference inside the uncertainty does not justify a decision.
**Fix:** narrow the estimates or decide on other criteria.
**Caveat:** the uncertainty is a single percentage you provide (default 10).

## SK060-R05

**What:** a risk with severity `high` has no `mitigation`.
**Why:** an unmitigated high risk can invalidate the TCO.
**Fix:** describe a mitigation or lower the severity with a reason.
**Caveat:** severity is the author's judgement.

## SK060-R06

**What:** no option has kind `do-nothing`.
**Why:** the baseline is needed to show that acting beats waiting.
**Fix:** add an option of kind `do-nothing` with its recurring cost.
**Caveat:** detected by kind only, not by name.

## SK060-R07

**What:** `discount_rate` is absent.
**Why:** a 3-year TCO without a stated rate hides an assumption; 0 is applied.
**Fix:** add `discount_rate` (for example `0.08`), or `0` on purpose.
**Caveat:** the memo also marks the decision as not robust when its winner changes under the tested variations.
