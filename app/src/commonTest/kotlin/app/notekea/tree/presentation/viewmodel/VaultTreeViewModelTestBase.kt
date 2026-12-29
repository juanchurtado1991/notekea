package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.CreateNotes
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.FakeFileRevealer
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.CreateFolderUseCase
import app.notekea.tree.domain.DuplicateNoteUseCase
import app.notekea.tree.domain.FakeBookmarkStore
import app.notekea.tree.domain.FakeFileWatcher
import app.notekea.tree.domain.FakeNoteMetadataCache
import app.notekea.tree.domain.FakeNoteMetadataReader
import app.notekea.tree.domain.FakeTrash
import app.notekea.tree.domain.FakeTreePreferencesStore
import app.notekea.tree.domain.FlattenTreeUseCase
import app.notekea.tree.domain.FollowLinkUseCase
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.domain.ObserveVaultTreeUseCase
import app.notekea.tree.domain.OpenDailyNoteUseCase
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.BeforeTest
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
abstract class VaultTreeViewModelTestBase : ViewModelTestBase() {
    protected val scanner = FakeNoteScanner()
    protected val watcher = FakeFileWatcher()
    protected val metadataCache = FakeNoteMetadataCache()
    protected val operations = FakeNoteFileOperations()
    protected val trash = FakeTrash()
    protected val revealer = FakeFileRevealer()
    protected val preferences = FakeTreePreferencesStore()
    protected val contents = FakeNoteContentStore()
    protected val noteTextCache = NoteTextCache(contents)
    protected val opener = FakeFileOpener()
    protected val vaultSettings = FakeVaultSettingsReader()
    protected val clock = FakeClock(Instant.parse(NOW))
    protected val bookmarkStore = FakeBookmarkStore()

    @BeforeTest
    fun setUp() {
        listOf(WELCOME, ROADMAP).forEach { scanner.addNote(file(it)) }
    }

    /** Daily notes over the fakes, at [NOW] for a user two hours east of UTC, where it is already the next day. */
    protected fun newNoteTools(): NewNoteTools = NewNoteTools(
        CreateNotes.withoutProperties(operations),
        ApplyTemplateUseCase(
            FillTemplateUseCase(
                vaultSettings,
                contents,
                FakeLocalCalendar(2),
                clock
            ),
            contents
        ),
        vaultSettings,
        DuplicateNoteUseCase(
            operations,
            contents
        ),
        MoveEntryUseCase(operations)
    )

    protected fun dailyNoteTools(): DailyNoteTools = DailyNoteTools(
        vaultSettings,
        OpenDailyNoteUseCase(
            vaultSettings,
            operations,
            contents,
            FakeLocalCalendar(2),
            clock
        )
    )

    protected fun fromTemplate(): VaultTreeIntent = VaultTreeIntent.OnNoteFromTemplate(
        path(PROJECTS),
        path(MEETING_TEMPLATE),
        UNTITLED
    )

    protected fun TestScope.rename(viewModel: VaultTreeViewModel, from: String, to: String) {
        contents.texts.getOrPut(path("$to.md")) { "" }
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(from)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange(to))
        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()
    }

    protected fun TestScope.startedViewModel(): VaultTreeViewModel {
        val viewModel = VaultTreeViewModel(
            VAULT,
            PreviewPlatformConventions.linux,
            ObserveVaultTreeUseCase(
                scanner,
                FakeNoteMetadataReader(),
                watcher,
                metadataCache
            ),
            FlattenTreeUseCase(NaturalNameComparator()),
            newNoteTools(),
            CreateFolderUseCase(operations),
            RenameEntryUseCase(
                operations,
                ValidateFileNameUseCase()
            ),
            trash,
            revealer,
            fileOpener = opener,
            days = dailyNoteTools(),
            bookmarkStore = bookmarkStore,
            updateLinksAfterRename = UpdateLinksAfterRenameUseCase(
                PlanLinkUpdatesUseCase(
                    contents,
                    JetBrainsMarkdownLinkFinder()
                ),
                ApplyLinkUpdatesUseCase(contents)
            ),
            followLink = FollowLinkUseCase(
                CreateNotes.withoutProperties(operations),
                operations,
                ValidateFileNameUseCase(),
                vaultSettings
            ),
            treePreferencesStore = preferences,
            noteTextCache = noteTextCache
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
