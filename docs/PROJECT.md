# Project record

## Objective

Compare build, buy and open-source options with 3-year TCO, risks and exit criteria from an options file, and write a decision memo. Arithmetic is deterministic with stated assumptions

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 485070 / 141163 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.0609 |

## Factory run sk060 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4692 | 126928 | 0 | 8412 | 0.6398 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 14 | 2422 | 21991 | 171436 | 0.1837 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 14 | 2374 | 11867 | 126545 | 0.1253 |
| 2026-12-03 | audit | claude-sonnet-5-5 | no | 12 | 3067 | 24374 | 134944 | 0.1051 |
| 2026-12-03 | docs | claude-haiku-5-5 | no | 39001 | 6372 | 0 | 0 | 0.0071 |

Total: $1.0609. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
