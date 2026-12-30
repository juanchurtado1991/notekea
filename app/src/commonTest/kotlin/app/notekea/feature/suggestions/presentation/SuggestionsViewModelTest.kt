package app.notekea.feature.suggestions.presentation

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.core.notes.domain.templates.TodayNote
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.suggestions.domain.FakeSuggestionPreferencesStore
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.suggestions.domain.FindSuggestionsUseCase
import app.notekea.feature.suggestions.domain.FolderChoice
import app.notekea.feature.suggestions.domain.ModelLook
import app.notekea.feature.suggestions.domain.ModelLooks
import app.notekea.feature.suggestions.domain.MoveTasksToTodayUseCase
import app.notekea.feature.suggestions.domain.SuggestionFixtures
import app.notekea.feature.suggestions.domain.SuggestionMarks
import app.notekea.feature.suggestions.domain.SuggestionMarksStore
import app.notekea.feature.suggestions.domain.facts.FactCheck
import app.notekea.feature.suggestions.domain.facts.FactLines
import app.notekea.feature.suggestions.domain.tips.Tip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SuggestionsViewModelTest : ViewModelTestBase() {
    private val contents = FakeNoteContentStore()
    private val marksStore = InMemoryMarks()
    private val preferences = FakeSuggestionPreferencesStore()
    private val days = MutableStateFlow(CalendarDate(2026, 12, 5))
    private val steps = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val folderEngine = FakeLlmEngine()

    private val viewModel by lazy {
        SuggestionsViewModel(
            VAULT,
            FindSuggestionsUseCase(JetBrainsMarkdownLinkFinder(), JetBrainsMarkdownMentionFinder()),
            MoveTasksToTodayUseCase(
                contents,
                ApplyLinkUpdatesUseCase(contents),
                TodayNote { null }
            ),
            LinkMentionUseCase(contents, ApplyLinkUpdatesUseCase(contents)),
            ModelLooks(
                FactLines(JetBrainsMarkdownLinkFinder()),
                FactCheck(FakeLlmEngine()),
                FolderChoice(folderEngine),
                FakeLlmEngine()
            ),
            marksStore,
            preferences,
            NoteTextCache(contents),
            FakeVaultSettingsReader(),
            days,
            FakeAppDispatchers(testDispatcher),
            steps
        )
    }

    private fun TestScope.vaultOf(vararg texts: Pair<String, String>) {
        texts.forEach { (path, text) -> contents.texts[RelativePath(path)] = text }
        val notes = texts.map { NoteFixtures.entry(it.first) }

        viewModel.onIntent(SuggestionsIntent.OnVaultChange(notes, emptyList()))

        advanceUntilIdle()
    }

    private fun ids(): List<String> = viewModel.state.value.suggestions
        .map { it.id }

    @Test
    fun `what is found shows, before the tab shows and after`() = runTest(testDispatcher) {
        vaultOf("Arepas.md" to "Serve with [[Hogao]]")
        val before = ids()
        viewModel.onIntent(SuggestionsIntent.OnShownChange(true))
        advanceUntilIdle()
        val after = ids()

        assertEquals(listOf(LINK, LINK), before + after)
    }

    @Test
    fun `a dismissed suggestion never comes back, a snoozed one waits a week`() = runTest(testDispatcher) {
        vaultOf("Arepas.md" to "Serve with [[Hogao]] and [[Ají]]")
        viewModel.onIntent(SuggestionsIntent.OnDismiss(LINK))
        viewModel.onIntent(SuggestionsIntent.OnSnooze(PEPPER))
        advanceUntilIdle()
        val kept = marksStore.marks

        assertEquals(
            listOf<Any>(emptyList<String>(), setOf(LINK), setOf(PEPPER)),
            listOf(ids(), kept.dismissed, kept.snoozed.keys)
        )
    }

    @Test
    fun `a link's action asks for its note to be made`() = runTest(testDispatcher) {
        vaultOf("Arepas.md" to "Serve with [[Hogao]]")
        val effect = async { viewModel.effects.first() }
        viewModel.onIntent(SuggestionsIntent.OnAct(LINK))
        advanceUntilIdle()

        val made = SuggestionsEffect.CreateNote(RelativePath("Arepas.md"), "Hogao")

        assertEquals(made, effect.await())
    }

    @Test
    fun `tasks with no note of today to go to stay, and the sidebar is asked for it`() = runTest(testDispatcher) {
        val look = SuggestionFixtures.lookOf(mapOf(OLD to "- [ ] Call the plumber"))
        contents.texts[RelativePath(OLD)] = "- [ ] Call the plumber"
        viewModel.onIntent(SuggestionsIntent.OnVaultChange(look.notes, emptyList()))
        advanceUntilIdle()
        val effect = async { viewModel.effects.first() }
        viewModel.onIntent(SuggestionsIntent.OnAct("tasks|$OLD"))
        advanceUntilIdle()

        assertEquals(
            listOf(SuggestionsEffect.OpenToday, listOf("tasks|$OLD"), "- [ ] Call the plumber"),
            listOf(effect.await(), ids(), contents.texts[RelativePath(OLD)])
        )
    }

    @Test
    fun `a tip is learnt when the person does what it teaches, and the next one waits for tomorrow`() =
        runTest(testDispatcher) {
            vaultOf()
            val first = viewModel.state.value.tip
            steps.emit("Chat: OnActionConfirm")
            advanceUntilIdle()

            assertEquals(
                listOf(Tip.NOTE_WITH_CHAT, null, 1),
                listOf(first, viewModel.state.value.tip, viewModel.state.value.learnt)
            )
        }

    @Test
    fun `a new day brings back what was snoozed until it, with no other change`() = runTest(testDispatcher) {
        vaultOf("Arepas.md" to "Serve with [[Hogao]]")
        viewModel.onIntent(SuggestionsIntent.OnSnooze(LINK))
        advanceUntilIdle()
        val snoozed = ids()
        days.value = days.value.plusDays(7)
        advanceUntilIdle()

        assertEquals(listOf(emptyList(), listOf(LINK)), listOf(snoozed, ids()))
    }

    @Test
    fun `a look of the model that breaks ends as failed`() = runTest(testDispatcher) {
        folderEngine.reply = { error("the grammar was refused") }
        vaultOf("Arepas.md" to "Corn.", "Recipes/Hogao.md" to "Tomato.", "Trips/Lisbon.md" to "Tram.")
        viewModel.onIntent(SuggestionsIntent.OnModelLook)
        advanceUntilIdle()

        assertEquals(1 to ModelLook.FAILED, folderEngine.generated.size to viewModel.state.value.modelLook)
    }

    private class InMemoryMarks : SuggestionMarksStore {
        var marks = SuggestionMarks()

        override suspend fun read(vaultPath: String): SuggestionMarks = marks

        override suspend fun write(vaultPath: String, marks: SuggestionMarks) {
            this.marks = marks
        }
    }

    private companion object {
        const val LINK = "link|Arepas.md|hogao"
        const val OLD = "journal/2026-12-03.md"
        const val PEPPER = "link|Arepas.md|ají"
    }
}
