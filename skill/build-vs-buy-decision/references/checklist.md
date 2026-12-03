# Options file checklist

- [ ] Requirements and constraints are written down and agreed.
- [ ] At least one option of each relevant kind: build, buy, open-source.
- [ ] An option of kind `do-nothing` with its recurring cost (SK060-R06).
- [ ] Every non-do-nothing option has `upfront`, `recurring`, `maintenance` and `exit_cost` (SK060-R01, SK060-R02).
- [ ] `discount_rate` is stated, even if `0` (SK060-R07).
- [ ] Every assumption has a `source` (SK060-R03).
- [ ] Every high risk has a `mitigation` (SK060-R05).
- [ ] `uncertainty_pct` reflects how rough the estimates are (SK060-R04).

Example layout:

```yaml
discount_rate: 0.08
options:
  - name: Build
    kind: build
    upfront: 100000
    maintenance: 20000
    exit_cost: 30000
  - name: Do nothing
    kind: do-nothing
    recurring: 90000
```
