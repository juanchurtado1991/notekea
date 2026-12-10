#!/bin/bash
# check.sh <label> <branch> [exams]
#
# The E4B pool of a branch as it stands when the check starts, never a commit picked when it was queued: a queue of
# checks then never spends hours on a commit a later push left behind. It fetches origin, measures the branch's tip
# with measure.sh and prints `== <label> <commit> <right>/<tasks> <percent>`.
#   exams   only the first of the pool's ten (BlindPool.sampleOf): 3 or 4 tell a bad change in half an hour; the
#           whole pool, the default, is for the commit that is merged.
# The model's replies are kept in $NOTEKEA_REPLIES (default <runs>/replies), so a check asks the model only what the
# branch changes: compare a branch only with main checked on the same machine and the same folder. NOTEKEA_SEED picks
# the ten (default 10), NOTEKEA_BASE=<label of main's check> prints main on the same exams after the branch. It
# switches this checkout to the tip: run it from a checkout with nothing to keep.
set -u
label=${1:?label}; branch=${2:?branch}; exams=${3:-10}
repo=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
runs=${NOTEKEA_RUNS:-$HOME/.cache/notekea-loop-runs}
export NOTEKEA_REPLIES=${NOTEKEA_REPLIES:-$runs/replies} NOTEKEA_POOL_EXAMS=$exams

# Checks wait for one another, so one never switches the checkout another is still measuring (measure.sh's own lock
# is taken only after the switch, and any branch's measure.sh takes it).
mkdir -p "$runs" || exit 1
exec 8>"$runs/.check-lock" || exit 1
flock 8 || exit 1

cd "$repo" || exit 1
git fetch -q origin || exit 1
tip=$(git rev-parse --short "origin/$branch") || exit 1
git checkout -q --detach "$tip" || exit 1
rm -rf "${NOTEKEA_MEASURE:-$repo/../notekea-measure}/app/build/kotlin"

rm -f "$runs/$label"/pool-*-compact.md
scripts/loop-eval/measure.sh "$label" pool compact "${NOTEKEA_SEED:-10}" > "$runs/$label.log" 2>&1
# A busy lock or a failed build leaves no report: say so instead of printing nothing.
compgen -G "$runs/$label/pool-*-compact.md" > /dev/null || { echo "== $label $tip failed: $runs/$label.log"; exit 1; }
# Right answers over tasks of the given label's reports, only of the exams both this check and the base measured.
count() {
  for f in "$runs/$label"/pool-*-compact.md; do
    base=${NOTEKEA_BASE:+$runs/$NOTEKEA_BASE/${f##*/}}
    [ -z "$base" ] || [ -f "$base" ] && grep -ho "[0-9]* of [0-9]* right" "$runs/$1/${f##*/}"
  done |
    awk -v l="$1" -v c="$2" '{a+=$1; b+=$3} END {if (b) printf "== %s %s %d/%d %.2f%%\n", l, c, a, b, 100*a/b}'
}
count "$label" "$tip"
[ -n "${NOTEKEA_BASE:-}" ] && count "$NOTEKEA_BASE" "$(tail -n 1 "$runs/$NOTEKEA_BASE/commit.txt" | awk '{print $NF}')"
