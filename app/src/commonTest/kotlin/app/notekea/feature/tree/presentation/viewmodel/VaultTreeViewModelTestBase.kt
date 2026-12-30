package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.FakeClock
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.CreateNotes
import app.notekea.core.notes.domain.files.FakeFileOpener
import app.notekea.core.notes.domain.files.FakeFileRevealer
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.notes.domain.files.NoteFixtures.path
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.tree.domain.bookmarks.FakeBookmarkStore
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.CreateFolderUseCase
import app.notekea.feature.tree.domain.files.DuplicateNoteUseCase
import app.notekea.feature.tree.domain.files.FakeTrash
import app.notekea.feature.tree.domain.files.FollowLinkUseCase
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase
import app.notekea.feature.tree.domain.tree.FakeTreePreferencesStore
import app.notekea.feature.tree.domain.tree.FlattenTreeUseCase
import app.notekea.feature.tree.domain.watch.FakeFileWatcher
import app.notekea.feature.tree.domain.watch.FakeNoteMetadataCache
import app.notekea.feature.tree.domain.watch.FakeNoteMetadataReader
import app.notekea.feature.tree.domain.watch.ObserveVaultTreeUseCase
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import kotlin.test.BeforeTest
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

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
        DuplicateNoteUseCase(operations, contents),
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
            RenameEntryUseCase(operations, ValidateFileNameUseCase()),
            trash,
            revealer,
            fileOpener = opener,
            days = dailyNoteTools(),
            bookmarkStore = bookmarkStore,
            updateLinksAfterRename = UpdateLinksAfterRenameUseCase(
                PlanLinkUpdatesUseCase(contents, JetBrainsMarkdownLinkFinder()),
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
