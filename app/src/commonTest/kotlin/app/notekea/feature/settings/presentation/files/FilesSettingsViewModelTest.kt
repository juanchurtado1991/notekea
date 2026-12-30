package app.notekea.feature.settings.presentation.files

import app.notekea.core.common.FakeClock
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.settings.FakeVaultSettingsWriter
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.ui.mvi.ViewModelTestBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class FilesSettingsViewModelTest : ViewModelTestBase() {
    @Test
    fun `the vault's settings show, a folder chosen is written at once, a failure is said`() = runTest(testDispatcher) {
        val writer = FakeVaultSettingsWriter()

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
            FakeNoteScanner(),
            FakeLocalCalendar(),
            Clock.System,
            "/home/ana/Notes"
        )

        advanceUntilIdle()
        val shown = viewModel.state.value

        // No time passes: a choice made just before quitting is not lost.
        viewModel.onIntent(FilesSettingsIntent.OnAttachmentsChange("files/img"))
        runCurrent()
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
    fun `choosing one folder and then another writes both`() = runTest(testDispatcher) {
        val writer = FakeVaultSettingsWriter()

        val viewModel = FilesSettingsViewModel(
            FakeVaultSettingsReader(),
            writer,
            FakeNoteScanner(),
            FakeLocalCalendar(),
            Clock.System,
            "/home/ana/Notes"
        )

        advanceUntilIdle()
        viewModel.onIntent(FilesSettingsIntent.OnAttachmentsChange("files"))
        viewModel.onIntent(FilesSettingsIntent.OnTemplatesFolderChange("Templates"))
        advanceUntilIdle()

        assertEquals(listOf("app.json attachmentFolderPath=files", "templates.json folder=Templates"), writer.written)
    }

    @Test
    fun `a choice that could not be saved shows what the vault still has`() = runTest(testDispatcher) {
        val reader = FakeVaultSettingsReader("Assets")
        val writer = FakeVaultSettingsWriter(reader)

        val viewModel = FilesSettingsViewModel(
            reader,
            writer,
            FakeNoteScanner(),
            FakeLocalCalendar(),
            Clock.System,
            "/home/ana/Notes"
        )

        advanceUntilIdle()
        writer.fails = true
        viewModel.onIntent(FilesSettingsIntent.OnAttachmentsChange("files"))
        advanceUntilIdle()

        assertEquals("Assets" to true, viewModel.state.value.attachments to viewModel.state.value.hasFailed)
    }

    @Test
    fun `a folder chosen while the settings are read again stays`() = runTest(testDispatcher) {
        val reader = FakeVaultSettingsReader("Assets")
        val writer = FakeVaultSettingsWriter(reader)

        val viewModel = FilesSettingsViewModel(
            reader,
            writer,
            FakeNoteScanner(),
            FakeLocalCalendar(),
            Clock.System,
            "/home/ana/Notes"
        )

        advanceUntilIdle()
        viewModel.onIntent(FilesSettingsIntent.OnShown)
        viewModel.onIntent(FilesSettingsIntent.OnAttachmentsChange("files"))
        viewModel.onIntent(FilesSettingsIntent.OnShown)
        advanceUntilIdle()

        assertEquals(
            listOf<Any>("files", listOf("app.json attachmentFolderPath=files")),
            listOf(viewModel.state.value.attachments, writer.written)
        )
    }

    @Test
    fun `the folders offered are the vault's, and each format shows a date written in it`() = runTest(testDispatcher) {
        val scanner = FakeNoteScanner()

        scanner.folders += listOf("attachments", "Journal", "Journal/Daily", "Media").map(::RelativePath)

        val viewModel = FilesSettingsViewModel(
            FakeVaultSettingsReader(
                dailyNotes = DailyNoteSettings(
                    "Diario",
                    "dddd D",
                    null
                )
            ),
            FakeVaultSettingsWriter(),
            scanner,
            FakeLocalCalendar(),
            FakeClock(Instant.parse("2026-11-13T12:00:00Z")),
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

    @Test
    fun `without a vault there is nothing to change`() = runTest(testDispatcher) {
        val viewModel = FilesSettingsViewModel(
            FakeVaultSettingsReader(),
            FakeVaultSettingsWriter(),
            FakeNoteScanner(),
            FakeLocalCalendar(),
            Clock.System,
            null
        )

        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.hasVault)
    }
}
