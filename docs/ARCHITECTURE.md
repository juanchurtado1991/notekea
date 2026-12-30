# Notekea — Architecture Decisions

`GUIDELINES.md` says *what* principles apply (SOLID, Clean Architecture, Koin, MVI). This document fixes *how*:
the concrete patterns every feature uses, so that every contributor — human or AI — writes features the same way.
When a pattern here and a third-party skill disagree, this document wins.

Decided on 2026-10-23. Changing a decision requires updating this file in the same pull request.

## 1. Package layout

```
app.notekea
├── core
│   ├── common          What everything may use and that uses nothing of ours: Outcome, AppDispatchers, and by concept
│   │                   figures/, files/ (RelativePath), markdown/, text/, time/
│   ├── designsystem    Theme, tokens, the gallery, and components/ in folders by kind: tabs, menus, fields, markdown,
│   │                   attachments, feedback, layout, settings
│   ├── ui              What screens share: mvi/ (BaseViewModel, ViewModelHost), environment/, files/, language/,
│   │                   links/, llm/, menu/, notes/, settings/, shortcuts/, text/, video/, window/, zoom/
│   ├── appearance      App-wide look the user sets: color theme, window bounds and the UI zoom (UiZoomLevels, its store)
│   ├── di              Koin module that binds the parts of core
│   ├── documents       Reading documents (PDF, Office) as text, for the index and the chat
│   ├── download        Downloading and installing what the app does not ship with
│   ├── embedding       The embedding model's port, used by the index and search
│   ├── llm             The chat model's port (LlmEngine), used by the chat, the queries and the actions
│   ├── logging         The log file and what Copy diagnostics reads
│   ├── memory          The lines of what the chat remembers
│   ├── notes           What features share about notes; in domain/ by concept: attachments/, cards/, charts/, files/,
│   │                   frontmatter/, index/ (chunks, vectors, related notes), links/, match/, mentions/, properties/,
│   │                   settings/, sidepanel/, tasks/, templates/, text/
│   ├── platform        Platform abstraction (PLATFORM_GUIDELINES.md)
│   ├── preferences     The app's own preferences (language, opening the last vault, the editor's text)
│   ├── settings        What Settings and the chat share about Settings (topics, the spotlight)
│   ├── suggestions     What features share about suggestions
│   └── web             Searching the web and the browser that reads its pages
├── feature
│   └── <feature>       ai, cards, charts, chat, clips, connections, documents, editor, graph, query, search, settings,
│       │               suggestions, sync, tasks, templates, tree, vault
│       ├── domain          Entities, <Feature>Error, repository interfaces, use cases
│       ├── data            Implementations of the domain interfaces, JSON models and mappers
│       ├── presentation    <Screen>State, <Screen>Intent, <Screen>Effect, <Screen>ViewModel, <Screen>Screen
│       └── di              <Feature>Module (Koin)
├── shell               Assembles the window (VaultWindow): workspace/ (panes, tabs, side panel, dialogs), tabs/ (the
│                       views opened as tabs), follow/ (what follows what between features), data/chat (what carries
│                       out the chat's actions)
└── di                  App-level Koin module that includes every feature module
```

**A large screen is split into folders** (decided with the developer on 2026-11-09, as in a modular Android app):
once a feature's `presentation` holds about 15 files or more, its entry composable (`EditorScreen`, `VaultSidebar`)
stays at its root and the rest goes into `viewmodel/` (the ViewModel and its parts), `model/` (State, Intent, Effect,
UI models, preview data), `view/` (the composables) and one folder per self-contained section (`find/`, `toolbar/`,
`attachments/`…), each of which may hold the same folders when it grows. A smaller feature stays flat. A sealed
type's subtypes stay in its package (Kotlin requires it), so `PropertyIntent` lives in `model/` with `EditorIntent`.

- `app` also has an Android target, with two files in `androidMain`, only so Android Studio renders the common
  `@Preview`s; there is no Android app (`LIBRARIES.md`, Android Gradle Plugin).
- **The parts of `core` never use each other in circles,** and `common` uses none of them. Enforced by Konsist.
- `domain` depends on nothing but `core.common`, the `domain` of another part of `core`, and the Kotlin standard library / coroutines.
- `data` depends on `domain`; platform implementations live in `jvmMain` under the same package.
- `presentation` depends on `domain` (use cases), never on `data`.
- **Features never depend on each other.** What two features share lives in `core`; when one feature's screen shows
  another's (the open vault showing the notes tree), it takes a composable slot and the app fills it in `main.kt`
  (`WelcomeScreen(openedVaultContent = …)`). Enforced by Konsist.
- **`shell` assembles the features,** like `main.kt`: it may depend on every feature, and no feature or `core` depends on
  it. A screen that needs several features belongs there. Enforced by Konsist.
- **`core.notes` holds only what two features use.** A file enters it when a second feature needs it, not before.
- **New work starts as its own feature,** never inside an existing one. Features are packages, not Gradle modules, as
  long as a full compile stays short (`docs/history.md`, "Notes feature split spike").
- One top-level class, interface or object per file, named after it; JSON models, interfaces and utility functions each
  in their own file (`GUIDELINES.md` §2, "File organization").

## 2. Naming

| Element | Convention | Example |
|---|---|---|
| Use case | Verb + noun + `UseCase`, single `operator fun invoke` (only when it decides something, §10) | `OpenVaultUseCase`, `FindRelatedNotesUseCase` |
| Domain interface | Noun, no prefix or suffix | `NoteContentStore`, `VectorIndex`, `GitRepository` |
| Implementation | Named after the technology or source, never `Impl` | `OkioNoteContentStore`, `LuceneVectorIndex`, `JGitRepository` |
| Domain error | `<Feature>Error` sealed interface | `VaultError`, `ChatError` |
| JSON model | The plain name, only in `data`. Where the domain has that name, or it is a reply of the model: `Stored<Name>` for what a file of the app keeps, `<Name>Json` for what is only read | `OEmbed`, `StoredChatTurn`, `ModelCatalogJson` |
| Mapper | Function `toDomain()` / `toStored()` in `data` | `ModelCatalogJson.toDomain()` |
| MVI contract | `<Screen>State`, `<Screen>Intent`, `<Screen>Effect`, one file each | `WelcomeState.kt` |
| ViewModel | `<Screen>ViewModel` | `WelcomeViewModel` |
| Composables | `<Screen>Screen` (stateful, takes the ViewModel), `<Screen>Content` (stateless) | `WelcomeScreen`, `WelcomeContent` |
| Koin module | `<feature>Module` value | `vaultModule` |
| Test double | `Fake<Interface>` in `commonTest` under the feature's package | `FakeNoteContentStore`, `FakeLlmEngine` |

## 3. Error handling

Expected failures are **values**, not exceptions.

```kotlin
sealed class Outcome<out T, out E> {
    data class Success<T>(val value: T) : Outcome<T, Nothing>()
    data class Failure<E>(val error: E) : Outcome<Nothing, E>()

    fun valueOrNull(): T?                       // for a caller that treats every failure alike
    fun errorOrNull(): E?
    inline fun <R> map(transform: (T) -> R): Outcome<R, E>
}

sealed interface VaultError {
    data class FolderMissing(val path: String) : VaultError
    data class PermissionDenied(val path: String) : VaultError
}

suspend fun openVault(
    path: String
): Outcome<Vault, VaultError>
```

- Every feature defines its own `<Feature>Error` sealed interface with the failures the UI must handle.
- Use cases and repository interfaces return `Outcome<T, <Feature>Error>` for operations that can fail
  in expected ways, and plain values for operations that cannot.
- Exceptions thrown by libraries (Okio, JGit, Lucene, llama.cpp) are caught **in `data`** and mapped to the
  feature's error type. They never cross into `domain` or `presentation`.
- `CancellationException` is always rethrown, never mapped.
- Truly unexpected exceptions (bugs) are not caught in `data`; `BaseViewModel.launchGuarded` catches them at the
  edge, logs them (without note content) and moves the screen to its generic error state.
- Every `<Feature>Error` case has a user-facing message resource and is covered by a reducer test.

## 4. MVI

All ViewModels extend one base class, `core.ui.mvi.BaseViewModel`:

```kotlin
abstract class BaseViewModel<S, I, E>(
    initialState: S
) : ViewModel() {
    val state: StateFlow<S>                    // single source of truth for the screen
    val effects: Flow<E>                       // one-shot events, delivered once
    abstract fun onIntent(intent: I)           // the only public entry point
    protected fun reduce(transform: (S) -> S)  // the only way to change state
    protected fun emit(effect: E)
    protected fun launchGuarded(
        onError: (Throwable) -> Unit,
        block: suspend () -> Unit
    )

    protected val logger: Logger               // tagged with the ViewModel's class name
    protected fun launchLogged(                // launchGuarded for a failure that is only logged
        message: String,
        severity: Severity = Severity.Error,
        block: suspend () -> Unit
    )
    protected fun hostOf(onError: (Throwable) -> Unit): ViewModelHost<S, E>
}
```

- A ViewModel never declares a logger or a log tag of its own, and work whose failure is only logged goes through
  `launchLogged`; `launchGuarded` is for a failure the screen shows.
- `Outcome` is read with `when` where each failure matters, and with `valueOrNull()`, `errorOrNull()` and `map`
  where they are all alike: never `(x as? Outcome.Success)?.value`.

- Each screen has `<Screen>State.kt` (immutable `data class` with defaults for the initial state),
  `<Screen>Intent.kt` (`sealed interface`) and `<Screen>Effect.kt` (`sealed interface`), one file each.
- `State` models the UI states explicitly (`isLoading`, `error: <Feature>Error?`, content), so empty, loading,
  error and content are all representable and testable.
- `reduce` lambdas are pure; complex transitions are extracted into pure functions and unit tested directly.
- **A ViewModel that grows is split by sub-feature, never into one long helper** (`GUIDELINES.md` §6). It keeps routing
  its intents and coordinating what spans the parts (open, save, rename); each part is an `internal` class of its own
  (`EditorFind`, `EditorFiles`, `TreeBookmarks`…) that shares the state through a small `internal` host interface that
  extends `ViewModelHost` (the state, `reduce`, `emit`, `launch`) and the ViewModel implements with a private object
  delegating to `hostOf` (`EditorHost`, `TreeHost`, `WelcomeHost`). Parts never hold another copy of the state. A screen
  is split the same way: one `internal` composable per section.
- Long editable text is the one exception to "everything in `State`": the note editor's body lives in a
  `TextFieldState` owned by the ViewModel (`EditorViewModel.buffer`), which the text field edits directly and the
  ViewModel observes, so a keystroke does not copy the whole note into `State`. `State` keeps what the UI shows about
  it (path, saved, conflict…).
- A screen without one-shot events uses `Nothing` as its effect type instead of an empty `Effect` interface.
  Native dialogs that return a value (the folder picker) are suspend calls behind a domain port, not effects, so
  the ViewModel handles the result and tests use a fake.
- Composables: `<Screen>Screen` collects `state` and `effects` and passes them to `<Screen>Content`, which is
  stateless (`state` + `onIntent`). `<Screen>Content` has one `@Preview` per UI state (empty, loading, error,
  content…) built from sample `<Screen>State` values (`GUIDELINES.md` §6).

## 5. Coroutines and time

- Dispatchers are injected through `core.common.AppDispatchers` (`main`, `default`, `io`); no code references
  `Dispatchers.IO` / `Dispatchers.Default` directly. Tests inject a `StandardTestDispatcher`.
- Long-running work (indexing, downloads, generation) is exposed as `Flow` and is cancellable.
- Current time comes from an injected `kotlin.time.Clock` (daily notes, sync timestamps), never from
  `Clock.System` inside business code, so dates are testable.
- Observable data (vault contents, index progress, sync status) is exposed as `Flow`/`StateFlow` from `domain`
  interfaces; one-off operations are `suspend` functions.

## 6. Dependency injection (Koin)

- Each feature exposes one `<feature>Module` with its bindings; `di.appModule` includes them all.
- Platform implementations are bound in a `jvmMain` platform module per feature
  (`single<TokenStore> { KeyringTokenStore(...) }`), selected at startup.
- Bindings are to interfaces: `single<NoteContentStore> { OkioNoteContentStore(...) }`.
- ViewModels are declared with `viewModelOf(::WelcomeViewModel)`; use cases with `factoryOf(::OpenVaultUseCase)`.
- `desktopModules` (jvmMain) lists every module of the desktop app; `main` starts Koin with it and
  `DesktopModulesTest` builds the same graph with `koinApplication` (no global Koin) and resolves its root bindings.
- Modules use the Koin DSL (`module { }`, `factoryOf`, `single<Interface> { }`), not Koin annotations.

## 7. UI text and resources

- Every user-visible string lives in Compose resources (`composeResources/values/strings.xml`, in English) and,
  in the same change, its Spanish in `values-es/strings.xml`. Another language is one more `values-<lang>/strings.xml`.
- Composables use `stringResource(Res.string.<key>)`; keys are `snake_case`, grouped by screen prefix
  (`welcome_open_folder`).
- Brand names and file-format literals are constants, not resources.
- Exception: the developer-only design system gallery (`core.designsystem.gallery`), never reachable from a
  packaged build, uses constants for its sample texts.
- Icons and fonts live in `composeResources` as well (fonts: see `LIBRARIES.md` §8).

## 8. Testing strategy

| Layer | What is tested | How |
|---|---|---|
| `domain` | Use cases, pure logic (chunking, link resolution, date formats) | `commonTest`, fakes for every interface |
| `data` | Mapping, file system behavior, error mapping | `commonTest` with Okio `FakeFileSystem`; `jvmTest` only for JVM libraries (Lucene, JGit) using temporary directories |
| `presentation` | ViewModels and reducers: every intent, every state transition, every error case | `commonTest`, `kotlinx-coroutines-test` + Turbine, fake use cases |
| Integration | The real adapters together, on real files: saving, watching, line endings, links on disk | `jvmTest` with a temporary directory (`EditorOnDiskTest`), every step (`GUIDELINES.md` §10) |
| Screens | A screen driven through its states, including fast or repeated input | `jvmTest` with `headlessScene` (`NotekeaMarkdownCodeTest`, `QuickSwitcherContentTest`); every scene runs on the AWT event thread (`UiThread.run` in `jvmTest`), as in the app |
| Smoke cases | Every case of `MVP_SMOKE_TEST.md`, the real app driven through its UI on copies of the smoke data | `AutomatedCase` or `ManualCase` in `:auto-test`, on Test Buddy (`:test-buddy`); automated cases run in CI and on the testers' machines |
| Architecture | Layer boundaries and conventions in this document | Konsist tests in `jvmTest`, run by their own task, `:app:architectureTest`, as Konsist keeps every parsed file in memory |
| AI quality | Retrieval recall and citation accuracy | Evaluation sets (`ROADMAP.md` 2.8, 3.4), run on demand |

- **Architecture tests** (`app/src/jvmTest/.../architecture/ArchitectureTest.kt`, `./gradlew :app:architectureTest`) enforce: domain imports
  no other layer and no framework (Compose, Koin, Okio, Ktor, JGit, Lucene, llama.cpp, `java.io`/`java.nio`);
  presentation does not import data; `<Feature>Error` types are sealed and live in domain; JSON models live in data;
  no `Impl` classes; interfaces have no default bodies and are not extended with extension functions or properties; use cases live in domain with a single `operator fun invoke`; ViewModels extend
  `BaseViewModel` and live in presentation; no `KoinComponent`; no direct `Dispatchers.*` outside
  `JvmAppDispatchers`; no `Clock.System` outside `di`; no `Color(0x…)` outside the theme package; no Material 3 component
  outside the design system (§11); every `<Screen>Content` has a `@Preview` in its file; one top-level
  class, interface or object per file; no public top-level functions in files that declare a type; constants in
  the class's `companion object`, which is the last element of the class (these file-structure rules also cover
  tests and the `:ktlint-rules` module).
  A new convention in this document comes with its Konsist rule in the same pull request.
- **Unit tests never load a real model.** Fakes of the ports stand in for it: a fake `TextEmbedder` (2.3) returns
  deterministic vectors and `FakeLlmEngine` scripted generations. Tests that load a real model are named
  `*RealModelTest` and stay out of `check`, which every pull request runs: `./gradlew :app:modelTest` runs them,
  and so does the nightly build on the three systems. Today they are the bundled embedding model's
  (`LlamaTextEmbedderRealModelTest`, `ChunkTokensRealModelTest`, `ROADMAP.md` 2.2), which also prove its native
  library loads everywhere, and `RetrievalEvalRealModelTest` (2.8), which holds hybrid search to its recall@5 baseline;
  the chat models' (3.2) join them.
- Unit tests never touch the real user home, network or clock.

## 9. Logging

- Kermit, with one tag per class. Info and above also go to `logs/notekea.log` in the app data folder
  (`FileLogWriter`, rotated at 1 MB, three files kept), which About's Copy diagnostics and the Auto-Test's report read.
- An error is logged by its types, a file system's reason and the line of the app where it was met, never its message:
  a file's error names the note.
- Never log note content, titles, chunks, prompts, answers or embeddings (`GUIDELINES.md` §13). Log ids,
  counts, durations, error types and paths relative to the vault.

## 10. Reference implementations

New code copies the structure of these features instead of inventing its own. Read them before writing a feature.

| Concern | Reference | Files |
|---|---|---|
| Domain model, port and use case | `core.platform.domain` | `PlatformConventions`, `SystemEnvironment` (port), `ResolvePlatformConventionsUseCase` |
| Platform implementation of a port | `core.platform.data` (jvmMain) | `JvmSystemEnvironment` |
| Koin wiring | `core.platform.di`, `di` | `platformModule`, `jvmPlatformModule`, `appModule`, `desktopModules`, `main.kt` |
| Unit tests with fakes | `commonTest` `core.platform.domain` | `FakeSystemEnvironment`, `ResolvePlatformConventionsUseCaseTest` |
| Dependency graph test | `jvmTest` `di` | `DesktopModulesTest` |
| Theme tokens and shared UI components (§11) | `core.designsystem.theme`, `core.designsystem.components` | `NotekeaTheme`, `AccentSchemes`, `NotekeaDimensions`, `NotekeaButton`, `NotekeaTabStrip`, `EmptyState`, `ErrorBanner`… |
| MVI screen (State, Intent, ViewModel, Screen, Content) | `feature.vault.presentation.welcome` | `WelcomeState`, `WelcomeIntent`, `WelcomeViewModel`, `WelcomeReducers`, `WelcomeScreen`, `WelcomeContent` (one preview per state) |
| Data adapters on KMP libraries, tested with in-memory fakes | `feature.vault.data` | `OkioVaultFileSystem` (Okio `FakeFileSystem`), `SettingsRecentVaultsStore` (`MapSettings`) |
| ViewModel tests over real use cases and fake ports | `commonTest` `feature.vault` | `VaultFixture`, `WelcomeViewModelTest` |

The pattern in short: a **port** (interface) in `domain` for anything the platform provides, its **adapter** in `data`
of the platform source set, **all decisions in a use case** in `commonMain` tested with a hand-written **fake**, and
**Koin modules** that bind the adapter to the port.

**A use case holds a decision, never only a call** (decided in `ROADMAP.md` 1.16). Write one when it decides
something (validates, picks, combines two ports, maps errors, orders steps); when the ViewModel only needs one port's
operation as it is (`Trash.moveToTrash`, `AttachmentStore.read`), it calls the port directly, injected like a use
case, and its test uses the port's fake. A use case that only forwards one call is dead weight: a file, a binding and
a test that check nothing. Review this when a use case's body becomes one line.

## 11. Design system

Every reusable UI element comes from the design system in `core.designsystem.components`, styled only with the
theme tokens of `core.designsystem.theme`. Screens compose these components; they never style Material components
themselves.

- **Use before you write.** Buttons and compact icon buttons, text fields and inline text fields, list items, tree
  items (with or without an icon) and skeleton rows, tabs with a count and document tab strips (closable, draggable,
  with a menu), check boxes (alone, or with their text: `NotekeaLabeledCheckbox`), tool rails, grid cards with a
  picture, toolbar capsules, chips, property fields edited in place, date fields with a compact month calendar,
  tooltips that name shortcuts, segmented controls, dialogs, keycaps, coming-soon notices, the logo, badges, cards,
  section headers (small capitals, folding, with a count) and the animated fold under them, a status bar with
  clickable labels, separators and a progress item, a progress bar, scroll areas with a desktop scrollbar
  (`NotekeaScrollArea`, `NotekeaLazyScrollArea`), action rows with keycaps (an empty pane's start actions), empty
  states, error banners, context menus (nestable, with checked choices, explained options and submenus) and menu
  buttons, a grid size picker, attachments (image, file chip, missing file, embedded note), confirmation dialogs and a
  resizable split pane (its panel at the start or the end, floating over the content when there is no room) already
  exist (see the gallery: `./gradlew :app:run -Pgallery`).
- **Layout and look rules decided in 1.14:**
  - Text pages are as wide as `PAGE_SHARE` (70 %) of their pane, between 760 and 1100 dp; never a fixed width.
  - The UI zoom is a `LocalDensity` scale provided once by `UiZoom` around the window; screens read the zoom from
    `LocalUiZoom` (to show or reset it) and never scale themselves.
  - Motion uses `NotekeaDimensions.MOTION_SHORT_MILLIS` (folds, fades), `MOTION_PANEL_MILLIS` (panels) and
    `MOTION_LONGEST_MILLIS`; folding content goes through `NotekeaFold`.
  - Colors with a meaning of their own (the bookmark star, file kinds: pictures, PDFs, sounds and videos) live in
    `NotekeaColors`; a file's icon and color come from `feature.tree.presentation.filepreview` (`fileIconOf`, `fileTintOf`) so
    the tree, the bookmarks and the tabs agree.
  - A list's selection is filled while it has the keyboard and a quiet grey otherwise; the focus ring is only for a
    keyboard position that is not the selection.
  - A toolbar never wraps: what does not fit moves into its More menu (`ToolbarFit`).
- **Keyboard focus looks the same everywhere:** a 2 dp primary border on the component's own shape, with no gap
  (`Modifier.focusBorder` in `core.designsystem.components`; `NotekeaButton` draws it as its border, in the text
  color on filled buttons). A new clickable component applies it before its `clickable`.
- **Icons come from `NotekeaIcons`** (`core.designsystem.theme`), named by meaning (`NewNote`, `Delete`); only that
  file imports the icon library (Lucide, `LIBRARIES.md` §2). Enforced by Konsist.
- **Missing piece? Add it to the design system**, not to the feature: a new file in `core.designsystem.components`
  named `Notekea<Element>` (or a descriptive name such as `EmptyState`), colors and sizes from the theme, optional
  parts as nullable slots, and a sample in the gallery in the same pull request, in the components/ folder of its
  kind. Example still to come: snackbars.
- **Enforced by Konsist:** outside `core.designsystem.components` and
  `core.designsystem.theme`, importing a Material 3 component (`Button`, `OutlinedTextField`, `Tab`,
  `TabRow`, `Badge`, `AlertDialog`, `Card`, chips, `Checkbox`, `Switch`, `DropdownMenu`, `Snackbar`… or
  `androidx.compose.material3.*`) fails the build.
- Layout primitives and plain content stay allowed everywhere: `Text`, `Surface`, `Icon`, `MaterialTheme`, and the
  foundation layouts (`Row`, `Column`, `Box`, lazy lists).

## 12. The chat: one loop (M3, M4)

Local models are small, so precision comes from the steps around the model, not from the model alone (`ROADMAP.md` M3).
Every request of the chat, of the whole vault or of the open note or its folder, is worked on by one loop on every model
(`docs/agent-loop.md`; decided with the developer on 2026-11-27, measured in `docs/history.md`, "Gemma plan"):

```
request ─▶ router (a kind of work) ─▶ frame (which notes it means) ─▶ call ─▶ tool ─▶ result ─▶ … ─▶ end
                                                                       (one at a time, 30 at most)
end: an answer from what was found (streamed, with its sources and tables) · a question with buttons ·
     the card of its changes (written out, done only on Do it) · a step shown at once · talk, help, overview
```

- **`chat/domain`** is laid out by the turn's stages: `turn` (`RunTurnUseCase`, its state), `understand` (the router,
  what a request asks), `frame` (which notes it means), `loop` (the step loop, its prompt and offered tools), `guards`
  (`ChatRules` and the holds), `finish` (the answer, the card's grounding and review, the web offer), `tools` (a small
  set for each kind of work, `LoopTools`, `Toolsets`, 25 at most: looking, figures worked out by the app, changes
  proposed and never done by the model, the app, the web, the memory, the ends), `actions` (`ActionStep`, `VaultNames`,
  `CheckPlanUseCase`), `writing` (the notes a card writes, clips), `model` (`ModelJson`, the words the model copies)
  and `replies` (talk, help, the overview).
- **Ports:** `LlmEngine` (generation, streaming and grammar-constrained JSON, and the reranker) implemented in
  `jvmMain` with java-llama.cpp; `PassageSearch` gives the reranked passages of the index (none under its gate).
- **Structured steps never parse free text:** every call is JSON constrained by a grammar and parsed with Ghost;
  only the answer is free text, written from what the turn found and nothing else (`AgentFinalAnswer`).
- **Deterministic checks first:** a change is checked against the vault (`CheckPlanUseCase`) and its notes are
  written out (`ComposeNotesUseCase`) before the card; the checks of a turn (`ChatRules`) hold an end the code can
  tell is wrong (an answer with no note read, a change of a note not named) and say why.
- **Progress is part of the contract:** a turn emits a `Flow` of `AgentStep`s (each move, the notes being written,
  the answer so far) that the chat lists instead of a bare spinner.
- **Rules:** no special cases for words or tasks; a change to a prompt, a tool or a check ships only
  with the blind pool measured on the models, never lower than before.
