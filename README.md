# build-vs-buy-decision

Compare build, buy and open-source options with 3-year TCO, risks and exit criteria from an options file, and write a decision memo. Arithmetic is deterministic with stated assumptions.

The tool is a Java 21 command line (`bvb`) with no dependencies, no network access and no environment reads. It never executes the analysed code.

## Install

```sh
mvn -q -DskipTests package
alias bvb='java -cp target/build-vs-buy-decision-0.1.0.jar io.github.trysac.build_vs_buy_decision.Cli'
```

The free lite skill in `skill/build-vs-buy-decision/` needs no build: `sh skill/build-vs-buy-decision/scripts/tco.sh options.yaml`.

## Use it in an agent

To use it in an agent, copy the folder `skill/build-vs-buy-decision/` to where it looks for skills (Claude Code: `~/.claude/skills/`), start a new session and ask for the task ("Do we build or buy this?") or call `/build-vs-buy-decision`.

## Usage

```sh
bvb tco <options.yaml> [--years 3] [--format json|md]
bvb sensitivity <options.yaml> --var <name> --pct N [--format json|md]
bvb memo <options.yaml> [--format json|md]
bvb rules [--format json|md]
```

Example run on the sample file in the test fixtures:

```sh
bvb tco src/test/resources/fixtures/clean.yaml --format md
```

```text
# TCO comparison

Years: 3 | Discount rate: 0.10

| Option | Kind | Upfront | Nominal | TCO | Exit cost |
|---|---|---|---|---|---|
| Build | build | 100000.00 | 190000.00 | 174605.56 | 30000.00 |
| Buy | buy | 20000.00 | 215000.00 | 181645.38 | 40000.00 |
| Do nothing | do-nothing | 0.00 | 270000.00 | 223816.68 | n/a |

Ranking: Build, Buy, Do nothing

No findings.
```

See `docs/usage.md` for the options file format and `docs/rules.md` for rules SK060-R01 to SK060-R07.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No findings |
| 1 | One or more findings |
| 2 | Usage error or invalid input |

## License

MIT
