#!/bin/sh
# tco.sh: 3-year TCO and rule checks (SK060-R01, R02, R06, R07) for an options file.
# Usage: sh tco.sh options.yaml [years]
# Arithmetic uses awk doubles rounded to cents; the Java CLI is exact.
# Exit: 0 no findings, 1 findings, 2 usage error.
if [ "$#" -lt 1 ] || [ "$#" -gt 2 ]; then
  echo "usage: tco.sh options.yaml [years]" >&2
  exit 2
fi
file=$1
years=${2:-3}
if [ ! -r "$file" ]; then
  echo "tco.sh: cannot read $file" >&2
  exit 2
fi
case "$years" in
  ''|*[!0-9]*)
    echo "tco.sh: years must be a whole number" >&2
    exit 2
    ;;
esac
awk -v file="$file" -v years="$years" '
function trim(s) {
  sub(/^[ \t]+/, "", s)
  sub(/[ \t\r]+$/, "", s)
  return s
}
function val(s) {
  sub(/^[^:]*:/, "", s)
  s = trim(s)
  gsub(/^"|"$/, "", s)
  return s
}
function report(line, rule, msg) {
  printf "%s:%d: %s %s\n", file, line, rule, msg
  found = 1
}
function flush(   t, f, annual, total, nominal) {
  if (name == "") return
  annual = rec + mai
  total = up
  nominal = up
  f = 1
  for (t = 1; t <= years; t++) {
    f = f * (1 + rate)
    total = total + int(annual / f * 100 + 0.5) / 100
    nominal = nominal + annual
  }
  printf "tco %s %.2f nominal %.2f\n", name, total, nominal
  if (kind == "do-nothing") {
    nothing = 1
  } else {
    if (!hasmai) report(optline, "SK060-R01", "option " name " has no maintenance cost")
    if (!hasexit) report(optline, "SK060-R02", "option " name " has no exit cost")
  }
  count++
  name = ""; kind = ""; up = 0; rec = 0; mai = 0; hasmai = 0; hasexit = 0
}
{
  line = $0
  sub(/[ \t]*#.*/, "", line)
  t = trim(line)
  if (t == "") next
  match(line, /^ */)
  ind = RLENGTH
  if (t ~ /^discount_rate:/) { rate = val(t) + 0; hasrate = 1; next }
  if (t ~ /^options:/) { inopts = 1; next }
  if (!inopts) next
  if (t ~ /^- name:/) {
    if (optind == "") optind = ind
    if (ind == optind) { flush(); name = val(t); optline = NR }
    next
  }
  if (t ~ /^kind:/) kind = val(t)
  else if (t ~ /^upfront:/) up = val(t) + 0
  else if (t ~ /^recurring:/) rec = val(t) + 0
  else if (t ~ /^maintenance:/) { mai = val(t) + 0; hasmai = 1 }
  else if (t ~ /^exit_cost:/) hasexit = 1
}
END {
  flush()
  if (count == 0) {
    print "tco.sh: no options found" > "/dev/stderr"
    exit 2
  }
  if (!nothing) report(1, "SK060-R06", "no do-nothing option")
  if (!hasrate) report(1, "SK060-R07", "discount rate missing")
  exit (found ? 1 : 0)
}
' "$file"
