package app.notekea.settings.presentation.memory

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.settings.domain.NoteTrash
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Settings → Chat memory reads and writes `Notekea/Memory.md`. */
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

    private val note =
        """
        ## People and names
        - "Laura" is [[Laura Castro]] <!-- 2026-11-15, chat: you chose -->

        ## About me
        - I live in Costa Rica <!-- 2026-11-15, settings -->
        """.trimIndent() + "\n"

    private fun viewModelOf() = MemorySettingsViewModel(
        store,
        files,
        trash,
        FakeNoteScanner(),
        preferences,
        FakeLocalCalendar(),
        FakeClock(Instant.fromEpochSeconds(1_794_700_800)),
        VAULT
    )

    @Test
    fun `the memory shows as fields and learnt lines, a field entered is written`() = runTest(testDispatcher) {
        store.texts[MemoryNote.PATH] = note
        val viewModel = viewModelOf()
        advanceUntilIdle()
        val shown = viewModel.state.value

        viewModel.onIntent(MemorySettingsIntent.OnFieldCommit(MemoryField.COUNTRY, "Colombia"))
        advanceUntilIdle()

        assertEquals(
            listOf<Any?>(
                "Costa Rica",
                listOf("\"Laura\" is [[Laura Castro]]"),
                true,
                false
            ),
            listOf(
                shown.valueOf(MemoryField.COUNTRY),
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

            viewModel.onIntent(MemorySettingsIntent.OnForget("\"Laura\" is [[Laura Castro]]"))
            viewModel.onIntent(MemorySettingsIntent.OnToggle)
            advanceUntilIdle()
            val forgotten = store.texts.getValue(MemoryNote.PATH)

            viewModel.onIntent(MemorySettingsIntent.OnForgetAll)
            viewModel.onIntent(MemorySettingsIntent.OnForgetAllConfirm)
            advanceUntilIdle()

            assertEquals(
                listOf<Any?>(false, false, MemoryNote.PATH),
                listOf(
                    "Laura" in forgotten,
                    preferences.saved.chatMemory,
                    trashed.single()
                )
            )
        }

    @Test
    fun `the lines that do not fit in what the chat is given are marked, and none are once they do`() =
        runTest(testDispatcher) {
            val long = List(40) { "The notes of the team number $it go in the folder of the year they were written in" }
            store.texts[MemoryNote.PATH] = long.joinToString("\n") { "- $it" }
            val viewModel = viewModelOf()
            advanceUntilIdle()
            val before = viewModel.state.value
            val marked = before.leftOut.map { it.text }

            marked.forEach { viewModel.onIntent(MemorySettingsIntent.OnForget(it)) }
            advanceUntilIdle()

            assertEquals(
                listOf<Any>(true, long.takeLast(marked.size), emptySet<Any>()),
                listOf(marked.isNotEmpty(), marked, viewModel.state.value.leftOut)
            )
        }

    // The code review of 2026-12-11: Forget everything moved the note to `.trash/Memory <date>.md` by hand, which
    // failed in a vault without a `.trash` folder; it now goes through the trash, as a deleted note, every time.
    @Test
    fun `Forget everything twice in a day trashes the note both times`() = runTest(testDispatcher) {
        val viewModel = viewModelOf()

        repeat(2) {
            store.texts[MemoryNote.PATH] = note
            viewModel.onIntent(MemorySettingsIntent.OnForgetAll)
            viewModel.onIntent(MemorySettingsIntent.OnForgetAllConfirm)
            advanceUntilIdle()
        }

        assertEquals(
            listOf<Any?>(listOf(MemoryNote.PATH, MemoryNote.PATH), false, null),
            listOf(
                trashed,
                viewModel.state.value.hasFailed,
                store.texts[MemoryNote.PATH]
            )
        )
    }

    // A field was written over what the chat learnt between the note's reading and its writing.
    @Test
    fun `a memory note changed as a field is about to be written keeps the change, and it is said`() =
        runTest(testDispatcher) {
            store.texts[MemoryNote.PATH] = note
            val viewModel = viewModelOf()
            advanceUntilIdle()

            val learnt = note + "- My sister is Ana <!-- 2026-11-15, chat -->\n"
            store.staleReads += note
            store.texts[MemoryNote.PATH] = learnt
            viewModel.onIntent(MemorySettingsIntent.OnFieldCommit(MemoryField.COUNTRY, "Colombia"))
            advanceUntilIdle()

            assertEquals(
                listOf<Any?>(learnt, true),
                listOf(store.texts[MemoryNote.PATH], viewModel.state.value.hasFailed)
            )
        }

    // A note that could not be read was taken for a missing one, and a field replaced all of it.
    @Test
    fun `a memory note that cannot be read is left as it is, and said`() = runTest(testDispatcher) {
        store.texts[MemoryNote.PATH] = note
        store.unreadable += MemoryNote.PATH
        val viewModel = viewModelOf()

        viewModel.onIntent(MemorySettingsIntent.OnFieldCommit(MemoryField.COUNTRY, "Colombia"))
        advanceUntilIdle()

        assertEquals(note, store.texts[MemoryNote.PATH])
        assertEquals(true, viewModel.state.value.hasFailed)
    }

    // Both edits read and wrote the whole note at once, so one was lost.
    @Test
    fun `a learnt line forgotten while a field is saved keeps both changes`() = runTest(testDispatcher) {
        store.texts[MemoryNote.PATH] = note
        store.suspendsLikeDisk = true
        val viewModel = viewModelOf()
        advanceUntilIdle()

        viewModel.onIntent(MemorySettingsIntent.OnFieldCommit(MemoryField.COUNTRY, "Colombia"))
        viewModel.onIntent(MemorySettingsIntent.OnForget("\"Laura\" is [[Laura Castro]]"))
        advanceUntilIdle()
        val written = store.texts.getValue(MemoryNote.PATH)

        assertEquals(
            listOf<Any?>("Colombia", true, false),
            listOf(
                viewModel.state.value.valueOf(MemoryField.COUNTRY),
                "- I live in Colombia <!--" in written,
                "Laura" in written
            )
        )
    }

    @Test
    fun `the window closing waits for the field just left to be written`() = runTest(testDispatcher) {
        store.texts[MemoryNote.PATH] = note
        store.suspendsLikeDisk = true
        val viewModel = viewModelOf()
        advanceUntilIdle()

        val done = CompletableDeferred<Unit>()
        viewModel.onIntent(MemorySettingsIntent.OnFieldCommit(MemoryField.COUNTRY, "Colombia"))
        viewModel.onIntent(MemorySettingsIntent.OnFlushRequest(done))
        done.await()

        assertEquals(true, "- I live in Colombia <!--" in store.texts.getValue(MemoryNote.PATH))
    }

    // The developer's rule of 2026-12-07: the chat reads the pages it finds unless Settings says to ask first.
    @Test
    fun `asking before web pages are read is off, and turned on it is saved and shown`() = runTest(testDispatcher) {
        val viewModel = viewModelOf()
        advanceUntilIdle()
        val before = viewModel.state.value.asksBeforePages

        viewModel.onIntent(MemorySettingsIntent.OnPagesAskToggle)
        advanceUntilIdle()

        assertEquals(
            listOf(false, true, true),
            listOf(
                before,
                viewModel.state.value.asksBeforePages,
                preferences.saved.asksBeforePages
            )
        )
    }

    // The review of 2026-12-07: with a vault open the switch showed off whatever was saved (case 5.2-09).
    @Test
    fun `asking before web pages are read is shown as saved, with a vault open`() = runTest(testDispatcher) {
        preferences.update { it.copy(asksBeforePages = true) }
        val viewModel = viewModelOf()
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value.asksBeforePages)
    }

    private companion object {
        const val VAULT = "/home/ana/Notes"
    }
}
