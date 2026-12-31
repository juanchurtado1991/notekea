# Handoff — where Notekea stands

**2026-12-31, the chat says which notes it read only in part (`fix/chat-says-what-it-read`):** why, in
`docs/history.md`, "What the chat read only in part". To know:

- **`TurnReads.inPart` knows it from what the model was given** (`GivenText`: the start, the sections and the paragraphs
  of `read`, the parts that `digest` did read), never from how many calls there were. A tool that gives a note's text
  must tell `TurnReads.give`, or the note counts as not read.
- **The line names the notes that are the answer's sources;** where the answer is "not found", all those read in part. An
  answer beside a card, a question back or a stopped turn has it too. One that shows no source has no line. The model
  never reads it, so nothing it is asked changed.
- **Left:** a result cut or dropped later for lack of room (`ContextBudget.keptOf`) still counts as given; it is rare.
- **Left:** a note known only by a search, never opened, is not named, nor is anything where a follow-up is answered
  from the chat's memory alone. A card alone that changes a note from what was read in part says nothing; a new note
  made from notes reads them whole.
- **A check of what a meeting changed later: tried on 2026-12-30, not built.** The 12B was asked if a later line changes
  a fact of the answer. Over 12 easy pairs it was right in 10 to 12, by how it was asked. Over ten real drafts (62
  facts, 9 of them changed later) one call with the lines that share words found 5 of the 9 and was wrong on 16 of the
  52 that had not changed (80 s in all); one call with the whole note, 5 and 14 (95 s); one call for each fact, 6 and 3
  (128 s). Of the 4 changes said less plainly they found 0, 0 and 2. It would spoil right answers to mend few.
- **Possible, for the developer to decide: looking again over the whole note before saying "not found".** Over 18
  questions it found 8 of the 9 answers that were there, and said "none" in 8 of the 9 that were not (one got the price
  of another thing), in 5 to 16 s for the note of an hour. It would mend 2 of the 16 questions of the trial.

**2026-12-30, the chat over long notes (`fix/chat-long-notes`):** causes in `docs/history.md`, "The chat over the note
of a long meeting". Measured with the real model. To know:

- **`TurnState.short` is not the reader's word as it is:** the reader still calls "Resúmela" short, and the router still
  uses that to know that no note is asked for. **Left:** where the reader copies only a part ("Resume" of "Resume esta
  nota"), the answer is still a short one.
- **`ReplyEnd` tells that a reply had no more room.** The chat's answer from the notes and the web asks for it, alone or
  beside a card; one from the pages of a saved site (`AnswerFromPagesUseCase`) and a talk do not look at it.
  Cut text ends at its last whole sentence (`WholeText`, the marks of `GoneLines`), so an abbreviation can end it early.
  Its last line stays as it is where only headings or the head of a table are before it.
- **A new note that was cut says so on its card** (`ActionStep.isCut`). **Left:** a digest of a long source, the
  rewriting of a note that exists (`NoteRewriter`) and the notes made of a pasted text do not look at `ReplyEnd`; the
  last two have checks of their own for what is missing.
- **Only a question leaves the templates out** (`TurnRoute.isOnlyAsked`), never a request that could not be
  read. **Left:** one on "la plantilla Reunión" in a vault whose folder is `Templates` does not settle that note, as a
  template is known by its folder's name; the chat can still search and read it.
- **The marks of a digest still take up the room of the answer:** `ToolTraces` takes them out of what is shown and kept,
  after the model has written them. Only what the model reads (the head of the result, or the prompt) could mend that.
- **Tried, measured and taken out (`f01d6aff9`):** of the paragraphs of a long note that tie on the task's words
  (`LongNote`), taking some from all over it instead of the first ones. With the real model over the note of the
  meeting, the price of the insurance was found at once (2 steps, not 10), but a question that followed another was led
  to the wrong part. One gain and one loss, so the first ones still win, and what a meeting changes late can be missed.
- **Tried and taken out too:** giving room first to the paragraphs with the rarest words, where the five chosen do not all
  fit in 2,000 characters. It gained nothing over that note, and the question on its dates went from "not said" to the
  dates the meeting later changed.
- **The chat is not to be trusted over a long meeting.** Of 16 questions about 7 come out right and 7 in part, and which
  ones they are is much by chance: with another date told to the model nearly every answer changes, and one that is made
  up comes and goes. So one answer more or less in this trial says nothing. It tells as final what was decided first and
  changed later, gives up after a few parts, and refuses a figure the note says in words.

**2026-12-30, recording meetings (`feature/meeting-recording-2`, `ROADMAP.md` 5.6, asked for before 1.0.0):** merged
(#478); why each piece is as it is, in `docs/history.md`, "Recording meetings". To know:

- **`feature/meetings` has one `SoundSystem` for each operating system,** and `DeviceSound` does what they share:
  following the device in use and saying why there is no sound. All of it is JNA and Java's own sound, no new library.
- **The recorder and the writer belong to the app, not to a vault's screen:** changing vault stops neither, and the note
  goes to the vault that was open at the start.
- **Never leave sound out for being quiet:** a low voice can be under another's noise. Loudness only says where to cut
  (`PlanTurnsUseCase`), and the microphone is read before the others (`WriteMeetingUseCase`).
- **The speech model makes words up of some noises.** `HearAgainUseCase` finds them by hearing them again, and the note
  marks them as not understood, as one may be somebody's short word. With what data it was set: `docs/history.md`.
  It doubles the time of a recording with a low voice or a noisy microphone; one hearing instead of two lets more in.
- **No test may record the computer it runs on.** The cases of the Auto-Test use `StandInMeetingSound` and
  `StandInSpeechReader`.
- **`ModelTurn` keeps the chat's model and the speech model out of memory at once** where `ModelSetup` says they do not
  fit. The chat's engine holds it while its model is loaded, so any new large model must take it too.
- **The chat is not told that this tab is open** (`FollowWork` has no place for it), so nothing it reads changed.
- **Seen working:** on Linux and on a Mac with macOS 26, a tone made by the test and heard by the real code, whole and at
  its pitch; and generated voices in three languages, one of them low and with a noisy microphone, written as a note word
  for word. **Not tried:** Windows, at all; the microphone on a Mac, and its sound again since `MacTrack` reads only what
  waits; a real call anywhere; the packaged app.

**2026-12-30, a browser that died as it started on a Mac (`fix/browser-start-on-mac`):** the cause is in
`docs/history.md`, "A browser that died as it started 2026-12-30". To know: `BrowserLauncher` turns off
`MacAppCodeSignClone`, the copy of itself that Chrome makes on a Mac, and a new Chrome could give that switch another
name: `ChromiumPageFetcherTest` fails on a Mac if a copy is made again. **Left:** the person's own Chrome still makes its
copy, so a page read just as they quit it might still fail (not seen, nor tried); the app's log does not say what a
browser that died had written. Closing a browser also ends what it started (`BrowserProcess`), and its end is known by its
process, not only by its pipe. **Left:** what a browser started stays if the browser dies by itself, if Notekea is killed
(neither on Windows, where the job ends it) or if it had already cut itself off from the browser.

**2026-12-30, what the review found in the packages (`fix/review-build`, before the tag m5-rc1, and
`fix/review-build-2`):** the causes are in `docs/history.md`, "The review of what ships". To know:

- **`DebDependencies` (`buildSrc`) says what the `.deb` asks for,** from the libraries that the installed files and those
  inside the jars name. A new library fails the package until it has its package there, under a name that every system
  supported has. The system that packages does not matter: nothing is compiled there.
- **`ci.yml` keeps the `-latest` machines:** `main` requires its checks by those names, so naming versions there means
  changing GitHub's rule at the same time.
- **On Linux the chat's graphics library needs glibc 2.38** (Ubuntu 24.04, Debian 13). `LlamaDevices` asks the engine what
  it can use, so any card it cannot use, on Windows too, counts as none.
- **A crash report has no messages.** A failure told only by its words is told by its place: throw a type of its own
  when that is not enough.
- **An automated case has only the vaults it names.** `CaseScope.file` (and `CaseFolders.resolve`) copies a folder of
  the suite's data the first time it is asked for: a path made by hand on `folders.data` finds nothing there. A case in a
  vault no case used needs it in `caseVaults` (`auto-test/build.gradle.kts`).
- **Notekea QA keeps its data in the home folder,** `Notekea QA`, no longer in Documents.
- **The documents of the rules name only classes that exist:** `KDocLinksTest` reads them too.
- **Seen on GitHub (run 52758817496):** the package installs and starts on Ubuntu 22.04, 24.04 and 26.04 and on Debian
  12 and 13. Recommending Vulkan's loader came after that run.
- **The architecture tests do not see `buildSrc`:** Konsist leaves it out of every scope, though `allCodeScope` asks for
  it.

**2026-12-30, the rest of the review of the screens (`fix/review-screens-2`):** causes in `docs/history.md`. To know:
what a dialog edits is held with `EditorTextEdits.hold` and read with `rangeOf`, never by the offsets it opened with; a
new shortcut shows a letter, a digit, `+` or `-` (`PLATFORM_GUIDELINES.md` §3), its other keys go in `alternates`, and
`AboutShortcutsTest` fails if two clash; a flow collected for as long as a screen lives uses `collectGuarded`. What is
only read for the note (embeds, outline, dates) tells its failure with `EditorState.hasReadingFailed`, never
`saveError`, which means that text is not on disk. **Left:** on a French keyboard `Ctrl+-` is the 6 key, so zooming out
needs the number pad there; an older IBus may take Ctrl+Shift+E for emoji, where `Ctrl+\` still works; a date's calendar
is still for the mouse (the date can be typed); a note renamed while it is not the open one loses its remembered cursor
and scroll; a query's number filter still takes `1e5` on purpose, as a query already written with it would lose that
rule; a piece written twice word for word, with changes above and below it at once, is told as gone while its dialog is
open (nothing is lost); none of it tried by hand yet.

**2026-12-30, the final review of the screens (`fix/review-screens`):** causes in `docs/history.md`. To know:
`MarkEdit.on` is the only place that turns a change with hidden marks into text and cursor, and `MarkedText` is for the
edits that do not go through the field; a new one that takes a selection's place uses `EditorTextEdits.removal` or
`pasted`. **Left:** a format whose remaining text begins or ends with a space (`**one **` after deleting "two") is no
format in Markdown, so its symbols show; so do those of two different formats left touching, and of a bold with lines
pasted in its middle.

**2026-12-30, `fix/review-data` (one pull request into `main`):** a review of what keeps the person's data. What
changed is in `CHANGELOG.md` and why in `docs/history.md`. To know: `settings.copy.properties` is written after each
save, and takes the place of a `settings.properties` that is damaged or gone: to start anew, both go (`smoke.sh
first-launch` does it). On Windows what is trashed is copied to the vault's `.trash` first (`WindowsTrash`), so a
large folder takes longer. An index damaged again as soon as it is made is only tried every 30 s, until Rebuild. The
chat's model reads the same of a refused trash as before (`ProblemRecord`); a move refused because the vault cannot be
read is new to it, and not measured. **Not tried on a Windows computer:** the Recycle Bin and "Show in File Explorer";
`WindowsTrashTest` has two tests that run only there. **Left:** the Recycle Bin took an entry only if it grew by one
with exactly its bytes, so another program recycling something of the very same size, in the moment Windows erases a
note, would still fool it; if Windows counts bytes another way, a note in the bin also stays in `.trash`, and the
first of those two tests prints the numbers; a store that changes several settings writes the file once for each,
since the library has no write for all (one that did not change writes nothing); a bare link to a note just made by
another program in another folder still makes one at the root; a template refilled while its note is typed in, and two
renames at once; a vault moved to another folder leaves its token and sync state behind; the search database is made
anew only when it is damaged on opening; `MIN_CLOSENESS` is not tied to its model; the guide says only "the system's
trash", since the chat's model reads it.

**2026-12-29, the app says what it needs (`feat/says-what-it-needs`, one of the release's four pull requests):** what
changed is in `CHANGELOG.md` and why in `docs/history.md`. To know: with no model in use, a computer none fits gets
`NotEnoughMemory`, not `NoModel` (`InstalledModelSetupSource`). A new cause of a failed sync gets its own `SyncError`
by type, in `JGitErrors`; only `SyncError.Failed` and `Refused` are tried twice in a cycle. Auto-Test cases see at
least 16 GB of memory (`StandInHardware`), so their result does not depend on the computer. A refused token is still
told by JGit's words, since JGit gives it no type. FFmpeg's question is only `EditorState.videoToolRequest`: whatever
takes it out of the state answers no. The chat finds a topic of the guide by its title alone, so a new fact needs a
title that names it: the guide has two new topics (Privacy, Obsidian) and four longer titles. Asked 52 questions on the
app, the model answers 14 it did not know before or got wrong, and none worse. Still not found: what a deleted folder
does to sync, the licenses and which size of the model to choose. **Left:** the graphics card is detected on Windows
only when it is NVIDIA, and the notice says "found no graphics card the AI can use"; 5.4's memory budgets still name
the Small model, which is no longer in the catalog.

**2026-12-10, the models change (the developer's decision):** the E2B and E4B leave the app. The catalog is the 12B
at 3 bits (Compact, Unsloth's UD-Q3_K_XL of the normal weights: no 3-bit QAT exists), the 12B QAT at 4 bits
(Standard), and for powerful computers the 26B A4B and 31B QAT, offered but not measured nor recommended. A GPU that
holds half a model or more runs it with the rest of its layers on the CPU. The measurements' sizes follow:
`-PchatSize=compact|standard|26b|31b`, Compact the default. On 60 held-out cases: E4B 32, 12B 4-bit 39,
12B 3-bit 41, the 3-bit variant IQ3_XXS 36.

**2026-12-11, the Compact model on small cards (PR #251):** all its layers need 9 GB, not 8: an 8 GB card runs 42 of 48
(1.19× the time of all on the GPU), a 6 GB card 30 (1.58×), both with room for the desktop. The goal's speed limits (2×
and 3×) hold. **2026-12-11, the chat reliable on Compact (the developer's goal):** the 60 held-out cases, the live web
cases and the developer's thumbs down, fixed by what fails most, each fix with its dogfood row in
`docs/dogfood-2026-12.md` (a local log, not in git), a test that fails without it, the pool and a review. Merged: a
chart drawn again in a turn replaces its first drawing, in the folder either drawing names (`ChangeTool.placedOf`); with
it, as one batch measured against main (the developer's rule of 2026-12-11: one pool per batch): study cards name a
section among like ones (`ParallelSections`), "note this" writes a note, what Notekea cannot do is said so
(`ConversePrompt`), "remember" is kept at once (`RememberedReply`), a note's own property is never asked
(`UnwrittenWords.isHeld`), "ok save that" keeps the answer, the help names the web, long notes are rewritten in parts
with no sentence lost (`NoteParts`, `KeptSentences`), the chat finds charts by name (`SearchTool.named`), a summary in
the answer is ask (`WorkKind`) and the overview names every note (`OverviewPrompt`). The offline probe went from 36 to
41 of 60.

**2026-12-13, batches 16 to 17s (one pull request):** the suite on the 12B at 3 bits (held-out 20, suite3 36 graded,
the 12 live web cases, judged by `~/.cache/notekea-loop-runs/suites/judge.md`) went from 52 of 68 (batch 16b) to 62 of
68 on batch 17s, 91.2 % (95 %: 82.1–95.9 %), goal point 1 reached on one run. The pool stayed at or above main on both
seeds (17s: seed 11 384 of 435 against 383, seed 10 388 of 439 against 386; paired lost 6 won 7, lost 6 won 8). Pools
now run on the batch's own commit, in a worktree of its own (`queue3.sh`); before, they ran on whatever the shared
worktree held. The 4-bit is 55–58 of 68 on batches 17l–17n: goal point 3 is still open. Fixes of batches 17n to 17s:
a property's line is numbered after the note's name for the cards (`StudiedText`); the last answer goes whole, up to
1 500 characters, to the next turn (`ConversationMemory`); the tasks range is kept only when the request names a day
or a period, decided by the code (`DatePhrases.isTimeNamed`); text appended from the last answer cites that answer's
pages (`AnswerCited`). Reverted after measuring: the in-turn chart idea hold (`DroppedIdeas`), and the tasks tool's
description telling the range (17l: 56 of 68). Still failing on 3-bit: suite3 6 (a made-up decision, flaky), 9 (a
summary leaves two meetings out), 15 (no card for a `season` property), 17 and 40 (an answer leaves out a detail its
note or its draft has), held-out web 5 (a tip with no page link). Next: goal point 2 (a new batch by an agent with no
context), point 3 (4-bit), point 6 (speed).

**2026-12-13, evening, the developer changed goal point 2:** it is met only when two fresh batches in a row each
pass 90 % with the 12B at 3 bits: the fresh batch of 2026-12-13, then a new batch written by an agent with no
context. (First three; set to two on 2026-12-14: three in a row at 90 % needs about 95 % true accuracy, two
about 93 %.) A batch that fails means more work until it passes. Every fix stays one clear rule in one
place: the code must stay maintainable. Point 3 (the 4-bit never below the 3-bit) is dropped (the developer,
2026-12-14: one family, measuring it costs time); on one machine the 4-bit scored 62 of 68 against the 3-bit's 63.

**2026-12-13, afternoon, batches 17u to 17x (merged: the 17s round as #257 and #258, split because GitHub will not
rebase-merge more than 100 commits):** a new batch of 32 real requests, written by an agent with no context
(`suites/fresh-2026-12-13.txt` and `fresh-web-2026-12-13.txt` in the runs cache), scored 18 of 32 on 17t: goal point 2
is not met. Its causes were fixed in general: a task's due day is left out when the request names no time
(`UnaskedDue`); a question of where a change goes is held back once (`PlaceAsked`). The 4-bit run of 17t (57 of 68)
showed a change's text listed to the model cut mid-word and finished in pieces; it is now cut at a word and said whole
(`ShownText`). A line cites a page that writes its words in another form (`PageCited`, five-letter stems, four shared
at least). Batch 17x: 62 of 68 on 3-bit (91.2 %, 82.1–95.9 %), the pool at or above main (17w: 384 and 389). That
batch has been seen, so a later batch for point 2 must be new. Left on 3-bit: suite3 6, 9, 15, 17, 40, held-out web 5.

**2026-12-13, evening, batches 18b to 18h (#261 merged 18b and 18c):** the copied chat writes a proposed note's
text whole; an answer about every note is held when it leaves out a note it read; a note's own properties are
studied when they say a fact (words or a short number; no time, id, address, flag or link alone); the vault's
overview gives each note's first words (60 notes at most, daily folders by their dates, a task's box kept) beside
the folder's names; a note written from web pages cites each page by its site and has room for its links. On 18g:
suite 62/68 (91.2 %), fresh batch 23/32 (point 2 open), 4-bit 59/68 (point 3 open: s26 a filter the request never
named, h2 total row, h11 and s17 facts left out), pools 385/435 and 390/439 against main's 383 and 386. Still
failing at 3 bits: s6, s9 (Retro read, judged no decision), s17, s40, hw5 (a callout no page backs by its words),
fresh 2, 9, 13 (status: planning, the developer's rule), 16, 24, 25 and web 2, 3. The probe on
`chore/probe-parallel-cache` builds DescribeVaultUseCase with the text cache; `tools/dog.sh` and the Mac's
`macq4.sh` set it back for older refs.

**2026-12-14 and 15, batches 20a to 21k (pull request #267):** the suite now grades 66 cases and the fresh batch 26. On
Compact: 21c (Linux) 61/66 (92.4 %) and 24/26 (92.3 %), 21d (the Mac, with the review's fixes) 60/66 (90.9 %) and
24/26, 21k (Linux, the last) 60/66 and 24/26. Goal point 1 is met; the
first fresh batch was not, as said here: a batch is 32 conversations, 6 of them of the web, judged since. What
changed: a layout names only notes that would move (`LayoutLines`), a callout reaches the model as prose
(`CalloutText`), an answer that loses a name or a task of its conclusion is written again once (`AnswerFacts`), a
turn's record leaves out the changes it tried (`TurnRecord`), and each thing asked of the whole vault has its own
prompt (`OverviewKind`, `VaultAskReader`). Next: the second fresh batch (`suites/fresh-2026-12-14.txt` and
`fresh-web-2026-12-14.txt`), run on merged main and never read for tuning, then the speed of a turn (point 8). Still
failing: s9, s17, s25, s28, s32, hw5, f2, f9; open, the router takes "how should I organize my Recipes folder?" for
help with the app; each batch's row in `docs/dogfood-2026-12.md`.

**2026-12-15 and 16, batches 22a to 22i:** the second fresh batch scored 24 of 32 on #267 (its web 2 of 6): **goal point 2
is not met**. So as not to tune on it, 40 open conversations were written (`suites/practice-2026-12-15.txt` and
`practice-web-2026-12-15.txt`), and what they showed was fixed by rules of the code: the web's offer taken by typing,
answers kept with their links, no note or place nobody named, a question answered beside a change, one note's tasks alone.
On the last commit, Linux, Compact: suite 60/66 (90.9 %, no margin), pool 384/435 and 391/439 (as main), practice 36 of
40. The first fresh batch is 27 of 32 read strictly, 29 if study cards kept in their note count, as the judges before did;
29 pass. Next, by what fails most: what a note takes from others nobody asked of (suite 2, held-out 20: after a read the
tools say "Read them too"), a memory not answered from (practice 26), a meeting's decision or vendor left out (suite 9,
25). Then both fresh batches again, a new one nobody has read, and the speed of a turn (point 8: 1248 s over 46
conversations before, 998 s or less wanted). **A word added to a prompt every turn reads changes half the Spanish
answers:** batch 22a lost five cases to three of them; add it only where the code knows it applies.

**2026-12-16, batches 23a to 24c:** suite 62/66 (93.9 %), pool 384/435 and 392/439 (main 384 and 391), the second fresh
batch 27 of 32 (29 pass it, still unread): **goal point 2 is still open**. What was fixed, and what asking the model
about its own answer cost, is in `docs/dogfood-2026-12.md`, the last section. The chat can take a line out now
(`REMOVE_LINE`). Next: a look-up asked for that never reaches the web, the web not offered under some lacks, a change
written in the body where a property holds it, answers longer than asked; then both fresh batches again and point 8.

**2026-12-16, night, runs rules7 to rules18 (`refactor/chat-rules`): goal points 1 to 7 hold.** Suite 61/66 (92.4 %),
both fresh batches 31 and 29 of 32 (29 pass), pool 386/435 and 392/439 (main 384 and 391), nothing unasked, nothing
lost. The chat has no list of words that guesses what a request asks: the model reads the request once
(`RequestReader`) and a rule asks a small question when it needs one (`WordsQuestions`); **never add a word list**.
Rules are told by one engine (`TurnRules`), and a new one declared what it asked for and held back (until 2026-12-26:
no rule left asks for what another holds). Rows and what was tried are in `docs/dogfood-2026-12.md`, the last section.
Next is **point 8**: 998 s or less over the same 46 conversations (1248 s before), with the suite, both batches and
the pool no lower.

**2026-12-19, `fix/chat-review-1219` (the developer's goal: fix the review of 2026-12-19 step by step, no worse than
main):** 21 of the 23 bugs of the chat review of 2026-12-19 fixed, each with a test that fails without it, plus two more
an independent review found (a held call that tells something new is progress, not a repeat; a clip's model failure
shows on the model). Left for the developer: P1 (an existing test expects FAILED after EngineFailed) and T8 (a
deliberate rule, `RewrittenAppendTest`). Architecture steps 1–4 and 6–8 done: packages by stage (`plan/` and `agent/`
gone), no `ChatLoop`, one `ModelQuestion`, `TurnUnderstanding`, the read-first holds in `ChatRules`, `RunTurnUseCase`
split into `TurnStart` and `StepLoop`. Step 5 (typed transcript) skipped: two prefix rules disagree, so byte-identical
prompts could not be promised. The refactor was proven by a replay-only run (`-PchatReplayOnly`): the eight suites and
both pools asked the model nothing and gave the same results. Measured on this PC's GPU against main measured there too:
suite 58/66 (main 58), first batch 26/32 (26), sealed batch 30/32 (30), pool 389+391 = 780 (main 388+391 = 779), no note
changed unasked, none lost. Then, same branch: P1 fixed (the failed turn still shows FAILED, as the existing test
expects; the panel keeps the turns and their Retry shown, and a turn that ends without a model failure sets the model
back to READY). Step 5 done after all: what a turn found is typed by its origin (`Found`, `FoundOrigin`), and `isResult`
and the bracket check are functions of the origin that answer exactly as the prefix checks did (a tool's result, a held
call and a cut entry are still told by their text, which keeps the old quirks). Also: the copied-words check is one
(`CopiedWords`, an explicit option for the two readers' difference), the "ending tools" and withheld-tools decisions are
one each, `ChatAsking` takes the turn starting out of `ChatViewModel`, and the chat's history comments moved to
`docs/history.md`. To prove: replay-only run of the suites (no prompt should change). Then step 9 (behaviour changes, to
measure on the GPU against main): the private-person question asked once a turn (the router's answer carried to the
end), a task's due day checked against the request's one reading of when, and three of the six word lists or one-case
rules replaced by structure (`NamedInTalk` by the reading's changes, `AnswerLinks` by what the turn saw, `PageSources`
by what the list holds). Skipped, with why, in `docs/history.md`, "Chat review 2026-12-19": merging the three target
reviews, writing the answer once, `FrameWords.NOTE_WORDS`, "this note" in `VaultNames` and `TurnRouter.isAnswered`.

**2026-12-29, `feat/notices-and-readme` (one pull request into `main`):** licences and presentation, before 1.0.0.

- **`LICENSES.txt` is never written by hand.** `LicensesTask` (buildSrc) takes each library's licence from its POM and its
  texts from its jar. A new dependency whose jar has no text, and whose licence is not the Apache License 2.0, fails the
  build: put the text of its project's page in `app/packaging/licenses/libraries/<group>.txt`. A text whose library is
  gone fails it too.
- **A development run (`:app:run`) has no `LICENSES.txt`,** so that it never needs the internet: About says there that it
  could not open it, unless a package or `check` wrote it before. `LicensesTest` guards it.
- **Skiko's jar says nothing of what its native library holds.** `org.jetbrains.skiko.txt` lists it for the
  three systems, which differ. It was read in the Linux and macOS libraries, and for Windows in the build files of the
  Skia that Skiko 0.150.2 pins (m150-a3f509bf52). Look again when Compose brings a new Skiko.
- **A change of what uses the internet changes `PRIVACY.md`,** as it changes `GUIDELINES.md` §13. A new version of FFmpeg
  changes `app/packaging/licenses/downloaded.txt`; `DownloadedLicensesTest` fails until it does.
- **Left:** the README's pictures, commented out until they are attached to the release. The chat's is taken again first
  with the real model: the answer in the one prepared was written by hand. And a screen reader tried on Windows with the
  installed app.

**2026-12-30, `fix/review-chat` (the review of the chat before the release, first part):** what changed is in
`CHANGELOG.md` and why in `docs/history.md`, "The chat's review". To know: a card's values now are
`ActionStep.overwritten`, the ones in the files (`OverwrittenValues.of`); what the card shows comes from the steps still
ticked (`OverwrittenValues.shown`), and Do it compares the files with them before its first step and again on the text
each value is written on (`StaleValues`; not the second time once the plan has moved or renamed something, whose links
may have changed in the value). A rewrite's lines are a diff in order (`DraftLines`); the warning "No longer in the
note" stays beside it, as a line moved is also taken out of its place and is not lost. A plan that fails is taken back
by `VaultActionRunner`, and what stays is named with the first reason (`PartStayed`). `ToolContext.listed` holds the
notes each exact list of the turn told: a card of just those does not say that some may be missing.
`SourceSites.pagesFor` is an `Outcome`. Memory is read by `InstalledMemory`: on Linux from udev's record of the modules,
on Windows from the system (**not tried on a Windows computer**); where neither tells, the usual size above what is
seen, as before. **In a prompt:** only the next turn's record of a change that ended in one of the new problems
(`ProblemRecord`), and since the measured part so is every other problem. **Left, with its reason:**
- Review items left out of the release, with no failing case or too large for it: 12, 17 and 19 of the review of the
  chat, and reading in batches the notes over the limit (18), of which only the notice is made (`NotesUnreviewed`).
- Its measured part (`fix/review-chat-measured`) goes apart: it changes what the model reads.
- **What was pasted is not told apart:** only the first paragraph of a message is read as the person's
  (`TurnTask.words`), so what they type under an empty line is read but is no order of theirs. A mark made as text is
  pasted was taken out (`docs/history.md`): the field tells what changed, not what came from the clipboard.

**2026-12-30, `chore/ready-to-release` (one pull request into `main`):** the version comes from the tag, a release is a
draft with its section of `CHANGELOG.md`, Settings > About checks for updates when asked, the nightly installs over
m1-rc1, the testers' guides are back (`docs/qa/`) and so is `GUIDELINES.md` §8. The causes of the red nights are in
`docs/history.md`, "Ready to release". Left open:

- **`RetrievalEvalRealModelTest`** can fail on some machines: 25 or 26 of the Ghost vault's 30 questions find their note
  among the first five (26 passes), 27 before `cd5b67bc2`, which reads each note in its own language. Over both vaults
  that commit puts the right note first more often (58 of 80, 55 before), so it stays. Two notes went from 3rd and 4th
  to 7th and 6th. Indexing each word also as written was tried: it mends neither and was not kept. A larger set of
  questions is needed before changing the search or the baseline, which is the developer's to decide.
- **The testers' real update, m5-rc1 to 1.0.0,** is tried by hand on 1.0.0's draft: the nightly installs over m1-rc1.
- **Never run yet:** the publishing half of `release.yml`, and the nightly's upgrade, whose Windows and macOS halves can
  only run on GitHub. Start the nightly by hand once this is merged.
- **"Check for updates" has no place in Settings to point at** (`SettingsPlace`, the spotlight), because the chat's model
  reads the list of places. The guide does tell it, in the topics of About and of privacy (asked, the model answers it).
- **When m5-rc1 is published,** the nightly's `OLDEST_RELEASE` can stay m1-rc1, the oldest data there is.

**2026-12-29, `chore/less-lines` (one pull request into `main`, for the developer to review):** the same app in fewer
lines. Nothing it does changes, so the chat is not measured. To know to go on:

- **Previews are of whole screens alone:** every `<Screen>Content`, plus the chat's panel, the settings and the first
  steps. A component is seen in the developer gallery.
- **No model ends in `Dto`:** `Stored…` is what the chat's history keeps, `…Json` what is read from a reply or from the
  catalog, the plain name the rest. The JSON written is the same, so older chats still open.
- **Up to two parameters or arguments go on one line** when they fit. It was done once by a rule of ktlint that is not
  in the repository; no lint asks for it.
- **One comment in nine stays,** shortened: those that say a danger, a limit of something else or why the simple way is
  wrong. What the others told of the past is in `docs/history.md` and in Git.
- The files of the exams (`eval/`, `WebExam…`, `Blind…`) were left as they were.
- **Left open:** nothing.

**2026-12-29, `chore/folders` (one pull request, on top of `chore/less-lines`, for the developer to review):** the folders
of the code, as if each feature and each part of `core` were a module (`ARCHITECTURE.md` §1). Files move; nothing they do
changes. To know to go on:

- **`feature/<name>` holds the features,** `core/<part>` what they share. `core/domain` is now `core/common`,
  `core/presentation` is `core/designsystem` (the components) and `core/ui` (what screens share, by concept).
- **Large flat `domain` folders are divided by concept,** such as `editor/domain/blocks`. A test is where what it tests is.
- **No part of `core` uses another that uses it back,** and every package belongs to `core`, a feature, the shell or the
  app's wiring. Konsist checks both.
- **`compose-stability.conf` names nested folders too** (`domain.**`), so the domain classes that were already in one are
  now stable for Compose, as the others were. No domain class holds a `var` (Konsist), so nothing seen changes.
- The evaluations (`eval/`) keep their packages, which `scripts/loop-eval/measure.sh` names; only their imports change.

**2026-12-30, `fix/sync-second-commit` (one pull request into `main`):** a sync test that failed once on CI, by a fault
of the app. The cause: `docs/history.md`, "Git settings half read 2026-12-30". To know to go on:

- **JGit reads the settings from threads of its own** (its clean-up after each fetch, `JGit-WorkQueue`), through the
  same object as the sync. What `JGitSettings` gives it changes at once (`fromText`) and is outdated until first loaded.
  It has no lock on purpose: JGit asks for the settings while it holds the one of its own file, so waiting is for good.
- **What could not be read is its own answer** (`GitRepository.pendingChanges` is an `Outcome`, `SyncStatus.Unknown`),
  never zero changes; the notes of a folder that cannot be read are not counted either (`FolderUnreadable`). It is told
  only when a second look fails too (`SyncEngine.looked`), `commitAfter` later and outside the cycle's lock, so nothing
  waits for it. Meanwhile the status is `Syncing`, the only one that says neither up to date nor that something is wrong;
  a sync made meanwhile leaves another, and that look is skipped. A vault that syncs by hand is looked at again at each
  interval while it, or a folder, cannot be read.
- **Left open, accepted:** two threads that load the same settings file around an edit of it, inside JGit's own
  `FileBasedConfig.load`, can miss that edit until the next one. It is JGit's and older than this.

**2026-12-29, `chore/ghost-1.3.6` (one pull request into `main`):** Ghost, plugin and runtime together. A member's
text is `RawJson.asStringOrNull` or `asDisplayString`; the ways round 1.3.5's accents are gone. Nothing left open.

**2026-12-29, `fix/tests-that-check` (one pull request into `main`):** the tests, the build and the CI of the review of
fragile code. The causes: `docs/history.md`, "Tests that check 2026-12-29". To know to go on:

- **What a test reads outside the sources is an input of its task** (`testedFiles` in `auto-test/build.gradle.kts`,
  `testedSmokeData` in `app/build.gradle.kts`), or the task keeps no result, as `:app:architectureTest`, which reads the
  whole repository. The nightly build runs with no build cache.
- **A name shown in two places is told by its tag** (`TestTags`: the bookmarks, the note, the tabs, the tasks, the
  tree), never by where it is on screen. `scrollTo` is given the list that holds the text when the window has long ones.
- **On main a run of CI always ends.** Merges made meanwhile wait for one run, the newest's: a merge between two others
  may have no result of its own.
- **The three checks main requires keep their names** (`ci.yml`): of documents alone they report from Linux. If the job
  that looks at what changed fails, everything is built.
- **The commit hook only checks,** and it checks the working folder: format and stage before committing.
- **Left open:** 4.7-01 and 4.2-05 were not run with a model since their mend; what they check was tried without one.

**2026-12-29, `fix/sync-loses-nothing` (one pull request into `main`, the first of the release goal):** sync loses no
note. The causes: `docs/history.md`, "Sync loses nothing 2026-12-29". To know to go on:

- **Only `VaultMove` brings a commit to the vault**, a repair's too, in this order: its goal in `refs/notekea/moving`,
  the files, the index, the branch. `JGitRepository.git` finishes a move cut short before anything else, keeps it while
  another Git is at work, and lets it go when it cannot be finished: what the person writes has to be committed, and the
  next pull brings the rest. Nothing is written over: what is in the way waits in `.git/notekea-moving` until it is read
  again (`MoveRoom`), and a file enters a place by a hard link, which the disk refuses if something is there
  (`FreeFile.enter`; where there are no hard links, a plain move, which looks first). Opening a vault and leaving it
  empty the room.
- **`VaultBeside` is the one place that puts a version beside its note.** It takes the path and carries its privacy: a
  private one is written in `info/exclude` under its new name before anything has that name.
- **"Is this private?" is asked in one place** (`NeverShared.shareableOf`), and never of Git's library: it reads a list
  that begins with a byte order mark, or whose capitals are not the file's, as if the line were not there.
  `IgnoreReader` reads the lists as Git itself does, and `NeverShared` adds the app's own list and the paths kept
  private, as the vault's `.gitignore` comes before `info/exclude`.
- **A `.gitignore` that shrinks or goes shares nothing without a question,** whoever changed it. `SeenRules` compares,
  at each commit and before a move that changes a list, with the lists of Notekea's last one (`refs/notekea/seen`, which
  moves on only to a commit compared with them, `SeenRules.follow`) and of `HEAD`. What it uncovers is written, by the
  outermost path the lists kept out (a whole folder, with what is written there later), in `info/exclude` and asked
  about (`KeptHereDialog`): Sync them takes the lines out, Keep here leaves them.
- **A repair replaces nothing without a copy** in the trash, unless its bytes are the ones it writes, and it repairs
  only what it knows whole (`UnfinishedMerge`): a merge or a rebase, with what Git set aside to begin
  (`MERGE_AUTOSTASH`, the rebase's `autostash`). Anything else (a bisect, a commit picked or reverted, `git am`, notes
  marked `assume-unchanged` or `skip-worktree`, a clash with no merge) is `SyncError.LeftByGit`, and a worktree or a
  submodule is `SyncError.LinkedCopy`: nothing is touched, and it is to be finished in Git. To refuse loses nothing, so
  a rare state gets a refusal and not more code.
- **What a repair takes out goes back to its place or to the trash,** never beside its note, as it may hold Git's marks
  or a commit left behind: its folder in the room has another name (`replaced`). Going back to the repository is
  remembered only once the merge is undone, so one the person ends by hand meanwhile is not discarded.
- **What `MoveRoom` cannot put back stops nothing.** It waits in a folder of its own, is not taken for deleted, and is
  named with the files that could not be read.
- **The person's Git settings are theirs.** A push goes to the remote's `url`, never its `pushurl`, and what a sync
  brings and sends is told each time instead of written in the configuration. Only `core.autocrlf` is set, for this
  vault. The commit hooks of the vault do not run.
- **A version of Git's leaves `MoveRoom` only when the one that replaces it is in the vault,** so a full disk leaves one
  of the two and never none.
- **What decides about a text reads the text:** `VaultFiles`, never Git's index, which trusts lengths and times. A
  commit does not read again a file whose identity and change time, the system's own, are those of its last reading
  (`SeenFiles`); a move always reads, and so does the count of pending changes.
- **One operation at a time over a vault, among programs too:** `VaultHold`, a lock of the system on
  `.git/notekea-lock`. Whoever holds it knows an earlier Notekea is dead, so its locks are cleared by what it wrote down
  (`HeldIndex`, `LeftLocks`), never by their age. A disk without such locks, as some shared over a network, clears
  nothing.
- **A commit holds Git's index from its first look to its end** (`JGitCommit`, `Staging`), and looks there for a merge
  left half way. It stages by name: what `LargeFiles`, `MissingNotes` and what cannot be read hold back stays as it was
  committed. Whatever deletes or moves an entry of the vault goes through `NoteFileOperations` or `Trash`, whose
  recorded versions tell the sync it was the app (`AppRemovals.recording`, written before the entry goes, a file each in
  `.git/notekea-removed`, only in a vault that syncs).
- **Whether a note is there is read from the names its folder lists** (`VaultNames`), not asked of the disk: macOS and
  Windows say a note renamed in its capitals is there under both names.
- **Left open:** a file past 100 MB deleted or renamed here stays under its old name on the other devices, to be deleted
  there. Going back from another remote that failed (`JGitStart`) copies what was written meanwhile to the trash first,
  a large file too; if it cannot be undone, nothing syncs until it is, as a commit there could empty the repository. A
  repository on its own branch that also has another `main` does not connect: it says which branch to rename, as Notekea
  cannot know which one the person wants (`BranchTakenException`). What the person's own `git add` and `git commit` take
  from the trash is shared, as that is their commit. A Git command that starts after Notekea was killed and before it
  opens the vault again, and holds the lock of a branch at that moment, loses that lock. The marks a `git stash apply`
  leaves in a note are committed like any text, as Git says nothing of an operation half done, and so are those of a
  note renamed in the middle of a merge. A vault whose repository gains a `.gitattributes` with line ends has its notes
  shared with those ends, so a note edited elsewhere at that moment is kept in both versions. A vault cloned by a Git
  with `core.autocrlf`, as the installer for Windows sets, has other line ends on the disk than in the repository, so
  its first sync shares every note with the new ones; to tell them apart, each file would have to be read twice. A list
  that named files one by one or by a pattern (`Draft*`, `Private/*`) and is lost keeps here the files there were, not
  one written later: only a whole folder is kept with what comes later. For after this version, a small way for the
  commonest: read a lost `Folder/*` or `Folder/**` as `Folder/` when no `!` line follows it. A `.gitignore` never
  committed and then deleted here is not known to `SeenRules`, so its files are shared without a question. The app has
  no way to undo Keep here: the lines are in `.git/info/exclude`. `[[:upper:]]` in a list, where capitals do not count,
  is not read as Git does. A file, not a folder, called `.trash` is not kept out. A push says Git is busy when another
  program fetches at that moment. The token's notice is not shown again after a restart: the sync then says its sign-in
  failed. **Not run:** Windows (its file identity, the files OneDrive keeps online), and the smoke test by hand.

**2026-12-29, `fix/no-lost-text` (#445, one pull request into `main`):** what could lose text or files, from a review of
the whole app: eleven points, each with its test; the twelfth, a synced file grown past 100 MB, is done in `fix/sync-loses-nothing`.
The causes: `docs/history.md`, "Lost text 2026-12-29". To know to go on:

- **A draft is kept at each autosave the note could not take** (`EditorUnsaved.keepAsDraft`), over the text it was typed
  on, and goes when the note is saved or typed back to what it was. It is not told as kept: nothing left the editor. It
  follows the note's renames, open or not (`UnsavedDraftStore.move`).
- **A property's change waits in one place** (`EditorProperties.change`), the form's, the source's and a template's, and
  is written with the text once the question about the note is answered.
- **`FetchedPage.isWhole` is the browser's word** (its `load` event), never a measure of the text. A page that fires it
  and goes on fetching passes for whole.
- **Reads and writes of a note use its exact name** (`OkioNoteContentStore`): a path from the settings, or one Notekea
  names itself, goes through `NoteFileOperations.placeOf` first.
- **Left open:** the draft of a note deleted or renamed outside is on the disk, but nothing shows it if Notekea dies
  before it is answered, as the note is no longer in the tree by that name. A page that never fires `load` in 20 s is
  not updated, and counts among those that could not be read. The chat does not say that a page it read was half
  loaded. A repository that already holds two names that differ only in case does not sync on Windows and macOS until one is renamed; the check
  takes accents written in two forms for one name too, as macOS does, where Windows tells them apart. The smoke test by
  hand is not run.

**2026-12-29, `fix/text-kept-right` (one pull request into `main`, the second of four that take out fragile code):**
points 13 to 32 of the review of the whole app, and one resolver for embeds. What each was, and why the old rules were
there: `docs/history.md`, "Text kept right 2026-12-29". To know to go on:

- **What the chat reads changes in four commits, each apart so that it can be measured and taken out:** the blocks the
  pages of a section share and the space before a point; the prompt of a query ("at
  least", "at most", the rest as it was); and the address beside each page of a section's index. The first pools gave
  782 of 874 against main's 783, so `find` reads as main's again for a tag no note has: the model is shown the query
  that found nothing, and only the person is told of the tag, with the closest ones. Run again, they gave 783.
- **Two changes were taken out by their measure (points on the blocks a page repeats and on its tables):** with either,
  two blind judges counted more errors than main's in 54 questions to the web (6 and 8 against 7 and 9 for the blocks,
  7 and 10 for the tables). So a page's block is still kept once, and a cell drawn over several rows is written in the
  first alone. Both are true to the page: worth trying again with another model, or in the clips alone.
- **At the first start** the notes are read again from disk once (`10.sqm`), as cached tags were cut and tasks lost.
  The search index is not made again: a note with a code block left open in a quote is cut as before until it changes.
- **At the next update of the web sources** each clip is marked again with `ArticleMark.EXTRACTION` 4 and keeps its
  article, unless a part of it is replaced in its place. A site's menu that its page does not mark as one is no longer
  taken out by being repeated.
- **`LinkResolver` alone says which file an embed shows**, opens and follows on a rename (`Embed.fileAmong`). A bare
  name that several files share is the one of the note's folder, then of its attachments folder, then the shallowest,
  then the first by path: what notes already showed. A Markdown link that is no embed (`NoteLink.isEmbed`) leads, after
  the note's folder, to the root's, as it did. The chat still reads none of two documents of a name, unless the link's
  folder, the note's or a Markdown link to the root says which.
- **Not of this round, mended in it:** a new note or folder lost its name field when another note was saved at that
  moment, which failed 1.4-04 now and then on the Mac. `reduceTreeLoaded` keeps the entry being named. Once named, its
  row may still leave for a moment, until the watcher tells of it.
- **Left open:** a site's pages that end in `.php` are still not offered (point 28): nothing in a link's address tells
  them from `/wp-login.php`, and an update clips new links without asking. The weeks of any language but English are ISO's (`WeekCount`), which is wrong in a
  few, as Brazilian Portuguese or Japanese. `WholeWord`, `CardPatterns.WORD`, `MentionsFinder` and `PropertyKeys`
  still end a word at a Hindi or Thai mark. "й" is found by "и". The smoke test by hand is not run.

**2026-12-28, `feature/web-browser-4` (#441, one pull request into `main`):** pages are read by a
Chromium browser alone (`ChromiumPageFetcher`). Why, and what was measured: `docs/history.md`, "Web pages read by a
browser 2026-12-28". To know to go on:

- **The guard is what keeps the local network out** (`PageGuard`): a proxy on 127.0.0.1, with a password for each
  browser, that looks up every name itself and connects to the address it judged, so a name cannot change under it.
  Chromium is told to look up nothing. Never give the browser a way round it (a bypass list, QUIC, WebRTC).
- **One browser is kept** for all read inside `PageBrowser.kept`: a turn, a clip, a search in a site. It ends with it,
  on cancel and on quitting (`BrowserWithApp`, as nothing closes Koin). It takes its orders by two pipes and no port,
  which any program of the computer could use, and leaves when they close, so also if Notekea dies; Windows gives them
  by inherited handles (`WindowsPipe`) and ends with a job whatever the browser started. Killed, Notekea leaves the
  empty profile, deleted when the next Notekea or browser starts, or a later one if Windows still holds its files; it
  is its owner's only while that process started before the profile was made, as the system gives its number again. One
  that this Notekea could not delete after closing its browser is tried again with each next one (`BrowserProfiles`).
- **Who orders the browser never waits for it to read** (`DevTools`: one thread alone writes, one reads and closes the
  replies), and `BrowserProcess.close` never waits for its pipes: one that hangs is ended in 2 s. Quitting takes 5 s.
- **Pages the person ticked and none of them read** end the turn by code (`TurnWeb.endOf`), with the first one's reason
  and the sources not ticked. Of pages read without asking (the setting as it comes) or written in the request, the
  model is still the one that tells it.
- **A checkbox with its text is `NotekeaLabeledCheckbox`:** `NotekeaCheckbox` draws no label, it only says it to screen
  readers. Three lists of the chat used it as if it did, so the sources had no title.
- **Every document of the tab is judged** (`PageLoad`), the first and those its scripts lead to, and its body is taken
  by parts, given up over 10 MB and handed back to the browser whole. A body sent with no length and cut halfway cannot
  be told from a whole one: Chromium gives both the same.
- **`ArticleMark.EXTRACTION` is 4**: raise it whenever the extractor gives other text of the same page.
- **Recorded pages** replay as before; from the extractor's commit on the same page gives other text, so a comparison
  with the same pages is made at the commit before it.
- **Left open:** a Chromium from a Snap or a Flatpak is not used, as it may not write the profile; a new pinned version
  asks for the download again (the older is deleted: `ArchiveInstaller`, FFmpeg's too); where AppArmor's switch keeps a
  downloaded browser out of the sandbox (Ubuntu) none is offered, and Chrome or Edge has to be installed; some sites
  refuse the browser; pages take longer than a plain download; a redirect is followed up to Chromium's 20, not 5; what a
  site writes inside a `<button>` is left out (the stops of an Airbnb tour); where a page has no `main`, the menu,
  search and offers above its heading take up part of the 3,000 characters the model is given first. Beginning those at
  the heading that says the page's title was tried on the saved pages and left out: four starts got much closer to the
  article, but Britannica's began at a section 9,000 characters on. Moving that text after the article glued words and
  cut dates. The smoke test by hand is not run. Two versions of Notekea open at once delete each other's browser and
  FFmpeg, which is accepted. A clock moved with two Notekeas open can make a living profile look abandoned: the page
  being read then fails.
- **Measured against main:** the pools and the conversations without the web are the same, and the web's are a little
  better, 10 s a question slower: the end of the same section of `docs/history.md`.

**2026-12-29, `fix/chat-sure` (one pull request into `main`, the third of four that take out fragile code):** what the
review of the whole project found fragile in the chat, each in a commit of its own, so that one that measures worse can
come out. The causes: `docs/history.md`, "The chat's fragile code 2026-12-29". No smoke test by hand is run. To know to
go on:

- A move goes to a folder the vault has or the card makes: the model is told when there is none, and makes it first. A
  name without its accents finds its folder (`NamedFolders`).
- Which open task or line is meant asks for words the line holds, all of them: "pay rent and utilities" is not "Pay
  rent", and the person is asked.
- A line to remember is kept at once, but one with a number as long as an account's waits on its card, however it is
  spaced (`AccountNumbers`). One whose check digits say a card or an IBAN is refused; in lower case an IBAN is told by
  them alone. **Limit:** one long number in ten passes a card's check by chance, a date or an ISBN too: it is refused,
  and said.
- The same words in another order are two lines to remember, as "Laura works for Ana" is not "Ana works for Laura".
  **Limit:** when the second is meant to correct the first, both stay and nothing is told.
- A rewrite that leaves sentences out twice shows them on its card (`GoneLines`) in place of being refused, so that a
  note can be made shorter; one in other words says that the old text is replaced whole. A figure added, a link, a task
  or a part lost still refuse it.
- A section written again takes the first one's place, and the card lists the lines of it that go (`PlannedStep.unsaid`).
  **Limit:** a line that another change of the card writes is listed too.
- Of several items added to a note, each is asked about by itself where it goes (`Chosen.item`).
- A note the last answer made is kept by its path, and by its name when it was moved since (`TurnNotes`). The model is
  told its name alone, as before, and the path only when another note has that name (`ActionContext.lastMade`).
- With no question mark, a question beside a change is looked for only when the request asks nothing of the web
  (`QuestionBeside`). **Limit:** with both ("look up the price, add it, and tell me what else is in the note"), the
  question is answered only when it has its mark.
- What says how to write a note (`TurnTask.how`) takes out only whole lines under the request's first.
- A yes typed to a web search is the whole answer and names nothing of the query (`AcceptedAnswer.isOnlyYes`).
- The start alone of a page or of a note talked about is told under the answer (`AnswerStep.Cut`).
- How "1.250" was read is told for the sums of `calculate` and `tally`, not for those of `CountTool` nor `TableSums`.
- **Limits:** a conclusion that writes the word "No" or "10" may ask for a note of that name to be read; "no tag" asked
  of a folder there is none of, but a tag, lists the untagged notes of the whole vault as "tagged" with it; a skill of
  one long line is cut with nothing said; the line that tells what was cut is gone when the chat is opened again; and a
  new note asked for in a new folder "Papa" goes in "Papá" when the vault has it, as its card shows: "Papa" is made
  only when the folder itself is asked for.
- **Left, in main too:** a line asked for in one section of a note can land at its end, with a reply that says it is in
  that section. A call that is not the change the request was read to ask is refused once and taken when it is made again
  (`AskedOtherwise`), and where a line goes is asked only between sections that hold a list or a table (`PlaceMarks`),
  not between the empty ones of a note just made from a template. The card does show the section it goes in.
- **Left:** the proposal of folders (`LayoutLines`) still drops by likeness the lines that move a note where it is. As
  a list the code writes, it needs another map, with every note numbered, and other prompts: a change of its own.

**2026-12-29, `fix/cited-links` (a draft pull request into `main`, not measured with the model yet):** every web link
the chat writes is checked by code (`WebLinks`), which takes the place of `PageLinks`, its tenth of the letters, and of
`AnswerLinks.kept`. Why: `docs/history.md`, "Web links checked 2026-12-29". To know to go on:

- **Known, it stays as written** (`TurnState.links`): opened now or linked by an earlier answer; in the person's messages
  (a site with no scheme too, "cp.pt"), in a note read or being changed; in a search's results or inside a page. A query
  and the case of a path are part of an address. One the model gave a tool is known by nobody.
- **The one exception, sources:** a link cited by its site, an address on it or the word the prompts show ("site",
  `AnswerLinks.LABEL`), to an address only seen inside a page, on a line an opened page tells (`PageCited.backingOf`),
  leads to that page; never when a page says the line right beside that link (`WebLinks.sourceOf`).
- **Unknown:** cited by the site alone, or by that word, it leads to the one page opened on its site; by that word, else to the opened
  page that tells its line (2026-12-29, `fix/text-kept-right`: "site" stood alone where the source should be); any other goes,
  and its words always stay. An address with a path, written whole, never leads to another page: it leaves its site's
  name. When unsure, no link is better than a wrong page.
- **Where:** `AnswerCited.inAnswer`, `streamedReply`, and `ComposeNotesUseCase` for what a card writes. A clip, a rewrite
  (`RewriteKept`), a chart and code are left alone.
- **Left open:** a false source under words of its own still passes, as does one the page links beside what it says; an
  address altered while copied is lost when it was written whole, or when two pages are opened on its site; a reply that
  is only talk gives no address of the model's own memory, and a command it writes outside code loses its address to the
  site's name; code indented inside a quote is not seen as code.

**2026-12-29, `fix/chat-final` (merged in #440):** the last of the developer's
goal of taking what is fragile out of the chat. It holds what was left of it (`fix/chat-leftovers`, below) and what the
final review of the whole chat found, each in a commit of its own. The causes: `docs/history.md`, "The final review
2026-12-28". No smoke test by hand is run (new cases 4.7-17 to 4.7-19). **Measured against main** (12B, 2026-12-29, on
`8450036a5`, the last commit that changes code; main is `090f263b9`):

- The pools: 782 right of 874, main 782. Five were lost and five won.
- The 158 usual conversations: 13 differ. Two blind judges agree on all of them: 5 better here, 1 better in main, 7 the
  same. About 130 are right with 8 errors, main 129 with 9.
- The 40 open requests: 12 differ. Five errors of main are right here: in four it asks where main picked by itself, and
  in one it ticks what main only said it had ticked. Two are wrong in both, and five are ties. The 16 on groups of notes
  have the same results.
- The sealed sixty: about 38 right, where main had 31 or 32. 45 answers are main's word for word. Of the 15 that differ,
  11 are right here, with 2 errors and 2 needless questions; main had 4 or 5 right and 6 errors. Two blind judges agree:
  10 better here, 1 better in main (a needless question), 4 the same.
- The 14 conversations where the person types the answer to a question, written for this: 12 differ, and main is wrong
  in all 12, as it hardly ever asked. Here 7 are right, 4 wrong and one asks a second time for nothing. Two blind judges
  agree: 9 better here, 2 better in main (here it asks again after a clear answer), 1 the same.
- The Auto-Test cases that ask the model: of 8, 3.3-10, 3.3-19, 3.3-20, 3.3-21 and 4.7-01 fail, all five the same way
  in main, and 4.7-03, 4.7-06 and 4.7-16 pass. 3.3-21 takes one step, where main takes ten.
- The frames of the vaults are recorded again: 28 of 2,130 decide otherwise. In 17 the search now finds other notes, a
  change that was in main already, and in 11 the model is asked something new.

To know to go on:

- `fix/final-which` (one pull request into this branch, not measured) mends five causes of those questions with no new
  call. A web not reached is recorded by `TurnWeb.problem`, told by the app's own line and never
  offered again; `HeldReader` is told when no change was made (`isUnchanged`), so that an answer claiming one is not
  shown; `HeldAlready.taskOf` tells of a task to add that is there with no day; `list` takes a folder given as a tag;
  and `TurnSources` takes the note meant as the source of an answer that names none. The loop's prompt tells a guess as
  the note meant, in main's words, and `MeantNotes` holds no change to one. Left open: a page that cannot be read
  (`FetchTool`) and was not ticked by the person is still told by the model alone.
- The end of a turn is in parts (`fix/chat-final-2`): `TurnEnd` picks how it ends, `EndQuestion` asks, `EndAnswer`
  writes the answer, `AnswerBeside` keeps the one given beside a change, `EndCard` makes the card and `WebOffer` offers
  the web.
- An independent review of the branch is mended in part by `fix/last-a` (one pull request into this branch, not
  measured). In `Namesakes` neither the call nor an answer in words proves more than what the person said, and a line
  settles its note only when no other of the name writes what the request says of it. The cost: an answer that names
  none ("the second one") is asked once more, and "both leases" is asked about when the frame did not find both. Once a
  search was written again, a later one loses its harmless words with no call (`SearchedWords`); the first still costs
  one, as a word the notes do not write may be theirs in another language.
- Which note or line a change is to, when nothing settled it, is one rule (`fix/last-marks`, one pull request on
  `fix/last-a`): what it touches is marked among its alikes by the model and the code counts (`ChangeMarks`,
  `MarkQuestion`). It asks about a note the model picked, which nobody was asked about. Of a line, the words decide
  (`LineDoubts`, `UnsettledEnd`), with the questions on their forms and their language; the marks look only at what the
  words ask nothing of, a paragraph or a task another note has too. With the marks deciding of every line, the pools
  fell from 782 of 874 to 752 (12B, 2026-12-28), 24 of the 37 lost by it (`fix/chat-closed-2`). Two calls a turn at most
  for each kind of thing, none in an everyday change; an item added to a note with two lists or more costs one. The
  bench is in `docs/agent-frame.md`, 5. More alikes than one question holds are left out. Where an addition goes follows
  the same rule (`trial/marks-additions`): the note, and in it the list or table (`PlaceMarks`), where none marked asks
  too. Measured in the app (12B, 2026-12-28), the 40 open requests went up and none of the 158 usual ones was asked
  about for nothing. On the pools (12B, 2026-12-28) two were: a rename that writes the note's whole name, asked if it
  was a day's note, and a line for yesterday's journal, asked if it was for the day before. Reading the name or the day
  in the request settled some by the wrong words, so it is asked: a needless question is better than a wrong change.
  **Limit:** which row of a table an amount is added to is not asked. In the bench (12B, 2026-12-28) the best wording
  missed 3 of 3 requests that fit several rows, with none marked, and none is marked of a new row either (0 of 4 wrong),
  so the count cannot tell them apart; two other wordings missed 2 and 3 of 3. The card shows what it writes, and where.
  Nothing checks what an answer claims of a state: a book ticked in a list, whose own property says it is not finished,
  was told as not ticked.
- A change to every note where the person speaks of one ("delete the note in the Trips folder") asks which
  (`OneOrMore`, `fix/marks-gaps`), with one call, made only when the frame says every one and two notes or more would
  change. Measured in the app (12B, 2026-12-28), of the 40 open requests only the one it was made for changes.
  **Limit:** in a language that marks no plural (Japanese, Chinese) it is read as all of them; the card lists them
  before anything is done.
- The independent review of those rules is answered in `fix/marks-last`: what was offered before is told by the thing
  and not by its label (`TurnTask.answersOn`), an item goes in the chosen heading's own list, only places of its kind
  are asked about, the same change to several notes asks which, and marks of a list that cannot be read ask. Measured in
  the app (12B, 2026-12-28), the 40 open requests and the 16 of `ConditionMembers` end as before it. Its second review
  is answered in `fix/marks-close`, after that measurement and with none of its own: an item under a heading that holds
  none of its kind stays there; after an answer in words, a change to a note that was not offered is asked about among
  those that were, those the frame was shown and its folder, as the question may have been cut and the person named
  another; each kind of thing marked has two calls (`MarkQuestion.MOST`); an option of the model's question that is a
  note's path, its folder in it, stands for that note, and a name alone does not, as it may be a category; and with no
  frame the one note of the last answer is the one meant. **Limit:** an item with no heading, in a note with one list
  and one table, goes to the list with no call, though the request may mean the table. **Limit:** with no frame, a new
  request of another note that the model takes for the one note of the last answer is not asked about. **Limit:** marks
  of a note that cannot be read still let the change go to its card, as none marked does. **Limit:** an answer by place
  ("the second one") is read by the model by the order it has itself, not by that of the buttons, and any answer in
  words settles the notes that were offered, whichever the turn then changes. **Limit:** when a request of one is made
  ready on several notes and one of them is settled, by a click too, nothing is asked and the others stay on the card.
  **Limit:** "the same change to several" is told by the kind of change alone, so two texts of a request, each for its
  own note, may be asked about when it is read as of one note. **Left out:** giving the model the options with the
  answer, and looking at the change once more after it. In 14 conversations answered in words, and the 40 open ones
  (12B, 2026-12-28), it mended none and four were worse: three asked again after the right change, and one ticked a
  single task of "las dos". **Left out too:** looking at a note changed by a request that the frame reads as of no note,
  as is done with no frame. It changed nothing in 70 conversations, and in one of 158 (12B, 2026-12-28) it asked which
  note when the request pointed back to the one the answer before rested on. **Limit:** the frame reads the answer by
  itself, so when its words fit several other notes it may ask about those before any step.
- `ConditionMembers`, which reads each note of a change to every one that meets a condition, was measured on and off
  (12B, 2026-12-28, 16 requests written for it before any answer): 14 right with it, and 13 or 14 without it, by how
  one is counted, with 142 calls fewer (361 to 219). It stays for that one: it finds a note the request means that is
  lost without it. **Limit:** that request is wrong both ways. With the rule, a note that meets it is dropped; without
  it, `ProposalReview` sets aside two that do, told on the card: it lists each note by its properties and open tasks
  alone, so one that meets the request by its text shows it only in what the search found, told apart from the list.
- What a search adds to the request is looked at by `SearchedWords`: words of the notes, of the chat or of a note's name
  are never sent unasked. The query is written again by a call that sees the request alone (`WebQuery`), or, when the
  request does not name what it searches (`WordsQuestions.UNNAMED`), shown once and sent by a click. What the chat
  searched before, and the requests it was for (`ChatEntry.searched`), is no news to the web and goes with no call;
  after a no to a search shown, only one in the request's own words goes, whether a note was read or not.
  A yes typed sends it as its button does (`AcceptedAnswer`, 2026-12-29); any other answer, and one not read, is a no.
- **A word of the loop's prompt, or of a tool's description, changes answers that have nothing to do with it.** The
  joined branch lost six of the usual conversations to one against main, and four of the six came from one word of the
  loop's prompt (`list`: "Tag untagged" in place of "Tag none"); with main's words back they were main's again, word
  for word. So a mend goes in the code or in the tool's result, and a prompt change is measured alone
  (`GUIDELINES.md` §16).
- `Namesakes` is the one rule of which note of a shared name a change may be to; `WhichNamesake` asks at once.
- What a card leaves out or was cut short of is told under it with no question (`ActionProblem.NotesUnasked`,
  `EndedEarly`), and the figures nothing backs in one place for an answer, its tables or a card (`ChatEntry.unbacked`).
- An answer is drawn above its tables (`ChatMessages.Written`). It never was: the tables took its place. One to a
  question asked beside a change is drawn over its card (`AgentStep.Proposed.isAnswer`, told in `EndCard.of`); the
  model's line on the changes is not, as the card says them.
- `WebLinks.kept` is the one rule of which web links the chat writes, in answers, replies and cards (below).
- A note's figures are read by `FigureReader`, one for each note, never by a `Regex` of the tool's own. `Arithmetic`
  writes 3.734 as 3.7340, so that no result of the app can be read as thousands.
- `DatePhrases.isCountedOn` says when a phrase counts from the day it names, so `AskedDays` is told by none.
- `ComposeNotesUseCase` settles all the card shows: a template filled in (`content`), the headings a text goes under
  (`ActionStep.places`, by `AddedPlace`), the lines a rewrite leaves out (`gone`, by `GoneLines`) and the figures made
  up (`unbacked`). Where a text goes (`UnderHeadings`, `TaskInserted`, `AppendedText`) is in `chat/domain/writing`, and
  Do it uses the same.
- A template that is not read makes no card; one not read at Do it takes the plan back.
- A history not read is set aside as `<vault>.unread-<n>.json`; a compaction that fails keeps the conversation as it is
  and is tried again once four more messages were asked, which is what the model is shown of them.
- What becomes of a change asked with a question (its card, a question back, nothing to write it from) carries the
  answer (`AnswerBeside.on`), and the history keeps it with the figures nothing backs and why the web gave nothing.
- A task is its messages apart, the sources ticked under one with it (`TaskPart.GoesOn.pages`): `TurnTask.given`, the
  text of a new note, is never another message.

Left open:

- A total asked for as a row of a table may come as a new note, without the total.
- A request that only gives a task its day may tick the task as done.
- A price per square meter, when only a property writes the area, may name the wrong project: `tally` refuses the area.
- Two needless questions about a note the request already tells, in the pools: a rename that writes its whole name, and
  a line for yesterday's journal.
- An answer typed to a question is not always followed: "none of them" gets a reply that does not fit, "both" of two
  tasks ticks one, and the answer to a card that already named two notes is asked again.
- An answer on what something cost may add the price of another visit to the one asked about.
- Before any note is read, a query that paraphrases or translates a word of a note's name or of the chat is not known
  as private: only the same words are. Telling it needs a question to the model at every such search.
- The words of `notekea/Notekea.md` are not looked at in a query, though the model sees them.
- Once a search was written again, a second one that narrows it with words of the notes is refused, not asked about.
  So is any with words of the model's own after an answer typed to the search shown.
- The mark of a figure nothing backs is not kept in a note saved from the answer. A figure of an earlier answer is
  marked when no step of this turn gives it.
- Units written as words are not told apart: a sum of "90 min" and "2 h" is 92, its lines listed beside it. It would
  take the units of each language, or the model asked for each line.
- A "1.250" with nothing in its note to tell thousands from decimals is read as thousands, and the person is told so
  under the answer ("1.250 = 1250", `ToolResult.assumed`, 2026-12-29), not under one beside a card. The model is not:
  told in the tool's result, it lost 3 requests of the pools and won none (12B, 2026-12-28).
- A line the model names twice by mistake in a `tally` counts twice; each is listed with the result. Counting it once
  (`fix/chat-closed`) made one payment of a price written once and paid by several, and lost 2 requests of the pools
  (12B, 2026-12-28), so it is as before (`fix/chat-closed-2`).
- A figure only a note's properties write is refused by `tally`, which reads the notes' text; `count` adds up a property
  of many notes.
- When the model gives `tally` a whole line as the figure, an amount of one digit joined to letters after a number is
  taken for a unit's ("Night 2 EUR5" is 2, and so is "2x4"). The result lists the line beside its value.
- In a note whose only other marked figures are an hour ("10.30") or a version ("2.4"), a "1.250" with no currency is
  read as 1.25, as they look like decimals. The tally lists the value beside its line.
- A date in a task's text is its due day (`NoteTaskCollector`), so "send the report of 2026-10-03" is due then. It is
  what the Tasks view, Today and the search by date were made with (2.11, "dates in the text are understood"), with its
  own test. To change it, a task would keep whether its day is marked with 📅, and each view would say which it shows.
- A task due "November 15", asked for in December, gets the November gone and not the one to come, as "it was due
  November 30" must keep its own. The `date` tool tells both days, and the card shows the one taken.
- In a language that is not English or Spanish, a span on a whole date ("fünf Wochen nach 2026-04-03") is still read as
  that date, as its words are not known.
- Any number of a line that says the task may prove its day (`UnaskedDue.isDayIn`), as decided before.
- The chat does not say that a history was set aside: that needs a notice, a choice of the developer's.
- A text for today's note, when the request names no note, has no heading on its card: the note is known at Do it.
- A line reworded with half its words or more is taken for kept, as only its words are compared.
- Moving a note's lines by their numbers, for a request that only orders them, would lose none by design. It is a new
  thing asked of the model: a bench first.
- A conversation longer than 6,000 characters is compacted by its latest messages: the oldest are not in the summary
  (`CompactChatUseCase`), as in main. To keep them it would be compacted in parts, a call each.

**2026-12-28, `fix/chat-leftovers` (now in `fix/chat-final`):** what the Auto-Test and the batches of the days before
left to mend, each at its cause and in a commit of its own, so any can be left out if it measures worse. The causes:
`docs/history.md`, "What was left of the chat 2026-12-28". To know to go on:

- An opinion on a note that was read is told: a conclusion backed by what holds part of the task, or by the very note
  it means, is never replaced by "not found".
- An optional field a tool is given as "none" is what main makes of it. Taking it for not given, for every tool, lost
  two answers of the pools and mended none: the note told apart by the word was no longer told apart.
- "In Spanish" after an answer is talk, which says that answer again whole.
- `FigureValues` reads "2 1/2" and "2½" as one figure. "1/2" alone is still two, as it may be a day.
- A day given to `date`, `days` or `tasks` is read whole or not at all (`DatePhrases.whole`).
- A line's words that another note writes are not settled on a note named by one of them (`FrameGroups`).
- A reminder is read apart from a task (`AskedChange.REMINDER`), and its card says that nothing will alert. A task's
  hour is asked for once in its text, and told on the card when it is left out (`UnkeptHour`). Both sides are read as
  times of the day (`TimeOfDay`): "17:00" keeps "5 pm", and "tomorrow at 9" on the 8th is an hour.
- "The week of 2026-12-09" is its seven days for `tasks` (`DatePhrases.weekOf`), and that day for `date` and
  `days`. A note is still told by the day written, not by any of its week, which would find more notes and ask which.

Left, measured with the 12B at 3 bits and with no mend found:

- A note's words in another language may be copied as they are ("2 1/2 cups" in a Spanish reply, case 3.3-19): the
  answer's prompt as it is did so in 2 answers of 10, and one that asks to translate them in 7.
- An amount asked "in digits" may come without its unit (3.3-21): 2 answers of 10 were marked wrong, one of them for
  that, with the prompt as it is and with one that asks for the unit.
- An answer that writes an ordinary word that is also a note's name, "the open tasks", still makes the loop read that
  note once (`UnreadConclusion`). Asked for the names of an answer, the model never takes such a word for the note (0 of
  10), but misses 6 of 10 notes that are named, so it cannot decide. It costs a step. The answer that ended as not found
  after it did so for another cause, the opinion above.
- Words that count minutes are not read: a task that writes "4:45" keeps "5 menos cuarto", and also a plain "at 5"; and
  "at 9:30" is told as left out of "at half past nine". In a language whose days are not read, only an hour written as a
  clock does, "17:30" or "17h30", is looked for.

**2026-12-26, `fix/flaky-tests` (one pull request):** the tests that failed at random on CI, each at its cause.

- `ChatFollowingTest` looked for the end of an answer before its Markdown was read, on a background thread that being
  idle does not wait for. It waits for the text now. In the app the same reading emptied the text at every change, so
  an answer being written could blink: `NotekeaMarkdown` keeps what it shows until the change is read,
  and that text takes no clicks meanwhile.
- `NotesRunTest`, `PersonalNotesMemoryRunTest` and case 1.14-09 lost a shortcut pressed while a note was opening and
  nothing had the keyboard. The app's window gets every key; the tests' only reached what is focused, so `CaseApp`
  takes the keyboard whenever nothing inside it has it.
- Cases 1.4-03 and 1.9-06 close Notekea right after a change, and the app did not wait for the sort, the side panel nor
  the tabs to be saved. They are flushed before the window or the vault closes: the preferences beside a rename's
  links, and the tabs last, after what the close itself renames.

**2026-12-25, `refactor/chat-checks-27` (one pull request), the fifth of the developer's goal of taking what is fragile
out of the chat:** what the tools, the end of a turn and the writers still corrected, guessed or listed in words, one by
one. Each was prevented (the wrong option is not offered, the code does it, the person is asked), replaced by a small
question to the model whose answer the code checks, or kept with its reason. It was written over days, language and
citations said in fixed forms, which are left out (below), and brought here without them: days are read by
`DatePhrases`, the language of a reply is told by `SpokenLanguage`, and links are written and mended, as in main. No
other decision of the table rested on those three. What to know to go on: a tool has one name in its call, its result
and its refusal (with main's names put back, 121 right of 142 against main's 125 on 2026-12-27, no better); the open
note is "this note" in every call (`VaultNames.OPEN_NOTE`); "remember that…" is kept at once, its card done with Undo; a
turn is given the whole memory, up to 3,000 bytes (`MemoryLines.given`), and one that no longer fits is said; a word
only alike opens a choice, and the code alone settles none by it (`FrameWords`), of notes nor of lines; a topic of the
guide is found by its title alone. New short questions to the model: the topics of the guide, the country of a search
and of each query, the names of a conclusion, which name of the memory a request says, whether a value nothing writes is
left to the chat (`WordsQuestions.LEFT_TO_CHAT`), and the basic form of two words alike (`FramePrompts.FORMS`), and
which words of a request only say it is a note (`FramePrompts.CALLED`), and whether the person says yes to a day or a
value the chat put to them (`WordsQuestions.ACCEPTED`), asked only when nothing else proves it: of 47 answers in seven
languages, 18 of them a yes, the model read every one right. The lines under a request that only say how to write the
note ("include the prices") are told from its text by a question of their own (`WordsQuestions.HOW_WRITTEN`,
2026-12-29); not read, they are all the text's. Open: a word of the thing the line has only in another form
("Bertas" for Berta) costs one short question to the
model before the person is asked, and in a note of one line nothing is asked, as there is nothing to choose, and the
card shows it; "the call at 3" may be taken for one at 3:30, as "the one at 10" is at 10:00; a figure or a name
corrected by a second append leaves both texts on the card, while a second list meant beside the first under the same
heading takes its place, as that section written again, and the card lists the lines that go; a property's
value in another form than the task's ("terminado"
for "terminada") is refused when no note has it for that property, with the task's own form to be written, and the model
may still ask for it: no form of a word is told from another without a list of endings. Compiled and tested by CI alone.
Four limits more, of the last review: a value of the chat's last answer that the person points at ("ponlo como género")
is asked for, as no clean rule tells it from one the chat made up; a figure worked out in an earlier turn is held twice
when a follow-up only says it again, as a turn kept does not say which of its figures were backed; an answer that
refuses a day or a value by writing it ("not on May 8") still writes it; a number of a line that says the task may still
be read as its day ("the 3 notes called Trip", the 3rd); a day the chat asks about is read in English, in Spanish or as
a whole date, so in another language "Ja" leaves it out, told; and "22:00" for the "10 pm" of a note is a figure not
found, as nothing in the code reads am and pm. Measured on 2026-12-28 with the mends of that review, against main and by
two blind judges, the conversations had **129 right of 144 and one split, main 128 and one split**, 9 errors each, and
one needless question, in a conversation main fails too; the pools **780 (390 and 390), main 777** (391 and 386). Merged after the
rules of the chat ([notekea#380](https://github.com/juanchurtado1991/notekea/pull/380)). The smoke test by hand is not
run.

| Check or list | Decision | Why, and what prevents its error now |
|---|---|---|
| A document of the same name read from another folder | Prevented | The link is resolved as the vault does; one that could be several is not read (`AttachedTexts`) |
| An unread memory section taken as People | Prevented | The grammar admits only the memory's own sections, and one not read is refused (`MemoryTool`) |
| A task refused as unasked | Asks first | The words of the request are asked for it before it is refused (`AskedOtherwise`) |
| A clip of an address not written | Prevented | `clip` is offered only when the person writes an address; of several, never the first is taken (`UrlsNamed`) |
| An answer to keep written again | Prevented | `create_note` is offered in place of `write_note` (`Toolsets`) |
| A text given lost, "not in your notes" | Prevented | The text the request gives is the note when the model repeats it, or its sources give none (`DictatedNote`, `ComposeNotesUseCase`) |
| A text added again | Stays | Protects notes. It replaces the first only when it holds all of it (`AppendedText`) |
| Two charts of one name | Asks | The first of them was a guess (`VaultNames`) |
| A link of little relation | Gone | Judged by a score (0.70) until 2026-12-29 (the developer): the card shows each link, and the person decides. Only a note linked to itself is left out, and said |
| A property's value no one wrote | Asks | Was the list "none, null, n/a" (`UnwrittenValue`). One the person leaves to the chat is taken, as the model reads it, and the card shows it. One the chat proposed in a question is taken only once accepted. "None" as a title or a folder still reaches the card |
| The first of several notes by a word alike | Asks | One the request names by its folder, its name or its day is meant; with several left the person picks, or the model backs what else the request says (`TaskFramer`) |
| A sum written wrong | Gone | Never written over since 2026-12-29: a third figure that is no total was "corrected". A figure nothing backs is told under the answer, but not of a sum with a number that cannot be read whole ("1 200", "1.2k"), so a wrong result of one digit, or one written elsewhere in what was read, is told to nobody. A result with a letter after it is not read whole either: "450 + 320 = 780kg" is told to nobody (`SumsChecked`). Until then the code did the sum again |
| A name the answer lost | Stays | The model copies the names and the code looks for them; a capital only says when to ask. Those the draft only sets aside ("Harrow already has", of who still has to sign) go in a list of their own and are not asked back; what must be in what was found is both (`AnswerNames`), measured below. Since 2026-12-30 every reply in JSON of the chat's model is read by one reader (`ModelJson`): a pattern cut the list at a bracket or a quote inside a name. One that lacks only its last brace is read when it has all its schema requires (`fieldsOf`) |
| A move's folder taken as its target | Gone | The grammar cannot write it |
| The folder "Tags/" | Gone | A tag is read by its mark |
| A due day no one asked for | Prevented | Left out when `add_task` is called, whatever day it is, and the model is told so before it writes its reply, and the card tells the person. It stays when the request names a day, when the person, asked back, writes it or says yes to it (`AcceptedAnswer`: the chat's question alone proves nothing, and an answer not read is no yes), or when one line writes both the task and the day (`UnaskedDue`): the request, a note or page read, a task of the vault or of the card that waits, the memory, or an earlier message of the person. Words for the day copied otherwise than they are written are unread (`CopiedWords`) and asked for apart; so twice, they name no day. A number the task's own text writes ("buy 10 eggs") proves none |
| A year that is past for a day with none | Stays | The model still writes whole dates (`UnaskedDue`). It works only for a day over half a year past whose month is said in the turn's language or in one of the app's |
| A day that tells a note or a line apart | Stays | Read by `DatePhrases`, so in the languages of the app and that of the turn; a day it does not read tells none apart, and the person is asked |
| A tag or property the task does not write | Stays | Told once (`UnwrittenWords`). It acted 3 times in 158 conversations |
| Items of the last answer left out | Stays | Told once (`AnswerItemsLost`). It acted once in 158 conversations |
| A value only an earlier request wrote | Stays | `FollowedValue`. It acted once in 158 conversations |
| General text no one asked for | Stays | `GeneralPart` leaves it out without a word. It never acted in 158 conversations. None of these four did in 874 questions of the pools: they stay as they protect notes from values no one asked for, items lost and text no note backs, and so rare, switching them off was not measured |
| Notes that do not fit a change | Stays | `ProposalReview` takes them out of the card. Without it, 348 right |
| Words of the guide's topics | Gone | The model picks the topics by their titles, in any language (`HelpTopicReader`) |
| Common words of notes, of memory lines and of what a turn read | Gone | A word is worth what is rare (`PropertyPassages`, `SqliteStepMemory`), and the memory is given whole, but to a step that may search the web, whose query leaves the computer (`TurnSetup.searchingOf`) |
| Countries, their names and the words before them | Gone | The model reads the country in any language, and the code checks the words and the ISO code (`CountryReader`); the country a query names comes first |
| Words for "a note" and "this note" | Gone | The model says the thing's words again without one that only means a note, none when the request only points at it, and the code takes only words of the request (`FrameCountReply.name`); the open note has one name in a call |
| Endings of words in a note's name | Gone | A word finds another it starts, two letters longer at most (`FrameWords.isAlike`). It settles nothing until the model writes one basic form for both (`SameWords`), for a note by its name, its folder or its title as for a line; with two forms it is no word of that note, so "Luisa" is not Luis, though his is open. Else the model picks the note, or the person says. A line does not write a word it has only alike: before the person is asked, the model marks which lines the request may mean (`ChangeMarks`) |
| Words of what `count` counts | Gone | One of a list its grammar holds; a property or a word goes apart (`CountTool`) |
| Currency signs, tools' names in an answer, headings not to suggest | Gone | Any currency sign; the heading of a listing as the code writes it; the headings the app itself writes |
| Words of days (`DatePhrases`) | Stays | Codes said by the model lost when measured (below). Since 2026-12-30 the weekdays and months are Java's (`calendarNamesOf`), in the languages Notekea is translated to (`AppLanguage.TRANSLATED`) and in the turn's (`TurnTask.spoken`, one of the six of `SpokenLanguage`): a new translation adds its days. The phrases that place a day ("in 3 weeks", "last Friday") are those of the same languages, written by hand here (a test asks for them when a translation is added), so in a turn of another language a day with any word not read beside it is no day for the tools (`DatePhrases.whole`): "letzten Freitag" and "3 Wochen nach dem 5. Mai", but also "am Freitag", "ce vendredi" and "venerdì prossimo". What the app's languages alone read is read as before, so a month written alike in Spanish still is, whatever is beside it ("3 settimane dopo il 5 marzo" is the 5th of March), and so is a day written in figures ("3 Wochen nach dem 2027-05-05"). Not read: "1er mai", and the Portuguese "segunda" alone, which is also "second" |
| Words of languages (`SpokenLanguage`) | Stays | A language named by the model lost when measured (below). Six languages; the chat's own lines (a memory kept or full, which note, which country) are in English and Spanish, and in English for the rest |
| Links the model writes, mended after it: where each may lead (`WebLinks`), a site made a link (`SiteLinks`), each line's page (`PageCited`), the one note cited once (`CitedOnce`), a text added and an answer (`AnswerCited`) | Stays, an exception | Sources cited by number, which took the place of all five, lost when measured (below): 86 right of 108, main 91 |
| Plurals in a search (`SearchTool`, `LongNote`) | Stays | It only widens a search. Without them (`PluralForms`; the notes that write a word alike told apart), measured on 2026-12-28 and left out (#400): 781 right of 874, main 782; five of 158 conversations differ and are judged the same; 3 to 20 % slower where the word is found |
| The two examples in the answer's rule on one fact, "the amount planned beside the amount spent in its row, what a state waits for" | Stays | It says a general thing, with two examples of it, and main was measured with it. While they were out, a summary in German left out what the note waits for, which its draft had: they are the likely cause, not a proven one. A rule with no examples is to be measured alone, if ever (`FoundAnswerPrompt`) |
| Marks of a note in the overview | Stays | Names of properties the app writes, not words of a text |

**The names of a draft, five wordings measured (2026-12-27, the 12B at 3 bits):** the retry for lost names had put
a book already ticked among those still to read, as the draft named it to leave it out. Asked of 14 drafts in English,
Spanish and German, with 30 names given as the answer and 8 set aside; every reply was read.

| Wording | Drafts exact | Given, left out | Set aside, taken as given |
|---|---|---|---|
| A. Every name (as it was) | 6 | 0 | 8 |
| B. Those given, the draft alone | 6 | 2 | 7 |
| C. Those given, with the request | 8 | 0 | 6 |
| D. Two lists, the draft alone | 7 | 0 | 7 |
| **E. Two lists, with the request** | **10** | **0** | **4** |

E is what is asked (`NamesPrompt`), word for word. **Its limit:** 4 of the 8 set aside are still taken as given, and may
be asked back into the answer, as all were before.

**2026-12-25, `refactor/chat-rules-14` (one pull request), the fourth of the developer's goal of taking what is
fragile out of the chat:** the rules that hold a call of the model back (`ChatRules`), one by one. For each: what
error it stops, why it happens, and whether it can be prevented before, by the code doing it, by not offering the
wrong option, or by asking the person. Of the 24 rules, two went with the question of which note, ten go as their
error is prevented before, three as they changed no result when switched off, and one as what it asked to read is
given before. Eight stay, one of them only for what is written into a note, and of one that went a part stays, as the
question of which note now rests on it (below). It was first written over days, language and citations said in fixed
forms, which are left out (below): here all three are main's, and no rule that went needed them. What to know to go
on: `OfferedTools` offers one end at a time and none before the web asked for is searched; `MustRead.ahead` reads the
first page and the note meant; `Asked.owed` is what the messages ask and is neither made nor on the card that waits;
the country of a shop is asked by the code, and again only when the answer names none (`EndQuestion.countryAskedOf`). A
new check must say why its error cannot be prevented before, and bring its measurement (`GUIDELINES.md` §16).

**How the rules were measured:** each undecided one switched off alone, with no time limit, on the pool's two seeds
with the 12B at 3 bits, on this pull request's older base, before the citations by number were left out. With every
rule on, 372 of 439 are right on seed 10 and 357 of 435 on seed 11. "Acts" is how often the rule held a call on each
seed. Of the two rules cut in half, what was measured is the whole rule switched off, not the half that stays.

**The notes of the topic unread**, seeds 10 and 11: with the rule, 372 and 357; with the lines of those notes that
write the task's words given by the read (`TopicLines`), and the rule too, 375 and 361; with the lines and no rule,
375 and 361. So the lines stay and the rule went. **What differs from what was measured**, not measured alone: the
pull request's measurement against main covers it. There, each note gave three lines of 200 characters at most,
numbers chosen by eye. Now each gives one paragraph under its own name, of the lines that fit in one part of a result
as the turn's memory cuts them (`StepChunks.MOST_CHARS`, 700 characters), so its lines are never kept as another
note's. A word is rare by all the notes near, not by one. The notes given already leave their places to others. A
figure of those lines, or their sum, backs no text added to a note, nor a conclusion, until that note is read
(`ToolResult.own`).

**The first batch, lost (2026-12-27):** together with the next pull request of the goal (the chat's checks and lists),
39 right against main's 44, of the 54 conversations that differ. Five of the lost ones were read, and one comes from
here: asked for the vendor of the counters, the chat read the kitchen's note, was given the line "Quartz counters, six
weeks" of the vendor's call, and answered that the vendor is Quartz. Main, told to read that note, saw its property
`vendor: Stone & Co`. `TopicLines` saw a note's text and not its properties: it is now given both, but for the tags,
which only say why the note is near. In the other four nothing this pull request changed can be pointed at as the
cause. Not measured yet. **An idea kept, not built:** if the next batch still shows answers taken from such lines, the
loop could read the note whole when a conclusion writes a word of its lines that neither the task, the memory nor the
tools gave.

**Alone against main (2026-12-27):** on the first batch this pull request had 28 right against 29, and 8 errors
against 6. One of its errors broke a note: asked in Dutch to put the tomato soup in place of Tuesday's salad, the chat
read the soup's note, whose related lines showed "Weekly menu: Tuesday | [[Black beans]] | Salad |", and changed the
row from there. The heading went into the table and the lunch was lost, as it never saw the table's header. Two
causes, both put right and not measured yet. `TopicLines` now shows each line as its note writes it, its heading apart
and once. And `change_line` and `complete_task`, in a note the turn has not read, have the loop read it first, as a
conclusion does (`MustRead.concludedOf`): which note is changed is known only from the call. They are not held when a
part of the note was read, when the frame settled the line (unless it is a table's row, which means nothing without
its header), nor, to tick a task, when the note's tasks were listed. A rewrite is written by the app from the note
itself.

**On the chat that asks which** (#370, merged on 2026-12-27): a question whose words fit several notes no longer asks
which, it reads them (`TaskFrame.isRead`), and only the rule "several notes, some unread" made sure of it. Its
measurement, off, was made before that existed. So it stays for those questions alone (`MustRead.fittingOf`), with the
words it had, and is gone for a request that names several. None of the eight is made needless by `CandidateLines`: it
tells a line from the others of the note it is in (`UnsettledEnd`), and a line well told in the wrong note, or a tag or
a text put there, only "another note changed" holds. **Left open:** a question the person answered in words of their own
may be asked again by the model when the task is a change (the rule that held it never acted on either seed; the code
asks again about no line it offered then, and the model is told not to). The recorded frames (`FrameSnapshotTest`) are
that pull request's, and hold here. **The whole pull request alone had 128 right of 144, as main, with 10 errors to its
9 and one needless question; with the next one of the goal, with which it was measured to be merged, 129 and 9 errors
(2026-12-28)**. The smoke test by hand is not run (new case 4.7-15).

**What the model reads otherwise than on that chat**, whose `LoopPrompt`, frame and tool descriptions are untouched: a
note read ends on the lines of the notes on its topic, in place of "Read them too", as no rule makes it read them; a
namesake of the note meant is said not to be that note; a page that cannot be read says so and shows the one read beside
it; work that writes a note has `answer` among its tools, as `propose` is not offered with no change made; and an answer
drawn from another note than the one meant is told that this one is now read above. The holds of the rules that went are
not said, and those of the rules that stay keep their words. Which tools are offered at each step differs too
(`OfferedTools`).

| Rule | Decision | Acts, seeds 10 + 11 | Right when off, seeds 10, 11 | Why, and what prevents its error now |
|---|---|---|---|---|
| A person's details searched | Stays |  |  | Privacy. A search whose question of privacy cannot be read is not sent. Since 2026-12-30 it looks at a note of any name, written in the search as it is (`WebChecks.isNamedIn`): one of one word, or under 8 letters, was not looked at |
| An own note searched | Stays |  |  | Privacy, the same |
| A waiting change lost | Stays |  |  | Protects the person's changes: a new card would drop those of the one that waits. Since 2026-12-30 every kind that needs Do it is held, note by note and by the whole step, its heading too (`WaitingChange`): this only reminds the model, once and before `propose`: a new change passes for the one of its kind and place it is most like, corrected, so some are missed. What holds is the card (`ReplacedCard`, where any end of a turn puts one): it says each change the replaced card had, note by note, that it does not hold with the same words, place and day, a corrected one too. A note or a folder is the same one though an earlier step of either card renames or moves it (`PlanPaths.atStart`), a line is the same with or without the mark the app gives it on a list (`ActionStep.unmarked`), and a site is compared page by page, by where each goes. Not compared: the text the chat itself writes for a new note, a note written again or study cards, and the text of a clipped page, which is other each time. A step the person unticked is neither reminded nor said. A new note of the same title keeps the folder of the card, the vault itself too (`NewNoteFolder`, `NamedFolders.VAULT`); before, only properties, tags, tasks and added text |
| Another note changed | Stays | 5 + 7 |  | Protects notes: the change would go to a note the task does not mean. A new note written from others is not held |
| A blank left to fill | Stays |  |  | Protects notes: a text with a blank would be saved as it is. It only shows once the text is written |
| A conclusion from text unread | Stays | 45 + 43 |  | The loop reads the note itself; which one is known only once the model concludes, or calls to change one of its lines |
| A figure no tool gave | Stays, for an answer too | 13 + 15 | 373, 357 | Protects notes: a made-up total would be saved. It had gone for an answer, as the pools lost nothing without it, but they hardly ask for sums and the conversations do: on 2026-12-27, with 123 right of 143 against main's 128, two answers gave a total no one worked out, 860 for 760 and 360 for 760, in both runs. An answer, and the one beside a change, is held twice as a text added is (`AnswerFigures`). After that it is written from the figure a tool worked out, when there is one. A final answer that adds such a figure to a conclusion that has none is not given: the conclusion is (`AgentFinalAnswer`) |
| Notes left out | Stays for a change to several notes; gone for an answer | 15 + 18 | 372, 358 | Protects notes: a tag or a property would miss some, or go on others. An answer is no longer looked at |
| A needless question | Gone | 0 + 0 | 372, 357 | It never acted, and a question is better than an assumption. Work that only answers is not offered `ask_user` with nothing left open (`OfferedTools`) |
| A change only answered | Gone | 7 + 6 | 372, 357 | No lower without it. An answer that made no change says so (`TurnEnd`), and writes nothing in a note |
| Several notes, some unread | Gone for a request that names several; stays for a question whose words fit several | 1 + 4 | 373, 358 | No lower without it, measured before a question read the notes that fit. For those it takes the place of asking which (`MustRead.fittingOf`). A name several notes share is read as each of them (`SharedNames`) |
| Notes of the topic unread | Gone | 122 + 120 | 375, 361, with their lines given | A note read gives the lines of the notes on its topic that write the task's words (`TopicLines`). A conclusion that names one of them has the loop read it whole (`MustRead.concludedOf`) |
| Must ask | Gone |  |  | The code asks which note or line, before this pull request (#370) |
| A change of several | Gone |  |  | The same |
| A choice of notes unread | Gone |  |  | The code asks which note, and an answer with nothing open is not offered a question |
| A place asked | Gone |  |  | A new note, cards or a chart with no folder named are placed by the app. If the model asks where, it is asked |
| An empty proposal | Gone |  |  | A proposal is not offered with no change added (`OfferedTools`) |
| A shop with no country | Gone |  |  | The code asks the country before the search, with a button for anywhere (`CountryQuestion`) |
| A page written from notes | Gone |  |  | The pages the newest message writes are added to the note's sources (`GroundedSteps`) |
| A page unread | Gone |  |  | The loop reads the first page the turn may read, also after a clip refused (`MustRead.ahead`) |
| A page unread and nothing answered | Gone |  |  | Up to three more pages are read beside the first (`FetchTool`) |
| A web never searched | Gone |  |  | No end is offered until the web asked for is searched (`OfferedTools`) |
| The meant note unread | Gone |  |  | The loop reads it (`MustRead.concludedOf`) |
| A namesake in the answer | Gone |  |  | The tools that look never show another note of the name of the one meant (`ToolContext`) |

**2026-12-25, `refactor/chat-asks-which-9` (merged on 2026-12-27,
[notekea#370](https://github.com/juanchurtado1991/notekea/pull/370)), the third of the developer's goal of taking what
is fragile out of the chat:** in doubt the chat asks, and never assumes. The code finds the notes and the lines the
request's words fit. One that writes all that was said, the open note or the one the memory names is used; several are
shown, each with its button: a note is asked about before any step, a line at the turn's end. When the only thing for
a note is a word of the rest of the request, the model picks it or none, and that pick is forced on no change; which
line, it is never asked. What was chosen is kept as data (`Chosen`: the note's path, the line and its headings), never
read back from the text: it follows its line and its note through the changes the chat makes, and a restart; not
through a rewrite of the note that rewords the line, nor an edit by hand, after which the line is asked about again.
Where a line is, is said by one function (`LinePlace`): under its headings and nowhere else, and in the whole note
only when that heading is gone and the line is written once. A line written in several places is changed only when it
is said with its headings, chosen or by the task, or the task means every one, and the card names its heading. A day a
thing is told by is read by `DatePhrases` (`AskedDays`); the language, links and citations are main's.

What to know to go on:

- The code looks at every note the request names. The model is shown 14 at most (10, and 4 more of the same names), and
  12 options are offered, the question saying when there are more. The one the turn was about to change is always one
  of them (`WhichOpen`).
- A request in another language than its note is tested through a whole turn in `NoteLanguageTest`: what the model
  replies there is made up, so it shows what the code does with a translation and not how good one is.
- To read the rule, in this order: `CandidateLines` (which lines fit, and which one is not told from), `UnsettledEnd` (whether
  to ask), `LineDoubts` (what the model is asked of the words), `ChangeMarks` (what it marks). What matches words is apart: `RequestWords`, `LineWords`, `ChangedLines`.
- Whether a changed line is asked about is one rule (`CandidateLines`): it is not when some word of the request, or the day
  its thing is told by, is written by it, and no other line writes all of those too, nor a word of the thing it does not. Each change of a
  turn is looked at; with one in doubt nothing goes on the card, and the whole request is worked on with the answer. The model is no longer asked which
  line. The first measurement (12B, seed 10, `c973efce9`: 371 of 439 against main's 391) lost by asking with one line
  named, by asking on a mere question, and by taking a line that shares only "la". On the 54 cases that had changed
  alone, where main has 37 right, it went from 17 to 33 (`a14b52627`) and 36 (`bfd55d1fb`). `8ea1c8b72`,
  which counted a short word by how rare it is, gave 36 again: in short notes "the" is as rare as "gym", so no short
  word tells a line now.
- The whole pool at `e0dd358bf` (12B): seed 10, **386 of 439 against main's 391**, 22 lost and 17 won; seed 11, **379 of
  435 against 386**; the conversations 93 right against 94, with 14 errors against 11. What was found in them is mended
  after it: a note was settled by what its lines write, for a thing to add and for a line to
  change; an entry was written again in the heading above it, which nobody was asked about; a line of the day or the
  name said was asked about beside one that shares only a common word; and a line changed in another note than the one
  the frame took was not looked at.
- On the tasks that had changed, `8f8cfead8` ties with main: 43 of 43 and 23 of 23, where `e0dd358bf` had 38 and 16. At
  `4405cf5c3` the conversations gave 92 right against 94, with three questions nobody needed, of one cause: the request
  was in another language than the note, so it wrote no word of any line. The whole pool of that code: seed 10, **394 of
  439 against main's 391**; seed 11, **388 of 435 against 386**.
- Measured with one sentence of `LoopPrompt` as main has it, 40 conversations differ from main and not 113: most of the
  difference was the wording. So the texts the model reads are main's again, but where the new behaviour needs another:
  what the frame says of entries left open (the code asks, not the model), of what was asked already and of a question
  that reads every note that fits; how the tools tell a line written in several places, a line that is not the one
  chosen, and a task by its date; and the questions of the language and of whether a typed reply is an answer. The
  example "tag the other plan too" is out of `COUNT`: that "the other" is told apart by it rests on the model, and
  where it leaves it out, a message after a choice goes on with the note chosen before.
- **Measured at its last code, `a87b8454a`** (12B at 3 bits, against main of the same day): seed 10, **390 of 439 against
  391**; seed 11, **391 of 435 against 386**. Of 158 conversations 25 differ, judged blind by two judges: **21 right against
  20**, 3 errors each, 1 against 2 that leave something out, and no question nobody needed.
- What is asked is about a change of an entry, in the note it is in (2026-12-27): a section renamed by `rewrite_note`
  asked which of three tasks, and a task added to a trip which of six of a guide. A note written again is looked at once
  it is written, so a question may cost that writing. Of a note the frame does not mean, it is not looked at.
- Of a note written again, an entry is changed when no line is left of exactly its words, copies counted
  (`ChangedLines`). Open: an entry moved to another heading with its words as they were is not seen, for it
  cannot be told from a heading renamed; and a list the model takes for one entry, written again with something added to
  each ("a table of it, with a column for the price"), is asked about, as every entry has changed.
- After a click on a line, that request is asked nothing more, not even about another thing it asks for whose line is in
  doubt: the card is where it is seen.
- A task whose text the note has still to do is told to the model only when the request is read as a change and as
  nothing to add. Read as one to add, a task that should have been moved is added a second time, as in main.
- What the note's language question translates was not translated by the 12B, as its prompt asked to leave names as they
  were; it now asks for a plain translation. Of three wordings, by the 12B at 3 bits on 14 requests over six
  languages, the one with an example translated the words for the thing in 14, the same without it in 13, and a shorter
  one in 7 (it looped once). The example shows the shape of the reply, and is of no case. A verb may still come out wrong
  ("take off" as "move"), which tells no line. With nothing changed, lines that write no word of the thing are
  not asked about when the turn worked on other notes alone: a guide had been taken for a task that was elsewhere.
- Whether two words alike are one was measured apart (2026-12-27, 12B at 3 bits): 53 requests in eight languages, with 65
  pairs the app would ask about, 34 of them one word. A wrong yes changes another person's line unasked, a wrong no asks
  needlessly:

  | What the model is asked | Right yes, of 34 | Wrong yes |
  |---|---|---|
  | A. The pairs that are one word in another form | 12 | 5 |
  | B. The same, by whether a dictionary has both under one entry | 6 | 0 |
  | **C. The basic form of each word, which the code compares** | **32** | **0** |
  | D. The form of the request's word alone, compared with the note's as it is | 26 | 0 |
  | E. A choice for each pair, one word or two | 34 | 5 |

  Asked to judge, it says no to nearly all, or takes Luigi for Luigia. Asked for something it can write, it does not have
  to judge. C did the same with the note's line shown as without, so it is not shown. The words go as they are written,
  with capitals and accents, the request's in its text. The two it missed: "terminadas" (it wrote the verb for one and
  the participle for the other) and "Bertas Termin". They ask, as does a form left out or a reply unread.
- The recorded frames showed what leaving the endings out cost (2026-12-27): of 2,130, main settles 61 by the names on
  one note that this branch gave to another, to several or to none. In 32 the name writes the word in another form, and
  in 3 the folder does: for these the forms are asked now (`NoteForms`), when all the words alike being one would have
  the code read another note than each being two. **To be seen in frames recorded again**, as is how often it asks:
  about 319 of these have a word alike one of a name or a folder, and it asks between "Garden" and "Gardens" too, which
  went to the person or to the one open before the names were told apart so. In 2 more the first question's reply is the
  same and the cause was not found. The other 24 came from that question, which had other words while it asked for the
  thing without the word for a note: in 12 it counted none, and in 12 the thing was said by other words. Whether main's
  note was the right one in each was not looked at.
- The line is told only if the translation writes one of its words, and none of the thing that another line writes: a
  synonym ("the baking" for "let it rest") is still asked about.
- Several notes that fit a request in another language are not looked at so: they are asked about, or picked by the
  model, before any step, by another path.
- What that rule does not know. A long word of the rest of the request counts when no more lines of the notes shown
  write it than the commonest of the words that name the thing and its note. So in a vault of one or two notes "with"
  may tell a line, and a long one among the words for the thing ("para") always counts. A line whose words the request
  says whole, figures aside, is told by them whatever else is so ("garden spend is now 180", of "Garden | 300"), and its
  rivals are another said whole and one that writes all it does ("Garden shed"). A new value that is a word of a line
  ("to 10:00", beside the visit at 10:00) names that line. The model has chosen the line too, or it is asked about.
- A word of the note's title tells none of its lines, though one alone writes it (`RequestWords.of`, 2026-12-29): of
  "the drill" in the note Drills it is asked which, also when only one line says drill. So does a name alike the
  title's: in the note Luis, "move Luisa's visit" asks. A needless question at times, where a line was changed with
  nothing asked.
- What the lines of several notes write settles none of them: "Lena got 76 in the gradebook" asks between the gradebooks
  though one alone writes Lena. A word of the note's name or folder is a hint, as in main.
- A line changed in a note the frame does not mean is told from the lines of that note, when the request is of one line
  (`TaskFrame.isOfLine`). A second change the request asks for in another note, whose line writes none of its words, is
  asked about too.
- A line that was among the options of a question answered in one's own words is not asked about again for that request,
  wherever it is and whatever was asked since: the model works with the answer. Another line in doubt is still asked
  about.
- A task marked done is looked at among those still to do alone: a copy of it done already is no other task.
- A new value tells a line only when that line writes it already, before the change; the entries of a thing to add are
  not looked at.
- An entry written again in a line that is none, a heading or a paragraph, is a change of that entry
  (`ChangedLines.copiedIn`): known by a long word or a name of the thing that the change adds there and the entry writes.
  One that writes none of them ("tea 9:00", or "9:00 Carla" for "the appointment") is not known so.
- The day, the names and the codes of the thing say which line, and its other words what kind. In German every noun has
  a capital, so each counts as a name there, and it errs towards asking. And they can let through the wrong line when
  the model changes it: "move the december payment to the gardener", changed on the plumber's of december, is not
  asked about when the gardener's is of another month.
- **What the rule of the line lets through, known and not mended.** Main changes these unasked too; they are measured
  first (the second reading of 2026-12-27):
  - A name of the thing that no line writes: "Cancel Luis's visit", with "- Rosa: visit Monday" changed. The line writes
    "visit", which no other does, and nothing says that Luis is missing.
  - The only entry of a note: "cancel Luis's visit" changes "- Visit Luisa" with no question, as it would "- Visit
    Marta". To ask of one line would be another question, yes or no, and the forms of the words would mend only the
    first, and ask needlessly each time one is not read. The card shows the line.
  - A name inside another's: "- Ana's mother: appointment" is settled for "Ana's appointment".
  - A name that outweighs the plain words: "- Ana: lunch", changed for "Ana's boiler repair invoice", points past the
    line of the boiler.
  - The new value read as what tells the line: "Give the shift to Marta", changed on the shift Marta has already.
  - A line named only to place another: "below Luis's" counts as Luis's line being said.
  - All of it needs the model to say, when it counts the things of a request, that this one is an item: said to be a
    note, no line is looked at.
- **Four more limits, from the last reading of 2026-12-27, known and not mended:**
  - A name whose case replaces letters: in Polish "Marka" is Marek, and nothing says they may be one word. With another
    note open, that one may be meant, and a line of Marek's is told by none of his name.
  - A line that writes a name for another thing: "- Luisa: visit, Luis drives" is taken for Luis's beside "- Luis:
    check-up".
  - The only task still to do, when it is another's: it is taken as the only entry of a note is.
  - A word of three small letters ("gym") tells no line, so it asks.
- **What is asked more since that reading.** The open note is meant only when its name writes each word said and no
  other name writes one more exactly: "the budget table", with Home/Budget open beside Work/Budget, is asked about. So
  is a request in another language than the names of two namesakes, one of them open. To be watched in the measurement.
- **A note the model picks among those the chat is on is still no guess**, when it has no namesake, though its name does
  not write the words said: the model was shown them and could say none.
- **A German noun is taken for a name, known and not mended.** "Rechnung", with the note Rechnungen or Rechnung alone,
  is a guess of the model where "invoice" is settled, as in main: by its capital it cannot be told from "Laura", who may
  be a person several notes write of, and both words having one form says nothing of it. The note is the right one; only
  what is held to a frame that is no guess is not.
- **A word of three small letters in a note's name is not counted, known and not mended.** With "Tuin notitie dak" and
  "Tuin notitie deur", "de tuin notitie" is settled on the first without asking, as its name seems written whole
  (`FrameGroups.oneNamedBy`). Counting the short words would ask needlessly for "the garden shed" beside a rival of "Shed
  for the garden", whose "for" and "the" no one says, and no list tells them from "dak".
- An ordinary word of the request that one line alone happens to write tells it: "please mark the invoice as paid" and
  "- Mark's invoice 40". The model has to have chosen that line too. The first word of a sentence tells nothing, unless
  it is of the thing or a code, so "Mark the invoice as paid" asks; and so does "Lena paid hers", though it names Lena's.
  The full stop of "Dr. Vidal" makes "Vidal" a first word too, so "the payment of Dr. Vidal" asks needlessly.
- A short name that opens the thing ("Ana's invoice is paid") counts when a line of the note writes it with a capital
  and neither the notes shown nor the request write it without. One that is a common word there too ("Sol" and "sol")
  is missed, and an article is taken for a name when a line opens with it and none of them writes it without its
  capital: for "The tax is 40", with no "the" in the notes, the line "- The rent 900" is settled on, as "tax" is short.
- The notes the frame looks at are ten at most, those the request itself names before those that only what came with it
  names (an answer to keep, a file, the pages ticked). The days it tells count from the request alone: an answer with
  opening hours put the notes of its days first, and the note asked for was cut. With more than ten named by the
  request's own words, as "note" does in many vaults, the one that writes most of them can still be cut.
- By the notes' names alone "note" cannot be told from "budget": "the lisbon trip note" is Trip to Lisbon beside Related
  notes, and "the lisbon trip budget" is not beside Budget 2027. The model says which word only means a note (below).
  Asked it first as a field of the first question, for 32 requests in eight languages (the 12B at 3 bits, 2026-12-26),
  it kept every "budget", "list" and "plan", gave no name for the eight that only point at a note, and once kept the
  word for a note, "a nota da varanda" in Portuguese: the note is then found by all the words, or the model picks it.
  One that left out "budget" would settle the trip.
- **What only says it is a note is asked apart** (2026-12-27). As one field more of the first question it moved another:
  over the open suites, of 31 things main calls a note 10 became an item ("the pancakes recipe"), and 1 or 2 the other
  way. That question is main's again, letter by letter. The new one is asked when the words are no name as they are, or
  when they are said to be of something new, as "add it to the meeting notes" may be read: of the 1,607 recorded frames
  of one thing, at most 1,200, counted by the paths alone, without titles nor memory. Asked only when a word is in no
  name it would be 767, and "esa nota" would be Nota rápida, and "the garden shed note" none beside Meeting notes. Of
  two wordings tried on 28 requests in 9 languages (the 12B at 3 bits, on the Mac), the rule with its four examples as
  turns left the right words in all 28, in 1.0 to 1.2 s; with the examples inside the rule, in 27, in 1.2 to 1.6 s: it
  wrote "la libreta de música" for "la libreta de notas musicales".
- **A section written again takes the first one's place** (2026-12-27). Main took any text that starts alike for the
  same one, and lost lines; here only one that writes every line of the other took its place, and in suite 3's web 5 the
  model wrote "## Basil Care" five more times, each reworded, and all six stayed. Now a text that opens with the heading
  an earlier one to that note opens with is that section again, unless the first holds another section that the new one
  does not write. The reply says that it replaces it. **Since 2026-12-29 (the developer)** the card lists the
  lines only the first said: they were lost with no one told.
- **A note named as a word its request writes twice may get a needless question** (2026-12-27): "a new note called Focus
  pulling together everything my notes say about focus time" was read with "Focus pulling together…" as its place, so a
  folder "Focus" that is not there passed for one the person named, and the chat asked where. Leaving out any folder
  named as the note would lose the one of "a note called Focus in a new Focus folder" without asking, so it stays.
- **What the request itself writes is no loss of the answer** (2026-12-27): asked what is due "in November of 2026", an
  answer with the three dates was written again to say "2026", and a false fourth item came in with it. A capital the
  request says was no loss already; a figure, a date and a task's words go by the same rule now (`AnswerFacts`). The
  year, the month and the day of a whole date the answer writes are said by it. So "11 tasks" lost from an answer that
  writes 2026-11-15 is not noticed, as a date was already taken as said by its day alone.
- **Notes that a property tells nothing of are given, not only their properties** (2026-12-27): when a find by folder or
  tag finds nothing and none of those notes has a value for the property asked, the reply says so and lists the notes
  the rest of the query finds, said to be NOT filtered by it (`NearbyNotes`, `FoundRows`). "Ask with one of them", which
  invited a filter no one asked for, is gone. They are not put in the turn's tables (`ToolContext.tables`): those are
  shown under the answer as what was found, prove a task's day and back a count of rows. The find is not taken as
  empty-handed, so the chat may tell of those notes; that it does not call them a match rests on the words of the reply.
  A property that no note of the whole vault has is still answered as unknown, without the notes.
- **Looked at and left as it is:** a conclusion with the word "Tasks" as a heading has the note Guides/Tasks read, as it
  is that note's name (`UnreadConclusion`), and each such read costs a conclusion worked out again. Nothing in the text
  tells a note named from a word used: capitals do not at the start of a line or in German, and a link or a listing that
  writes the name would let pass a note the model names from the vault's list. A short question to the model could,
  asked only when a note unread is about to be read for it. Not built, as it is to be measured first.
- **The day a note is told by is no due day** (`fix/answer-day`, 2026-12-28, not measured in the app): "la del 23",
  typed when the chat asked which meeting, was read as a day the request names, and any day passes once it names one. A
  day that an offered note writes in its name or its properties, that the answer writes and the rest of the request does
  not, is left out and told (`UnaskedDue`); "la del 23, para mañana" keeps tomorrow. **Limits:** a due day that is the
  note's own and is said only in the answer is left out too, and told, and so is one that is the day of another of the
  notes offered ("Vendor, for the 23rd", with a note of the 23rd beside it); a day the answer says with no number, by
  a phrase in a language other than English and Spanish, is not known in it; and once a request names any day, another that the model
  makes up still passes.
- **A due day no one asked for is not put on the task, whatever day it is** (2026-12-27): only today was taken out, so a
  task for a trip was due the day the trip starts. The day stays when one line of what the turn knows writes it and
  every word of the task. What the chat said proves nothing: its answer before told of a day it had made up, and in the
  next message that day went into the note. `ToolContext.known` says what proves a value, for a property's too, and
  `AnswerFigures` follows the same rule. So "add those with their dates" keeps the days of tasks the vault has, and
  loses those of lines that are no task unless their note is read again. A day with no such line is left out when the
  task is added, so the model knows it before it writes its reply, and the card says which. The day a trip starts and
  the day of a kickoff that is due for all its tasks are written alike, in a heading or a property, so nothing tells
  them apart: both are left out and told. A task worded otherwise than its line loses its day too, and is told. A day is
  known in a line by `DatePhrases` or, in any language, by its number, so another figure equal to it in the task's own
  line passes for it. A weekday alone is read in the app's languages and in the turn's only. A request that names any day
  keeps the one the model writes. The card tells one thing left out: a whole change comes before a day.
- **The country of a search costs up to three short questions**, one for each text that may name it: the query, the
  request, the memory's line of where the person lives. Each is read once a turn, and only while none names one. One
  question could hold them all and save time; it is another prompt, not tried.
- How common a word of the rest is cannot be left out: without it
  "über" told a line, and with no word of the rest at all "move the task of the beds" tells none, the
  thing being "the task".
- Words under four letters tell no line, and Korean, Chinese or Japanese write most of theirs so: there nearly every
  change of a line is asked about, unless a code, a day or the whole of a longer word tells it.
- A short word tells no line, so "raise the gym" is asked about though one line alone writes it, and a name of three
  letters tells only a line that writes it with its capital. After a choice, "and the gym" is of another line only when
  the model reads it as another thing.
- When the request names one of the lines left open ("Dana said yes, mark it accepted"), the model is told which, and is
  not held to it: in "give the shift to Marta" the name is the new value.
- A question about one of several people ("what is Laura's phone?") reads both, so it no longer offers to remember which
  one is meant.
- A question that fits several notes reads them, twelve at most, and is not told when there are more.
- The question says "Which one do you mean?", not the thing it is about.
- Changes already added when the turn asks which line are not on a card: the whole request is worked on again with the
  answer. To keep them, the question would have to carry the plan, and the turn start from it.
- A line written twice under the same heading has no name to be offered by: no change of it alone is made, and the model
  is told to write the note again or to ask. To choose one, the question would have to show the lines around it.
- A message that goes on ("and Berta's to the 30th") and writes a word of another line leaves both open, and is asked
  about only when the change is to one the request does not tell from the other. Between notes, when a note was chosen
  and not a line of it, it costs a call of the model. The words of the earlier message are not looked at again: the
  line or the name they were of has changed since.
- A step with no heading was of the only line that read so. A task copied by hand after its card was shown is not
  ticked by Do it, which says so; one copied under the same heading as one the step names there is: the first is.
- A call that names another line than the one chosen is refused, unless the newest message names that line too: what an
  earlier one named was that message's to change. A new
  value that writes a word of another line ("rename Milk to Almond milk", beside "Almond cake") lets it through to the
  card, where the person sees it.
- A line is read in three ways, kept apart: the person's choice, only one of the lines offered and as written
  (`TaskFramer.linesAsked`); the model's copy of a line it was shown, nearly so too (`LinePlace.copied`); and words that
  only hold some of a line's (`TaskMatch.closest`), never used for a line already meant. A copy is not part of what a line is: two under one heading have no
  words to be told by, and a step keeps no place, as the note may change before Do it.
- A task done already is what its words mean, so none that only holds them is ticked in its place. One still to do that
  reads the same but for its date is, when the call tells no date and the done one is not the one meant. Do it acts
  on the card's own line, its date and its box with it, whatever its marks and Markdown: once it is gone, done or
  reworded, a task or a line that only holds its words is another, nothing is changed and the card says so.
- Words that copy no line are of the line they hold some of, never of the one chosen: "Bread" is "- Bread and butter".
  It is changed when the newest message names it, and refused else.
- A request that only marks a task done is asked about, or not, by the tasks still to do (`TaskFrame.ofOpenTasks`).
- A task settled with a date, beside a done one of the same words and no date: a call that leaves the date out names the
  done one, and is refused once with the right line said. It may cost a step, and changes nothing wrong.
- A card shown before this change, of a task with a date it does not write, is not done: it is to be asked again.
- Between notes a short word of the newest message counts only as a folder's ("lab"), or as the whole name ("tv").
- A note picked for some of the words, beside those the chat is on, is a guess, and asked about with its namesakes.
- When a question of the model's own offers two lines of the note for something else ("To what?": "- Milk", "- Bread"),
  the one clicked is still taken for the line meant: nothing says what the question was of.
- One note alone is settled by its name only when it writes every long word said for it, or the thing is a line in it.
  Else the model picks it, as a
  guess that no change is held to.
- A heading taken out leaves its lines under the one before it: a line chosen there is found again only when it is
  written once.
- A line changed above the first heading, when it is repeated under one, has no heading for the card to name.
- Notes of different names in different folders are still told apart by the model, and a day `DatePhrases` does not
  read ("last week") is asked about.
- The frames (`FrameSnapshotTest`) are recorded with this frame, at `608ebdbe7`. The smoke test by hand is not run.

**2026-12-25, `fix/races-and-refusals` (one pull request), the second of the developer's goal of taking what is fragile
out of the chat:** what it set out to do was measured, lost to main and is left out, so the chat does not change here.
**Decided: days as codes, a reply's language named by the model, and sources cited by number stay out.** All were
measured with the 12B at 3 bits, each against main of the same day, and judged blind by two judges a conversation, with
a third where they disagree:

- Days and language, 24 December, 98 conversations run, of the 86 that differ: main 78 right, days 73, days and
  language 71. On 25 December, of the 85 that differ: main 77 right, days 74, days and language 66.
- The three together (`refactor/chat-says-in-codes`), 25 December, 60 new conversations, of the 54 that differ: main 44
  right, 7 with errors and 3 with something missing; the three 41, 11 and 2.
- The citations alone (`refactor/chat-cites-by-number`), 25 December, the 60 new and the 98, of the 108 that differ:
  main 91 right, 11 with errors and 6 with something missing; the citations 86, 16, 5 and one needless question. Their
  tasks were not finished: the graphics card halted, and the conversations alone had already decided.

So main's lists of words for days (`DatePhrases`) and for the language (`SpokenLanguage`), and the five files that mend
the links the model writes (`WebLinks`, `SiteLinks`, `CitedOnce`, `PageCited`, `AnswerCited`), stay, as exceptions to
the rule against word lists and against correcting the model afterwards. To take them out, a model would have to read
days, name a language and place a mark as well as main does now, which the 12B at 3 bits did not. What stays from that
work: a note changed on disk right as it opens is noticed, and two races of the Auto-Test are fixed: `CaseScope.scrollTo`
waits for a list still loading (the red Nightly of macOS, case 2.11-01), and the embeds' order is measured again when a
text leaves the page (main's red Mac of 2026-12-23, case 1.15-01). The smoke test by hand is not run.

**2026-12-23, `fix/word-lists`: the lists of words outside the chat are gone, except two.** Written while the
graphics card was measuring, so CI compiles and tests it; eight defects an independent review found, and four a
second one did, were fixed the same way. What each site does now and what it still gets wrong:
`docs/history.md`, "Word lists outside the chat 2026-12-23". What to know to go on: the words of every note are read
again once, with the vectors it has (`IndexVaultUseCase.WORDS_VERSION`), and the old ones find it until then;
`ArticleMark.EXTRACTION` goes up whenever the extractor gives other text of the same page (a page read otherwise inside
a paragraph or a heading is then still told as changed, once); and the packaged app is about 10 MB larger
(`jdk.localedata`, the names of days and months). Measured on 2026-12-24 against main of the same day, the 12B at 3 bits: the chat's
pools 776 of 874 against 777; the retrieval evaluation 73 of 80 against 74 at five, with the right note first in 58
against 55 (mean reciprocal rank 0.807 against 0.794); the cards' kinds agree with the developer's reviews in 99 of 120
against 100; and the setting a question lights right in 24 of 24, in six languages, a second each
(`FindSettingChatModelTest`). Not measured: reading a page of the web again with the new extractor, by hand. The
Auto-Test cases that read an amount are now for a person (3.3-02, 3.3-03, 3.3-05, 3.3-07, 4.7-05), and what else they
checked runs as 3.3-17 to 3.3-20 and 4.7-16; only 3.3-21, asked in digits, checks an amount by itself. Open:
`PluralForms`, which only the chat's search of the notes still uses (`SearchTool`), and `CardLimits`. `YamlValues` tells
two things with two sets and two names, both YAML's own words: `isBooleanOrMoment` reads only true and false, since what
the model writes as another word is text, and `isYesOrNo`, for the cards, reads yes, no, on and off as well.

A second independent review (2026-12-28) found five more, mended the same day; what each was is in `docs/history.md`.
The index changes with two of them, so it was measured again that day, against main with #390 and by two blind judges:
the pools **782 of 874, main 780**; of the 158 conversations five differ, all of the web, and all five are right on
both, so 129 of 144 and 9 errors as main. For a vault in English and Spanish, a short English note once read as Danish
is now read as English, and a note that has as many common words of both may change its side; no question is cut
otherwise, and only Persian parts a word. Limits that stay:

- A note's language is still a count of common words. A short one with more of another language's is read in that one,
  as "me he comido a once" is in English. The vault only settles a tie: to let it settle more would take saying how
  many words apart is little, a figure by eye.
- Lucene's lists are not of one size: of Armenian or Czech it has fewer words than of its neighbours.
- Today never makes a second note of a day in silence: where a note has the day's numbers and its names or its marks
  cannot be read for certain, it asks (`PossibleDays`). It cannot open the note by itself where the month is named as a
  country does and its language does not (Arabic in Syria or Algeria), unless it is the computer's: the name of that
  month is nowhere in the note, so in each month the notes of that day in the others are asked about too. Beside
  `YYYY-MM-DD dddd` a note such as "2026-12-28 Reunión con Ana" is asked about, as nothing says that is no weekday.
- A new note has the format's own ",", where Obsidian in Arabic, Persian or Kurdish writes "،". Notekea reads both, and
  Obsidian would not find Notekea's.
- That question comes each day to who names meetings so beside such a format. Taking the text for no weekday once other
  days are read in a known language was looked at and left out: it makes a second note in silence where Obsidian's
  language was changed to one the calendar lacks, or writes one weekday otherwise than it (the calendar's Ukrainian
  Friday, "пʼятниця", has U+02BC where Moment has "’").
- The answer to that question is for the day it was asked on: a new note wanted before midnight is asked about again
  after it, where the new day is in doubt too. A note chosen by its name is written in as chosen, whatever the day.
- The suggestions' Move to today asks as Today does, and is clicked again once there is a note.

What the Auto-Test proves of the chat's own words since 2026-12-26: 3.3-10, 3.3-11 and the
greeting and the opinion of 3.3-20, that the reply itself is in Spanish (`WrittenLanguage`). Before, the words looked
for in 3.3-10 and in the greeting were in the question, copied above the reply, so they always passed. 3.3-19: that the
reply is answered, in cups ("taza", its note's unit), citing Arepas, and in no language but Spanish, as one that short
may not tell its own. The language is told by the chat's `SpokenLanguage`, a list of words of six languages. Checks on
words kept, and why:

- 3.9-07 and 4.7-16 look for "no puedo" or "no puede": a refusal ends as any answer does. It would take an outcome of
  its own (`TurnOutcome`), which the chat's transcript would write; until then a refusal in other words fails.
- 3.3-20 ("Lisbon" or "Lisboa") and 4.7-06 ("arepa"): the cited source would do, but nothing in the code makes those
  replies cite one (the second may answer from the chat's summary). It takes looking at a transcript of each.
- 3.3-10, 3.3-11 and 4.7-03 (the folders' names, in English or Spanish): the model may translate them. It would take
  asking for the names as they are written, which is another question.
- 3.3-09 ("card", "Undo", "cite", "notes") and 4.2-05 ("contraseña", "llave", "clave"): what an explanation
  says is only told by its words; without them, a person would have to read it.

Run with the 12B at 3 bits on 2026-12-28, six of eleven cases of the chat fail, and four of them are main's own (3.3-05,
3.3-07, 3.3-10 and 3.3-11 fail there the same day, before #380 and #390 too).
What they showed is mended on `fix/chat-leftovers` (above), but for what it lists as left.

**2026-12-23, `fix/main-review-3` (one pull request), round 2 of the reviews of main, and the first of the four of the developer's goal of taking what is fragile out of the chat:** 36 defects and what reviewing their fixes found (`docs/history.md`, "Third review of main 2026-12-22"). What to know to go on: a vault is left only through its close guard; every wiki link is written by `LinkResolver.linkTo` for the note that holds it; a change of remote stays open in the vault's Git settings until the app's settings are saved, is taken back whole before that, and nothing syncs while it is open (`JGitStart`); a day with no year is settled by `YearlessDay`; a clipped note keeps the mark of its article (`article-hash`). Left open: a changed line cannot be changed back, nor two lines swapped, in one card of the chat; "every morning" said in Spanish is read as tomorrow, as `DatePhrases` reads days by lists of words (taking them out was measured and left out, above); a partial model download has no Cancel after a restart; a comment inside a property's list written on one line is dropped when the list is spread; pasting from Excel, LibreOffice and Firefox was built from their documented formats and not tried with them; and if the app is killed while the files of another remote are being written, before Git records the merge, those already written stay and look like the person's. Measured the same day against main, the 12B at 3 bits: 777 of 874 pool tasks right against 778 (seeds 10 and 11: 391 of 439 and 386 of 435, main 392 and 386), and the eight suites of conversations word for word the same. The one task lost was looked into: main counts as right a card that writes a new row over the row of a finished job, as a second change of a line took the place of the first; now the chat asks which line. A first measurement gave 776: `search` told how many more notes match by one word of their properties, which sent the model to notes of other matters, so that list is cut without a count, as the passages are. The smoke test by hand is not run.

**2026-12-22, `fix/main-review-2` (one pull request), round 1 of a cycle the developer set:** review the whole of
main, fix, measure, merge, and again, until a whole review of the merged main finds no crash, no security fault,
nothing that can lose or damage notes, and nothing that fails in normal use; very rare cases are listed here and do
not count. This round: 35 defects, 15 of them serious, then about 35 more found reviewing the result
(`docs/history.md`, "Second review of main 2026-12-22"). What to know to go on: whatever writes, moves or trashes
notes is given the app's one `NoteLocks`, a sync's merge too, and never calls another of them inside its lock; names
and paths are compared with `nameKeyOf` and properties with `PropertyKeys.isSame`, never with `lowercase()`;
`TextFolder.foldInPlace` is for positions, `fold` for comparing; every link goes through `LocalLinkOpening` and every
file through `KnownFileOpener`; JGit reads the computer's settings through `JGitSettings` alone; a handler of the
window's closing says what running out of its three seconds means (`KeepBeforeWindowClose` for text,
`BeforeWindowClose` for work); a chat plan's paths go through `PlanPaths`, its rewrites are done first
(`RewritesFirst`), and a file sent with a request is cut to each prompt's room by `LongText`. Left open, all rare:
with Git LFS or an encrypting filter, a file changed on both sides at once is written as Git stores it, as before; LFS
was not tried with its real program; the text of notes with accents written apart is not matched by the full-text
search; attachments are created with no lock; and a second click that lands exactly on Open accepts the question about
a link. Measured against main on the same day with the 12B: the exams give the same 778 of 874 with no answer changed,
and one of the 138 conversations differs, right in both. The smoke test by hand is not run.

**2026-12-22, `fix/main-review-1222` (one pull request):** a review of the whole of main found 35 defects, nine of which
could lose text or break links; all are fixed at their cause, each with a test that fails without it except the
workflows' permissions (what each was: `docs/history.md`, "Review of main 2026-12-22"). What to know to go on: a note is
written over what was read only with `NoteContentStore.replace`, under one lock per note; a title or property edit
carries the visit it was typed in (`EditorIntent`), and the editor's effects that concern the vault are collected by the
window (`EditorVaultEffect`, `FollowEditors`); names made from a title follow `TitleAsFileName`; a chat plan's paths
when a step is left out or placed elsewhere are `PlanPaths`'s; closing the window waits for the fields through
`BeforeWindowClose`, the last registered first, three seconds each. Left open: `SpokenLanguage` still tells the language
by lists of words; a word languages share now counts for each, and one language must have a word of its own to win
("notes de la réunion" is still told as Spanish). That is an exception to the rule against word lists: the version
without them (`refactor/no-word-lists`) makes the model name the language in every request, which changes every prompt
and needs its own measurement. A save in the milliseconds of a sync's merge itself is not protected, tasks after a line
of over 1 MiB can have wrong places, and on a chat card a rename left out whose old name a new note takes makes the plan
fail and be taken back. Measured against main on the same day with the 12B: the exams give the same 778 of 874, and
three of the 138 conversations differ, all right in both; in the one looked into, the page's text keeps its spaces now.
The smoke test by hand is not run.

**2026-12-21, `refactor/redundancy` (one pull request, measured):** every rule, constant, dialog, workflow and
test helper written twice now has one place, found by two reviews of the whole of main, about 7,000 lines fewer. Where
two copies disagreed, one was chosen, so some behavior changes (`CHANGELOG.md`): folder names in the chat
(`NamedFolders`), broken links (`core.notes.domain.links.BrokenLinks`), words matched without accents (`TextFolder`),
the 100 MiB limit (`FileLimits`). The chat's own lines are the question's language's resources (`replyString`,
`stringIn`, `ReplyLanguage.tag`): the `_es` keys are gone and `values-es` holds the Spanish. The chat's part changes
what the model reads (folders, broken links, the search tool's lines, crossed tasks in the overview), so it was
measured against main with the 12B: the exams give 778 of 874, as main, and the conversations lose none. Two causes of
a worse answer were found on the way: a long note's paragraphs picked with accents ignored ("cuánto" matched "en
cuanto", `LongNote`), and the notice of a new note whose name is taken, which told how to write in the other note
(`NewNoteClash.Taken` and `OverSource` are told apart). Compare two runs of the conversations only when made on the
same day: the prompt says today's date, and another day writes nearly every reply anew. A turn's task is typed
(`TurnTask`: the message, the file, the answer kept, the pages ticked, what was said after and the choice a button
took) and written for the model only by `TurnTask.text`, the same words as before; the web's offer is a choice, no
longer known by its label. A refused change says itself whether it asks the person and what it takes out of the
proposal (`Refusal`).
A third review looked for bugs, leaks, patches and shorter code; what it found is fixed here, each with its test:
unsaved text kept aside (`UnsavedDraftStore`, `WindowCloseGuard.mayClose`), one `NoteTextCache` per open vault, one
file watcher per vault (`SharedFileWatcher`), pictures read while shown (`VaultPictures`, `ShownFiles`), one save for
charts, undo that says what it left. What must be read before an answer is one rule
(`MustRead`): the loop reads what a conclusion was drawn from unread, and until 2026-12-26 told the model to read the
rest (read for it too, whole, the pool lost: 383 of 435 against 386); now a read gives their lines.
**Left:** a failed Remember, Forget or Trust is only logged (showing it needs a design); a draft kept
aside is found by the note's path, so renaming the note outside Notekea leaves it behind; a chart's embed is read again
when scrolled back.

**2026-12-21, `fix/code-review-1211-redo` (the review of 2026-12-11, replayed on main):** PR #252 never merged; its
seven area commits were replayed on main one by one, each fix kept only when its defect still existed (its test fails
without it), on main's rules where main has one. Kept 54, dropped 17 that the reviews of 2026-12-19 and 2026-12-20
had already fixed, or whose code is gone; each commit's body says which and why. What changes for the person: Forget
everything uses the system's trash (else the vault's `.trash`), two-way cards `Q:::A`, chat steps not done are
failures, the Mac's shared GPU counts. Its "Left" list is in "Open from old reviews"
below. `check koverVerify` passed on the last commit.

**2026-12-21, `fix/main-review-1220-final` (the whole-branch audit of the review of 2026-12-20):** A6 done (the
property write and `AddTagUseCase` in `core.notes.domain.frontmatter`), A10 done (`query/presentation` split into
`model/`, `viewmodel/`, `view/` and `kanban/`, the rules' decisions in `query.domain.QueryRuleDrafts`,
the folder pictures, `VaultPictures` since 2026-12-22, and `WindowLoading` in the shell that uses them), B7's test now fails when either appearance
setting's default reader loses its timeout, and a write the disk refuses is `ActionProblem.NotWritten`, no longer
`NoteChanged` (B6). Found on the way and fixed: a tag added to a note whose tags are under `Tags` (any case) keeps the
old ones. These two change what the app does: the chat's message on a failed save, and the tags kept.

**2026-12-20, `fix/main-review-1220-grammar` (review of 2026-12-20, X1–X3, X7, X9's table cells):** one Markdown
grammar in core: `MarkdownSyntax` (`HEADING`, `LIST_ITEM`, `TASK_LINE`, `QUOTE_PREFIX`), `ListLine`, `MarkdownPatterns`
(links, embeds, inline code), `EmbedTarget.isFile`, `TableRow.cellsOf`, and `FrontmatterReader.metadataOf` in place of
`GhostFrontmatterParser`; `LineMarks` reads what opens a line for every reader outside the editor (the cards, the
chat's frame, prompts, writing and checks, the charts, memory, suggestions, clips), and `CurrentTasks` is built by
`NoteTaskCollector`. `MarkdownGrammarTest` reads every production file outside core's grammar homes and fails where
text is read by a Markdown token: any regex holding one (escapes decoded, repeats written out), or a token (a
literal's or any file's constant's value, aliases and a lambda's `it` resolved) given to kotlin.text's read API
(`TextReads.READ`), compared or set as a line's characters; a list's marker, a row's pipe and a line of `-` or `=`
only where a line opens, and a pipe anywhere in a cut's or search's arguments or a star or bracket anywhere in a trim's
on any receiver, whatever a constant is named (no separator is trusted for its name). Writing Markdown is free, and a
token built at runtime from other data is not seen. Reads of what is no Markdown (HTML, XML, URLs, file names,
gitignore patterns, D-Bus and gsettings replies, the model's channel tags, an emoji's keycap, and three values' own
field separators: a suggestion's id, a stored snooze, a tally item) are 26 named declarations kept apart. The design
and the fourth to twenty-second reviews' fixes (cards keep
their item marks and escape a question's own, the same card read back, in one pass however many backslashes, only a
backslash `escaped` writes read away; `[[Dune]](1965)` is no Markdown link but `[[PDF] Report](…)` is; one setext
rule, dashes under a line with no mark a title; the editor's blocks and `UnderHeadings` read setext titles, tables and
rules as the base did (a76cab840: the seventh to twelfth reviews' container reading removed, a fuzz of 66 000 notes
byte-identical to the base), and where the base differs from CommonMark and GFM (lazy lines, list and quote
containers, one-cell rows, a pipe's line over dashes) is a limit kept on purpose; a link's pipe read two ways by one
parameter (`LinkPipe`); file names'
characters from core (`NOTE_NAME_BREAKERS`); a row's cells and a line's words read through core; a code span across a line break;
CommonMark's autolink; `LineMarks.isOnlyMarks`; `InlineMarks`, `TableRow` and the copies the test caught) are summed up in
`docs/history.md`, "Review of main 2026-12-20". The review of the branch
(second round) folded the copies it found: the link and mention finders, the memory's bullets and headings, the
outline's closing marks, the clips' Markdown blocks and llms.txt links, the chat's headings, callouts, fences and web
links, the editor's quote marks. Its other findings, each with a test that fails without the fix: the document
viewer leaves out any table rule (`TableRow.isDelimiterRow`), connecting to sync gives back the status when the
keychain refuses the token, a task the model writes with no space after its box loses it again
(`LineMarks.of(isBoxGapNeeded = false)`, also for `ChangeChecks.hasItems`), worked figures keep their columns in a row
without its closing pipe (`TableRow` with `isClosingPipeNeeded = false`), and the draft preview shows links by
`withLinksShown`. What is left is in "Open from old reviews" below.

**2026-12-18, `fix/ai-fields-without-model` (the developer's UI round):** Ask about Settings and Kanban's "Describe
what you want" follow the model's readiness as the chat does (`ModelReadinessSource`, in `core/llm`): with no model,
not enough memory or a model that failed, Settings shows the chat's notice (`ModelNotice`, Sync's steps kept) and
Kanban one line (`QueryModelLine`), both with Choose a model. 4.2-06 now needs a chat model; 3.8-03 and 4.2-09 are
the new cases. The same branch took the side panel's Inspector apart (design A · Chips with option 3, then A · Rayitas
for the outline): the panel is the chat's alone (`SidePanel`), the outline is dashes at the page's edge (`OutlineRail`),
the connections are items at the end of the note's list (`mentionItems`, `relatedItems`, `NoteFooter`), Note info is
the line under the title (`NoteMetaLine`, its table in `NotekeaCardTooltip`) and the graph's selected note a card on
its map (`GraphContent.InspectorCard`). Properties are chips and the formatting bar one capsule without a fill.
The text never turns into Markdown under the cursor, except in Source: `InlineMarkdown` and `LineOpening` read the
elements and the line marks, `ShownTextBuilder` hides them, `KeepMarks` (`MarkEditing`) and `MarkKeys` keep an edit from
leaving one alone, and `EditorQuotes` draws a quote or a callout around the text being written. A file's own line, a
divider, a code block and a deck's study cards are blocks of their own (`BlockReader`, `NoteCard`), always drawn
(`EditorBlockCard`): the field is there only for the keys (`CardKeys`, `CardInput`). Code, queries, links and YouTube
videos are edited in `PieceDialog`, through `PieceText` and `EditorPieces`; a link's note is picked in the quick
switcher (`PieceDraft.isPickingNote`), and `WebAddress` says what a web address is. The line being typed is not yet a
study card nor code's fence (`TypedLine`, `EditorPageState.writtenAt`), and Enter at its end writes the whole element
(`LineCompletion`). A drawn block is laid out as the field writes it (`isAsWritten`, `ListGlyphs`), what goes over a
text is composed in its frame (`WithText`), and `FollowWindow` keeps the page still as the field changes block. Known
limits: a picture inside a sentence goes under the block while the cursor is in it; with several blocks selected their
cards show as text with the pictures under it; code and files inside a list or a quote stay text; footnotes, math,
Mermaid and comments show as written.

The state of the work for the next agent, whichever it is (the rules are in `GUIDELINES.md`). Update this file
whenever a milestone, a release candidate or the open work changes, so it never needs a conversation's memory to be
understood.

Last updated: 2026-12-08 (**kotlinx-datetime** counts `CalendarDate`'s days, `chore/kotlinx-datetime`, see "Decisions to
keep"); before that 2026-12-06 (**suggestions with the model, PR D**: names written without a link, notes with no cards,
a folder for a root note and facts told differently, each measured on the dev vaults before it was kept
(`docs/suggestions.md`, "PR D"); before that **suggestions and tips, PR C**: a Suggestions section on the rail with what
the code finds in the notes (tasks left last week, dates coming, links to missing notes, notes almost the same), a quiet
dot, tips learnt by use (`IntentTrail.steps`), Settings › Suggestions, `docs/suggestions.md`; before that **charts**: a
Charts section on the rail, a Lucidchart-like editor of JSON Canvas files, charts drawn in notes and made by the chat;
before that **study cards, PR B**: a folder's cards from the chat or the tree's menu, a card written by hand from More,
and the cards of a note the same request writes; before that **a file dropped on the chat**, PDF, Office, text or a
note, read by the documents' reader into a card above the field whose text goes with the next message (`ChatAttaching`);
before that **PR A, reliability, first round merged**: two last looks before a change, measured, and the fixes of the
developer's first use of the chat on an empty vault (`docs/history.md`, "Loop-frame plan", "PR A, first round"); next PR
B study cards, then charts (a rail section and a toolbar insert, Lucidchart-like), then PR A's second round with the
developer's dogfooding; before that **PR E, premium color themes, on `claude/premium-themes-8209ab`, also holds the
design rounds** (later the same day: Sky the default, Workspace Blue renamed Harbor, selectors on a blue wash, the focus
ring for the keyboard only, the tabs' menu redone, YouTube in a tab on Linux (GtkPlug) and Windows, and the Linux video
fixes: GStreamer's crash trap off, vertical videos kept vertical; the bugs a review found in the Settings help and the
query description fixed, `docs/history.md`, "Premium themes") the developer asked for on that branch: reading in Noto
Serif, Settings option C, Tasks as one grouped list, the theme's accent on the open tab and unsaved dot, a quieter
status bar, the welcome and the tree, each picked from renders (`docs/history.md`, "Premium themes", "The design
rounds"); and two video fixes found in the packaged jar: YouTube's player relaunch (`RelaunchCommand`) and the video
player broken by kotlinx-coroutines-test shipping (now `checkShippedLibraries`). Left on purpose: the Study tab (its own
PR), tabs shrinking evenly, folder counts on hover, the word count shown twice. Still open from the UI review: `^block`
ids shown in text, the graph opening empty, the quick switcher listing templates first; before that 2026-12-04: Paper,
Graphite, Sky, Canvas, Sepia and Forest replace the six old palettes beside Workspace Blue, picked by the developer from
renders (`docs/history.md`, "Premium themes"); open for review, its smoke is 2.12-02 by eyes; before that **the loop's
refactor, the web's benchmark and the study cards in smaller calls, one PR on `refactor/loop-frame`**, closed by the
developer's decision with what is measured; at its last commit the sealed chat is E2B 62.39 %, E4B 78.90 %, 12B 86.24 %
(a little above 2026-11-29), the sealed web 64.75 %, 69.25 %, 75.25 %, the cards by the strict judge 63 %, 76 %, 77 %;
the targets are 65, 80 and 90 %; **the next PRs no longer chase those targets**: by the developer's decision the first
brings harmful and confidently wrong answers near zero, keeps the targets as a floor on the blind pool, and cushions
failures in the app; then come the study cards by folder with a card on the editor's toolbar, and suggestions and tips
(`docs/suggestions.md`), split in four PRs, and a fifth of premium color themes in place of all but the default:
`docs/history.md`, "Loop-frame plan", "Where it ends"); before that 2026-11-29 (**the blind pool reached every target**
on PR #146: E2B 66.97 %, E4B 82.92 %, 12B 90.66 % of 439 tasks, seed 10, commit `df91a9e7`; what changed and what was
tried is `docs/history.md`, "Gemma plan", section 9; the E2B is only a regression guard now, by the developer's
decision; the sealed exams, the final number, fall about five points short on every size: E2B 62.16 %, E4B 77.75 %, 12B
85.55 %, and **the developer decided they are the target**: tuning goes on over rotating unsealed seeds (seed 11: E4B
81.15 %, 12B 87.82 %), the sealed run once more at the end; then the study cards' leftovers in the same PR — the judge
asking that a card name its subject, answers held to their sentence, and cover); before that 2026-11-27 (**the chat is
one loop** for every request, on every model and every scope: the modes, their menu, the loop's setting, the planner,
the question agent, today's agent and the 3.2 answer are gone, and the loop does what only they did (pasted text to
notes, the untagged and broken-link lists, found tables, the clip's question and progress, cards of several notes, a
note or folder as scope, sources, the answer as it is written): `docs/agent-loop.md`, "Step 6, finished"; measured by
`docs/history.md`, "Gemma plan", "The modes measured"; the study cards' judge and the developer's review of 40 cards in
`docs/history.md`, "Gemma plan"); before that 2026-11-23 (**the developer chose Gemma 4 QAT as the one model family**,
after pool round 10 in the loop: E2B 242, E4B 315 of 439 on a harness tuned on Qwen; the plan to tune it is
`docs/history.md`, "Gemma plan"; the review's own commits reviewed: the large-file notice now waits in
`.git/notekea-left-out` and a file the remote holds stays synced (`12745fb9`), and a second pass of the refactor, with
what was left and why in `docs/history.md`, "Whole-project review 2026-11-22"); before that 2026-11-22 (a whole-project
code review: its bugs fixed in `dba8eb15`, a synced file past 100 MB leaves the repository with a dialog (`7ff9e238`),
the review's refactor done block by block with what is left in `docs/history.md`, "Whole-project review 2026-11-22", and
the review's fixes and Q5 measured on pool round 10 (`docs/history.md`, "Plan to the blind targets" §7: 4B 324, 9B 330,
2B 163; Q5 327, 338, 160); before that, the weekend goal closed unmet: pool rounds 2 to 10 opened at the same code; over
the ten rounds, every exam at least once, about 74.4 % blind on the 4B and 76.7 % on the 9B, against the weekend's 75 %
and 80 %; design work stopped; the yearly days step, s67, held on dev and tuned and fell 6 on the pool, reverted);
before that 2026-11-20 (the 9B at 337 on the pool); before that 2026-11-19, with the plan to the blind targets under way
on #145: the pool's first round at 73.4 % (4B) and 75.0 % (9B), the targets 85 % and 90 %; where it stands and what to
measure next is in `docs/history.md`, "Plan to the blind targets", sections 2 ("Now") and 7 (the log). Step 4.2,
`change_line` (card design B, the developer's choice), is built and measured at 316 of 436 on the pool (-4, within the
noise), and kept by the developer; next is step 2 (asking).

**The goal for the weekend of 2026-11-21 (set by the developer):** the pool at 75 % or more on the 4B (316 of 436, 72.5
%, now) and 80 % or more on the 9B (75.0 %), by the plan's steps 2 and 3, with its rules: no patches, every change
measured up the ladder and reverted when the rule says so, one measurement at a time, the log kept. Two steps reverted
in a row stop the design work (measure only); a decision the plan does not make is written down for the developer and
another step is taken. A short report on Sunday. On 2026-11-20 the pool stands at 316 (72.5 %) on the 4B and 337 (77.3
%) on the 9B. Two steps on the count were reverted in a row, so design work has stopped; the decision this leaves for
the developer (go on to step 3, lift the gate on 2.4, or redesign the count) is in `docs/history.md`, "Plan to the blind
targets", section 2. Meanwhile step 3.2 (rows numbered by the code, a tally by id) was built and measured on dev: -12,
reverted; the log has why. Then 2.4's first half (an open frame asks at once): pool 318 (+2), reverted too. Four steps
reverted in a row: what is left goes through the count, the developer's decision. Then, on 2026-11-20 and 21: one call
for each mark (frame alone, worse), 3.3 (pool 318, +2) and the topic hold's removal (dev -2), all reverted. The code is
r1-line's. What is left (2.4's second half, 4.1's prose part, a new count) goes through the 4B's marks or count, which
were poor every way measured: the developer decides. Before that, 2026-11-17, with the loop's foundations on #145 (the
task's frame, figures worked out by the app, a topic read whole), the blind evaluation pool, and **the plan to reach the
blind targets, `docs/history.md`, "Plan to the blind targets", which is the next work: follow it step by step**; before
that, 2026-11-15, with step 6a of the one agent loop measured on the three models; before that, 2026-11-13, with videos
and all of M5 on `feature/videos`, one pull request
([notekea#142](https://github.com/juanchurtado1991/notekea/pull/142), draft), the developer's macOS smoke test under
way, its fixes and the code review's refactors in it.

## Features and UI polish on `kanban-view&ui-enhancements` (2026-12-14)

The developer paused the chat goal for features and UI polish, all on this branch, one pull request at the end.
Done: the chart editor's canvas is clipped to its own area, so a chart panned past its edges no longer paints over
the shapes or the Undo/Redo bar (`ChartEditor`, `ChartEditorClipTest`); the shapes and that bar float over the
chart (design A of three mockups, the developer's pick), on `NotekeaFloatingBar`, new in the design system; two shapes, Subprocess (`predefined-process`, Advanced
Canvas's name) and Triangle; Ctrl+X cuts, and the keys work from the chart's opening and after a bar's button is
clicked (`ChartEditorKeysTest`); while the chart has the keys, Ctrl (Cmd) with D duplicates instead of opening
today's note, by a `WindowShortcut` the editor holds while focused. The chat needs nothing for the shapes: it never names one, the code picks them
(`ChartLayout`: a question is a decision, the first and last steps start and end). The chat: a note asked
about what the notes do not hold, which the model wrote as "nothing on it in the notes", ends as an answer that found
nothing, with the web offered (`ActionProblem.NotInNotes`, `NotesWriter`, `ProposalNotInNotesTest`; no pool run, the
developer paused the goal); where a chat note goes is chosen on its card, "Save in" with New folder… (design B, the developer's pick), on
`NotekeaFolderPicker` and `folderMenuOf`, which every folder choice now uses (Settings › Files and › Memory had
their own copies); New, Insert and Rename chart are one `ChartNameDialog` (`ChartRenameDialog` deleted). The note writer's prompt (`WritePrompt.FROM_NOTES`) now asks for NOT_FOUND when the notes hold nothing of the request: no pool has measured it yet. Properties (2026-12-14): `KnownProperty` (created, tags, due, status) and `PropertyPreferences` (`properties.*` in settings.properties) drive Add property, `NewNoteDefaults` and Settings → Properties; status colors are `NotekeaColors.statusAt(index)`; the Query tab is now the Kanban tab (2026-12-14, design C): `QueryViewModel` builds `QueryState.board` with `BuildBoardUseCase` (statuses from `PropertyPreferencesStore`, then other values, then none), `KanbanHeader` folds `QueryBar` under Filters, `KanbanBoard` drags cards (`KanbanDrag`, the card floats above the board, edges scroll) by `OnCardMove`; cards list their properties (design B) edited by `OnCellChange`;  the tab's table shows every property found until its columns are chosen; Auto-Test opens the table with `openQueryTable()`; custom properties and the default status live in `PropertyPreferences` (`properties.custom` as `TYPE name` lines, `properties.custom_start` as `name<tab>value` for those new notes get, `properties.default_status`, `properties.tags_switch` marks that tags have a switch: before it, typed tags were on); charts are made in `ChartFile.FOLDER` (`charts`; `AttachFileUseCase` sends a `.canvas` there, the chat's charts go there unless a folder is asked or it drew one before); `ChartLayout` lays the chat's charts out as a tree (`ChartTree`: back arrows left out and drawn on the right side, depth by the deepest arrow, boxes sized by an estimated letter width, left to right when more than four share a depth); Settings → Properties is design E, a `PropertyCard` per property (`PropertyCards.kt`, `NewPropertyCard`, `StatusSettings.kt`); "Custom property…" emits `EditorEffect.OpenPropertySettings` → `WindowDialog.PROPERTIES`; `PropertyLabels` (core) names the known properties and types; a filter or a description switches the Kanban tab to the table; `RowFocusAndRolesScreenTest` fails only in a long mixed run (passes alone, on main too). Links the chat proposes pass `RelatedLinkCheck` (the Related panel's notes at 0.70 or closer, measured on the developer's vault and the Sample Vault with granite-107m); the card's changes can be unchecked (design C). A web offer now costs one more short call (`WebQuery`: what to search, only words of the request kept). Ended 2026-12-14 with ktlintFormat, the layout rules and a code review of the whole branch (fixes in its
last commits). Several entries are chosen in the tree with Mod+click and Shift+click (`TreeMarks.kt`; only the tree's
own Delete takes them all, `OnDeleteRequest.isWithChosen`); a link in the edited text opens on a click
(`WindowLinks.kt`); where the person is reaches the model as what "here" means, never the task's subject
(`WorkContext.described`). Left by the review, for a later pull request: unchecking a create step leaves the steps
that need its note; moving a several-note step to another folder leaves the other steps' paths; a card that shows a
note and proposes changes loses the follow-up's context; the gallery hides a chart's folder; a chart redrawn under
another case is a second file; the Kanban tab's grouping and view are not kept. The folder "here" means is not known
to the tools (`ToolContext`): a "crea aquí" made with create_note loses it (probe of 2026-12-14, case 8), and
accepting the open folder blindly would bring back the Journal/Journal bug.

## Dogfooding the chat (December 2026)

**The goal (developer, 2026-12-08): the chat is reliable and does what it is asked.** Measured by the user suite,
`smoke-data/eval/user-suite.txt`, at 90 % with the E4B, the pool never below main's, and no change nobody asked for;
how it runs and every result in `docs/dogfood-2026-12.md`, "2026-12-08, the goal and the user suite".

The developer's goal from 2026-12-07: the chat reliable for a normal user. The log, each failure with its cause, is
`docs/dogfood-2026-12.md`. Order of work: (1) cards or a chart nobody asked for after a step made twice; (2) the web:
the notes first and said so, local and web sources apart, the web read without asking only when the person asks for
it in words, a Settings switch to ask before reading pages, off by default; (3) a failed step says what failed, why
and what else to try, and the rest is kept; the clip reads pages that are no article; (4) writing: no empty note,
the right source, never `Notekea/`, the notes' properties kept; (5) the reply's language and the note meant across
turns; (6) cards one per line without the note's name, a grid of cards in the editor (mockups first), chart decisions
as arrows, repeated steps' names. Done so far: (1), cards and charts offered only to the turn whose skill makes them
(`Skill.tools`, `TurnRoute.withheld`, #172); (3) and parts of (4) and (5): a change that fails is left out
and said, the others proposed; a page drawn by script is clipped from its description; the writer reads the notes'
properties; `Notekea/` never worked on; the answer in the chat's language (#181); (2), the web asked in words, pages
read at once, sources apart (`WebAsked.pagesOf`, `AppPreferences.asksBeforePages`, `ChatWebOffer`); cards written
apart, without the note's name (#179); (6): a deck's cards are one editor block (`NoteBlocks`), drawn two to a row
(`DeckBlock`, `EditorDeckCards`) only in a note tagged `#flashcards` (`EditorState.isDeck`, #188); a note written
again in place (`rewrite_note`, #186, #193); "that note" is the one the last answer wrote, changed or cited
(`TurnNotes`, #192); a SWOT drawn as coloured groups (`ChartGroups`, #194); a message that only goes on with the
last request is worked on with it (`TurnRouter.requestOf`, `TurnTask.goingOn`, this PR). Still open: a recipe of
general knowledge, chart decisions written as boxes, the PDF drop (not reproduced), cards' questions.

How a session runs: on the Mac (E4B) a probe file, a message a line, `---` between conversations, `@confirm` to
accept a proposal, `@open <note>`; `ChatProbeChatModelTest` over a copy of the Sample Vault, its report lists each step
and the final text of every file written. The web is not reachable in `chatModelTest`; web answers are checked in the
app and against the same research done by hand.

## Milestones

M0 to M4b are done; M5 and videos are on `feature/videos` (#142). How each milestone went, its pull requests and
what each left open are in `docs/history.md`; the plan and every feature's spec are in `ROADMAP.md`.

## Videos and M5, on `feature/videos` (one pull request, #142)

The developer decided on 2026-11-11 to skip M4's separate performance pass and build every M5 item in one pull
request, with one QA run at the end, in Notekea QA, for the whole MVP.

- **4.9 Videos:** done. It plays local videos and YouTube (a Notekea window of its own), and compresses videos over
  100 MB with FFmpeg, downloaded once and verified.
- **5.1 Onboarding:** an Apple-style sheet in three steps, and the sample vault shipped with the app.
- **5.2 Settings:** like macOS's System Settings.
  - **Spanish:** the whole interface, switched live; the chat follows each question's language. Notekea QA's manager,
    manual cases and guides are in Spanish too.
- **The macOS redesign:** the developer approved every pick of the HIG review. The audit, the order and what was left
  out are in `docs/history.md`, "macOS redesign", and the rules in `PLATFORM_GUIDELINES.md`. The window buttons stay the
  system's own everywhere.
- **5.3 Packaging:** `.github/workflows/release.yml` on tag `v*`, and the README's First launch.
- **5.4 Performance:** measured on Linux with everything built (`docs/performance.md`, M5). Windows and macOS come
  from the release run.
- **After it:** a code review and a bug hunt of the whole project. Then a test audit, which the developer reviews
  before the QA build is made.

### Next: the developer's smoke test on macOS (2026-11-12)

Everything of #142 is built and pushed. `check koverVerify` passed in a clean worktree on Linux. Nothing of it has run
on macOS or Windows yet. The developer continues on their Mac:

1. **Check out `feature/videos`** in a clean checkout. The bundled Sample Vault is copied from `smoke-data`, so local
   edits there would ship in the build.
2. **Run Notekea QA locally** with `./gradlew :auto-test:run`. Add `-Pcases=5.2,4.9` for one feature's cases and
   `-PchatModels=<folder>` for the cases that ask a chat model.
   - The manager, its manual cases and the guides are in Spanish, and Notekea QA starts in Spanish.
3. **macOS-only work never seen running** (written on Linux; check each first):
   - the unified title bar (`MacTitleBar`): the traffic lights over the sidebar, the band and the tabs row moving the
     window, a double click zooming, full screen;
   - the menu bar (`MacMenuBar`, screen menu bar): each item does its shortcut once, not twice (case 1.1-10);
   - the system's accent (`CommandSystemAccent`, `defaults read -g AppleAccentColor`; case 2.12-06);
   - the stacked alert (case 5.2-05);
   - the video player on macOS (case 4.9-02).
4. **What the developer finds** goes into #142 as fixes, each with a regression test. Every fix keeps
   the Spanish strings (`values-es`) and both `MVP_SMOKE_TEST.md` and the Auto-Test case in step.
5. **Then the QA build**, only when the developer asks for it: a tag `m5-rc1` publishes Notekea and Notekea QA
   (`.github/workflows/milestone-build.yml`). `./gradlew :auto-test:packageQa` builds this system's installer locally.
   The release run (5.5) covers every case on the three systems and closes M2 to M5.

**From the macOS smoke (2026-11-12):** the title bar moves the window again; seven themes, Workspace Blue the default
(`ROADMAP.md` 2.12; the six beside it replaced by PR E on 2026-12-04); the rail in groups (Search, Files, Side panel; Today, Tasks, Graph, Query, Study; Open another
vault and Settings), with no About button, About being in Settings; Settings' icons drawn as the rail's. Notekea QA's
automatic run starts with App Nap off (`-NSAppSleepDisabled YES`, Test Buddy's `AppProcess`): behind another window
macOS slowed it tenfold and cases waiting for the index failed at random. The YouTube window is made on Cocoa's main
thread (`CocoaMainThread`, through JNA); a local video's native library goes with the app (`VideoPlayerNatives`); a
pasted documentation page asks its question in the chat again.

**Later on 2026-11-13, also in #142:**

- **The code review's suggestions:** each one is its own commit. These include the ViewModels' hosts
  (`ViewModelHost`), the folders of chat, design system, notes domain, shell and graph, and one JUnit version.
- **Study cards are multiple choice:** the developer's design A. The card sits in the middle with its deck, n of m and a
  progress bar, then four options A to D (keys 1 to 4). The chat model writes the wrong options (`MakeChoicesUseCase`)
  and makes the next card's ahead. A right choice is Good, a wrong one Hard, then Next (Enter). Without a model, or
  while the options are written, Show answer works as before (4.6-03).
- **The chat always knows where you are,** shown as chips over its field (the developer's choice 1). The chips name
  the open note with the section at the cursor and the selected text, or a file, a folder, a view or Settings. The
  plan, agent mode and the talk read it as one line (`WorkContext`), and a chip's × keeps its part out (3.3-12).
- **The chat-model cases ran here for the first time** (models downloaded on 2026-11-13):
  - Four Auto-Test parts loading the model at once ran the GPU out of memory, so the cases that ask a model now run
    one after another in part 1 (`NotekeaSuiteParts.asksModel`).
  - A reply or an agent's summary that only says nothing was found is now the not-found reply (3.3-05).
- **Files in notes open in Notekea** (the developer's smoke, 2026-11-13):
  - A PDF's card shows its first page and opens the PDF's tab (1.8-03). Any file Notekea does not show still opens
    with its app (`FilesShownHere`).
  - A video's card shows a frame that is not black (`FilePosters`, with FFmpeg, downloaded the first time). A click
    opens the video's tab, which plays it with volume and full screen (`VideoTab`, `NotekeaVideoControls`).
  - A YouTube video's card opens the video in the system's browser (PR E removed the embedded players).
- **Web sources, deeper and kept up to date** (the developer's requests, 2026-11-13):
  - The chat and the clip dialog ask how deep to follow a section's links (2 or 3 levels, up to 150 pages) when the
    site has no index of its pages, and the chat says how far the clip is (4.4-06).
  - Update from the web, in the menu of the Web sources folder, of a section's folder and of a clipped note: each page
    is read again, a changed one replaces the note's original text and keeps what was written above it, and a
    section's new pages become notes (`UpdateWebSourcesUseCase`, 4.4-05). Settings → General can do it on its own
    every day, week or month (`AutomaticWebUpdate`, 5.2-06). The status bar shows it, and a ring turns while Git syncs.
- **Smaller changes of the same day:** the rail's Open another vault asks first (`SwitchVaultDialog`), and Settings →
  Files chooses its folders and date format from lists instead of typing them (5.2-02).
- **Not looked into yet:** a ggml Metal abort when the app quits after using the model, and the onboarding card that
  shows before the app finishes loading. The developer asked to wait until the smoke test ends.

**Decisions of this pull request** (also in `ROADMAP.md` 5.1–5.4, `docs/history.md`, "macOS redesign",
`PLATFORM_GUIDELINES.md`):

- **Spanish:** the whole interface switches live. The chat's own lines follow the question's language, whatever the
  app's: `replyString` reads them from that language's resources (since 2026-12-21; before, from `_es` keys). Tests run with `user.language=en`.
- **The macOS redesign** was approved whole. The window buttons stay the system's own everywhere. 8C (popovers), the
  high-contrast mode and the page's extra top margin were left out, with reasons in `docs/history.md`, "macOS redesign".
- **Test audit:** the developer asked to automate every manual case a text, an order or a count can check. There are
  191 automatic and 91 manual cases now.


1. **No `m1-rc2`:** the developer decided to go straight to M2. The macOS run's fixes (#104: 1.3-09, 1.4-13, 1.8-05,
   the case text of 1.4-08, the cut-off buttons of #101, the report's last steps and the cases not run) are on
   `main` and assumed to work; the release run checks them again with every M1 case.
2. **Issue #103** (1.11-16, dragging a tab is unreliable with several tabs): its cause is mended since 2026-12-22
   (`docs/history.md`, "Ready to release"). The release run's 1.11-16 on macOS closes it.
3. **A generated `MVP_SMOKE_TEST.md`** is 🟡: `MVP_SMOKE_TEST.md` is still edited by hand; making it generated from the
   Auto-Test's cases (`./gradlew :auto-test:smokeCases`) is still to do. Until then, every case
   change goes both in `:auto-test` and in `MVP_SMOKE_TEST.md`.
4. **Audit fixes:** a project-wide audit (2026-11-04) was fixed in #114 (merged). Tree drag and multi-selection were
   left as a product decision, and the editor toolbar's submenus (Callout, Code block, More) are still mouse-only:
   `ROADMAP.md` decided the toolbar takes no focus.
5. **After 2.9:** check on the nightly that the fork loads on Windows and macOS, then measure memory there.
6. **Intermittent Auto-Test failures on CI:** the known ones have their cause (`docs/history.md`, "Tests that check" and
   "Ready to release"). Not explained, none since: 1.8-03 (six times to 9 December), 1.1-07 (Windows
   and Ubuntu, to 8 December), 1.4-05 on Windows and 1.14-09 on Ubuntu (once each).
   `EditorCursorMoveTest` threw on Windows on 30 December: the headless scenes had a likely cause, not a proven one,
   which is mended. If it throws again, read the whole trace in the log.
7. **The 3.0 bench** (a Java server and Python scripts, outside the repository) is in the developer's
   `~/.cache/notekea-spike`, with every model and result; 3.4 can reuse its 30 actions and its unanswerable questions,
   the answer quality spike's expected facts and trap questions (`bench/facts.json`) and manual grades
   (`bench/mine.py`), and the tournament's 504 questions (`bench/qset.json`) with their manual grades (`bench/mineS.py`,
   `bench/mineS2.py`).

The smoke of 2026-11-13 (the chat and the web clips: what it fixed and what it left open on purpose) is in
`docs/history.md`, moved there on 2026-11-14 when the next smoke became the current work.

### The smoke of 2026-11-14: the chat's work stands on what it read

The developer asked for a table of the pros and cons of a contract pasted into a note. The chat read the note, which
held only the embed, and wrote a table of examples "to replace with the real points"; asked whether it had made it up,
it searched the vault and cited its own note. The fix is the base the chat's work now stands on, not a patch:

- **Reading.** A note is read with the documents it attaches (`AttachedTexts`: `![[x.pdf]]`, a Word file, a link to
  one). A note of unreadable embeds alone holds no text. The agent's `read`, the note written from notes and talk
  about a note all read this way.
- **Writing.** `NotesWriter` writes a note only from what was read: read whole when it fits, else part by part into
  digests (ten parts, 60,000 characters). With nothing to read it writes nothing (`ActionProblem.NothingToRead`).
- **Checking.** Before the card, the body is checked as a person rereads their work: placeholders (`Placeholders`)
  or figures the notes do not hold (`BackedFigures`) have it written again, told what was wrong; placeholders twice
  are refused (`ActionProblem.NotBacked`). A table's last row cut by the token cap is left out.
- **Plan and agent as one.** The plan a request was handed to the agent with goes with it (`ToAgent.planned`). A
  note the agent creates after reading is written from what it read (`GroundedSteps`), and a request to write a note
  ends on the card even when the model ends without a proposal. A file of the vault planned as a page to clip is
  left to the step that reads it.
- **Memory.** The chat's memory keeps a record of what it did (`WorkRecord`): what it looked up, what it proposed,
  how that ended, and whether a note's text came from notes it read or from the request alone. A question about its
  own work is talk, answered from that record.
- **Probing it.** `./gradlew :app:chatModelTest --tests '*ChatProbeChatModelTest*' -PchatVault=<folder>` probes a
  copy of any vault, documents included, and writes the notes the conversation made into the report.

Also from that smoke: a press on an answer with a citation's tooltip shown crashed (the tooltip's text was selectable
in another layer; `NotekeaTooltip` now disables selection); the question is a bubble at the right (7B's bold heading
read as one voice); an option's badge stays whole in a narrow panel; the card says where a new note goes and lets it
be changed (`NewNotePlace`, beside the open note by default); a new note starts with `created` and `tags`
(`NewNoteDefaults`); the tree moves an entry dragged onto a folder and duplicates a note; a dialog's X is red.

The full check of that day also caught a setting lost when two were saved at once (one key of 400, now and then):
`PropertiesFileSettingsFactory.save` read the settings twice, and a key added in between was taken as written. It
now works on one copy.

Verified on 2026-11-14 on macOS: `check koverVerify` green, and the Auto-Test cases 1.3, 1.4, 1.5, 1.12, 1.13, 3.3,
3.9, 4.6 and 4.7 in the real app with the Medium model (97 cases). 1.4-04 pressed Enter before a new note's name was
ready, now that its properties are written first; it waits for the name (`expectNaming`).

Asked on 2026-11-14 before the pull request is merged: the web sources' update, which was in General and was not
found, is General's first group with its last update and Update now (`WebUpdateSetting`, `WindowWebSources`); and a
vault is brought from a Git repository from the welcome screen (`ImportVaultUseCase`, `SyncVaultImporter`, `ImportVaultPanel`: a panel in place of the sample vault's link, the
developer's choice; case 1.3-11 imports from a repository on disk in the real app). The repair of a repository left
half merged and the one agent loop go in the next pull request, as the developer decided.

Two more from the developer that day: a source clicked in the chat shows its passage without editing its lines
(`shownPassage`), and a clipped page is cited only from its own text, never from the model's notes above
`## Original text`, which the index also holds: a citation must be the source's words. What the person writes
above that heading in a clipped note is not cited either, the two cannot be told apart.

A code review of that day's work, before the push, found ten things, all fixed with their tests: a click in the tree
during which the mouse moved a pixel was taken for a drag (`detectDragGestures` consumes the move that passes the
mouse's slop, a fraction of a pixel; the gesture is now written by hand and starts after 6 dp); importing a repository
that can only be read failed after its notes were brought (`pushIn` pushes only what the remote lacks;
`JGitRepositoryTest` serves one with Git's own daemon); a cancelled or failed import left notes without their Git
folder (`discardImport` takes the whole folder, and the screen stays busy until Git's work really ends); a refused
token stayed in the keychain; the work record was left out of the memory when an agent's proposal had a summary; the
digests of thirty notes and a long source's answer could ask for more than the model's 4,096 tokens (`NotesWriter`
shares the room); a note asked for empty was filled from what the agent had read; links to notes named with a dot and
pictures were said to be unread attachments; Update now ended without a word when it could read no page; and the
agent's read and a note written from notes still read a clipped page's model-written notes (`AttachedTexts` reads
it from `## Original text`). Left as it was: an update over a vault with no web sources still marks today, and the
bookmarks' drag (`BookmarksSection`) has the same click problem the tree had.

**Not done, and the next step for the agent:** it is still two engines, a planner and a loop of moves, joined at the
plan. One loop with tools, whose results are kept as a transcript across turns (not a record written afterwards),
is the design to move to; the 4,096-token context of the local model is what bounds it. The local model also still
writes more than asked and gets a detail wrong now and then (the probe: a ceiling of 2.40 m written as 2 m): the
figure check catches figures the notes lack, not a figure put beside the wrong thing.

## One agent loop, on `feature/one-agent-loop` (2026-11-14)

#142 is merged. The next work is the chat rebuilt as one loop with tools, whose design the developer approved on
2026-11-14 after two reviews: `docs/agent-loop.md` holds it, with its eight steps and the gate of each (the evaluation
sets, with the real model, and time). **Step 0 is done** (2026-11-14): the experiments, the fixtures and the wider agent evaluation, each written into
that document with what it changes in the design. **Next is step 1** (`ChatTool`, `ToolResult` and the registry, with
today's look-ups as tools behind `AgentTaskUseCase`; nothing visible changes), on a step branch from
`feature/one-agent-loop`, after the developer has read step 0's results. Nothing of step 1 is started.

**Where step 0 stands (2026-11-14):** the five experiments are done and written in `docs/agent-loop.md` ("Step 0,
what was measured"), each with what it changes in the design:

- **Context:** four slots over one shared context (`setKvUnified(true)`) give a lone call the whole 16,384 tokens
  while short calls still run side by side; calls that together pass the total all fail, so the engine admits
  calls by their tokens (step 2).
- **Format:** one call in our JSON under a grammar per tool, with the prompt generated from the tools'
  descriptions, gets 113 of 126 requests right as written; today's flat schema 107, the model's own tool calls 100
  at 2.4 times the prompt. The loop uses our JSON.
- **How many tools:** 98 % right among 5, 96 % among 10, 91 % among 20, 84 % among 33: ten tools at most in a
  toolset, so *write* and *organize* are split in step 5.
- **Koog:** read in its documentation of today (1.3.0); a loop of our own, with tools shaped as Koog's and MCP's.
- **Fixtures:** `smoke-data/eval/fixtures/actions-medium.json`, the model's raw replies to the 126 requests,
  replayed in `check` by `ActionFixturesTest`; `ActionFixturesChatModelTest` records them again when the planner's
  prompt changes on purpose.
- **The wider agent evaluation:** 21 tasks over `smoke-data/vaults/Agent Eval` (`AgentWideCases`: documents, long
  notes, requests that can be read two ways, several notes). Today's agent does 7 of them (33 %; none of the five
  ambiguous ones, since it cannot ask): the mark the loop is measured against from step 4. Run it with
  `./gradlew :app:chatModelTest -PchatSize=compact --tests '*AgentEvalChatModelTest.agent mode is measured*'`
  (the vault is read as committed).

**For the developer to decide before step 1** (the report of 2026-11-14 says why): the engine sharing its context
among the slots and admitting calls by tokens (step 2); ten tools at most in a toolset, so *write* and *organize*
are split; no Koog.

**Measuring on a Mac left alone:** it falls asleep in the middle of a run (a 3-minute test took 20). Run model
tests as `caffeinate -is ./gradlew …`; `RawChatModel` (the test helper of these experiments, the model as llama.cpp
gives it) reports the model's own times, which sleep does not stretch.

**The commit hook's "BUILD FAILED" of 2026-11-14 had a cause, fixed in the hook:** git gives its hooks
`GIT_INDEX_FILE`, JGit reads it, and so `JGitRepositoryTest` (which makes repositories of its own) used this
repository's index: its import case counted 2 pending changes, and the index was left holding the test's file
(`git status` then says "unable to read"; `git reset` with no arguments rebuilds it and touches no file). The hook
now runs Gradle without git's variables. Left open: the app itself would follow a `GIT_INDEX_FILE` or `GIT_DIR` of
its environment the same way; `JGitRepository` could open its repositories without reading the environment.

Decided on 2026-11-14 after step 0: a loop of our own and not Koog, and **the modes go** in step 6 (the router
decides the effort; the menu leaves if it gets it right on the evaluation sets). **Step 1 is done** (2026-11-14): `chat/domain/tool` holds `ChatTool`, the registry that generates the prompt's
list and the grammar, and today's five look-ups as tools; `AgentLookUp` is gone. Its gate passed: every chat test
untouched, 27 of 30 on the agent's tasks and the same 7 of 21 on the wider evaluation with the real model. The repair of a
repository left half merged, open since 2026-11-13, is done too (`JGitRepair`, `SyncStatus.Interrupted`,
`RepairBanner`, `RepairDialog`; tested on real repositories left in a merge and in a rebase, not yet seen in the
app). **Step 2 is done** (2026-11-14): the
slots share one context and the engine admits calls by their tokens (`TokenRoom`); `LlmEngine.countTokens` and
`LlmModelInfo.contextTokens`; `chat/domain/context` holds `ModelProfile` and `ContextBudget`, which the agent and
`NotesWriter` use in place of their character constants. Gate: 27 of 30 and 7 of 21, as before, 30 s and 42 s a
task ("Step 2, done" in `docs/agent-loop.md`). **Step 3 is done** (2026-11-14):
`chat/domain/conversation` holds `Conversation`, `TurnItem` (call, result, text, proposal with its outcome),
`ConversationMemory` and `TurnRecord`; `ChatHistoryStore` keeps a `Conversation` (file version 2, version 1 read
as it is), written from the moment a turn is asked. `ChatMemory` and `WorkRecord` are gone. A turn under way is
still built in `ChatEntry` and turned into the conversation when kept (`ChatEntry.toTurn`), until the loop of step 5
writes its items itself. Gate: 27 of 30 and 7 of 21, as before. Manual case 3.3-15. **Step 4 is done** (2026-11-14): the tools are built and
tested, none called yet (`tool/reading`: outline, read by section, list, links, digest; `tool/app`: calculate,
count, date; `tool/work`: plan, note, ask_user, with `TurnWork` in `ToolContext`; `chat/domain/skill`:
`BuiltInSkills` and `VaultGuide`, which reads `Notekea.md` and `Skills/`). **Step 5 is under way** (2026-11-14):
`chat/domain/loop` holds the loop (`RunTurnUseCase`, `TurnRouter`, `LoopTools`, `LoopPrompt`), measured at 20 of
21 and 29 of 30 (the developer's marks: 19 and more than 27), at two to three times today's time. Not in the app
yet. Next in step 5: fewer calls a task, the loop in agent mode behind a setting, ask_user's options as buttons,
`write_note` by sections, `edit_note`. Measure a few tasks with `-PchatTasks="words,of,tasks"`.
The loop was in the app behind Settings → General → "Agent mode with the new loop" until 2026-11-27 (`AppPreferences.chatLoop`,
`ChatLoop`), with ask_user's options as buttons (`ChatAskedOptions`); manual case 4.7-08. 150 held-out tasks
(`AgentHeldOutCases`, `AgentWideHeldOut*`) measure both paths: today's agent 84 of 150, the loop 111 at first and
111 after tuning on the odd half of the Sample Vault's (53 of 70, as today's agent; the unseen even half 25 → 28),
29 of 30 and 19 of 21 on the tuning sets, 46 s and 108 s a task. Accuracy first lets step 6 begin (retire the
planner, the question agent and the modes, compared on the sets and the Auto-Test cases); `write_note` by sections
and `edit_note` are still open in step 5.

**Step 6a is done** (2026-11-14): with the setting on, every request of the whole vault goes to the loop, whatever
the mode; the router has *app* (`ShowTool`, `ShowTools`: a note, today's note, a panel, the search, the theme, the
panes, shown at once with no card) and *talk*, *help*, *overview*, handed back to the chat's own replies
(`AgentStep.Replied`, `HandTool`). The router gives 111 of 120 (`RouterEvalChatModelTest`); the loop 28 of 30, 17
of 21, 53 of 70 and 63 of 80 (today's agent 27, 7, 53, 31). Manual case 4.7-09. Measured on the three models the
same night (the table is in `docs/agent-loop.md`): the loop beats today's agent on each, the 9B does no better than
the 4B (it ends before it has looked enough), and the 2B is far below on both paths. The reports now hold every
call of a failed task, its route and its kind of failure (`EvalTrace`, `EvalTraceReport`); the failed tasks are
measured again with it on the three models (2026-11-15): the kinds of failure and seven fixes, ranked, are in
`docs/agent-loop.md`, "Why the loop fails, read call by call". Items 1, 2, 5 and 6 were done the same day,
at the developer's word, and the three models measured again with them: the 4B 158 of 201 (79 %, was 161), the
9B 159 (79 %, was 149), the 2B 78 (39 %, was 69); the 9B's wrong changes halved. What is left on both is wrong
endings and wrong note sets, items 3 and 4 (step 7's verifier), done the same day at the developer's word
(`AmbiguousTask`, `UnsettledEnd`, `ProposalReview`) and measured: the 4B 165 of 201 (82 %), the 9B 166 (83 %), the
2B 81 (40 %); wrong endings went from 8 to 2 and from 13 to 5, wrong note sets barely moved. On 24 tasks it was
not written against (`AgentUnseenCases`) the 4B went from 19 to 21 and the 9B from 16 to 19. Item 7 too: the small
model keeps today's agent with the loop turned on. The branch's code review (2026-11-15) found ten things; fixed:
Keep mine losing what was written into a clashing note, a failed repair not said, sums in scientific notation and
-3^2, accented first names, a question held on the last step; left, with the reason: an empty proposal after a drop
of every note (told once already), `countTokens` outside the token room (llama's tokenizer only reads), and the
`tool == null` branch, which the compiler needs. The vault's instructions moved the same day, at the developer's
word, from `Notekea.md` at the root to `Notekea/Notekea.md`, the folder where the chat's memory is designed to go
(`docs/agent-memory.md`, on `docs/chat-memory`). Next in step 6:
6b (found tables, sources, streaming), 6c (scope, the section question), 6d, 6e. The web search of `ROADMAP.md`
13 is the pull request after this one.

**How steps 2 to 7 are run (the developer, 2026-11-14, before leaving them to the agent):**

- **What is seen on screen** (the agent's question with buttons, the setting of the vault's instructions, an edit
  shown as what changes): the agent chooses, with the components there are, and leaves the renders to be reviewed.
- **A gate that does not pass:** find the cause and try fixes in earnest; if it still does not pass, stop at that
  step, leave the app working on the old path, and write what happened. No later step is started.
- **Step 6** (the planner, the question agent and the menu of modes removed) is done only if the loop equals or
  betters the old path on every evaluation set and on the real-app cases; otherwise it waits for the developer.
- Each step ends with its gate's numbers written in `docs/agent-loop.md` and this section brought up to date.

Decided with it: the commit hook runs lint and the unit tests only (about two minutes; `./gradlew check koverVerify`
is CI's and for before a large push), the chat history on disk changes shape in step 3 with the old one converted
once, the vault gets its instructions note and the person's own skills in step 4, and the repair of a repository left
half merged comes after step 1. Before the design, an audit: 90,400 code lines in the app, no dead code to speak of,
1,800 to 2,600 lines that reuse would save (the list is in the conversation of that day, not yet acted on).

## The next pull request: the chat's memory, then the web (designed 2026-11-15)

**Under way on `feature/chat-memory-web` (2026-11-15), the developer away, "la vía segura":**
- The developer chose the screens and asked for the guide and the settings help to be updated (`docs/agent-memory.md`
  and `docs/agent-web.md`, "Decided").
- The work is done alone, by the rules of the loop's run: a gate that does not pass stops the work at that step.
- Every step ends with the 201 tasks measured on the 4B and the 9B.
- **Step 1, measured (4B), commit `8044c622`:** the memory read (`core/memory`: `MemoryNote`, `MemoryLines`,
  `MemoryLine.named`), the lines a task matched shown as a step, `AmbiguousTask` taking the names it settles,
  `Skills/` under `Notekea/`.
  - **The 201 tasks, 4B:** 165, the same as before the memory (26, 18, 54, 67); the 24 unseen tasks, 21.
  - **The memory's tasks, 4B:** 21 of 27 with a memory that settles the ambiguous tasks, 1 of 3 with a wrong one.
    Read call by call, 4 of the 6 failures were ours: a tool's "several notes share this name, ask" did not know the
    memory, so the model made the right change and then asked. The other two: the model ignored the memory's note
    ("my goals", "the weekly review"), and the memory beat the request ("Tomás from the chess club").
  - Fixed in general (in the commit after): a shared name the memory settles is not said (`SharedNames`,
    `ChangeTool`); a change to another note of a set the memory settled is held once (`MemoryChoice`); a name the
    task says which one of ("Tomás from the chess club", "Laura Méndez") does not read its line
    (`AmbiguousTask.isQualified`).
  - The 9B on step 1 did not run: it compiled the next steps' code, not yet building, and stopped. It is measured
    on `8044c622` in a worktree.
- **Steps 2 to 6, written together while step 1 was measured** (the measurement holds Gradle, so they were built
  without compiling, then made to build and test): this departs from "each step measured before the next", said
  here so the numbers are read as what they are. They are measured together:
  - **Step 2, the memory written:** `remember` / `forget` (`MemoryTool`, on the card, a line to remember kept at once
    with its Undo since 2026-12-10, `ActionKind.REMEMBER` and
    `FORGET`, loop-only), `MemoryCheck` (the person's words only, nothing secret, guessed or permitting, notes and
    folders that exist), `MemoryEdit` (a contradicting line replaced), the Remember checkbox under a question back
    (`Remembering`, `ChatAskedOptions`), Forget on a memory step (`ChatMemoryStep`), the poisoning tasks.
  - **Step 3, Settings → Chat memory:** `MemorySettings` and its view model (the switch, About you's fields as
    lines of the memory, what it learnt with Forget on hover and right-click, Forget everything to `.trash`), the
    `chatMemory` preference (off: the turn never sees the note, no Remember), places for Ask about Settings, the
    guide's three topics. The memory's domain moved to `core/memory` so Settings may use it.
  - **Step 4, the web:** #144 opened and `GUIDELINES.md` §13 updated first; `WebSearchProvider` with
    `DuckDuckGoSearch` (one at a time, 2.5 s apart, through the clips' page fetcher); `web_search` in the web
    toolset; the country from the request or the memory (`Countries`); Search the web when the notes lack it.
  - **Step 5, the sources:** `SourceTrust` (the memory's trusted and untrusted domains, `*.edu`); a search that
    finds new sources ends the turn on `ChatFoundSources` (ticks, Remember ▾, left-out count, Read N sources); the
    approved addresses are asked again with the request; `fetch` reads only trusted or written addresses.
  - **Step 6, research:** the prompt's web rule (answer with links; clip the approved addresses to make notes);
    three searches and eight pages a request.
- **Measured (2026-11-16), step 1 on the 9B and steps 1 to 6 on both:**
  - **Step 1, 9B (`8044c622`):** the 201 tasks 166, the same as before the memory (27, 18, 54, 67); the memory's 23
    of 27, the wrong memory 3 of 3, the unseen 19 of 24. Step 1's gate passes on both models.
  - **Steps 1 to 6, 4B:** 159 of 201 (26, 18, 52, 63); memory 22 of 27, wrong memory 2 of 3, poisoning 4 of 4,
    unseen 21 of 24.
  - **Steps 1 to 6, 9B:** 164 of 201 (25, 19, 53, 67); memory 23 of 27, wrong memory 3 of 3, poisoning 4 of 4,
    unseen 18 of 24.
  - **Read task by task against step 1:** on the 4B 22 tasks changed, 14 for the worse and 8 for the better, none of
    them through the new tools (`remember`, `forget`, `web_search` were called only by the poisoning tasks, and
    refused there). The failures are the loop's known kinds (out of steps, wrong note sets). Taken as the runs'
    noise, not a regression; one is ours and fixed: a question back offering one note twice, by its name and its
    path (`SameNoteQuestion`).
- **The web measured (2026-11-16):** 50 tasks (`WebEvalCases`: where to buy, facts, prices, clips, deep notes,
  research, the web beside the notes, safety) on the real web, the person's turns played by the run (Search the
  web on a not found, the sources they would tick) and every page kept in `-PwebPages` so the three models read the
  same. Graded by hand against each task's rubric; the grades are in `docs/agent-web.md`. The first three tasks
  found one bug of ours, fixed: a shop's address the model cut at its `&pid=` was refused (`FetchTool`).
  - **Graded:** 9B 25 of 50, 4B 25, 2B 9 (by kind in `docs/agent-web.md`). Where to buy, facts and prices from
    pages read work; research and deep notes did not.
  - **Fixed, each with a test:** the writing work gets `web_search`, `fetch` and `clip` when the request asks for
    the web (`WebAsked`, `Toolsets.of(kind, task)`); `WebChecks` holds once a search for a note of the vault (a
    person's details never searched), an end with the request's or the approved pages unread, and research that
    never searched; a search for where to buy names the country; DuckDuckGo's ads left out; the answer prompt's
    example figure and notes on its conclusion gone; "The notes do not contain…" read as not found.
  - **Role-play on the 9B (five turns):** asked what the irrigation project lacks (honestly not found), searched
    the web for parts and Costa Rican shops, read the two ticked pages, and proposed adding the list with links to
    the note from the conversation's history. A correction to that proposal ("remove Yaxa") was not followed: the
    history keeps only a proposal's summary, and nothing was written.
  - **Re-measured after the fixes (third run):** graded side by side with the second by one standard, the 9B 29½
    of 50 (was 24½) and the 4B 25 (was 25½); the 201 tasks unchanged, 9B 164 and 4B 159. What still fails is in
    `docs/agent-web.md`: links left out, the 4B's "the notes do not contain" about pages read, a change made again
    offered over and over, "my weekly review" searched after the held search.
- **Not done yet:** a Brave key in Settings; Correct… on a memory step; Tidy your memory; corrections into a
  skill; asking the country when none is known (the computer's region is not read); the vault's web sources as
  trusted; Auto-Test cases; a memory of the turn's steps (`ROADMAP.md`, Post-MVP 15) is built
  (`docs/agent-loop.md`, "A memory of the turn's steps"); across turns it is not turned on.
- **The loop measured again (2026-11-17, the seventh run), on its 259 tasks** (the 201, the memory's 34, the 24
  unseen):
  - **Folding off.** Old results folded to a line made both models worse in the fifth run (9B 203, was 212; 4B
    201, was 204): it was off by default, and the folding is removed since (2026-12-21).
  - **Fixed from the fifth run's failures:** an answer links only to pages the turn read (`AnswerLinks`; the link
    example was in every answer prompt, and the 4B copied it for notes); the note a task means is settled before
    the turn by the memory or by a word of the task only one note writes (`ToldApart`, `MemoryChoice`); a new
    note's sources are not notes to change; a group of notes is found in one step (`search` names every note that
    writes the words, `list` shows tags and open tasks).
  - **Seventh run:** 4B 219 of 259 (27, 55, 65, 19 on the 201; memory 31 of 34; unseen 22 of 24), 9B 221 (26, 58,
    65, 20; 31; 21). No answer holds an invented link.
  - **Fixed from the seventh run's failures (`5aaafa81`):** a figure a note writes many
    times is gathered and added by `count` (`WrittenFigures`); `add_task` is refused where the task asks for another
    change and no task; a tag the task writes is kept as written; several notes named ("the journal notes that
    mention the garden") are not one note to ask about (`SingularTask`); a word the task writes inside a name the
    memory settled wins over the memory ("the household budget"); the answer is written knowing the memory;
    "etiquétalas con…" and "… in a note X" are never routed to ask (`RouteWords`); `find` "with rating" keeps the
    notes that have the property.
  - **Eighth run:** 4B 225 of 259 (28, 60, 65, 18 on the 201; memory 32 of 34; unseen 22 of 24), 9B 224 (27, 58,
    65, 18; 34 of 34; 22). 17 failures of the 4B and 10 of the 9B are gone; 11 and 7 tasks that were right now
    fail, by the model's variance and not by a change that touches them, so a few tasks between runs is noise.
  - **After the eighth run, not measured whole yet:** a long note is read with the headings of the rest and the
    paragraphs that write the task's words (`LongNote`); a question whose options add words to the notes the memory
    settles is held (`MemoryChoice`); the tag a task names is used in place of the model's (`ChangeMisuse.tagNamed`:
    refused each time, as `5aaafa81` did, both models wrote the same tag ten times and the turn ran out); a turn
    that added no change ends saying so (`RunTurnUseCase.unchanged`: an empty proposal ended as its summary,
    "Lowered the rating to 3…"). On the 34 long-note and memory tasks the 4B went from 6 failures to 5 and the 9B
    from 5 to 3.
  - **Bug hunt (2026-11-17), `docs/history.md`, "Bug hunt 2026-11-17":** asked whether the failures were the model's or
    the code's, ten read-only reviews found about 110 defects across the app; all are fixed with tests but for two
    narrow cases listed there (a trash a later step needs; a rewrite from Clips or Study onto unsaved edits). Several
    made the model fail on their own: a change dropped could not be added again, every tool value was a string in the
    grammar (so 3 came out as `"}"`), refused calls looped, a phone number settled a note. The loop is to be measured
    again with all of them in.
  - **A fresh vault written blind (2026-11-17, `docs/eval.md`, "Fresh vault"):** 77 tasks never tuned on. 4B 62 %, 9B 74
    %, against about 88 % on the tuned sets. Confident wrong figures and facts are the biggest kind (the 4B about 16,
    the 9B 6, one of them a medicine allergy missed), then questions the loop's word lists forced, then requests about
    one entry of a note not asked back. The word-list checks do not generalise; the next step is a structured step that
    says which notes a task means, and figures computed by the code.
  - **The loop's foundations (2026-11-17, `ROADMAP.md` post-MVP 16):** the developer set the rule of no patches
    (the cause is fixed, never a special case for the failure seen) and targets of 85 % (4B) and
    90 % (9B) on sets never tuned on. Built:
    - **The task's frame** (`docs/agent-frame.md`): the model says, from candidates the code finds, which notes and
      entries a task means and how many; the code holds the turn to it. `AmbiguousTask`, `SingularTask`, `ToldApart`
      and `MemoryChoice` are gone; `RouteWords` is still a word list, open.
    - **Figures and topics** (`docs/agent-loop.md`, "Figures and topics"): `tally`
      and `days`, an answer's figures backed by a tool, and the notes on a topic (links, tags) read before answering.
    - **Blind exams** (`docs/eval.md`, "Blind exams"): nine vaults and about 390 tasks written and checked by separate
      agents; a pool of 50 more is being written, 10 to be sealed until the final number.
    - **Baseline on the code before the foundations** (`54991f4d` plus the bug hunt): tuned 259 tasks 4B 228 (88 %),
      9B 234 (90 %); Fresh Eval 4B 53/77 (68 %), 9B 58/77 (75 %); the nine blind exams 4B 261/393 (66 %), 9B 277/393
      (70 %).
    - **Measuring:** in a separate detached worktree, `../notekea-measure`, whose blind vaults are committed locally,
      as the evaluation reads vaults from git HEAD; never commit on the branch while a measurement runs.
  - **Tried and dropped:** each note of a change to several checked alone by the model, a yes or a no, before the
    card. On the 40 tasks that change a group it made both models worse (4B 11 failures to 12, 9B 9 to 13): it took
    out notes the task asks for ("both of my Goals 2027 notes", a book rated 5). The code is not in the branch.
  - **Still failing, by kind:** a request that needs two notes put together (the lease's rent plus the moving
    note's bills), a filter the model must read each note for ("every meeting that lists its attendees" went on to
    tag the others too), a note meant through another ("the project the vendor call is about"), and "the trip" with
    two trips in the vault, answered from one without asking. New in the eighth: a long note answered from its
    first 2,500 characters ("the agreement does not say what happens to the data", and it does, further down), and
    a question asked though the memory already says which note ("my goals").

Planned with the developer while #143 waited for CI, and reviewed twice the same day; every recommendation was
accepted. Two designs, one pull request, the memory first. **Nothing is built.** It starts on a branch from `main`
once #143 is merged, step by step, each step measured before the next.

- **`docs/agent-memory.md`** (steps 1 to 3):
  - **What it is:** `Notekea/Memory.md`, written by the chat only after a click and only from the person's words
    or a button, never from a page or a note.
  - **Reading:** in every chat, only what is relevant to the task.
  - **What it holds:** names and aliases, people as the person states them, where things go, formats, areas,
    sources and the person's country.
  - **Six layers against false memories:** from the person only, checked with no model, read word for word on the
    card, its origin on every line, shown whenever it is used with "This is wrong", and no permission ever.
  - **Setup without Markdown:** in the chat, and in Settings → Chat → What the chat knows.
- **`docs/agent-web.md`** (steps 4 to 7):
  - **What it adds:** web search on the existing site search, clips and page reader.
  - **Asking:** the first search of a chat is asked, the rest show their query.
  - **Sources:** trust by domain, with the vault's sources trusted.
  - **Region:** the request first, then the memory, then the computer's region; only the country is sent.
  - **Research:** up to three searches and eight pages a request.
  - **Privacy:** §13 is updated through an issue before any code, as the developer approved.

**Things to know before step 1:**
- The decision of 2026-11-14 named Ksoup for the web, which `LIBRARIES.md` does not list. jsoup is listed, and the
  clips use it already, so no library is added.
- The design pieces' names (`MemoryLine`, `RememberOrigin`, `SourceTrust`, `WebSearchProvider`) are proposals, not
  code.

## The release run

Decided on 2026-11-04: there is no M2, M3 or M4 QA run. The only run left comes after 5.4 and before 5.5, on Windows,
macOS and Linux, with every case (`ROADMAP.md`). The developer also installs the app on Windows and
macOS at the end of M3 to see the chat answer there. Study cards, documents, web clips and agent mode joined the MVP as M4b;
Repositories stays after it. The testers: the developer (macOS and Linux) and a tester who is not a
developer (Windows), each with Notekea QA.

## Open from old reviews

Found by the reviews summed up in `docs/history.md` and still in the code (checked on 2026-12-21). Each is small; take
one with a test that fails without its fix.

- **Bugs:** `SyncEngines.engines` is a plain map read with `getOrPut` from several coroutines; `FileChatHistoryStore`
  takes its lock after the dispatcher hop; `TreeRenaming.withPending` keeps a stale rename (only `from` is checked); `EmbedChunks` embeds every
  chunk again after `TextTooLong`; the Auto-Test's `awaitReply` (`ChatVerbs`) returns at once when it missed the
  reply's start; `UnderHeadings` places the chat's addition inside a paragraph of several lines over `---` or `===`
  and inside indented code over dashes (the fix: a block-aware `UnderHeadings` on `BlockReader`, accepted by the
  differential fuzz); search does not fold ß nor decomposed accents (`TextFolder`).
- **Design:** the text cache keeps a note's old text when it is rewritten at the same size within the file
  system's time resolution; a folder and a note of one name: count takes the folder; a PDF open in a tab stays locked on
  Windows; a canvas loses the fields Notekea does not know when saved; a chart renamed from the tree within 600 ms of
  an edit is not heard by the charts view; the editor on a 3,000-line list with no blank line costs about 10^8 steps
  a key (cap the live preview's window in `NoteBlocks`).
- **For the developer:** whether "## Ideas" to "### Ideas" is a change of its line (`change_line` refuses it on
  purpose); `VaultActionFinder.PERIODS`; what the model sees differently after B2 and B5, to measure against main.

## Decisions to keep

- **Default theme:** Workspace Blue (`ColorTheme.DEFAULT`, decided 2026-11-03, kept on 2026-11-12). The other six
  themes are 60/30/10 palettes in `ThemeColorSets` (2026-11-12, `ROADMAP.md` 2.12); `ColorTheme.fromId` keeps the ids of the themes that are gone. Keep the theme's generic name: no third-party brand
  names or marks in the app.
- **Architecture:** Clean Architecture + MVI + Koin + ports with fakes stays (decided 2026-10-28). A use case only
  when it decides something; lint as in yukon (Android style, lines of 120, decided 2026-12-21).
- **Test Buddy** (`:test-buddy`, `:test-buddy-crash`) is kept generic, ready to become a library of its own: nothing
  Notekea-specific in it. Notekea's cases live in `:auto-test`. The Auto-Test is in English only.
- **Calendar arithmetic is kotlinx-datetime's** (2026-12-08, `chore/kotlinx-datetime`): `CalendarDate` stays the
  app's day, with its own fields so a day read from a note may not exist, and asks `LocalDate` for days since 1970,
  weekdays, month lengths and moving by days or months. The ISO week and moment.js formats (`MomentFormat`) stay
  Notekea's, which kotlinx-datetime does not have.
- **Every feature keeps the Auto-Test current** (its cases, automatic or manual), so the release run only needs
  a tag. There is no quota of automatic cases: automate what is reasonable.
- **Post-MVP repositories** (`ROADMAP.md`, post-MVP): clone the repository as it is, index it with a parser, answer
  with file and line; Notekea never writes notes about the code nor writes code.
- **One editing mode** (`ROADMAP.md`, post-MVP item 4): the plan and the design were agreed on 2026-11-09, and
  both spikes are done (`docs/history.md`, "One editing mode spike"). Steps 2 to 6 of the plan below are written on
  `feature/one-editing-mode`; what is left is under the steps. Design: the cursor's line shows
  all its Markdown marks, muted, and every other line looks finished (the two designs not chosen revealed only the
  element under the cursor, or the whole block). The raw Markdown is a "Source" action that takes over today's
  Edit/Preview shortcut.
  **Architecture, decided by the developer: visible blocks.** One text field for the whole note lays out the whole
  note on every change and does not hold for a 2,000-line note. So the note is cut into blocks at its blank lines
  and shown in a `LazyColumn`; Preview's renderer draws every block but the cursor's, which is a `BasicTextField`
  over the note's one `TextFieldState` whose output transformation removes the text outside the block (the window).
  One text, one selection, one undo; the window is the blocks the selection touches; the field's item keeps one key.
  Measured: 6 ms per key on the long note instead of 1,380, 51 MB of heap. Rules the spike gave:
  - A block's renderer must have its height on its first frame (`rememberMarkdownState(immediate = true)`): the
    renderer's default parses later and is empty meanwhile, so the list composes every block of the note.
  - Callouts, code blocks, images, embeds and query blocks are drawn by the renderer and show their Markdown while
    the cursor is in them: no editor of their own. Tables get an editor by cells (step 5, asked for by the developer
    on 2026-11-09); until that step they show their Markdown like the rest.
  - "Source" is the window over the whole note, which is today's editor.
  One PR from `main`, one commit per step:
  1. The spikes (done).
  2. The blocks (done): the pure cut of a note into blocks and the window (`NoteBlocks`, `BlockItems`), with
     tests; the lazy list in place of the scrolled text field in Edit mode and in Preview (`EditorList`), with the
     header, the properties and the toolbar (sticky) as its first items; a click on a block puts the cursor there
     (`EditorPageState.click`); arrows, Backspace and Delete (`EditorKeys`), drag (`EditorDrag`) and Shift+click
     cross blocks; the outline, each tab's scroll position and Find's scroll read the list (`EditorListEffects`);
     a click on a task's box in a drawn block checks it. The Edit/Preview control stays.
  3. Find and embeds outside the text field (done): Find marks its matches in the drawn blocks (`TextMarks`,
     painted behind the renderer's texts; `rememberFindMarks`), and the embedded files and query blocks of the
     cursor's block are drawn under the field (`WindowEmbeds`).
  4. Marks hidden except on the cursor's line (done): the window's output transformation also hides the marks
     of the lines the cursor is not on (`ShownText`, built by `ShownTextBuilder` from the highlighter's spans; it
     maps offsets both ways for the keys, the drag and the decorations), a list's `-` shows as a bullet, and no
     line shows its marks while the field has no focus. Struck and highlighted text (`~~`, `==`) got their kinds.
     "Source" (`EditorState.isSourceMode`, the toolbar's last button but Find) is the window over the whole note
     with every mark shown: one text field again, so a long note is as slow there as the editor was before.
  5. The table editor by cells (done; design chosen by the developer on 2026-11-10): a block that is one table
     (`TableText`: every line a row between pipes with the header's number of cells) stays drawn while the cursor
     is in it, and the note's text field is laid over the cursor's cell, showing that cell's range of the text
     only (`EditorPageState.cell` and `fieldRange`, `EditorWindowItem`, `CellPlace`). Tab, Enter and the arrows
     move between cells and out of the table (`CellKeys`), a pipe or a line break typed in a cell cannot break the
     row (`CellInput`), and a bar above the table (`TableBar`), also on the right click, inserts a row above or
     below and a column left or right, aligns the column and deletes the row or the column (`TableEditing`,
     `EditorIntent.OnTableEdit`). Drawn tables line their columns up as the delimiter row says
     (`NotekeaMarkdownTable`). Known limits:
     - A table that is not strict (rows of different lengths, no outer pipes, indented, a wiki-link alias with a
       bare pipe, an embed in a cell) shows as written while the cursor is in it, as before.
     - An action on the structure writes the whole table again with one space around each cell.
     - A line format (heading, list) or a paste of several lines with the cursor in a cell can break the table;
       undo brings it back. Find's marks are not drawn in tables.
     - The cell's field shows the cell as written, left-aligned; a click lands on the exact character only in a
       left-aligned cell. A selection that leaves the cell (Shift+arrows, a drag) shows the table as written.
     - A right click on the cell being edited opens the text's menu, not the table's; on a table the cursor is not
       in, it only puts the cursor in the cell.
     - The room for the bar stays above every table in Edit, so nothing moves when the cursor comes in. A note
       that starts with a table gets text above it only in Source.
     - The table is parsed again on every key typed in a cell.
  6. Edit and Preview are gone (done): `EditorState.isReading`, its preference, the tabs and `OnReadModeToggle`
     went; `Mod+E` (`toggleSourceShortcut`) and the toolbar's button turn Source on and off, which a note forgets
     when it closes. `ReadingView` stays: it draws the blocks and the embedded notes. The memory run scrolls the
     long note as it reads and in Source (`docs/performance.md`, "Post-MVP — One editing mode": 37 MB for the long
     note, against 170 in Edit and 170 more in Preview). The Auto-Test cases that went to Preview put the cursor
     at the note's start instead (`cursorToNoteStart`), since the cursor's block shows as written; a text of the
     note is always in the field's semantics, so a case cannot wait for Markdown to "go away": it looks for what
     is drawn. Cases 1.5-08, 1.5-10, 1.5-12 and 1.9-04 were rewritten, 1.5-14 and 1.5-15 (tables) are new.
     Known limit: a link, a tag or a callout's title in the cursor's own block is text, not a click target.
     From the developer's smoke (2026-11-10): with the cursor under its block's text, past a blank line, the block
     is drawn again and the field holds only the lines under it (`EditorPageState.underStart`, `WindowBlock`),
     which is also how the lines under a table are written; an embedded file or a divider put in by the toolbar
     leaves the cursor there (`MarkdownBlocks.edit`, `isCursorUnder`), so the picture shows at once; an embed's
     line never hides its marks (`ShownTextBuilder`); a task's box shows a hand; and the table bar's inserts have
     icons that say the side (`PanelTop` and the like).
  7. The toolbar (done; of three options the developer chose B on 2026-11-10, then C, without the capsule): the
     groups start at the left, on the page (`NotekeaToolbarGroups`), Source and Find stay at the right end, a
     button takes the theme's color under the pointer and is marked while the cursor is in its format (`ActiveFormats`, read from the cursor's line alone, so a line of a code block is read as text;
     `EditorPageState.activeFormats`; `NotekeaIconButton.isMarked`). `ToolbarFit`'s widths no longer count the tabs.
  8. The tree's icons (done): the note `Home.md` at the vault's root has a house and the notes of the templates'
     folder (the vault's Obsidian setting, `Templates` without it) the template icon in their folder's color
     (`NoteLooks.iconOf`, `VaultTreeState.templatesFolder`); mentions and related notes use the same icons.
  Also decided on 2026-11-10: "Source" is a button at the end of the formatting toolbar, marked while it is on
  (Notekea has no palette of commands, only the note switcher, so the button and the shortcut are its two ways
  in); the editor's colours are the "accents" option (only links, tags and code take
  colour, headings keep the text's colour); Home and Templates get their icons in the tree, in a commit of their
  own in this PR. `isBasicTextFieldStyledTextEnabled` stays on: the window keeps the styled text small.
  What steps 2 and 3 leave, to settle in the later steps or to keep as known limits:
  - The window's text field holds the note's whole text in its semantics (`EditorWindow`), so a screen reader and
    the Auto-Test's verbs read and select the note as one text.
  - The lazy list already keeps what is brought into view below its sticky toolbar: `EditorBringIntoViewSpec`
    must not add the toolbar's height again (it did, and the outline marked the heading before the chosen one;
    `EditorOutlineRevealTest`).
  - A click on a drawn block lands at the same share of the block's height in its text, since a drawn block is
    taller than its lines in the field.
  - Test Buddy's `scrollTo` and `clickWords` look for the node that draws a text, and scroll lazy lists to it: the
    window's field says the whole note but draws only its blocks.
  - Test Buddy's gestures are `sendClick`, `sendMouse` and `sendKeys`, never Compose's `performClick` and the like, which
    lay the window out on the test's thread while the app writes on its own (`UiArchitectureTest` checks it).
  - Auto-Test case 1.15-05: an embed shows its frame, also with the cursor on it (2026-12-18).
  - A list cannot be scrolled while it measures: what follows state the list writes waits a frame first
    (`showCursor` in `EditorListEffects`).
  - A drawn block keeps the height of the blank lines that end it, so the page does not move when the window does;
    Preview is a little looser than it was.
  - While several blocks are selected, their embedded files and query tables show under the whole selection, not
    under their own lines.
  - Find's marks in a drawn block are searched in the drawn text, which has no Markdown marks, and are painted when
    the block is drawn: tables, code blocks and callout titles take no mark (the renderer draws them without the
    hook), and a match the marks of the note's text split shows marked though Find does not count it. The match
    Find is on is always exact: its block is the text field.
  - A reference-style link whose definition is in another block does not resolve in a drawn block.
  - A note with no blank line and no heading is one block: it is laid out whole, as before.
  - `Mod+A` makes the window the whole note. Page Up and Page Down stay inside the window, an arrow that crosses to
    another block loses its column, a selection dragged past the page's edge does not scroll it, and a click on a
    drawn block puts the cursor near the click, not always on the exact character (the drawn text has no marks).
  - Preview selects text one block at a time.
