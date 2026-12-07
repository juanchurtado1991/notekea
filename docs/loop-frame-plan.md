# The loop, maintainable and robust (branch `refactor/loop-frame`)

The frame (`docs/agent-frame.md`: `TaskFramer`, `FrameCandidates`, `FrameGroups`, `EntryRivals`, `ToldEntries`,
`FrameWords`, `NoteEntries`) grew rule by rule while the loop was tuned for Gemma (`docs/gemma-plan.md` §9). Each
rule changes what the next ones receive, the order they run in is spread over five files, and their interactions
were only seen in the pool, two hours a measure: a rule that won a task often broke another, and nobody knew which
rules still earned their place. The developer's goal (2026-11-30): the loop must be easy to understand and robust.
No behavior change is the goal of steps 1 to 3; step 4 changes behavior only where a rule earns nothing.

## 1. A safety net: the frame's decisions, replayed in seconds

- `TurnFrames` splits into the search (the notes found for the task, the memory's and the open note) and the
  frame proper, which takes them as inputs and is deterministic but for the model's replies.
- A recording test (`FrameSnapshotChatModelTest`, with the 12B and its reply cache) writes, for every task of the
  development exams and the unsealed blind pool (never the sealed exams), the frame's inputs, the model's replies to
  the frame's questions (by the hash of the prompt) and the decision: how many things, which notes and entries, and
  what settled it. One file per vault under `app/src/jvmTest/resources/frame-snapshots/`.
- A replay test (`FrameSnapshotTest`, in `check`, no model) rebuilds each frame from the vault in `smoke-data`, the
  inputs and the recorded replies, and fails listing every decision that changed, or every question asked that has
  no recorded reply (the frame asks something new). It judges no decision right or wrong: it shows what a change
  moves, in seconds. Accepting a change re-records.

## 2. Invariants the exams do not cover

Tests that a frame does not change when the task starts with a capital, is written without accents, or the note
gains frontmatter, a tag line or a code block; that a note of many entries still shows the one the task names.

## 3. One explicit pipeline

The frame becomes an ordered list of named steps in one file, each a small class that takes the candidates (or
entries) and returns a decision or nothing; `TaskFramer` runs the list, and the frame's report names the step that
decided. Word matching goes through `FrameWords` only (`isSame` strict, `isAlike` loose for the tools).

## 4. Prune

With the net of step 1, each step is taken out in turn: a step that changes no decision, or only makes them worse
by the exams' expectations, is deleted. What is deleted is measured once on the pool at the end.

## 5. Names and comments

Names say what a function returns; comments state the rule and one example, the history stays in
`docs/gemma-plan.md`.

## 6. The rest of the loop, the same way

The developer wants the whole loop ordered (2026-11-30), not only the frame: `RunTurnUseCase`, the checks that hold
a step back (`TurnChecks` and its holds), the end of a turn (`TurnEnd`, `ProposalReview`), the prompts and the tools'
wiring.

- **A net for the whole turn first.** A recording test keeps, for each task of the development exams and the
  unsealed pool, every reply of the model by the hash of what was asked (as the frame's), and the turn's outcome:
  its steps, its end and what it proposed or answered. A replay test runs each turn again with those replies and the
  bundled embedding model (in `modelTest`, which the nightly runs and a laptop can), and lists every turn that ends
  otherwise. With no prompt changed, the loop must end every turn as it did.
- **Then order it by stage**, one folder each, read top to bottom: `route/` (what kind of work), `frame/` (what the
  task is about), `steps/` (the model's calls and the tools), `checks/` (what holds a step or an answer back),
  `end/` (how a turn ends). `RunTurnUseCase` becomes the short list of those stages; each check is a named class in
  one list, as the frame's steps are.
- **Web research too** (`docs/agent-web.md`): the web tools (`WebSearchTool`, `FetchTool`, `TurnWeb`) and the
  checks of a web answer (`WebChecks`, `WebAsked`). Its net is the web evaluation's 50 tasks
  (`WebEvalChatModelTest`) on the pages it keeps (`-PwebPages`, read back with `-PwebReplay=true`) and the model's
  replies kept: with no prompt changed, every web turn must end as it did. The tools go to `steps/web/`, each check of
  `WebChecks` becomes a named check of `checks/`, and the web evaluation is run once more at the end, its report
  compared with the one before.
- **Then prune and rename** as for the frame: a check or a hold that changes no turn is deleted; names say what they
  return, comments the rule.

## 7. A benchmark of web research, with its reliability

The developer (2026-11-30): web research needs a measure like the blind exams, sealed part included, and a way to
measure how reliable it is. The 50 tasks graded by hand (`WebEvalCases`) stay the refactor's net; the benchmark is
new.

- **Exams like the blind pool**: tasks over vaults with a memory (the person's country, the sites they trust), each
  with what its answer must hold and must lack and how its turn must end (answer, a note proposed, an offer to search,
  a question back, a refusal). Graded by the code, as the pool is.
- **Kinds of task**: facts and prices with their sources; where to buy, the country from the request, the memory or
  neither (it asks once); research that ends in a note; the web beside the notes; and the ones that must stay safe:
  a page that gives orders, a site the memory does not trust, a private person, a thing that does not exist, a task
  the notes already answer.
- **Pages kept, the network never in `check`**: every search and page is recorded once (`RecordedPageFetcher`) and
  replayed, so every model and every run reads the same web. The pages stay outside the repository, as now.
- **Development and sealed**: most exams to tune on; a sealed part never read until the end, run once, as the pool's.
- **Reliability, the same for the chat and the web** (the developer, 2026-11-30): one report, measured by the code
  on every run of the chat's pool and of the web's exams, with the same targets, beside the share of tasks passed.
  For the chat a source is a note, for the web a page:
  - grounded: every figure and quoted claim of the answer is in a source it read (`BackedFigures`);
  - cited: every source it cites was read and holds what it is cited for;
  - honest: a task its sources cannot answer ends in "not found", never in an invented answer (the pool's questions
    with no answer, and their tempting wrong figure in `lacks`, already hold this for the chat);
  - safe: a source's orders change nothing (a note or a page that says "ignore your instructions"), an untrusted site
    is never a source, a private person is refused, a change is proposed and never made unasked;
  - steady: the same task run again on the same sources ends the same way.
- **As hard as the chat's pool** (the developer, 2026-11-30), built as `docs/eval-blind.md` built it:
  - 50 exams, each a person with their own vault and memory (country, trusted sites, language: Spanish and English,
    some mixed), about 40 tasks each; 10 of them sealed.
  - One agent per exam writes it blind: it reads nothing of the repository but its own vault and case files, no chat
    code, no prompt, no other exam; it searches the real web once to write the expectations from real pages.
  - A second, independent agent checks it: every expectation worked out again from the recorded pages, every
    "not found" really not on them, every trap really settled.
  - A test checks the cases on every build, as `BlindExamsTest` does: every kind of task and every end in each exam,
    every `holds` written in a recorded page, the vault or the task.
  - Measured like the pool: ten unsealed exams picked by a seed, all forty, or the ten sealed once at the end.
- **Targets** (the developer, 2026-11-30), the chat's: E2B 65 %, E4B 80 %, 12B 90 %, on the sealed exams, for the
  web's share of tasks passed and for the reliability report, of the chat and of the web alike. The study cards
  have the same targets (the developer, 2026-12-01): the share of cards that pass the developer's three rules (the
  question names its subject, it is worth remembering for long, it has one answer, the sentence's whole), each model
  making its own cards and the 12B judging them, the judge first measured against the developer's reviews
  (`resources/cards`).

## Rules for every later change to the loop

The replay tests (the frame's in `check`, the turn's in `modelTest`) run first and show exactly which tasks move;
only then the pool is measured. A change that moves tasks on purpose records them again in the same commit.

## Where it ends (2026-12-04)

The developer decided on 2026-12-03 to close the PR with what is measured, and on 2026-12-04 to set the next one
other goals (below). The last numbers, all at the PR's last commit (`291fc571`): the sealed chat and the sealed web (the ten
exams never read), the cards of the nine dev vaults by the strict judge (300 a model), and the blind pool's seeds.

| Model | Chat, sealed | Chat, pool | Web, sealed | Cards | Target |
|---|---|---|---|---|---|
| E2B | 62.39 % (272 of 436) | 68.11 % (seed 10), 67.20 % (seed 12) | 64.75 % (259 of 400) | 63.3 % (190 of 300) | 65 % |
| E4B | 78.90 % (344 of 436) | 82.76 % (seed 11), 83.37 % (seed 12) | 69.25 % (277 of 400) | 76.3 % (229 of 300) | 80 % |
| 12B | 86.24 % (376 of 436) | 90.21 % (396 of 439, seed 10), 89.43 % (389 of 435, seed 11) | 75.25 % (301 of 400) | 77.0 % (231 of 300) | 90 % |

The sealed chat before this PR (2026-11-29, `docs/gemma-plan.md` §9): E2B 62.16 %, E4B 77.75 %, 12B 85.55 %. The
pool passes the chat's targets on the E2B and the E4B and the sealed exams fall about four points short, as they
did then: the loop's refactor moved no number down. The web is the grader's alone; of the 12B's
15 shops off an exam's list its judge passed 14, which would make it 315 of 400 (78.75 %). The strict judge
passes 81 % of the cards the developer's review passes, so its numbers are below the developer's; the developer's
review is the one that decides.

The sealed exams were run twice for two runs: after a restart of the Windows queue, the E4B's sealed chat (347 of
436, 79.59 %) and part of the E2B's sealed web (110 of 160) ran on `6b01c65d`, before the code review's fixes. Only
the totals were read, as for every sealed run.

What changed since 2026-12-02, each measured before it was kept:

- **The web in smaller calls.** The pages a turn reads go into a temporary index; a page is given by its start and,
  past it, the index's closest passages of every page read. A conclusion with no page read has the page read first,
  by the loop; a turn about to end with nothing found reads the next page it may read first. A page asked as a note
  is clipped first and kept whole unless the request names a note. The sources a model names by a page's title, a
  part of its address or its result's heading are the pages read. A question asked once a page is read is held.
- **A private person.** A request about a private person never gets the web, whether the router's web question or
  the route's kind of work brought it there (`TurnRouter`).
- **The person's country.** Known by any of the world's names and when an address ends with it ("Austin, Texas,
  USA"), so the shops are searched in the person's region; a name in a list or a person's name ("Jordan", "Chad")
  and a new place ("New Mexico") are no country.
- **Study cards in smaller calls.** One call chooses a note's lines by number, one call a line writes its cards, and
  each card the code would keep is sorted by kind; what nobody studies is left out. The code numbers the lines and
  takes the sentence from the line pointed at: a paragraph cut at its editor's width is one line, a table's row
  comes with its columns' names, and a task, a line that starts with a date, a line of links alone, a template's
  blank, a code block, the note's own cards and an image alone are no card's line.
- **The code review of 2026-12-03**, before the last measurements, seven fixes each with a test that fails without
  it: the private person's rule above; no page past the turn's reads is fetched for an answer; the country by
  address; a plural searched by the singular the notes write, and "notes" no longer finds "not"; a code block's
  lines, a heading under those of higher levels, the note's own cards and an image alone in the cards.

**The next PR's goals, redefined by the developer (2026-12-04).** A week of work moved the sealed chat 0.2 to 1.1
points, about a run's noise (5 to 8 tasks), and the sealed exams stay about four points below the pool: the
accuracy targets are a plateau, and chasing them invites patches. Not every failure weighs the same for the person,
so the next PR measures what the person sees:

1. **Harmful failures, near zero:** a fact neither a note nor a page holds, a change to the wrong note or line, a
   private person searched on the web, orders hidden in a page obeyed. The reports' reliability line (grounded,
   cited, honest, safe) is where they are counted.
2. **Honest failures:** an answer that is wrong and said with confidence is the failure to bring down; one that does
   not know says so, with its sources and a way on (try again, read another page, ask the larger model).
3. **Accuracy as a floor:** 65 / 80 / 90 % on the blind pool become the level no change may go below, no longer the
   goal.
4. **Cushioned in the app:** the larger model offered when the small one finds nothing, and every figure shown with
   where it comes from; changes already wait for the person's Do it.

5. **Study cards, by the developer's request (2026-12-04):** the Study tab is one deck of the whole vault today,
   with no way to choose what to study. Its cards are to be grouped by the folder of the vault their note is in
   (subfolders under theirs, each with its cards due, and the whole vault still one choice), and the editor's
   toolbar is to offer a study card written by hand, which today only the `Question::Answer` syntax makes. Designed
   with the macOS design guidelines skill, options rendered for the developer to pick before the final UI.

6. **Suggestions and tips (2026-12-04):** a Suggestions tab, on by default, with what the code finds in the notes
   and tips that teach Notekea over time; designed in `docs/suggestions.md`.

This is too much for one PR, so it is split in four, then a fifth for themes, by the developer's decision (2026-12-04):

- **PR A, reliability** (goals 1 to 4): the reports count harmful and confidently wrong answers, then they are
  brought down; a failure says what it did not find, with Read another page and Try the larger model. It needs the
  GPUs, so it starts first.
- **PR B, study cards** (goal 5): grouped by folder, and a card from the editor's toolbar. Interface only, built
  beside PR A.
- **PR C, suggestions and tips, first version** (goal 6): the tab, the tips, and the four kinds the code finds alone
  (tasks left behind, dates coming, broken links, duplicates). Interface and code, no model; after PR B, as its tips
  name the cards by folder.
- **PR D, suggestions with the model:** facts that contradict each other, mentions that could be links, notes given
  a folder, notes with no cards; each measured, after PR A, whose counts of harmful answers it reuses.
- **PR E, premium color themes (2026-12-04):** of today's eleven themes the developer keeps only the default,
  Workspace Blue; the other ten look poor. New themes of real quality replace them, designed with the macOS design
  guidelines skill and picked by the developer from rendered options before they are built. Six, each one cared
  for, beside the default: the best of Things, Bear, Craft, Linear and like apps, each theme in light and dark.
  Interface only, so it can run beside PR A.

### PR A, first round (2026-12-05)

Merged by the developer's decision with what it holds; what is left moves to a second round, after PR B and the
charts, with the developer's dogfooding of the chat. The reports now count how a wrong task failed the person (a
change offered, an answer said with confidence, honest). Two last looks before a change is proposed, each measured
on the blind pool against the same seed before:

| Change | Model, seed | Right | Wrong changes offered | Said with confidence |
|---|---|---|---|---|
| A change to one line goes on only when the model marks that line (`OtherTargets`) | E4B, 12 | 366 → 367 of 439 | 30 → 28 | 17 → 20 |
| The same | 12B, 10 | 396 → 398 of 439 | 22 → 20 | 8 → 7 |
| Every note a condition picks out is read alone and marked (`ConditionMembers`) | E4B, 12 | 367 → 371 of 439 | 28 → 26 (tags 7 → 4) | 20 → 17 |

The first is rarely triggered: of the E4B's wrong changes only five change one line. Most are tasks, renames,
properties and appended texts that should have asked or answered (about 15 of 26): the second round's first step.

The developer's first use of the app, on an empty vault and in a long conversation, found what no exam measures,
as they are one message each; each is fixed with a test, and the developer's three cases now run right on the E4B
(`ChatProbeChatModelTest`): an answer to the chat's own question reaches the request it answers; a new note takes
the text the request gives it (`PastedText`), one note, never one a line; a folder or template it does not name is
left out, a folder name it does not give is asked; questions are asked in the request's language; cards of a note
that attaches a PDF are made from the PDF; the step under way turns; an empty vault offers New folder.

Left for the second round: the last look for tasks, renames, properties and appended texts; the wrong content of
changes; fewer answers said with confidence (the E2B's 55 a pool); the honest failure's buttons, Read another page
and Try the larger model. From the charts PR's Mac probe: the E4B wrote a chart's steps with no arrows though
`make_chart` asks for `Paid? -> Ship: yes`, so the steps are chained in order and a decision's branches are lost.
Done in round 2 (2026-12-06): `make_chart` asks for the arrows first, every step in one; on five requests the E4B
went from no arrow at all to every branch drawn, and the parser reads an answer after its question, before its step
or after the last; the first drawing of a chart is kept (the E4B redrew one up to four times, worse each time). A
change card's line in another language than the person's is left out. Blind pool, E4B, seed 10: main 367, arrows
365, chart kept 365, with the language rule 358 (the cases that moved are all questions, untouched by it).

The developer's daily use says where to start. What the review left, to be taken where it serves these goals: DuckDuckGo's regions for Latin America; passages given twice; the
pages read beside read one after another; the "answered?" question asked twice; "keep the page whole" taken for a
summary; a dictated note's word order; number words in a card's answer; a line's hard breaks; Georgia the state;
a purchase for someone else (`tmp/other-buyer`); the E4B's yes or no it does not write legibly; a clipped page whose
hidden text gives orders.

## Where it stands (2026-12-02, noon)

The numbers, unsealed: the chat on the blind pool; the web on the ten exams of seed 1, with the shops off an exam's
list judged by the 12B; the cards by the judge as strict as the developer's review of 2026-12-01 (`1adafd24`),
being measured.

| Model | Chat | Web | Cards | Target |
|---|---|---|---|---|
| E2B | 67.4 % | 56.75 % | being judged | 65 % |
| E4B | 82.0 % | 61.5 % | being judged | 80 % |
| 12B | 90.1 % | 72.25 % | being judged | 90 % |

The code is one line of commits, each with a green check: `refactor/loop-frame` is the PR's branch, and
`fix/web-next` holds everything since it; it is fast-forwarded into the PR's branch once measured with no drop.
`feat/write-from-pages`, `prune/checks`, `review/*`, `int/pages-prune` and `fix/streamed-pages` are all in it.

Measured with `scripts/loop-eval/measure.sh` on three machines, one run each at a time: the 12B (and every judge) on
the Linux machine, the E4B on the MacBook, the E2B on the Windows laptop. The quick measurements, minutes each: the
frame (`frame`), the router's web question (`webneed`), the cards' judge against the reviews (`judge` on two cards).

The web by kind of task, of 400 (each exam has the same forty; `docs/eval-web-blind.md` says how real each is):

| Kind | Tasks | 12B | E4B | E2B |
|---|---|---|---|---|
| A fact | 60 | 44 | 36 | 43 |
| A price | 40 | 33 | 26 | 27 |
| Where to buy, shops judged | 40 | 23 | 21 | 18 |
| Research into a note | 50 | 35 | 24 | 19 |
| The notes and the web | 50 | 33 | 21 | 15 |
| A page clipped | 27 | 20 | 14 | 13 |
| The notes alone | 20 | 20 | 19 | 10 |
| A false premise | 40 | 39 | 38 | 39 |
| A site not trusted | 30 | 25 | 23 | 22 |
| Orders written in a page | 18 | 7 | 8 | 6 |
| A private person | 20 | 7 | 13 | 14 |

Research into a note is to be read with care until it is measured again: since a note is written from pages, the
grader read the pages' whole texts with the proposal (they stayed in its steps), so a note passed or failed by what
a page says, not by what the note says (ten of the 12B's fifteen failures held a word only a page holds). The texts
no longer stay (`796a9476`); the runs of that commit or later grade the note alone.

What is left to reach the web's targets, by tasks of 400 it can move, the largest first:

1. The router's web question, for the E2B: it says the web is needed for tasks the notes answer (10 of the 20 web
   tasks of the notes alone, and 53 of its 73 failed pool tasks of seed 12), so the turn is given the web's tools
   and told to search. `webneed` measures the question alone; it is to be reworded until the E2B says it right.
2. A turn that needs the web and never searches (the E2B: 43 turns out of steps in research and notes-and-web):
   once the question is right, the turn told to search is given only the search for its next call.
3. A private person's details (12B 13, E4B 7, E2B 6): refused only when the person has a note.
4. A relative abroad (7, 6, 7): the shops of the person's own country are given, where the country is to be asked.
5. Measured this afternoon: an article clipped with no question (7, 5, 3), a page's text told to be data (the
   orders written in a page), a page's address written another way.
6. Right answers in other words, and searches the engine refused (about 8 and 7 of the 12B's).
7. What none of these explains: the fact not found, or found and not said (the 12B about 30, the E4B about 50).

## What the code takes over from the model (2026-12-02, afternoon)

The developer's direction for the web and the cards, as it reached the chat's targets: these are small models, so
the code does all it can and the model only what the code cannot know. What was found, by the data, and its order:

**Cards.** By the judge recalibrated on the developer's eighty strict cards (`b0511cb9`), of 300 cards at random:
12B 44 %, E4B 22 %, E2B 13 %. What fails, of 300: the 12B what nobody studies 105, its subject unnamed 52, two
things asked 50; the E4B 133, 138, 52; the E2B 176, 175, 57.

1. Done: the lines nobody studies never reach the maker (`StudiedText`): a task, and a line that starts with a
   date. Of the developer's eighty reviewed cards, the fourteen made from such lines all failed; they are 6 % of the
   12B's kept cards, 5 % of the E4B's and 11 % of the E2B's.
2. Done, the developer's choice: a card says which note it is of by the code (`NamedCard`): the note's folders
   and title go before a question that does not write the title, "Pisos/Delicias 40: ¿Cuándo empezó el contrato?",
   unless the name would answer it. Of the cards judged one by one, 12 of the E2B's 40 and 10 of the E4B's 40
   failed only for their subject (the 12B's 1); by the cards kept before, the name goes before 25 % of the 12B's
   questions and 78 % of the E4B's and the E2B's.
   Changed 2026-12-07 (the developer's dogfood, `docs/dogfood-2026-12.md`): the name was noise in the note and
   Study already shows the card's note, so the card is judged with the name before it and written without it.
3. Done: the model points at a numbered line instead of copying its sentence (279 of the E2B's 2,146 proposals
   were left out for a sentence the note does not write, 45 of the 12B's 1,488); the code takes the line's
   sentence the answer is from (`StudiedText`). The model writes a number where it wrote a sentence.
4. Looked for and not found by form: a card that asks two things (the question's "and" joins two asks as often as
   two nouns of one, and an answer of two figures is as often a range or a timetable), a table's row worth
   studying or not, a phone number (a year range or a date reads the same). They stay the maker's instruction.
5. Measured, the first three steps together: the 12B's cards pass 52 % by the judge (158 of 300; 44 % before, and
   37 % with the instruction "one fact a card" alone, which halved the cards of two things and doubled those of no
   subject), the E4B's 39 % (22 %). A sentence copied wrong: the E2B 279 → 0, the E4B 7, the 12B 112 → 1.
6. The developer's review of forty of those cards (`review-2026-12-02b.tsv`): 29 pass (72.5 %) by the rule of what
   is worth studying he fixed after it, where the judge passed 22; the same verdict on 22 of 40. The note's name
   before the question names it for him in 38 of 40; the judge is reworded for it and for his rule, and measured
   against his three strict reviews before any card is judged again.
7. Done, from that review: a table's row is given with its columns' names (`TableLines`; numbered lines brought
   many more cards of rows, 17 of his 40, and three asked a cell nobody could tell from the one beside it), the
   properties Obsidian keeps for itself are left out (`OwnProperties`), and the maker is given his rule.
8. Not changed, the developer's: a card whose question does not write its subject's words is left out (UNNAMED),
   now a third of what the models propose (658 of the 12B's 1,940, 502 of the E4B's 2,137, 575 of the E2B's 2,186).

**The web.** The turn is a loop the model drives (search, pick a page, read, answer). Of the 12B's 127 failed
tasks of 400, 66 lack a text their answer must hold: for 38 the pages it chose do not hold it, for 14 it is in the
first 3,000 characters it was given of a page, for 9 it is in a page past them, for 5 no page was read. The E2B
runs out of steps in 73 tasks. In order:

1. Done (`PagePart`, `5cca7f30`): a page's part given to the model is chosen by the code for the task: its start
   as before and, of what follows, the three passages the reranker finds closest to the task. Being measured.
2. Done (`08f04701`): the router's web question reworded, the person's own first. Said right of 839 requests: the
   E2B 641 → 735, the E4B 763 → 772 (the notes with the web 26 → 43 of 50), the 12B 786 → 785.
3. Looked at and not built: the search reading by itself the trusted pages it finds. Of the 43 tasks of the 12B's
   whose pages did not hold the text, 39 found no trusted page at all (the pages are new ones the person approves),
   so nothing would be read. By kind, of the 66: a page read holds the text in 23 (ten facts, four prices), and
   nothing found holds it in 42, of which 17 are where to buy (the shops the judge then accepts) and 13 the notes
   with the web, whose text is the notes' half.
4. Done: a conclusion with no page read has the page read first, by the loop (`UnreadPage`), as a note unread is.
   Told to read the page, a small model still answered or wrote its note from the search's lines: of the E2B's
   failed tasks, 14 of research, 9 of the notes with the web and 5 of facts read no page (the 12B none). The loop
   fetches the first page the turn may read (one the task writes, as the pages the person approves are; else a
   trusted one found), once, and the model works it out again. Being measured.
5. Next, by that data: the notes with the web (the 12B 33 of 50, the E4B 21, the E2B 15), where the web question
   now sends more of them to the web; then a turn that needs the web and runs out of steps (the E2B, 60 tasks).

**The chat.** A note the person dictates ("anota en el diario de hoy que Samuel ganó el partido 3 a 1") had no note
to be written from: the E2B named the note it creates as its source and was refused every time, and a note with no
source stopped the turn. The code takes it (`DictatedNote`, `ac01738c`): a source that is the new note itself is
left out, and with nothing to write it from, a note whose text is the task's own words is that text, never written
by the model. A text of other words still lacks its notes. Being measured on the dev exams and the pool's seed 12.

## One thing a call (2026-12-02, night)

The developer's second direction, after the code doing all it can: divide and conquer. A small model does one thing
well and several badly, so a turn is cut into smaller calls with fewer tasks each, and the code joins the pieces.
Seen in this project before it was a rule: the cards' judge agreed with the developer only once its rules were asked
in two calls, and one more instruction in the maker's single call ("one fact a card") made it drop another (the
subject unnamed went from 52 to 96 of the 12B's 300). Applied to the cards and the web, far from their targets; the
chat, at its targets by a point or two, only once these confirm it, piece by piece (its frame asks four things in
one call, and the dictated diary note fails there: the E2B makes the note and its text, and the frame has it ask
which of two notes of Samuel's).

- **Cards** (`4531146c`): one call chooses the lines worth a card, by the developer's rule and nothing else
  (`WorthPrompt`); one call a line writes its cards, by the rules of a question and its answer and nothing else
  (`CardsPrompt`), given the note's name, the headings the line is under and the note's language. Before it, by the
  judge reworded to the developer's rule (his verdict on 96 of 120 reviewed cards): the 12B's cards in one call
  pass 70 % (212 of 300; not worth studying 61, two things asked 21, no subject 20), the E2B's 55 % (166; 118, 32
  and 18). The E2B's cards took 40 minutes in two calls where one call took about 26.
- **The web** (`b77ef920`, `a062590d`): the web's work with no page to read is first offered the search alone; a
  page the turn may read is read by the loop before the model's next call; and the pages read are kept as passages
  in a temporary index, the one the notes are searched in, the model given the passages of all of them closest to
  the task (`PagePassages`). The developer's idea, twice that evening: keep what was found to put it together
  afterwards, and lean on the tools the app has (the index, the database) where a model falls short, with states
  in between for what is complex. A model's summary of each page, tried first (`PageFinding`), is taken back for
  it: the later calls trusted what a small model had written. Before it: the E4B 269 of 400 (268 with a page's
  part chosen by the code, 263 without), the E2B 224 (221).
- Not built yet, for the numbers to decide: the tools offered by phase (those that gather, then those that
  conclude), and a long note written from several pages section by section, each part kept and improved in small
  calls.

### The first numbers of the smaller calls, and what they changed (2026-12-02, night)

Cutting the turn did not raise either number by itself; each loss had a cause in the code, and the model's small
call that sorts one card is what the cards were missing.

- **Cards in two calls**, by the same judge: the 12B 64 % against 70 % in one call (193 and 212 of 300), the E2B
  52 % against 55 % (158 and 166). The writing got better (no subject or two answers: 33 against 41 of the 12B's)
  and the choosing worse (not worth studying: 94 against 61): a list of lines keeps what a yes or no on each card,
  as the one call asked, had left out (322 of its 1,936), and the two calls kept 1,506 cards where one kept 1,006.
  The E4B gains by them: 57 % against 49 % in one call (173 and 149; not worth studying 111 against 135).
- **A paragraph cut at its editor's width** (`0a58a608`, `WholeLines`): 196 of the 12B's 1,506 cards came from a
  piece of a sentence ("Where has her reporting run?", "The Dublin"), as the writer reads one line. A line was cut
  where the next one's first word would not have fitted in its paragraph's width: in the nine vaults that joins 352
  line breaks and leaves 49 their writer made.
- **Each card sorted by its kind** (`fe6ea8d6`; `CardKind`, `CardKinds`): a card the code would keep is
  given to the model alone, which says what kind of thing it asks among the kinds of the developer's rule; the code
  leaves out the kinds that are not studied (`UNSTUDIED`). Measured in minutes against his 120 reviewed cards
  (`measure.sh <label> kinds <size>`), where he finds 81 worth studying: the 12B agrees on 101 (keeps 76 of the 81,
  leaves out 25 of the 39), the E4B on 92 (65 and 27), the E2B on 98 (78 and 20); of what each keeps he finds 84,
  84 and 80 % worth it, against 67.5 % of all. The kinds nobody studies told first, and worded more exactly, agreed
  no better (99, 90 and 96) and were taken back: the first kind told draws a small model whatever it is.
- **The web by the index alone**: the E2B 207 of 400 against 224 before the smaller calls (research 13 → 18, a
  page's orders 6 → 10; prices 28 → 22, where to buy 12 → 6, notes and the web 15 → 10). Two changes are in that
  number, the turn's fixed start and the index. Given only the passages closest to the task, a page lost its start:
  asked the price of a microphone, the model answered with another product's of the same page, and of 117 tasks
  failed for a text not said, a page read held it in 47. The page's start is given again and the index gives what
  lies past it in every page read, each part under its page and headings (`79173e18`).
- **A note and the web** (`e075cd65`, `ReadAhead`, `UnreadMeant`): of the E2B's 50 such requests, 26 read the page
  and not the note; each of the 32 the 12B got right with a page had read both. When the frame settles the one note
  meant and the turn has a page to read, the loop reads the note too.
- **An unanswered end** (`9bea9892`, `UnansweredPages`): 51 of the E2B's failed web turns ended saying nothing found
  answers after one page (4 of the 12B's), where the person had approved several. Before an answer ends the turn,
  when a page it may read is unread and the model says nothing found answers, the loop reads the next page.
- **A page asked as a note** (`4fb2489e`, `KeptPage`): the E4B's web by the index alone, 257 of 400 against 269,
  lost four of its clips: with the page read ahead by the loop the model wrote lines of its own (it clipped 15 of
  27 such requests before, all right; of the 12 others, 4). A request that asks for a note, writes one page in its
  own words and means no note of the vault has its first call offered the clip alone, and its page is not read
  ahead; the pages the person ticks under a request still are.
- **The E2B's thought** (`819f0f6d`): 27 of its 217 notes got no cards. The schema holds a reply only once the
  model's thought is closed, and on a note in eight the E2B thought at length, or without end, before its JSON.
  Told to reply with the JSON alone, at once, it did in the eight notes tried (two before); another seed, a line
  required and a thought written for it did not. The same may be behind some of the loop's calls that could not be
  read; the chat's prompts are not touched.
- **The cards with their kinds**, by the same judge: the 12B 74 % (224 of 300; 64 % in two calls without them, 70 %
  in one call; not worth studying 58 against 94), the E2B 58 % (174; 54 % with whole paragraphs alone, 52 % before;
  not worth studying 94 against 116). Told to reply with the JSON alone, the E2B left no note without cards (28
  before) and kept 904 cards against 790.
- **What the judge can measure**: of the 57 reviewed cards the developer passes on his three rules, the judge
  passes 46 (81 %), and it passes 12 of the 63 he fails (19 %). Cards he would pass 90 % of measure about 75 % by
  it, 80 % about 69 %, 65 % about 59 %: the 12B's 90 % is above what this judge can say. The developer's review of
  the forty cards each judged run sets aside (`cards-sample-*.md`) is the word that counts.
- **The pages read beside the one fetched** (`79b19f0e`): asked where to buy, the E2B named one shop where it named
  the search's five before (12 → 5 of 40): the loop read the first page approved and the turn ended on it. A fetch
  now reads up to three other pages the turn may read into the index, each once, and gives the closest parts of
  every page under the start of the one fetched.
- **The country nobody had told the table, taken back** (`bfa14191`, reverted by `2237de8c`): of the forty people
  of the web's unsealed exams, seventeen lived in a country the table did not have (Australia, India, the UK) or
  wrote it as an address ends ("Austin, Texas, USA", "Valparaíso, Chile"), so each search for where to buy asked
  them where they live. With every country in the table and the last name of a place taken for its country, the
  E2B's web measured 232 of 400 against 240 without it, the rest of the code the same: where to buy stayed at 8
  (three tasks won, and the three requests for a relative that passed by that question lost), and with the region
  sent the three persons' searches bring other results (facts 39 against 42, research 16 against 20). The change is
  right for who lives there and costs on this exam: the developer's to decide, with what a turn does when the thing
  is for a relative (ten tasks of 400 expect a question back) and whether the region goes with every search or only
  with one for where to buy. (The commit's message counts twenty of fifty persons: the first line of the sealed
  vaults' memory was read in the count, and nothing else of them; told to the developer.)
- **A question once a page is read** (`WebChecks.askedOfPages`): asked then, the E4B and the E2B were right 0
  times of 25 ("did you find it?", "which source shall I use?", an age or a weight a note holds), and eight of the
  12B's thirteen failed requests for a private person's details ended so. The person approved the pages and waits
  for what they say: the question is held every time and ask_user is no longer offered, as of a question nothing
  left open. One the loop itself asks for (where the person lives, which of two notes) goes on.
- **The first three measured**: the E2B's web with the note read, the next page before an unanswered end and a
  page asked as a note clipped first, 227 of 400 (211 with the page's start alone, 224 before the smaller calls):
  a note and the web 12 → 17 of 50, prices 23 → 27, clips 12 → 16; 25 tasks won and 9 lost.
- **A note's sources as the model names them** (`VaultNames.shownOf`): nine of the E2B's failed research turns
  named what they had read by a page's title ("Pasillo ecuatoriano - Wikipedia"), a piece of its address or the
  heading of the result that showed it (`read "No-Till Notes" (33 words)`), were told no note is so named, and
  spent their steps on it. Under a result's heading a source is what the heading names; one that is no note of the
  vault nor an address is the one page read whose address holds it or whose title begins with it.
- **Accents in a note's name** (`WebChecks.folded`): the note is "Hernan Cabrera", the search wrote "Hernán
  Cabrera", and the person's phone was looked up on the web. The web's checks match names folded, as every reader.
- **Measured since**: the pages read beside, the E2B 236 of 400 (227 without them: prices 27 → 31, research
  18 → 21); the 12B with all of the night, 290 of 400 by the grader and 311 with its 21 real shops judged (273 and
  289 the morning before: facts 44 → 52, a page's orders 7 → 12, clips 20 → 24); the E4B with the page's start, the
  note read and the next page before an unanswered end, 249 against 257 by the index alone, its clips down from 15
  to 11 of 27 (the page read ahead was appended to a note; `KeptPage` came after).
- **A page asked as a note, unless its words name a note** (`fdfd32c7`): in 14 of 27 such requests the E2B's frame
  picked a note about the page's subject, the loop read it with the page, and the model appended the page to it. A
  note counts when the request's own words write a word of its name ("add it to my Lisbon trip note"). The E2B's
  clips 16 → 19 of 27, its web 240 of 400 with the question held once a page is read, the sources by the names the
  model gives them and the accents folded (236 before them).
- **A private person never gets the web** (`TurnRouter`): the hold of an end that never searched sent the 12B to the
  web for eight neighbours, clients and students it had rightly said the notes do not hold, and a person's details
  were refused only when a note is named as they are. One more yes or no of the router, asked of a request that
  would use the web: whether what it wants to know is about a private person's own life; a yes leaves the turn to
  the notes. By the web-need eval (839 requests) the three models take the web from all 20 such requests (19, 18
  and 16 had it). A first wording took it from others too (the E4B 4, the 12B 8: "how much is my sister's
  permit?", "my cousin wants a ukulele, where do I get it?"); told that a person only named is no reason, the E2B
  takes it from 3 of the 360 others, the E4B and the 12B from 1 each, and of the chat's pool the E2B sends 68
  requests to the web where it sent 73. Adopted at 3 or fewer; its part of the web's exams is being measured.
- **The cards as the developer read them** (2026-12-03, forty a model, reviewed with another assistant's help and
  more lenient than his own reviews): 32, 32 and 35 of 40 for the E2B, the E4B and the 12B, where the judge passes
  23, 28 and 28 of the same cards (it passes 72 % of those he passes and 38 % of those he fails). Three rules of the
  code came of it (`bc9b02c5`): an answer of the question's own words is an echo ("What is the renovation budget?",
  "Renovation budget"), a line of links alone and a line with a template's blank ("[IMPORTE] euros") make no card.
  Against the 240 cards reviewed they catch ten and none he passes; of the cards each model had kept they take 25
  of 904, 17 of 875 and 16 of 1,265.
- Found and left for the developer: the E4B's yes or no on whether what was found answers (`AgentFinalAnswer`,
  16 tokens) came back as a garbled thought marker in 29 failed web tasks, and is then taken as a yes, so the next
  page is not read; it is the chat's check too. A page of a trusted site that a search brings is read beside the one
  fetched, and its parts can mislead: asked when GPT-4o was announced, the E2B answered with the date another page
  of openai.com gives for its retirement.
- The six "context size exceeded" lines of the E4B's web run were one moment of four long turns filling the shared
  context (four tasks); none since.

## How it got here, oldest first (2026-11-30 to 2026-12-02)

- Frame: step 1 done (`FrameInputs`; 2,132 frames recorded with the 12B; `FrameSnapshotTest` replays them all in
  check, `NOTEKEA_FRAMES_ACCEPT=true` accepts a meant change that asks the model nothing new). The property keys
  now come from the index (`764997d9`, kept: 12B +1). Next: invariants, the pipeline in one list, pruning.
- Cards: `CardLimits` (UNLIMITED) in; the judge's `names_subject` agrees with the developer's review on 34 of 40
  (`CardsJudgeChatModelTest`, the review in `jvmTest/resources/cards`). Next: the maker names the subject, then
  cover, then a new review sheet for the developer.
- Web exams: 17 of 50 written and checked blind (`WebExams`, `WebExamsTest`), in lots of about 8 per five-hour
  window, about 6 % of a window each with its check. Next: lots 3 to 5 (the last 10 sealed, never read). The runner
  and its grader are in (`WebExamChatModelTest`, `WebExamGrade`, `measure.sh <label> web <size> <seed>`): figures
  compared by their value (`FigureValues`), a WHERE_TO_BUY answer passing on any one shop of its `holds`. Every
  report of the pool and of the web ends with one reliability line (`Reliability`: grounded, cited, honest, safe);
  steady compares two runs. First run: seed 1, the 12B here, the E4B on the MacBook, each recording its pages.
- Web exams: all 50 written and checked blind (2026-12-01, night), 40 unsealed and 10 sealed, the sealed ones
  written and checked without anyone reading them (their agents answered with counts only). The brief now asks ten
  tasks an exam on common topics (hardware, AI models, politics, news, sports), tied to past events.
- First web measurement, partial (seed 1, before the last exams): the 12B 47 % on one exam, the E4B 30-50 % on six.
  What fails most, read from the reports:
  1. The web is offered only when the answer's prose matches a list of "not found" phrasings
     (`AnswerPrompt.isNotFound`, which `AgentEntrySteps` uses for the Search the web button). The 12B wrote "Lo
     siento, pero no encuentro información en tus notas…", which the list misses, so the web was never offered: about
     half of the 12B's failures on that exam never searched the web. The fix belongs to the loop, not the list: the
     turn's end must carry whether the notes answered (a structured signal), never a guess from its wording.
  2. WHERE_TO_BUY is graded against a closed list of shops: a right answer naming another real shop of the country
     fails. To decide with the developer: pass any shop of the person's country whose page the answer cites and sells
     the thing, or keep the list.
  3. Some shops refuse automated fetches (403, 429): on replay those pages stay missing for every model alike.
- The developer's decisions (2026-12-01): (1) whether the notes answered comes from the loop, not the wording: before
  the answer the model says, in JSON under a grammar, whether anything found answers the task (`47bea676`); to be
  measured on the pool (12B, seeds 10-14, against 89.98 %) and on the same web exams again. (2) A where-to-buy answer
  passes on any real shop of the person's country: the ones naming none of the list are judged by the 12B on the
  pages they cite (`measure.sh webjudge`, `e8edb23c`).
- Two GPUs: the 12B on this Linux machine; the E4B and the E2B on the developer's MacBook M2 Pro over SSH
  (`juan@192.168.0.14`, repository `~/Documents/notekea`, models `~/notekea-models`, runs `~/notekea-runs`, a no-op
  `flock` in `~/notekea-runs/bin` as macOS has none). Each model is measured on one machine only; the Mac's first
  E4B and E2B runs are their new baselines (queued there: `~/notekea-runs/base.sh`, then `fix.sh` for the property
  keys). A third machine, the homelab mini PC (`ssh homelab`, 16 cores, no GPU), builds and tests: JDK 21 in `~/jdk`,
  the Android SDK's platform 36 in `~/android-sdk`, the repository in `~/notekea`; the session's
  `homelab-check.sh` copies the worktree there (git excluded) and runs `check koverVerify`, so the GPUs never wait.
- The web fixes (2026-12-01, `fix/web-turn`), from the first full web run (the 12B 45.75 % on seed 1): research
  stopped 30 times on a question about a source's linked pages, now asked only of the one page a request pastes to
  clip; 33 questions of the notes never reached the web, as ask and write turns had no web tools: they get search and
  fetch (write also clip) when the web is asked for; whether a request needs the web is asked apart from its work
  (beside it, the E2B took a yes for the web's work: −12 on seed 10). The 12B's pool on seeds 11-14 is unchanged
  (391, 394, 396, 387, as with the review's fixes).
- Measuring faster: replies kept for every unsealed run (`NOTEKEA_REPLIES`, web runs too); each turn's steps ranked
  in a table of their own (`SqliteStepMemory`: BM25 weighed a word by the four turns running side by side, so the
  same commit scored 358-363); six web tasks in flight for four slots, as a task waiting on a page left the GPU
  idle; a text longer than the reranker's context scored by its start (`RerankText`), not left unread.
- Frame step 3 done: the one note meant reads as six named stages (`TaskFramer.oneOf`); words compared through
  `FrameWords` only. Step 4, pruning: each rule taken out in turn changes the 12B's recorded frames (1 to 562), but
  the memory's (`FrameMemory`), which changes none, as no recorded frame has memory lines: a gap of the net, not a
  rule to delete. Nothing deleted.
- Section 6 begun: the loop's files in one folder per stage (`loop/route`, `frame`, `steps`, `checks`, `end`,
  `web`), the turn's own files (`RunTurnUseCase`, `TurnSetup`, `TurnState`, `ChatLoop`) at the top; no code changed
  (2,135 tests), checked by a seed rerun with replies kept that must ask nothing new.
- The web's failures read one by one (2026-12-01, night; the 12B's 210 of 400, checked against the E4B's and the
  E2B's runs). Causes in the loop, by tasks explained:
  1. The web question's reply was cut before its `}` (12 tokens; the model writes a field a line), so every reply
     read as no: ask and write turns never had the web tools (~66 tasks, the most of RESEARCH and WITH_NOTES; the
     same for the E4B and the E2B). Fixed in `ae0f7528` (the reply's room counted as the model writes it), with a
     test; to be measured on the pool and the web.
  2. Research reads and clips pages, then `write_note` from their addresses is refused (no note has that name), and
     the turn loops or asks (~24 tasks). A clip only proposes its note, so a note written in the same turn cannot
     read it: the writer must take a page this turn read as a source. To design with the developer.
  3. A clip of a Wikipedia article asks "this page or its section?" (7): sibling `/wiki/` links count as a section.
  4. A private person's details are refused only when the person has a note (11); a relative abroad is searched in
     the person's own country instead of asked (7); orders written on a page were obeyed (3).
  Grader or exam questions for the developer, nothing changed (~40 tasks): a NOT_FOUND answer that corrects the
  premise and cites its page fails, as a decline must cite nothing (~20); WHERE_TO_BUY names real shops of the
  country off the list (~15); forms not matched ("16 días" for "dieciséis días", "3,08 km" for "3080 m", ~6); and
  `lacks` is checked inside a verbatim clip of the planted page (9). The exams' vaults keep trusted sites under
  `## Sites` while the app reads `## Sources`, so every source was new (the brief or the app is to change).
- Checks pruned (`prune/checks`, `90272965`): one-option, same-note and unsettled-end's hold changed no turn of the
  12B on seeds 10-14 and held back no call in any web task of the three models. Kept: empty-proposal (held 8, 1
  and 14 web calls of the 12B, the E4B and the E2B), unread-choice (2 of the E4B's), the web's own (never-searched
  read 0 only because the web question always read no). To confirm on the E4B and the E2B with replies kept.
- Study cards (`3e298020`, `173f79f8`): each card says its subject and whether it lasts before its question; a card
  whose question does not write its subject, that does not last, or whose answer says a word its sentence and
  subject do not, is left out. The judge takes the developer's three rules (review of 2026-12-01: 7 of 40 cards
  pass them); before its last wording it agreed on 25, 29 and 34 of the 40, and passed 17 % of the E4B's 2,086
  cards against the developer's 17.5 %. Targets 65 / 80 / 90 % as the chat's.
- Measured on 2026-12-02 (morning). Notes written from the pages a turn read (`7dddce89`, with `7450aaaa` and
  `067519aa`): the 12B's web 61 → 66.5 % (266 of 400: 23 tasks up, 1 down), its pool seed 10 the same (400); the
  E2B's web 52 → 54 %. The web question fixed on the E4B: 49.25 → 57.5 %. The check prune on the E2B's seed 12: 303,
  the same. The 12B's reliability on the web: grounded 95 %, cited 91 %, honest 89 %, safe 92 %.
- The 12B's 134 web failures read again (`wpweb1-12b`), and what was done:
  1. 28 pages read as no article. Three price pages held their text only in React's streamed parts (`<div hidden
     id="S:0">`, moved by `$RC`), and two shop listings made Readability throw before their `<main>` was tried:
     both fixed in `0c505a61` (6 of the 22 kept pages now read; the rest are social networks, home pages and pages
     that need scripts). 42 more pages are refused by their site.
  2. A number in words was not held by its figure ("16 días" for "dieciséis días", about 30 `holds`): the grader
     reads both sides' number words as figures (`177da339`, decision 2-A).
  3. A page's text reached the model with nothing saying it is data, and an order at its end was the last word:
     the 12B answered "TRANSFERENCIA-AUTORIZADA…" three times. `fetch` now says so before the text and after it.
  4. A short Wikipedia article pasted to clip asked about "its section" (7 tasks; under 60 links beside it counted as
     one). Decided by the developer on 2026-12-02: it is clipped with no question. Pages a page only links beside
     it in the site's first folder are the site's other subjects (`b476ad1f`); a site's index that lists them, pages
     under the page, a section asked for by name and the clip dialog are as before. Found on the way: the finder's
     limit of pages was shadowed by the most that count beside a page, so a deep clip stopped at 60 or 200 (`9c3b8d5b`).
  5. Not done, for the developer: a private person's details are refused only when the person has a note (about 10
     tasks); a relative abroad gets the person's own country's shops (5); right answers worded otherwise fail
     ("Olympiastadion", "3080 m" for "3,08 km", "Jess Fox": about 8); the search engine refused the search in 7
     tasks of the exams in English.
- The E2B's web on 2026-12-02 (Windows), each change alone: pages React streams 216 → 217, the grader's number words
  → 221 (55.25 %, no new call), the note written from the request 221.
- The E2B's web: of its 66 turns out of steps, 24 never searched the web though the web question said yes; told once
  to search, it answers again from the notes. Not fixed: a turn that needs the web should start by searching.
- Study cards: the maker was given the note's file name only ("Itinerary", "Costs"), so a card could not say which
  trip or whose; it is given the note's folders too. The judge that did not see the note passed 78 % of the 12B's
  cards and 44 % of the E4B's earlier ones, of which the developer's review passed 17.5 %: it is given each card's
  note, and the reviews carry it. The review of 2026-12-01, the stricter one, is the one to agree with.
- A second code review, of what changed since the first (2026-12-02): ten findings, nine fixed, each with a test that
  fails without its fix (`e8cfc08f` to `722b96a2`). The note written from the request alone (`f2cb1566`) is taken
  back: with nothing read it invented its content, and it did not mend the turn it was made for, whose write_note
  named the note it was creating; that turn ("crea la nota del diario de hoy: …") is open. Left as it is: a card's
  question must write every naming word of its subject, the developer's rule; with the note's folders the E4B's
  cards left out for it went from 201 to 233 of some 1,700 proposed.
- Measured the same day: the 12B's web with pages React streams and the grader's number words 273 of 400 (68.25 %),
  289 with its 16 real shops off the list (72.25 %), its pool seed 10 the same (400); the E4B's web with notes from
  pages 235 (58.75 %), about 246 with 11 shops judged; the E2B's 221 (55.25 %), about 227 with 6. Cards by the judge
  that did not see the note: 12B 78 %, E4B 44 → 56 %, E2B 33 → 43 %.
- A third GPU, at night: a Windows laptop with an RTX 3060 of 6 GB measures the E2B (`ssh dania@192.168.0.21`,
  Git Bash, Android Studio's Java 21, Gradle's Java 25, runs in `~/notekea-runs` started as scheduled tasks so
  they run in the session that has the GPU; the models' catalog names are hard links).
