# Notekea — Roadmap

The MVP is a desktop app (Windows, macOS, Linux) that answers one promise:

> Open your Markdown folder and, without configuring anything, Notekea shows which notes are related and answers
> questions about them citing the exact paragraph. Everything on your computer.

Milestones are delivered in order. Each feature is one branch and one pull request, with granular commits
(see `GUIDELINES.md`); the suggested
branch name is given next to it. Estimates assume one developer and are meant for planning, not as promises.

## Product principles

- **Notekea never modifies a note without an explicit user action.** Semantic relations are shown, not written:
  the related notes panel suggests connections and the user turns one into a real `[[link]]` with one click.
- **Obsidian compatibility:** a vault edited in Notekea stays valid in Obsidian and vice versa. Obsidian-flavored
  Markdown (wiki links, embeds, callouts, tasks, frontmatter properties) is supported. When `.obsidian/` exists,
  its settings for attachments, daily notes and templates folders are honored, and Settings → Files writes them
  there (5.2).
- **Local only:** see the privacy rules in `GUIDELINES.md`.

**Closing a milestone:** every milestone ends with its **performance pass** (its last item: 1.18, 2.9, 3.7, 4.3, 4.8,
5.4), and it is done when all its items are ✅; the next one then starts. 4.3 and 4.8 were moved into 5.4 by the
developer on 2026-11-11, with videos and all of M5 in one pull request before the single release run.

**One QA run before the release (decided with the developer, 2026-11-04):** after M1's, the only QA run is the release
run, between 5.4 and 5.5, on Windows, macOS and Linux. It covers every case of `MVP_SMOKE_TEST.md`, so
it needs one or two weeks for the run, its fixes and a new build. Until then each feature keeps its local smoke test
and its Auto-Test cases, which CI runs on the three systems, and two checks cover what those cannot see: a packaged
app that installs and starts on each system every night (2.13), and the developer installing the app on Windows and
macOS for half an hour at the end of M3, to see the chat answer there (no QA run, no release candidate).

**Performance pass** (`GUIDELINES.md` §8, `docs/performance.md`): the milestone's **automated smoke runs** (below)
drive the real app through its cases on the smoke data while memory is sampled, so each pass profiles where the
memory goes (resident memory, Java heap, native and Skia memory, per scenario), how much the app holds when idle
(after one and ten minutes with a vault open), how memory returns after notes, tabs and vaults are closed, startup
time and typing latency. The numbers go in `docs/performance.md`, next to the previous milestone's, and are checked
against the budgets of 5.4; what grew or leaks is cut in the same pass.

**Automated smoke runs:** whenever smoke cases are added to `MVP_SMOKE_TEST.md`, the cases a script can drive are
also added as automated runs of the real app (the infrastructure is built in 1.16 for every M1 case). They catch
regressions on every run and are the workload each performance pass measures; the manual smoke test keeps what only
a person can judge (looks, feel, the operating system's own dialogs).

**Status tracking:** features are never removed from this file. Each feature title carries its status —
⬜ not started, 🚧 in progress (branch open), ✅ done (with its pull request), ↪ moved into a later item — and the table
below counts them.
`CHANGELOG.md` records what changed; this file records what is planned and what is left.

| Milestone | Goal | Estimate | Status |
|---|---|---|---|
| M0 — Foundation | Project setup, tooling, guidelines | Done | ✅ |
| M1 — Vault and editor | Open a folder, browse, read and edit notes with Obsidian-level essentials | 3.5 weeks | 18 / 18 |
| M2 — Indexing, links and related notes | Color themes, local embeddings, hybrid search, related notes, backlinks, graph, vault queries and tasks, packaged check | 5 weeks | 13 / 13 |
| M3 — Chat with citations | Local LLM, model download, RAG chat with citations, verified answers, deep answer mode, questions in plain words, actions from chat | 7 weeks | 10 / 10 |
| M4 — Git sync | Optional commit / pull / push of the vault | 1 week | 2 / 2 (4.3 moved into 5.4) |
| M4b — Sources, study cards and agent | Web clips, documents, study cards, agent mode, videos | 10 weeks | 4 / 5 (4.8 moved into 5.4) |
| M5 — Release | Onboarding polish, performance and memory, packaging, first public release | 1.5 weeks | 0 / 5 |
| Post-MVP | Extensions (Koog + MCP), mobile, repositories, more | — |

---

## UI overview

### Layout

One main window with three resizable panes, a status bar and the native window frame, the same on every system, with no
menu bar (`PLATFORM_GUIDELINES.md`).

```
┌────────────────────────────────────────────────────────────────────────────────────┐
│ (native title bar)                                                                 │
├──┬─────────────┬──────────────────────────────────────────┬────────────────────────┤
│N │ Vault ⇅ ⌄ – │ ╭Pricing ✕╮ 2026-10-23 •│ plate.png  ⌄ + │ Chat                 – │
│▤ │ BOOKMARKS   │──────────────────────────────────────────│                        │
│▢ │   Roadmap   │    🗀 Projects                            │ What is left to decide │
│🔍│ FILES       │    Pricing ideas                     ☆   │ about pricing?         │
│📅│ ▾ Projects  │    ╭ Properties 2 ──────────────╮        │ The price, after [1].  │
│  │   Notekea   │    │ tags  product  status draft│        │                        │
│  │ ▾ Journal   │    ╰────────────────────────────╯        │                        │
│  │   2026-10-23│    Edit Preview   [H B I│🔗 #│☑ •│▦│⋯] 🔍│ Ask about your notes…  │
│  │             │    > [!tip] Start simple                 │                        │
│⇄ │             │    - [x] Compare competitors             │                        │
│ⓘ │             │    - [ ] Decide price                    │                        │
│⚙ │             │    ![[chart.png]]                        │                        │
├──┴─────────────┴──────────────────────────────────────────┴────────────────────────┤
│ ⇄ Vault › Projects › 🗎 Pricing ideas              8:7 │ 236 words │ ✓ Saved │ 120 %│
└────────────────────────────────────────────────────────────────────────────────────┘
```

- **Sidebar** (default 340 dp, as wide as the outline panel, min 200, collapsible with `Mod+\`): the vault's name with Sort, Expand all, Collapse
  all and Minimize, bookmarks, folder tree. A tool rail on its left (Files, Side panel, Search notes, Today; Open another vault, About and Settings at its bottom; 1.14)
  stays when it is hidden (1.11).
- **Editor** (flexible, min 480 dp): tab bar (browser-style tabs, an unsaved note's tab marked with a dot), the
  note's folder (a click shows it in Files), its title and star, properties, the toolbar (Edit | Preview and the
  formatting capsule, always one line), Markdown content. The page takes 70 % of the pane, between 760 and 1100 dp,
  and the whole window zooms with `Mod+=` / `Mod+-` / `Mod+0` (1.14). Without tabs it offers Find a note, New note,
  Today's note and Search in notes. Can be split into two panes side by side.
- **Right panel** (default 340 dp, min 280, collapsible with `Mod+Shift+\`): the **chat** (3.3), alone since
  2026-12-18. What its Inspector showed is on the note itself: the **outline** as a row of dashes at the page's right
  edge, which opens a card of its headings; **Linked from**, **Mentioned without a link** and **Related** at its foot;
  and **Note info** in the line under its title, with its table on hover. The graph shows the selected note in a card
  over its map.
- **Status bar** (24 dp, since 1.14): where the user is (the vault, the folders and the open file, each shown in Files
  on a click) on the left; on the right the work in progress with a thin progress bar (the vault's first scan, then
  indexing), and for a note the cursor's line:column in the file, its words and whether it is saved (its line endings
  and encoding left out since 2026-12-05: a note keeps them as they are, and they mean nothing to most people); last, the zoom while it is not 100 % (a click resets it). Then indexing progress, model state
  and sync state join it (M2–M4). Each of those is clickable and opens its
  detail (indexing log, model manager, sync panel).
- Below 1000 dp of window width the right panel becomes an overlay; below 760 dp the sidebar does too.

`Mod` = Cmd on macOS, Ctrl on Windows and Linux.

### Design tokens

Notekea has its own visual identity, identical on every platform: a vivid **cobalt blue** for actions and selection
and a **tangerine** accent, its complementary color, that keeps a nod to the kea's orange underwings. All values live
in the theme; composables never hard-code colors. Typefaces approved on 2026-10-23; the palette was chosen the same
day after two earlier versions (saturated olive and orange, then sage and terracotta) were judged too dull. The table
below is that first palette, which the logo keeps; the app's themes are in 2.12.

| Token | Light | Dark | Use |
|---|---|---|---|
| `primary` | Cobalt `#1F5BD8` | `#7FB0FF` (dark text on it) | Primary buttons, selection, focus ring, links |
| `primaryContainer` | `#DCE7FD` | `#16294D` | Selected list items |
| `accent` | Tangerine `#FF7A45` | `#FF9A6B` | Citations, highlights, "new" badges (dark text on it) |
| `background` | `#F7F9FC` | `#0C111A` | Window background |
| `surface` | `#FFFFFF` | `#141B26` | Panes, cards |
| `onSurface` | `#141A24` | `#E6EBF3` | Body text |
| `muted` | `#5D6676` | `#94A0B3` | Secondary text, placeholders |
| `outline` | `#D6DDE8` | `#273142` | Borders, dividers |
| `error` | `#B3261E` | `#F2B8B5` | Errors, conflicts |

- **Typography:** one bundled UI typeface (Inter, SIL OFL) for UI and editor body; a bundled monospaced typeface
  (JetBrains Mono, SIL OFL) for code blocks. Scale: 12 / 14 (body) / 16 / 20 / 28. Since PR E (2026-12-04) a note's
  text and a page's title are read in Noto Serif (SIL OFL), the interface staying in Inter.
- **Spacing:** 4 dp grid (4, 8, 12, 16, 24, 32). **Corner radius:** 6 dp controls, 10 dp cards.
- **No menu bar:** the UI is the same on the three systems. Commands live in the tool rail, the toolbars and their
  shortcuts, listed in About. macOS's own app menu keeps About, Settings and Quit (`PLATFORM_GUIDELINES.md` §4).
- **Motion:** 150–200 ms for panel open/close; no animation longer than 250 ms; respect "reduce motion": the setting
  in Settings → Appearance or the system's turns animations off.
- **Themes:** light and dark, following the system by default; since 2.12 also chosen in Settings → Appearance,
  with seven color themes, Sky the one it starts with (Workspace Blue until PR E, now named Harbor). PR E replaced six and
  reshaped the look around them: the brand's blue on the open tab, unsaved dot and chosen selectors, Tasks as one grouped
  list, Settings titled in the serif with a gray ✕, a quieter status bar (`docs/history.md`, "Premium themes").
- **Accessibility:** WCAG AA contrast for text, every action reachable by keyboard, visible focus ring,
  semantics for screen readers on all interactive elements.

### UI states

Every screen and panel defines its **empty**, **loading**, **error** and **content** states. They are part of the
MVI `State` and covered by reducer tests.

---

## M0 — Foundation ✅

Project skeleton, version catalog, ktlint with custom rules, Kover, pre-commit hook, CI on three OSes, guidelines,
platform guidelines, community files. See `CHANGELOG.md`.

---

## Done milestones: M1 to M4b

M1 (vault and editor), M2 (indexing, links and related notes), M3 (chat with citations), M4 (Git sync) and M4b
(sources, study cards and agent) are done ✅. Their item numbers keep their meaning everywhere they are cited; what
each item shipped is in `CHANGELOG.md`, and its full spec in git: `git show a0e0d688f:docs/roadmap/M<N>.md`.

## M5 — Release

### 🚧 5.1 Onboarding — `feature/videos` (built, in [notekea#142](https://github.com/juanchurtado1991/notekea/pull/142): an Apple-style welcome sheet over the welcome screen, the sample vault shipped)

First run flow, three steps, skippable at any point:

1. **Welcome:** what Notekea does in one sentence and the privacy promise ("The AI runs on this computer. Notes leave
   it only if you turn on sync.", reworded on 2026-11-11 because sync sends them to the repository).
2. **Choose your notes:** open folder / create vault / use the sample vault.
3. **Get the AI:** recommended model for this machine's RAM, download in the background while indexing starts.
- **Import from a repository (the developer, 2026-11-14):** the welcome screen's third action, where Open the sample
  vault was (the first-run welcome still offers the sample). A panel in place, as Create a new vault's: Repository
  address (HTTPS, or `file:` for a folder), Token (only for a private one, kept in the keychain), Folder name (it
  follows the repository's name until typed) and Location. `ImportVaultUseCase` checks the address before making
  any folder, never writes into a folder that holds files, and takes away what it made when the repository cannot
  be brought or the import is cancelled; the notes come through the sync feature (`VaultImporter`,
  `SyncVaultImporter`), so the vault opens already syncing. Problems are said under the field they are about
  (`ImportProblemPlace`). Case 1.3-11.

- **The app says what it needs (2026-12-29, `feat/says-what-it-needs`):** no model is recommended to a computer none fits
  (`RecommendModelUseCase` gives none; the catalog's least memory is 16 GB), and the AI step says so, with Start and no
  download. Before, it was told the smallest fitted. The size offered counts the search model, a computer with no
  graphics card found is told answers will be slow, the chat is labelled Beta, and the notes step says what of Obsidian
  does not work. Case 3.1-06.
- **A model with its search part missing (2026-12-30, `fix/review-chat`):** `ModelStatus.Incomplete`, with the size of that
  part and its download, as the chat cannot start without it. The memory of a computer is what its
  system says is installed (`InstalledMemory`), as the graphics take a part of what is seen.

### 🚧 5.2 Settings — `feature/videos` (built, in [notekea#142](https://github.com/juanchurtado1991/notekea/pull/142): macOS System Settings style, General, Editor, Files, Shortcuts, About, and Spanish)

`Mod+,` opens Settings (the dialog the tool rail's Settings opens since 1.14, with its sections marked "Coming soon")
with sections: General (language, open last vault), Appearance (mode and color theme, built in 2.12), Editor (font size, line width),
Files (attachments folder, daily notes folder and date format, templates folder), AI (model manager, chat scope default),
Sync (M4), Shortcuts (read-only list), About (version, licenses, privacy statement).

Decided with the developer on 2026-11-11:

- **Language:** the whole interface also in Spanish, with English, Español or the system's language in General.
- **Files:** settings are written to the vault's `.obsidian/` files, the ones Notekea already reads, so Obsidian and
  Notekea agree.
- **Renames:** they update links without asking, as decided in 1.x; there is no "ask" setting.
- **Spell check:** moved after the MVP.
- **Designs:** 2–3 rendered designs per new section, picked by the developer before they are built.
- **Revised by PR E (2026-12-05, option C):** each section's title in the notes' serif on the left, the ✕ gray on the
  title's row (it was the one red icon), the chosen section on a faint wash with its icon in the accent, groups of more than one
  setting named, and the AI model section on the same page as the rest.
- **Already in Settings since #140:** Ask about Settings beside the dialog. Every setting has a `SettingsPlace` the chat
  opens and makes blink, so each new setting here gets one (GUIDELINES §15).
- **Revised 2026-12-18 (the developer):** with no model that can answer (none, not enough memory, failed), Ask about
  Settings shows the chat's notice with Choose a model in place of its field, as the chat does; Sync's steps stay.

Built in #142:

- **Spanish:** every string of the interface has a Spanish version (`values-es`), switched live, without losing what the
  screens hold. The chat's replies keep following the question's language. The tests run in English whatever the
  computer's language.
- **The chat's lines in any language (2026-12-21, `refactor/redundancy`):** its cards, steps and buttons come from the
  resources of the question's language (`ReplyLanguage.tag`, `replyString`), in English when it has none. Before, each
  had a Spanish twin under an `_es` key and the code asked "is it Spanish?". A new language is a `values-<tag>` folder.
- **One rule for each thing the app decides (2026-12-22, `refactor/redundancy`):** what the chat must read before it
  answers, whether a new note repeats another, which sites are trusted and what is private are decided once, the last
  two asked of the model instead of a list of words. Text no disk takes is kept aside and asked about before closing, and
  forgotten once saved. The web's search never carries a file dropped on the chat, and a page that states its
  publication date has no section but the pages under it, unless it was clipped as one before.
- **What is typed is never lost on the way (2026-12-22, `fix/main-review-1222`):** a title or property not confirmed is
  kept on closing or on opening another note; every write over a note's text is checked and written under one lock per
  note; a sync commits what was saved while it downloaded before it merges; a canvas keeps the members Notekea does not
  know. In the chat, a new note's changes follow it to another folder or leave the card with it, a document renamed
  keeps its extension, and a pasted text split into notes keeps every part. A file or folder named after a title never
  starts with a dot nor ends in one.
- **Writes, names and links have one rule each (2026-12-22, `fix/main-review-2`):** saving, moving, trashing and a
  sync share the locks of a note (`NoteLocks`), so none makes a note again where it was; a canvas is saved only over
  the text it was read from, else beside it as `Name (unsaved).canvas`; names are compared by `nameKeyOf`, whatever
  their case and however their accents are written; a property is read and written under one name
  (`PropertyKeys.isSame`); every link outside goes through `LinkOpener`, which opens the web, mail and Obsidian,
  refuses files and asks about any other app, and every file through `KnownFileOpener`, which only shows in its folder
  a type Notekea does not know; a sync sees of the computer's Git settings only what it needs (`JGitSettings`). In the
  chat, the steps of a card follow a note through its moves (`PlanPaths`), and what it is changing ends before the
  vault closes.
- **What keeps the person's data (2026-12-30, `fix/review-data`):** every small file of Notekea's own (settings, chats,
  drafts, posters) is written by one `writeWhole`, on the disk before it takes the file's place, and one that cannot be
  read is set aside by copying it (`setAside`), never written over. The settings keep a copy of the last save, which is
  read when the file is damaged or gone, and the person is told (`SettingsHealth`, `DamagedSettingsNotice`). On Windows
  a copy goes to the vault's `.trash` first, and leaves it only when the Recycle Bin of that drive has one entry more
  with its bytes (`WindowsTrash`, `WindowsRecycleBin`). A damaged search index has its own error, `Damaged`, and is rebuilt once. A
  clipped section writes its pages first and an index of those written. In the chat, a refused trash is `NotTrashed` and
  a vault that cannot be read `VaultUnread`.
- **Leaving a vault, days, links and clips have one way (2026-12-22, `fix/main-review-3`):** a vault is left only
  through its close guard, opening another one too (`WelcomeViewModel.leaving`); a wiki link is written for the note
  that holds it (`LinkResolver.linkTo(path, source)`), which may be relative; a day with no year is settled by
  `YearlessDay`; what a tool cuts short says so (`CutList`); a second change of a line in one card starts from what the
  first leaves (`PlannedLines`). A clipped note says which article it keeps (`article-hash`), so an update never writes
  over what the person wrote. With Automatic sync off nothing moves until Sync now, and the refs of another repository
  are never taken for this one's.
- **What the model could say in fixed forms, left out (2026-12-25, `fix/races-and-refusals`):** days as codes, a reply's
  language named by the model and sources cited by number were built, measured against main and lost, so the chat stays
  as it was (the figures are in `docs/HANDOFF.md`). From that work, a note changed on disk right as it opens is noticed,
  and two races of the Auto-Test are fixed (cases 1.15-01 and 2.11-01). A third, on 2026-12-30: its gestures are sent
  from the UI thread, as a person's are (case 1.11-15).
- **What was just changed is kept on closing (2026-12-26, `fix/flaky-tests`,
  [notekea#334](https://github.com/juanchurtado1991/notekea/pull/334)):** closing the window or the vault waits for the
  sort, the side panel and the tabs to be saved, a tab renamed by the close itself too. A drawn Markdown text stays on
  screen while its change is read, and takes no click meant for the new one. The tests that failed at random on CI are
  fixed at their causes.
- **Rules of the chat, prevented before (2026-12-25, `refactor/chat-rules-14`):** a rule that holds the model's
  call back costs a step and hides a design that lets the error happen. Ten more of the 24 go, as the code does it,
  the wrong option is not offered or the person is asked: one end is offered at a time, the loop reads the page and
  the note meant, the namesakes of a note are not shown, and the country of a shop is asked, with a button for
  anywhere. Three go as the result is no lower without them, and one as a note read now gives the lines of the notes
  on its topic. One is cut to what is written into a note, and one to a question whose words fit several notes.
  Eight stay. A figure no tool gave had gone for an answer, and came back on 2026-12-27, as two answers gave a total no
  one worked out. The decision on each, with its measurement, is in `docs/HANDOFF.md`, and a new check must say why its
  error cannot be prevented before (`GUIDELINES.md` §16).
- **What the chat still corrected or listed in words (2026-12-25, `refactor/chat-checks-27`):** the checks of the tools,
  of the end of a turn and of the writers were looked at one by one, and prevented, asked of the person or the model, or
  kept with a reason. Gone are the lists of countries, of the guide's words, of common words, of words for "a note" and
  of endings; a tool has one name everywhere; the memory is given whole up to 3,000 bytes, but to a step that may search
  the web; a text given to be noted is not lost; of several notes that fit, the person picks. What the chat said before
  proves no day, value or figure (2026-12-27), but what the person wrote, in any words, or accepted when asked does; all
  that is left out of a card is said; and an answer with a figure nothing backs is asked for again without it before the
  conclusion takes its place. An answer is not written again for what the request itself says, and notes that no value
  of a property tells apart are given, said not to be filtered by it. The lists for days and for languages stay, and so
  do the five files that mend the links the model writes. The decision on each is in `docs/HANDOFF.md`.
- **No list of words decides outside the chat (2026-12-23, `fix/word-lists`):** a list works only in the languages
  somebody thought of. A daily note's names come from the system's calendar in the languages the vault already uses
  (`DailyNoteLanguages`); a clip's surroundings are told by the page's tags, roles and links
  (`HtmlArticleExtractor`), and a clip says which version of that reading it has (`ArticleMark`); the setting
  asked about is chosen by the model (`FindSettingUseCase`); a note's words are read into one field by Lucene's analyzer
  of the note's language (`NoteLanguages`), told by Lucene's own common words; a name joined by an apostrophe is a
  mention; a yes or no is YAML's, or a kind of card the model names (`CardKind.YES_OR_NO`); an amount the chat answers
  is read by a person, and by a program when it is asked in digits (`ChatAmountCases`); and since 2026-12-26 the
  Auto-Test tells a Spanish reply by its language (`WrittenLanguage`), not by three words. Since 2026-12-28 a day is
  read and written in the digits of any script (`ScriptDigits`), and the computer's language is the one it started in,
  not the app's (`ComputerLocale`); Today asks before it makes a note beside one that may be today's and cannot be read
  for certain (`PossibleDays`), as with a month named as only a country does, and so does the chat's card that writes in
  today's note, the answer being for the day it was asked on. Left, with the reasons, in
  `docs/history.md`, "Word lists outside the chat 2026-12-23".
- **Fewer lines (2026-12-29, approved by the developer on 2026-12-22, `chore/less-lines`):** previews of whole screens
  alone, up to two parameters on one line, comments at the minimum and models without the `Dto` suffix. The app does the
  same. Small files are not joined, as the developer decided.
- **Folders as modules (2026-12-29, approved by the developer, `chore/folders`):** each feature in `feature/` and each
  part of `core` on its own, with none that uses another in circles, checked by Konsist. No Gradle modules, as decided.
- **Text kept right (2026-12-29, the developer's approval of the review's points 13 to 32, `fix/text-kept-right`):**
  what is saved from the web, written in cards and templates or found by a search no longer loses or changes text by
  a rule made for one case. A query has `at least` and `at most`; a section's index gives each page's address, by which
  a deleted one stays deleted; accents fold by Unicode, not by a list; and one resolver says which file an embed shows,
  opens and follows on a rename. Case 3.8-01 is revised. An entry being named in the sidebar stays there
  when a tree read before it was made arrives (case 1.4-04). The causes: `docs/history.md`, "Text kept right
  2026-12-29".
- **Web pages read by a browser alone (2026-12-28, the developer's decision, `feature/web-browser-4`, #441):** a
  download of the page gave nothing of those that write themselves with JavaScript. The Chrome, Edge or Chromium of the computer
  reads them, in the chat and in the clips, or Chrome's headless shell, which the chat, the clip dialog and Settings →
  General offer to download. No second way is kept. The article is taken by what the page marks (`main`, its title),
  so lists, tables and data stay. The list of a web search is still asked for without it. When none of the pages
  ticked in the chat can be read, the app says why and offers the sources left. Cases 4.4-09, 4.4-10, 4.7-20, 5.2-10.
  The chat's boxes show what they tick (`NotekeaLabeledCheckbox`).
  Since 2026-12-30 (`fix/browser-start-on-mac`) those browsers make no copy of themselves on a Mac: one that ended
  could take down another that was starting, and the page was told as failed. Closing one also ends the programs it had
  started, and one that dies is known at once.
- **Every web link the chat writes is checked (2026-12-29, `fix/cited-links`):** an address copied wrong into a note led
  nowhere, and links seen inside a page stood as its sources. The code holds each link of an answer, a new note, a text
  added, a task, a changed line, a property or a study card to the addresses the turn knows (`WebLinks`): what it opened
  or saw, and what the person wrote. It decides by where an address is from, never by how alike two are, and takes no
  word away. A source copied wrong leads to the opened page that says its line (`fix/text-kept-right`).
- **Tests that check (2026-12-29, `fix/tests-that-check`):** the cases that passed with a wrong app (1.13-02, 2.7-01,
  4.2-05, 4.7-01), the check of 1.14-02 that did and those that failed at random (1.4-04, 1.13-04, 1.18-04, 2.7-01,
  2.11-01) look for what they mean, with no longer wait. A test runs again when a file it reads changes, the nightly
  build keeps no result of the day before, a merge does not cancel main's checks, and the commit hook changes nothing.
  The agents' instructions left the repository. What each was: `docs/history.md`, "Tests that check 2026-12-29".
- **No text or file is lost on the way (2026-12-29, `fix/no-lost-text`, #445):** the first of the pull requests that
  mend what a review of the whole app found. What cannot be saved yet is a draft on the disk at each autosave. A page the
  browser had not finished loading (`FetchedPage.isWhole`) never replaces a copy. **Revised (4.2):** a pull with two
  names that differ only in case stops on a disk that does not tell them apart (`CaseTwins`). A note is read
  and written by its exact name; only the folders of the settings are looked for in another case (`placeOf`). Causes:
  `docs/history.md`, "Lost text 2026-12-29".
- **Ghost 1.3.6 (2026-12-29, `chore/ghost-1.3.6`, asked for by the developer):** it reads a text with accents and an
  escape right by itself, so the three places that went round that fault (charts, the model's replies, the browser's
  messages) ask Ghost for it.
- **Sync loses nothing (2026-12-29, `fix/sync-loses-nothing`), revises 4.2:** a pull merges in memory (`JGitMerge`) and
  writes only the files that change, never over one that is not as Git knew it (`VaultMove`); cut short, it is finished
  by the next sync. A file grown past 100 MB stays in the repository as it last fitted. A folder that cannot be read
  stops the sync, and several files gone without the app are asked about, in a banner and a dialog (`MissingNotes`,
  `GoneDialog`). The version of a conflict not kept goes to the vault's trash. A token the keychain refuses is told.
  Bookmarks are waited for on closing. What another program saves during a sync is kept (`MoveRoom`), and a commit trusts
  no length nor time a program can set (`VaultFiles`, `SeenFiles`). What `.gitignore` keeps out stays out when another
  device, the person or their Git changes it, until they say otherwise in a dialog (`IgnoreReader`, `SeenRules`,
  `KeptHereDialog`), and two Notekeas and the person's own Git take turns (`VaultHold`). A repair undoes only what it
  knows whole, and leaves the rest to Git (`SyncError.LeftByGit`). Causes: `docs/history.md`, "Sync loses nothing
  2026-12-29".
- **Git settings read whole (2026-12-30, `fix/sync-second-commit`), revises 4.2:** a sync and the threads JGit starts
  share one copy of the person's Git settings, and it was emptied and filled again each time it was loaded.
  `JGitSettings` now changes it at once. A vault that cannot be read is `SyncStatus.Unknown`, never up to date; it is
  looked at twice before it is told, shown as syncing meanwhile, and again at each interval, as is a folder that cannot
  be read (4.2-13). Causes: `docs/history.md`, "Git settings half
  read 2026-12-30".
- **Notekea QA in Spanish (the developer's decision):** the manager (Test Buddy's `TesterLanguage`), the 95 manual
  cases and the testers' guides. Notekea QA starts in Spanish, and the automated cases run in English.
- **macOS redesign (the developer's approval of the HIG review, 2026-11-11):** the picks and the dependency audit are in
  `docs/history.md`, "macOS redesign". It covers macOS's type scale, the sidebar's and chrome's colors, the source list,
  push buttons, a unified title bar and a menu bar on macOS, the chat as a document, macOS's alert, springs and the
  system's accent color. The window buttons stay the system's own on every platform.
- **Web sources in General (the developer, 2026-11-14):** the update of the web sources was in General and was not
  found, so it is General's first group, titled Web sources: Update on their own (Never, Every day, Every week,
  Every month), Last update (Never, Today, Yesterday, N days ago) and Update now, which runs the folder's update
  without its dialog, since Settings covers the window. The vault tells the window (`WindowWebSources`); with no
  vault open only the frequency shows. Case 5.2-07.

- **Problems said plainly (2026-12-29, `feat/says-what-it-needs`):** a sync error is told by the type of its cause
  (`JGitErrors`, `SyncError`) and said in a sentence with what to do (`SyncProblem`); Git's own words are folded under
  Technical details. About has Report a problem (`ReportProblem`), which copies the version and the system, never the log,
  and opens the repository's bug form. The privacy text lists every use of the network. Case 5.2-11.
- **FFmpeg asks first (2026-12-30):** a video over 100 MB asks before the video tool is downloaded, with its size and
  from whom; Not now adds nothing (`VideoToolQuestion`). Videos dropped together are asked about once, and leaving the
  note answers no. Case 4.9-06.
- **What an independent review found (2026-12-30):** a model in use that no longer fits is told apart from a computer
  that fits none (`LlmError.ModelTooLarge`); a file that cannot be read or saved and a push turned down keep Git's words
  in the details; importing a repository says its problem as fully as Settings → Sync; the welcome says what Beta means.
- **Typing over hidden marks (2026-12-30, `fix/review-screens`):** what is typed, pasted or put by a button over a
  selection with a link or part of a format goes where the selection was, and what it cuts keeps its marks whole. One
  place turns the change into text and cursor (`MarkEdit.on`), checked with 3,000 random selections in the real field.
- **The rest of the review of the screens (2026-12-30, `fix/review-screens-2`):** a dialog open over a piece of the note
  holds its place (`EditorTextEdits.hold`); the first steps show the welcome's errors; every box of a task is laid out
  as an empty one; a shortcut can have `alternates` and the one shown is on every keyboard (Files Mod+Shift+E, side
  panel Mod+Shift+L, zoom in Mod++); a field being typed in keeps its text when its value changes; the autosave waits 5
  seconds at most; and smaller ones in the graph, the properties, the embeds, the conflict banner and Settings, Files.

### 🚧 5.3 Packaging — `feature/videos` (built, in [notekea#142](https://github.com/juanchurtado1991/notekea/pull/142): `.github/workflows/release.yml` and the README's Install and First launch)

GitHub Actions on tag `v*`: build `.dmg` (macOS), `.msi` (Windows) and `.deb` (Linux), attach them to a GitHub
Release with checksums. Since 2026-12-29 (`chore/ready-to-release`):

- the tag is the only source of the version (`GUIDELINES.md` §8, "Versions"): About, crash reports and installers;
- the release is a draft, with its section of `CHANGELOG.md` as notes, until the developer publishes it;
- Settings > About has "Check for updates", which asks GitHub only when it is clicked;
- the nightly also installs over the oldest version published (m1-rc1), checks that the new one is what
  is installed, that its vault and settings are there, and that the licenses are in the installed app;
- since 2026-12-30 (`fix/review-build`) the `.deb` asks only for what the app itself needs, whatever system builds it,
  so that it installs from Ubuntu 22.04 and Debian 12 on, and the nightly installs and starts it on both, on Ubuntu
  24.04 and 26.04 and on Debian 13. The machines of GitHub are named by version, never `latest`, but in `ci.yml`;
- since the same day (`fix/review-build-2`) the installers carry only files that Git holds, and Notekea QA only the
  vaults its cases use.

- **Unsigned builds:** the MVP is not code-signed, to keep it free of paid certificates (an Apple Developer account
  and a Windows code-signing certificate cost about 300 USD a year together). Linux needs no signature.
- **First launch:** the README has a "First launch" section per OS, with what the system shows and how to open the
  app anyway: Windows SmartScreen ("More info" → "Run anyway") and macOS Gatekeeper (System Settings → Privacy &
  Security → "Open Anyway"), as the QA guides explain it.
- **Later, when there are users to justify it:** free signing for open source projects (SignPath Foundation) for
  Windows, and an Apple Developer ID with notarization for macOS. Neither blocks the release. A signed Mac app also needs the
  entitlement `com.apple.security.device.audio-input`, or Meetings (5.6) hears no microphone.

- **Licences and presentation** (2026-12-29, `feat/notices-and-readme`):
  - **Licences:** each installer carries `licenses/LICENSES.txt`, written by the build (`writeLicenses`) from the
    libraries it ships, the texts kept in `app/packaging/licenses` and what is downloaded later. Settings → About →
    Open licenses opens it (case 5.3-01). A library with no known licence fails `check`.
  - **`PRIVACY.md`** and the README for people who are not technical. The README's pictures go with the release.
  - **Screen readers on Windows:** the runtime carries `jdk.accessibility`; `checkRuntimeModules` guards it.

### 🚧 5.4 Performance and memory — `feature/videos` (measured on Linux in [notekea#142](https://github.com/juanchurtado1991/notekea/pull/142); Windows and macOS in the release run)

M5's performance pass, the last one (see "Closing a milestone"). Notekea should run well on the laptop a
non-technical person has (8 GB of RAM), and its chat on one with 16 GB (the developer, 2026-12-29: the chat's smallest
model is a 12B, so with 8 GB everything works but the chat). With the whole app built, measure it on the reference machines (Windows,
macOS, Linux) with every automated smoke run and cut what the numbers point at, starting from the passes of 1.18,
2.9, 3.7 and 4.3.

- **Memory budgets** (whole process, the Sample Vault and a 1,000-note vault):

  | Situation | Budget |
  |---|---|
  | Editor only | < 400 MB |
  | Indexing or searching (embedding model loaded) | < 700 MB |
  | Chatting | it fits on a computer with 16 GB |
  | Chat closed for a few minutes | back to the editor-only level |

- **Measure:** profile the editor with the Ghost Serializer vault (`smoke-data/vaults/Ghost Serializer`), the indexing and a chat session; record
  memory, startup time and typing latency per OS in `docs/performance.md`.
- **JVM:** a heap limit and a garbage collector suited to a desktop app, and a runtime trimmed with jlink to the
  modules the app uses (5.3 packages it).
- **Cuts the measurements point at:** caches that grow without bound, note texts held twice, the embedding model
  kept loaded after indexing ends.
- **Preview of a long note** (found in 1.18, decided with the developer for this pass): Read mode composes every
  section of the note at once (one Markdown renderer per heading, in a `Column` inside the page's scroll), so a
  2,000-line note reaches 761 MB. Its sections become the items of a `LazyColumn`, with the title, properties and
  toolbar as its first items: the sticky toolbar follows the list's state, the outline scrolls to a section by its
  index and highlights from the first visible item, and each tab remembers the list's position. Embedded notes keep
  their `Column`. Measured with the Personal Notes memory run, before and after.
- **Done when:** the release run (5.5) meets every budget on Windows, macOS and Linux.

Done in #142, on Linux (`docs/performance.md`, M5):

- **Measured** every smoke run with all of M5 built. The heap stays at 80–110 MB, and the rest of the process is
  native (Skia, compiled code).
- **JVM:** the packaged app gives back the heap it does not use (`-XX:MaxHeapFreeRatio=20 -XX:MinHeapFreeRatio=5`),
  so the committed heap is 40 % smaller. String deduplication and a smaller code cache were tried and left out.
- **Leaks fixed:**
  - a document tab's drawn pages and its open PDF;
  - YouTube pictures;
  - the chat's undo journals;
  - a cancelled FFmpeg.
- **The long note's preview** was already done by One editing mode: the note is a lazy list of blocks.

### 🚧 5.6 Meetings — `feature/meeting-recording` (asked for by the developer on 2026-12-30, before 1.0.0; `m5-rc1` does not wait for it)

Record a meeting and have it as a note: what was said, as it was said, not a summary. Then it is edited, searched and
asked about as any note.

- **Where:** Meetings in the tool rail, after Tasks. One card (design A, picked by the developer among three): the clock,
  a row for each voice with its level, Record or Stop and write the note, and the notice to tell the others first. Below,
  the recordings with their note, Try again and Delete. The status bar shows the time from any tab.
- **What is heard:** two tracks, the sound of the computer (**Others**) and the microphone (**You**), so who speaks is
  known without a model. Linux: PulseAudio's API, which PipeWire has too. Windows: WASAPI in loopback. macOS 14.4 or
  later: a process tap. When the system changes device, so does the recording; one that is missing is tried again.
- **Nothing is lost:** each tenth of a second is written as it is heard, in WAV files any player opens, in the app's
  data (`recordings`), about 230 MB an hour. The developer decided to keep them until the person deletes them. A crash, a
  full disk or a failed writing leaves them there, and the meeting can be written again.
- **Writing:** Qwen3-ASR 0.6B (1.0 GB, 30 languages, which it tells apart itself), on the processor, with the engine the
  app already ships. All that sounds is read, however low, and what has no words writes nothing. The model makes words
  up of some noises, so what may be one is heard again, shifted, and what it does not repeat is left as
  "[12:34, not understood]". The progress counts what may be heard again, so it is full only at the end. A heading
  every five minutes keeps a long meeting in parts that search and the chat can find.
- **Memory:** recording needs no model. Where the chat's model and this one do not fit at once, they take turns
  (`ModelTurn`): the chat goes first, the meeting says "Waiting for the chat" and goes on alone.
- **Why that model:** `docs/history.md`, "Recording meetings". **Not in it:** choosing the language, telling several
  people in Others apart, and taking the others' voice out of the microphone when there are no headphones.
- **Done when:** a real call on Windows, macOS and Linux is written with what each side said (5.6-06), in its language
  (5.6-07), and cases 5.6-01 to 5.6-05 pass.

### ⬜ 5.5 Release v1.0.0

The release run comes first, on the three systems, and closes M2 to M5. Then: website `notekea.app`
with download links, README screenshots, announcement (Hacker News, r/ObsidianMD, r/LocalLLaMA, Kotlin Slack). Measure: stars in the first month, issues from real users, retention feedback.

---

## Post-MVP (ordered by expected value)

1. **Extensions via MCP** — Koog agent runtime with `ai.koog:agents-mcp` once stable; extensions are MCP servers
   the user enables explicitly.
2. **Mobile (Android first, then iOS)** — `LlmEngine` via Llamatik, `VectorIndex` via SQLite + sqlite-vec,
   `GitSync` via libgit2 on iOS (see "Mobile risks" in `LIBRARIES.md`).
3. **Repositories** — a code repository becomes something the chat can answer about, with the exact file and line.
   Separate from Git sync (4.1), which only versions the vault itself; it reuses its JGit clone and pull.
   **Decided with the developer (2026-10-29), replacing the plan of 2026-10-28 that wrote notes about the code:**
   Notekea writes no notes for a repository. It clones it as it is into a read-only folder of the app data (never
   inside the vault), indexes its code, and the chat and its actions (3.9) answer about it:
   1. **Clone and update:** add a repository by its URL or folder, "Update" pulls it; after a pull only the changed
      files are indexed again. Its Markdown (README, `docs/`, ADRs, CHANGELOG) is indexed like notes.
   2. **Code index from a parser (AST):** a parser (for example tree-sitter, to be approved in `LIBRARIES.md`) reads
      every source file into its symbols (classes, interfaces, functions, properties) with their exact line ranges,
      and the relations between them (imports, extends, implements, injects, calls). Code is chunked by function or
      class for the hybrid index (with a code embedding model, if 2.8-style evaluation shows it helps). The index and
      the graph of classes and modules are exact and repeatable, take seconds to minutes, and involve no model.
      tree-sitter's Java bindings use the foreign-function API of Java 22 and Notekea runs on 21, so the item starts
      with a spike: those bindings after a JDK update, a native build, or Kotlin's own parser for Kotlin code.
   3. **Questions about the code:** "which line opens the database?", "what calls `syncCache`?", "where is the
      network error handled?", "which classes should I read to understand the parser?". Answers cite `file:line`
      and are verified against the code itself (3.5); a click opens the file in a read-only code tab, scrolled to
      the line and highlighted. The actions of 3.9 gain read-only code actions: find a symbol, open a file at a
      line, list what calls or implements something.
   4. **No code is written:** Notekea reads code, it does not edit it. When asked to create a class, change a
      function or fix a bug, the chat answers in plain words, for example: "Notekea reads your code to answer
      questions about it, but it doesn't write code. For that, try a coding assistant such as Claude Code or
      Codex." The request is recognized by the action step of 3.9 (an action that is not in its list), not by the
      model improvising.
   The Ghost Serializer vault (`smoke-data/vaults/Ghost Serializer`) stays as the large vault of the tests and the
   performance passes, and its questions (2.8) as an evaluation set; the repository itself becomes the test data of
   this item.
4. **One editing mode** — a note looks finished and is edited right there, so Edit and Preview become one. Decided with
   the developer on 2026-11-05, as a feature of its own. It is built in steps: first Edit hides the Markdown marks except
   on the cursor's line, then tables, embeds and images show and are edited in place. Preview stays until the new mode
   matches it on long notes, within the memory targets of 1.18 and 5.4, and the raw Markdown stays one action away for
   what does not render well. Design options are shown first.
5. **More than two split panes** and detachable windows.
6. **Custom title bar** with the tabs inside it (JetBrains Jewel `DecoratedWindow`).
7. **Screenshot tests** for UI regressions (Roborazzi).
8. **Web search for agent mode** — the agent finds its own sources instead of using the URLs it is given. Decided with
   the developer on 2026-11-04 to come after the MVP. It needs an outside search service, so searches leave the computer
   and the privacy promise changes: off by default, each search shown and approved first, with the user's own provider,
   its own issue and an update to `GUIDELINES.md` §13.
9. **OCR** — text from scanned PDFs and pictures, on the computer. Tesseract first, as an optional download.
10. **Use an installed Ollama** — when the user already runs Ollama, Notekea can use its model instead of loading its
   own, so the memory is not spent twice. For technical users; the bundled model stays the default.
11. **Spell check** — in English and Spanish, in Settings → Editor. Moved out of 5.2 by the developer on 2026-11-11:
   Compose Desktop has none, and its dictionaries are a new download.

12. **One agent loop** — asked for by the developer on 2026-11-14: the chat's work as solid as Claude Code's. One
   loop with tools in place of the planner and the two agents, the conversation kept in the domain, a budget in
   tokens and one last verification. The design, approved on 2026-11-14, its eight steps and their gates are in
   `docs/agent-loop.md`; under way on `feature/one-agent-loop`. Step 0 (what the design rests on, measured) closed
   on 2026-11-14, and step 1 (the tools as first-class pieces) the same day. With it the chat's modes (Auto, Fast, Deep thinking, Agent) are to go, the router deciding the
   effort.
   - **Step 0 (2026-11-14), measured:** a slot of 16,384 tokens costs the memory of four of 4,096; four slots over
     one shared context give a lone call all of it, if the engine admits calls by their tokens; a tool call is our
     JSON under a grammar per tool (113 of 126 requests right, against 107 for today's flat schema and 100 for the
     model's own format); ten tools at most in a toolset; and a loop of our own, not Koog.
   - **Step 0, the net:** the model's replies to the action evaluation are fixtures replayed in `check`, and a wider
     agent evaluation of 21 tasks (documents, long notes, ambiguous requests) on which today's agent does 7.
     Step 0 is done.
   - **Step 2 (2026-11-14), done:** the engine shares its context among the slots and admits calls by tokens;
     the chat counts in the model's tokens (`ModelProfile`, `ContextBudget`) in place of character constants.
     The evaluations stand where they stood (27 of 30, 7 of 21). 
   - **Step 3 (2026-11-14), done:** the chat is a `Conversation` in the domain (turns with their calls, results,
     text and proposals), kept in the history from the moment a turn is asked; a chat opened again knows what it
     did. 
   - **Step 4 (2026-11-14), done:** the reading tools (outline, read by section, list, links, digest), what the
     app does itself (calculate, count, date), the working memory (plan, note), ask_user, the skills and the
     vault's instructions; built and tested, called by the loop of step 5, which is next.
   - **Step 5 (2026-11-14), the loop measured:** 20 of the 21 wider tasks and 29 of agent mode's 30 (today's agent:
     7 and 27), at two to three times the time; next, fewer calls and the loop in the app.
   - **Step 5, the held-out tasks:** in agent mode behind a setting, its questions as buttons; on 150 tasks written
     after it was tuned it gets 111 right to today's 84, as many as today on agent mode's kind of task (53 of 70)
     after tuning on half of them, at about twice the time. Step 6 (the planner and the modes retired) is next.
   - **Step 6a (2026-11-14), done:** with the setting on, the loop takes every request of the whole vault: the
     app's actions on screen and the chat's own replies (talk, help, the overview) too. 28 of 30, 17 of 21, 53 of
     70, 63 of 80; on the three models the loop beats today's agent, the 9B does no better than the 4B and the 2B
     is far below. Its failures read call by call (2026-11-15), four of the fixes they point to are done: the
     router, `create_note`, `append` and `complete_task` turned down when another tool is meant, and the tasks'
     dates; with them the 4B makes 158 of 201, the 9B 159 (was 149), the 2B 78. Items 3 and 4 too, the first checks of step 7's verifier: a task that can mean several notes
     is asked back, a change to several notes listed back once; with them the 4B makes 165 of 201, the 9B 166, the
     2B 81; on 24 tasks they were not written against, 19 → 21 and 16 → 19. The small model keeps today's agent
     with the loop on. The branch was code-reviewed and six findings fixed. The vault's instructions moved to
     `Notekea/Notekea.md` (2026-11-15), beside where the chat's memory will go. Next: 6b to 6e.

13. **The web, looked up by the agent** — asked for by the developer on 2026-11-14, for the pull request after the
   one agent loop: besides a link, the agent searches the web (`web_search`), and offers to when the notes do not
   hold the answer. It works with nothing to set up (DuckDuckGo's HTML results, honest user agent, 2 to 3 seconds
   between requests, marked "may stop working"); when it fails the chat says so (Brave Search with a key was designed
   and not built). The decision is in `docs/agent-loop.md` ("Decided with the developer"). **Designed (2026-11-15) in `docs/agent-web.md`**, with the developer, on the memory below:
   - research that becomes notes, with every link approved or turned down;
   - the sources' trust remembered by domain, so only unknown sources are asked about;
   - the offer to search when the notes do not hold the answer, first in the vault's web sources, then the web;
   - "where can I buy X in Y", searched in the person's country;
   - built on the existing site search, clips and page reader;
   - `GUIDELINES.md` §13 updated first, through an issue.
   Steps 4 to 7 of the pull request that begins with the memory.
   - **The web's benchmark (2026-12-04)** on `refactor/loop-frame`: 50 exams of invented people, 10 sealed
     (`docs/eval.md`, "Web exams"), and the web read in smaller pieces (`docs/agent-web.md`). Sealed: E2B 64.75 %, E4B
     69.25 %, 12B 75.25 %, against targets of 65, 80 and 90 %. The next pull request keeps them as a floor and
     brings harmful and confidently wrong answers near zero (`docs/history.md`, "Loop-frame plan", "Where it ends").

14. **The chat's memory between conversations** — asked about by the developer on 2026-11-15: the chat learns which
   note a name means, where things go and how the person likes answers, and keeps it from one chat to the next. It
   is the first half of the pull request after the one agent loop; item 13 is the second.
   - **The place:** one note of the vault, `Notekea/Memory.md`, beside the instructions (`Notekea/Notekea.md`), as
     the developer chose.
   - **Reading:** in every chat, only the lines relevant to the task.
   - **Writing:** only with the person's approval and only from their words or a button, never from a page or a
     note.
   - **Use:** for names and aliases, people, where things go, formats, areas, sources and the person's country.
   - **Protection:** every line used is shown with a way to correct it; the memory never grants a permission.
   - **Setup without Markdown:** in the chat and in Settings → Chat → What the chat knows.
   - **Built and measured (2026-11-16)** on `feature/chat-memory-web`: on the 201 tasks the 4B made 159 and the 9B
     164, the memory's own tasks 22 and 23 of 27, and poisoning 4 of 4 on both (`docs/agent-memory.md`). The web's 50
     tasks are graded in `docs/agent-web.md`: 9B 25, 4B 25, 2B 9 of 50, with the failures found fixed (research and
     deep notes without the web, approved pages unread, a person searched online, the country, ads). Measured again
     after the fixes: 9B 29½ (was 24½ by the same grading), 4B 25 (was 25½), the 201 tasks unchanged.
   - Designed in `docs/agent-memory.md` (2026-11-15, second version after the developer's review, every
     recommendation accepted), in three steps measured on the evaluation. Built after the one agent loop is merged.
   - **Step 1 (2026-11-15), measured on the 4B:** the memory read and shown when used; the 201 tasks stay at 165;
     with a memory that settles them, 21 of 27 memory tasks right, and the failures fixed in general.
   - **Steps 2 to 6 (2026-11-15), built together:** the memory written (Remember, remember / forget, its checks),
     Settings → Chat memory, the web search (#144, §13), sources approved and trusted, research by clipping; being
     measured. Tidy your memory and the web's recorded evaluation are still to do.
15. **A memory of the turn's steps** — asked for by the developer on 2026-11-16, for after the web's third measurement:
    what each step found is kept outside the model's context (in SQLite) and handed back in parts, only the part the
    next step needs, so a long task does not crowd out what it already read. Seen in the web's evaluation: the 9B read
    three pages on memorizing, then twelve sections of unrelated notes, and answered that nothing on memorizing was
    found. The cause: when what was found outgrows the context, `ContextBudget.fit` drops the earliest results first,
    and the answer is written from what is left, so the three pages were gone. A memory hands back what the step needs,
    not what came last. It can also keep a proposal whole between turns, so "remove Yaxa from that list" finds the list
    (seen in the role-play). It does not stop a model reading unrelated notes. To be measured on the tasks that run out
    of steps or lose what they read, against the loop as it is; Cloudflare's Code Mode was looked at for the same
    problem and left, as it rests on small models writing code. **Built (2026-11-16)** in the same pull request
    (`docs/agent-loop.md`, "A memory of the turn's steps"): SQLite full-text in memory, the
   needed parts handed back when results are dropped, and a `recall` tool so the model asks rather than remembers.
   **Measured (2026-11-16 and 17)** on the loop's 259 tasks: folding old results to a line made both models worse
   (9B 203, was 212; 4B 201, was 204), so it was turned off and later removed (2026-12-21). With it off and
   the fixes of the seventh run (no invented links, the note a task means settled before the turn, groups of notes
   found in one step): 9B 221, 4B 219. With the fixes of the eighth (sums gathered from every line, no change the
   task does not ask, the task's words over the memory): 4B 225, 9B 224. Fixed after it and not measured whole yet:
   long notes read by the part asked about, the task's own tag used, a turn with no change says so; and the 107
   defects of the bug hunt (`docs/history.md`, "Bug hunt 2026-11-17"). Across turns it is still not turned on.
16. **The loop's foundations** — asked for by the developer on 2026-11-17, after a vault written blind scored 62 %
   (4B) and 74 % (9B) against about 88 % on the tuned tasks. The developer's rule is no patches:
   the cause is fixed, never a special case for the failure seen. Built in the same pull request, each step measured
   on the tuned tasks and on ten sets never tuned on, the Fresh Eval vault and nine blind exams
   (`docs/eval.md`, "Blind exams"):
   1. **The task's frame** (`docs/agent-frame.md`). The model says which notes and entries a request means, from
      candidates the app finds, and the app holds the turn to it. It replaces the word-list checks. **Revised
      2026-12-25** (merged on 2026-12-27,
      [notekea#370](https://github.com/juanchurtado1991/notekea/pull/370)), as the developer asked that in doubt the chat asks and never assumes:
      the code asks which of the notes or lines the words fit, with a button for each, once. The choice is kept with
      its note and its line, and goes on in the messages that go on with it, through its changes and a restart. A note
      that fits only in part is the model's to pick, or none. A changed line is asked about, with those like it, only
      when the request writes no words that tell it from them, and a question reads the notes that fit instead of asking
      (2026-12-26, after the first measurement lost to main). What the lines of several notes write settles
      none of them, a day or a name says which line and a common word only what kind, and a line changed in any note is
      told from the others of that note (2026-12-26, after the second). A request in another language than its note is
      said in the note's before a line is asked about, and only a change of an entry, in its own note, asks which entry;
      a task added that is there already is told once, when the request is read as a change and nothing to add, and is
      added if the model insists (2026-12-27). A line the note writes in several places is
      changed only where it is said to be, and the card names its heading. After a choice, only the newest message may
      name another thing. Two lines that differ only in their dates are two, and an answer is a line only when it is one
      of
      those offered. Do it acts on the card's own line, or says it is gone. To mark a task done, only those still to do
      are asked about (2026-12-26). A change to one of several notes of a name is asked about however many the task
      means, unless its words, a choice or the open note say which (2026-12-28, `fix/chat-final`).
   2. **Figures worked out by the app** (`docs/agent-loop.md`, "Figures and topics"):
      `tally` over checked lines, `days` between dates, and an answer's figures backed by a tool. **Revised
      2026-12-28** (`fix/chat-leftovers`): "2 1/2" is one figure, a day is read whole, a span added to it
      too, or not at all, an opinion on a note read is not told as not found, and a reminder is told as the task it is,
      which alerts no one. **Revised
      2026-12-28** (`fix/chat-final`): every tool reads a figure as its note writes it, sign, currency and decimal mark,
      and says what it did not add; a figure nothing backs is told; an answer is shown above its tables, or over
      what became of a change asked with it, and kept so; and the card shows all it writes, where it goes and what a
      rewrite leaves out. Plurals in a search stay a rule of English and Spanish, as doing without it measured no
      better. A web not reached is told by the app, and a change not made is never told as made (2026-12-28,
      `fix/final-which`). A typed answer to which of two notes proves only the one it names (2026-12-28, `fix/last-a`).
      What the chat searched on the web before is searched again with no question (2026-12-28, `fix/chat-final`), but
      not after a "no", when only what the request says is (2026-12-28, `fix/last-cuts`), also when no note was read
      (2026-12-28, `fix/no-search`).
      An hour asked for is compared with the task's as a time of the day (2026-12-28, `fix/last-c`). The end of a turn
      is in parts, by what each decides, with no change in what it does (2026-12-28, `fix/chat-final-2`).
      Which note a change is to, when nothing settled it, is marked by the model among those alike, and the person is
      asked when more than one may be meant (2026-12-28, `fix/last-marks`). Of a line the words decide, as before, and
      the marks look only at what they ask nothing of (2026-12-28, `fix/chat-closed-2`). A word of the note's title
      tells none of its lines (2026-12-29, `fix/chat-closed-3`). So is where an addition goes: its
      note, and its list or table (2026-12-28, `trial/marks-additions`). What the turn was about to change is always
      among those offered (2026-12-28, `fix/marks-gaps`). Which row is not (HANDOFF).
      A request that speaks of one note and would change several asks which (2026-12-28, `fix/marks-gaps`), also when
      the turn made the same change to several, and an item goes in the list right under its heading, a row in a table
      (2026-12-28, `fix/marks-last`), or stays under a heading that holds none of its kind (2026-12-28,
      `fix/marks-close`). The options are not given to the model with an answer typed: measured, it was worse
      (HANDOFF). The day such an answer tells a note by is no due day (2026-12-28, `fix/answer-day`).
      **Revised 2026-12-29** (`fix/chat-sure`): what the review of the whole project found fragile in the chat. The
      app writes over no sum and makes no folder unasked; what it cuts, leaves out or reads one of two ways is said; a
      rewrite may be shorter, its card listing what goes; and a link is no longer judged by a score.
      **Revised 2026-12-30** (`fix/review-chat`): what the review before the release found where the person looks. A
      property's card says the value each note has now, and every text is read whole on its card, with what a rewrite
      changes in the marks of a line. A property changed meanwhile is left as it is. A change
      that breaks (with what stayed), a memory not written, a site not reached and notes too many to check or to read
      are said. Case 3.9-10.
      **Revised 2026-12-30** (`fix/review-chat-measured`), what may change what the chat reads: the model is
      reminded once of what its new card seems to lack from the one it replaces, whatever the kind of change, and
      the card says, by code and with nothing for the model to read, what the old one had that it does not hold as it
      was (case 4.7-21); a web search that writes a note's name as it is is looked at, however short the name; a date
      written alone is read in the turn's language too, not only in the app's; a change not done, or not all undone,
      is told to the next answer in words; and the model's JSON has one reader.
      **Revised 2026-12-30** (`fix/chat-long-notes`), after a trial over the note of a one-hour meeting: words that are
      the whole of a first request, without the answers to what was asked back, are what it asks for, never how
      short to be.
      An answer with no room left ends at its last whole sentence or line and says so.
      A new note cut the same way says so on its card.
      A digest or an outline cited is told as its note's name.
      A template is no note a question means unless something points at it; a change may be of any note.
      **Revised 2026-12-31** (`fix/chat-says-what-it-read`): when an answer rests on a note of which the model was given
      only parts, and never all of it by reads or a digest, a line under the answer names the note and says that the
      rest may change it. Told by code; the model neither writes nor reads it (case 4.7-22).
   3. **A topic read whole.** The notes that a note read links or tags, and that write the task's words, are read
      before answering. **Revised 2026-12-27** (`refactor/chat-rules-14`): a note read gives the lines of those
      notes that write the task's words, their properties too, under their names, and no answer waits for them.
      They are no proof that the note was read.
   4. **The plan to the blind targets** (`docs/history.md`, "Plan to the blind targets"), under way: on 2026-11-19 the
      pool's first round is at 73.4 % (4B) and 75.0 % (9B), against targets of 85 % and 90 %.

## Out of scope for the MVP

Cloud models (OpenAI, Anthropic…), accounts, real-time collaboration, a plugin API of our own, mobile apps,
importers for other note apps (Notion, Evernote), Canvas-style whiteboards, automatic link insertion.
