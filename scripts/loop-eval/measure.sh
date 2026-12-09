#!/bin/bash
# measure.sh <label> <frame|webneed|tuned|dev|pool|reference|sealed|cards|kinds|judge|web|webjudge> <size> [seed]
#
# Measures the loop with a real model and copies the reports to $NOTEKEA_RUNS/<label> (docs/loop-goal-plan.md).
#   frame   the frame alone on the tuned and development tasks (FrameEvalChatModelTest), minutes
#   webneed whether the router says a request needs the web, on ten exams of the chat's pool and ten of the web's
#           picked by <seed> (WebNeedEvalChatModelTest), minutes
#   tuned   the 259 tuned tasks and the fresh vault ("the one loop is measured*"), about 40 minutes
#   dev     the nine exams retired from the blind set ("blind exams*"), about 35 minutes
#   pool    ten unsealed exams of the blind pool, picked by <seed>, about 40 minutes
#   kinds   the maker's word on what a card asks against the developer's reviews (CardKindsChatModelTest), minutes
#   judge   the cards of a cards run (NOTEKEA_CARDS=<its .tsv>) judged by the size given, the 12B, and their cover
#   reference  the 40 unsealed exams, once, to compare every round with: about 3 hours the 4B, 4 hours the 9B
#   sealed  the ten sealed exams: once, for the final number, and only with NOTEKEA_FINAL=yes
#   web     ten unsealed web exams picked by <seed> (docs/eval-web-blind.md); the pages kept in $NOTEKEA_WEB_PAGES
#           (default <runs>/web-pages), read only from there with NOTEKEA_WEB_REPLAY=true; NOTEKEA_WEB_EXAMS=<id,id>
#           measures those exams instead of a seed's sample
#   webjudge  the where-to-buy answers of a web run (NOTEKEA_SHOPS=<its folder>) that named another shop, judged by
#           the size given, the 12B, on the pages they cite
#   cards   the study cards of the dev vaults and the long notes (CardsEvalChatModelTest, docs/gemma-plan.md section 8)
#
# It measures the commit of this checkout in the worktree $NOTEKEA_MEASURE (default ../notekea-measure), because the
# evaluation reads the vaults from git HEAD: what is not committed is not measured. Never run another Gradle build
# while it runs, and never commit meanwhile (the commit hook runs Gradle).
set -u
label=${1:?label}; what=${2:?frame, webneed, tuned, dev, pool, reference, sealed, cards, kinds, judge, web or webjudge}; size=${3:?small, medium or large}; seed=${4:-1}
repo=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
worktree=${NOTEKEA_MEASURE:-$repo/../notekea-measure}
runs=${NOTEKEA_RUNS:-$HOME/.cache/notekea-loop-runs}
models=${NOTEKEA_MODELS:-$HOME/.cache/notekea-spike/models}
out=$runs/$label
tests=app.notekea.chat.eval.AgentEvalChatModelTest

# NOTEKEA_REPLIES=<folder> keeps the model's replies there and reads them back (ReplyCache): a round made again asks
# the model only what changed. The pool's are kept apart, in <folder>-pool, and never read by anyone: two of its rounds
# then differ only where the code does. Never for the reference nor the sealed exams, whose numbers stand alone.
# The web's rounds take hours: they keep their replies with no folder named too, in <runs>/replies-<size>-web, but
# the sealed exams never.
replies=(); kept=""; cache=${NOTEKEA_REPLIES:-}
[ "$what" = web ] && [ "${NOTEKEA_WEB_EXAMS:-}" != sealed ] && cache=${cache:-$runs/replies-$size}
[ -n "$cache" ] && case $what in
  frame|tuned|dev|cards|kinds|judge) kept=$cache ;;
  pool) kept=$cache-pool ;;
  web) kept=$cache-web ;;
esac
[ -n "$kept" ] && replies=("-PchatReplies=$kept")
# NOTEKEA_POOL_EXAMS=<n> measures only the first n of the pool's ten exams: a quick check (check.sh).
[ -n "${NOTEKEA_POOL_EXAMS:-}" ] && [ "$what" = pool ] && replies+=("-PchatPoolExams=$NOTEKEA_POOL_EXAMS")
# NOTEKEA_TASKS=<file> measures only the tasks the file lists, a line each (fastset.py): a shorter round to tune with.
[ -n "${NOTEKEA_TASKS:-}" ] && case $what in tuned|dev) replies+=("-PchatTaskFile=$NOTEKEA_TASKS") ;; esac

case $what in
  frame) filter="app.notekea.chat.eval.FrameEvalChatModelTest"; extra=(); files="frame-*-$size.md" ;;
  webneed) filter="app.notekea.chat.eval.WebNeedEvalChatModelTest"; extra=("-PchatPoolSeed=$seed"); files="web-need-$size.md" ;;
  cards) filter="app.notekea.cards.eval.CardsEvalChatModelTest"; extra=(); files="cards-*-$size.*" ;;
  kinds) filter="app.notekea.cards.eval.CardKindsChatModelTest"; extra=(); files="cards-kinds-$size.md" ;;
  judge) filter="app.notekea.cards.eval.CardsJudgeChatModelTest"; extra=("-PcardsJudged=${NOTEKEA_CARDS:?NOTEKEA_CARDS=<a cards run .tsv>}"); files="cards-judge-* cards-sample-* cards-key-* cards-review-*" ;;
  tuned) filter="$tests.the one loop is measured*"; extra=(); files="loop-*-$size.md" ;;
  dev) filter="$tests.blind exams*"; extra=(); files="blind-*-$size.md" ;;
  pool) filter="$tests.blind pool*"; extra=(-PchatPool=sample "-PchatPoolSeed=$seed"); files="pool-*-$size.md" ;;
  reference) filter="$tests.blind pool*"; extra=(-PchatPool=all); files="pool-*-$size.md" ;;
  web)
    filter="app.notekea.chat.eval.web.WebExamChatModelTest"; files="web-*-$size.md web-shops-*-$size.tsv"
    extra=("-PwebExams=${NOTEKEA_WEB_EXAMS:-sample}" "-PwebExamsSeed=$seed" "-PwebPages=${NOTEKEA_WEB_PAGES:-$runs/web-pages}")
    [ "${NOTEKEA_WEB_REPLAY:-}" = true ] && extra+=(-PwebReplay=true) ;;
  webjudge)
    filter="app.notekea.chat.eval.web.WebShopJudgeChatModelTest"; files="web-shops-judged-$size.md"
    extra=("-PwebShops=${NOTEKEA_SHOPS:?NOTEKEA_SHOPS=<a web run folder>}" "-PwebPages=${NOTEKEA_WEB_PAGES:-$runs/web-pages}") ;;
  sealed)
    [ "${NOTEKEA_FINAL:-}" = yes ] || { echo "The sealed exams are for the final number only."; exit 1; }
    filter="$tests.blind pool*"; extra=(-PchatPool=sealed); files="pool-*-$size.md" ;;
  *) echo "frame, webneed, tuned, dev, pool, reference, sealed, cards, kinds, judge, web or webjudge"; exit 1 ;;
esac

mkdir -p "$out"
# check.sh holds the lock already, taken before it switches the checkout (NOTEKEA_LOCKED).
if [ -z "${NOTEKEA_LOCKED:-}" ]; then
  exec 9>"$runs/.lock"
  flock -n 9 || { echo "Another measurement is running."; exit 1; }
fi

commit=$(git -C "$repo" rev-parse HEAD)
git -C "$worktree" checkout --quiet --detach "$commit" || exit 1
echo "$what $size seed=$seed commit $(git -C "$repo" rev-parse --short HEAD)" >> "$out/commit.txt"

cd "$worktree" || exit 1
for f in $files; do rm -f app/build/reports/$f; done
start=$(date +%s)
measured() {
  ./gradlew :app:chatModelTest --rerun --console=plain --tests "$filter" \
    "-PchatModels=$models" "-PchatSize=$size" ${extra[@]+"${extra[@]}"} ${replies[@]+"${replies[@]}"} > "$out/gradle-$what-$size.log" 2>&1
}
measured
exit_code=$?
# Kotlin's incremental compilation can lose track of a class when the checkout jumps between commits ("can't be
# derived from DirtyData"): its caches are dropped and the round is built again, once.
if [ $exit_code -ne 0 ] && grep -q "Incremental compilation failed" "$out/gradle-$what-$size.log"; then
  rm -rf app/build/kotlin
  measured
  exit_code=$?
fi
echo "$what $size exit=$exit_code minutes=$(( ($(date +%s) - start) / 60 ))" | tee -a "$out/status.txt"
[ -n "$kept" ] && tail -n 1 "$kept/rounds.txt" | tee -a "$out/status.txt"
for f in $files; do cp app/build/reports/$f "$out/" 2>/dev/null; done
