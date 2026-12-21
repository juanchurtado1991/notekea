# Code review of the chat feature (2026-12-01)

The whole chat feature (`app/src/commonMain/kotlin/app/notekea/chat`, about 22,000 lines) read by six reviewers, one
an area, each finding with a concrete input that goes wrong. Not yet verified one by one, nor fixed: a finding is a
candidate until its test fails without the fix. Paths are under `app/src/commonMain/kotlin/app/notekea/chat/`. The
PR's own review, the same day, is fixed in `28a594d3`.

## Changes to notes (data written wrong)

1. `domain/loop/ProposalReview.kt:162-166, 229`: `dropped` holds `noteNamed(...)`, null for a note not yet in the
   vault; one new note marked "no" drops every new note, those marked "yes" too. "Create Trip ideas and Packing
   list, tag Lisbon": N1 no, N2 yes → both notes leave the card.
2. `domain/plan/TaskMatch.kt:61-71` (via `LineEdit.changed`, `VaultActionFinder.completeTask`): at Do it, the "held"
   fallback (a line whose text the card's contains) ticks or rewrites a line the card never showed when the note
   changed meanwhile: "Pay rent and utilities" ticked by hand → Do it ticks "Pay rent".
3. `domain/plan/LineMatch.kt:33-41`: lines that differ only in their task box count as one; the first wins.
   "- [x] Call mom" and "- [ ] Call mom": changing the open one rewrites the done one.
4. `domain/loop/TurnEnd.kt:114`: a turn that ends through `unread()` (steps out, time limit, `mustStop`) sends its
   changes to the card without `ProposalReview`.
5. `domain/plan/ComposeNotesUseCase.kt:230-251`: the index note `folder/<folder>.md` is not de-duplicated against the
   parts' titles: a part titled as the folder collides, `Exists`, and the plan rolls back every time.
6. `domain/plan/Placeholders.kt:9-16`: real text in brackets ("Launch date (TBD)") is taken for a placeholder; the
   note can never be written (`NotBacked`). A word list, against "No patches"; so is `PropertyPassages.kt:16-20`.
7. `domain/agent/Remembering.kt:21-23`: the fallback `nameWithoutExtension in chosen` remembers the first of two
   notes that share a name: the wrong one is written to the memory, and later turns change it.

## The loop's turn

8. `domain/loop/WebChecks.kt:101-112` against `153-170`: the check that asks the person's country holds `ask_user`
   as "never searched", so the country is never asked and the search runs with none (the Costa Rica bug again).
9. `domain/loop/WebChecks.kt:66-97`: `ownNoteSearched` reads the task, not the query: "find my weekly review and
   search the web for courses" refuses every web search of the turn, up to the step and time limits.
10. `domain/loop/WebAsked.kt:150-155` (with `Toolsets.kt:175`, `WebChecks.kt:153-170`): "online", "research…"
    anywhere give a writing task the web tools; its `propose` is held as "never searched". A word list.
11. `domain/loop/RouteWords.kt:125, 131`: "in a note" turns a question into WRITE, which has no `answer` tool.
    A word list keyed to one run.
12. `domain/loop/TurnEnd.kt:64-67, 214-220`: `CLAIMED` verbs ("set", "cre[ée]", which matches "cree") replace a
    right answer after a refused change. A word list.
13. `domain/loop/UnreadConclusion.kt:144-153`: `isQuoted` compiles a regex a line for every unread note before the
    cheap `namedAt` filter: about 800k regexes a call on a 2,000-note vault.
14. Lower: `Toolsets.kt:153, 187` with `StepRecall.kt:263` (ORGANIZE is 25 tools, RecallTool makes 26);
    `AnswerFigures.kt:137` duplicates `FigureValues`; `RunTurnUseCase.kt:357` tells "could not be read" after an
    `LlmException`, and a first failure makes a later stop `Failed`.

## The frame

15. `domain/loop/TaskFramer.kt:83` (with `FrameGroups.kt:160`): the words that tell a new thing's note apart are
    folded to lower case and re-parsed by `FrameWords.of`, which drops three-letter names and initials ("Tom from
    IBM" asks which Tom).
16. `domain/loop/TaskFramer.kt:35-40` with `TaskFrame.kt:90`: SEVERAL with `picks: []` gives "The task means each of:
    ." as a settled frame.
17. `domain/loop/FrameGroups.kt:190-191`: in a flat vault every pair of notes shares the parent ROOT, so a person and
    a meeting are rivals, against the KDoc.
18. `domain/loop/NoteEntries.kt:61, 83-84`: an empty table row (`|  |  |`) counts as a header rule and drops the row
    above it.
19. `domain/loop/ToldEntries.kt:45-50`: times with letters ("5pm", "10am") pass as codes, against the KDoc, and
    settle on the entry that already holds the new value.
20. `domain/loop/FrameWords.kt:119-141`: a second, partial accent table beside `TextFolder.fold` ("Zoë" is not
    "Zoe"); GUIDELINES §5, "Do not duplicate logic".
21. `domain/loop/ToldEntries.kt:66-67`: "the one task box not ticked" applies whatever the task asks: "untick the
    translation task" settles on the one already unticked.
22. `domain/loop/FrameCandidates.kt:118-129`: per turn, a sort whose selector re-runs a regex, a list `contains` over
    every markdown path, `NoteEntries.of` twice a candidate; the namesake comment does not match the code.

## Tools, prompts, language

23. `domain/prompt/AnswerPrompt.kt:23-30, 42-47`: the not found phrasings blank a partial answer the answer prompt
    asks for ("The notes do not give the price, but Garden budget lists $120"). The yes or no question of `47bea676`
    decides before the answer; this check on the written text still runs in `AgentEntrySteps.finished`.
24. `domain/tool/change/ChangeMisuse.kt:270-289, 335`: "Add pay the property tax to Finances" refuses every add_task
    ("property", "tag" read as another change). A word list.
25. `domain/tool/lookup/SearchTool.kt:63-69, 107-109`: "every note that writes cat" matches "location", "category";
    no accent folding.
26. `domain/tool/app/WrittenFigures.kt:131-141, 149` and `CountTool.kt:140`: "1,234.56" is dropped; 10.1 + 20.2 is
    "30.299999999999997". `FigureValues` and `Arithmetic.written` already do both.
27. `domain/tool/app/DatePhrases.kt:50-56, 85-99`: "el viernes por la mañana" is tomorrow.
28. `domain/tool/app/CountTool.kt:51-64`: "completed tasks" counts every task.
29. `domain/language/SpokenLanguage.kt:135, 148-159`: "which of my notes are in Spanish?" is answered in Spanish.
30. `domain/language/ReplyLanguage.kt:33-66` against `SpokenLanguage.kt`: two detectors decide one turn ("necesito
    recetas": the reply in Spanish, the app's lines in English).
31. Lower: `tool/lookup/ReadTool.kt:51-72` repeats `reading/NoteOpener.open`; `tool/app/TallyTool.kt:95` checks
    against every note's text; `conversation/TurnRecord.kt:242` writes "It was not done: null.".

## Plans and answers

32. `domain/plan/UrlsNamed.kt:10, 15`: a URL ending in ")" is cut ("Kotlin_(programming_language").
33. `domain/plan/NotesWriter.kt:142, 155`: a long source is digested only to `MAX_PARTS / sources` parts, silently,
    against the KDoc ("read to its end"); `tokensOf(sources)` counted twice.
34. `domain/answer/SumsChecked.kt:19-20`: "2 × 3 + 4 = 10" is rewritten to 7, a range "3-5" taken for a subtraction;
    and it runs only on a stopped answer (`StoppedEntry.kt:8`).

## The chat's state

35. `presentation/viewmodel/ChatViewModel.kt:445-451`: any throwable of the turn's job, after the turn ended too,
    marks the model FAILED and hides the chat until it is reopened.
36. `presentation/viewmodel/ChatSiteSearch.kt:38-43, 104-111`: Clip on an older entry runs beside a new question;
    `answer` loses the clip's job; Stop and Clear miss it, and it writes to the vault after the chat is cleared.
37. `presentation/viewmodel/ChatViewModel.kt:331-343`: Retry with scope Note asks the note open now, under the old
    note's name.
38. `presentation/viewmodel/ChatViewModel.kt:302-307`: options and follow-ups ask the whole vault, losing the scope.
39. `presentation/viewmodel/SectionRequest.kt:17-23`: English text becomes the person's message and the turn's
    language ("clip only https://…" in a Spanish chat).
40. `presentation/viewmodel/ChatSiteSearch.kt:113-136, 141-157`: a clip that fails offline shows "not found", with no
    error and no retry.
41. `presentation/viewmodel/ChatViewModel.kt:305`: the "…" check of help answers applies to every offered request.
42. `presentation/viewmodel/ChatViewModel.kt:367, 376-379`: every answer saved twice, the writes unordered.

## The chat's views

43. `presentation/view/ChatFollowing.kt:46-64`: following scrolls during the person's scroll; the cancellation ends
    the effect and the chat never follows again until it is reopened.
44. `presentation/view/ChatMemoryStep.kt:75`: "Forget" exists only on mouse hover: none by touch, keyboard or screen
    reader.
45. `presentation/view/ChatMessages.kt:92-110` with `ChatPanel.kt:103`: the entries read in the screen and passed
    into the lazy builder: every token recomposes the panel and every visible item (compose-ui rule 2).
46. `presentation/view/ChatAskedOptions.kt:40`: the "remember this" tick in plain `remember` in a lazy item: lost on
    scroll, kept after the answer (a second click saves a second line).
47. `presentation/view/ChatSources.kt:62, 72`: a clickable row holding a clickable chip with the same action: two tab
    stops and two buttons for one source.
48. Lower: `ChatMessages.kt:120-127` rises again after scrolling back; leaves take `onIntent` (`ChatActionView.kt:75`,
    `ChatNotFound.kt:43`, `ChatMessages.kt:117, 172, 214`), compose-ui rule 1; unused imports in `ChatMessages.kt`,
    `ChatActionCard.kt`, `ChatActionView.kt`, `ChatFoundSources.kt` (AGENTS.md, no dead code).

## Where each stands

All fixed the same day, each with a test that failed before it, except where said. Marked *loop*: it changes what the
model is shown or what the loop decides, measured on the pool with the others (`docs/history.md`, "Loop-frame plan").

| # | Commit | Note |
|---|---|---|
| 1 | `bcda351d` | *loop* |
| 2, 3 | `2a23d2bf` | *loop*: the card now shows the note's own open task, so Do it needs no fallback |
| 4, 12, 14 (failures) | `b937c92e` | *loop*: the `CLAIMED` verb list is gone |
| 5 | `8d71e580` | |
| 6 | `a9452e63`, `f3c0534c` | *loop*: no word lists; the stop words of `PropertyPassages` (`COMMON`) stay |
| 7 | `9ecf1f77` | |
| 8, 9, 10, 11 | `9b878bd5` | *loop*: the router says whether a request asks for the web; `RouteWords` and `WebAsked.RESEARCH` are gone |
| 13 | `9ac28c40` | a timing test, 2,000 notes |
| 14 (tools) | `2c464ea2` | |
| 14 (figures) | `aa23c0e5` | refactor |
| 15–22 | `d9121078` … `5b2fac44` | *loop*; one frame snapshot line changed: the two Toms are open, as their exam expects |
| 23 | `97d3fea0` | |
| 24 | `eba4a84a` | *loop*; partly: a task the request adds word for word is added; the other change words stay for other calls |
| 25, 26, 28 | `2bc865a3`, `4f34e573` | *loop* |
| 27 | `275facaa` | *loop* |
| 29, 30 | `69bc3175`, `265fa350` | *loop*; "¿me lo dices en inglés?" is still answered in Spanish |
| 31 | `02203eea`, `d2a31a0c`, `088e5f86` | |
| 32 | `967003a1` | |
| 33 | `a9452e63` | *loop* |
| 34 | `793e5a42` | *loop*: now also on the loop's written answer |
| 35 | `cfb43e6f` | |
| 36, 40 | `0cba244e`, `b1133367` | |
| 37, 38, 39, 41 | `c7bbac99` | *loop* (37–39) |
| 42 | `5517d43d` | |
| 43, 44, 46, 47 | `6f1197e4`, `84d79f96`, `0c028924`, `f55b9aa7` | |
| 45 | `e7de6a54` | no test: the header and field take only their own state |
| 48 | `8bf47c8e` | "leaves take `onIntent`" was wrong: `AGENTS.md` decides leaves take it |
