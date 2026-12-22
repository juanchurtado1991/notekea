package app.notekea.settings.presentation.files

import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.FakeVaultSettingsWriter
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/** Settings → Files reads and writes the vault's `.obsidian` settings, once typing pauses (5.2, 2026-11-11). */
@OptIn(ExperimentalCoroutinesApi::class)
class FilesSettingsViewModelTest : ViewModelTestBase() {
    @Test
    fun `the vault's settings show, a folder typed is written once typing pauses, a failure is said`() =
        runTest(testDispatcher) {
            val writer = FakeVaultSettingsWriter()
            val attachmentStore = FakeAttachmentStore()

            val viewModel = FilesSettingsViewModel(
                FakeVaultSettingsReader(
                    "Assets",
                    DailyNoteSettings(
                        "Journal",
                        "YYYY-MM-DD",
                        null
                    )
                ),
                writer,
                attachmentStore,
                FakeLocalCalendar(),
                Clock.System,
                "/home/ana/Notes"
            )

            advanceUntilIdle()
            val shown = viewModel.state.value

            "files/img".forEachIndexed { index, _ ->
                viewModel.onIntent(
                    FilesSettingsIntent.OnAttachmentsChange(
                        "files/img".take(
                            index + 1
                        )
                    )
                )
            }

            advanceUntilIdle()
            writer.fails = true
            viewModel.onIntent(FilesSettingsIntent.OnTemplatesFolderChange("Templates"))
            advanceUntilIdle()

            assertEquals(
                listOf<Any?>(
                    "Assets",
                    "Journal",
                    listOf("app.json attachmentFolderPath=files/img"),
                    true
                ),
                listOf(
                    shown.attachments,
                    shown.dailyFolder,
                    writer.written,
                    viewModel.state.value.hasFailed
                )
            )
        }

    @Test
    fun `typing in one folder and then another writes both`() = runTest(testDispatcher) {
        val writer = FakeVaultSettingsWriter()

        val viewModel = FilesSettingsViewModel(
            FakeVaultSettingsReader(),
            writer,
            FakeAttachmentStore(),
            FakeLocalCalendar(),
            Clock.System,
            "/home/ana/Notes"
        )

        advanceUntilIdle()
        viewModel.onIntent(FilesSettingsIntent.OnAttachmentsChange("files"))
        viewModel.onIntent(FilesSettingsIntent.OnTemplatesFolderChange("Templates"))
        advanceUntilIdle()

        // Before the fix the second field's pause cancelled the first one's write (bug hunt, 2026-11-11).
        assertEquals(
            listOf(
                "app.json attachmentFolderPath=files",
                "templates.json folder=Templates"
            ),
            writer.written
        )
    }

    // The code review of 2026-11-22: Settings shown again before the pause ended put the old folder back and wrote it.
    @Test
    fun `a folder chosen and not saved yet stays when the settings are read again`() = runTest(testDispatcher) {
        val writer = FakeVaultSettingsWriter()

        val viewModel = FilesSettingsViewModel(
            FakeVaultSettingsReader("Assets"),
            writer,
            FakeAttachmentStore(),
            FakeLocalCalendar(),
            Clock.System,
            "/home/ana/Notes"
        )

        advanceUntilIdle()
        viewModel.onIntent(FilesSettingsIntent.OnAttachmentsChange("files"))
        viewModel.onIntent(FilesSettingsIntent.OnShown)
        advanceUntilIdle()

        assertEquals(
            listOf<Any>("files", listOf("app.json attachmentFolderPath=files")),
            listOf(viewModel.state.value.attachments, writer.written)
        )
    }

    // The developer's smoke of 2026-11-13: free text fields nobody understood. The folders are the vault's own, and
    // a date format shows as a date.
    @Test
    fun `the folders offered are the vault's, without the hidden ones, and each format shows a date written in it`() =
        runTest(testDispatcher) {
            val attachmentStore = FakeAttachmentStore()

            listOf("Journal/Daily/2026-11-13.md", "attachments/plate.png", ".obsidian/app.json", "Welcome.md")
                .forEach { attachmentStore.contents[RelativePath(it)] = byteArrayOf() }

            // A folder with nothing in it yet: made to hold the attachments, it could not be chosen (2026-11-13).
            attachmentStore.emptyFolders += RelativePath("Media")

            val viewModel = FilesSettingsViewModel(
                FakeVaultSettingsReader(
                    dailyNotes = DailyNoteSettings(
                        "Diario",
                        "dddd D",
                        null
                    )
                ),
                FakeVaultSettingsWriter(),
                attachmentStore,
                FakeLocalCalendar(),
                FixedClock,
                "/home/ana/Notes"
            )

            advanceUntilIdle()
            val state = viewModel.state.value

            assertEquals(
                listOf<Any>(
                    listOf("Journal", "Journal/Daily", "Media", "attachments"),
                    listOf("Diario", "Journal", "Journal/Daily", "Media", "attachments"),
                    listOf("2026-11-13", "13-11-2026", "11-13-2026", "2026.11.13", "13.11.2026", "20261113", "dddd D")
                ),
                listOf(
                    state.folders,
                    state.foldersWith(state.dailyFolder),
                    state.formats.map { it.example }
                )
            )
        }

    private object FixedClock : Clock {
        override fun now(): Instant = Instant.parse("2026-11-13T12:00:00Z")
    }

    @Test
    fun `without a vault there is nothing to change`() = runTest(testDispatcher) {
        val viewModel = FilesSettingsViewModel(
            FakeVaultSettingsReader(),
            FakeVaultSettingsWriter(),
            FakeAttachmentStore(),
            FakeLocalCalendar(),
            Clock.System,
            null
        )

        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.hasVault)
    }
}
