# Code review of main, 2026-12-20: duplication, architecture, simplicity

A read-only review of `main` at 66fe53b83 (after PR #272), outside the chat, which `code-review-2026-12-19.md`
covered. Four reviewers took one area each: core, ai, di and jvmMain; the editor; the shell, tree, settings, vault,
search, sync and documents; the feature areas (cards, charts, clips, connections, graph, query, suggestions, tasks
and templates). Each finding was checked against the code. Paths are relative to
`app/src/commonMain/kotlin/app/notekea/` unless they say jvmMain. Size: S (an hour), M (a day), L (several days).

## Overall

The layers are clean in every area. No feature imports another, no domain imports data, UI or the platform, every
file is within 350 lines of code, and no dead code was found. The debt is of one kind: **small rules that core
already has, or should have, written again in each feature**, and the copies now disagree. Most of the value is in
the cross-cutting items below. Fixing them first makes most per-area duplication disappear on its own.

## Bugs found on the way (fix first)

| ID | Where | What |
|---|---|---|
| B1 | `shell/data/chat/EntryMoves.kt:76` | The chat's move copies `MoveEntryUseCase` but has lost its guard: a folder can be moved into itself or its own subfolder. |
| B2 | `chat/domain/writing/ReadPage.kt:17` | `host` copies `WebHost.of` and brings back the bug fixed in review 2026-11-22: it cuts only at `/` and keeps capitals. |
| B3 | `sync/presentation/SyncSettingsViewModel.kt:103` | `isBusy = true` is never reset when `connect` throws, so Connect stays disabled. |
| B4 | `settings/presentation/memory/MemorySettingsViewModel.kt:180` | A second "Forget everything" on the same day fails, because the hand-built `.trash/Memory <date>.md` already exists. |
| B5 | `shell/data/chat/VaultActionRunner.kt:143,283` | Theme words matched by substring ("dark forest" sets the mode, not the Forest theme), and an unknown theme is reported as done. |
| B6 | `shell/data/chat/NoteWriter.kt:148,251,280` | A write skipped because the note changed meanwhile still returns Success. |
| B7 | jvmMain `core/platform/data/CommandOutput.kt:11` | Reads a command's output with no timeout; a stuck `gsettings` blocks an IO thread forever. |
| B8 | `cards/domain/ReadDeckUseCase.kt:21` | Its own deck check skips nested tags, so Study and Suggestions disagree on `#flashcards/spanish`. |
| B9 | `clips/domain/AutomaticWebUpdate.kt:45` | Counts days in UTC, not the person's local day. |
| B10 | `ai/presentation/ModelManagerViewModel.kt:70,149` | A failed Use or Delete turns the whole screen into "load failed". |
| B11 | jvmMain `chat/data/FileChatHistoryStore.kt:57` | Writes through a fixed `.partial` name with no retry; on Windows a save fails while the file is read. |
| B12 | `sync/data/SyncEngine.kt:275` | User-visible English in the data layer reaches the UI untranslated. |

## Cross-cutting (one fix removes many copies)

| ID | What | Copies | Fix | Size |
|---|---|---|---|---|
| X1 | **Markdown line grammar:** headings, list items, tasks, quotes and fences are local regexes in about 35 places (16 for headings alone), and they disagree on indentation, tabs and number length. The editor, search, cards and chat read the same line differently. | core, editor, search, shell, chat, cards, suggestions, clips | `HEADING`, `LIST_ITEM`, `TASK_LINE` and `QUOTE_PREFIX` in `MarkdownSyntax`; the editor's `ListLine` moved to core as the one list parser; `FenceTracker`/`forEachLineOutsideCode` everywhere a fence is flipped by hand. | L |
| X2 | **Links and embeds:** four parsers in the editor (`InlineMarkdown`, `ReadModeLinks`, `EmbedFinder`, `PieceText`); the "a target is a file" rule written three times; embed marks redefined six times. | editor, core | One `MarkdownPatterns` and one `EmbedTarget.isFile` in core. | M |
| X3 | **Frontmatter:** two parsers read the same YAML (`GhostFrontmatterParser` and `FrontmatterReader`), each with its own key lists; "where the frontmatter ends" is written in four more places. | tree, cards, chat, clips | Derive tags, aliases and title from `FrontmatterReader`; delete `GhostFrontmatterParser`; `NoteDocument.bodyStartLine`. | M |
| X4 | **Asking the model for JSON, null on failure:** copied 7 times outside the chat; `ModelQuestion` does it but is internal to chat. | cards, query, clips | Move `ModelQuestion` to `core.llm.domain`. | M |
| X5 | **"Write the note only if it did not change"** (`NoteRewrite` + `applyLinkUpdates`): 12 copies. | tasks, query, suggestions, graph, shell | One `NoteWrites.ifUnchanged(...)` in `core.notes.domain`. | M |
| X6 | **Splitting text into words:** 14 private `wordsOf` on `TextFolder`, each with its own regex and minimum length. | chat, core | `TextFolder.words(text, minLength)`. | M |
| X7 | **Tasks parsed twice:** the chat's `CurrentTasks` builds its own `NoteTask`, keeping dates and block ids the Tasks tab strips. The task box offset is `+3` in one place and `+2` in another. | shell, tree, editor, tasks | `NoteTaskCollector` into `core.notes.domain.tasks`; a `textStart` on `TaskMarker`; the editor's task toggle uses `TaskFinder.taskAt`. | M |
| X8 | **The chat's actions copy the tree's and editor's use cases** (rename + update links, move). | shell | Inject `RenameAndUpdateLinksUseCase` and `MoveEntryUseCase`; keep only the journal and undo. Fixes B1. | M |
| X9 | **Small path and line helpers:** parent folder (~13 times), top folder (2), hidden path (6), line start and end (`suggestions` has a second `TextLines`), two-digit padding (5), table cells (3 rules). | everywhere | `RelativePath.folder`, `.topFolder`, `.isHidden`; core `lineNumberAt`; `twoDigits()`; `TableRow.cellsOf` from the editor's version. | S each |
| X10 | **Per-vault settings stores repeat the same frame** (key prefix + hash, `withContext(io)`, lines split and joined). | graph, query, suggestions, tree, shell | `VaultSettingText` and `Settings.getLines/putLinesOrRemove` in core data. | S |
| X11 | **Settings defaults applied by every caller** (`dailyNotes(...) ?: DEFAULT` 4 times, `templates(...) ?: DEFAULT` 4 times). | tree, shell, suggestions, templates | Non-null `...OrDefault` on the reader; delete the two pass-through use cases. | S |
| X12 | **Word lists outside the chat:** `Countries`/`CountryNames`, `SourceTrust.NOT` and `MemoryCheck` in core (used only by the chat); `MODES` and `PERIODS` in `shell/data/chat`. | core, shell | Match enum values for modes and periods; move the rest to chat and replace them as `NamedInTalk` and `PageSources` were. | M |

**Outcome X12.** `Countries`/`CountryNames`, `SourceTrust` and `MemoryCheck` moved from core to the chat, unchanged,
as the only reader of each. `MODES` was already gone (B5). `PERIODS` in `shell/data/chat/VaultActionFinder.kt` stays:
matching the enum's values would drop its Spanish names for the periods, and no tool of the app fills
`ActionStep.period` today (only the jvmTest `EvalTools` asks for one), so the list could go whole once that is
confirmed; left for the chat work.

**Outcome of X4–X6 and X8–X11** (branch `fix/main-review-1220`, one commit each; the bodies list every difference
and every output that changed):

- **X4:** `ModelQuestion` is a public object in `core.llm.domain` (`outcomeOf`, `replyOf`, `jsonOf`); the chat's
  model-JSON reading (`fieldsOf`) stays in the chat, as only the chat has `ModelJson`.
- **X5:** the one copy is `ApplyLinkUpdatesUseCase.ifUnchanged`, not a new `NoteWrites`: the rule is that use case
  run on one note, so a second class would be a pass-through. `NoteWriter.rewritten` (B6) calls it.
- **X6:** `TextFolder.words(text, minLength, withDigits)`. `CardWords.of` keeps its own pattern only for
  `isDecimalWhole`, where `1.5` and `2,000` are one figure (a number reader, not a word split); `LongNote`,
  `WrittenFigures` and `CountTool` split text they do not fold, so they are not copies of this rule; `FrameWords`
  splits before folding, as it reads capitals. `MemoryCheck` was touched only for its words.
- **X8:** the chat's rename calls `RenameAndUpdateLinksUseCase`; the move already called `MoveEntryUseCase` (B1).
- **X9:** `RelativePath.folder`, `.topFolder` and `.isHidden`, core `lineNumberAt` and `lineRangeOf`, and
  `Int.twoDigits()`, the editor's `AttachmentFolder`, `KeepUnsavedTextUseCase` and `AttachmentResolver` included.
  Left: `TableRow.cellsOf`, with X1; `TableSums`' cents, which are decimals, not a date.
- **X10:** the shared frame is `VaultKeyHash.keyOf(prefix, vaultPath, suffix)` with `Settings.getLines` and
  `putLinesOrRemove`, not a `VaultSettingText` class: each store keeps its own `withContext(io)`, one line, so a
  base class would hold only the key.
- **X11:** `dailyNotesOrDefault` and `templatesOrDefault` on `VaultSettingsReader`, with the A9 items below.

## Architecture

| ID | Where | What | Fix | Size |
|---|---|---|---|---|
| A1 | `editor/presentation/sidepanel/` | The side panel belongs to the shell. Its intents exist twice (`EditorIntent.SidePanel` mirrors `WorkspaceIntent.SidePanel`), one is never sent, and an unexpected one becomes "toggle". | Move it to `shell/presentation/workspace`; delete the mirror and its translators. | M |
| A2 | `editor/presentation/viewmodel/EditorPieces.kt` | A picked note comes back as a generic `OnFormat`, and hidden flags decide who it was for. | `OnNotePicked`, `OnPickerDismissed` and one `pickerPurpose` in state. | M |
| A3 | `EditorSaving`, `EditorProperties`, `EditorNoteInfo` | ViewModel parts reach into each other (`saving.propertyEditing`, the clock through note info, dispatchers through attachment tools); `opened` and `onDisk` are public vars read in 16 places. | Each part owns what it uses; `private set`. | M |
| A4 | `ai/` | Rules about which model files to keep are in four places, including the ViewModel and the installer. | `DeleteModelUseCase` and one domain `ModelFiles`. | M |
| A5 | `suggestions/presentation/ModelLooks.kt` | Calls the model and caches answers from presentation; four classes built by hand in DI. | Move it to domain; `factoryOf`. | S |
| A6 | `query/domain/SetPropertyUseCase.kt` | A general property and tag write, with two entry points, in a feature; called from shell's data layer. | `core.notes.domain.frontmatter`; split `AddTagUseCase`. | M |
| A7 | DI | `FindRelatedNotesUseCase` bound only in connections; `VaultActionRunner` wired with 13 positional `get()`s; three HTTP clients built inside classes and never closed; the installer bound in jvm though it is common. | Bind in core; `singleOf`; named Koin clients with `onClose`; move the binding. | S each |
| A8 | Optional dependencies | `QueryViewModel`, `ClipViewModel` and `CreateNoteUseCase` take nullable dependencies only so tests can leave them out. | Required, with fakes in tests. | S |
| A9 | Pass-through use cases | `OpenNoteUseCase`, `GetWorkspaceUseCase`, `GetUiZoomUseCase`, `SaveUiZoomUseCase`, `GetTemplateSettingsUseCase`, `GetDailyNoteSettingsUseCase`. | Call the port; AGENTS: a use case only when it decides something. | S |
| A10 | Packages | `query/presentation` is flat (20 files); `TreeFilePreviews`, `ScrollMemory`, `EditorCallbacks`, `EditorHandOver` and `WindowLoading` are in the wrong home; query rules decided in a composable file. | Move files only. | S |
| A11 | `tree/presentation/viewmodel/VaultTreeViewModel.kt:184,290` | `else` branches: a new intent compiles and is silently dropped. | Sealed sub-intents and exhaustive `when`. | M |
| A12 | `vault/presentation/welcome/WelcomeViewModel.kt` | The reference screen passes four lambdas instead of the host pattern of ARCHITECTURE §4. | `WelcomeHost : ViewModelHost`. | S |
| A13 | `shell/presentation/tabs/` | Each tab repeats open-and-reveal, "note rewritten" to every editor and "is this tab shown"; `WorkspaceViewModels` exposes the raw editors beside `PaneEditors`. | Three methods on `WorkspaceViewModels`. | S–M |

**Outcome A8.** `NewNoteDefaults.preferences` and `VaultActionRunner.newNoteDefaults` are nullable the same way and
were left: they are not among the item's three, and the second is the chat's.

**Outcome A13.** `WorkspaceViewModels.editors` stays public: the window, its callbacks and the tree's followers pick
an editor by pane, which the three new methods do not cover.

**Outcome of A9** (branch `fix/main-review-1220`): `GetWorkspaceUseCase`, `GetUiZoomUseCase`, `SaveUiZoomUseCase`,
`GetTemplateSettingsUseCase` and `GetDailyNoteSettingsUseCase` are gone; their callers use the port, and the zoom's
limits moved into `SettingsUiZoomStore`. `OpenNoteUseCase` went with the editor's work.

**Outcome A6.** `SetPropertyUseCase` is in `core.notes.domain.frontmatter` with `invoke` alone, and its tag entry
point is `AddTagUseCase` beside it (reads the note's tags, writes them through `SetPropertyUseCase`); both are bound in
`coreNotesModule`. `QueryViewModel` takes `SetPropertyUseCase` from core, the chat's `VaultActionFinder` both. The
property cases of `QueryNoteWritesTest` are `SetPropertyUseCaseTest` in core, its saved-query cases `SaveQueryUseCaseTest`, and
`AddTagUseCaseTest` is new. No behaviour change.

**Outcome A10.** `ScrollMemory`, `EditorCallbacks` and the editor's hand-over moved with the editor's work. The rest:
`query/presentation` follows ARCHITECTURE's split of a large screen: `QueryContent` (the tab) and `QueryBlock` (a
note's block, the shell's entry) stay at its root; `model/` holds `QueryState`, `QueryIntent`, `QueryEffect`,
`QueryNotice`, `QueryView` and `QueryPreviewData`; `viewmodel/` `QueryViewModel`; `view/` the bar, controls, describe
field, labels, model line, rules and table; `kanban/` the board, card, drag and header. The rules' decisions (where a
new rule starts, a property's kind, the conditions a rule can take, the value kept on a condition change, when a rule
is whole, which values fit a kind) are `query.domain.QueryRuleDrafts`, tested on their own; `QueryRules` only renders.
`TreeFilePreviews` is used only by the shell's `WorkspaceViewModel`, so it is in `shell.presentation.workspace`;
`WindowLoading` and `LocalWindowLoading` are written by the shell's `VaultClips` and read by its `OnboardingHost`
only, so they are in `shell.presentation.follow` (what follows what: the welcome follows the vault's first scan).
No behaviour change.

## Simplicity

| ID | Where | What | Fix | Size |
|---|---|---|---|---|
| S1 | `editor/.../EditorFiles.kt` | About six jobs (embeds, paste, drop, YouTube, video compression, files). | An `EditorVideos` part. | M |
| S2 | `editor/.../EditorPageState` | About 15 interlocking `derivedStateOf`s decide one thing: what the field is over. | One sealed `FieldMode`. | M–L |
| S3 | `editor/.../EditorContent.kt:112`, `EditorList.kt:176` | A new lambda every recomposition and the whole state passed to the toolbar and header: both recompose after every keystroke. | `remember` the lambda; pass slices. | S |
| S4 | Editor keystroke work | Three debounces with their own jobs; the whole note copied on every keystroke. | One debounced flow feeding the three. | M |
| S5 | Editor text helpers | `textAt`, replace-if-unchanged, selected text and applying a `TextEdit` copied across parts; the "focus after some frames" loop three times; removing a card two ways. | Helpers on `EditorTextEdits`; `requestFocusWhenLaidOut`; one `OnCardRemove`. | S |
| S6 | `charts/presentation/ChartsViewModel.kt` | Four jobs; and chart names refused by two different rules (here and in the editor). | `ChartFiles` and `ChartEditing` parts; one `ChartName.refusal`. | M |
| S7 | `clips/` | URLs normalised in two places with the same rules in a different order; free names rebuilt in the ViewModel and numbered differently from core. | One `PageAddress.keyOf`; `createUnderFreeName` in a domain use case. | S–M |
| S8 | `cards/` | Words, links, "name: value" and yes/no each parsed two or three ways; `StudiedText.of` near 60 lines with parallel lists; a shadowed parameter. | One `CardPatterns`; small records; rename. | M |
| S9 | jvmMain `LlamaLlmEngine`, `LlamaTextEmbedder` | The same model lifecycle twice; a three-state `tokensOf`; an orphan KDoc; the file near the cap. | `IdleNativeModel<T>`; `withModels` and `withRoom`; `LlamaParameters`. | M |
| S10 | Names | Two `CardWords`, two `StudyDeck`; midnight maths copied in Tasks and Suggestions; history comments with dates in the editor (14). | Rename; `LocalCalendar.untilNextMidnight`; history to docs. | S |

**Outcome S8.** The "name: value" rules stay two, side by side in `CardPatterns`: `NAMED_FACT` for a fact in the text
(a name of letters) and `PROPERTY` for a property's line (any name a property may have); one rule would change which
lines the cards' model is asked about. `StudiedText`'s word that "says" something (two letters or more) and
`ParallelSections`' label are other questions and stay theirs. When the grammar work (X2) joined it, `CardPatterns`'
own link rule went: the cards read links with `MarkdownPatterns.LINK`, which also takes an address with parentheses
inside and a link with no label.

**Outcome S9.** `IdleNativeModel<T>` was left: the chat engine counts the calls running side by side and reloads on a
new setup, the embedder runs one call at a time on its own thread under one lock, so one class would carry a switch
for each; and the lifecycle is only checked by the real models, which are not run now (no GPU runs until the chat
goal is done). `withModels`/`withRoom` and `LlamaParameters` are done.

**Outcome S10.** The midnight maths is `LocalMoment.untilNextMidnight`, not on `LocalCalendar`: an interface here has no
bodies nor extensions (`GUIDELINES.md` §1). Outside the editor, the dated history comments of the cards, charts, clips
and AI code moved to `docs/feature-history-notes.md`. Once the other branches of this review had landed, those of core,
shell, settings, tree, sync, query, vault, documents, graph, di and the app's own files followed them (116 comments in
98 files); the chat's and the editor's last ones went to `docs/chat-history-notes.md` and
`docs/editor-history-notes.md`. Tests and the Auto-Test cases keep theirs: they name the finding each case guards. Dates
that are examples (`CalendarDate`), names of documents (`docs/history.md`, "LLM parallel spike"), what the code still
reads (`ModelSize`'s old "large", the memory's and web sources' old folder names) or when a source was read
(`GitHubLimits`, `FfmpegTool`'s hashes) are not history and stay.

## Order proposed

1. The bugs B1–B12, each with a test that fails without it.
2. X1, X2 and X3: one Markdown grammar and one frontmatter reader. The largest source of features disagreeing.
3. X4–X11: shared helpers into core, feature by feature.
4. X12, then architecture A1–A13 and simplicity S1–S10, area by area.

Each step is checked by `check koverVerify` and, where it touches what the chat reads (X1–X3, X6, X7, X12), by a
replay of the chat suites with `NOTEKEA_REPLAY_ONLY=1`, which must ask the model nothing new.

## X1–X3, X7 and X9's table cells: done

Branch `fix/main-review-1220-grammar`. The method agreed with the developer: every copy listed, each difference
decided as drift (the editor's and CommonMark's rule wins) or a real need (a named parameter of the one copy), and
every output that changes written in its commit with a test that fails without it.

Done:

- **X1.** `MarkdownSyntax` holds `HEADING`, `LIST_ITEM`, `TASK_LINE` and `QUOTE_PREFIX` (with `LIST_MARKER_PATTERN`
  and `QUOTE_PREFIX_PATTERN`); `ListLine` moved to `core.domain.markdown` as the one list parser. The rule: a heading
  opens the line (no indent) with a space or tab after its marks; a list number has one to nine digits; the gap after
  a marker is a space or a tab; any run of quote marks may come before it. Read through it: the editor's list keys,
  toolbar (`LineStyle`, `ActiveFormats`), highlighting (`LineOpening`), marks (`ListGlyphs`), embedded blocks, the
  document viewer, `TaskFinder`, `OutlineFinder`, `PassageSnippet`, the quick switcher, `ReadingMarkdown` and
  `FenceTracker` itself. The chat's answer view (`AnswerMarkdown`) and `PieceText` read fences with `FenceTracker` /
  `FENCE_LINE` instead of flipping a flag.
- **X2.** `MarkdownPatterns` holds the wiki link, the Markdown link (one level of parentheses in its target, as
  CommonMark), their embed-only forms, inline code and the embed marks. The editor's four parsers, `TableText`,
  `MarkdownLineStripper`, the chat's answer view and draft preview and the suggestions' `FactLines` use them;
  `EmbedTarget.isFile` is the one "a target is a file" rule.
- **X3.** `FrontmatterReader.metadataOf` reads tags, aliases and title from the same `FrontmatterBlocks` as the
  properties; `GhostFrontmatterParser`, its DTOs and binding are gone. Compared on the 2010 notes (761 with a
  frontmatter) of the 54 unsealed vaults of `smoke-data`: no tag, alias or title differs.
- **X7.** `NoteTaskCollector` moved to `core.notes.data` (it keeps its place between lines, which a domain class may
  not); `TaskMarker.textStart` and `NoteTask.textStart` replace the `+3` of the Tasks tab and the `+2` of the chat's
  `CurrentTasks` (same text: the chat trimmed the extra space). The editor's toggle already uses `TaskFinder.taskAt`.
- **X9, table cells.** `TableRow.cellsOf` / `cellRanges`, the editor's rule, for `TableText` and `DocumentBlock`.
- `MarkdownGrammarTest` (Konsist) reads every production file outside core's grammar homes
  (`core.domain.markdown`, `core.notes.domain.frontmatter`, `core.notes.domain.links`) and fails where text is read
  by a Markdown token. **What it guarantees:** outside core, no regex holds a grammar token and no token is read by,
  after decoding; reads of what is no Markdown are listed under "Kept apart". Writing Markdown is free: literals,
  templates, `+`, `buildString`, prompts, previews and core's named constants used to write are never flagged.
  **What it does not:** a token computed when the app runs from unrelated data (read from a file, built in a loop) is
  not seen; nor a constant whose type takes more than two tokens (`String?` is read; `kotlin.String`, `(String)`,
  `List<String>` and a type on lines of its own are not) or a typed getter (`val SEPARATOR: String get() = "|"`, a
  getter on the next line; an untyped `val SEP get() = "|"` is read), whose value is not read; nor a declaration a
  `;` ends (`val sep = "|"; l.split(sep)` on one line); nor an initializer that is not a plain value (`x ?: "|"`,
  `if (a) "|" else ","`, `by lazy { "|" }`, `"|".also { }`), though the same forms are read given to a cut or a
  search by a pipe or to a trim by a star or a bracket (`ReadShapes`); nor such a form given to any other read or
  with any other mark (`l.startsWith(x ?: "# ")`, `l.startsWith(if (a) "# " else "> ")`, `l.split(x ?: "# ")`);
  nor, since a file's name holds its last declaration's value, a constant whose simple name another declaration in
  its file shares (same-named nested types, `Outer.Inner.SEPARATOR` beside `Outer.Nested.SEPARATOR`; a companion's
  constant and a member or local of the same name; two functions' locals of the same name): only the last is read;
  nor a named companion's constant read through its class (`Annotated.SEPARATOR` for `companion object Named`, read
  only as `Annotated.Named.SEPARATOR`), or a value an enum entry gives its constructor (`P("|")` read as `P.s`); nor a
  pattern a core function builds (`MarkdownPatterns.plainOrCode`), which is core's; nor a read
  spelled as a predicate over a line's characters other than `all { it == c }` (`all { it == '-' || it == ' ' }`,
  `all { it in "-=" }`) or as a Unicode class (`\p{Pd}`, `\p{Zs}`, `\p{Blank}`); `\s*` around a token counts as
  no blank, so `^(\w+)\s*==\s*(\w+)$` reads `x==y`. A call with no receiver is read only in an extension of
  `String`, `CharSequence` or `StringBuilder` and in a `with`, `run` or `apply` block (not in a class's own
  members, nor in a `let` whose `it` is not the subject); an `||` chain is read only as tests written side by side
  on one subject spelled the same (`l.first() == '*' || l.first() == '-'`, each in parentheses or not, `it` in a first
  char's `let` too), not split across values. It also flags what is no read: an `in` or `!in` that opens a `when`
  branch is read with the line before it as its left operand (`'x' -> "|"` then `!in "abc" -> …`; no production
  hit). A pipe given to a cut or a search (`split`, `splitToSequence`,
  `substringBefore`/`After` and their `Last`, `indexOf`, `lastIndexOf`, `contains`), and a star or a bracket given
  to a trim (`trim`, `trimStart`, `trimEnd`), are Markdown's whatever the call is on (since the eighteenth review):
  no name around the call counts, because no name can tell a note's line from other text. `"|" in line` and
  `"|" !in line` are `contains`. Every literal and every name anywhere inside an argument counts by its value,
  wherever it stands (since the twentieth review): an `if`'s or a `when`'s branch, an elvis, braces, parentheses, a
  call on it (`SEPARATOR.repeat(2)`, `s ?: "|"`, `delimiter = if (a) "|" else ","`); a trailing lambda ends a name
  as a call does (`PIPE.let { it }`), a call's trailing lambda is its argument (`trimStart { it == '*' }`), and
  `this.X` is `X`. No constant is trusted for its name (since the twenty-second review): a value's own pipe, a
  store's or an id's field separator, is kept apart by name in the list below, explicit and reviewed. How it reads (`GrammarCopies`,
  `SourceValues`, `RegexText`, `MarkdownTokens`, `ReadShapes`):
  - Values first: literals, string templates, `+`, `plus`, `Regex.escape`, `repeat`, `listOf`/`setOf`, the file's
    own constants and aliases, any production file's constants by the value read from its file (qualified, imported,
    by an import's alias, a companion's, a getter's, or a top-level one by its package: `WebClipNote.ORIGINAL` is
    `## Original text`), and a lambda's `it` as what the lambda is called on
    (`"[[".let { t.contains(it) }`, `marks.any { l.startsWith(it) }`).
  - A regex (`Regex(…)`, `Pattern.compile`, `toRegex()`, `matches(String)`) is always a reader, whatever it is used
    for, and is read as the text it matches: escapes undone (`\#`, `\x23`, `\x{23}`, `\043`, `\N{NUMBER SIGN}`,
    `\Q#\E`, `\p{Nd}` a digit), counted repeats written out (`\[{2}` is `[[`, `-{3,}` is `---`), each alternative
    of each group taken (an optional group or blank both ways: `(?:\*\*|\[)*`, `- ?\[`), a backreference as what
    its group holds (`^([-*_])(?:\s*\1){2,}`), `\A` and `\R` a line's start, a class or alternation of list markers
    one marker, any other class member by member (`[#@]` is `#` or another; `_`, `-`, `=` only in a class of no
    words), a mark's character that may be there or repeat as the mark (`^>?`, `\[?\[?` is `[[`, `^\**` is `**`).
    A setext run is read decoded where a line opens (`^[=]+$`, `^(=)+$`, `^\x3d+$`, `^=+`).
  - A token is read by when it is an argument of kotlin.text's read API (`GrammarCopies.READ` and `READ_FIRST`,
    from `Strings.kt`, `StringsJVM.kt` and `Regex.kt`: `startsWith`, `endsWith`, `remove*`, `substring*`'s
    delimiter, `indexOf*`, `contains`, `split*`, `trim*`, `replace*`'s sought text, `matchEntire`, `matchAt`,
    `find*`, `containsMatchIn`, `regionMatches` (every argument), `equals`, `contentEquals`, `compareTo`, …), the
    receiver collection of `contains`/`indexOf` (`listOf("---").contains(l)`), a side of `==`, `!=`, `in`, a `when`
    branch, or `all { it == c }` for a rule's or a setext underline's character. Two list markers or more looked for
    as a line's first character (`first()`, `[0]`, `getOrNull(0)`, `take(1)`, `substring(0, 1)`) are a marker set,
    each character of a text one (`l.first() in "-*+"`, `"-*+".contains(l[0])`, `when (l.first()) { in "-*+" -> …
    }`), and so are chars trimmed off a line's start (`l.trimStart('-', ' ')`); a set needs `*` or a blank, as `+`
    and `-` alone are a number's sign (`t.trimStart('+', '-').toIntOrNull()`). A web address's `#`
    (`url.substringBefore('#')`, the receiver named `url`, `uri`, `href` or `address`) is no tag's.
  - The tokens: `#` anywhere but a shebang's `#!`; a backtick anywhere; `>` but in `>=`, `=>`, `>>`, `->`, `-->`,
    a regex's `(?<name>` and between blanks (` > `); `~~`, `**`, `__`; `==` touching a word (`==x`, `x==`); `[[`,
    `]]`, `](`, `![`, `[!`; a box
    (`[ ]`, `[x]`, `[X]`, any one character between brackets before a blank or after a marker); `---`, `***`,
    `___`; an embed's width (`|300`); and, only where a line opens (past `^`, `(?m)`, `\n`,
    `\A`, `\R`, or at the start when the read itself is anchored: `startsWith`, `removePrefix`, `matches`,
    `matchEntire`, `==`, a `when` branch), a list marker (`-`, `*`, `+`, `\d+[.)]`) with its blank, a table's pipe
    (`'|'` alone only as a line's first character or a regex's), a whole line of `-` or `=` (`^ {0,3}-+[ \t]*$`,
    `l.trim() matches Regex("-+")`, `startsWith("===")`) and a regex's run of `=` (`^=+`). So `Regex("- (\\w+)")`,
    `Regex("\\d+\\. ")` and `t.split("* ")` read no list.
    Single `'-'`, `'*'`, `'+'` are operators, never tokens; a bare `|` is any pipe, and a cut by a pipe is found only
    when the pipe is its whole mark (`split(" | ")` is not); a trim by a predicate is found only when `{` follows the
    call's name (`trimStart() { it == '*' }` is not).
  - Its own test holds the reviews' spellings of a read, each to be found, and writes, decimals, title separators
    (`(?: - | — )`), operators (`when (op) { '+', '-' -> … }`) and loops, each to be left alone.
  - Shapes of a read: a line cut at a table's pipes (`split('|')`), trimmed of a link's brackets (`trim('[', ']')`)
    or of emphasis stars (`trim('*')`), and two list markers or more with a `*` tested in one `||` chain.


- The first pass changed, for the chat, only inputs no note is known to hold: `TaskFinder` no longer takes ten
  digits' numbers nor a form feed, vertical tab or lone carriage return around a task's marker; `OutlineFinder` and
  `PassageSnippet` no longer take `#` and one of those for a heading.
- **The chat's and the other readers' copies (2026-12-20, second pass).** The developer's call: one copy of
  everything, the chat's prompts may change, as the GPU measurement against main covers them with B2 and B5.
  `LineMarks` (core) reads what opens a line once (indent, quotes, a callout's header, a heading's marks, a list's
  marker with a task's box of any state, a table's pipe) and tells where each starts; a reader's own need is a
  question to it, never a second copy: `isSectionHeading` (a heading outside quotes, which opens a section),
  `isCheckbox` (a box Obsidian ticks), `boxStart` (the overview keeps a task's state), `blockStart` (a title of the
  model's own, a line at its start). `MarkdownPatterns` gained `LINK`, `withLinksShown`, `notesLinkedIn`,
  `destinationsIn` and `proseOf` (what is not prose blanked: the tags', the tasks' dates' and the coming dates'
  reader); `TableRow` reads an indented row and `isDelimiterRow`; `FrontmatterBlocks.closingLineOf` is the one
  frontmatter end for readers of lines (`NoteDocument` the one for texts). The cards, the frame, the prompts, the
  chat's writing and checks, the charts, the chat's writes to notes, the memory, the suggestions and the clips read
  through them, and `CurrentTasks` is built by `NoteTaskCollector` (its text is only matched, by `TaskMatch.plain`,
  which strips the same dates and marks). `MarkdownGrammarTest` keeps one named exception (below). Every change the
  model may see is in its commit's body; `FrameSnapshotTest` (recorded frames) decides as before.
- **The review of the branch, second round (2026-12-20).** The first test matched the old copies' exact spellings
  only; written per concept, it found the copies it had missed, now folded: the link finder reads `WIKI_LINK` and
  `MARKDOWN_LINK` (whose text now takes a backslash's escape, `[C\[1\]](<C[1].md>)`, as CommonMark and the app's own
  links write it) and the mention finder excludes the same links; the memory reads its bullets by
  `LineMarks.bulletText` and its sections by `headingLevel`; `OutlineFinder` drops a closing run of `#` by
  `LineMarks.withoutClosingMarks`; the clips read an article's Markdown blocks by `LineMarks` and `MARKDOWN_LINK`
  (they are Markdown: the clip's own conversion or a site's `.md`, never HTML) and an llms.txt's entries by the new
  `MarkdownPatterns.WEB_LINK`; the chat reads headings by `LineMarks` (a gist and the overview skip a line by
  `isHeadingOrTag`), callouts by `CalloutParser`, a change's frame lines by `FENCE_LINE`, `isDelimiterRow` and
  `RULE_LINE`, and web links in answers by `WEB_LINK`; the editor and the rendered list read quote marks by
  `MarkdownSyntax.QUOTE_MARKS`; the cards keep a line's own list marker. Named parameters for real differences:
  `LineMarks.of(isBoxGapNeeded = false)` reads what a model writes (`- [ ]Buy milk`), `TableRow`'s
  `isClosingPipeNeeded = false` a GFM row without its closing pipe (worked figures, a change's frame lines).
- Kept apart, with why (`MarkdownGrammarTest.KEPT_APART`, a file and a declaration each, the three separators
  their pipe alone; the test fails when one is no longer needed): `CanvasColors.of`, a canvas color `#rrggbb`;
  `WebHost.of`, a web address's fragment ends its host; `FetchTool.allowedOf`, a web address's query and fragment
  marks; `ValidateFileNameUseCase.invoke`, the characters a file's name cannot hold; `FindSectionUseCase.NOT_TEXT`,
  `.TAG` and `.SITEMAP_INDEX`, HTML elements with no article text, an HTML tag and an XML sitemap's entry; `PageVideos.IFRAME` and `.LITE`, HTML video
  elements; `SectionRanker.TITLE`, an HTML page's title; `HtmlMarkdown.headingOf`, a web page heading's permalink
  mark; `WholeLines.BREAK_TAG`, an HTML `<br>` (Markdown's hard break is `MarkdownBlocks.endsInHardBreak`);
  `OverviewPrompt.DROPPED`, HTML tags and Templater's `<% %>` dropped from the overview (Obsidian's `%%` comment is
  `MarkdownPatterns.COMMENT`, an autolink is kept as its address); `JsonFence.opened`, the model's channel tags;
  `PortalColorSchemeParser.VALUE`, a D-Bus reply `<uint32 n>`; `YouTubeLinks.WATCH`, `.PATH` and `.SHORT_PATH`, a
  YouTube address's query and fragment; `SectionLinks.BROKEN`, the characters a web address cannot hold;
  `JGitExclude.SPECIAL`, a gitignore pattern's special characters; `HtmlMarkdown.LANGUAGE`, an HTML code element's
  language class (`language-c#`); `PageCited.EMOJI_FORM`, an emoji's keycap, whose bases are a digit, `#` and `*`
  (the fifteenth review);
  `CommandSystemMotion.isReduced`, a gsettings reply `<false>`; `Suggestion.dateOf`, a suggestion's id, its fields
  joined by its own separator; `SettingsSuggestionMarksStore.snoozeOf`, a stored snooze's fields;
  `TallyTool.checkedOf`, a tally item's figure and words (the three since the twenty-second review, when no
  separator constant is trusted for its name; for these three only a read of the pipe itself is kept apart, so any
  other copy in them is still found). `FenceTracker` is core's own.
- **Fourth review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - `CardLine` strips an item's or a quote's marks from a card's question on read and keeps them on write, for every
    marker (`1.`, `2)`, `*`, `+`, `>`, a box): `1. Q::A` asks "Q", and editing it no longer writes `1. 1. Q::A`.
    One rule, `LineMarks.itemTextStart`.
  - A closed wiki link never opens a Markdown link's text: `[[Dune]](1965)` is a wiki link and words, as Obsidian
    reads it, while `[[PDF] Annual report](…)` and `[[1] Smith](…)` stay links (the fifth review).
  - Copies the third test missed, now through core: `NoteCard` (rule, query fence, embed mark), `TableText`,
    `JsonFence`, `HtmlMarkdown` (`MarkdownBlocks`: fences, query blocks, rules, embeds), `StudyDeck` (tags through
    `FrontmatterReader` and `TextTagFinder`, so `[[Decks#Flashcards]]` and a body's `- flashcards` tag no deck),
    the mention finder (`MarkdownSyntax.wordsAlone`); and those the new test found: `WebSourcesFolder` (the
    original text's heading by `LineMarks`), `QueryYaml` and `FrontmatterReader` (`YamlValues.isComment`),
    `BlockReader` (`MarkdownBlocks.isRuleChar`, `isSetextChar`, `isFenceChar`), `ShownTextBuilder`
    (`ListGlyphs.isBullet`), `LineOpening` (`MarkdownSyntax.CALLOUT_OPENING`), `ReadModeLinks` (a link's target by
    `MARKDOWN_LINK`), `EditorFiles` (`MarkdownBlocks.opensEmbed`), `RewriteKept` and `StudiedText`
    (`MarkdownPatterns.linkOr`, `linksAlone`; `LINK_PATTERN` is core's own now).
  - Behaviour changes of the third pass, kept and now tested or written here: `> # Quoted` is no section heading
    (`isSectionHeading`), so it counts as words in `FrameCandidates`, `OverviewPrompt`, `PageCited`,
    `GraphPreviews` and `UnderHeadings`; `PageCited` no longer links an unclosed `[[Garden plan`; in
    `UnderHeadings`, `#1 priority` over `---` is a setext heading; `NewNotePlace.retitled` rewrites only a first-level
    title (`## old` stays); `TitleHeading` takes `# Arepas #`, `#\tArepas` and an indented `# Arepas`, never
    `#Arepas`; `BlockReader.isHeading` and `MarkdownNodes.blankLinesBefore` read a heading after a tab and the
    blank lines inside a quote.
- **Fifth review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - A card's question that opens with a mark is written escaped, as CommonMark escapes it (`1\. Step one::B`,
    `\> quoted::B`), and read back unescaped: `LineMarks.escaped` and `unescaped`, one rule for every marker.
  - Copies the detector now finds, through core: `LineCompletion`, `MarkdownHighlighter` and `PieceText` read a
    fence's character by `MarkdownBlocks.isFenceChar`; `OkioNoteMetadataReader` and `QueryYaml` build a header by
    `FrontmatterBlocks.headerOf`.
  - `WebSourcesFolder` reads its heading as a heading reads: a tab or several spaces after `##` and closing `#`s
    count too.

- **Sixth review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - `LineMarks.unescaped` is the exact inverse of `escaped`: a stored backslash that escapes no mark stays
    (`\*Note\*: x`, `1\.5 kg`, `\-5 C`), and a question that opens with a box after a list's marker is written
    `\[1] …` (`CardLine.written`/`rewritten` and `CardFormat.replaced` pass the line's marks).
  - One setext rule in core, CommonMark's: `MarkdownBlocks.setextLevelOf` and `isSetextText` (`isTagLineText =
    false` keeps `UnderHeadings`' tags over a rule), for `UnderHeadings` and `BlockReader`; the editor now draws a
    divider for dashes under a list item or a quote and for `- - -`.
  - The detector judges reads by their tokens, not by call spelling (above). The Markdown readers it found outside
    core read through core now: `InlineMarks` (bold, italic, both, strikethrough, highlight, `mayHoldFormat`,
    `isWrapped`, and `dropped` for `OverviewPrompt` and `TaskMatch`, whose fuzzy match now drops a run of `_`
    whole) for `InlineMarkdown`, `MarkdownFormatter` and `MarkdownLineStripper`; `WebAddress.BRACKETED` and
    `BRACKETED_ANY` for `InlineMarkdown` and `ReadModeLinks`; `MarkdownPatterns.codeOf`, `opensCode` and
    `INLINE_CODE` for `NotekeaMarkdown`, `HtmlInline`, `Placeholders` and `MemoryCheck`;
    `MarkdownBlocks.backtickFenceFor` for `PieceText`; `MarkdownSyntax.isOnlyTag` for `FindRelatedNotesUseCase`;
    `LineMarks` for `MentionsFinder`.

- **Seventh review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - `LineMarks.escaped` and `unescaped` read a run of backslashes in one loop (`isEscapeNeeded`); 10 000 of them
    before `- x::A` overflowed the stack in `CardLine.of`. A card's line reads back as the same card, not always
    byte for byte: a question that opens with a mark after the line's own is saved as CommonMark writes it,
    `- - x::A` as `- \- x::A` (`CardLineTest`); a backslash that escapes no mark stays as stored.
  - `MarkdownPatterns.codeOf` reads a code span as the parser does, across one line break, never a blank line: the
    reading view no longer shows the backticks of ``Run `git⏎status` now``. `INLINE_CODE`, read line by line, keeps
    one line (`codeSpanOf(isLineBreakCrossed = false)`).
  - "Only marks before the word" is one rule, `LineMarks.isOnlyMarks`: a line's marks, nested ones too, then no
    letter or digit. For the mention suggestions, `**Rent** is due`, `- **Rent**: 870`, `...`, `)`, `- - `, `1. *`
    and `#######` open a line again, as before 2026-12-20's sixth pass; `- [x]`, `|` and `> [!note]` now do too
    (they are marks; the old character list missed `x`, `|`, `!`); `12345` is a word, as the sixth pass made it.
  - Setext: `MarkdownBlocks.isSetextText` takes a row's pipe line (`| a | b |` over `---` is a title, as GFM and
    intellij-markdown read it with no delimiter row; `SetextHeadingTest` asserted the wrong rule before). The
    seventh review's reading of a list item's or a quote's paragraph going on (`isInItemOrQuote`) was taken back in
    the eighth: it broke tables and lists (below).
  - `WebAddress.BRACKETED_ANY` is CommonMark's autolink, a scheme of 2 to 32 characters and `:`, or an e-mail
    address: `<#tag<x>` no longer hides its tag from `ReadModeLinks`.
  - Moved into core, each reader through it: a clip's headings (`LineMarks.isHeadingLine`, `headingLineIn`:
    `##  Pages` and `## Pages ##` are found; `WebSourcesFolder.originalStartIn` reads the same way); Markdown's hard
    break (`MarkdownBlocks.endsInHardBreak`) for `WholeLines`; Obsidian's comment (`MarkdownPatterns.COMMENT`) for the
    overview; a code span opening with a tool's name (`MarkdownPatterns.codeOpeningWith`) for `ToolTraces`; bold
    (`InlineMarks.BOLD`, `BOLD_MARK`, `isWords`) for `AnswerItemsLost`, `ChatDraftPreview`, `ListedLine`; plain
    text's italic (`InlineMarks.ITALIC_PLAIN`, `italic(isPlainRead)`) for `MarkdownLineStripper`; a row's pipes
    (`TableRow.pipesOf`, `opensRow`, `isCut`, `withoutEdges`, `cellsJoined`; `TableAlignment.ofRow`) for
    `LineCompletion`, `NotesWriter`, `OverviewPrompt`, `StudiedText`, `TableRows`, `TableText` and
    `NotekeaMarkdownTable`; an embed's size (`MarkdownPatterns.EMBED_SIZE`, `EMBED_SIZE_AFTER_TEXT`) for
    `EmbedFinder`, `PieceText` and `InlineMarkdown`.
  - What the model sees differently: the overview's first words keep an autolink as its address (`<https://x.com>`
    is `https://x.com`; it was dropped as an HTML tag; no open vault note has one, the sealed ones were not read);
    `AnswerItemsLost` names bold of `__` and bold holding `*` too (`__Emma__`); a clip whose headings carry extra
    spaces or closing marks has its original text and pages found. The rest is byte-identical.
  - The detector: every file's constants; marker sets as texts and trimmed chars; setext runs decoded; a dash
    line; backreferences, optional blanks and groups, `\A`, `\R`; the new tokens `**`, `__`, `==`, a row's pipe and
    an embed's width; no list where no line opens, no quote in ` > `, `=>`, `>>`, no tag in `#!` or an address's
    `#`. Each spelling is a case of `MarkdownGrammarTest` (`COPIES`, `NOT_COPIES`).
- **Eighth review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - Setext, the safe way: the seventh's carry of a list item's or a quote's paragraph (`isInItemOrQuote` in
    `LineRead` and `UnderHeadings`) is gone. It ran on past a rule, code or a blank line, so `Notes` over `=====`
    after `- a⏎***`, `* * *`, a fence or a quote was no heading for `UnderHeadings`, and `text` over `---` after
    `> # H` or an item's fenced code was a divider in the editor; intellij-markdown reads a heading and a title
    there. Back to the earlier rule: dashes under a line that opens with no mark make a title.
  - A pipe's line is a title's words only outside a table: `TableRow.isInTable` (the rows right above it hold a
    delimiter row under a header, as GFM starts one), asked by `BlockReader` and `UnderHeadings` through
    `MarkdownBlocks.isSetextText(isTableRow)`. `| a | b |⏎| - | - |⏎| 1 | 2 |⏎---` is the table and a rule (it
    was a title, so `## Budget`'s section ended before its last row); `| a | b |⏎---` with no delimiter row is a
    title.
  - Kept, CommonMark's continuation: `- One⏎  two⏎---` and `> q⏎lazy⏎---` are a list or a quote and a rule in
    CommonMark, a title here. The editor's and the chat's readers read line by line and cannot know a lazy
    continuation; the seventh review's attempt to carry it broke tables and lists.
  - `LineMarks.unescaped` reads away only a backslash `escaped` would have written, where it writes it (past the
    indent and an ordered marker's digits), every one of a run checked in one loop: `\1. Step`, `1\2. x` and
    `\ - x` stay as stored (they lost their backslash since the seventh review); 10 000 backslashes still read in
    one pass.
  - Moved into core: `ToolTraces`' `CALL`, `READ` and `LISTED` write a tool's trace plain or in code by
    `MarkdownPatterns.plainOrCode` (as `FROM` uses `codeOpeningWith`); `ParallelSections` reads a line's label past
    bold or italic by `InlineMarks.labelOf`; `JetBrainsMarkdownMentionFinder` leaves out autolinks by
    `WebAddress.BRACKETED_ANY` (its own `<?…://…>?` took only `://` addresses, so a name in `<mailto:Ana@x.com>` or
    `<Ana@x.com>` was a mention) and keeps a written address of any scheme as its own, no Markdown.
  - What the model sees differently: a card's question stored as `\1. Step::A` reads with its backslash again
    (`CardLine`, so `StudiedText`), as before the seventh review; no open vault note writes one. The trace
    patterns and the label are byte-identical; the mention suggestions and the editor's blocks are the person's;
    `UnderHeadings` places what the chat adds under a heading as before the seventh review, and past a table's
    rule.
  - The detector: a mark's character that may be there or repeats is read as that mark (`^>?`, `^#*`, `` `? ``,
    `\[?\[?` is `[[`, `^\**` is `**`); a class is judged member by member (`[#@]`, `[>#]`, `` [`>] ``, `[-=]+$`,
    `[=-]{2,}`, `[*_]{2}`), `_`, `-` and `=` only in a class of no words (`[a-z_-]` is a name's); a repeated group
    keeps its alternatives. A line's first character is also `[0]`, `getOrNull(0)`, `elementAt(0)`, `take(1)`,
    `substring(0, 1)`, a value set to one, and `l[0] == '|'`; `+` and `-` alone are a number's sign, so a marker
    set needs `*` or a blank. Constants are read from every file by any name a file gives them: an import's alias
    (`as S`, `as H`), a companion's (`Foo.Companion.MARK`), a getter's (`val T get() = "#"`), a top-level one by
    its package. `==` is a token only touching a word (`==x`, `x==`) or as a whole line of `=` where a line opens
    (`^=+`, `startsWith("===")`); `endsWith("==")`, `" == "`, `\s==\s`, `={0,2}` and `={3,}` are none, so the
    seventh review's must-find `l.contains("==")` is a must-not now. The class rule found eight reads of no
    Markdown, kept apart below.
- **Ninth review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - `TableRow.isInTable` walked up while a line was a row by `cellRanges`, which is null for a row holding a wiki
    link's or an embed's pipe (`| [[X|y]] | 2 |`, `| ![[cat.png|100]] | 2 |`): the walk stopped there and the
    `---` under the table was a title, so `## Budget`'s section ended inside the table and the chat's `- new` went
    there. It walks while a line opens with a pipe, and stops at the first that does not; a header on a list item's
    line counts, read past the item's marks by `LineMarks` (`- | a | b |⏎  | - | - |⏎  | 1 | 2 |⏎---` is a list
    holding the table and a rule, as intellij-markdown reads it). One pass, a char test per row, `isDelimiterRow`
    only on a row of delimiter chars.
  - `UnderHeadings` asked `isInTable` for every line, so a 5000-row table took about 7 s to place under; it asks
    only over a setext underline, as `BlockReader` does (tens of ms now; a test bounds it).
  - `WebClipNote.UNSAFE` and `NoteFileName.FORBIDDEN` are core's `ValidateFileNameUseCase.NOTE_NAME_BREAKERS`:
    the characters Windows forbids (`FORBIDDEN_CHARACTERS`) and those a wiki link's name cannot hold
    (`MarkdownPatterns.LINK_NAME_BREAKERS`: `LINK_BREAKER_CHARS` and the brackets). Byte-identical: `C# [draft]`
    still loses `#[]`, now by the link's rule. Both left "Kept apart".
  - `Placeholders` reads a row's cells by `TableRow.cellsOf` (`isLinkPipeKept = true`, a new named parameter; the
    editor's rule, a link's pipe making no row, stays the default): `| (Pros \| cons) |` is one cell, a
    placeholder; a wiki link's pipe stays in its cell.
  - `PageCited.namedOf` and `AnswerItemsLost` read a line's or a bold name's words by `MarkdownLineStripper` (a
    link's shown text, no emphasis marks), not by trimming `[`, `]`, `*`, `"`: `[[Libro|La quinta estación]]`,
    `_x_`, `~~x~~` and `==x==` name a page's title; `**_Dune_**` is told as "Dune".
  - What the model sees differently: a placeholder cell holding an escaped pipe is found (the text is not offered
    as from the notes); a line naming a page's title in italics, struck, highlighted or as a link's label is cited
    with that page; the chat's note of items left out names them without inner emphasis marks; `UnderHeadings`
    places what the chat adds past a table holding links or under a list item's table.
  - Kept, pipe-less GFM tables: `a | b⏎- | -⏎1 | 2` is a table in GFM, words here; the editor draws only tables
    whose rows open with a pipe, and every reader follows it.
  - The detector: a call with no receiver in a text's extension or scope (`fun String.isQuote() =
    startsWith("> ")`, `with(l) { … }`, `l.run { … }`); an `||` chain of a line's first chars or `startsWith`
    holding `*` and another marker; `kotlin.text.Regex(…)` and `java.util.regex.Pattern.compile(…)`; a line cut at
    its pipes (`split('|')`); `trim` of `[` and `]` or of `*`. An earlier review's must-not `l.trim('*', ' ')` is a
    must-find now. The new shapes found `AnswerItemsLost`'s `trim(' ', ':', '*')`, now through core.
- **Tenth review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - `Placeholders` read the cells of a row behind a quote's, a callout's or a list item's marks as no row
    (`> | (Insert the pros here) | 2 |`, the callout's table, `- | (Your name) | 2 |`): the ninth review cut the raw
    line. It reads the row past those marks by the new `TableRow.rowOf` (`LineMarks.itemTextStart`).
  - `AnswerItemsLost` read `***Dune***` as "*Dune": the names are read by the new `InlineMarks.boldWordsIn`, bold
    italic first (`BOLD_ITALIC`), then bold.
  - `TableRow.isInTable` reads GFM's table: a header over a delimiter row of as many cells, and rows under them; a
    header on a list item's line holds only rows indented to the item's words.
    `- | a | b |⏎  | - | - |⏎| 1 | 2 |⏎---` is a table in the item and the title `| 1 | 2 |`; `| [[a|b]] | c |⏎|---|---|⏎| 1 | 2 |⏎---` is no table (three
    header cells, a link's pipe cutting one in GFM, over two) and one title of three lines, as intellij-markdown and
    markdown-it read both. The link's pipe is read three ways, now one named parameter, `LinkPipe`:
    `NO_ROW`, the editor's (`TableText`, `DocumentBlock`, the chat's tables: Obsidian draws no table there unless the
    pipe is escaped, `\|`), `IN_CELL` (`Placeholders`: the link as it reads) and `CUT` (GFM, for where a table ends
    under dashes only). The ninth's `isLinkPipeKept = true` is `LinkPipe.IN_CELL`.
  - `UnderHeadings` read a setext title by its last line, so a section ended between the words of a title of several
    lines (`x⏎first⏎second⏎---`, the no-table case above); it ends above the title's first line now, its paragraph
    read up by the new `MarkdownBlocks.isParagraphLine` (no mark, no rule, no underline, no table's row).
  - `PageCited.namedOf` read `- [La quinta estación]` with its brackets since the ninth review. A lone bracketed
    title is no link (CommonMark: no reference defined, the brackets are text), so it is punctuation around the
    words: the line, stripped of its Markdown by `MarkdownLineStripper`, is trimmed of whatever is no letter or digit
    at its ends, quotes and brackets alike.
  - Through core: `BrokenLinksFinder` no longer cuts a link's target at `|` (the target is `WIKI_LINK`'s target
    group, through `LinkFinder`, which holds no alias); `ReadModeLinks` reads a wiki link's target and label by the
    new `MarkdownPatterns.wikiPartsOf` (a table's `[[A\|b]]` too) instead of joining and cutting them again.
    Byte-identical; the detector's new link-pipe shape found both.
  - What the model sees differently: a placeholder in a quoted, callout or list item's table is found again (as
    before the ninth review); a name in bold italic is told as its words; a bracketed title is cited with its page
    again; `UnderHeadings` places what the chat adds above a title of several lines, and above a title right after
    an item's table or under a header of more cells than its delimiter row.
  - The detector: an `||` chain in parentheses, an extension property (`val String.isQuote get() = …`), a chain in a
    first char's `let`; the shapes (`ReadShapes`) judged by names: a web address's brackets, a glob's star and a pipe
    a file names as its separator are none; a pipe read on a link's text is one (`target.substringBefore(ALIAS)`).

- **Eleventh review of the branch (2026-12-20).** Fixed, each with a test that fails without it:
  - `UnderHeadings` read a line indented four columns or more as a title's words, so `- new` went above the code
    (`## Plan⏎    npm run build⏎Release⏎---`, and after a blank line under `Steps:`); such a line is a paragraph's only
    right under one of its lines (`Steps:⏎    make build` is one paragraph), otherwise indented code that ends the
    walk, as CommonMark reads it (the new `MarkdownBlocks.isCodeIndented`, a tab to the next stop of four).
  - `TableRow.isInTable` let a header on an indented line under a list item (`- item⏎  | a | b |⏎  | - | - |⏎| 1 | 2 |`,
    a blank line after the item or not) hold rows of any indent: the item that holds the header, the first line above
    it less indented, gives the floor (its words' indent), as markdown-it reads it. `| 1 | 2 |⏎---` is a title there.
  - `UnderHeadings` asked `isInTable` again for each row of a title's paragraph, so 20000 rows of no table, or under
    a header of more cells than its delimiter row, walked the rows above each one. `TableRow.tableRowsUp` answers for
    a whole run of rows in one pass, and the walk asks it once per run.
  - `PageCited.namedOf` trimmed every sign at a title's ends, so `- Learning C#` was "Learning C" and cited a page
    about learning curves; it trims blanks, quotes, brackets, dashes and a sentence's marks only (`.`, `,`, `:`, `;`,
    `!`, `?`, `…`, `¡`, `¿`), so `C#`, `C++` and `100%` stay whole.
  - Through core: `EmbedFinder`, `JetBrainsMarkdownLinkFinder` and `EmbedTarget` strip a table link's escaped pipe
    (`[[A\|b]]`'s backslash) by the new `MarkdownPatterns.withoutTableEscape`, the helper behind `wikiPartsOf`.
    Byte-identical.
  - What the model sees differently: what the chat adds under a heading goes after indented code and after a row out
    of an item's indented table, not above them; a title ending in a sign (`Learning C#`) is not cited with a page
    about other words. Long tables place as fast as before.
  - The detector: a row cut and a star trim count on any text's name, not only a line's (`row.split('|')`,
    `cells.split('|')`, `word.trim('*')`, `it.trim('*')`), names read as whole words or camelCase parts (`pipeline`,
    `context`, `deadline`, `subtitle` are none), a glob's or pattern's name kept apart as a web address's is; the
    ninth review's `l.trim('*')` and `l.trim('*', ' ')` are must-find as first written; an extension property whose
    getter is on a line of its own counts.

- **Twelfth review of the branch (2026-12-20).** Its setext and table reading (no item floor, `isOwnParagraph`,
  lazy lines, headers with no opening pipe) is removed by the thirteenth review, below. What stays from it:
  `PageCited`'s trim of the marks around a title (amended below) and the detector's naming rule (widened below).

- **Thirteenth review of the branch (2026-12-20).** Decided: each round that added CommonMark container reading
  (lazy lines, a paragraph of its own, item floors, headers with no opening pipe) broke another case. That work is
  outside this review, so the editor's blocks (`BlockReader`, `NoteBlocks`) and `UnderHeadings` read setext titles,
  tables and rules exactly as the base did (a76cab840, before the seventh review).
  - Removed: `MarkdownBlocks.isOwnParagraph`, `isParagraphLine`, `isCodeIndented` and `isSetextText`'s `isTableRow`;
    `TableRow.isInTable`, `tableRowsUp` and their walk; `UnderHeadings.titleStartOf`; `BlockReader`'s walk up the
    lines. `BlockReader` and `UnderHeadings` are the base's again, `MarkdownBlocks.isSetextText` too: a line that
    opens with a mark, a row's pipe included, is no title's words. The seventh to twelfth reviews' setext and table
    entries above are history; their tests that asserted the removed reading are deleted, not turned around (listed
    in the commit). `TableRow.rowOf`, `pipesOf`, `opensRow` and `LinkPipe` (`NO_ROW`, `IN_CELL`) stay: the chat's
    placeholders and the editor read rows by them.
  - Acceptance, a differential fuzz (in the scratchpad, not the repository): 36 000 notes from the first generator
    (seeds 1–5, 7, 12, 31, 99) and 30 000 from the review's larger vocabulary (seeds 11–16), the editor's blocks and
    `UnderHeadings`' placement compared with a76cab840 and markdown-it. The branch's output is byte-identical to
    a76cab840's on all 66 000: no difference, so no regression. The large shapes (20 000 link rows, `x⏎===`,
    `x⏎---`, indented code, `- item⏎| a | b |`, `- item⏎===`, quotes, tables, `| x⏎y`) take the base's time (33–61 ms
    for blocks, 51–80 ms for a placement, each within 10 % of a76cab840's).
  - Kept, a limit of the base outside this review: the line readers do not follow CommonMark's and GFM's
    containers. Lazy lines, list and quote containers, an item's content after a blank line, rows of one cell, a
    table's body over lines with no pipe, a title of several lines whose lines look like list items, and a pipe's
    line over dashes (a title in GFM when no table is open) are read as the base reads them. On the fuzz, a76cab840
    (and so the branch) classes the dashes or equals differently from markdown-it in 4 386 of the 36 000 notes and
    7 773 of the 30 000, and places what the chat adds elsewhere in 1 995 and 2 977. The branch keeps the base's
    reading on purpose. One of those is a bug of main itself, written up under the fourteenth review.
  - `PageCited.namedOf` keeps the twelfth review's trim (every character that is no letter or digit at a title's
    ends, but `#` or `+` after a letter and `%` after a digit) and counts a combining mark (`\p{M}`) as a word's,
    so a Devanagari vowel sign is never trimmed (`गोदान की कहानी` is not `गोदान की कहान`, which a page about
    `कहानियाँ` writes). The match is the plain substring again, as before the twelfth review. Kept, as before this
    review: `Learning R` is found in "learning rate" (and since the twelfth review `- Learning R ★` is too, the star
    trimmed), and a curly apostrophe is not folded to a straight one.
  - The detector: a chain is a text's when any name in it or in the call's argument is one (`marks.text`,
    `match.groupValues[1]`, `block.line`, `node.cells`, `textOf(line)`, `LineMarks.of(line).text`), a web
    address's, a glob's or a separator's when any name in it is one; a name is still judged by its last word. (The
    fourteenth review narrowed this: see below.)
  - What the model sees differently, against the base: nothing in where the chat adds under a heading (the base's
    reading); a title in a list with a mark around it (a bullet, a star, an emoji, CJK brackets, a note's number,
    quotes) is cited with the page that writes it, as only `[`, `]`, `*` and `"` were trimmed before; a title
    ending in a Devanagari vowel sign or in `C#` is matched whole.

- **Fourteenth review of the branch (2026-12-20).**
  - A bug of main, pre-existing and outside this review: `UnderHeadings` (identical on main, at a76cab840 and on the
    branch) places what the chat adds inside a paragraph of several lines directly over `---` or `===`:
    `## Plan⏎Some text here,⏎and more text.⏎---⏎body` with `## Plan⏎- new` puts `- new` between the paragraph's two
    lines. It also places inside indented code over dashes or equals: `## Plan⏎    a⏎    b⏎---⏎body`, its `===`
    variant, and `x⏎⏎    a⏎    b⏎---`; and above a single line of indented code over them (`## Plan⏎    a⏎---⏎body`
    and its `===` variant end the section before the code, where CommonMark reads code, then a rule or a paragraph;
    added by the fifteenth review). Not fixed here: the seventh to twelfth reviews showed that a fix needs
    reading blocks with their containers (lists, quotes, lazy lines, indented code), and every attempt in those rounds
    regressed other notes. Follow-up: a block-aware `UnderHeadings` that reuses the editor's block reader
    (`BlockReader`), accepted by the differential fuzz of the thirteenth review (no note placed worse than the base,
    the bug's notes placed as markdown-it reads them). The tests that would assert it are left out, so they do not
    lock the bug in.
  - The base's reading has its tests back: the sub-cases of the tests the thirteenth review deleted that hold as
    CommonMark and GFM read them, each asserting a76cab840's output (`NoteBlocksTest` and `UnderHeadingsTest`, "the
    base's reading"). Dashes under a table, under a link row's table whose rule counts the alias's pipe, under a
    list's lazy row and under a table with no opening pipe are a rule. Dashes under a line after a quote's heading,
    after an item's closed fence, or under a paragraph whose second line is indented, and equals under a line after
    an item's table, are a title's. A title after indented code starts below the code. Left out: the sub-cases where
    the base differs from GFM (`| a | b |⏎---`, and a link row's table whose rule has the header's two cells, both
    titles in GFM), a quote's lazy line over dashes (a limit of the base), and the bug above.
  - `PageCited`: a combining mark counts as a word's only right after a letter, a digit or such a mark, so an
    emoji's variation selector (U+FE0F, U+FE0E) is trimmed with it, as are a ZWJ sequence's joiners and a skin tone
    (`- La quinta estación ❤️`, `✔️`, `⭐️`, `♥︎`, `👩🏽‍💻` cite again); a Devanagari vowel sign is still kept. Tests
    for `- Learning C++` and `- Growth of 100%` fail if `LETTER_SIGNS` loses `+` or `DIGIT_SIGNS` loses `%`.
  - The detector: only a value's names count, never a called function's (`readLine`, `readText`,
    `bufferedReader`); `value`, `content` and `title` count only as a chain's root, whole, never behind another name,
    so `entry.value`, `state.value`, `settings.value`, `response.content`, `window.title` and `frame.title` pass, as
    do `reader.readLine()` and `process.inputStream.bufferedReader().readText()`. Kept, a limit: the thirteenth
    review's `page.title.trim('*')` can no longer be told from `window.title.trim('*')`, so it is not found
    (`match.value`, `block.content` and `note.content` joined it in the fifteenth review).
  - What the model sees differently: a title in a list that ends in an emoji with a variation selector, a joiner or
    a skin tone is cited with the page that writes it, as one ending in a plain emoji was. Nothing else.

- **Fifteenth review of the branch (2026-12-20).**
  - The detector told "no receiver written" from "a receiver with no value's name" apart: a read with no receiver
    (inside a text's extension or scope, `fun String.cells() = split('|')`) is still a text's, but a receiver made
    of calls alone holds no value named and is none (`loadIds().split('|')`, `getenv("X").split('|')`,
    `joined().split('|')`, `name().trim('*')`, `readLine()!!.split('|')` pass). A template's names are read as a
    value's (`"$line".split('|')` is found). A title counts again as a root's last word (`noteTitle.trim('*')`,
    `pageTitle.trim('*')` found), still never behind another name (`window.title` passes); a value and a content
    only as the whole root. Kept, limits next to `page.title.trim('*')`: `match.value.split('|')`,
    `block.content.split('|')` and `note.content.split('|')` read as `state.value` and `response.content` do.
  - `PageCited`: an emoji's own form is never a word's. A keycap (`1️⃣`: a digit, `#` or `*`, U+FE0F optional,
    U+20E3), a character shown as emoji by U+FE0F (`ℹ️`, a letter by its category; `❤️`) and U+FE0E are taken out
    before a title's ends are found, so `- 1️⃣ La quinta estación`, `**1️⃣ La quinta estación**`,
    `- La quinta estación 1️⃣` and `- La quinta estación ℹ️` cite; Devanagari, `C#`, `C++`, `100%` and the
    fourteenth review's emoji are unchanged. `EMOJI_FORM` holds `#` and `*` as a keycap's bases, so the grammar test
    keeps it apart by name (`KeptApart`), the twenty-third.
  - `UnderHeadings`' pre-existing bug (fourteenth review) also covers one line of indented code over dashes or
    equals.
  - What the model sees differently: a title in a list that starts or ends with a keycap, or ends with a symbol shown
    as emoji, is cited with the page that writes it. Nothing else.

- **Sixteenth review of the branch (2026-12-20).**
  - The detector: a receiver that names no value (`trim()`, `trim('|')`, `lines()` under a lambda's `it`, and
    `this`) reads the text of the extension or scope it is in, as a read with no receiver does, so
    `fun String.cells() = trim().split('|')`, `with(l) { trim().split('|') }`, `l.run { trim().split('|') }`,
    `fun String.x() = lines().map { it.split('|') }` and `fun String.cells() = this.split('|')` are found. Outside a
    text's extension or scope, calls alone stay no text; a template's `it` is read as the lambda's receiver too.
    Limits, not found and kept as must-nots so the rule stays one: `loadLines().map { it.split('|') }`,
    `File("x").readLines().map { it.split('|') }` and `loadIds().map { "$it".split('|') }` outside a text's scope. A title counts only as the whole root, as a value
    and a content do: `noteTitle.trim('*')` and `pageTitle.trim('*')` join the limits (a name cannot tell a note's
    title from a window's), and `windowTitle.trimEnd('*', ' ')` and `frameTitle.trimEnd('*', ' ')` pass.
  - `PageCited`: `EMOJI_FORM` is read only at a title's ends, the middle kept as written, so `- I ❤️ NY Cookbook`,
    `- Rock ♥︎ Roll`, `- Top 1️⃣0️⃣ recetas` and `- Notion™️ para todos` cite again (the fifteenth review's
    replace dropped them). Compared on 330 titles by 2 pages with a76cab840 and 25c9de98d: nothing either cited
    is lost; 76 more cite, each with a keycap or `ℹ️` at an end.
  - `PageCited.EMOJI_FORM` is in the "Kept apart" list above.
  - What the model sees differently, against the fifteenth review: a title with an emoji in its middle is cited
    again with the page that writes it.

- **Seventeenth review of the branch (2026-12-20).**
  - The detector: a receiver that names no value reads the scope's text only when it opens on it (`this`, a call
    with no receiver, a lambda's `it` or a template over one; never a literal or a constant) and only when the scope
    is a text's: a `String` or `CharSequence` extension, or the innermost `with`, `run` or `apply` block whose subject
    is a text by the name rules (a text's name, one letter, an `it` read as its receiver). Must-nots:
    `fun String.isKnown() = "png|jpg|gif".split('|').contains(this)`, `fun String.x() = "a*b*".trim('*')`,
    `Properties().apply { getProperty("ids").split('|') }`, `with(config) { getenv("X").split('|') }`. A template
    leaves `this` out of its names as the code does, so `"$this"`, `"${this}"` and `"${this.trim()}"` in a text
    extension are found; `it` was bare in a lambda no member call holds. (All of this name and scope reading is
    replaced by the eighteenth review's rule.)
  - `PageCited`: a selector right after a title's last letter is no word's mark (`- La quinta estación︎` and
    `- Rock ♥︎ Roll︎` cite; the test fails without `|| it in emoji`). A name's own sign keeps its place before a
    selector (`- Learning C#️` is "Learning C#", so not cited on "Learning curves"; `- Growth of 100%️` keeps its
    `%`), but a whole keycap is an emoji, never a sign: `- Learning C#️⃣` reads "Learning C" (the keycap trimmed)
    and is cited by a page about learning curves, a limit kept for one rule. U+FE0F shows a symbol as emoji only
    after a symbol (`\p{So}`, `\p{Sm}`, `\p{Sc}`, `\p{Sk}`, `\p{Po}` and letter-like symbols such as `ℹ`), never
    after a letter, a digit or a mark, and alone it is dropped: `- गोदान की कहानी️` keeps its vowel sign and is not
    cited by a page about `कहानियाँ` (the sixteenth review's `.` had taken the sign with it).
  - Compared with a76cab840, 25c9de98d, dde269ac4 and 96677cfd6 on the review's 690 pairs and this branch's 660:
    nothing any of them cited is lost but three wrong citations (`- Learning C#️` and `- Growth of 100%️` on pages
    that write "Learning curves" and "Growth of 1000", `- गोदान की कहानी️` on one that writes `कहानियाँ`).
  - What the model sees differently: a title ending in a selector after its last letter is no longer cited by a page
    that writes only a longer word (the sixteenth review's `.` took the last letter: `- Deep Work️` was cited on
    "Deep Worry", `- 三体 II️` on "三体 IV"; titles with a selector after a symbol, `estación︎`, were cited before
    and still are); nor are `C#️`, `100%️` or a Devanagari word with a selector.

- **Eighteenth review of the branch (2026-12-20).**
  - Decided: the pipe cuts and the star and bracket trims are judged by no name. The ninth to seventeenth reviews
    judged them by the receiver's names, its root, bare letters, lambdas' `it`, templates and the scope's subject,
    and every round found a new hole, because no name can tell a note's line from other text. The rule is now the one
    above: a literal `'|'` or `"|"` given to `split`, `splitToSequence`, a `substring…`, `indexOf`, `lastIndexOf` or
    `contains`, and a literal `*`, `[` or `]` given to `trim`, `trimStart` or `trimEnd`, is a Markdown read on any
    receiver; a named constant counts by its value, but not one named a separator or a delimiter. `ReadShapes` is
    one rule in one place; the receiver names, `ROOT_NAMES`, `BARE`, the scope's subject, `isScopeRoot` and the
    templates' `it` are gone, and `TokenOperands.isTextScope` is back to the twelfth review's (any `with`, `run` or
    `apply` block, used by the other receiverless reads).
  - A deliberate change of the spec, not a test edited to pass: the earlier must-nots the rule finds
    (`pipeline.split('|')`, `id.split('|')`, `address.trim('[', ']')`, `pattern.trim('*')`, `window.title.trim('*')`,
    `windowTitle.trimEnd('*', ' ')`, `getenv("X").split('|')`, the calls-only and literal-in-scope lines,
    `entry.value.split('|')` and the rest) are `GrammarSpellings.FLAGGED_BY_DESIGN`, asserted found: code that cuts
    its own value at a pipe writes the separator as a named constant. New must-nots: `split(SEPARATOR)`,
    `split(DELIMITER)`, `substringBefore(FIELD_SEPARATOR)`. Every former must-find is found, and the name limits of
    the thirteenth to seventeenth reviews (`page.title`, `noteTitle`, `match.value`, `note.content`, …) are found
    and no longer limits.
  - The tree scan: no new hit. The production code already writes its own pipes as named separators (the tenth
    review's rewrites), so nothing was rewritten, moved to core or kept apart: the 24 hits are the 23 kept-apart
    declarations' (`JsonFence.opened` twice).
  - `PageCited`: tests for `- La quinta estación️` (a lone U+FE0F after the last letter, cited; fails without the
    lone-selector clause), `- Learning C#️⃣` (read "Learning C", so a page about learning curves is cited, the
    documented keycap limit; fails without the keycap clause), and `- Deep Work️` and `- 三体 II️` not cited on
    "Deep Worry" and "三体 IV" (cited at 96677cfd6).
  - What the model sees differently: nothing against the seventeenth review.

- **Nineteenth review of the branch (2026-12-20).**
  - The separator exemption is narrowed to a trusted separator, as the rule above says: one constant alone, not
    local, declared outside the grammar homes, its own name a separator's or a delimiter's, set to a literal. The
    trust travels with the constant's value (`SourceValue.isSeparator`, decided by `ReadShapes.isTrustedSeparator`),
    so an import's alias, a constant made of another, an expression or a local value never carry it. Must-finds:
    `target.substringBefore(LINK_LABEL_SEPARATOR)` imported, `MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR` and its
    imported `l.split(…_CHAR)`, `val separator = '|'`, `val cellDelimiter = "|"`, `split(if (hasSeparator) "|"
    else ",")`, the `TABLE_COLUMN as CELL_SEPARATOR` alias and `const val CELL_SEPARATOR = PIPE`. Must-nots: the
    three earlier ones, now written as an object's constants (a value declared in the test's function is local and
    no longer trusted), and `SEPARATORS` and `DELIMITERS` set to "|".
  - A constant's owner is found past an expression-bodied function before it (`fun x() = …` then `private companion
    object { const val SEPARATOR = "|" }`): the nearer of `fun` and `object`/`class` decides. Without it
    `SettingsSuggestionMarksStore`'s separator read as local and its two splits were flagged (`Suggestion`'s and
    `TallyTool`'s were not affected; corrected in the twentieth review).
  - `"|" in line` and `'|' in line` are read as `contains` (must-finds). `TextReads.SPLITS` and
    `TokenOperands.namesIn`, no longer used, are removed.
  - The tree scan outside the homes: no new hit, 24 hits for the 23 kept-apart declarations. Inside a home it finds
    `EmbedTarget.kt:24` again (`MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR`, core's own and not trusted), which the
    homes are allowed.
  - What the model sees differently: nothing (test code and docs only).

- **Twentieth review of the branch (2026-12-20).**
  - **A, any mark anywhere.** `ReadShapes.marksOf` reads an argument's value and every literal's and name's inside
    it, wherever it stands, so an `if` (plain, braced, nested), a `when`, an elvis, a named argument and a call on a
    separator (`SEPARATOR.plus("")`, `.repeat(2)`, `.toString()`, `(SEPARATOR)`, `SEPARATOR + ""`) all count.
    `TokenOperands.branchesOf` is removed. `in` reads its left operand the same way.
  - **B, trust from the declaration.** `ReadShapes.isTrustedSeparator` now asks for `const val` or a top-level
    `val`, a separator's or delimiter's own name, one literal with only text parts, and a package outside the homes
    and their sub-packages (`FileConstants.isHome`, which the tree scan uses too); the argument must be that name
    alone. Trust no longer depends on the constant's owner, so an object's or class's plain `val`, an instance
    member, an `init`, `let`, function or anonymous object's local, and a template initializer are read.
  - **Owners.** `SourceValues.ownerOf` still names a constant's object for other files' reads (`Kinds.MARK`), so it
    stays, simpler: the nearest word that declares a block decides, `A::class` never counts, a named type is the
    owner, a companion looks to its class, and a function's, an anonymous object's, an `init`'s or a lambda's
    block has none. Tests in `FileConstantsTest`: `After.MARK` (a companion after `fun x() = 1`), `Kinds.MARK`
    (after `fun kind() = Kinds::class`) and `Typed.MARK` (`class Typed : Base(Typed::class)`) are found;
    `Anon.MARK` and `Init.MARK` are not constants.
  - **C, `!in`.** `!in` is one symbol in `KotlinSource` when no word char follows (`!inside` stays `!` and a
    name), so `"|" !in line` is `contains`.
  - Tests: `SeparatorTrustTest` holds every reviewer input as a whole file: 37 reads (template initializers,
    named-argument `if`, calls on a separator, `A::class` local, anonymous object, `init` and `let` locals, an
    instance member, `!in`, braced and nested `if`, `when`, elvis, a sub-package of a home) and 14 trusted
    separators (alias, qualified, top-level `const` and `val`, nested object, enum and private companions, char and
    raw literals, `delimiter =` with a second argument, `SEPARATOR in l`). Each of A, B (const or top-level, plain
    literal, name alone, sub-package home) and C fails it when removed; each `ownerOf` clause fails
    `FileConstantsTest` when removed. (Corrected in the twenty-first review: `ownerOf`'s `in OWNERS`, the `!inside`
    word check, `PATH_LINKS` and `pathEnd`'s literal return had no failing test; they have one now.)
  - Production: `Suggestion`, `SettingsSuggestionMarksStore` and `TallyTool` already declare their separators as
    `const val`, so no production file changed. The tree scan outside the homes: no new hit, 24 hits for the 23
    kept-apart declarations; inside the homes unchanged.
  - What the model sees differently: nothing (test code and docs only).

- **Twenty-first review of the branch (2026-12-20).**
  - A trailing lambda ends a name as a call does (`ReadShapes.isPathLink`), so `PIPE.ifEmpty { "," }`,
    `SEPARATOR.let { it }` (no trust), `PIPE.also { … }`, `PIPE.takeIf { b } ?: ","`, `Rows.PIPE.let { it }` and
    `STAR.let { it }` in a trim are read. `TokenOperands.before` reads through a lambda (`PIPE.let { it } in l`). A
    trim's predicate lambda is its argument (`trimStart { it == '*' }`, `trim { it == '[' || it == ']' }`).
  - (Reverted in the twenty-second review: it lost a parenthesised `in` on its own line.) An `in` or `!in` that
    opens a line starts a `when` branch and has no left operand (`'x' -> "|"` then
    `!in "abc" -> …` is no search).
  - (Reverted in the twenty-second review, which removes all separator trust and keeps a name's last
    declaration.) Trust per declaration: `SourceStatements.declarationsOf` keeps every declaration of a name; `constants()`
    gives each its own key and trust (`Outer.Inner.SEPARATOR` and `Outer.Nested.SEPARATOR`, both found by other
    files; `Ids.SEPARATOR` trusted beside `Md`'s plain `val`), and in its own file a simple name is trusted only if
    every declaration of it is (a local `SEPARATOR` beside a companion's, `object Md { val SEPARATOR }` beside
    `object Ids { const val SEPARATOR }`, are read).
  - The whole-argument value is dropped from `marksOf`: the literals and names inside give every mark it gave.
  - (Reverted in the twenty-second review: the fixed window is back, and these forms are listed under "What it does
    not".) A `val`'s `=` is found by scanning its line past the type (`List<String>`, `Set<String>`) and a getter's
    `get()`, or opening the next line; no fixed window. So `val SEPARATORS: List<String> = listOf("|")` and the
    interface getter `val SEPARATOR: String get() = "|"` are read (neither is trusted). `const` counts anywhere
    among the modifiers on the declaration's line (`const private val`), and `this.X` is `X`.
  - `SourceStatements` (new) holds `declarationsOf` and `statementEnd`, moved out of `SourceValues` to keep it
    under 350 lines.
  - Tests: `SeparatorTrustTest` now holds 59 reads and 25 left alone, plus a lexer test (`!inside` is `!` and a
    name, `x !in y` one symbol); `FileConstantsTest` adds a function's local (`local.MARK`), which is no constant.
  - Mutation pass over every guard and branch touched in the twentieth and twenty-first reviews (removed or made
    always true; `SeparatorTrustTest`, `FileConstantsTest`, `MarkdownGrammarTest` run on each): 38 of 38 fail.
    `ReadShapes`: the pipe, bracket and star reads, the named argument, the name-alone check, the trusted return,
    `PATH_LINKS`, the literal scan, `pathEnd`'s literal return, `(` and `{` ending a path, and each trust clause
    (name word, const or top-level, plain literal, not home, plural, text parts only). `FileConstants.isHome`: the
    home itself and its sub-packages. `SourceValues`: `ownerOf`'s `::` guard, types-only owners, a companion looking
    out (and a companion as none), the nearest word, every declaration's trust in the file, every declaration's
    key, `const` among modifiers, the top-level `val`, `this.` (most of these are gone since the twenty-second
    review; its own mutation pass is the one that holds). `SourceStatements`: the type scan on one line, an
    `=` opening the next line (this one first survived as a guard that refused it; the guard is removed and the
    form is read, with a test). `TokenOperands`: an operand through a lambda. `KotlinSource`: `!in`, the word check.
    `GrammarCopies`: a `when` branch's `in`, the trim by a predicate, `in` as `contains`.
  - The reviewer's probes (`pr/probes.txt`, `p2`–`p5`): 129 of 132 as expected; the three others are the listed
    limits (a named companion read through its class, an enum entry's constructor value) and `linksx`, which is no
    home nor a home's sub-package, so its separator is trusted as the rule says.
  - Production: unchanged. The tree scan outside the homes: no new hit (24 hits, 23 kept-apart declarations);
    inside the homes unchanged.
  - What the model sees differently: nothing (test code and docs only).

- **Twenty-second review of the branch (2026-12-20).** The detector is shrunk to rules that cannot silently lose a
  find.
  - **A, no separator trust.** Rule B is removed whole: trust per declaration, the `const` and top-level checks, the
    name words and plurals, the literal-initializer check, `FileConstants.isHome` and the name-alone argument check
    (`SourceValue.isSeparator` and `ReadShapes.isTrustedSeparator` are gone). The three production separators are
    kept apart by name instead, each with its reason: `Suggestion.dateOf`, `SettingsSuggestionMarksStore.snoozeOf`
    and `TallyTool.checkedOf` (26 declarations kept apart, 29 hits). The former trusted must-nots are
    `GrammarSpellings.FLAGGED_BY_DESIGN`; `SeparatorTrustTest` became `ArgumentMarksTest` (73 reads, 9 not).
  - **B, back to the twentieth review's declarations.** `SourceStatements` and its `=` scan are removed;
    `declarationsOf` and `statementEnd` are back in `SourceValues`, a name holding its last declaration's value. The
    round-21 finding-1 inputs give the base's results. Generic-typed, multi-line-typed and getter constants are
    listed under "What it does not". Dead code found by the mutation pass is removed: the type check inside the
    `=` window (no valid declaration reaches it), the name check after `val`, the literal and gap checks of
    `isNewStatement` (a literal's text holds its quotes; a line start always follows a gap), `(` among the joiners
    and `{` among the continuing words (a bracket already holds the statement open), and `fun` among `ownerOf`'s
    words (a function's block has no type word, so it already owns nothing). The `?:` joiner was dead too, since
    `?:` was lexed as `?` and `:`; `?:` is now one symbol, so an elvis that ends or opens a line keeps a statement
    going.
  - **C.** The `when`-branch rule for `in`/`!in` is reverted: a parenthesised `in` on its own line is found again;
    the `when`-branch false positive is listed under "What it does not".
  - **D, kept.** A path ends at `(` or `{`, a call's trailing lambda is its argument (any call: `in ALL_TRIMS` was
    redundant and is removed, as is `cut`'s `isTextRead`, now the caller's), `this.X`, `in`/`!in` as `contains`,
    `marksOf`'s scan of every literal and name (the whole-argument value and an argument's own name skipped), the
    `!in` symbol and its word guard, an operand through a lambda, and `ownerOf`'s key fixes.
  - **E.** A file's name holds its last declaration: `FileConstantsTest` pins it (`Twice.Second.MARK` is read,
    `Twice.First.MARK` is not), and the shared-key cases are under "What it does not".
  - Mutation gate, every guard and branch rounds 18 to 22 touched in `ReadShapes`, `SourceValues`, `FileConstants`,
    `TokenOperands`, `KotlinSource` and `GrammarCopies`, with the reviewer's `muts.py` adapted (its
    `SourceStatements` and trust mutants have no code left): 70 of 70 killed (`ArgumentMarksTest`,
    `FileConstantsTest`, `MarkdownGrammarTest`, `StatementSpansTest`); `isPathLink` always true never ends and is
    killed by a timeout. Survivors of the first pass got a test (`o?.PIPE`, `o::PIPE`, `trimEnd('-', ' ')`, a
    `trimStart` of a class's own, a `,` or `->` ending a line, a bodiless class before a type) or their code was
    removed (above). New `StatementSpansTest`: a copy on a statement's next line is named by its declaration, for
    each joiner and continuing word; a constant set over lines or typed `String?` holds its value; `o.sep = "|"`
    declares nothing.
  - Lost finds: the 273 probes of `rv19/`, `rv20/pr` and `rv21/pr`, each with the production tree's constants:
    231 found now, 137 at d37cf66c0, 35 at 7a33daaa6; none found at either base is lost.
  - Production: unchanged. The tree scan outside the homes: 29 hits, all kept apart.
  - Its review (independent, no code bug this round brings): the type-token limit was written as three and is two,
    the getter limit holds only for a typed getter, and `;`-ended declarations, initializers that are no plain
    value and two functions' same-named locals were missing from "What it does not" (all missed at d37cf66c0 too):
    the text is corrected. Keeping the three separators apart by declaration hid every other copy in those
    functions (`trimStart('-', ' ')` added to `checkedOf` was filtered away); they are now kept apart only for the
    pipe (`KeptApart.tokens`), pinned by a test that fails without it. `calledWithLambda`'s comment now says it
    reads any token a `{` follows, which `heldOf` filters by name. Its confirming review: an elvis or an `if` given
    to a read other than a pipe's cut or search or a star's or bracket's trim (`l.startsWith(x ?: "# ")`,
    `l.split(x ?: "# ")`) is not found either (as before); listed.
  - What the model sees differently: nothing (test code and docs only).

- **D1, D2, D6–D8:** this review has no editor items with those ids (the editor's findings are A1–A3, S1–S5 here);
  nothing to do under them.

## Whole-branch audit (2026-12-21)

An independent audit of `fix/main-review-1220-final` found four items left undone; each is one commit.

- **A6** and **A10**: done as their outcomes above say.
- **B7's test pinned only `readCommandText`**: putting either appearance setting's default reader back to one with no
  timeout still passed. `CommandSystemMotion.run` and `CommandSystemAccent.run` are `internal`, and
  `ReadCommandTextTest` reads a never-ending tool through each class's default: it fails when either default is
  reverted (checked by putting the old `CommandOutput.of` back). `CommandOutput` was already gone.
- **B6's label**: a rewrite the disk refused was reported as `NoteChanged`. `ApplyLinkUpdatesUseCase.writeIfUnchanged`
  says why a rewrite was not written (`RewriteProblem.Changed` or `NotWritten`; `ifUnchanged` and `invoke` read it as
  before), and `NoteWriter.rewritten` reports the second as `ActionProblem.NotWritten`, with its own message
  ("I could not save …"). Tested in `VaultActionRunnerReviewTest`.
- Found on the way, then fixed: `AddTagUseCase`, as `withTag` before it, looked for the tags under `tags` exactly,
  while `SetPropertyUseCase` writes under the note's own key in any case, so a note whose frontmatter says
  `Tags: reading` got `Tags: scifi` and lost its tag. Both now find a key's block by one rule,
  `FrontmatterBlocks.blockNamed` (any case): the note keeps `Tags: reading, scifi`. `AddTagUseCaseTest` pins it.
