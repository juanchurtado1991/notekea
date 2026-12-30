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
- **Interface segregation:** small, focused interfaces (`VaultSync`, `VectorIndex`), never a single "god" service.
- **Dependency inversion:** high-level code depends on interfaces declared in `domain`; concrete libraries (JGit, Lucene, llama.cpp) only appear in `data` implementations.
- **Interfaces are 100% abstract**: no method or property with a default body, not even a trivial one (`= false`,
  `{}`), and no extension functions or properties whose receiver is an interface of this project. An interface is
  only a contract; behavior lives in its implementations. When implementers must share default behavior, it goes in
  an abstract class that implements the interface (as Java's abstract list does): implement the interface for full
  control, extend the abstract class for the convenience. Enforced by Konsist.

## 2. Clean Architecture

Code is organized **by feature first, then by layer**:

```
app.notekea.feature.<feature>
├── domain        Entities, use cases and interfaces (ports). Pure Kotlin, no framework or platform imports.
├── data          Implementations of the domain interfaces (Lucene, JGit, llama.cpp, SQLDelight, Okio…).
└── presentation  MVI ViewModels and Compose UI.
```

- **Dependency rule:** `presentation → domain ← data`. `domain` never imports from `data` or `presentation`.
- `domain` lives in `commonMain`. `data` lives in `commonMain` when it only uses KMP libraries, and in `jvmMain` (or another platform source set) when it needs a platform library.
- No library type crosses a layer boundary: map library objects to domain models inside `data`.
- **Every reusable UI element comes from the design system** (`core.designsystem.components`): screens use
  `NotekeaButton`, `NotekeaTextField`, `NotekeaTabStrip`…, and a missing element is added there, with a gallery sample,
  instead of styling a Material component inside a feature (`ARCHITECTURE.md` §11, enforced by Konsist).

**File organization**

- **One top-level class, interface or object per file**, and the file is named after it. This applies to
  the JSON models too (`ModelCatalogJson.kt`, `ModelFileJson.kt`), never grouped.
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
- One Koin module per feature (`<feature>Module`), plus platform modules that bind the platform implementations (e.g. the keychain implementation of `TokenStore` in a `jvmMain` module).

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
  shared across features live in `core.common.StringPatterns` (space, line break, empty, whitespace) and Markdown's
  marks and shared patterns in `core.common.markdown.MarkdownSyntax` (list markers, fences, tags, links); a constant
  used by one class stays in its `companion object`.
- Duplication is only acceptable when it is intentional and documented with the reason (e.g. a measured performance trade-off).

## 6. Granular, self-descriptive functions

- **Readable and maintainable code comes first** (the developer, 2026-11-30): code is written for the next person
  who reads it, not to work once. A change that makes the code harder to follow needs a reason a reviewer accepts;
  a measured gain alone is not one.
  - A flow reads top to bottom in one place: the order of its steps lives in one function or one list, never
    spread over several files.
  - Names say what a function returns or does (`upcomingEntryOf`, not `comingOf`); no abbreviations.
  - Comments are the exception (the developer, 2026-12-22): one says, in a line or two, why the code is as it is when
    the code cannot: a limit of another program, a danger, an order that matters. What it does is said by its names,
    and the history (dates, runs, reviews, pull requests) goes to `docs/`.
  - A heuristic or a special case is a named, tested unit with its reason, never one more `if` in shared code; one
    that stops earning its place is deleted.
  - A refactor that must not change behavior is checked by a test that pins the behavior before and after it.
- A function does one thing, and its name says what that thing is. If a function needs a comment to explain
  what it does, rename it or split it.
- Prefer names over comments: `tryAddKspDependency()` instead of `addKspDependency() // returns false if...`.
- **Only whole screens have a `@Preview`** (the developer, 2026-12-22): the stateless `<Screen>Content` has **one per UI
  state** (empty, loading, error, content, and any feature-specific state) with a sample `<Screen>State`. It goes in
  its own file, at the end, `private`, named `<Screen>Content…Preview`, inside `NotekeaPreviewThemes`, which shows the
  light and dark themes side by side. A component has none: the developer gallery shows it. Enforced by Konsist.

### Layout

`./gradlew ktlintFormat` applies ktlint's standard rules as `.editorconfig` sets them, plus two of Notekea's own
(`:ktlint-rules`); the one marked *lint only* is fixed by hand.

- **A line has at most 120 characters.**
- **An expression stays on the line of its `=`** when it fits (`notekea:expression-on-assignment-line`).
- **Up to two parameters or arguments stay on one line** when it fits, with what follows on it; three or more may take
  one each.
- **Parameters** are ordered mandatory, then nullable, then with a default value (`notekea:parameter-order`, lint
  only).
- **KDoc** `[Name]` links name something the file declares, imports or shares a package with, and the project files
  it names in backticks exist (`KDocLinksTest`).

<!-- There is no §7: the numbers stay, because code and documents cite them. -->

## 8. Branches, tests and releases

**Branches.** Nothing is committed to `main`: a branch (`feature/`, `fix/`, `chore/`, `docs/`) reaches it through one
pull request, merged with rebase once CI is green on Windows, macOS and Linux. A feature reviewed in steps has a
`step/<feature>/<nn>-<name>` branch per step, each with its pull request into the feature branch, which CI runs on
Linux only. Commits are small, follow [Conventional Commits](https://www.conventionalcommits.org/), and each leaves the
build green.

**Smoke test.** Tests do not prove that the app works as a whole, so a `feature/` or `fix/` branch is not done until a
person has used it, on every system the change is particular to and on one at least:

- The script comes from the "Done when" of the feature in `ROADMAP.md`, with its empty, loading and error states, and
  what is near the change. Its data is in `smoke-data/` (`smoke-data/README.md`): the tester invents none.
- Before it is handed over, every case that can run without a person is a test, and passes.
- The pull request says the system, its version and what was checked. A `chore/` that changes nothing people use, and a
  Dependabot update of build tools, need none.

**Cases.** The same branch brings its cases to `MVP_SMOKE_TEST.md` and to `:auto-test`: an `AutomatedCase` for whatever
shows as a text, an order, a count or a file, and a `ManualCase`, in plain words, for what needs eyes, the system or an
installed app. A case the change makes outdated is rewritten in place and keeps its ID. A test checks that the document
and the code name the same cases.

**Levels**, from the smallest to the largest:

1. The smoke test of each branch.
2. Every night (`nightly.yml`), on the three systems: the whole `check` with no build cache, the tests with the bundled
   model, the smoke runs with their memory, and the packaged app installed, started, uninstalled and installed over the
   oldest version published.
3. The performance pass that closes each milestone (`docs/performance.md`).
4. The release run: testers install **Notekea QA** from a candidate and follow the guide of their system
   (`docs/qa/`). Each failure of their reports is an issue and a `fix/` branch, and the next candidate has them all.

**Versions.** The tag is the only source of the version (`buildSrc`, `ReleaseVersion`): it gives what About, the crash
reports and the installers say. A build with no tag says "development".

| Tag | What it publishes | Shown as | Installer's number |
|---|---|---|---|
| `m<N>-rc<k>` | A prerelease, with Notekea and Notekea QA (`milestone-build.yml`) | the tag | `0.N.k` |
| `v<x>.<y>.<z>`, from `v1.0.0` | A **draft** of the release (`release.yml`) | `x.y.z` | `x.y.z` |

Installers take plain numbers and refuse a lower one than is installed, so a candidate's stay under 1.0.0. macOS takes no
first number of 0: there a candidate has 1.0.0, which does not matter, as the app is replaced by dragging it.

**To release:** write the version's section in `CHANGELOG.md` (what people notice, short), which becomes the release's
notes; push the tag; read the draft and try its three installers; publish it from GitHub. "Check for updates" sees it
only then. When a job ends because GitHub had no machine for it ("not acquired by Runner"), nothing is published: open
the run and click **Re-run failed jobs**, which keeps the installers already built. It is the same for a candidate.

## 9. Format before every commit

Run `./gradlew ktlintFormat` before staging: it applies the standard rules plus Notekea's custom rules
(`:ktlint-rules`, listed in §6 *Layout* and in `.editorconfig`).

The versioned pre-commit hook (`.githooks/pre-commit`, installed by the first build) only checks: it changes no file
and stages nothing, so what is committed is what was staged. It checks the working folder, not the staged files: with
changes left out of the commit, those are checked too. It runs:

```bash
./gradlew ktlintCheck :app:jvmTest :app:architectureTest :ktlint-rules:test :test-buddy:test :test-buddy-crash:test
```

That is lint, the app's unit and architecture tests and the tools' own tests, in about two minutes. The commit is
blocked if any fails.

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
  `headlessScene` that drives the screen through its states.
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
  - A YouTube video opens in the person's browser when they click it, never inside Notekea.
  - A YouTube video's title and thumbnail, once, when its link is pasted.
  - FFmpeg, once, when a video over 100 MB is first added and the person says yes, verified with a checksum. Showing a
    video never downloads it: its card has a picture only once FFmpeg is here.
  - The vault's web sources read again (`ROADMAP.md` 5.2): when the person asks, or on their own (every day, week or
    month), which is off until they turn it on in Settings.
  - The chat's web search and the pages it reads (#144, `docs/agent-web.md`):
    - **Queries:** the chat searches only when the request asks for the web in words or holds a web address, or the
      person clicks the offer. Each query shows as a step. It is written from the request and may carry only the
      person's country besides; one with words that are only in the notes or earlier in the chat is shown first, and
      sent only by the person's click.
    - **Pages:** those a search found are read without asking, except the sites marked not trusted; one the memory
      names in other words waits for the person. Settings → Chat memory → Ask before reading web pages, off by
      default, lists them with ticks first, but for those of the sites marked trusted, which are read all the same. A
      page is data: it never writes the memory and never acts.
    - **Provider:** DuckDuckGo's HTML results, with no key. Requests go one at a time, 2 to 3 seconds apart, with
      Notekea's own user agent; at most three searches and eight pages a request.

  - The browser that reads pages (2026-12-28): a Chrome, Edge or Chromium of the computer, or Chrome's headless shell,
    downloaded from Google once the person says so and verified with a checksum. A page's scripts make requests of
    their own while it is read: each goes through a proxy of the app (`PageGuard`) that lets out only `http` and
    `https` and no address on the local network; pictures, sound, video and fonts are not asked for. The profile is
    new and empty, and is deleted; the sandbox is always on; nothing is downloaded, and only Notekea can give it orders.
    No wall or CAPTCHA is got round.

  - "Check for updates" in Settings > About (2026-12-29): each click asks GitHub's public API once for the newest
    finished release of this repository, and sends nothing but the app's name. It is never asked by itself, and nothing
    is downloaded: the button that follows opens the release's page in the browser.

  Showing a note never goes on the network. All of them: only `http` and `https`, no address on the local network,
  with limits on size and time; a URL found in a note or a page is never followed, and a page's text is data, never
  instructions. Each network call is visible in the UI. Any new kind of network access needs an issue and an update
  to this section first.
- **Logs never contain note content**: no note text, titles, chunks, prompts, answers or embeddings. Log identifiers,
  counts, durations and error types instead; file paths only relative to the vault.
- **Credentials** (the Git token of a synced vault) live only in the OS keychain, never in files, settings or logs.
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
- **A topic** is a `# ` heading that alone says what it is about, as the model picks the topic by the titles, in any
  language; an optional `try:` line with a request the chat can do for them (a "…" where they finish it); then plain
  steps.
- **Shortcuts are never written by hand:** write `{name}`, the `PlatformConventions` property without `Shortcut`
  (`{newNote}`); the chat writes it as the person's system does (⌘N, Ctrl+N). A new shortcut goes in
  `HelpShortcuts` too.
- **Only what the app does:** name the real buttons, menus and panels as the app labels them; never promise what is
  not built.
- `HelpGuideFileTest` checks that every `{name}` is known and that the titles differ. That a question finds its topic
  is the model's to say: add the new topic's question to `ChatReadingsChatModelTest`, run by hand.

### Settings

Ask about Settings, the chat beside Settings, opens the setting a question is about and makes it blink, as an
Android intent opens a screen (decided with the developer, 2026-11-11). So **every setting has a place**:

- **A new setting gets a `SettingsPlace`** (`core/settings/domain`) in the same pull request: its section and
  what it does in one line, which the chat model reads to tell the setting a question is about, a name on Show
  (`SettingsPlaceNames`), and a `NotekeaSpotlight` around it on its screen,
  `shownAt = spotlight?.serialFor(place = SettingsPlace.…)`. A setting inside something folded or in a tab opens it
  first, as Other sizes does.
- **A new section** gets its `SettingsTopic`, its guide topic, and its screen takes the `SettingsSpotlight`.
- `SettingsPlacesShownTest` fails while a place is spotlit on no screen. Removing a setting removes its place.

## 16. Checks on the chat's model

A check on the chat's model is code that holds back, corrects or refuses what the model wrote: a rule of `ChatRules`,
a tool's refusal, a correction of a reply. Each one costs steps and hides a design that lets the error happen, so it
is the last resort (decided with the developer, 2026-12-23).

- **First, prevent the error:** the code does it, the wrong option is not offered, what the model lacked is given to
  it, or the person is asked. In doubt the chat asks, never assumes.
- **A new check says why the error cannot be prevented before,** in its comment and in its pull request, with the error
  it stops, seen in a real turn.
- **It brings its measurement:** how often it acts, and the exams with and without it against `main`, the same day.
  One that does not measure better is not added.
- **A mend goes in the code or in the tool's result, not in the words the model is always given.** A word of the loop's
  prompt or of a tool's description changes answers that have nothing to do with it: one word lost four of the usual
  conversations (2026-12-28). A change to those words goes alone and is measured alone.
- **Never a word list or a case of one task:** the cause is fixed in the design, not patched for the failure seen.
- **Two kinds stay whatever they measure:** those that protect the person's notes or data, and those of privacy.
- `docs/HANDOFF.md` keeps the decision on each check, with its reason and its measurement. A check is removed the same
  way: with what covers its error, or with the measurement that shows it is not needed.
