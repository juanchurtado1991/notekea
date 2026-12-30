package app.notekea.feature.settings.presentation.memory

import app.notekea.core.common.FakeClock
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.memory.domain.MemoryField
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.FakeNoteScanner
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.settings.domain.NoteTrash
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MemorySettingsViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()
    private val preferences = FakeAppPreferencesStore()

    private val trashed = mutableListOf<RelativePath>()
    private var isTrashFailing = false
    private val trash = NoteTrash { _, path ->
        val isThere = path in store.texts

        when {
            isTrashFailing -> {
                Outcome.Failure(NotesError.OperationFailed(path.value))
            }

            isThere -> {
                store.texts -= path
                trashed += path
                Outcome.Success(Unit)
            }

            else -> {
                Outcome.Failure(NotesError.EntryMissing(path.value))
            }
        }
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
    fun `Forget everything with nothing remembered is no failure, and a trash that fails is said`() =
        runTest(testDispatcher) {
            val viewModel = viewModelOf()

            val shown = listOf(false, true).map { isFailing ->
                isTrashFailing = isFailing
                viewModel.onIntent(MemorySettingsIntent.OnForgetAll)
                viewModel.onIntent(MemorySettingsIntent.OnForgetAllConfirm)
                advanceUntilIdle()
                viewModel.state.value.isForgetting to viewModel.state.value.hasFailed
            }

            assertEquals(listOf(false to false, false to true), shown)
        }

    @Test
    fun `a failure said goes once the memory is read again`() = runTest(testDispatcher) {
        store.texts[MemoryNote.PATH] = note
        store.unreadable += MemoryNote.PATH
        val viewModel = viewModelOf()
        advanceUntilIdle()
        val failed = viewModel.state.value.hasFailed

        store.unreadable -= MemoryNote.PATH
        viewModel.onIntent(MemorySettingsIntent.OnShown)
        advanceUntilIdle()

        assertEquals(listOf(true, false), listOf(failed, viewModel.state.value.hasFailed))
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
