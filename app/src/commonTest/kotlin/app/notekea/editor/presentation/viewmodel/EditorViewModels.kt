package app.notekea.editor.presentation.viewmodel

import app.notekea.cards.domain.CardFormat
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.editor.domain.AttachFileUseCase
import app.notekea.editor.domain.FakeAttachmentPicker
import app.notekea.editor.domain.FakeClipboardReader
import app.notekea.editor.domain.FakeNoteTimesReader
import app.notekea.editor.domain.FakeVideoCompressor
import app.notekea.editor.domain.FakeYouTubeDetails
import app.notekea.editor.domain.GetNoteStatsUseCase
import app.notekea.editor.domain.HandCards
import app.notekea.editor.domain.KeepUnsavedTextUseCase
import app.notekea.editor.domain.ObserveNoteOnDiskUseCase
import app.notekea.editor.domain.RenameAndUpdateLinksUseCase
import app.notekea.editor.domain.SaveNoteUseCase
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.noteinfo.NoteInfoTools
import app.notekea.editor.presentation.properties.PropertyTools
import kotlinx.coroutines.CoroutineDispatcher
import kotlin.time.Instant

/**
 * The fakes behind an [EditorViewModel] and the ViewModel over them with real use cases, shared by the editor's
 * ViewModel tests. [attachmentStore] sees the files [operations] holds and
 * [scanner] those of both, as the disk would.
 */
class EditorViewModels(
    dispatcher: CoroutineDispatcher,
    io: CoroutineDispatcher = dispatcher
) {
    val store = FakeNoteContentStore()
    val propertyPreferences = FakePropertyPreferencesStore()
    val operations = FakeNoteFileOperations()
    val attachmentStore = FakeAttachmentStore(operations)
    val scanner = FakeNoteScanner { attachmentStore.contents.keys }
    val settings = FakeVaultSettingsReader()
    val picker = FakeAttachmentPicker()
    val clipboard = FakeClipboardReader()
    val youTube = FakeYouTubeDetails()
    val videos = FakeVideoCompressor()
    val opener = FakeFileOpener()
    val times = FakeNoteTimesReader()
    private val dispatchers = FakeAppDispatchers(dispatcher, io)

    fun create(): EditorViewModel = EditorViewModel(
        VAULT,
        store,
        SaveNoteUseCase(store),
        ObserveNoteOnDiskUseCase(scanner),
        RenameAndUpdateLinksUseCase(
            scanner,
            RenameEntryUseCase(
                operations,
                ValidateFileNameUseCase()
            ),
            UpdateLinksAfterRenameUseCase(
                PlanLinkUpdatesUseCase(
                    store,
                    JetBrainsMarkdownLinkFinder()
                ),
                ApplyLinkUpdatesUseCase(store)
            )
        ),
        AttachmentTools(
            scanner,
            attachmentStore,
            settings,
            AttachFileUseCase(
                attachmentStore,
                settings,
                operations,
                FakeLocalCalendar(),
                FakeClock(Instant.parse(NOW))
            ),
            opener,
            picker,
            clipboard,
            youTube,
            videos,
            dispatchers
        ),
        fillTemplate(),
        propertyTools(),
        keepUnsavedText = KeepUnsavedTextUseCase(
            operations,
            store
        ),
        noteInfoTools = noteInfoTools(),
        handCards = HandCards(CardFormat::handAdded)
    )

    fun putOnDisk(path: RelativePath, text: String) {
        store.texts[path] = text
        scanner.addNote(file(path.value))
        operations.existing += path
    }

    private fun noteInfoTools(): NoteInfoTools = NoteInfoTools(
        GetNoteStatsUseCase(JetBrainsMarkdownLinkFinder()),
        times,
        dispatchers
    )

    private fun propertyTools(): PropertyTools = PropertyTools(
        FakeLocalCalendar(),
        FakeClock(Instant.parse(NOW)),
        propertyPreferences
    )

    private fun fillTemplate(): FillTemplateUseCase = FillTemplateUseCase(
        settings,
        store,
        FakeLocalCalendar(),
        FakeClock(Instant.parse(NOW))
    )

    companion object {
        private const val NOW = "2026-10-26T14:30:05Z"
    }
}
