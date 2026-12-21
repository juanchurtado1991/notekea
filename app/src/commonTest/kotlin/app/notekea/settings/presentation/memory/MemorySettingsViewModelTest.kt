package app.notekea.settings.presentation.memory

import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.settings.domain.NoteTrash
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Settings → Chat memory reads and writes `Notekea/Memory.md` (`docs/agent-memory.md`). */
@OptIn(ExperimentalCoroutinesApi::class)
class MemorySettingsViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()
    private val preferences = FakeAppPreferencesStore()

    // The trash as the vault tree's: the note leaves its place, every time it is there to move.
    private val trashed = mutableListOf<RelativePath>()
    private val trash = NoteTrash { _, path ->
        val isThere = store.texts.remove(path) != null
        if (isThere) trashed += path
        isThere
    }

    private val note = """
        ## People and names
        - "Laura" is [[Laura Castro]] <!-- 2026-11-15, chat: you chose -->

        ## About me
        - I live in Costa Rica <!-- 2026-11-15, settings -->
    """.trimIndent() + "\n"

    private fun viewModelOf() = MemorySettingsViewModel(
        noteContentStore = store,
        noteFileOperations = files,
        noteTrash = trash,
        attachmentStore = FakeAttachmentStore(),
        preferencesStore = preferences,
        localCalendar = FakeLocalCalendar(),
        clock = object : Clock {
            override fun now(): Instant = Instant.fromEpochSeconds(epochSeconds = 1_794_700_800)
        },
        vaultPath = VAULT
    )

    @Test
    fun `the memory shows as fields and learnt lines, a field typed is written once typing pauses`() =
        runTest(testDispatcher) {
            store.texts[MemoryNote.PATH] = note
            val viewModel = viewModelOf()
            advanceUntilIdle()
            val shown = viewModel.state.value

            viewModel.onIntent(intent = MemorySettingsIntent.OnFieldChange(MemoryField.COUNTRY, "Colom"))
            viewModel.onIntent(intent = MemorySettingsIntent.OnFieldChange(MemoryField.COUNTRY, "Colombia"))
            advanceUntilIdle()

            assertEquals(
                expected = listOf<Any?>(
                    "Costa Rica",
                    listOf("\"Laura\" is [[Laura Castro]]"),
                    true,
                    false
                ),
                actual = listOf(
                    shown.valueOf(field = MemoryField.COUNTRY),
                    shown.lines.map { it.text },
                    "- I live in Colombia <!--" in store.texts.getValue(MemoryNote.PATH),
                    "Costa Rica" in store.texts.getValue(MemoryNote.PATH)
                )
            )
        }

    @Test
    fun `a learnt line is forgotten, the switch is saved, and Forget everything moves the note to the trash`() =
        runTest(testDispatcher) {
            store.texts[MemoryNote.PATH] = note
            val viewModel = viewModelOf()
            advanceUntilIdle()

            viewModel.onIntent(intent = MemorySettingsIntent.OnForget(text = "\"Laura\" is [[Laura Castro]]"))
            viewModel.onIntent(intent = MemorySettingsIntent.OnToggle)
            advanceUntilIdle()
            val forgotten = store.texts.getValue(MemoryNote.PATH)

            viewModel.onIntent(intent = MemorySettingsIntent.OnForgetAll)
            viewModel.onIntent(intent = MemorySettingsIntent.OnForgetAllConfirm)
            advanceUntilIdle()

            assertEquals(
                expected = listOf<Any?>(false, false, MemoryNote.PATH),
                actual = listOf(
                    "Laura" in forgotten,
                    preferences.saved.chatMemory,
                    trashed.single()
                )
            )
        }

    // The code review of 2026-12-11: Forget everything moved the note to `.trash/Memory <date>.md` by hand, which
    // failed in a vault without a `.trash` folder; it now goes through the trash, as a deleted note, every time.
    @Test
    fun `Forget everything twice in a day trashes the note both times`() = runTest(testDispatcher) {
        val viewModel = viewModelOf()

        repeat(times = 2) {
            store.texts[MemoryNote.PATH] = note
            viewModel.onIntent(intent = MemorySettingsIntent.OnForgetAll)
            viewModel.onIntent(intent = MemorySettingsIntent.OnForgetAllConfirm)
            advanceUntilIdle()
        }

        assertEquals(
            expected = listOf<Any?>(listOf(MemoryNote.PATH, MemoryNote.PATH), false, null),
            actual = listOf(
                trashed,
                viewModel.state.value.hasFailed,
                store.texts[MemoryNote.PATH]
            )
        )
    }

    // The code review of 2026-12-11: a Forget within the pause after typing reloaded the note over the field, which
    // snapped back to the old value; both edits also read and wrote the whole note at once, so one was lost.
    @Test
    fun `a learnt line forgotten while a field waits to be saved keeps both changes`() =
        runTest(testDispatcher) {
            store.texts[MemoryNote.PATH] = note
            store.suspendsLikeDisk = true
            val viewModel = viewModelOf()
            advanceUntilIdle()

            viewModel.onIntent(intent = MemorySettingsIntent.OnFieldChange(MemoryField.COUNTRY, "Colombia"))
            advanceTimeBy(delayTime = 600.milliseconds)
            viewModel.onIntent(intent = MemorySettingsIntent.OnForget(text = "\"Laura\" is [[Laura Castro]]"))
            advanceUntilIdle()
            val written = store.texts.getValue(MemoryNote.PATH)

            assertEquals(
                expected = listOf<Any?>("Colombia", true, false),
                actual = listOf(
                    viewModel.state.value.valueOf(field = MemoryField.COUNTRY),
                    "- I live in Colombia <!--" in written,
                    "Laura" in written
                )
            )
        }

    // The developer's rule of 2026-12-07: the chat reads the pages it finds unless Settings says to ask first.
    @Test
    fun `asking before web pages are read is off, and turned on it is saved and shown`() =
        runTest(testDispatcher) {
            val viewModel = viewModelOf()
            advanceUntilIdle()
            val before = viewModel.state.value.asksBeforePages

            viewModel.onIntent(intent = MemorySettingsIntent.OnPagesAskToggle)
            advanceUntilIdle()

            assertEquals(
                expected = listOf(false, true, true),
                actual = listOf(
                    before,
                    viewModel.state.value.asksBeforePages,
                    preferences.saved.asksBeforePages
                )
            )
        }

    // The review of 2026-12-07: with a vault open the switch showed off whatever was saved (case 5.2-09).
    @Test
    fun `asking before web pages are read is shown as saved, with a vault open`() =
        runTest(testDispatcher) {
            preferences.save(preferences = preferences.saved.copy(asksBeforePages = true))
            val viewModel = viewModelOf()
            advanceUntilIdle()
            assertEquals(expected = true, actual = viewModel.state.value.asksBeforePages)
        }

    private companion object {
        const val VAULT = "/home/ana/Notes"
    }
}
