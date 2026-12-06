package app.notekea.suggestions.presentation

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.templates.TodayNote
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.suggestions.domain.FakeSuggestionPreferencesStore
import app.notekea.suggestions.domain.FindFoldersUseCase
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.LinkMentionsUseCase
import app.notekea.suggestions.domain.MoveTasksToTodayUseCase
import app.notekea.suggestions.domain.SuggestionMarks
import app.notekea.suggestions.domain.SuggestionMarksStore
import app.notekea.suggestions.domain.Tip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The Suggestions tab: what is found, hidden for good or a week, a dot for news, tips learnt by use. */
@OptIn(ExperimentalCoroutinesApi::class)
class SuggestionsViewModelTest : ViewModelTestBase() {
    private val contents = FakeNoteContentStore()
    private val marksStore = InMemoryMarks()
    private val preferences = FakeSuggestionPreferencesStore()
    private val steps = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val viewModel by lazy {
        SuggestionsViewModel(
            vaultPath = VAULT,
            findSuggestions = FindSuggestionsUseCase(
                linkFinder = JetBrainsMarkdownLinkFinder(),
                mentionFinder = JetBrainsMarkdownMentionFinder()
            ),
            moveTasksToToday = MoveTasksToTodayUseCase(
                noteContentStore = contents,
                applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = contents),
                todayNote = TodayNote { null }
            ),
            linkMentions = LinkMentionsUseCase(
                linkMention = LinkMentionUseCase(
                    noteContentStore = contents,
                    applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = contents)
                )
            ),
            folders = FolderLooks(
                findFolders = FindFoldersUseCase(
                    findRelatedNotes = FindRelatedNotesUseCase(
                        chunkNote = ChunkNoteUseCase(
                            noteSections = NoteSections(outlineFinder = OutlineFinder())
                        ),
                        textEmbedder = FakeTextEmbedder(),
                        vectorIndex = FakeVectorIndex(),
                        noteContentStore = contents,
                        linkFinder = JetBrainsMarkdownLinkFinder()
                    )
                )
            ),
            marksStore = marksStore,
            preferencesStore = preferences,
            noteTextCache = NoteTextCache(contentStore = contents),
            vaultSettingsReader = FakeVaultSettingsReader(),
            clock = FakeClock(currentTime = NOW),
            localCalendar = FakeLocalCalendar(),
            dispatchers = FakeAppDispatchers(dispatcher = testDispatcher),
            steps = steps
        )
    }

    private fun TestScope.vaultOf(vararg texts: Pair<String, String>) {
        texts.forEach { (path, text) -> contents.texts[RelativePath(value = path)] = text }
        val notes = texts.map { NoteFixtures.entry(path = it.first) }

        viewModel.onIntent(
            intent = SuggestionsIntent.OnVaultChange(notes = notes, attachments = emptyList())
        )

        advanceUntilIdle()
    }

    private fun ids(): List<String> = viewModel.state.value.suggestions.map { it.id }

    @Test
    fun `what is found shows, with a dot until the tab shows it`() = runTest(testDispatcher) {
        vaultOf("Arepas.md" to "Serve with [[Hogao]]")
        val before = viewModel.state.value.hasNews
        viewModel.onIntent(intent = SuggestionsIntent.OnShownChange(isShown = true))
        advanceUntilIdle()
        val after = viewModel.state.value.hasNews

        assertEquals(
            expected = listOf(LINK, "true", "false"),
            actual = ids() + "$before" + "$after"
        )
    }

    @Test
    fun `a dismissed suggestion never comes back, a snoozed one waits a week`() =
        runTest(testDispatcher) {
            vaultOf("Arepas.md" to "Serve with [[Hogao]] and [[Ají]]")
            viewModel.onIntent(intent = SuggestionsIntent.OnDismiss(id = LINK))
            viewModel.onIntent(intent = SuggestionsIntent.OnSnooze(id = PEPPER))
            advanceUntilIdle()
            val kept = marksStore.marks

            assertEquals(
                expected = listOf<Any>(emptyList<String>(), setOf(LINK), setOf(PEPPER)),
                actual = listOf(ids(), kept.dismissed, kept.snoozed.keys)
            )
        }

    @Test
    fun `a link's action asks for its note to be made`() = runTest(testDispatcher) {
        vaultOf("Arepas.md" to "Serve with [[Hogao]]")
        val effect = async { viewModel.effects.first() }
        viewModel.onIntent(intent = SuggestionsIntent.OnAct(id = LINK))
        advanceUntilIdle()

        val made = SuggestionsEffect.CreateNote(
            source = RelativePath(value = "Arepas.md"),
            target = "Hogao"
        )

        assertEquals(
            expected = made,
            actual = effect.await()
        )
    }

    @Test
    fun `a tip is learnt when the person does what it teaches, and the next one waits for tomorrow`() =
        runTest(testDispatcher) {
            vaultOf()
            val first = viewModel.state.value.tip
            steps.emit(value = "Chat: OnActionConfirm")
            advanceUntilIdle()

            assertEquals(
                expected = listOf(Tip.NOTE_WITH_CHAT, null, 1),
                actual = listOf(first, viewModel.state.value.tip, viewModel.state.value.learnt)
            )
        }

    private class InMemoryMarks : SuggestionMarksStore {
        var marks = SuggestionMarks()

        override suspend fun read(vaultPath: String): SuggestionMarks = marks

        override suspend fun write(vaultPath: String, marks: SuggestionMarks) {
            this.marks = marks
        }
    }

    private companion object {
        // 2026-12-05, noon.
        val NOW = Instant.parse(input = "2026-12-05T12:00:00Z")
        const val LINK = "link|Arepas.md|hogao"
        const val PEPPER = "link|Arepas.md|ají"
    }
}
