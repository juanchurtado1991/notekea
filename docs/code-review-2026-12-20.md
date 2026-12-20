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

**Outcome S10.** The midnight maths is `LocalMoment.untilNextMidnight`, not on `LocalCalendar`: an interface here
has no bodies nor extensions (`GUIDELINES.md` §1). Outside the editor, the dated history comments of the cards, charts, clips and AI code moved to
`docs/feature-history-notes.md`. Once the other branches of this review had landed, those of core, shell,
settings, tree, sync, query, vault, documents, graph, di and the app's own files followed them (116 comments in 98
files); the chat's and the editor's last ones went to `docs/chat-history-notes.md` and
`docs/editor-history-notes.md`. Tests and the Auto-Test cases keep theirs: they name the finding each case guards.
Dates that are examples (`CalendarDate`), names of documents
(`docs/spikes/2026-11-07-...`), what the code still reads (`ModelSize`'s old "large", the memory's and web sources'
old folder names) or when a source was read (`GitHubLimits`, `FfmpegTool`'s hashes) are not history and stay.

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
- `MarkdownGrammarTest` (Konsist) reads every production file outside `core.domain.markdown` and
  `core.notes.domain.frontmatter`, its comment lines left out, and fails on each concept of the grammar in any spelling
  of a regex (escaped in a quoted string or raw) or of a string call: a heading (`#+`, `#{…}`, `^#`,
  `trimStart('#', ' ')`, `it == '#'`, `startsWith("#")`, `removePrefix("# ")`, a split at `"\n#"`), a list marker
  (`[-*+]` in any order, `\d+\.` or `\d{1,9}[.)]` but never a decimal's `\d+\.\d`, `startsWith("- ")`), a task's box
  (`[ xX]` in any order, `\[x\]`, `"[ ]"`, `"- [x] "`), a quote's marks (`^>`, `^\s{0,3}>`, `(?:\s?>)`,
  `startsWith(">")`), a fence (a string of three or more backticks or tildes alone, three of them in a regex's group,
  `` `{3,} ``, `~{3,}`), a wiki link (`\[\[` escaped or raw, `"[["` or `"]]"` looked for), a Markdown link (`]\(`)
  and a frontmatter's delimiter (`"---"`, `\A---`, `^---`). A tag's `#` alone (`removePrefix("#")`) and a regex of
  HTML (`<[^>]+>`) are none. Proved by one copy of each concept in a new spelling, in a feature's package: the test
  named all eight files, and passed once they were gone.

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
- Kept apart, with why: `MarkdownGrammarTest` reads copies by concept (`GrammarCopies`: a regex holding a Markdown
  token, a literal or a file's constant holding one that a text is matched against, a core constant matched by hand)
  and names four exceptions, none Markdown: `CanvasColors` reads a canvas color `#rrggbb`; `HtmlMarkdown` trims a web
  page's heading anchor `#` off its text and reads a code's language from an HTML class (`language-c#`);
  `SectionLinks` reads an HTML link's `href` up to its fragment. `ChartShown` (chat) and `ChartScript` (charts) each
  read "•", a bullet the chat writes that is no Markdown, because features may not depend on each other;
  `UnderHeadings` reads a setext heading's underline, read nowhere else; `FenceTracker` keeps its own quote and list
  reading, as it follows a list's indent between lines.

- **D1, D2, D6–D8:** this review has no editor items with those ids (the editor's findings are A1–A3, S1–S5 here);
  nothing to do under them.
