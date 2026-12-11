# Code review of main, 2026-12-11

The developer asked for a whole review of main (98dd69777) while the chat's measurements ran. Seven reviews, one per
area, read the code end to end and listed 74 defects, each with the input that triggers it; seven agents fixed them by
area in one working tree with no build of their own, each with a test that fails without its fix, and the lead built,
tested and committed. What was left, and why, is below; the November review's leftovers are in
`docs/code-review-2026-11-22.md`.

## Fixed

**Chat, the loop and its tools** (12, two in part): a note made of pasted or dictated text keeps it as written (its
`# ` lines in code and later headings, its links to notes not made yet); `change_line` never takes a shorter line found
inside the new text as the line changed; a change of the open note stays beside one of named notes; a note is named by
whole words of its name; a folder name two folders share is asked by its path (moves, counts); past the trash limit
only the trash is taken out; a "none" the task writes is a value; a task box written alone takes the old line's box; a
new line of several lines is refused whichever argument holds it; `[[Note.md]]` and `[[Note|shown]]` are found; "as I
asked" no longer hides the tag written after "with".

**Chat window and models** (12): the reranker is kept while another size installs; a Mac's GPU shares its RAM, so a
model fits from its memory with a GPU and 8 GB more for the system (a 16 GB Mac still gets the Compact model, the
goal of 2026-12-10); a follow-up that fails or is stopped puts the waiting card back; a model failing on clipped pages
ends the turn failed with Retry; three-digit decimals are no thousands in sums; NOT_FOUND counts only alone, never
quoted from code; only the brackets a dropped link left go; a disk error ends an installation failed; one compaction at
a time; a question asked before the history is read keeps it; `args[1]` is no citation; the Spanish strings match the
English ones (a test checks it).

**Core** (10 of 11): frontmatter comment and blank lines survive set, remove and merge; an angle-bracket link renamed
to a name with `#` stays a link; an attachment written at once by two writers never deletes the other's file; inline
YAML lists quote `[ ] { }`; a settings save after a failed read never drops the other keys; a one-line CRLF note stays
CRLF; YAML comments after escaped quotes; strict ISO dates; a memory field cleared in its own section only; a note's
byte order mark kept when a header is added.

**Editor** (9 of 10): an undo never spans a reload from disk (it undid the outside change, then saved over it);
properties typed in the source view and not yet written count as unsaved work; a rename carries the link rewrite onto
the edits typed meanwhile; the cursor follows a reload; a move waits for a save running; a CRLF note joined into one
line stays CRLF; a pasted video's title goes to its own embed; the find bar keeps its match by position.

**Shell, vault and sync** (7, two in part): an import never deletes a folder that was there before it; a bookmark the
chat adds is kept when the tree changes bookmarks; the chat's moves and trashes reach tabs, editors, the graph and
bookmarks (`ChatVaultChanges`); a write or an undo that did not happen is a failed step, never Done; a rename to a
name taken says so; a sync token is kept for the run when the system has no keychain; a folder the plan needs is made
with its parents or fails; an unknown theme fails its step.

**Cards and charts** (7, two in part): two-way cards (`Q:::A`) with the plugin's two-part schedule; nested decks
(`#flashcards/math`); CRLF kept when a card is answered; a moved card found by its question and answer; `~~~` code is
no card; a deck is only a note tagged `flashcards` (not a bullet starting with the word); an unknown canvas node keeps
its fields; a chart duplicated or renamed keeps the change not yet saved.

**Clips, settings and documents** (9 of 10): Forget everything trashes Memory.md through the trash port (it failed on
most vaults); a long-titled section clipped twice no longer loops; a site's root is never fetched as another host's
".md"; sentences keep their dots; an update with too few pages read leaves the section as it is; a deeper clip that
failed leaves the next one at one level; memory settings no longer drop a field waiting to be saved; anchored links,
ports and REST methods are pages; a changed PDF closes its older copy.

## Left, for the developer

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
- Auto-Test 5.2-08 and `MVP_SMOKE_TEST.md` 5.2-08: Forget everything now moves Memory.md to the trash (the system's
  first), not to the vault's `.trash`, so the expected text names "the trash".
