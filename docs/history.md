# History — how Notekea got here

The decisions behind Notekea, why they were taken, and the numbers other documents cite. Where the work stands now
is in `docs/HANDOFF.md`; what each release changed is in `CHANGELOG.md`. The longer narration and the history notes
moved out of the code are in git: `git show a0e0d688f:docs/<file>` (`history.md`, `*-history-notes.md`).

## Milestones

- **M0, M1:** done. M1's QA run closed on 2026-11-01 on macOS alone ("M1 QA run" below); since then the release run
  is the only QA run.
- **M2:** done. Retrieval evaluation (2.8): recall@5 0.94 and 0.90 against baselines of 0.92 and 0.86. The nightly
  packaged check (2.13) installs and starts the app on the three systems. 2.9 moved the app to `net.ladenthin:llama`
  because java-llama.cpp 4.2.0 leaked every model it loaded.
- **M3 (3.2–3.9 in one pull request, 2026-11-10):** a step that does not beat the baseline is dropped, with no dead
  code; so 3.5's pipeline was measured and nothing built, as no step beat one call. First measures: answers Small
  80 %, Medium 89 %, Large 85 % right; plans 73 / 94 / 91 % of 106 requests. Small on the CPU peaks at 3.3 GB, over
  the 2.5 GB target, left to 5.4. Running the app from the build folder while it is rebuilt fails with
  NoClassDefFoundError: rebuild with the app closed.
- **M4 and M4b (2026-11-11):** sync is JGit with an HTTPS token in the OS keychain, no SSH keys; tests use local bare
  repositories only. Every document format goes through Apache Tika, PDFs as real pages through PDFBox, which uses
  its own fonts (scanning the system's slowed a vault's opening until cases timed out). Agent mode has at most 30
  steps and 10 minutes. "How do I…" is answered from a guide built into the app, never by creating a note. Measured:
  plans Medium 95 % and Small 73 % of 126; clips 20 of 20 pages with 91 % of sentences backed; agent mode Medium
  83 %, Large 70 %, Small 10 %; sync under a second. A test JVM that ran two model cases may abort at exit.
- **Videos and M5 (#142, 2026-11-13):** answers drawn as Markdown with citation chips; web clips cleaned by a probe
  of fifteen real sites; the agent's final answer written apart from its moves, from what they found only, since the
  model made one up when asked inside a move. Left open on purpose: a repository left MERGING or REBASING by a crash
  is not repaired by itself, as the only repair is a hard reset that would discard the person's writing.
- **The chat's memory (2026-11-15):** `Notekea/Memory.md`, a note of the vault, written only with approval, the
  vault's instructions beside it in `Notekea/Notekea.md`. The web search was designed on top of it
  (`docs/agent-memory.md`, `docs/agent-web.md`).
- **One agent loop (2026-11-14 to 11-17):** step 0 measured one shared context admitting calls by tokens against
  separate slots, and the tools' own JSON (tool named first) against the model's format and a flat schema; the
  JSON won (`docs/agent-loop.md`). The limit of ten tools a set was lifted: missing tools cost more than more
  tools. The loop went from 6 of 21 to 20 of 21 in nine rounds; the 2B stayed off it. `ContextBudget` returns what it
  dropped (`FittedContext`) because the domain holds no mutable state. Folding old step results to a line measured
  worse (9B 203 of 259 against 212) and is off by default; a per-note check by the model measured worse and was
  dropped. Between two identical runs 11 tasks of the 4B and 7 of the 9B flipped, so a few tasks are noise and
  reliability is read by the kind of each failure. A vault written blind scored 62 % (4B) and 74 % (9B), which set
  the rule of no patches (no word lists, no one-task rules) and the blind pool of 50 exams.
- **After:** the plan to the blind targets, the move to Gemma 4, the loop-frame refactor and the reviews of
  December, each summed up in its section below.

## Why the code is as it is

The rules below came from runs, smokes and reviews; the code states the rule, this says why.

**Chat**

- Requests are read once by the model, not by word lists (2026-12-16); a field added to that reading made it read
  the others worse, so some words are asked apart. Each question was tried in languages its examples do not hold.
- The code does the sums, dates and counts (`tally`, `calculate`, `days`, `count`): the models added four rows of
  fourteen, and wrote the same wrong total row again after being told twice.
- The answer is written from what the turn found and nothing else; a clipped page is cited from its own text, never
  from what a model wrote about it. A reply kept as not found is not translated, since a translated NOT_FOUND read as
  an answer.
- The web only when the person asks, offered only under an answer that says what the notes lack, saying what it
  would search; the person approves the sources before any is read; three searches and eight pages a turn (#144).
  A page's own instructions are never followed, links are copied by the code (retyped addresses led nowhere), web
  sources are shown apart from notes, and a private person is not searched.
- Changes are checked by code before the card: models appended the same text up to twelve times, wrote a note over
  itself, dropped sentences in a rewrite, added due dates nobody gave and skipped the template asked for. A rewrite
  that loses a part, or text cut by the reply's limit, is refused.
- What the person asks to remember is kept at once (a card to confirm left it unkept); Notekea's own folder is never
  named to the model.
- Related links need an embedding score the 2026-12-14 measure separates: related notes scored 0.72 to 0.88,
  unrelated ones 0.45 to 0.69 (`granite-embedding-107m`).
- The step memory keeps one table per turn: one shared table made the evaluation's parallel turns rank each other's
  parts differently each run. Compaction sends only the summary and the latest exchanges, as a long chat
  overflowed the model and failed after every reply. One history write and one Undo at a time.
- A note is cited once, not after every line written from it.

**Editor**

- The side panel holds only the chat since 2026-12-18: the outline is at the page's edge, the connections at the
  note's foot, Note info under its title. Properties are one line of chips under the title.
- A video over GitHub's 100 MB is compressed before it is attached, and a YouTube link pasted alone becomes a card
  (#141). Posters are made once, not again at each key.
- The buffer is emptied before a note is read, so a note that fails to open never shows the one before as editable.

**Other features**

- **Models:** a chat model is unloaded before the native library's exit, which aborted with a model on Metal. The
  12B runs with all its layers on the GPU (half on it was 1.6 times slower). Long passages are cut for the reranker,
  which left a 7,400-token paragraph unread.
- **Cards:** each card is sorted in a call of its own (one call per note let through 94 of the 12B's 300 cards nobody
  studies); notes are read in parts of 4,000 characters, not 8,000 (372 cards against 216, 49 % of the notes covered
  against 29 %, the judge passing 91 % as before); cards come from whole lines, as one in eight came from a paragraph
  cut at the editor's width. The words of the card limits are an exception to no word lists, the developer's. Obsidian's
  own properties are not studied.
- **Clips and web:** a page's size is capped (a news page weighed 4 MB with its scripts) and read in its charset;
  DuckDuckGo's bot challenge is told apart from no results; a section search ignores feeds, APIs and wikis'
  namespaces, as Wikipedia offered 395 pages as one article's section.
- **Core and sync:** frontmatter is patched as text, never rewritten (`record: off` became `"off"`); two Notekeas
  merge their changes to the settings file; Obsidian's settings are written atomically. Notekea's folders are
  lowercase and charts are JSON Canvas files (2026-12-14). A file over 100 MB is left out of sync with a dialog, as one
  committed had every push refused; a remote's address is kept without its token.

## Finished plans, spikes and reviews, removed on 2026-12-21

These documents described work that is done. Each one is summed up below; the other documents cite them by the
names of these sections. The full text is in git: `git show 072523280:<path>` for the plans and spikes,
`git show a0e0d688f:<path>` for the reviews, the blind-targets plan, the M1 run, answer quality and the done
milestones' specs (`docs/roadmap/`). What the reviews left open is in
`docs/HANDOFF.md`, "Open from old reviews".

### Ghost and llama spike

`docs/spikes/2026-10-23-ghost-llama.md`. Before M1, it checked the riskiest pieces of the stack on Linux: the
desktop app, Ghost (JSON and YAML through KSP) and java-llama.cpp. Decisions: the Properties view (1.14) patches
the raw frontmatter text and uses Ghost only to read typed values, since Ghost would drop unknown keys and re-quote
strings; the chat engine builds prompts with `applyTemplate`; Windows ARM64 is not supported by java-llama.cpp;
the desktop app runs with `--enable-native-access=ALL-UNNAMED`.

### Embedding models spike

`docs/spikes/2026-11-01-embedding-models.md`. It chose the bundled embedding model (2.2), which has to be
multilingual. The developer chose `granite-embedding-107m-multilingual` Q8_0: the best results, the fastest and the
smallest, Apache 2.0. bge-m3 was no better and an order of magnitude slower and larger. `TokenEstimate` counts one
token per two characters, and at least two per word, so a chunk of at most 400 estimated tokens always fits the
model's 512, whatever the model's tokenizer does.

### Notes feature split spike

`docs/spikes/2026-11-04-notes-feature-split.md`. Before M3, `notes` held 25.7k of the 41.5k lines of `commonMain`.
It was split into features with packages guarded by Konsist, not Gradle modules, because a full compile took 20 s
and modules would not have paid for themselves yet. Done on 2026-11-04 in one pull request.

### LLM parallel spike

`docs/spikes/2026-11-07-llm-parallel.md` (3.0, Linux only). It measured parallel slots, the GPU route, prompt time,
memory, grammars, the reranker and picking actions, and chose the first defaults: Qwen3.5 2B, 4B and 9B as Small,
Medium and Large, and bge-reranker-v2-m3. Slots by memory (1 on 8 GB, 2 on 16 GB, 4 with a GPU); 4,096 tokens a
slot, since the pipeline uses about 2k; no mmap on the CPU; the Vulkan natives beside the CPU ones on Windows and
Linux; a model's size checked against free memory before it loads. Gemma 4 later replaced Qwen (the Gemma plan).

### Answer quality spike

`docs/spikes/2026-11-08-answer-quality.md`. It graded the answers of the 3.0 defaults on 79 questions. Answering in
one call over five reranked chunks, with numbered citations and NOT_FOUND, beat every extraction, filter, vote and
judge tried. The reranker gate moved from −5 to −8, and a low temperature was kept so answers say what the notes
say. Small got one answer in eight wrong, so on 8 GB it shows its sources first (decided with the developer).

### Model tournament spike

`docs/spikes/2026-11-08-model-tournament.md`. Eight open models on 504 questions, after 79 proved too few. Qwen3.5
2B, 4B and 9B stayed the defaults. Grading is strict: the facts, the question's language and no pasted excerpt, so a
model that pastes its chunks does not look good.

### One editing mode spike

`docs/spikes/2026-11-09-one-editing-mode.md`. It checked whether the editor's one text field could hide the
Markdown marks of every line but the cursor's. It holds for the notes people write (50 ms per line change on the
longest real note) and not for a 2,000-line note, where hiding the marks cost 1,380 ms per key against 6 ms in
Edit. It also found that `isBasicTextFieldStyledTextEnabled` made adding styles cost time squared.

### macOS redesign

`docs/macos-redesign.md` (PR #142). The developer approved every pick of the macOS Human Interface Guidelines review
on 2026-11-11: the macOS type scale with Inter, sidebar and chrome color roles, a source list, push buttons, a
unified title bar on macOS, the note's page, the chat as a document, a compact alert and springs without bounce,
plus the menu bar and an optional system accent. The window's close, minimize and maximize buttons stay the
system's own on every platform. The rules that came from it are in `PLATFORM_GUIDELINES.md`.

### Gemma plan

`docs/gemma-plan.md`. On 2026-11-23 the developer chose Gemma 4 QAT as the one model family in place of Qwen3.5.
The plan tuned the loop for it and kept the model's replies on disk (`ReplyCache`) so a round asks the model only
where the code changed (section 7); `scripts/loop-eval/fastset.py` narrows a round to the tasks that can move. It
measured the study cards with a judge in code and the developer's review of 40 cards (section 8). Section 9 took the
blind pool to its targets on 2026-11-29 (`df91a9e7`): E2B 66.97 %, E4B 82.92 %, 12B 90.66 % against 65, 80 and
90 %. It also measured the modes and dropped three drafts and a vote, never better than one draft on Gemma.

### Loop-frame plan

`docs/loop-frame-plan.md` (branch `refactor/loop-frame`, PR #153). The goal of 2026-11-30: a loop easy to
understand and robust. Step 1 split the frame from the search and records its decisions (`FrameSnapshotChatModelTest`)
so `FrameSnapshotTest` replays them in seconds with no model; step 2 added invariants the exams do not cover; then
one explicit pipeline, pruning, names. Section 7 built the web research benchmark with its reliability
(`Reliability`, "Failed for the person"). Where it ends (2026-12-04, `291fc571`): the 12B at 86.24 % on the sealed
chat and 90.21 % on the pool, the web at 75.25 %, with no number moved down by the refactor. The PRs after it
(reliability, cards by folder, suggestions, premium themes) were set there.

### Premium themes

`docs/premium-themes.md` (PR E). Six crafted themes, each in light and dark, replaced the ten beside the default
(then Workspace Blue),
approved by the developer on 2026-12-04. Each takes the mood of a reference app and none of its colors, names or
branding. A theme that is gone gives the default; Forest kept its id. `ThemeColors` gained `onSelection` and
`divider`, and `ColorThemeSchemesTest` checks every pair the app draws for contrast.

### M1 QA run

`qa/runs/M1.md`. Release candidate m1-rc1 (2026-10-29), closed on 2026-11-01 on macOS alone by the developer's
decision (the Windows tester was not available, Linux was not run): 121 of 121 automatic cases passed; by hand 39
passed, 5 failed and 3 were not run. The fixes went in #104 (a locked folder's error, the Mac's Delete key, file
embeds in brackets, case 1.4-08's text, buttons cut off); dragging tabs (1.11-16) is issue #103. Since 2026-11-04
the only QA run left is the release run.

### Bug hunt 2026-11-17

`docs/bug-hunt-2026-11-17.md`. After the loop's eighth run, ten read-only reviews asked whether its failures were the
model's or the code's. They found about 110 defects in the loop, the tools, query, tasks, graph, search, applying
changes, the engine and web, the editor and sync, all fixed with tests. The main causes: `\b` after accented letters
on JDK 19+, every tool argument typed as a string, changes keyed by 60-character cuts, stale snapshots in plans,
mixed CRLF, and Git's repair after a crash.

### Plan to the blind targets

`docs/loop-goal-plan.md` (2026-11-17 to 11-22, PR #145): 85 % blind on the 4B and 90 % on the 9B. Ten pool rounds
reached about 74.4 % (4B) and 76.7 % (9B); the weekend goal of 75 and 80 % was not met. Its steps built the
evaluation tools still in use: the trace's frame line (1.1), the frame measured alone (1.2, `FrameEvalChatModelTest`),
the fair check of an answer (1.3, `FairText`), the blind pool with its reference (`BlindPool`), and the frame telling
namesakes apart by words only one note writes (2.2: false alarms from 16 % to 4.7 %), where the model marks each note
yes or no and the code counts. `change_line` (4.2) came from it. Every step that leaned on the 4B's own counting was
reverted by the rule of +16 tasks (a round's noise is about 8). Round 10: 321, 328 and 178 (4B, 9B, 2B); with the
review's fixes 324, 330, 163; Q5 327, 338, 160. Superseded by the move to Gemma.

### Whole-project review 2026-11-22

`docs/code-review-2026-11-22.md`. Nine read-only reviewers over the app, its tests and the other modules; the bugs
were fixed in `dba8eb15`. A synced file past 100 MB leaves the repository with a dialog (until 2026-12-29; `LargeFiles`,
`LargeFilesDialog`, case 4.2-08). The refactor went block by block, tests green after each; block 7 pinned the blind
exams as measured (`BlindGoldenTest`). The Q4 and Q5 measures were overtaken by the move to Gemma.

### Chat code review 2026-12-01

`docs/code-review-2026-12-01.md`. Six reviewers read the chat (about 22,000 lines) and found 48 defects, all fixed
the same day, each with a test that failed first. The fixes that touched the loop removed word lists (`CLAIMED`
verbs, `RouteWords`, `WebAsked.RESEARCH`): the router says whether a request asks for the web. Others: a new note
marked "no" no longer drops every new note, a card's task is matched exactly, `UnreadConclusion` is fast on
2,000-note vaults. Measured on the pool with the loop-frame plan.

### Review 2026-12-11 replayed

`docs/code-review-2026-12-11.md`. 74 defects in seven areas (PR #252, never merged), replayed on main on 2026-12-21
(PR #276): 54 fixes kept, 17 dropped as already fixed by the reviews of 2026-12-19 and 2026-12-20. What the person
sees: Forget everything uses the system's trash, two-way cards `Q:::A`, chat steps not done are failures, a Mac's
shared GPU counts.

### Chat review 2026-12-19

`docs/code-review-2026-12-19.md` (`fix/chat-review-1219`, PR #272). 22 of 23 bugs fixed with tests; T8 kept on
purpose (`ChangeChecks.corrected`, `RewrittenAppendTest`). The chat's layout by stage: no `ChatLoop`, one
`ModelQuestion`, a typed `Found` transcript, `TurnStart` and `StepLoop`, `ChatAsking`, proven by a replay that asked
the model nothing; suite 58 of 66 and pool 780 against main's 779. Step 9: the private-person question asked once,
one reading of "when", and `NamedInTalk`, `AnswerLinks` and `PageSources` replaced by structure. Not done, each for
a reason: merging the three target reviews (they guard different cases), writing the answer once (the second write
holds every answer rule), `FrameWords.NOTE_WORDS`, "this note" in `VaultNames`, and `TurnRouter.isAnswered`.

### Review of main 2026-12-20

`docs/code-review-2026-12-20.md` (PRs #274 and #275). Duplication, architecture and simplicity outside the chat:
bugs B1 to B12, the cross-cutting X1 to X12 (one copy of each Markdown rule in core: `LineMarks`, `ListLine`,
`FenceTracker`, `MarkdownBlocks`, `MarkdownPatterns`, `InlineMarks`, `TableRow`, `FrontmatterBlocks`, guarded by
`MarkdownGrammarTest`, whose `KEPT_APART` list says why each read of what is no Markdown stays apart), architecture
A1 to A13 and simplicity S1 to S10. Twenty-two review rounds; the editor's blocks and `UnderHeadings` read as the
base `a76cab840` did, checked by a fuzz of 66,000 notes, and where the base differs from CommonMark and GFM is a
limit kept on purpose.

### Second review of main 2026-12-22

`fix/main-review-2`, the first round of the cycle the developer set: review main, fix, measure and merge until a whole
review finds nothing serious. Six reviews of the merged main found 35 more defects, 15 of them serious: one closed the
window (a link the system cannot open), 11 could lose or damage a note, a canvas or a sync, and three gave a wrong
result in normal use of the chat. The causes were few. A write trusted that nothing had changed or moved under it
(canvases, notes being moved, a plan's later steps). A name or a property was compared in its own way in each place, so
accents written apart or `tag` beside `tags` were missed in some. Something shared by the whole computer was taken as
given: the browser, Git's settings, FFmpeg's exit.

Two reviews of the result found about 35 things more, most the same mistake in another place: which is why names, links,
files to open, properties and Git's settings have one rule each now, instead of a check at each use. Some the fixes had
brought: the chat's wait on closing ran before the saves and could use up their time, a long file was cut in the note
written from it too, and the first filter of Git's settings hid Git LFS and the ignore file of a `~/.config/git`. A
list of link schemes to refuse always has holes, so it became a list of those that open. The flaky test of a property
typed on closing was a real defect: the line under the title arrived late and moved the properties under the pointer.

### The chat's fragile code 2026-12-29

`fix/chat-sure`. The review of the whole project (2026-12-28) found these in the chat, and each was shown by a
test before it was mended:

- **A sum the answer writes was written over** when its third figure was no total of the other two.
- **"Ana owes Luis" was taken for "Luis owes Ana"**, as words in another order were the same fact to remember.
- **A source was left out by its name**, which another note may have.
- **Over 1,000 notes nothing was looked at**, and the model was told that nothing was found.
- **Any long number was an account's**, and refused. A card and an IBAN have check digits; what they do not tell waits
  on its card.
- **A value lost the quote marks that were its own**, and a Mac was said to have more memory than it has.
- **"Pay rent and utilities" ticked "Pay rent"**: words the line does not hold were let pass.
- **The last answer was cut** at 1,500 characters for the next message, though the turn has room for it whole.
- **An addition was asked about only when one alone was made**, and a third note alike was taken for none.
- **A move made the folder it did not find**, unsaid, beside the one the person meant.
- **A long page or note was cut** and answered from as if read whole; so were the person's instructions.
- **A note of three letters named unread asked for no reading.**
- **A question with no question mark beside a change was not answered.** Without a mark it is looked for
  only beside a change of the notes that asks nothing of the web. What is looked up for a note was taken for one: of
  the 54 conversations with the web, the six whose first other call was this one wrote other words or other figures.
- **"Yes, go ahead" to a web search was a no.**
- **"Keep it short" under a request was the note's text.**
- **"The notes of Recipes with no tag" were those of the whole vault**, and a note just made was not among those near.
- Four decisions of the developer: the card lists the lines a section written again drops, a link is no longer judged by a
  score, a rewrite asked to be shorter shows its card, and how "1.250" was read is told.
- **The review of the round itself** found a list chosen for one item taken for all, a line lost for the words it shared
  with "put it in the folder Personal", a yes with a condition taken as one, and "CS50 homework goes in" as an account.

### What was left of the chat 2026-12-28

`fix/chat-leftovers`, the last pull request of the developer's goal of taking what is fragile out of the chat. What the
Auto-Test (12B, 3 bits) and the batches showed, and the cause of each:

- **"¿Qué opinas de este viaje?" was not found.** What was found was said to hold part of the task, or nothing of it, as
  no note writes an opinion; then the writer replied not found over a good conclusion, or none was written.
- **A list of 17 files under an answer.** `list` took the tag "none" for the notes with no tag; the model wrote it for no
  tag at all.
- **"En español" took over six minutes.** It was joined to the question before and worked out again whole. Said again,
  the answer also had room for 450 tokens and no more.
- **Five tallies for "2 1/2".** It was read as 2, 1 and 2, so 2.5 was refused as written nowhere.
- **"Two weeks from today" was today.** `DatePhrases` found "today" in it and left the rest unread.
- **The task of the trip's note was looked for in the note Tasks**, the one name with a word of "the 'book the flights'
  task", and the right change was refused.
- **"Mandame un recordatorio mañana a las 9" was a task for tomorrow.** A reminder was read as a task, and the hour was
  dropped in silence.

Five questions were tried with the model before deciding (at most 32 replies each). A reading that tells a reminder from
a task had 8 of 8 right in six languages, and the other 8 as before: it stayed. A prompt that asks to translate what a
note writes, one that asks for a figure's unit, one that names opinions when asking what the notes hold, and the names
of an answer to tell a note from a word were no better, or were worse, and are left out (`HANDOFF.md` has the figures).

### The final review 2026-12-28

`fix/chat-final` mends what a review of the whole chat found once its six pull requests were in main. Measured, it is as
good as main in the pools and better in the open requests, which it asks about where main picked (`HANDOFF.md` has the
figures). The causes:

- **A search could carry the notes' words to the web.** The model wrote the query with all it had read before it, and
  only a note's name and a private person were looked at. The web was also open when the reply on the person was unread.
- **A change to a namesake was held once, and made when repeated.** Three rules looked at shared names, each in some
  frames only: with no frame, or a task of several, nothing asked.
- **A turn cut short gave its card as whole.** The steps running out, or a reply that could not be read, was not told.
- **Notes left out of a card were dropped in silence,** and so was the doubt on a figure held twice.
- **An answer that quoted NOT_FOUND from a note was told as not found.** The mark was looked for anywhere in the text.
- **An answer with tables was never drawn.** `ChatMessages` drew an entry's action in place of its answer, and the
  tables of what was found are kept as an action. The answer was only in the history the model reads. The notice that
  the memory is full was lost the same way, and so was the answer to a question asked beside a change, which shared one
  field with the model's line on the changes. The turn's end tells them apart now, and the history keeps which it was.
- **A note linked as a web address** (`https://Recipes/Pasta e fagioli`, case 3.3-10) stayed. The rule on made-up links
  knew only addresses with no space, and the overview's reply never passed by it. Both do now.
- **One figure was read four ways.** A tally read "1.234" as 1234, a calculation as 1.234, and "0,125" as 125. Minus
  signs and currencies were dropped, so -45 and 38 were 83, and what a sum left out was not said. That a figure could be
  read two ways was said too, and taken out again: it lost more answers than it mended. A line named twice in
  a tally was counted once for a day, and is counted each time again: a price written once is paid by several. The "2"
  of "120 m2" was the amount added, as the last figure of the item. Counting the figures of a note's
  properties too was tried and taken out: a purchase written in a list and in its own note's properties was added twice,
  and prices were added to areas (`fix/chat-closed-3`).
- **A line was told by a word of its note's title.** The frame left every line open, as the title is over them all, and
  the end of the turn took the one that wrote the word as the one meant (`fix/chat-closed-3`).
- **Days read in part.** "Past" of an hour was a weekday gone, the "en 2 weeks" of "seen 2 weeks ago" was "in 2
  weeks", and "five weeks after January 15" told a meeting by January. "2026-12-26 + 7 days" was read as the 26th with no
  word of it; refused, the model asked it again and guessed the month, so it is read (`fix/chat-closed-2`).
- **An hour was compared by its digits.** "Tomorrow at 5 pm" was told as left out of "Call Ana at 17:00", and one equal
  to the day's number was never looked for. Both sides are times of the day now (`fix/last-c`).
- **A rewrite lost short lines unsaid.** Only sentences of three words of four letters were looked for, and none in what
  was taken for a translation: a note of two languages was. The lines are compared now, and told; what is refused is as
  before.
- **The card was not what Do it writes.** Where a text goes was settled at Do it, and a template filled in then; study
  cards were a count, and a changed line was shown without its marks.
- **A history not read was written over by the next save**, and a compaction that failed dropped the older exchanges.
- **A page ticked after a question back was read for the answer to it**, as the entry held only that.
- **A folder given with a tag left the tag out**, and a count of a place that is not there counted the vault unsaid.
- **Two notes of one name had one name on the card**: it now names each by its path.

The sixty new questions asked after it showed more, mended in `fix/final-which`:

- **A web not reached was told as "your notes do not hold it".** The search told only the model, and the answer was then
  looked for in the notes alone; the same search was offered again.
- **"I have marked it as completed", with nothing changed.** What was found held nothing, so whether the answer settles
  the question was asked, and a claim does.
- **A second task was added for "set it for Friday".** The one there was told only when the request was read as adding
  none.
- **A folder given to `list` as a tag found nothing**, though a tag given as a folder was understood.
- **An opinion had no source**, as only the notes an answer names were taken.
- **A guess was told to the model as the note meant**, and never to be asked about, with other notes fitting as well.
- **What a turn tells was lost on some of its ends.** The answer beside a change went with a note that could not be
  written, or with a question back, and the figures nothing backs with the app closed. The history holds them now.
- **Sources ticked under a second message made one text of the two**, and the second was read as the note's own.
- **A compaction that failed waited for a whole memory more**, its middle turns in no summary and not shown.

An independent review of the whole branch then found, mended in `fix/last-a`:

- **The call still proved which namesakes were meant**, when it named them all, when any answer had been typed, or by
  the line it picked, though a line of the other note fitted the request as well.
- **"No" to a search shown sent another**, written from the request.
- **A turn stopped for repeating its calls gave its card as whole**; only the last step was looked at.
- **"NOT_FOUND. The notes do not say" on one line was shown raw**, as the mark had to be alone on it. So was one closed by a
  semicolon: any punctuation closes it now, and a word right after it does not.
- **A reply not read on whether a request is of a private person was told as if it were one.**

The joined branch was then measured against main, and lost six of the usual conversations to one:

- **One word of the loop's prompt changed answers that had nothing to do with it.** `list` said "Tag untagged" in place
  of "Tag none", and four of the six came from it. With main's words back they were main's again, word for word.
- **"Add that to my garden plan" was asked about a search the chat had made already.** The words searched a turn before
  were taken for the chat's own, so the query was written again and found other pages. Its mend let a search made
  before go also after a "no", which answered the person with another search: there only the request's own words count
  (`fix/last-cuts`). With no note read, words of the model's own still went, as they tell nothing of the notes; every
  test of it had read one (`fix/no-search`).

The mends had been written apart, and some said the same twice (`fix/last-cuts`): the headings a line is under, the
notes of one name and the sums of two figures each have one reader now. `TurnEnd`, which had grown to 643 lines, was
split by what each part decides (`fix/chat-final-2`), and what the marks left without use is gone: the frame made only
to ask about a line in doubt is the list of its rivals.

Two things had gone with the marks and are back (`fix/marks-gaps`): the line the turn was about to change could be
missing from the buttons when more than 12 were in doubt, and the tests of a request in another language than its note,
deleted with the translation they were written for, were written again for the marks.

Not taken: a due day in a task's prose, which is how the app's tasks were made, and half a year as the limit of a day
with no year, which is where the other year's day becomes the closer one.

Measured and left out (#400): a search without the plurals of English and Spanish (`PluralForms`), the notes that write a
word like the one asked told apart in any language. It gave 781 right of 874, main 782; five of 158 conversations differ
and are judged the same; and a search that finds the word took 3 to 20 % longer.

Which of several things a change was to had three rules, each with its own question to the model, and none for a note
(`fix/last-marks`). A line was looked at by the basic forms of its words, then by the request said in the note's
language, and only when no word told it (`LineDoubts`): the languages were the model's to name, as the app's lists know
six, and what the translation did not write was asked about. A paragraph was no line to choose. A note the model picked by
itself was changed with nobody asked. A bench of 54 changes had those rules miss 13 of 13 notes and 6 of
14 lines that several fitted, and ask about 4 of 14 that one did. One question took their place: each alike marked as one
the request may mean, or not. The translation was made without showing the note, or the model copied a line of it; when
both languages shared a word the line wrote, that word alone was judged by.

On the pools (12B, 2026-12-28) that one question lost more lines than it won: 752 of 874 right against main's 782. The
model marks one line where the words fit several, so 19 changes went to the card unasked and 5 questions lacked the
right line, for 7 needless ones gone. `LineDoubts` decides of a line again, and the marks only add a question where it
has none (`fix/chat-closed-2`).

What was added went where the model said, with nothing asked (`trial/marks-additions`): to a note it picked by itself,
and at the end of it, so an item was in the last list of a note whatever list it was for.

"The note in the X folder" was read by the frame as every note of it in 12 of 14 requests, so asking to delete one
proposed them all (`fix/marks-gaps`). Reading each note against the request did not tell the two apart.

Whether something was offered before was told in five places by the text of its button, so a note offered by its task,
or a line by its headings, was not known again (`fix/marks-last`). An item for a heading with others under it went after
the last of them, in the last list. Looking then only at the lists moved an item from a table's heading to a list of
another, unsaid, until `fix/marks-close`.

### Tests that failed at random 2026-12-26

`fix/flaky-tests` looked for the cause of each test that CI failed now and then with no change in the code. Repeating
them hundreds of times on a loaded machine showed nothing; a second added to the disk where each race was suspected
made them fail every time, with CI's own message. Two of the causes were in the tests: a text looked for before its
Markdown was read, and shortcuts lost while a note was opening, as the tests gave keys only to what was focused. One
was in the app: closing did not wait for the sort, the side panel nor the tabs to be saved. The review of the fix found
three faults in it: a settings file that cannot be written left a rename's links half done, a tab renamed by the close
was saved under its old name, and a click on a text about to change could act on another task or link.

### The chat asks which 2026-12-23 to 2026-12-25

Merged as #370 on 2026-12-27, part of the developer's goal of taking what is fragile out of the chat. In doubt the chat
asks, and never assumes. The model used to look twice at which notes and entries a request could mean, and to be held
back until it asked. Now the code finds what the words fit, settles it by the names, the memory or the open note, and
asks the rest itself, before any step for a note and at the turn's end for a line.

The review of the result found ten defects, most in what follows a question. A choice was lost when its line was
longer than 140 characters, once its card was done, and when the chat was opened again. A message that went on was
settled by the names of the one before ("the other budget" was the first one), or took the earlier line for another
thing. Another request typed in place of choosing was worked on as the answer. More than six notes were left to the
model to pick. So were two people at the root of a vault with no folders, where a rule of 2026-12-01 had kept a person
and a meeting with them from being a choice; now only that pair is none. A turn that ran out of steps answered with no
question. And "yesterday's meeting" was asked, though a name wrote its date.

An independent review then found twelve more, of three causes. What was chosen was looked for again in the text: it
was lost among many notes, taken from another note that wrote the same line, and asked again after a second change; now
it is kept as data. One word in common settled a thing the rest of the request denied: "the electricity bill" was the
water one, and "yesterday's meeting" the one whose name wrote a number of what was added; now only a full match does,
and the model picks the rest, or none. And words of three letters were ignored in lines: "the gym" was the rent chosen
before. The same line under two headings is now asked with its heading, a day is looked at before the notes are cut,
and a question the model asks with nothing to choose from is the code's.

A second independent review found four ways left to change a line nobody chose. The heading of a line was looked at only
while the note wrote it twice, so once one copy was ticked the other was changed; three copies of that rule are now one
(`LinePlace`). "And Berta's to the 30th" moved the line chosen before. A call that named another real line had its text
written over the chosen one. And a repeated line that nothing settled was changed at its first place. The card now
names the heading of such a line.

A third one, and a first measurement, found the same causes further on. Once the chosen line or note was changed, the
first message's words fitted only another one, which was settled unasked: now only the newest message may displace a
choice. A paragraph written under two headings was asked about for ever, as only list items were looked for in the
answer: the tools now take back the name they give a line, and what it stands for is kept. "Milk and Eggs" took out
the Milk of both shops, as several things were read as every copy. And three requests were asked about with no need: a
row added, a heading renamed, and a note written from others, held to the template Meeting for one word of its name.

A fourth one found that a line was compared loosely in each of those places: of two waterings that differ only in their
dates, clicking the second ticked the first. What is said of a line is now read by one function, written so before
nearly so. Of thirty checkups one that was not offered could be taken out unasked: every line that fits is open, and
only the offer is cut. "Sort my shopping list" was looked for among the open notes alone, and "la" reopened a choice.

A fifth one found what that one reading had broken, as it served both the person's answers and the model's copies:
"Milk", told to "To what?", became the line to change. A choice, a copy and loose words are now read apart. A budget the
model picked of two was held as the one meant, a note in the folder "lab" was not asked about, and a task done hid
another still to do, told apart by its date. And with the card's line gone, Do it ticked or changed one that held its
words; a task's date, which the index keeps apart, was lost on the card, so of two only a date apart the first was ticked.
A sixth one found "Bread", which copies no line, written over the milk chosen; a rent asked about with one of the two
paid; tasks told without their boxes, so the one clicked stood for none; and a new date told as no change.

The first measurement (2026-12-26, the 12B, seed 10, at `c973efce9`) gave 371 of 439 against main's 391. It asked with
one line named by the rest of the request, asked before reading on requests that only ask, and changed a line that
shared "la" with the request, or none of its words. One rule took the place of the three it had: a changed line is asked
about unless the request writes words of it that no other line writes all of. The model is no longer asked which line,
a question reads the notes that fit, and the same rule hints at the one of several notes whose lines write what is said.
The first form of it counted a plain word only when no other note wrote it, and asked about rows whose words the other
notes on the same thing write too; it counts now by how common the word is beside those for the thing.
On the 54 cases that had changed, where main has 37 right, it went from 17 to 33 and then 36. The last one lost for it
was a line settled by "the". Counting a short word only as the rarest of the thing's gave 36 again, as in short notes
"the" is as rare as "gym", so no short word tells a line.
A reader of that version found the first word of a sentence taken for a name ("Mark the invoice"), a line told by one
word of the thing where another wrote the other ("the garage invoice"), one change told that silenced the doubt about
another, the open list losing to a namesake that wrote the same milk, "open the budget" opening either of two, and a
line chosen offered again for another name in the next message. All are mended in the same rule.
The whole pool then gave 386 of 439 against main's 391, and the conversations 93 right against 94. A task to add had gone
to the one of several notes whose lines wrote its words, and so had a visit to move: what its lines write settles no
note now. A visit was written again, with its new hour, in the heading above it: a heading is no entry, so no doubt was
seen. An entry written again in a line that is none is a change of that entry now.
A second seed gave 379 of 435 against 386, by the same cause and two more. "My visit of the 28th about the lease" was
asked about with a line that writes only the lease: the day, a name or a code says which one, and a common word only
what kind. And a line changed in another note than the frame's was not looked at, though that note had two like it: the
doubt is of the note the line is in.
Another reader found a task ticked that was read as its copy done already, and asked about after every click; a line
answered about in words asked about again when the next question was another; and a new date taken for the entry of
that date, copied. Each was mended in the same rule.
The conversations then asked three times with no need, each time of a request in another language than its note: it
wrote no word of any line. The model now says such a request in the note's language, without seeing the lines, and the
rule judges by that; asked with the lines before it, it would have copied one, and settled the doubt itself.
Two more questions were about lines nobody changed: a section renamed by writing the note again, and a task added to
another note than the one with entries open. Only a change of an entry, in its own note, asks now. That task was there
already, under another date: the tool says so, and the model changes it.

An independent review of that found three faults. One more task asked for was refused as the one there already, and its
tool was held back from the next call; now it is told only of a request that adds nothing, and the tool stays. An entry
a rewrite added a word to, or one of two copies it left out, went to the card unasked, as a line that held its words
was enough; now each copy needs a line of exactly its words. And after a click, a rewrite that touched another line too
was thrown away to ask again; now a request is asked about its line once.

Four needless questions were left in the conversations, of three causes. The model was asked to leave names as they were
and gave the request back untranslated; the note's title, in the label of every line, passed for a word that told one;
and a task that was there was refused as not asked for, so nothing changed, and six lines of a guide nobody had opened
were offered.

The rule had gained a condition in each round and was hard to follow, so the code that matches words was taken apart from
the code that decides, with no change of behaviour. Its last reader found "Ana's invoice is paid" settled on Bob's, as
"Ana" opens the sentence and has three letters: the notes say now whether such a word is a name.

It was written on `refactor/chat-asks-which`, over the days, the language and the citations as the model said them, and
moved each time some were left out (below). It stands on main's: a day in the words for a thing is read by
`DatePhrases`, as every other day, the question is said in the language `SpokenLanguage` tells, and links and citations
are written and mended as main does.

### The rules of the chat 2026-12-23 to 2026-12-25

`refactor/chat-rules-14`, part of the developer's goal of taking what is fragile out of the chat. The 24 rules of
`ChatRules` held back what the model did wrong and told it to try again. Each was looked at for a way to prevent its
error before, and ten went that way, after the two that went with the question of which note. The table with each
decision is in `docs/HANDOFF.md`.

The review of the result found defects at the edges of a conversation. A change already made was still owed in the next
message, a page that could not be read kept the others from being read, a page of an earlier message went into a new
note, and the country was read anywhere in the answers, not only in the one to its question. A question the person had
answered in words was asked again.

Then the undecided rules were switched off one by one and measured, and none lowered the result. The three that
protect no note went: an answer about several notes with some unread (kept for a question whose words fit several,
which the chat reads in place of asking which), a change only answered, and a needless question. Of a figure no tool
gave, and of notes left out, only the half that corrected an answer went: what is written into a note, or changes
several, is still looked at.

The half of the figures came back on 2026-12-27. The pools it was measured by hardly ask for sums. The conversations do,
and in both runs two answers gave a total no one had worked out: 360 with no tool called, and 860 where the conclusion
was right and the final answer added it. Main had held the first. The second is new: the final answer may add what the
notes write beside the fact asked, so a figure nothing backs is looked for in it too.

The last one held an answer until the notes on the topic of one read were read too. A note read now gives the lines of
those notes that write the task's words. With them the pool gained 3 and 4 tasks on its two seeds, the same with the
rule and without it, so the rule went and the lines stayed. A review then found that those lines passed for the note
read: they backed a figure added to a note, and could be recalled under its name. A result now tells its own text from
them. The first batch against main then showed an answer drawn from one such line, wrong because the fact was in the
note's properties. The lines now include the properties. Measured alone, it broke a table: a row was changed from the
line given of it, which had its heading in it. The lines are now shown as the note writes them, and a note is read
before one of its lines is changed.

It was written on `refactor/chat-rules`, over days, language and citations said in fixed forms. All three were left out
(below), so here the country's question is in the language `SpokenLanguage` tells, and links and citations are main's.

### What the chat corrected or listed 2026-12-23 to 2026-12-25

`refactor/chat-checks-27`, part of the developer's goal of taking what is fragile out of the chat. An inventory of
what the tools, the end of a turn and the writers corrected, guessed or listed in words was gone through one by one. The
table with each decision is in `docs/HANDOFF.md`.

The review of the result found defects in the fixes themselves. A name of the memory was asked about before the open
note was meant. Of twenty entries, the one nearest the words was left out of its own question. "Luisa" proved "Luis". A
memory longer than a turn is given was cut in silence. A small note picked by the model was a guess though the request
wrote its name in another form. And a text given with "note this down" was lost when the notes beside it were about
something else.

A second review found what the first fixes had left. Any word after a wrong sum's result excused it. A value left to the
chat was refused each time, and one written in a script without spaces was taken for unwritten. "Buy camera Japan" was
searched in Spain. A note could hold only the words of the instruction, or only the addresses it was to be written from.
The model picked between two notes that fit, which is the person's to do. And only the prompt kept the memory out of a
web query.

It was written on `refactor/chat-checks`, over days, language and citations said in fixed forms. All three were left out
(below), so here a day is read by `DatePhrases`, the lines the code writes are in the language `SpokenLanguage` tells,
and the links the model writes are mended by main's five files.

On 2026-12-26 it was put on the pull requests that settle which note and which line a request means and that leave
fewer rules. The line is theirs to tell (`CandidateLines`), so the choice of the nearest entries written here went. The words
for a note and the endings, which that code still listed, went for good, with one way to say that two words are alike.

An independent review of the result, the same day, found that a word only alike still settled things. Luis's phone, a
line of Contacts, was held back for the note on Luisa, and "Rechnung Strom" was taken for "die Rechnung" with Rechnungen
2026 beside it. A note named beside another of its name could not be read. A question about the open note was answered
from the notes that write "note". And the memory settled a note on the model's word alone. The person is asked in more
cases since: also for "Bertas", which nothing tells from "Luis" for Luisa.

The next review, of 2026-12-27, found that ordinary requests asked for nothing. The verb that opens a sentence was
taken for a name, "Mark" for the farmers market, and so was the heading every line is under. "Los tomates" asked beside
the bread, though one line alone writes a tomato. And only the capital kept "Luis" from being Luisa: "luis" was settled
on her by the code. A question offered when no note was found, which the first of these reviews asked for, was taken
out again: there "it is not in your notes" is the answer, and only a request that could mean several things is a doubt.

A reader who had not seen the rule, the same day, traced four requests that went wrong, all of them because a word only
alike was half written. "Move luis to 11:00", with no capital, changed Luisa's line unasked. "Move Luis" asked, though
one line writes Luis. "Tomatoes with basil plants" took "tomatoes" for a word the tomato's line lacks. And a run given to
Luis was asked about because the line says Luisa. A line writes a word or does not since, and the model says whether
"tomato" is "tomatoes" before the person is asked. With it went an earlier rule of these reviews, that "Rechnung Strom"
is not told from Rechnungen 2026 for "die Rechnung": the word as it is said is the line's.

A second reader, the same day, could trace those four but would not change the rule: it was told in two headers, one name
stood for several things and some conditions had to be guessed. What is asked, and what is not, is one list now
(`UnsettledEnd`), and the names say what each thing holds. It found one fault: a note written again that swapped two
words of a line, "Luis covers Marta" made "Marta covers Luis", was compared by its set of words and went unasked. What it
found that main lets through as well is listed in `docs/HANDOFF.md`, to be measured before it is touched.

Measured on 2026-12-27, the chat had 125 right of 143 and main 128, with 12 errors against 9. One error had its cause
here. A task asked for with no day was added for today. The card left the day out, but the reply still told of it. In
the next message that reply was taken as proof, and the day went into the note. The day is now left out when the task is
added, and nothing the chat said proves a value. The day a note was told by, in an answer to which one, passed as the
task's until 2026-12-28 (`fix/answer-day`).

Measured again with that mended, it had 127 right of 144 and one split, main 128 and one split, and the pull request
under it 128, with 11, 9 and 10 errors. Two causes were found in what was left. Asked in Portuguese what was due in
November of 2026, the chat had the three right items, was told that it had left out "2026", and gave a fourth, false one
that wrote it. And asked for flashcards of the books, it filtered them by whether they were read, which no book's note
says, was told only which properties they have, and ended up asking the person for a filter. What the request writes is
no loss now, and such notes are given as not filtered.

With what that measurement showed mended, it had 129 right of 144 and one split against 128 and one split, 9 errors
each, and 780 of the pools against 777. The last review before the merge found that the checks took from the person. Two
days of one request, copied by the model as one, were both dropped, and so was a day accepted with "Sí". The card told
of one thing left out and kept quiet about the next. And a good answer gave way whole to a poorer one for the "00" of
"10:00", or for a sum it had written out right. A reading of those mends found that "No" to "for May 8?" gave the day as
well as "Sí" did, that "buy 10 eggs" proved the 10th, and that an answer asked for again took the place of a summary
that held more. A yes is read by the model now, and a doubt leaves the day out.

Measured the same day, the 12B could not say whether two words alike are one: it took Paul for Paula, and "tomatoes" for
no tomato. It writes the basic form of each instead, and the code compares them (`docs/HANDOFF.md`, the five wordings).
The recorded frames then showed that notes had lost by the endings what lines had: the same question tells them now.
A cold reading then found "add a visit to Luisa" given to Luis, whose note was open: two forms now say another word, as
one form says the same. And two conversations judged blind against main: "garden spend is now 180, update the 2026 budget
table" asked which row, as the garden was in more lines than the budget; and "can the chat change my notes without me
approving it?" was not answered, as the topic of the guide on what the chat cannot do did not say it. A third, a summary
without what its note waits for, brought back the two examples of the answer's rule on one fact, as main has them.
And a fourth, with a ticked book among those to read: the names a draft sets aside are told from those it gives.
Two last readings found that the garden's rule let "with" settle the oven's line for the fridge: a line is told by being
said whole instead. And that the open note was taken against the words, a sprint by another's number, and the only
budget left for the one chosen and renamed since: the person is asked.

The first measurement, the same day, found that asking for the thing without the word for a note in the first question
made items of whole notes in the same reply. That question went back to main's words, and this has one of its own.

Of that branch, two things that only reworded a prompt were left out when it was put on `refactor/chat-rules-10`: the
loop's rules said by the tools of the turn, with the tools' descriptions, and the router's. One sentence changed there
moves most conversations, and no behaviour needed another. "Note" and "nota", which that pull request read in three
places, became a word the model says.

Measured whole on 2026-12-27, it had 123 right of 143 where main had 128. One of the errors was a task due the day its
trip starts, which the note writes and no one asked for: only today was taken out. Now any day no one asked for is, but
the one the task's own line writes, and the card says which was left out.

### What the model says in fixed forms 2026-12-23 to 2026-12-25

The developer asked whether code written around a model is not a patch by nature, and set a goal of taking out of the
chat what is fragile. Three parts of it grew by a word or a case at each failure. The days read the words of two
languages (`DatePhrases`). The language of a reply is told by lists of common words of six (`SpokenLanguage`). And five
files mend the links the model writes: an address a few letters off, a site written bare, a note linked on every line, a
line whose page is found by the words they share. `refactor/chat-says-in-codes` made the model say all three in a form
the code can read: a day as a code, the language as a field of the reading of the request, a source as a mark.

Measured blind against main, the three together lost, and so did the days, and the days with the language. The
citations were then brought alone in `refactor/chat-cites-by-number`, reviewed and mended, and lost too (the figures are
in `docs/HANDOFF.md`). None was merged.

### Word lists outside the chat 2026-12-23

`fix/word-lists`. The developer: a list of words that decides something is fragile, it works only in the languages
somebody thought of.

- **Daily notes:** a vault whose format writes names (`dddd D MMMM`) got a second note in English beside "mardi 22
  décembre 2026". The languages are now learned from the notes there are. Only the computer's locale has its regional
  names, a format with no year is not read as a date, and a new vault's first note is in English. A day's note is first
  looked for among the ones listed, whatever mix of languages names it. Languages that read the vault alike ("23
  octubre" is Spanish and Catalan) write only the names they agree on; the others are in English, unless one of them is
  the computer's. The same holds where English reads every note: "3 November 2026" is German too, and on a computer in
  German the next month is "Dezember", even if the vault was in English. A note of another month tells them apart, or
  its capitals (Dutch writes "november"). A mark after the number ("3.") is learned from two days or more. A vault that
  cannot be listed gets English, as before.
- **Clips:** words in class names (`cookie`, `share`) took out content, "cookie-recipe" too. HTML's and ARIA's roles,
  and the exact names of a few programs (MediaWiki), decide now. A menu with neither stays in the clip: more text, never
  less. A trail is two links or more, each above the next, before the first sentence: one link alone stays. As the text
  of a page changed with it, a clip keeps the version of the reading (`article-hash: "2-…"`), and an update that finds
  another only notes how the page reads now, unless a part of the article was replaced. So what a page added or took
  away whole between the clip and that update is not told, and comes in with its next change; and a page read otherwise
  inside a part (a heading without its "edit") is told as changed though it is not, as it looks the same as a word the
  page changed.
- **Settings:** 181 phrases became one line for each setting, chosen by the model from the question. The setting a
  reply names is no longer shown: it took a second call.
- **Search:** the Spanish stemmer read every language. Each note is read in its language into one field, so a word
  weighs the same whatever the language of its note, and a word of the question is looked for as each of the vault's
  languages reads it, against the notes of that language alone. A note too short to tell is read in the language most of
  the vault is in. Lucene has 36 languages; in Polish, Ukrainian, Chinese, Japanese or Korean the words are kept whole.
  A note of two languages is read in one.
- **Mentions:** only the English "'s" was taken off. An ending with no apostrophe (Finnish "Rosan") is still not seen,
  and "Brien" is seen in "O'Brien": it is a suggestion, the person accepts it.
- **Cards:** "yes", "no", "sí" and "si" were the words of a flag. YAML's own stay in the code; the model that sorts
  each card tells the rest, and a card it cannot sort stays, as before.
- **Auto-Test:** ten ways of writing two amounts. No program reads "dos tazas y media" without a list, so a person reads
  those replies, and the rest of each case stays automated in one of its own. One more case asks for an amount in
  digits, and its figure and unit are checked.

Left: `PluralForms` (-s, -es) and `MemoryLines`, which need a stemmer the chat passes in, so the chat's pull requests
come first; `CardLimits`, the developer's exception: a card could carry the words of its sentence around each figure
and the model say whether the answer keeps their limit, one call a card with a figure, measured before the list goes;
and some words the Auto-Test looks for in the chat's replies (`HANDOFF.md`). On 2026-12-26 those of 3.3-10, 3.3-11 and
3.3-20's greeting became a check of the reply's language, and 3.3-19 gained one.

On 2026-12-28 the branch was set on the chat's checks (#390). `MemoryLines` keeps no words since then: a turn is given
the whole memory. `PluralForms` is left in the chat's search of the notes alone (`SearchTool`).

The review of that branch found five things, mended the same day:

- **A word of several terms:** Persian parts a word at the mark that joins its halves, and only the first was looked
  for. The word is now looked for whole, its parts together and in order (`LuceneVectorIndex.wordQuery`).
- **The computer's language** was read from the JVM's default locale, which the app replaces by its own language. It is
  kept from the start in one place (`ComputerLocale`), which `AppLocale` reads before it replaces the other.
- **Days named in words were slow to tell:** each name that only starts like a day was tried in every language of the
  calendar, twice: 2,000 names such as "2026-12-23 Reunión con Ana" took 3.8 s in CI with `YYYY-MM-DD dddd`, and 9.5 s
  with `ddd`. What names no day or month in any language is now told in one look (`MomentFormat.shapeOf`), in 0.08 and
  0.05 s, and such a note no longer hides that the others are in the computer's language. Reading the names of all the
  calendars takes about a second, once a run, and 2,000 days named in words half a second or more, so the sidebar opens
  without waiting for them.
- **Digits:** "٢٥ ديسمبر ٢٠٢٦" was read as no day, and today's note was made a second time. Digits of any script are read,
  and a new note is written in those most used by the vault's days, in its template too. A format without names
  (`YYYY-MM-DD`) has them as well, so making a note lists the vault whatever the format; opening the vault does not.
- **English was told by 33 words,** Lucene's own list for it, against some 90 to 300 of its neighbours, so "I have her
  recipes" was Danish. It is now told by the list of the same collection the others come from, and ties are the
  vault's.

Two ways to a second note for a day were left, and closed the same day by one rule instead of a list of marks or months.
A mark of punctuation in the format is read as any mark, so a day with "،" for "," is opened. A note that no language
reads and that has the day's numbers in the format's places is asked about before another is made (`PossibleDays`,
`NotesError.DayUnclear`): the months and weekdays that are known still tell it is another day's, and one nobody knows
may be any. The chat's card asks it too when it writes in today's note (`ActionProblem.DayUnclear`): the person says
which note is today's, or a new one, and the card's changes are made there once. Before, they were not made and the
chat said there was no note called "". Pressing Today lists the vault once, where it did twice when days are named.
A new note is wanted for the day the question was of, so one asked before midnight and answered after it is asked again
where the new day is in doubt too; and the card asks nothing once its changes to today's note are left out of it.

### Third review of main 2026-12-22

`fix/main-review-3`, the second round of the cycle: eight reviews of the merged main found 36 defects, none that closed
the window or opened a hole, five that could damage text or keep it from being saved, and 14 that gave a wrong result
in normal use. The worst was the oldest: opening another vault with Ctrl+O skipped the question about unsaved text,
because it had its own way out of a vault. The rest shared a few causes. Something looked up before a wait was used
after it (where to paste a picture, the chart under a press, which row is chosen). A thing written in one place was
read otherwise in another (an embed's caption, a relative wiki link, a day with no year, a list cut short without
saying so). And the chat spoke of notes by the name they had before its own card moved or changed them.

The result was reviewed again and gave twelve corrections. The largest: a remote that takes the notes brought in and
then no push left the vault with another repository's notes, so an attempt is now remembered in the vault's own Git
settings and taken back whole, even after the app closes half way (`JGitStart`). Patterns that repeat a group ran out
of stack on lines of a few thousand characters; they are possessive now, checked against the old ones.

### Review of main 2026-12-22

`fix/main-review-1222`. Six reviews of main by area, after the redundancy round, found 35 defects. Most came from two
causes. One was a text held by something shorter lived than what it belonged to: a title in its composable, the
editor's effects in a screen that was not showing, a queued rename that rebuilt the past from the tree as it was now, a
new note's path copied in the steps that used it. The other was a check and its write with room for another write
between them: notes, study cards, a sync's merge. The rest were single rules that were wrong: tags in a list of several
lines read as none, unknown canvas members dropped by the codec, French told as Spanish by the words they share, a link
judged by an index that never holds charts or new notes, sums done again inside a time. One old test changed: a note
written between a sync's commit and its merge used to stop the pull, and is now kept beside the remote's.

Four reviews of the result, before it was pushed, found 15 more things to correct, four of them brought by the fixes: the
first language fix added words to every list and stopped telling short Spanish ("busca la receta de arepas"), so the
rule changed instead and the words went; any word between two figures passed for a time, so wrong sums stayed; a note
that had failed to load asked about a change on disk; and a very long line made a Windows note count as mixed. The
queued renames were redone: each update now rebuilds the vault as it was at its own rename.

### Redundancy in main 2026-12-21

`refactor/redundancy`. Two reviews of the whole of main looked for what is written twice: about 150 findings, then a
second pass over the result. One copy of each now: folder names and broken links for the chat, dates in ISO, words
without accents, the file size limit, the guard of a SQL query, PNG and SHA-256, menus and popups of the design system,
the packaging workflow (`package.yml`), and the fakes and steps of the tests. `ModelTier` joined `ModelSize`, and
`ClipError` joined `PageProblem`. Where the copies disagreed the better rule stayed, for the bugs that hid in the other
one see `CHANGELOG.md`. The reply language stopped being "Spanish or not": it is a locale. A turn's task stopped being
one string with markers split again in ten places: `TurnTask` holds its parts and writes the text the model reads.

A third review (2026-12-22) read everything for bugs, leaks, patches and code that could be shorter, about 40 findings.
Most of the bugs were a failure shown as done (undo, tags, study answers, charts) or typed text lost while a write was
running; the leaks were pictures read whole and kept, a text cache for each feature and a sync that outlived its vault.
The review of the chat before measuring found three rules of this very round that would have answered worse than main:
the subtotal of a count, the notes found by their properties, and too many notes read at once. They went back. The
measurement found two more, the accents of a long note's words and a notice that led to an unasked change.

A last review, with the pull request open, read the whole diff in five parts and found no blocker. Fixed from it, each
with a test that fails without the fix: a draft that outlived its saves (`EditorSaving` now tells `EditorViewModel`
after every save, load and answer, and one with nothing unsaved is forgotten there), a late rewrite that answered a
draft's question, a flush that failed and closed as if all was kept, the web's search carrying the dropped file's text
(`TurnTask.searched`), sections already clipped that would have stopped getting new pages (`FindSectionUseCase`'s
`isClipped`), the subtotal of a count stopping at the first word of the task that splits the lines, a chart's failure
hidden by another's save, and About asked for twice on macOS (`WindowDialogs.asked`). The setting a reply of Ask about
Settings names is shown again: this round had dropped it by mistake.

### Answer quality

`docs/history.md`, "Answer quality". What the chat's answers measured on the answer evaluation set (3.4), item by item
of M3: no step beat 3.2's single call (3.5), so none was built; Deep answer's three drafts and a vote (3.6) were taken
out on 2026-11-26, never better than one draft on Gemma; the plans of actions (3.9), web clips (4.4), agent mode (4.7)
and the chat probe, which talks to the chat as a person does, were measured the same way. The chat's replies are
evaluated in English and Spanish.

### Web pages read by a browser 2026-12-28

Three ways were tried on 45 pages: the plain download, Lightpanda and Chromium. The developer chose Chromium alone, for
the chat and the clips, with no second way to fall back on. Finished means `load` and `networkAlmostIdle`, 20 seconds
at most. A page took 4.1 s in the middle and 11.8 s at the ninth of ten; the browser holds 172 MB at rest, 444 MB in the
middle and 1.5 GB at most. Seven of the 45 pages refused it.

Large documentation, timed on CI with Kotlin's: its 509 pages are counted as before (one page and the site's index are
read), in 13 s instead of 1, nearly all of it the first page being drawn; 100 of its pages, which the site gives as text
files, are read in 42 s instead of 13. Pages that have to be drawn take about 4 s each, one after another as before.

In 8 of 11 pages with a fact missing, the fact was in the page and Readability had dropped it: it scores blocks by
their prose, and a list, a table or a price has none. `HtmlArticleExtractor` takes the page's `main` when it holds the
title, else the whole body without what the page marks as around it. On the 45 pages, 34 read whole instead of 27 and
104 facts of 122 instead of 85; on 20 pages chosen before the change, 15 of the 16 that could be read instead of 9, and
49 facts of 53 instead of 34. With the browser the parts React streams are put in place by the page's own script, so the
code that did it (`StreamedParts`) is gone.

An independent review the same day gave back what stands inside a text and was taken for the page around it (a note in an
`aside`, an alert, the panel of a tab not chosen, an article inside a form) and the articles of Chinese, Japanese and
Thai, whose words are now counted by their characters. On the same pages as they were saved: the same 104 facts of the
45, 50 of the 20 instead of 49, and more of the text of six. Read again that day from CI, whose address more sites
refuse (16 of the 65, Wikipedia among them), the 49 pages read gave 131 facts of 148; of the 142 they gave as saved, all
that were missing had changed on the page but one, written inside buttons.

With no order against downloads an installed Chrome wrote no file on Linux or Windows; it is given all the same. On
Windows a browser leaves in 0.2 to 1.5 s once its pipes close; one that had to be ended kept its files up to 2.8 s more,
so deleting its profile waits for them.

A second look the same day found that a browser which stopped reading would hold the turn, Stop and the exit, as what
was ordered was written by who asked for it. It found too that, when the only page ticked refused, the chat said the
notes did not hold the answer. Of 65 pages read at the developer's computer 12 were refused, Wikipedia's with a 429
that was over minutes later: that has a reason of its own. The pictures of that end showed the sources with no title,
as three boxes of the chat said theirs to screen readers alone.

Measured with the chat on 54 open web questions against the download, two blind judges had the page questions 11 right
of 13 instead of 8, and the usual ones alike, though the download's answer was liked better in more of them. The pages
of those were read again by both readers from the same copies. They were pages the sites refused the browser, or the
model's own words. The reader had one part in its text, and it stays: without a `main`, a site's menu, search and offers
come before the article in what the model is given first.

The chat was measured again on the finished branch (12B, 2026-12-29), two blind judges reading what differs; where they
disagree both numbers are given:

- The pools: 782 right of 874, as main, with no verdict moved. The 133 usual conversations without the web are the same
  word for word, and so are 25 of 25 recorded web conversations given the same pages.
- 54 live web conversations, both sides on the same night: 12 the same and 42 different. The browser's answer is better
  in 13 / 11, the download's in 6 / 4, and 23 / 27 are ties. Right 31 / 30 against 28 / 28, wrong 2 / 4 against 4 / 6,
  false facts 3 / 2 against 9 / 8. 14 of the questions were chosen knowing which pages need JavaScript. In the round
  before, at another hour, the usual questions went slightly to the download: the live web moves it.
- The 25 usual web conversations, the browser on the live web and main on its saved pages: 16 differ, 7 better with the
  browser, 5 in main and 4 ties. Right 12 / 13 against 13 / 14 and none wrong. False facts 7 against 1: six are links of
  one answer to pages it cites without having opened them, real links inside a page it read.
- Of the 58 that differ in both, the browser is right in 43 / 43 and main in 41 / 42.
- A question takes 40 s instead of 30. The browser takes 390 MiB in the middle and 1,722 at most, and at least 6,990 MiB
  stayed free with the model loaded. 37 pages were not read: 36 refused by the site and one too slow.

Twice in CI a test that reads a page with no end ran out of memory. The tests of `app` held 484 of their 512 MB, 467 in
main, as Konsist keeps every file it parsed until its process ends. The architecture tests now run in a process of their
own (`:app:architectureTest`), which leaves 210 MB, and Kover's line coverage is the same (92.9 %). The app had its part:
a page given back to the browser was copied once more for each object around it, and the text being read was copied each
time it grew. The tests of those pages now pass with 40 MB, where they needed 48.

### Web links checked 2026-12-29

Measuring #441 showed two faults the chat had before it. An address copied into a text for a note came out altered in
one small place, and led nowhere; the page had been read a turn before, so the pages of the turn alone would not have
told. And an answer gave as its sources six links it had only seen inside the page it read. Two rules looked at links,
each at a part: `AnswerLinks` kept in an answer any address on a site the turn had seen, and `PageLinks` set back one
that differed from a page's in a tenth of its letters or fewer, which is a guess and never saw a text added to a note.
`WebLinks` takes the place of both and asks where an address is from. The model's prompts are the same and no call is
added.

Its first form did more: it took a line's words away with a made-up link, set queries aside, corrected labels and moved
links to the only page that held them. Its review found a list's titles lost and a link's words led to another page, and
the model's run of the 54 open web conversations a list's link moved and another lost. All of that was cut: a known
address stays, but for a source only seen in a page, and the words of an unknown one always stay. That run also showed
the altered address labelled "site", the word the prompt shows, so that word cites a page too.

A second review found a right link made wrong by what was left: a blog says "the official site is" beside its link, and
the answer's link to that site became one to the blog. So the page is cited only when it says the line apart from that
link, as a page does with its list of sources at its end. It also found an address written whole sent to another page of
its site, which now loses its link instead; an altered address with no label is lost with it, by decision.

### Tests that check 2026-12-29

`fix/tests-that-check` mends what a review of the whole project found in its tests, its build and its CI: tests that
passed with a wrong app, or failed with a right one.

- **Results kept from before.** Gradle keeps a test's result while its inputs are the same, and three tasks read files
  no input named: `:auto-test:test` the smoke cases, `:app:architectureTest` the documents, and `:app:jvmTest` the
  sample data of `smoke-data/`. With a case nobody wrote in `MVP_SMOKE_TEST.md`, a document deleted and a smoke note
  changed, the three said UP-TO-DATE and passed. The nightly build, which is there to run everything, could take its
  results from the day before.
- **Cases a wrong app passed.** 1.14-02 and 4.7-01 read the note they compare with after what must not change it, and
  4.2-05 took the word GitHub from the steps beside Sync, there before anything is asked. 1.13-02 and 2.7-01 were two
  more: the row of the tree, and the note the graph opens around, passed for the bookmark and the note chosen. Of the
  five, 1.14-02 is the mildest: on an app that saves a number that is not one, that check passed when the save came
  first, and the case failed at its next line all the same.
- **Cases that failed at random.** On an app made a little slower at one step, three showed why. 1.13-04 dragged the
  tree's folder when the bookmark was not there yet, told apart by its height; 1.18-04 typed in the open note before
  the switcher opened; 1.4-04 pressed Enter before the folder's name could be typed, which on macOS is another rename.
  The causes of two are read from the code and CI's logs, not repeated in the app: 2.7-01 clicked a button that was
  moving; 2.11-01 went through every list of the window, and on a slow Mac the first ones took the ten seconds. 4.7-01
  failed always: it looked for the steps on screen, and they fold when the reply ends. No wait is longer: each looks
  for what it means, by a tag where the same name shows in two places.
- **CI.** Each merge cancelled the checks of main still running, so main's Mac often had no result; a pull request of
  documents alone waited for a Mac and a Windows to do nothing; and a job that hung had six hours to end.
- **The commit hook** formatted the files and staged them whole, so what a commit had left out went in with it.

### Lost text 2026-12-29

A review of the whole app in six parts found 68 fragile points. The first pull request (`fix/no-lost-text`) took
eleven of the twelve that could lose text or files:

- What was typed under the question about a note changed outside, or while the disk refused it, was only in memory; the
  draft was written on leaving the note. A property's change, and a template's, was dropped without a word there.
- At 20 seconds the page was taken as it was, and an update wrote that part of it over the whole copy. The browser says
  whether the page fired `load`; a share of the old text was not used, as pages do get shorter. A page that fires it
  and only then asks for its text still passes for whole.
- A frontmatter line that is no YAML was counted as part of the property above it, and went with it.
- Two names that differ only in case became one file on macOS and Windows, and the next commit lost the other. So did a
  note renamed in case on one side and edited on the other, which the review of the pull request found.
- Only the notes that name a moved folder had their links read, so a name that two notes share came to open the other;
  and a link by such a name was never rewritten, so it was lost when its own note moved further away. A rename still
  leaves it. A note that could not be read was not counted among those left.
- A note's path was matched in any case, so on Linux "Keep mine" on a deleted `Ideas.md` wrote over `ideas.md`.
- A watcher that did not start, or stopped, asked for one last look at the vault. After Restore, the open note's watch
  compared with a look from before it.
- A daily note was made before its template was written, and stayed empty if that failed. One whose template could not
  be read was made empty and told as made.

The twelfth, a synced file grown past 100 MB that leaves the other devices, was tried and left out: to keep there the
last version that fitted, the large file had to be moved out of Git's way at each pull, and a second Notekea on the
vault, or one killed midway, could lose it here. A sound way would merge in memory and write only the paths that are not
large.

### Sync loses nothing 2026-12-29

A review before the release tried bare JGit calls against real repositories; each fault was then shown by a test on two
vaults and a remote that failed.

- **A file grown past 100 MB** was taken out of the repository, and the commit said it was deleted. When the remote had
  another new commit, the rebase checked the old version out over it, now ignored, and replayed the deletion: it was
  lost on its own computer and on the others. It stays in the index as it was last committed. Its deletion here is not
  synced either: what is left out is left out whole, and a rename of it would otherwise delete it elsewhere.
- **JGit protects an untracked file from a checkout only when it is not ignored**, so a pull wrote over ignored notes.
- **The first pull moved the branch and then wrote the files.** Killed between the two, everything not yet written was
  missing against the new branch, and the next connection committed and pushed that. `VaultMove` writes the files first
  and names its goal in `refs/notekea/moving`, so any cut is finished, or undone when the connection is given up.
- **The rebase went away with this.** It kept the history in one line, but wrote the remote's files and then replayed
  each commit, half way for as long as it took. A merge made in memory writes once.
- **A pulled `.gitignore` came before the files it had kept out**, so a private file kept beside the remote's was no
  longer ignored, and the next sync shared it. What is ignored is now settled before anything is written.
- **What counts as many deletions:** more than one, that the app neither moved nor deleted (`AppRemovals`, a list beside
  the repository) and whose content is in no new file of the vault. A share of the vault or a number of notes would be
  a guess; who made the deletion is known. One is let through, as a person who deletes a note in the file manager means
  it. The app's own trash is the system's, so looking there was not possible.
- **Found by the review of the pull request:** hidden files were not asked about, so the vault's settings lost with its
  notes were deleted everywhere after "Bring them back"; what the app moved and put back stayed recorded, and explained
  a later loss; a note lost between the question and its answer went alone in the next commit, as a deletion. Bringing
  back now takes all that is lost by then.
- **Found by a second review, which ran two and three computers at random**, killing the sync and filling the disk at
  every step (`SyncAtRandomTest` keeps a small part of it):
  - Git takes one length and one time for "not changed". "Keep mine" moves the copy with its time, so a version of the
    same length written in the same tick was never committed. A commit now reads every file (`VaultFiles`), as the
    writer cannot be known: a rename, a restored backup and a note from a template all give a path another text. What
    that cost, and how it is not paid each time, is below.
  - `VaultMove` read the files once and then trusted that. What is in the way is now taken out first, inside `.git`,
    and read there (`MoveRoom`): only the text it had read is let go.
  - The name an ignored file was kept out by was worked out twice, with deletions between. It is now moved at once.
  - A first connection that failed went back with a hard reset, which writes over what is saved meanwhile. It goes back
    with `VaultMove`, and remembers which ignored notes it moved or found the same as the remote's. What was committed
    after the start of the attempt was taken for the remote's, and was lost with it (`JGitStart.saved`).
  - A repair set aside only what Git called modified, so what the person had staged went with the reset.
  - A file left out for its size kept its old name in the repository for good, also when no other device had it.
  - Bringing back missing notes, cut short by a full disk or a kill, left the last one looking like a deletion of the
    person's, and the next sync took it from every device. `refs/notekea/returning` now remembers the answer.
  - "Keep mine" copied the other version to the trash and then wrote over it, losing what was saved between the two. The
    note itself now goes to the trash.
- **Found by a second review from outside (2026-12-30), which used ordinary `.gitignore` files and the person's own Git:**
  - Four places named a conflict copy and only one knew of private notes, so an ignored note was shared under its new
    name. There is one place now (`VaultBeside`).
  - `.gitignore` was settled like a note: theirs won, ours went to a copy Git does not read, and all it kept out was
    pushed. It is joined, and before a move the notes that would stop being ignored are written down as private.
  - A pull that failed between two `.gitignore` files, or between the old one and the new, left the vault with rules that
    were neither side's, and the next commit shared an ignored note (random seed 380843). Privacy was judged by the start
    and the end of a move only. It is judged at each commit now, against the lists of the last one.
  - `info/exclude` loses to the vault's own `.gitignore`: with one that lists what to sync, the trash was pushed.
  - Locks older than five minutes were taken for forgotten. A long `git checkout` is not, and a vault half switched was
    committed, which deleted a note on every device. Age says nothing; that the one who made it is dead does.
  - Two Notekeas on a vault took each other's room for one left by a kill, and a text was lost.
  - The repair wrote with a hard reset, which lost a note written again after the merge deleted it.
  - Recovery ran before every operation and any failure in it blocked all of them, commits of new notes included.
  - A merge the person's Git stopped during a fetch was committed with its marks: that is now looked at with the index
    held.
- **Found by a third review from outside (2026-12-30).** Each family was closed with one rule in place of a case more:
  - Git's library did not read a `.gitignore` as Git does: one saved by Notepad, with a byte order mark, lost its first
    line, and `private/` did not cover `Private/` where Git says it does. A private name that ended in a space, or held
    a line break, was written wrong. One reader answers every question now (`IgnoreReader`).
  - A `.gitignore` deleted or shortened by the person, their Git or a repair shared all it had covered.
  - A repair forgot what Git sets aside for a merge with `--autostash`, and replaced a note settled by hand earlier in a
    rebase. It worked out whose each version was; now all it replaces goes to the trash. It also undid a bisect and a
    row of picked commits, which it now leaves to Git.
  - A file the system marks as read-only could not leave the room on Windows, and from then on nothing was committed. A
    file with the name of a note's folder did the same.
  - An index in use when the vault was opened made Notekea forget the move it had to finish.
  - The push went to `pushurl`, which may be another repository, and connecting replaced the person's `fetch` lines and
    turned the signing of their commits off.
  - The random runs, given the person's own merges and rebases, found the rest. A repair killed half way put the version
    with Git's marks beside the note, and going back to the repository went on over a merge the person had since ended.
    A private note stayed where a repair brought back a shared one of its name. Notes staged and never committed were
    asked about for ever, as nothing could bring them back.
  - A last look found that Keep here kept only the files there were: the next note in that folder was shared. A commit
    wrote down files and a move wrote down folders; both now ask `SeenRules`. What a pull uncovered was asked about
    twice, as only a commit moved `refs/notekea/seen` on. To move it to `HEAD` after a pull would have been worse: the
    person's own Git may have brought a shorter list since the commit, and nothing would have compared it.
  - The random runs then found that Keep both shared a conflict copy the vault's `.gitignore` kept out (`*(conflict)*`):
    its new name was private only when Notekea's own lines said so of the old one (`NeverShared.isPrivate`).
  - `java.io.File.deleteRecursively` and `walkTopDown` go through a link to a folder. One put among what a connection
    sets aside in the trash had the folder it led to emptied, and its notes shared, when the connection was taken back
    (`JGitStart`).
  - On Windows a copy of the vault made during a sync stops at `.git/notekea-lock`, which the system lets nobody read
    while it is held: five tests that copy the vault to act as a kill saw a repository cut short. A real kill copies
    nothing, and the system lets go of the lock (`TwoComputers.leaveAt`).
- **What a commit costs** (mini PC, one edit): with 1 GB of images and videos, 157 s before this work and 50 s when each
  commit read everything; 0.02 s now. With 5,000 notes, 1.9 s, 0.8 s and 0.07 s. The first look after a commit reads
  once more what was committed: 4.3 s for 1 GB. To trust the time a file shows was refused, as a copy, a restored backup
  or a program can set it. The system's own change time (`ctime`, `ChangeTime`) with the file's identity cannot be set
  and moves with any write or rename; one read in the same tick as its change is not trusted (`SeenFiles`).
- **Tried and taken out:** an order of writing in `VaultMove` for a move that is let go. A move cut anywhere merges again
  from the same base, so the order changes nothing.
- **Settling a conflict** moved or deleted before it committed, so edits of the last seconds were gone.
- **Sync now ran in the Settings screen's scope**, so closing Settings cancelled it and the earlier status came back.
  The Auto-Test's case 4.2-10 found it, failing on a busy Mac. It and Stop syncing now run in the engine's scope.
- **Closing** waited for the preferences and the links, not for the bookmarks. **A token the keychain refused** lived in
  memory, and Settings said it was saved.

### Git settings half read 2026-12-30

`PersonalGitSettingsTest` failed once on GitHub's Linux: the second commit of a computer was not in the shared repository.

- **The cause.** `JGitSettings` gives JGit a copy of the person's settings with only what a sync needs. Loading it again
  emptied the copy and filled it name by name, while other threads read it. JGit loads a file again at each request when
  it was read within 2.5 s of its last change, and asks for it from the sync and from its own threads: the clean-up after
  a fetch, still at work in the next steps, and the other side of a remote that is a folder.
- **What was seen:** a push alone that failed with "URI not supported: notes:", the address the settings translate,
  which leaves what CI saw; and commits signed "Notekea". With a thread asking for the settings all the time, 66 of 304
  runs of the test failed, and none of 274 after the mend. With only JGit's threads, one of them paused while it filled
  the copy, 2 of 161. In 1500 with nothing but load, none: it needs a thread stopped at that point.
- **The first loading had it too,** with no change to the settings: the files looked up to date before the copy was
  filled, so a second thread took it empty.
- **A lock was tried first, and could stop a sync for good:** JGit saves what it measures of the disk in the background,
  holding its own file's lock, and asks for the settings meanwhile, while the sync, loading them, waits for that file.
  So nobody waits: a thread that finds nothing loaded yet loads it too, and a copy is kept only if it is still what the
  files' settings are. With no Git installed the copy was never loaded, and what JGit measured was lost at each start.
- **What it could do to a person.** A step that fails is told and tried again, and the note stays committed. The wrong
  name was not told. A file only `core.excludesFile` keeps out was not shared in 600 commits, as two readings decide it.
- **The test threw away what the sync returned.** It now checks each step.
- **Found on the way:** a vault whose repository could not be read counted as one with no changes pending, so the status
  said "Up to date" with a note uncommitted, above all in a vault that syncs by hand, where no commit fails first. Its
  second look first waited inside the cycle's lock, and held a click on Sync now and the next commit for 10 seconds.
  Case 4.2-13 failed on a Mac by it, 3 times in 48: the edit's own look came as the first ended, waited too, and held
  the click for 9.8 seconds of the 10 the case allows. With the wait outside the lock, 48 of 48 passed.

### Text kept right 2026-12-29

Points 13 to 32 of a review that looked for fragile code in the whole app. Each was first shown by a test that failed.
The rules taken out, and why they were there:

- The blocks shared by three in five of a section's pages were deleted, and runs of short lines, since 2026-11-11: the
  article was then taken by Readability, which read the menu of some documentation (Traceloop's) as text. The extractor
  now drops what a page marks as around it. The rule took headings and commands several pages have ("Parameters"). What
  may come back is a menu the site marks in no way.
- Tried and left out: a block a page says twice kept each time (`distinct` came from a selector that gave a list's item
  and the paragraph inside it as two), and a table's cell drawn over several rows or columns written in each. Of 54
  questions to the web the blocks changed 18 answers and the tables 11, and both judges counted more errors than main's
  with either: the cause a person asked for left out, a height said to be of a page that gives another.
- A space before a point was deleted, whatever came after, to tidy the pages that leave one there: "Install .NET" lost
  it. It is deleted now only where the mark ends the word. Keeping every space, tried first, changed what the model
  reads of most pages, and the judges counted one error more than main's.
- An empty list of DuckDuckGo was "nothing found" unless its page held the words of a challenge. Now only its own "no
  results" is.
- An embed was resolved by one class and a link by another. For a name two folders share they disagreed, so a rename
  left the embed alone on purpose ("it may not have meant it"). One rule decides now, and the rename follows it. The
  order is the one notes were shown by: the note's folder, its attachments folder, the closest to the root. A Markdown
  link still leads to the root's before those: the resolver is told which of the two it reads.
- A tag no note has made a query that finds nothing. The person who describes one is now told, with the closest tags.
  The chat's `find` said so too at first, in place of the query it ran, and was put back as it was after the pools.
- A source the model cites by the word its prompts show, "site", with an address copied wrong, was left as that word
  alone when no single page was opened on that site. The judges of the measures counted it as an error. It leads now to
  the opened page that says the line, as a source only seen inside a page does.
- A new folder's name field closed by itself in the Auto-Test on the Mac (1.4-04), before this round too. A change of
  another note, told before the folder just made was, brought a tree without it. Its row left with the field, which
  takes the name typed so far when it loses the keyboard. The entry being named stays now in the tree that arrives.

### Fewer lines 2026-12-29

The developer asked for less code that does the same. A preview for each component, asked for since the first screens,
cost about 7,000 lines with its imports and samples, and the gallery already shows the components. The layout of one
argument a line cost 16,000, and comments that told again what the names say 18,500. That no code changed was checked by
comparing its symbols, without white space or comments, before and after; the tests then ran whole.

### Folders as modules 2026-12-29

The features stood beside `core`, `di` and `shell`, and the parts of `core` used each other in circles: `notes` with
`preferences` and `presentation`, `platform` with `data` and `presentation`. The circles went by moving the few files that
made them: a path and its name's key to `common`, the properties a new note starts with to `notes`, the documents' content
store to `notes`, and a setting held in memory to `platform`. The moves, the packages and the imports were written by a
tool that is not in the repository.

### Ghost 1.3.6 2026-12-29

Ghost 1.3.5 read each byte of a letter such as "á" as a letter of its own when the text also held an escape, so three
readers took the bytes and read them as a text again: `GhostChartCodec`, `GhostModelJson` and `DevToolsData`. 1.3.6 reads
them right, and their tests, with accents and escapes, pass with Ghost's own functions.

### Licences and presentation 2026-12-29

- **No installer carried a licence.** `NOTICE` named the fonts, the icons and the embedding model alone, About sent to
  `LIBRARIES.md`, which has no licences, and the texts in `composeResources/files/licenses` were read by nobody. The jars
  of 11 libraries have no text of a licence that asks for one (MIT, BSD), so theirs is kept in the repository, from each
  project's page. A plugin was not used: those that exist list the licences of the POMs, and what was missing was the
  texts inside the jars and the native libraries.
- **The review of the same day** found that a POM that could not be read passed for one with no licence, and shipped
  unsaid when the jar had any text: the build now says which POM. A jar's `NOTICE` alone passed for its licence. The
  texts of two libraries that Skia adds on Windows alone, D3D12 Memory Allocator and SPIRV-Cross, were missing, as only
  the Linux library had been read; so was a font it carries on macOS.
- **The Windows app had nothing for screen readers.** `jlink` keeps the modules the code names, and no class names
  `jdk.accessibility`, which Java loads by its name when the Access Bridge is on. Compose's documentation asks for it.

### The app says what it needs 2026-12-29

- The rule that recommends a model ended in "else the first one", from when the smallest model ran on 8 GB. When the
  catalog became the 12B alone, a computer of 8 GB was told that it fitted, downloaded 6 GB, and was then told to choose
  a smaller one, which does not exist.
- A video's card asked FFmpeg for its picture through the same call that compresses, which downloads the tool when it is
  missing: opening a note was enough. Showing asks now only for a tool that is already there.
- Compressing a video downloaded the same tool as soon as the video was dropped, with a banner and Cancel but no question.
  The developer asked for a yes first: the compressor tells what there is to download, and the editor asks before starting.
- The first errors by type looked only at `FileSystemException`, but JGit opens a note as a stream, which throws
  `FileNotFoundException` when the note may not be read. A full disk is a plain `IOException` with no type to tell it by,
  so the sentence no longer guesses at the disk: the details hold what the system said.
- A push turned down for "another reason" is a race of two computers, a protected branch or a secret GitHub refuses: it
  is tried once more, and what the repository said (`PushResult.getMessages`) is kept.
- A missing picture was remembered for as long as the note was open, also when only FFmpeg was missing
  (`EditorAttachments.forgetMissingPictures`).
- The question of FFmpeg was kept in two places, the note's state and a deferred answer. A note opened while it asked took
  the state away and nobody gave the answer, so the lock was held for good and each later big video of that pane waited
  without a word. The state is now the only place: the wait ends when the request is accepted or is gone from it.
- The errors of a sync kept JGit's message as the text of the interface, because only four causes had a type. A push the
  remote refuses was an `error(…)` like any other, so one refused by a protected branch was tried and told as one that
  only came late.
- The privacy text was written before the web search, and `GUIDELINES.md` §13 and `agent-web.md` kept the design of
  2026-11-15 (a first search asked, only approved pages read, Brave Search) after the decision of 2026-12-07 changed it.

### Ready to release 2026-12-30

`chore/ready-to-release`: what stood between the code and a tag, and why the nightly was red for eight nights.

- **Version.** It was in three places that disagreed: a v1.0.0 build would have said "0.1.0-alpha (v1.0.0)". The tag is
  the only source now. Candidates were numbered 1.N.k, so m5-rc1 would have been 1.5.1 and 1.0.0 an older version than
  it, which Windows and Debian refuse to install. They are 0.N.k now. m1-rc1, the only one published, was 1.1.1: it has
  to be uninstalled first.
- **The nights with no Mac.** On five of the eight, GitHub ended the macOS jobs with "The job was not acquired by Runner
  of type hosted". They never started, so nothing in the workflow could run to tell it apart: the summary of the run
  shows those jobs as cancelled, and a failed one as failed. It is left so.
- **ConcurrentModificationException** (1.5-17, 1.8-15 and, on 13 December, 1.4-08) was the Auto-Test's, not the app's:
  the app added to the list of what it had opened while the case compared it on its own thread. The lists can be read
  while they grow now. It took so long to see because Test Buddy kept the exception's name and lost where it was thrown:
  a failure keeps its cause now.
- **1.12-03** was the app's. The template list took the keyboard once, when it opened, and the editor of a note just
  opened asks for it for some frames. When the editor asked last, Enter went into the note under the list. The quick
  switcher and the tag list share the component. While one is open the keyboard does not leave it.
- **`GhostSerializerMemoryRunTest` on Windows** (30 December, once) is most likely the same fault. It waited two minutes
  for its second note, asked for in the quick switcher as soon as the first one's text showed. The switcher waits for the
  search of what was typed before it opens a note, so the note is only lost if Enter goes elsewhere. The log does not
  say where it went.
- **The browser's tests on Windows** (`PageBehaviourTest`, `ChromiumPageFetcherTest`) failed when they ended: Windows
  holds a program's files for a moment after it ends, and the test deleted the profile in one try. The app already
  expects it, and leaves such a profile to its next start.
- **`EditorCursorMoveTest` on Windows** (30 December, once): a likely cause, not a proven one. Drawing the page after a
  turn of the wheel threw an `IllegalArgumentException`, and the log kept neither its message nor its place. 600 runs
  did not repeat it. A headless scene runs its effects with no thread of its own, so the scroll, which waits 50 ms for
  the next turn of the wheel, went on in the timer's thread while the test drew in the window's. Every scene is made by
  `headlessScene` now, which keeps them in one. It may explain other unstable screen tests. The app was never so: its
  windows run in one thread. A failed test also prints its whole trace, in every module.
- **`NotekeaRootLinksTest` on Linux** (31 December, once): its folder could not be deleted. The start screen asks
  whether the graphics card can be used, which unpacks the AI's library in the app's folder, and stopping the app does
  not stop that. In a JVM where nothing had unpacked it yet, it still wrote there after the end in 6 of 36 runs, and
  the delete failed in one. The test waits for its background work now, and in 36 runs nothing was written after it.
- **Two palettes at once.** Since an open palette holds the keyboard, one opened over another left it in the one below,
  which nobody saw. `Palettes` opens them all, and closes the others first.
- **The testers' answers** had no version, so a second candidate would have opened at the last case and reported the
  first one's answers. They are kept, with the report, in a folder for each version.
- **4.2-01 on Windows** (eight times from 27 November to 15 December, none since): the sync of a vault just connected
  opened its own watcher of the folder, and an edit written while Windows was registering it was not heard. Since 22
  December one watcher, open since the vault is, serves everything. That this was the cause is read from the code and
  the dates, not reproduced.
- **1.8-03** (five times on Windows to 5 December, once on Ubuntu on the 9th, none since): not explained. The PDF's card
  was clicked and its tab did not open; the logs of the first five keep no message. Its neighbour 1.8-04 failed until its
  click was moved from under the toolbar, on 18 December, and the cards were made anew that day.
- **None of today's code:** 1.10-07 was a branch that took a rule out to see its tests fail, and 1.9-06 was fixed on 26
  December.
- **`RetrievalEvalRealModelTest`, 25 of 30 on Windows, is open.** It was 27 of 30 on every system until 27 December and
  26 since the search's languages changed, on the 28th, over a baseline of 25.8. The night it failed, that machine's
  processor rounded otherwise and one more question fell. The baseline is right to complain: the search lost a question.
  Mending it changes what the chat reads, so it is measured apart (`docs/HANDOFF.md`).
- **Issue #103**, tabs hard to drag on macOS with several open: each tab was measured by the part of it in view, so with
  more tabs than fit, those out of view counted as passed and the tab landed far from where it was let go. Fixed on
  22 December for another report (659d2c584, `TabStripScrolledDragTest`), and nobody had tied it to the issue.

### The review of what ships 2026-12-30

`fix/review-build`, from the review of the whole project before the tag m5-rc1.

- **The `.deb` did not install on the systems the README named.** jpackage asks `ldd` for every library the app loads,
  those loaded by others too, and writes the packages that hold them on the machine that builds. Built on 26.04 it asked
  for names that Ubuntu 22.04 and Debian 12 lack (`libasound2t64`). Building on 22.04 only moved the fault: the nightly
  then found `libpcre3`, which GLib needs there and 26.04 lacks. The names had been checked only from a package built on
  a newer system. Now `DebDependencies` reads what the app's own files name (`DT_NEEDED`) and writes those packages, with
  both names where one was renamed; each package brings what it needs itself. The newer name goes first because the old
  one is there only a virtual package, which others give too.
- **The nightly installed it only where it had been built.** It now installs and starts it on five systems.
- **The card the AI could not use.** The hardware was read from the driver (`nvidia-smi`, `/sys`), which does not know
  whether llama.cpp's library opens. It does not on a glibc before 2.38: the model then ran on the processor, set up for
  a card and with no notice that it would be slow. The engine lists what it can use, and it is asked now.
- **Crash reports** cut long lines because a message could hold the person's text, which left the start of it, and the
  issue form said there was none. Messages are left out. `Throwable.stackTraceToString` has no way to do so, so
  `ErrorTrace` writes the same lines.
- **"The report could not be saved"** was said of one that was: deleting an older one shared its `try`.
- **The crash form's label** did not exist on GitHub, which drops it without a word. It uses `bug`.

`fix/review-build-2`, stacked on it:

- **Notekea QA copied every vault for every case,** which is hundreds of files each time, and carried vaults that only
  the chat's evaluations read. A case now gets a folder when it asks for it, and the package holds the six vaults the
  cases name.
- **The run's events shared the output with everything the app prints.** A line a library left half written swallowed the
  event after it, and a case with accents was read wrong where the console is not UTF-8. The events have the output for
  themselves, in UTF-8; what the app prints goes with its errors, to the run's log.
- **Notekea QA wrote in Documents before it showed a window.** macOS asks for permission there, and with a no the
  app closed with nothing said. Its folder is in the home folder.
- **The installers took the sample vault as it was on the disk,** with the notes a person had written there while
  trying the app. `fromTracked` leaves out what Git does not hold.
- **The rules named classes that never existed** (`GitSync`, `NoteRepository`), a tray icon there is not, and
  English as the only language.
- **Vulkan's loader was asked for by nobody,** as the library that names it is inside a jar. Without it the chat runs on the
  processor and says so. The `.deb` recommends it, and the libraries inside the jars are read too.
- **A browser's profile stayed until Notekea ended.** When Windows held its files for more than the 5 s that closing waits,
  every later start of a browser left it alone, as its owner, this same Notekea, was running. `BrowserProfiles`
  remembers those it closed and tries them again. It is the likely cause of the nightly's failure on Windows (30
  December, `ChromiumPageFetcherTest`: a profile left after 60 s of readings, each of which makes one of its own), not
  a proven one: the test did not say whose profile it was. It says it now, with the files held and the browsers running.

### A browser that died as it started 2026-12-30

`PageBehaviourTest`'s page that asks something failed once in a whole check on a Mac, without saying what it had read. It
says it now. Looked for with 160 readings one by one, most of them with the processor full, and 280 with 4 or 10
browsers at once: the slowest took 6.7 s of the 20 allowed, and every dialog was answered. One reading in the 280 failed,
and 3 of 800 more, all with 10 browsers at once, because Chrome had died before it was asked for any page:
`dyld: Library not loaded`, with the path of another Chrome's copy.

On a Mac, Chrome makes a copy of its app in a temporary folder as it starts (`MacAppCodeSignClone`), so that an update
does not break the signature of the one running, and deletes it as it ends. The program in the copy is a hard link to
the installed one. The system's loader took a Chrome that was starting for the one in a copy being deleted, and did not
find its libraries there. Notekea's browsers live for a few pages and need no copy: with it turned off none is made, and
1,000 readings with 10 at once had no failure, where 4 in 600 had failed. That the first failure was this one is likely,
not proven, as what it read was not kept.

That check also left a process on the Mac: a child that Chrome had forked and that never got to run its program, stuck
in the system's own code (`xpc_atfork_child`), with its dead browser's pipes open. It may as well be what failed the
test; the times of that check were gone. With a stand-in program, on Linux and on a Mac, two faults came out of it.
Closing a browser left what it had started running for ever, and the thread that reads the replies waiting with it. A
browser that died while a child held its pipe was not known to be gone, so each order waited its whole limit.
What it started is asked for only while it runs: once it ended, the system may give its number to another program, whose
own children would be ended (proved in the review with a program given the number of one that had left).

### The final review of the screens 2026-12-30

`fix/review-screens`: a review of the editor, the settings and the shell before m5-rc1.

- **Typing over hidden marks scrambled the text.** `MarkEditing` says what a change does in the offsets of the text
  before it. `KeepMarks` took the deleted ranges out first and then wrote at one of those offsets, not moved back, when
  the selection began with a hidden mark: `See **bold** words here.` became `See  ew|hnere.`. Nobody saw it because
  `MarkEditingTest` applied the edit its own way, and no screen test typed over a selection. `MarkEdit.on` is now the
  only place where an edit becomes text and cursor, for the field, the other edits and the tests.
- **What 3,000 random selections found after that** (`EditorTypeOverMarksTest`, against a model that knows only the text
  a person reads): a format deleted whole took the opening marks of the next one of its kind; a selection of a list's
  mark alone wrote before the mark; two halves of a format with text typed between them kept four marks in the middle;
  and lines pasted inside a link cut it in two.
- **Ctrl+V, the format buttons, tags, web links and templates** do not go through the field, so none of its rules
  reached them: pasting over part of a link left the rest of its address as text. `MarkedText` gives them the same
  rules.

### The rest of the review of the screens 2026-12-30

`fix/review-screens-2`, after the one before.

- **What was written in a dialog was lost.** The dialogs of a link, a video, code and a card kept the offsets they
  opened with. Text that arrived above made them point elsewhere, `replaceIfStill` refused, its answer was ignored and
  the dialog closed. They now hold their place (`KeptPlace`) as the pickers did.
- **The first steps said nothing when a folder failed.** The error was drawn by the welcome screen, under the dialog.
- **"Forget everything" failed with nothing to forget**, because the trash answers that a missing note is missing, and
  the port kept only a yes or no. It now gives the reason. The failure also stayed for ever, as no later reading took it
  away.
- **A checked task stood 5 px to the right**, as the box was laid over `[x]`, which is wider than `[ ]`.
- **Shortcuts of a US keyboard.** `\` needs AltGr on Spanish and German ones and `=` needs Shift, so `Ctrl+\` and
  `Ctrl+=` did nothing there.
- **A template that failed kept the picker's place**, and the next format went there.
- **The title and the properties forgot what was typed** when their value changed, as the text was remembered by value.
- **The autosave started its second again with each letter**, so nobody who typed without a pause was saved. The longest
  wait is 5 seconds, half of what the sync waits after the last change, so a note being written never looks finished to
  it.
- **One failure stopped the autosave or the reading of embeds until the note was closed**, as the whole flow ended with
  it. Each item is guarded on its own.
- **Smaller ones:** the graph asked for the keyboard each time its selected note changed, a rename included; an embedded
  note the disk refused was called missing; a conflict undone outside went on asking; a choice of Settings, Files not
  saved stayed on screen; a number's start value took `1e5` and `NaN`; the scroll was tied to the path, so a rename went
  to the top; a click could be placed with the text of one moment and the layout of another.
- **What an independent review found in it:** a character typed and taken back still counted as typed, so a change from
  outside was written over when the field was left; a reload with changes above and below a held piece was taken for one
  change that held it, so its dialog said it was gone (it is now found when it is written once, checked with 3,000
  random notes); "Remove link" on a piece that was gone emptied the dialog; and a reading that broke was told as a note
  not saved.
- **What Auto-Test 1.12-04 found in it on slow computers:** a renamed note took its old name back. The title now follows
  its value a moment after it changes, and if the focus left it in between, the old name counted as typed. Only a text
  that differs from the last value the title showed is saved now. A property typed in and put back as it was had the
  same gap, when the editor asked its fields to save in the frame its value changed, and follows the same rule.

### The crash of Auto-Test 1.11-15, 2026-12-30

`fix/auto-test-ui-thread`: seen once on GitHub's macOS, "Index 5, size 5" while a tab was dragged. The list was the
note's (`EditorList`), whose items follow the editor's text. Compose asks a lazy list for its items twice in one layout,
and the list grew in between: the view model wrote the text of the note just opened. In the app both happen on the UI
thread, one after the other, so a person cannot meet it. In the Auto-Test the view models write on that thread too, but
Compose's test library sends the mouse and the keys, and lays the window out for them, on the test's own. The gestures
are now sent from the UI thread (`Gestures.kt` of Test Buddy). No view model or holder of the app was found writing what
the screen reads from another thread.

### The chat's review 2026-12-30

`fix/review-chat`: what the review of the chat before the release found that needs no measuring. The causes:

- **A property written over in silence.** The step carried only the new value, so the card could not show the old one.
  Setting one author on a note with three lost two, and only Undo told.
- **Texts not whole.** A new note's card showed its first lines alone, a decision of before the chat wrote long notes. A
  rewrite was shown whole but clean, with no marks, and a link sent elsewhere reads the same as before.
- **States with no end.** The card's running state, the suggestions' look and the search in a site were left by the
  code after the work, which an unexpected error skipped. The end is now set by whatever the work does.
- **Reasons lost.** The search in a site gave an empty list for "nothing found" and for "not reached", so the person was
  told no page answered. The memory's failure was only logged.
- **A model half here.** The state "in use" asked for the model's file and the chat for that and the search part's.
  Stopping the download of the missing part deleted the model, as if the download had brought it.
- **Memory by a list.** The sizes were the usual ones of one module, so 38.9 GB was told as 48. All the pairs of modules
  were tried first and were worse: they make 28 and 56 too, so a computer of 32 GB whose graphics take 4 was told 28 and
  lost the Standard model. What is seen cannot say what is installed; udev's record of the modules and Windows do.
- **What the second reading found in these same changes.** The notice of too many notes counted the folder and not the
  card. The value before was that of a step the person could untick. Any error in the search of a site blamed the
  browser. Stop on one answer ended another's search. A quick Cancel deleted an installed model, as nothing was known
  yet of what was missing. The plan's own Undo could fail and nobody was told.
- **What the third reading found.** A rename was kept for Undo only after its links were updated, so a break there was
  told as nothing changed with the note renamed; a move already kept it before. A value written between the check and
  the write was lost. JNA throws `NoClassDefFoundError` from its second failure on, which the memory of Windows did not
  catch. An `Error` while taking back a plan was told as nothing changed.
- **Decided before, and changed:** `ChatActionCardRewriteTest` held that a new note's card showed its first lines alone.
  `ModelManagerViewModelTest` had a model in use without its search part, which cannot answer.

`fix/review-chat-measured`: the second part, one commit for each point, so that one that measures worse is left out:

- **Changes lost between cards.** Only some kinds of change were compared with the card that waited, each by one field.
  Every kind that asks for a yes is now compared, by note and by all it says. Another change of
  the same kind can pass for the old one corrected, and a turn that ends on a note opened, on the guide or out of steps
  was never held at all. Telling one from the other by likeness had always a case more, so the card now says by code
  what the one it replaces had and it does not hold as it was. A step the person had unticked was asked back.
- **Names of notes in a web search.** Short names of one word were skipped by their length.
- **What is the person's, left out.** Only the first paragraph of a message is read as typed. A mark for each paste,
  made as it went in, was written and taken out: it compared the field before and after, so a paragraph that shares its
  start or end with what was there, or that is corrected later, passed for typed, and an order in it for the person's.
- **Weekdays and months.** They were two lists by hand, in English and Spanish. Java's calendar gives them in the app's
  languages and the turn's. English and the turn's alone were tried first: a day in Spanish in an English turn was lost.
  Then a day was told for "3 Wochen nach dem 5. Mai", the 5th: the words that move a day are known in the app's
  languages alone, so in another one a day beside words not read is none.
- **Reasons of a change not done.** The next answer was given the name of a class. An Undo that failed was told as a
  change never made.
- **The model's JSON.** Some readers cut it by its marks, so a name with a bracket or a quote was broken.
  Measured, the one reader lost 3 of 314 conversations: the model at times ends before the last brace, and
  `{"holds": "nothing"` was then no reply, so what the notes did not hold was written anyway. A reply that lacks only
  its end is now read, when all that was asked is in it.

### The chat over the note of a long meeting 2026-12-30

Sixteen conversations over the invented note of an hour gave 6 right answers, 7 in part, 2 refused and one made up.
These causes were mended (`fix/chat-long-notes`):

- **"Resúmela" was read as a wish for a short answer,** so a good summary already written was thrown away for two
  sentences. How short to be is said of something: when those words are the whole request, with none before it, they
  are what it asks for (`TurnState.short`). A message on an earlier one may still ask only that ("in one line").
  The person's answer to "which one?" is no part of the request: counted as one, it made the summary short again.
- **An answer cut by its limit was shown broken** ("16. **Tú"). The engine knows why it stopped and nobody asked it:
  it now says so in the context of the reply (`ReplyEnd`), and `AnswerStream` ends the text at its last whole
  sentence or line (`WholeText`): by lines alone, an answer of one paragraph still ended in the middle of a word.
  What it cuts is never all that stood under a title.
  Going on writing was left out: it can be cut again, so the person would have to be told all the same. An answer
  beside a card, or beside a question back, says it too.
- **A new note could lose its end in silence.** What the model writes for it has a limit too (`NotesWriter`, and a note
  written from the request alone). It was so before this branch; `ReplyEnd` made it easy to know (`ActionStep.isCut`).
- **The full summary wrote `(Digest "Meeting…")` after nearly every line,** as the model cites what it read by the head
  of the result. `ToolTraces` turned only a read into its note's name; it now does so with a digest and an outline too,
  and says the name once where all are of one note.
- **"The library meeting" was `Templates/Meeting`,** a note with nothing in it, so a true answer was refused as not from
  it and an invented one came out. What a template holds answers nothing, so a question that changes nothing is not
  offered the notes of the templates' folder as what it means, unless something points at one: a word that names the
  folder, the note open or chosen, the last answer, the memory (`TurnSetup.askedAmong`). It was first so for every
  task, and "borra la agenda de la plantilla Reunión" could then only end on the wrong note.

What was tried and taken out, two other ways to choose the paragraphs given of a long note, is in `docs/HANDOFF.md`
with what it measured.

### What the chat read only in part 2026-12-31

Over a long meeting the chat gave as final what was decided first and changed later, with nothing to show that it had
not read the rest. Asking the model to look for what changed was measured and not built (`docs/HANDOFF.md`). What code
knows for certain is which text of a note the model was given, so it says that (`fix/chat-says-what-it-read`).
The chat already had a line for an open note or a page cut to fit; it is now the same line, kept with the chat, and
"I answered from the start alone" went, as a note can be read by its parts.

### What keeps the person's data 2026-12-30

`fix/review-data`, from a review of every path that saves, moves or deletes. The causes:

- **Settings.** They were written to a second file and moved, but not flushed to the disk first, so a power cut could
  leave the new name over an empty file. One that could not be read was taken as empty, and the next save wrote over
  it: the vaults, the bookmarks and the preferences went without a word. The notes had a durable write and the chats'
  history a way to set a damaged file aside. Both serve every small file now.
- **The Recycle Bin.** `Desktop.moveToTrash` answers yes on Windows for a drive that has no bin, and the note is
  erased. A list of drive types would only guess. Windows is asked how many entries that drive's bin has, before and
  after, and a copy is kept until the answer. The copy was first a hidden file beside the note, to be put back: when
  that failed, "the entry is gone" was read as "in the trash", a rule written for Linux's `gio` answering late, and the
  only copy was a name nobody looks for. Now it is made in the vault's `.trash` under its own name, nothing has to be
  put back, and the rule is only `gio`'s (`JvmSystemTrash`). One entry more could be another program's, so the bytes
  must match too. The copy keeps links as links, and is deleted without following them: a link may point outside the
  vault.
- **Setting aside** moved the damaged file away before the new one came: stopped between the two, the next start saw no
  settings and began anew over the good copy. It is copied now, and a missing file is put back from the copy.
- **A file held for a moment** by another program was taken for damaged. Only what is read and makes no sense is.
- **A damaged search index** was told as unavailable, which is tried again and never mended. It has its own error, also
  found when no note changed, and is rebuilt once: one damaged again at once waits, or it would be made without end.
- **Closing** did not wait for the zoom, the theme or the window's size, which besides waits half a second to be saved.
- **Clipped sections.** The index was written first, with every page, and the pages' errors were not looked at.
- **A link just made elsewhere.** Whether its note exists was asked of the tree, which learns of a file a moment later.
- **The log.** `GUIDELINES.md` §13 forbids titles, but an error's own message was written, and a file's names its path.
- **The chat's trash and moves.** A refused trash was told as `UnknownNote`, and a vault that could not be read as one
  with no links to update.
- **Obsidian's settings.** The field was found by a pattern that only knew text values, at any depth.
- **"Entry missing" for everything.** `NoteContentStore.read` gives null for a note that is gone and for one that cannot
  be read; `readText` tells them apart, and duplicating and the templates use it.
- **Attachments.** They were written under their final name, so a copy cut short passed for whole.
  The name is taken only once all is written, so a stop leaves no empty file either.
- **SQLite's damage** was told by words in the error's message. Its result code says it.
- **Tooltips that did not show in the tests, on a slow Windows.** Material's tooltip frees a lock, one for the whole
  process, after a second and a half of real time. `headlessScene` kept what a timer resumed for the next frame, and a
  scene closed before one never ran it: no later test could show a tooltip. Closing now runs what waited.

### Recording meetings 2026-12-30

`feature/meeting-recording`: the developer asked to record a meeting from the left bar and have it word for word as a
note, before 1.0.0.

- **The model: Qwen3-ASR 0.6B, not the 1.7B.** Both run on the engine the app ships, so there was no library to add. On a
  Ryzen 9 7900X, processor only, with voices made by a synthesizer: 0 wrong words in 10 clean recordings in 8 languages
  (121 s of sound in 13.8 s); with strong noise, 55 wrong of 310 against 28 for the 1.7B, and 11 against 5 over a phone
  with people talking behind. The 1.7B is better there, but **it made up whole sentences** in silence and in hiss ("La
  primera vez que vi a la niña…"), and the 0.6B wrote nothing in any of the 11 recordings without speech. In a note that
  must have only what was said, that decides. It also takes a third of the time. On a laptop's Ryzen 7
  5800U, busy with other work, a minute of sound took 19 s. Real voices were not measured.
- **The whole chain, with generated voices:** Spanish and German in one track and English in the other, recorded by
  the real recorder, cut into turns and read by the real model on that laptop's processor. 54 s became a note in 10.5 s
  with every word, each turn in its language and with who said it; one question lost its question marks.
- **On the processor, and by turns with the chat's model.** Reading takes 1.6 GB of memory; recording needs no model.
  Where the chat's model still fits with 2 GB less, both stay loaded. Where it does not, `ModelTurn` lets one in at a
  time: a question to the chat takes the memory after the 30 seconds of sound being read, and the writing goes on alone
  once the chat has been quiet for half a minute, instead of the five minutes its model is otherwise kept. A meeting
  can wait and a person asking cannot, so the chat goes first.
- **No language to choose** (the developer agreed on 2026-12-30). The model finds it for each turn, and the choice was
  tried: told a wrong one, it **translates**. Told German, a Spanish recording came out in German with a day changed;
  told Spanish, a German one came out in Spanish. In a meeting with two languages, choosing one would write what nobody
  said.
- **Everything that sounds is read; loudness only says where to cut.** At first the quiet stretches were left out, by the
  recording's own levels (Otsu's method, `SpeechFinder`). The review before the pull request measured it: beside a loud
  voice, one 20 dB lower was taken for the quiet and not a word of it reached the note. Given those stretches, the model
  writes nothing for a room, a keyboard, bumps or breath (four of 30 s), in a tenth of their time, and it read two low
  voices in a noisy room with no wrong word. Only what has no sound at all is left out.
- **The microphone is read first.** Its noises cut what the others said into bits of a phrase. What the model finds with
  no words is noise, so it does not cut the other track, which is read after it.
- **What that review also found:** the later parts of a long turn were written before what the other voice said during
  it. After a stall of the computer, false silence went before the sound that waited: PulseAudio gives one part each time
  it is asked, so a track is now asked until nothing more comes (stalls of 3 s, with a generated tone: 0.1 s of each
  arrived at once before, all of it now). On a Mac, a device that went quiet kept Stop waiting. A recording of Others
  alone ended while macOS was still asking for permission. The second try without the system's sound library was a crash.
  An empty track, left by a crash, kept the other one from being written.
- **A meeting of two hours** (generated voices) showed what 75 s could not: memory grew without stop, 4.2 GB after two
  minutes, because the engine keeps each sound it read, up to 8 GB, in case it comes again. None does, so it keeps none
  (`setCacheRamMib(0)`), and memory stays level at 2.3 GB. Of its 22,401 words, 3 % were written otherwise (2 % without
  counting accents), no more at the end than at the start, and nothing was left out. It took 31 minutes on a mini PC's
  processor, before anything was heard again.
- **What is written of a noise is heard again.** In those two hours the model wrote two things nobody said, both over
  the keys of a keyboard: a "嗯" and "Ou seja, a gente tem que ter uma visão de tudo". Given the same sound with half a
  second of silence before it, and then after it, it writes a voice's words again and something else of a noise. So a
  turn that is mostly quiet (`SpeechFinder`), or any of somebody whose other turns mostly have no words, keeps its words
  only when both readings have at least half of its letters, in order (`HearAgainUseCase`). It was set with 361 noises
  of a room and a keyboard, and 30 low voices under them: of 28 noises with words one was kept, and three voices of less
  than a second, already wrong, were not. Then tried with 300 noises of other kinds (a fan, a hum, breath, paper,
  knocks, ticks), which nothing was set with: of 59 with words, eight were kept, all of one syllable ("The.", "嗯"), and
  so were all of 28 low voices. Of the two hours, only the noise of that sentence is among the 361.
  Leaving the quiet out again would have lost the low voices.
  As the words taken out may be somebody's, the note says at their minute that something was not understood, once for
  what comes in a row. Written once more with this, the two hours have those marks at the three places where something
  was made up (one "嗯" had not been seen before), nothing made up, and every other word as it was.
- **Hearing again doubles the time of a hard recording.** Twenty minutes of that meeting, with nothing else running on
  the mini PC, took 9 min 38 s, 5 of them hearing again, so two hours would take about one. Two thirds of the time of
  its turns are in doubt: all of who speaks low, who is as quiet as a noise, and the microphone's turns, half of them
  noise between phrases. A loud voice with few pauses is hardly heard again. One hearing instead of two is not enough:
  of the 59 noises with words it kept 19 instead of eight, one of them a whole sentence.
- **The progress was full while it heard again,** a quarter of an hour in the two hours: it counted the first reading
  only. `WritingProgress` counts from the start all that may have to be heard, three times each turn, and takes off what
  turns out not to need it. So it never goes back, it jumps ahead at times, and it is full only when the note is saved.
- **Two tracks instead of a model that tells voices apart:** the computer's sound and the microphone are different
  devices, and that says who speaks for free. The price is that without headphones the microphone hears the others too,
  and they are written twice.
- **Linux opens a device stopped, and checks its name before it starts.** Asked for a device it does not have, the sound
  server answers with the default one, which can be the microphone.
- **macOS: a tap read as if it were a microphone.** A tap needs no virtual driver, but needs macOS 14.4 and a permission.
  An app without Apple's signature does get that permission's window. While it waits for an answer the device does not
  open, so the recording keeps trying. Reading the tap through `AudioQueue` failed with -66628 on macOS 26 even with the
  permission; Java's own sound reads it. Java lists the devices again only when their number changes, so the tap's is
  made after asking for the list.
