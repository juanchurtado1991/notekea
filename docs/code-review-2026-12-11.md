# Code review of main, 2026-12-11

The developer asked for a whole review of main (98dd69777) while the chat's measurements ran. Seven reviews, one per
area, read the code end to end and listed 74 defects, each with the input that triggers it; seven agents fixed them by
area, each with a test that fails without its fix. That pull request (#252, `fix/code-review-2026-12-11`) never
merged: main moved on under it, and the reviews of 2026-12-19 and 2026-12-20 fixed some of the same defects their own
way. The November review's leftovers are in `docs/code-review-2026-11-22.md`.

## Replayed on main (2026-12-21, `fix/code-review-1211-redo`)

The seven area commits were replayed one by one on main (b5f64f92f). A fix was kept only when its defect still
existed: its test was run with the fix taken out and failed, then passed with it. A fix main already had was dropped,
with its test when main's own test covers it. Kept fixes use main's rules where main has one (`FenceTracker`,
`LineMarks`, `MarkdownPatterns`, `ChangeMisuse.isWritten`, `PassageSnippet.SENTENCE`, `WebAddress.withoutFragment`)
instead of the copies the original wrote. Each commit's body lists every fix kept and dropped. `check koverVerify`
passed on the last commit.

Below, **kept** says where the fix lives now; **dropped** says what on main already fixed it.

## Fixed

**Chat, the loop and its tools** (`a33627ca3`: 5 kept, 7 dropped):

- Kept: `change_line` never takes a shorter line found inside the new text as the line changed (`LineMatch`, the
  new text means a line only as written); a change of the open note stays beside one of named notes
  (`ChangeChecks.corrected`); a folder name two folders share is asked by its path in a count (`count`), a folder
  still found by the last names of its path, whole names only ("Projects/Web" is Work/Projects/Web; the first replay
  took only a whole path or a last name); a "none" the task writes is a value (`ChangeMisuse.isWritten`); a task box
  written alone takes the old line's box (`LineEdit` with core's `LineMarks`); a new line of several lines is refused
  whichever argument holds it.
- Dropped: pasted or dictated text kept as written (review 2026-12-19 T4, `Drafted.isKept`; a dictated note stays
  cleaned by that later choice); lines matched by whole words (`TaskMatch.holdsWhole`); a note named by whole words
  of its name (`PointedNote.isNamed`); a shared folder name in moves (`ActionProblem.SharedName`); `[[Note.md]]` and
  `[[Note|shown]]` (`VaultNames.noteOf` reads `MarkdownPatterns.targetOf`); past the trash limit only the trash goes
  (`ChangeChecks.manyTrashed`); "as I asked" hiding a tag (`ChangeMisuse.tagNamed` and its word lists are gone).

**Chat window and models** (`cbdbe9d41`: 9 kept, 3 dropped):

- Kept: the reranker is kept while another size installs (`ModelManagerViewModel` passes `keepsInstalledReranker`);
  a Mac's GPU shares its RAM (`Hardware.sharesMemoryWithGpu`, `ChatModel.fits`: memory with a GPU plus 8 GB); a disk
  error ends an installation failed (`CoroutineModelInstaller`, `ModelFiles.missing`); three-digit decimals are no
  thousands in sums (`SumsChecked`); NOT_FOUND counts only alone, never quoted from code (`AnswerPrompt`, with a new
  core `MarkdownCode` instead of the original's chat-side copy); only the brackets a dropped link left go
  (`AnswerLinks`); a question asked before the history is read keeps it (`ChatKeeping.FIRST_NEW_ID`); an index of a
  name only code writes (`_`, `$`) is no citation, one glued to any other word still is ("iOS[1]", "1990s[2]"), by one rule the check, the drawing and the
  follow-ups read (`CitationMarks`; the first replay skipped every glued `[n]`, so a stopped answer drew "coast[1]" as
  another source); the Spanish strings match the English ones (`StringResourcesTest`, in the core commit).
- Dropped: a follow-up that fails puts the waiting card back (review 2026-12-19 P2, `ChatAnswering`,
  `ReplacedCardTest`); a model failing on clipped pages ends the turn with Retry (`ChatSiteSearch`, `ClipEndsTest`);
  one compaction at a time (`ChatKeeping.compactIfIdle`, `CompactionOnceTest`).

**Core** (`a3a46022e`: all 11 kept): frontmatter comment and blank lines survive set, remove and merge
(`FrontmatterBlocks`, `FrontmatterMerge`); an angle-bracket link renamed to a name with `#` stays a link; an
attachment written at once by two writers never deletes the other's file (`OkioAttachmentStore`); inline YAML lists
quote `[ ] { }` and comments after escaped quotes are cut (`YamlValues`); a settings save after a failed read keeps
the other keys (`PropertiesFileSettingsFactory`); a one-line CRLF note stays CRLF (`NoteDocument`); strict ISO dates
(`CalendarDate.ofIso`); a memory field cleared in its own section only (`MemoryEdit`); a note's byte order mark kept
when a header is added (one constant, `FrontmatterBlocks.BYTE_ORDER_MARK`).

**Editor** (`086fee4be`: all 8 kept): an undo never spans a reload from disk (`EditorSaving.show`); properties typed
in the source view and not yet written count as unsaved work (`EditorProperties.hasPendingSource`); a rename carries
the link rewrite onto the edits typed meanwhile (`EditorRenaming`); the cursor follows a reload
(`CarriedEdit.offsetAfter`); a move waits for a save running; a CRLF note joined into one line stays CRLF; a pasted
video's title goes to its own embed (now in `EditorVideos.giveTitle`); the find bar keeps its match by position.
Editor 2 (very long lists) was left in the original too, below.

**Shell, vault and sync** (`eaa150fa0`: 7 kept, 3 dropped or in part):

- Kept: an import never deletes a folder that was there before it (`discardImport` keeps it, empties it); a
  bookmark the chat adds is kept when the tree changes bookmarks (`TreeBookmarks`); the chat's moves and trashes
  reach tabs, editors, the graph and bookmarks (`ChatVaultChanges`, `FollowChatVaultChanges`,
  `ChatChangeReporter`); a property not written, a folder not made or an undo of a changed text is a failed step,
  never Done (`NoteWriter`, `CannotUndo`), a property the disk refused said as not written, as every other write
  (`NoteWriter.recorded`), not as a note changed; a rename to a name taken says `Exists`; a sync token is kept for
  the run when the system has no keychain (`SyncEngine`); `TrashLast` follows a later rename
  (`RenameEntryUseCase.targetOf`).
- Dropped: an unknown theme fails its step (review 2026-12-20 B5); appended text the disk refuses already fails
  (review 2026-12-20 B6, `NotWritten`); a folder made with its parents (`NoteWriter.createFolder`; only the failure
  check was added).

**Cards and charts** (`c6e07b90e`: 6 kept, 3 dropped):

- Kept: two-way cards (`Q:::A`) with the plugin's two-part schedule (`CardLine.isTwoWay`, `StudyCard.side`,
  `CardScheduleComment`), also when the editor's card dialog rewrites one (`CardLine.rewritten`); CRLF kept when a
  card is answered; a moved card found by its question and answer (`CardFormat`); an unknown canvas node keeps its
  fields (`GhostChartCodec`); a chart duplicated or renamed keeps the change not yet saved (`ChartEditing.saveNow`,
  `ChartFiles`); `CardSchedule`'s comment no longer claims the plugin's exact dates.
- Dropped: nested decks (`#flashcards/math`) and a deck only a note tagged `flashcards` (review 2026-12-20 B8,
  `StudyDeck.isDeck`); `~~~` code is no card (review 2026-12-20 X1, `FenceTracker`).

**Clips, settings and documents** (`3ec085e9f`: 8 kept, 1 dropped):

- Kept: Forget everything moves Memory.md through the tree's trash (`NoteTrash`: the system's, else the vault's
  `.trash`; the hand move failed in a vault with no `.trash` folder, and it replaces main's fix of review 2026-12-20
  B4); a site's root is never fetched as another host's ".md"; sentences keep their dots (`SupportCheck` with
  `PassageSnippet.SENTENCE`); an update with too few pages read leaves the section as it is (`UpdatedSection`); a
  deeper clip that failed leaves the next one at one level (the depth passed along, not kept in `ClipViewModel`);
  memory settings no longer drop a field waiting to be saved, and saves and Forget run one at a time; anchored
  links, ports and REST methods are pages (`SectionLinks`); a changed PDF closes its older copy (`PdfBoxPages`).
- Dropped: a long-titled section clipped twice no longer loops (`WebClipWriter` with `createUnderFreeName`).

## Left, for the developer

Not part of the replay; still open as the original left them.

- **The editor on very long lists** (editor 2): every keystroke in a 3,000-line list with no blank line costs about
  10^8 steps. The fix caps the window the live preview works on (split long blocks around the cursor in `NoteBlocks`)
  and looks offsets up by prefix sums, checked with a measured benchmark.
- **The text cache and same-size edits** (core 6): a note rewritten at the same size within the file system's time
  resolution keeps its old text. Re-reading notes modified in the last two seconds changes caching for every saved
  note; a design decision.
- **A change of marks only** (chat 8, second half): "## Ideas" → "### Ideas" is refused as "already reads so", as a
  test and a comment say on purpose. Say whether a heading's level is a change of its line.
- **A folder and a note of one name** (chat 11): a count still takes the folder.
- **Undo of a folder a plan made** (shell 8): needs an "is empty, hidden files too" check the ports lack.
- **The sync token with no keychain** (shell 6): kept for the run only, and nothing tells the person; a new
  `SyncError` with its strings.
- **The theme's undo** (shell 9): the show tool applies the theme before the runner, so the runner has no "before".
- **A PDF open in a tab on Windows** (clips 10): the file stays locked while it shows; loading it whole costs memory.
- **The plugin's own scheduling** (cards 7): it spreads due dates at random and credits late reviews, so it cannot be
  matched exactly; the comment that said it was is corrected.
- **Plugin fields of a canvas** (cards 8): fields Notekea does not know are dropped on save; keeping them needs the raw
  JSON merged.
- **A chart renamed from the tree within 600 ms of an edit** (cards 9): the charts view does not hear of it.

## Tests whose expectation changed

- `EditorSelfLinkRenameTest`, "edits a save could not write stay on top of the rewritten file": it expected the
  buffer to keep the old `[[Arepas]]` after a rename, the very loss editor 4 fixes; it now expects the rewritten link
  beside the edits.
- `MemorySettingsViewModelTest`: main's "everything forgotten twice on one day is kept twice in the trash", which
  checked the hand-built `.trash/Memory <date>.md` paths, is replaced by "Forget everything twice in a day trashes
  the note both times", which checks the trash port.
- Auto-Test 5.2-08 and `MVP_SMOKE_TEST.md` 5.2-08: Forget everything moves Memory.md to the trash (the system's
  first), not to the vault's `.trash`, so the expected text names "the trash".
- Signatures only: `OkioVaultFileSystemTest` (`keepFolder`), `CompactionOnceTest` (`keeping.load()`),
  `ModelSetupTest` (the `Hardware` field).
