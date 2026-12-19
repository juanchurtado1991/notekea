# Chat code review, 2026-12-19

Main at `34927ebe2`. Read-only review of `app/src/commonMain/kotlin/app/notekea/chat/` (398 files, about 34,000
lines) and of `shell/presentation/follow/`. The review split it in four parts: the turn loop, the tools and plans,
the presentation, and the architecture. Each finding below was traced through its callers. Those marked "checked"
were also read again by hand afterwards. Nothing was changed.

## 1. Bugs

Paths are relative to `app/src/commonMain/kotlin/app/notekea/`.

### Notes changed or written other than asked

| # | Where | What goes wrong | Severity |
|---|---|---|---|
| T1 | `chat/domain/plan/TaskMatch.kt:88` | Lines are matched by substring: "tea" matches "- Steak", "rent" matches "Current balance", "call" matches "Recall invoice". So a strike, change_line or complete_task card can target a line the person never named. Checked. | high |
| T2 | `chat/domain/tool/change/PointedNote.kt:120` | `isPointed` takes any name word of 2+ letters as a substring of the task. "To Do", "My Ideas" and "Home" count as named in almost any task, which lets rewrite_note and append reach notes nobody named. Checked. | high |
| T3 | `chat/domain/plan/VaultNames.kt:297,342` | A name shared by two notes or folders resolves to the first one when there is no frame, and no question is asked. | medium |
| T4 | `chat/domain/plan/ComposeNotesUseCase.kt:93,421` | `cleaned()` runs on pasted text too: it drops every `# ` line (H1 headings, and comments inside code fences) and unlinks `[[links]]` to notes that do not exist yet. The tool promises "kept as written". | medium |
| L2 | `chat/domain/agent/GroundedSteps.kt:26` | A create_note carrying pasted text becomes write_from_notes as soon as the turn read any note, with no `PastedText` guard like `ProposalCheck.isWrittenBlind` has. The card then proposes a note the model wrote instead of the person's text. Plausible. | medium |
| T5 | `chat/domain/tool/change/ChangeChecks.kt:194` | Over the trash limit, `work.drop` also drops every other change to those notes (set_property, append, move), and the model is told only of the trash. | medium |
| L3 | `chat/domain/loop/RunTurnUseCase.kt:314` | A turn that ends on the web source picker, on `HandTool` or on a successful `show` drops the changes already added. Nothing says they were lost. Checked. | medium |

### Turns that fail and say the wrong thing

| # | Where | What goes wrong | Severity |
|---|---|---|---|
| P1 | `chat/presentation/viewmodel/ChatModelCheck.kt:30` | Any `EngineFailed` during a turn, such as a prompt longer than the context after a big paste, sets the model to FAILED. The panel then hides the whole chat behind "Choose a model" until it is reopened. Checked. | high |
| P2 | `chat/presentation/viewmodel/ChatAnswering.kt:59` | A follow-up marks the earlier card REPLACED, and the mark is only undone when the turn returns normally. Stop or an exception leaves that card as "Replaced" with no Do it, saved as CANCELLED. Checked. | medium |
| P3 | `chat/presentation/viewmodel/ChatViewModel.kt:268` | `OnFollowUp` always acts on the newest entry. Options, "Search the web" and "Save as new note" under older turns are therefore answered with the newest turn's question, scope and place. `OnAnswerSave` already passes the entry id. Checked. | medium |
| L1 | `chat/domain/agent/AgentFinalAnswer.kt:59` with `loop/end/TurnEnd.kt:114` | A model failure while writing the final answer returns an empty answer. That reads as "the notes don't hold it", and the web is offered instead of an error. | medium |
| P4 | `chat/presentation/view/ChatWebSave.kt:41`, `ChatAskedOptions.kt:52` | The save offer is closed, and stored as closed, even when the save was dropped because a newer turn was answering. | medium |
| L5 | `chat/domain/sources/AnswerFromPagesUseCase.kt:20` | It never catches `LlmException`, so a model failure after clipping is shown as "the pages don't say". | low |
| P5 | `chat/presentation/viewmodel/ChatSiteSearch.kt:131` | A stopped clip clears its pages, and the turn has no Retry or site offer afterwards. | low |
| P6 | `chat/presentation/viewmodel/ChatViewModel.kt:447` | If `siteSearch.offer` throws, `keeping.save()` is skipped, so the answer can be missing from history. | low |

### Loop budget and smaller ones

| # | Where | What goes wrong | Severity |
|---|---|---|---|
| L4 | `chat/domain/loop/RunTurnUseCase.kt:290,298` | Held calls and failed `show` calls never reach `MadeCalls.record`. A model stuck on them uses all 30 steps or 10 minutes. The `show` errors don't start with "(", so they also count as found results. | medium |
| L7 | `chat/domain/loop/route/TurnRouter.kt:124` | A failed router call gives `NONE`, which withholds nothing, so an ASK turn is offered every skill tool. | low |
| L6 | `chat/domain/answer/DescribeVaultUseCase.kt:55` | `coerceAtLeast(MAX_TOKENS)` can set the reply budget past the room the prompt leaves. | low |
| T6 | `chat/domain/tool/change/ChangeChecks.kt:212` | The existence check for write_note looks at the root. The note is written beside its sources, so Do it fails with Exists, possibly after earlier steps of the card were applied. | low |
| T7 | `chat/domain/plan/VaultNames.kt:423` | A rename registers `"$title.md"` raw ("Ideas.md" becomes `Ideas.md.md`). Characters the writer rejects only fail at Do it, reported as `UnknownNote`. | low |
| T8 | `chat/domain/tool/change/ChangeChecks.kt:307` | Two appends to one note that begin with the same line count as a correction, so the first append is lost. | low |
| T10 | `chat/domain/plan/ActionContext.kt:41` | The local `charts` shadows the property, so the vault's charts never reach the model and the last answer's charts are listed twice. Checked. | low |
| T11 | `chat/domain/plan/ListedLine.kt:106` | `toInt()` on a list number with 10+ digits throws while an append is composed. | low |
| P7 | `chat/presentation/viewmodel/ChatKeeping.kt:93` | `compactIfIdle` does not set `compaction`, so two compactions can run at once and the Compacting flag clears early. | low |

Sound on review: the apply side (`NoteWriter`, `EntryMoves`, `OkioNoteFileOperations`) refuses taken names and stale
rewrites. Lazy-list keys, Do it and Undo double-click guards, per-vault ViewModel stores, and per-turn state with no
leak between turns are also sound.

## 2. Architecture

The core is in reasonable shape: one loop (`RunTurnUseCase`), one tool registry, one rule registry with a clash
check. The weight is around it.

- **Model-question boilerplate in 16 files.** Each has its own `ReplyText.of`, schema, `catch LlmException` and
  parse. `HeldReader` parses with a regex instead of `ModelJson`, and the "words copied" check exists twice. Checked.
- **One decision made in several places.**
  - The work kind is set by the router and adjusted in four more spots (`isAnswered`, `isOffGuide`, `NamedInTalk`,
    router web/help).
  - "Private person" is asked up to three times. "When" is read twice.
  - Which tools are offered is decided in six places.
  - Three model reviews check that a change hits the right notes: `OtherTargets`, `ConditionMembers` and
    `ProposalReview`.
- **Holds outside the registry.** `ChatRules` says it holds every rule, but `UnreadConclusion` and `UnansweredPages`
  run before it. About 20 refusal classes live in `tool/change`, plus the `WebChecks`, `ProposalCheck` and
  `LinkCheck` families.
- **A transcript of strings.** `TurnState.found` is a `MutableList<String>`, and kinds are told apart by text
  prefixes; this already caused a bug on 2026-11-17. `TurnState` has 32 fields, and `TurnSetup.contextOf` takes 20
  parameters.
- **Pass-throughs.**
  - `ChatLoop` holds three preference reads and `runTurn`. Checked.
  - `ChatAgent` forwards three router questions through a public `router` on the use case.
  - The own/looked note filtering is duplicated in `ChatAgent.takeOver` and `RunTurnUseCase.started`.
  - `ModelWordsReader` is made twice per turn (`RunTurnUseCase.kt:118,205`). Checked.
- **Names from retired engines.**
  - `domain/plan`, 55 files, now holds the action model, validation, writing and clipping.
  - `domain/agent` holds answer writing and proposal grounding.
  - Prompts sit in six packages.
  - Three different things are called "context".
- **Language-bound lists and one-case rules** that remain:
  - `AnswerLinks.EMPTY_WORDS`
  - `FrameWords.NOTE_WORDS`
  - "this note"/"esta nota" in `VaultNames`
  - `PageSources`
  - `NamedInTalk`'s digit rule
  - `TurnRouter.isAnswered`
- **Cost per turn, by code path.** About 7 model calls for a change and about 9 for a question, plus up to 3 with
  history. The final answer is written twice: once as the `answer` tool's text, then again by `FoundAnswerPrompt`.

### Target layout

```
chat/domain/
  turn/        RunTurnUseCase = TurnStart -> StepLoop -> TurnFinish
  understand/  request reading, routing, follow-ups -> one Understanding, each field decided once
  frame/       as now, out of loop/
  loop/        step loop, LoopPrompt, OfferedTools, budget, typed Transcript
  guards/      ChatRules with every hold in one ordered list
  finish/      answer writing, proposal grounding, sources, web offer
  tools/       as now; each change tool's refusals in one ordered list
  actions/     ActionStep/Kind/Field, VaultNames, ActionCheck
  writing/     NotesWriter, ComposeNotes, NoteRewriter, clip
  model/       ModelQuestion (ask -> fields), ModelJson, copied-words check
  replies/     Converse, Help, Overview
```

### Steps

Steps 1–8 keep the model's input byte-identical. `ReplyCache` keys each reply by model, messages and options, so a
replay that asks the model nothing proves the prompts did not change. No GPU is needed.

| # | Step | Risk |
|---|---|---|
| 1 | Replay-only mode for `ReplyCache` (a miss fails), recorded once on main | none |
| 2 | Package moves and renames only | identical |
| 3 | Drop `ChatLoop` and the forwards; filter notes once; one `ModelWordsReader` per turn | identical |
| 4 | One `ModelQuestion` for the 16 copies; one copied-words check | identical prompts; `HeldReader` parsing may differ on bad JSON |
| 5 | Typed transcript rendered to today's exact strings | identical if byte-equal |
| 6 | One `Understanding` with a fixed order for kind, web and private | identical if the order is kept |
| 7 | `UnreadConclusion` and `UnansweredPages` into `ChatRules`; each change tool's refusals in one list | identical if the order is kept |
| 8 | Split `RunTurnUseCase` and `ChatViewModel`; dated history comments to docs | identical |
| 9 | Behaviour changes, each with a GPU exam: merge the three target reviews, one "when" read, fold `isAboutPerson`, replace the word lists, write the answer once | changes output |

## Outcome (2026-12-19, `fix/chat-review-1219`)

- Fixed: T1–T7, T10, T11, L1–L7, P2–P7, each in its own commit with a regression test.
- Not fixed: P1 (the existing `ChatViewModelTest` expects FAILED after EngineFailed: the developer decides) and T8
  (a deliberate rule: `RewrittenAppendTest` treats that rewrite as a correction).
- Steps 1–4 and 6–8 done; step 5 skipped (the transcript's two prefix rules, `isResult` and `AnswerFigures`'s "(",
  disagree); step 6 joined only the route decision, not the six tool offers; step 8 left the dated comments (131 files)
  for a docs pass. Step 9 not started.
- Proof: replay-only run of the eight suites and both pools, asked 0, missed 0. Measured against main on the PC:
  equal on suite and both batches, pool +1.

### Second pass (same branch)

- P1 fixed: a turn that ends without a model failure sets the model back to READY, and the panel keeps the turns
  shown when the model failed, so the failed turn's Retry is reachable (`ChatModelFailedTest`, `ChatPanelTest`).
- Step 5 done: `TurnState.found` holds `Found` entries typed by `FoundOrigin`. `isResult` and the bracket check
  (`AnswerFigures`) are functions of the origin; a tool's result, a held call and a cut entry are told by their text,
  as before, so both keep their old answers, quirks included (a tool's note starting with "(" is no result; a result
  shown again counts as a bracketed loop line for figures). `FoundTest` pins it. The model sees the same texts.
- Step 6, tool offers: two pure de-duplications (`OfferedTools.leftOf` for the ending tools of a turn that must end,
  `ToolRegistry.without(names)` for withheld tools). Left as they are, as each decides at a different moment or would
  offer other tools if joined: `Toolsets.of` (the work's set and the web's tools, once a turn), `TurnSetup.toolsOf`
  (the route's withheld skills and recall), `OfferedTools.of` (each step: the only tool asked, made again, recall,
  ending), and `StepLoop.heldOf`'s last-step `ending()`, which `AnswerFigures` does not take into account (joining them
  would change what a held figure is told on the last step).
- Copied words: one `CopiedWords` with an explicit `Copy` option (the text's own characters, or folded with spaces as
  one and a slipped last word dropped); each reader keeps its results.
- Step 8 rest: `ChatAsking` out of `ChatViewModel` (send, follow-ups, Retry, a turn's failure), `ViewModelHost`
  unchanged; the dated history comments of the chat package moved to `docs/chat-history-notes.md`.

### Step 9 (same branch)

Each a commit with its tests; none adds a model call or changes a prompt.

- Private person: asked once a turn at most. The router's answer rides on the route into the turn's state, and the
  turn's end asks only when nobody did (a proposal offering the web asked again after the router's no).
- One "when": the request reader's words that name a day are kept for every message (`Asked.timed`), and
  `UnaskedDue` checks the due day against them instead of looking for month names anywhere in the request. A text
  the request gives is still asked its day only for a task due today: the two reads are of different texts, and
  reading the given text with the request would change the reader's prompt for every turn.
- Word lists: `NamedInTalk`'s digit rule is the reading's changes; `AnswerLinks.EMPTY_WORDS` and its verb list are
  "the words the turn has seen" and the loop's own call format; `PageSources`' heading words are "a list of links or
  sites under the last heading" (the heading written for a new list still follows the request's language).
- Skipped:
  - The three target reviews. `OtherTargets` runs only on a frame of one, `ConditionMembers` on a frame of every,
    so they never overlap. `ConditionMembers` and `ProposalReview` both look at an "every" change to whole notes, but
    ask different things: the first reads each note whole and adds the members left out; the second, one call for
    all, takes out notes the request does not ask to change, lists and index notes included. Where both run, the
    second is what takes out a list note the first marked as meeting the condition, so dropping either weakens a
    guard, and joining their questions changes both prompts.
  - Writing the answer once. The `answer` tool's text is the conclusion `FoundAnswerPrompt` keeps facts against; the
    second write is where every answer rule lives (the person's language, only what was found, what the notes lack,
    links only to pages read, a fact with what its row writes beside it, the length asked). The checks that exist
    (`AnswerFacts.isBacked`, names and digits) cover none of those, so using the tool's text when it passes them would
    drop guards; the paths where the checks show the tool's text is better (`isSlip`, `isShortOfNotes`) already use
    it.
  - `FrameWords.NOTE_WORDS`: the word for a note itself stops "that note" from picking "Related notes". Neither the
    capitals nor the words seen tell it from "the budget note", whose word the frame needs.
  - "this note" in `VaultNames`: taking any name that is no note's as the open note would write to the open note
    whatever the model named; dropping it leaves "this note" unknown. The loop already names the open note's path.
  - `TurnRouter.isAnswered` already decides from the model's one reading (`Asked.short`, `Asked.writes`). Letting
    the reading overrule every write would answer requests meant to be written whenever it misses a change.

