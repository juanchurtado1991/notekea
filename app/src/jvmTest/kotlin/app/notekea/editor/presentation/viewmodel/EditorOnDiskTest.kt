package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.notekea.cards.domain.CardFormat
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioAttachmentStore
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.FakeFileOpener
import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.editor.data.OkioNoteTimesReader
import app.notekea.editor.domain.AttachFileUseCase
import app.notekea.editor.domain.FakeAttachmentPicker
import app.notekea.editor.domain.FakeClipboardReader
import app.notekea.editor.domain.FakeUnsavedDraftStore
import app.notekea.editor.domain.FakeVideoCompressor
import app.notekea.editor.domain.FakeYouTubeDetails
import app.notekea.editor.domain.GetNoteStatsUseCase
import app.notekea.editor.domain.HandCards
import app.notekea.editor.domain.ObserveNoteOnDiskUseCase
import app.notekea.editor.domain.SaveNoteUseCase
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.model.SaveStatus
import app.notekea.editor.presentation.noteinfo.NoteInfoTools
import app.notekea.editor.presentation.properties.PropertyTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okio.FileSystem
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * The editor over the real disk adapters, on a real file: what unit tests with fakes cannot prove. Time is real, so
 * each step waits for its result.
 */
@OptIn(ExperimentalCoroutinesApi::class, kotlin.io.path.ExperimentalPathApi::class)
class EditorOnDiskTest {
    private val locks = NoteLocks()
    private val picker = FakeAttachmentPicker()
    private val clipboard = FakeClipboardReader()
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val vault: Path = Files.createTempDirectory(TEMP_PREFIX)

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        main.close()
        vault.deleteRecursively()
    }

    @Test
    fun `typing autosaves a note with windows line breaks, keeping them and its frontmatter byte for byte`() {
        val note = vault.resolve(NOTE).apply { writeText(WINDOWS_NOTE) }

        val viewModel = editor()

        runBlocking(main) {
            viewModel.onIntent(EditorIntent.OnOpen(RelativePath(NOTE)))
        }

        awaitUntil { viewModel.buffer.text.isNotEmpty() }

        runBlocking(main) {
            viewModel.buffer.edit { append("Added line.\n") }
            Snapshot.sendApplyNotifications()
        }

        awaitUntil { viewModel.state.value.saveStatus == SaveStatus.SAVED }

        runBlocking(main) { viewModel.viewModelScope.cancel() }

        assertEquals(
            WINDOWS_NOTE + "Added line.\r\n",
            note.readText()
        )
    }

    @Test
    fun `a note deleted with its folder is brought back with both`() {
        val note = vault.resolve("Recipes/Sweet/Arepas.md")
        Files.createDirectories(note.parent)
        note.writeText(WINDOWS_NOTE)
        val viewModel = editor()

        runBlocking(main) {
            viewModel.onIntent(EditorIntent.OnOpen(RelativePath("Recipes/Sweet/Arepas.md")))
        }

        awaitUntil { viewModel.buffer.text.isNotEmpty() }
        vault.resolve("Recipes").deleteRecursively()
        awaitUntil { viewModel.state.value.isDeleted }
        runBlocking(main) { viewModel.onIntent(EditorIntent.OnRestore) }
        awaitUntil { viewModel.state.value.run { !isDeleted || saveError != null } }
        runBlocking(main) { viewModel.viewModelScope.cancel() }

        assertEquals(WINDOWS_NOTE, note.takeIf { Files.exists(it) }?.readText())
    }

    @Test
    fun `a property edited in the form rewrites only its line, the windows note otherwise byte for byte`() {
        // The frontmatter is patched, never encoded again as a whole.
        val note = vault.resolve(NOTE).apply { writeText(WINDOWS_NOTE) }

        val viewModel = editor()

        runBlocking(main) {
            viewModel.onIntent(EditorIntent.OnOpen(RelativePath(NOTE)))
        }

        awaitUntil { viewModel.state.value.properties != FrontmatterContent.None }

        val key = (viewModel.state.value.properties as FrontmatterContent.Properties)
            .properties
            .first()
            .key

        runBlocking(main) {
            viewModel.onIntent(
                PropertyIntent.OnValueChange(
                    key,
                    PropertyValue.Text(EDITED)
                )
            )
        }

        awaitUntil {
            note.readText() != WINDOWS_NOTE
        }

        runBlocking(main) { viewModel.viewModelScope.cancel() }

        assertEquals(
            WINDOWS_NOTE.replace(
                "$key: Written on Windows",
                "$key: $EDITED"
            ),
            note.readText()
        )
    }

    @Test
    fun `a note on disk opens with the outline of its body, which follows a heading typed into it`() {
        vault.resolve(NOTE).writeText(WINDOWS_NOTE)
        val viewModel = editor()

        runBlocking(main) {
            viewModel.onIntent(EditorIntent.OnOpen(RelativePath(NOTE)))
        }

        awaitUntil {
            viewModel.state.value.outline
                .isNotEmpty()
        }

        val opened = viewModel.state.value.outline.map {
            it.text to it.offset
        }

        runBlocking(main) {
            viewModel.buffer.edit { append("## Added heading\n") }
            Snapshot.sendApplyNotifications()
        }

        awaitUntil { viewModel.state.value.outline.size == 2 }

        runBlocking(main) { viewModel.viewModelScope.cancel() }

        assertEquals(
            listOf("Windows line endings" to 0) to
                listOf("Windows line endings", "Added heading"),
            opened to viewModel.state.value.outline
                .map { it.text }
        )
    }

    @Test
    fun `a file dropped from outside the vault is copied into attachments and embedded, then shown as found`() {
        vault.resolve(NOTE).writeText("Intro\n")

        val outside = Files.createTempFile(TEMP_PREFIX, ".pdf").apply { writeText("%PDF") }

        val viewModel = editor()

        runBlocking(main) {
            viewModel.onIntent(EditorIntent.OnOpen(RelativePath(NOTE)))
        }

        awaitUntil { viewModel.buffer.text.isNotEmpty() }

        runBlocking(main) {
            viewModel.buffer.edit { selection = TextRange(length) }

            viewModel.onIntent(
                EditorIntent.OnFilesDrop(listOf(outside.toString()))
            )
        }

        awaitUntil {
            viewModel.state.value.attachments
                .singleOrNull() is AttachmentView.File
        }

        runBlocking(main) { viewModel.viewModelScope.cancel() }

        val copied = "attachments/" + outside.fileName

        assertEquals(
            Triple("Intro\n\n![[${outside.fileName}]]\n\n", copied, "%PDF"),
            Triple(
                viewModel.buffer.text.toString(),
                (
                    viewModel.state.value.attachments
                        .single() as AttachmentView.File
                ).path.value,
                vault.resolve(copied).readText()
            )
        )

        Files.delete(outside)
    }

    /** The real attachment adapters on the temporary vault; the system's picker and clipboard are fakes. */
    private fun attachmentTools(scanner: OkioNoteScanner, dispatchers: JvmAppDispatchers): AttachmentTools {
        val attachmentStore = OkioAttachmentStore(
            FileSystem.SYSTEM,
            dispatchers
        )

        val settings = ObsidianVaultSettingsReader(
            FileSystem.SYSTEM,
            dispatchers
        )

        return AttachmentTools(
            scanner,
            attachmentStore,
            settings,
            AttachFileUseCase(
                attachmentStore,
                settings,
                OkioNoteFileOperations(
                    FileSystem.SYSTEM,
                    dispatchers,
                    locks
                ),
                JvmLocalCalendar(),
                Clock.System
            ),
            FakeFileOpener(),
            picker,
            clipboard,
            FakeYouTubeDetails(),
            FakeVideoCompressor(),
            dispatchers
        )
    }

    private fun editor(): EditorViewModel {
        Dispatchers.setMain(main)
        val dispatchers = JvmAppDispatchers()

        val store = OkioNoteContentStore(
            FileSystem.SYSTEM,
            dispatchers,
            NioNoteFileAttributes(),
            locks
        )

        val scanner = OkioNoteScanner(FileSystem.SYSTEM, dispatchers)

        return EditorViewModel(
            vault.toString(),
            store,
            OkioNoteFileOperations(FileSystem.SYSTEM, dispatchers, locks),
            SaveNoteUseCase(store),
            ObserveNoteOnDiskUseCase(scanner),
            RenameEntryUseCase(
                OkioNoteFileOperations(
                    FileSystem.SYSTEM,
                    dispatchers,
                    locks
                ),
                ValidateFileNameUseCase()
            ),
            attachmentTools(scanner, dispatchers),
            fillTemplate(store, dispatchers),
            propertyTools(),
            keepUnsavedText = KeepUnsavedTextUseCase(
                OkioNoteFileOperations(
                    FileSystem.SYSTEM,
                    dispatchers,
                    locks
                ),
                store
            ),
            draftStore = FakeUnsavedDraftStore(),
            noteInfoTools = NoteInfoTools(
                GetNoteStatsUseCase(JetBrainsMarkdownLinkFinder()),
                OkioNoteTimesReader(
                    FileSystem.SYSTEM,
                    dispatchers
                ),
                dispatchers
            ),
            handCards = HandCards(CardFormat::handAdded)
        )
    }

    private fun propertyTools(): PropertyTools = PropertyTools(
        FakeLocalCalendar(),
        Clock.System,
        FakePropertyPreferencesStore()
    )

    private fun fillTemplate(
        store: OkioNoteContentStore,
        dispatchers: JvmAppDispatchers
    ): FillTemplateUseCase = FillTemplateUseCase(
        ObsidianVaultSettingsReader(
            FileSystem.SYSTEM,
            dispatchers
        ),
        store,
        FakeLocalCalendar(),
        Clock.System
    )

    private fun awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS

        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for the editor" }

            // Edits the ViewModel makes reach its own text observer once the snapshot is applied, as a frame does.
            runBlocking(main) { Snapshot.sendApplyNotifications() }
            Thread.sleep(POLL_MILLIS)
        }
    }

    companion object {
        private const val EDITED = "Tested"
        private const val NOTE = "Windows note.md"
        private const val POLL_MILLIS = 20L
        private const val TEMP_PREFIX = "notekea-editor"
        private const val TIMEOUT_MILLIS = 5_000L
        private const val WINDOWS_NOTE = "---\r\ntitle: Written on Windows\r\ntags: [crlf]\r\n---\r\n" +
            "# Windows line endings\r\n\r\nEvery line ends with CR LF.\r\n"
    }
}
