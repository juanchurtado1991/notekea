package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.FakeClock
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.attachments.FakeAttachmentStore
import app.notekea.core.notes.domain.files.FakeFileOpener
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.properties.FakePropertyPreferencesStore
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.text.KeepUnsavedTextUseCase
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.editor.domain.attachments.AttachFileUseCase
import app.notekea.feature.editor.domain.attachments.FakeAttachmentPicker
import app.notekea.feature.editor.domain.attachments.FakeClipboardReader
import app.notekea.feature.editor.domain.attachments.FakeVideoCompressor
import app.notekea.feature.editor.domain.attachments.FakeYouTubeDetails
import app.notekea.feature.editor.domain.blocks.HandCards
import app.notekea.feature.editor.domain.note.FakeNoteTimesReader
import app.notekea.feature.editor.domain.note.FakeUnsavedDraftStore
import app.notekea.feature.editor.domain.note.GetNoteStatsUseCase
import app.notekea.feature.editor.domain.note.ObserveNoteOnDiskUseCase
import app.notekea.feature.editor.domain.note.SaveNoteUseCase
import app.notekea.feature.editor.presentation.attachments.AttachmentTools
import app.notekea.feature.editor.presentation.noteinfo.NoteInfoTools
import app.notekea.feature.editor.presentation.properties.PropertyTools
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher

class EditorViewModels(dispatcher: CoroutineDispatcher, io: CoroutineDispatcher = dispatcher) {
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
    var poster: ByteArray? = null
    val opener = FakeFileOpener()
    val times = FakeNoteTimesReader()
    val drafts = FakeUnsavedDraftStore()
    private val dispatchers = FakeAppDispatchers(dispatcher, io)

    fun create(): EditorViewModel = EditorViewModel(
        VAULT,
        store,
        operations,
        SaveNoteUseCase(store),
        ObserveNoteOnDiskUseCase(scanner),
        RenameEntryUseCase(operations, ValidateFileNameUseCase()),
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
            dispatchers,
            { _, _ -> poster }
        ),
        fillTemplate(),
        propertyTools(),
        keepUnsavedText = KeepUnsavedTextUseCase(operations, store),
        draftStore = drafts,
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
