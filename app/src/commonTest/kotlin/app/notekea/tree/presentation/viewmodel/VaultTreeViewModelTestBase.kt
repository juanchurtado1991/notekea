package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.CreateFolderUseCase
import app.notekea.tree.domain.DuplicateNoteUseCase
import app.notekea.tree.domain.FakeBookmarkStore
import app.notekea.tree.domain.FakeFileRevealer
import app.notekea.tree.domain.FakeFileWatcher
import app.notekea.tree.domain.FakeNoteMetadataCache
import app.notekea.tree.domain.FakeNoteMetadataReader
import app.notekea.tree.domain.FakeTrash
import app.notekea.tree.domain.FakeTreePreferencesStore
import app.notekea.tree.domain.FlattenTreeUseCase
import app.notekea.tree.domain.FollowLinkUseCase
import app.notekea.tree.domain.GetDailyNoteSettingsUseCase
import app.notekea.tree.domain.LowercaseAppFoldersUseCase
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.domain.ObserveVaultTreeUseCase
import app.notekea.tree.domain.OpenDailyNoteUseCase
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
abstract class VaultTreeViewModelTestBase {
    protected val testDispatcher = StandardTestDispatcher()
    protected val scanner = FakeNoteScanner()
    protected val watcher = FakeFileWatcher()
    protected val operations = FakeNoteFileOperations()
    protected val trash = FakeTrash()
    protected val revealer = FakeFileRevealer()
    protected val preferences = FakeTreePreferencesStore()
    protected val contents = FakeNoteContentStore()
    protected val opener = FakeFileOpener()
    protected val vaultSettings = FakeVaultSettingsReader()
    protected val bookmarkStore = FakeBookmarkStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher = testDispatcher)
        listOf(WELCOME, ROADMAP).forEach { scanner.addNote(file = file(path = it)) }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    protected fun path(value: String): RelativePath = RelativePath(value = value)

    /** Daily notes over the fakes, at [NOW] for a user two hours east of UTC, where it is already the next day. */
    protected fun newNoteTools(): NewNoteTools = NewNoteTools(
        createNote = CreateNoteUseCase(noteFileOperations = operations),
        applyTemplate = ApplyTemplateUseCase(
            fillTemplate = FillTemplateUseCase(
                vaultSettingsReader = vaultSettings,
                noteContentStore = contents,
                localCalendar = FakeLocalCalendar(offsetHours = 2),
                clock = FakeClock(currentTime = Instant.parse(input = NOW))
            ),
            noteContentStore = contents
        ),
        vaultSettings = vaultSettings,
        duplicateNote = DuplicateNoteUseCase(
            noteFileOperations = operations,
            noteContentStore = contents
        ),
        moveEntry = MoveEntryUseCase(noteFileOperations = operations)
    )

    protected fun dailyNoteTools(): DailyNoteTools = DailyNoteTools(
        getDailyNoteSettings = GetDailyNoteSettingsUseCase(vaultSettingsReader = vaultSettings),
        openDailyNote = OpenDailyNoteUseCase(
            vaultSettingsReader = vaultSettings,
            noteFileOperations = operations,
            noteContentStore = contents,
            localCalendar = FakeLocalCalendar(offsetHours = 2),
            clock = FakeClock(currentTime = Instant.parse(input = NOW))
        )
    )

    protected fun fromTemplate(): VaultTreeIntent = VaultTreeIntent.OnNoteFromTemplate(
        folder = path(PROJECTS),
        template = path(MEETING_TEMPLATE),
        baseName = UNTITLED
    )

    protected fun TestScope.rename(viewModel: VaultTreeViewModel, from: String, to: String) {
        contents.texts.getOrPut(key = path("$to.md")) { "" }
        viewModel.onIntent(intent = VaultTreeIntent.OnRenameRequest(path = path(from)))
        viewModel.onIntent(intent = VaultTreeIntent.OnRenameTextChange(text = to))
        viewModel.onIntent(intent = VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()
    }

    protected fun runTreeTest(block: suspend TestScope.() -> Unit) = runTest(
        context = testDispatcher
    ) { block() }

    protected fun TestScope.startedViewModel(): VaultTreeViewModel {
        val viewModel = VaultTreeViewModel(
            vaultPath = VAULT,
            platformConventions = PreviewPlatformConventions.linux,
            observeVaultTree = ObserveVaultTreeUseCase(
                noteScanner = scanner,
                noteMetadataReader = FakeNoteMetadataReader(),
                fileWatcher = watcher,
                noteMetadataCache = FakeNoteMetadataCache()
            ),
            flattenTree = FlattenTreeUseCase(naturalNameComparator = NaturalNameComparator()),
            newNotes = newNoteTools(),
            createFolder = CreateFolderUseCase(noteFileOperations = operations),
            renameEntry = RenameEntryUseCase(
                noteFileOperations = operations,
                validateFileName = ValidateFileNameUseCase()
            ),
            trash = trash,
            fileRevealer = revealer,
            fileOpener = opener,
            days = dailyNoteTools(),
            bookmarkStore = bookmarkStore,
            updateLinksAfterRename = UpdateLinksAfterRenameUseCase(
                planLinkUpdates = PlanLinkUpdatesUseCase(
                    noteContentStore = contents,
                    linkFinder = JetBrainsMarkdownLinkFinder()
                ),
                applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = contents)
            ),
            followLink = FollowLinkUseCase(
                createNote = CreateNoteUseCase(noteFileOperations = operations),
                noteFileOperations = operations,
                validateFileName = ValidateFileNameUseCase()
            ),
            treePreferencesStore = preferences,
            lowercaseAppFolders = LowercaseAppFoldersUseCase(
                noteScanner = scanner,
                vaultSettings = vaultSettings,
                renameEntry = RenameEntryUseCase(
                    noteFileOperations = operations,
                    validateFileName = ValidateFileNameUseCase()
                ),
                updateLinksAfterRename = UpdateLinksAfterRenameUseCase(
                    planLinkUpdates = PlanLinkUpdatesUseCase(
                        noteContentStore = contents,
                        linkFinder = JetBrainsMarkdownLinkFinder()
                    ),
                    applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = contents)
                )
            )
        )

        advanceUntilIdle()

        return viewModel
    }

    companion object {
        const val BUG = "bug"
        const val NOW = "2026-10-26T23:30:00Z"
        const val TODAY = "journal/2026-10-27.md"
        const val MEETING_TEMPLATE = "templates/Meeting.md"
        const val MENU = "attachments/Weekly menu.pdf"
        const val PLATE = "attachments/Arepas plate.png"
        const val PROJECTS = "Projects"
        const val ROADMAP = "Projects/Roadmap.md"
        const val UNTITLED = "Untitled"
        const val WELCOME = "Welcome.md"
    }
}
