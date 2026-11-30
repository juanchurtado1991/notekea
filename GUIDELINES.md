# Notekea — Code Guidelines

These rules apply to every change in this repository. Code, identifiers, comments and documentation are written in English.
UI behavior per operating system (window frame, shortcuts, menus, dialogs) is defined in `PLATFORM_GUIDELINES.md`.
The concrete patterns that implement these rules (naming, errors, MVI base class, DI, tests) are in `ARCHITECTURE.md`.

## Product principle: friendly first, powerful underneath

Notekea is built for everyday users, without giving up the power it offers. Every user-facing decision follows it:

- **Plain language.** The UI speaks in tasks ("Create a vault", "Find the folder"), never in implementation terms;
  errors say what happened and what to do next, in one sentence, and show the path or name involved.
- **The common path needs no knowledge.** Sensible defaults (a suggested name and location, the last vault reopened
  on launch) so a first-time user succeeds without reading anything.
- **Power is discoverable, not required.** Shortcuts, advanced options and file paths are visible as secondary hints
  (a shortcut next to its button, a muted path under a name), never as the only way to do something.
- **Nothing is a dead end.** Every error or missing state offers an action (locate, remove, retry).
- **Polished by default.** Screens are composed from the design system (§2, `ARCHITECTURE.md` §11) with generous
  spacing and a clear hierarchy; a screen is not done until its previews look right in light and dark.
- **Designs are chosen, not imposed.** A new screen or a visible redesign starts with two or three options rendered
  headless and shown to the developer in the conversation; only the chosen one is built (never committed as
  pictures, §8).
- **Calm and honest UI.** A tooltip adds something (what an icon does, its shortcut), never repeats a visible label;
  a feature not built yet says "Coming soon" and takes no input; what moves on screen moves briefly (150–250 ms,
  `NotekeaDimensions.MOTION_*`) so the eye follows it; nothing important is only shown on hover.
- **Use the whole screen, keep lines readable.** Content adapts to the window (the note's page grows with the pane up
  to a readable width) and the whole UI zooms (`Mod+=` / `Mod+-` / `Mod+0`), so small and wide screens both work.

## 1. SOLID

- **Single responsibility:** one reason to change per class. Split a class when its name needs "and".
- **Open/closed:** extend behavior by adding implementations of an interface, not by editing `when` chains over types.
- **Liskov substitution:** every implementation of a contract must be usable wherever the contract is expected, with no special cases in callers.
- **Interface segregation:** small, focused interfaces (`GitSync`, `VectorIndex`), never a single "god" service.
- **Dependency inversion:** high-level code depends on interfaces declared in `domain`; concrete libraries (JGit, Lucene, llama.cpp) only appear in `data` implementations.
- **Interfaces are 100% abstract**: no method or property with a default body, not even a trivial one (`= false`,
  `{}`), and no extension functions or properties whose receiver is an interface of this project. An interface is
  only a contract; behavior lives in its implementations. When implementers must share default behavior, it goes in
  an abstract class that implements the interface (the `AbstractList` pattern): implement the interface for full
  control, extend the abstract class for the convenience. Enforced by Konsist.

## 2. Clean Architecture

Code is organized **by feature first, then by layer**:

```
app.notekea.<feature>
├── domain        Entities, use cases and interfaces (ports). Pure Kotlin, no framework or platform imports.
├── data          Implementations of the domain interfaces (Lucene, JGit, llama.cpp, SQLDelight, Okio…).
└── presentation  MVI ViewModels and Compose UI.
```

- **Dependency rule:** `presentation → domain ← data`. `domain` never imports from `data` or `presentation`.
- `domain` lives in `commonMain`. `data` lives in `commonMain` when it only uses KMP libraries, and in `jvmMain` (or another platform source set) when it needs a platform library.
- No library type crosses a layer boundary: map library objects to domain models inside `data`.
- **Every reusable UI element comes from the design system** (`core.presentation.designsystem.components`): screens use
  `NotekeaButton`, `NotekeaTextField`, `NotekeaTab`…, and a missing element is added there, with a gallery sample,
  instead of styling a Material component inside a feature (`ARCHITECTURE.md` §11, enforced by Konsist).

**File organization**

- **One top-level class, interface or object per file**, and the file is named after it. This applies to DTOs
  too: every DTO lives in its own file (`ModelEntryDto.kt`, `ModelCatalogDto.kt`), never grouped.
- **Interfaces always live in their own file**, never next to their implementation.
- **Utilities live in their own file**: extension functions, mappers and helper functions go into a file without
  classes (`<Topic>Extensions.kt`, `<Topic>Mappers.kt`), never as public top-level functions next to a class.
  Private top-level constants and private helpers used only by that file's class are allowed.
- Nested types stay nested: the subtypes of a sealed interface are declared inside it, in the same file.
- **Constants live in a `companion object`** of the file's class (`private const val` inside it), never as
  top-level declarations next to a class. Only files without a class (top-level composables, `main.kt`, Koin
  module files) keep their private top-level constants.
- **The `companion object` is always the last element of its class.**
- Enforced by the Konsist architecture tests (`ARCHITECTURE.md` §8).

## 3. Dependency injection with Koin

- Koin is the only dependency injection mechanism. Do not create dependencies manually inside classes.
- Constructor injection only: no `KoinComponent`, `inject()` or `get()` inside business classes.
- One Koin module per feature (`<feature>Module`), plus platform modules that bind the platform implementations (e.g. the JGit implementation of `GitSync` in a `jvmMain` module).

## 4. MVI in the presentation layer

Each screen has:

- `State`: an immutable `data class` describing everything the UI renders.
- `Intent`: a `sealed interface` with every user action.
- `Effect`: a `sealed interface` for one-shot events (navigation, snackbars), exposed as a `Flow`.
- A `ViewModel` exposing `val state: StateFlow<State>`, `val effects: Flow<Effect>` and a single `fun onIntent(intent: Intent)`.

State changes go through a pure reducer (`(State, Result) -> State`) so they can be unit tested without coroutines or UI.
Composables are stateless: they receive `state` and `onIntent` and never talk to `domain` or `data` directly.

## 5. DRY

- Do not duplicate logic. Extract shared behavior into a function, extension or `domain` use case.
- Constants instead of magic strings and numbers, also for single characters, spaces and line breaks. Text pieces
  shared across features live in `core.domain.StringPatterns` (space, line break, empty, whitespace) and Markdown's
  marks and shared patterns in `core.domain.markdown.MarkdownSyntax` (list markers, fences, tags, links); a constant
  used by one class stays in its `companion object`.
- Duplication is only acceptable when it is intentional and documented with the reason (e.g. a measured performance trade-off).

## 6. Granular, self-descriptive functions

- **Readable and maintainable code comes first** (the developer, 2026-11-30): code is written for the next person
  who reads it, not to work once. A change that makes the code harder to follow needs a reason a reviewer accepts;
  a measured gain alone is not one.
  - A flow reads top to bottom in one place: the order of its steps lives in one function or one list, never
    spread over several files.
  - Names say what a function returns or does (`upcomingEntryOf`, not `comingOf`); no abbreviations.
  - A comment states the rule and one example; the history (runs, seeds, pull requests) goes to `docs/`.
  - A heuristic or a special case is a named, tested unit with its reason, never one more `if` in shared code; one
    that stops earning its place is deleted.
  - A refactor that must not change behavior is checked by a test that pins the behavior before and after it.
- A function does one thing, and its name says what that thing is. If a function needs a comment to explain
  what it does, rename it or split it.
- **Files may not exceed 350 lines of code** (aim for 300), production code and tests alike: imports, KDoc and
  previews count, blank lines and lines of brackets alone do not (`notekea:max-file-length`). A file that grows is
  split by sub-feature, never by moving code into one long helper: a ViewModel keeps routing intents and
  delegates each sub-feature to its reducers and handlers; a screen keeps its layout and moves each section to its own
  file; a test class is split by behavior.
- **Function bodies may not exceed 60 lines of code**, counted the same way (the signature is not counted). Enforced
  by the `notekea:max-function-length` ktlint rule. When a function grows, extract private helpers whose names
  describe each step.
- **Compound expressions get a name** (`notekea:name-compound-expression`). A condition joined with `&&` or `||` that
  makes two or more calls, or is over 40 characters, goes into a well-named `val` (`val isInAngles = …`, then
  `if (isInAngles)`); a condition that checks a type or `null` may stay, as the compiler needs it in place. An `if`
  or a `when` passed as a named argument goes to a `val` before the call, unless it fits on one line and calls
  nothing (`color = if (isSelected) colors.primary else colors.outline`).
- **A callback of two or more statements is a named function** with a verb for a name
  (`notekea:callback-lambda`): a member is passed by reference (`onRename = ::rename`). One statement stays a
  lambda: `onClick = { onReveal(path) }`.
- **A function declared inside another one is never passed by reference** (`notekea:local-function-reference`): it
  is called from a lambda (`onStart = { startDrag(it) }`). Two references to it are equal whatever they captured,
  so Compose skips the composable that gets the new one, which goes on calling the old one with the values of an
  earlier composition (this broke dragging a tab to reorder, Auto-Test 1.11-15).
- Prefer names over comments: `tryAddKspDependency()` instead of `addKspDependency() // returns false if...`.
- **Every UI element and every screen has a `@Preview`** in its own file, at the end, `private`, named
  `<Composable>…Preview`, and wrapped in `NotekeaPreviewThemes` so it shows the light and dark themes side by side.
  Components get one preview per meaningful variant (e.g. primary, secondary, destructive, disabled). Screens get
  **one preview per UI state**: the stateless `<Screen>Content` receives a sample `<Screen>State` for each case
  (empty, loading, error, content, and any feature-specific state). Enforced by Konsist; theme functions, the
  preview helper and the developer gallery are exempt, and so are composables that draw nothing and only make view
  models follow each other's effects, which are named `Follow…` (`FollowTree`, `FollowQuickSwitcher`).

### Layout

`./gradlew ktlintFormat` applies these; the ones marked *lint only* need a name or a decision and are fixed by hand.

- **A line of code has at most 100 characters** (`notekea:code-line-length`, lint only). A string, a test's name in
  backticks and an import may pass it, and so may the punctuation that closes them; a comment has up to 120. A
  call that does not fit puts its arguments one per line, even when they are positional:

  ```kotlin
  FollowVault(
      state,
      workspaceState,
      viewModels
  )
  ```

- **Imports** are in IntelliJ's order (everything else, then `java`, `javax`, `kotlin`, aliases last), with no
  wildcard, no unused import and none of the file's own package (`notekea:no-same-package-import`).
- **Parameters** of a function stay on the signature's line when they fit, however many, else one per line; a
  class's properties, two or more, always go one per line (`notekea:parameters-layout`). Their order is mandatory, then nullable, then with a default value
  (`notekea:parameter-order`, lint only).
- **A call with two or more named arguments** puts them on its line when they fit and each is simple (a name, a
  constant, a property path, a reference, `{}` or a call of one simple argument): `isInView(note = it, view = view)`.
  Otherwise one on each line: `minOf(` then `a = start + BOX_END,` then `b = end` (`notekea:named-arguments-per-line`).
- **A chain with at most one call that takes arguments** goes on one line when it fits:
  `it.metadata.tasks.isNotEmpty()`. Otherwise a chain of three or more `.` puts the receiver and each segment on its
  own line (`notekea:chain-per-line`).
- **A lambda of one short statement** (a property path, a call, an assignment) goes on one line when it fits:
  `{ it.path }`, `onClick = { onReveal(path) }`. A comparison, an `if`, a `when` or several statements go on their
  own lines (`notekea:lambda-body-line`).
- **`&&` and `||` with three or more operands** put one operand on each line, the operator at the end
  (`notekea:logical-operands-per-line`). A comparison is never broken after its operator when it fits on its line:
  `if (path == null) {`, not `if (path ==` and `null` below.
- **Blank lines**: one around a statement of several lines; a block of statements of one line each has none, a
  `return` included (`notekea:statement-spacing`).
- **A `when` with a branch of several lines** puts every branch in braces; one of one-line branches stays a table
  (`notekea:when-branch-braces`).
- **An `if … else` that does not fit on one line** puts both branches in braces instead of breaking the line
  (`notekea:if-else-braces`).
- **An enum's entries** go on one line when they fit and each is only a name: `NOTE, DATE`
  (`notekea:enum-entries-line`).
- **An expression stays on the line of its `=`** when it fits (`notekea:expression-on-assignment-line`).
- **KDoc** has at most three lines of text, says more than the name it documents, and tells what the code does, not
  the story of how it got there: no roadmap steps, PR numbers or smoke findings (`notekea:kdoc`, lint only). Its
  `[Name]` links name something the file declares, imports or shares a package with, and the project files it names
  in backticks exist (`KDocLinksTest`).

## 7. No warnings, no dead code

- The build fails on any Kotlin warning (`allWarningsAsErrors`). Fix the cause; do not silence it.
- **No dead code.** A change that removes or replaces behavior also removes what only it used: parameters, helpers,
  string resources, icons, previews and tests of what is gone. Before committing, check the compiler's "never used"
  warnings and that every new string resource is referenced.
- `@Suppress` is only allowed with a comment explaining why the warning cannot be fixed.
- Deprecated APIs are migrated, not suppressed.

## 8. Branches and commits

- **Never commit directly to `main`.** Every feature or fix is developed in its own branch created from `main`:
  - `feature/<short-description>` for new features
  - `fix/<short-description>` for bug fixes
  - `chore/<short-description>` for tooling, build or documentation changes
- Changes reach `main` through a pull request. CI runs on every pull request (to `main` or to a feature branch) and
  every merge to `main`: a step's pull request into its feature branch runs on Linux only, and the pull request to
  `main` and every merge to it on Windows, macOS and Linux. A pull request that only changes documents (the root
  `.md` files other than `MVP_SMOKE_TEST.md`, `docs/`, `qa/`) skips the build; its checks still pass. Every night
  `nightly.yml` runs the whole `check` and the smoke runs (`smokeRun`) on `main` on the three systems.
- **A feature is reviewed one step at a time** (`feature/` and `fix/` branches with more than one step), because a
  whole feature is too large to review well:
  1. Create the feature branch from `main` (`feature/note-editor`). Nothing is committed to it directly.
  2. For each step of the plan, create a step branch **from the feature branch**, named
     `step/<feature>/<nn>-<short-description>` (`step/note-editor/01-editor-state`; Git cannot nest a branch under
     another branch's name, hence the `step/` prefix). A step is one logical change, usually one or a few small
     commits, that leaves the build green and can be reviewed on its own.
  3. Push the step and open its pull request **into the feature branch**. The developer reviews it; after approval
     it is merged with rebase merging and the step branch is deleted. The next step starts from the updated
     feature branch (or, to keep working during a review, from the previous step's branch, retargeted after it
     merges).
  4. When every step is merged, the developer runs the manual smoke test on the feature branch. Fixes it needs are
     steps too.
  5. The feature branch then reaches `main` through one last pull request, which records the smoke test results,
     marks the feature ✅ in `ROADMAP.md` and is merged with rebase merging once CI is green.

  A small fix or chore that is a single step goes straight from its branch to `main` in one pull request.

  **Exception chosen by the developer:** for a feature they name (1.9 to 1.16 so far), the steps are commits on the
  feature branch instead of pull requests, with no intermediate pull requests, and the feature reaches `main` in one
  pull request after the smoke test.
  Each commit still leaves the build green and does one logical change.
- **Granular commits inside each step.** Prefer several small commits, each doing one logical change (e.g.
  `feat: add Platform interface`, `test: cover shortcut mapping`, `feat: bind JVM platform in Koin`), over one large
  commit. Every commit must leave the build green (the pre-commit hook enforces it), so history stays readable,
  reviewable and bisectable.
- The feature's tests and its `CHANGELOG.md` entry are part of the feature (in the step that adds the behavior).
- Pull requests are merged with **rebase merging**, so the granular commits land as they are and history stays
  linear, both in the feature branch and in `main`.
- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `test:`, `refactor:`, `docs:`, `chore:`.
- **Four levels of testing beyond unit tests**, from the smallest to the largest:
  1. **Feature smoke test** (below): the developer, with the agent's help, before each `feature/` or `fix/` branch
     reaches `main`. One OS is enough unless the change is platform-specific.
  2. **Milestone performance pass** (`ROADMAP.md`, "Closing a milestone"): the last item of every milestone (1.18,
     2.9, 3.7, 4.3, 5.4). The agent runs the milestone's **automated smoke runs** (below) on the three systems while
     the process's memory is sampled, profiles where the memory goes (heap, native, Skia, per scenario), how much the
     app holds idle after one and ten minutes, whether closing notes, tabs and vaults gives memory back, startup time
     and typing latency; records the numbers in `docs/performance.md` next to the previous milestone's; and cuts what
     grew or leaks against the budgets of `ROADMAP.md` 5.4. Its smoke test also checks that nothing broke.
  3. **Release run** (`qa/README.md`), the only QA run after M1's: when 5.4 is on `main`, before 5.5, testers install
     **Notekea QA** (Notekea with its Auto-Test and the Test Buddy manager) from a GitHub pre-release on **Windows,
     macOS and Linux**; the manager runs the automatic cases of `MVP_SMOKE_TEST.md` accumulated so far and walks them
     through the manual ones, step by step (`qa/AUTO_TEST.md`), with the release builds, which are not signed
     (`ROADMAP.md` 5.3, 5.5). The release waits until the three OSes pass. M1's run was the first and covered everything
     since M0.
- **Notekea's Auto-Test (the cases of Notekea QA) is kept up to date by every feature, never at the end of a
  milestone**
  (`qa/AUTO_TEST.md`). Every case of `MVP_SMOKE_TEST.md` is checked by the Auto-Test, automatically (as many as is
  reasonable, with no quota) or as a manual case it walks the tester through. In the step that adds the behavior, every
  `feature/` and `fix/` pull request writes each new or changed case as an `AutomatedCase` (named after its ID, run in
  CI on the three systems through the JUnit bridge) or a `ManualCase` (steps and expected result in plain
  English, no terminal), in `:auto-test`, and adds its data to `smoke-data/`. The consistency test
  fails when a case has no counterpart. Once the M1 cases are in (`qa/README.md` piece 5), the cases in code are the
  only source and `MVP_SMOKE_TEST.md` is generated from them, never edited by hand. Every step that adds or changes UI also brings its screen tests (§10).
- **Manual smoke test before a `feature/` or `fix/` branch reaches `main`.** Automated tests do not prove the
  app works as a whole, so the developer runs the app (`./gradlew :app:run`) on **at least one OS** and checks:
  1. The app starts and the main window renders without errors in the log.
  2. The new or fixed behavior works end to end, including its empty, loading and error states
     (use the "Done when" criteria of the feature in `ROADMAP.md` as the script).
  3. Nothing nearby broke: open a sample vault from `smoke-data/vaults`, open and edit a note, and use the features the change touches.
  4. UI changes follow `PLATFORM_GUIDELINES.md` on the OS tested (shortcuts, menus, dialogs).

  **Smoke tests always have data ready.** A feature that needs data to be smoke tested (vaults, notes, conflicts,
  models, a moved or locked folder…) adds it to `smoke-data/` in the same pull request, inside the repository
  whenever Git can hold it (`smoke-data/vaults/`), and otherwise as a step of `smoke-data/smoke.sh` and
  `smoke.ps1`; `smoke-data/README.md` lists what each feature uses. The developer never has to invent test data.

  The pull request to `main` records the OS and version used and what was checked. Changes that are platform-specific
  (file system, shortcuts, menus, packaging, Git credentials) must be smoke tested on **each affected OS**.
  `chore/` branches that do not change runtime behavior (docs, CI, tooling) are exempt.

  **Before handing the smoke test over, the agent runs a pre-smoke** so the developer's run finds what only a
  person can. Every case that can run headless becomes a test committed in the step that adds the cases: a screen
  or integration test on the feature's smoke data, named after the case with `_` for `.`, which JVM names cannot
  hold (``fun `1_5-04 renaming from the title updates the links`()``), and listed in the case's **Automated**
  column of `MVP_SMOKE_TEST.md`. The tests stay and
  run in `check` and CI, so the cases accumulate feature after feature, and a feature that changes a case updates
  its test. The agent also runs the `smoke.sh` commands with `SMOKE_SCRATCH=scratch-agent` (never the developer's
  `smoke-data/scratch`) and checks every expected value the guide states (names, counts, file contents) against
  the data in `smoke-data/`. The cases of 1.1 to 1.5, written before this rule, become Auto-Test cases with the rest
  of M1 before the M1 run (`qa/README.md`, piece 5). Screens rendered while
  developing are shown to the developer in the conversation, never committed or attached to pull requests: design
  decisions are made in the smoke test, using the app.
- **Automated cases and smoke runs live in `:auto-test`** (`ROADMAP.md` 1.16, `qa/AUTO_TEST.md`): they start the real
  app (its real code and files, with a temporary app data folder, never the user's) on copies of the smoke data, drive
  the UI as a person does (find by text, click, type, shortcuts) and check what the case expects, down to the files
  on disk. They run in every `check` and so in CI (§8), the Auto-Test in parts at the same time, each in its own JVM, and
  `./gradlew :auto-test:smokeRun -PidleSeconds=600` runs the smoke runs alone and records the memory of each in
  `auto-test/build/reports/smoke-runs/memory.csv`, the workload every performance pass measures.
- **Every `feature/` and `fix/` branch adds its cases to `MVP_SMOKE_TEST.md`** (in a step): what a person must check on
  each OS, including cases that only become testable with later features. The release run executes the whole file on
  Windows, macOS and Linux; it is the main source of bugs before release.
- **The same branch revises the existing cases its change makes outdated.** The file describes the app as it
  is after the change, not as it was: when a feature replaces or extends behavior an earlier case checks (the note
  tree replacing the "12 notes found" summary), that case is rewritten in place, keeping its ID, so the release
  run never tests something that no longer exists. Cases that a later feature will change carry a note naming
  that feature, and that feature's branch removes the note when it revises them.
- **Dependabot pull requests** are exempt from the `CHANGELOG.md` entry and from the manual smoke test when they
  only update GitHub Actions, Gradle plugins or build/test tooling; green CI on the three OSes is enough. When they
  update a library used at runtime (Compose, Koin, Ktor, Okio, Lucene, java-llama.cpp, JGit, SQLDelight, Ghost…),
  a smoke test on at least one OS is required before merging, and notable upgrades get a `Changed` entry in the
  changelog.

## 9. Format before every commit

The versioned pre-commit hook (`.githooks/pre-commit`) does this automatically; it is installed by the first build.
It runs, in this order:

```bash
./gradlew ktlintFormat
./gradlew ktlintCheck :app:jvmTest :ktlint-rules:test :test-buddy:test :test-buddy-crash:test
```

`ktlintFormat` applies the standard rules plus Notekea's custom rules (`:ktlint-rules`, listed in §6 *Layout* and in
`.editorconfig`) and the reformatted files are re-staged; the second line runs lint, the app's unit and architecture
tests and the tools' own tests, in about two minutes. The commit is blocked if any step fails.

The whole verification is `./gradlew check koverVerify`: it adds the cases that drive the real app (`:auto-test`,
about half an hour) and `koverVerify`, the minimum line coverage (80% in every module, UI excluded), which those
cases complete. CI runs it on the three systems for every pull request; run it locally before pushing a large change.
It left the hook on 2026-11-14, at the developer's decision: at that length every commit skipped it.
`git commit --no-verify` is for emergencies only and CI will still fail.

## 10. Unit tests for every feature

- Every new feature ships with unit tests in the same commit.
- Tests must be **useful**: they verify behavior and edge cases (empty input, errors, conflicts, cancellation), not getters or trivial mappings.
- Test `domain` use cases and MVI reducers first; they hold the logic.
- Prefer hand-written fakes over mocks. Use Turbine for `Flow` and `kotlinx-coroutines-test` for coroutines.
- **Fakes behave like the real thing:** a fake that stands for the disk, the network or a model suspends, takes time
  and fails the way the real one does. A fake that answers at once hides races: the 1.5 autosave cancelled itself
  and every test passed until the fake store suspended like a disk.
- **Each step also tests the real thing,** because the bugs the 1.5 smoke test found were real-world ones (timing,
  line endings, parallel work), not logic: an integration test of the real adapters on real files in a temporary
  directory (`jvmTest`, like `EditorOnDiskTest`), and for a step with UI a headless screen test with
  `ImageComposeScene` that drives the screen through its states.
- **A library is tested the way we use it:** when a step adds a library, it brings a test of our use of it with real
  data and, where the library works in the background, under concurrency (the 1.5 Read mode crash came from a
  highlighter that is not safe to share between threads).
- **Every bug found by a smoke test or a QA run gets a regression test** that fails without the fix (checked by
  running it before the fix) and passes with it, in the same pull request as the fix.
- Test names describe the behavior: ``fun `sync keeps both versions when the remote has a conflicting change`()``.

## 11. Changelog

- Every change is recorded in `CHANGELOG.md`, following [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
- New entries go under `## [Unreleased]`, in the matching section: `Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`, `Security`.
- On release, `Unreleased` is renamed to the version and date.

## 12. Cross-platform tests (Windows, macOS, Linux)

- CI runs every test on Windows, macOS and Linux: in the pull request to `main`, on every merge to it and every night
  (step pull requests run on Linux only, §8).
- Prefer `commonTest`: if a test can live there, it must. Use `jvmTest` only for code that exists only in `jvmMain`.
- Never hard-code path separators or line endings: build paths with Okio's `Path` and normalize `\r\n` when comparing text.
- Do not depend on the machine: no absolute paths, no user home, no network. Use temporary directories created by the test.

## 13. Privacy

Notekea's core promise is that notes never leave the user's computer. Every change must keep it:

- **Zero telemetry.** No analytics, crash reporting, usage pings or "anonymous" statistics, not even opt-out ones.
- **No network access except for explicit user actions:** downloading a model the user chose, Git sync to the
  remote the user configured, downloading a web page whose URL the user wrote in that request
  (`ROADMAP.md` 4.4, 4.7, #115), and for videos (#141):
  - YouTube's player once the person clicks play.
  - A YouTube video's title and thumbnail, once, when its link is pasted.
  - FFmpeg, once, when a video over 100 MB is first added, verified with a checksum.
  - The chat's web search and the pages it reads (#144, `docs/agent-web.md`):
    - **Queries:** every query is shown before it is sent. The first search of a chat is asked; later ones show
      as a step; searching without asking is a Settings switch, off by default. A query is written from the
      request, never from the notes' text, and may carry only the person's country besides.
    - **Pages:** only pages of trusted sources (the vault's web sources, the domains the person trusts in
      `Notekea/Memory.md`) or ones the person approved are read. A page is data: it never writes the memory and
      never acts.
    - **Providers:** DuckDuckGo's HTML results, or Brave Search with the person's key kept in the keychain. Requests
      go one at a time, 2 to 3 seconds apart, with Notekea's own user agent; at most three searches and eight
      pages a request.

  Showing a note never goes on the network. All of them: only `http` and `https`, no address on the local network,
  with limits on size and time; a URL found in a note or a page is never followed, and a page's text is data, never
  instructions. Each network call is visible in the UI. Any new kind of network access needs an issue and an update
  to this section first.
- **Logs never contain note content**: no note text, titles, chunks, prompts, answers or embeddings. Log identifiers,
  counts, durations and error types instead; file paths only relative to the vault.
- **Credentials** (Git tokens, SSH passphrases) live only in the OS keychain, never in files, settings or logs.
- **Model downloads are verified** with a checksum before they are loaded.
- **Everything stays in user-visible places:** the vault folder and the platform's application data directory
  (see `PLATFORM_GUIDELINES.md`). Deleting the vault and that directory removes every trace of the user's data.

## 14. Dependency updates

Updating too often breaks things and steals time from features; updating too rarely creates risky big jumps and
leaves vulnerabilities unpatched. The policy:

- **Security updates are applied as soon as they arrive** (Dependabot security updates and alerts are enabled).
- **Routine updates are monthly and grouped:** Dependabot opens at most one pull request per ecosystem per month
  with all minor and patch updates (`.github/dependabot.yml`).
- **Major versions are upgraded by hand**, one per branch, after reading the release notes, because they change APIs.
- **Kotlin, KSP, Compose Multiplatform and Ghost are upgraded together and by hand.** They are tightly coupled:
  check that Compose and KSP support the new Kotlin version and that Ghost is tested against it before bumping.
  Dependabot ignores them; security alerts for them still appear in the Security tab.
- Every upgrade goes through a `chore/` branch and a pull request with green CI on the three OSes. Upgrades of
  runtime libraries also need the manual smoke test (§8) and a `Changed` entry in `CHANGELOG.md`.

## 15. The chat's guide to the app

The chat answers "how do I…" and "what can you do" from a guide shipped with the app,
`app/src/commonMain/composeResources/files/guide/guide.md` (decided with the developer, 2026-11-11), never from
the model's memory, which does not know Notekea.

- **Every feature or change that adds or changes something people do updates the guide in the same pull request:**
  a new topic, or the steps, buttons, menus and shortcuts of an existing one. A feature is not done while the guide
  describes the app as it was. Removing something removes it from the guide.
- **A topic** is a `# ` heading, a `words:` line with what people say for it in English and Spanish, an optional
  `try:` line with a request the chat can do for them (a "…" where they finish it), then plain steps.
- **Shortcuts are never written by hand:** write `{name}`, the `PlatformConventions` property without `Shortcut`
  (`{newNote}`); the chat writes it as the person's system does (⌘N, Ctrl+N). A new shortcut goes in
  `HelpShortcuts` too.
- **Only what the app does:** name the real buttons, menus and panels as the app labels them; never promise what is
  not built.
- `HelpGuideFileTest` checks that every `{name}` is known and that common questions find their topic; add the new
  topic's question there.

### Settings

Ask about Settings, the chat beside Settings, opens the setting a question is about and makes it blink, as an
Android intent opens a screen (decided with the developer, 2026-11-11). So **every setting has a place**:

- **A new setting gets a `SettingsPlace`** (`core/settings/domain`) in the same pull request: its section and the
  words people use for it in English and Spanish, a name on Show (`SettingsPlaceNames`), and a `NotekeaSpotlight`
  around it on its screen, `shownAt = spotlight?.serialFor(place = SettingsPlace.…)`. A setting inside something
  folded or in a tab opens it first, as Other sizes does.
- **A new section** gets its `SettingsTopic`, its guide topic, and its screen takes the `SettingsSpotlight`.
- `SettingsPlacesShownTest` fails while a place is spotlit on no screen; `SettingsPlacesTest` holds the questions
  that name each setting: add the new setting's question there. Removing a setting removes its place.

