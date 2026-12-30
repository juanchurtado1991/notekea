package app.notekea.feature.graph.presentation

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.FakeVectorIndex
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.index.embedChunks
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.match.FuzzyMatcher
import app.notekea.core.notes.domain.text.MarkdownLineStripper
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.graph.domain.BuildNoteGraphUseCase
import app.notekea.feature.graph.domain.GraphPreferences
import app.notekea.feature.graph.domain.GraphPreferencesStore
import app.notekea.feature.graph.domain.LinkNotesUseCase
import app.notekea.feature.graph.presentation.model.GraphIntent
import app.notekea.feature.graph.presentation.viewmodel.GraphViewModel
import kotlin.test.BeforeTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
abstract class GraphViewModelFixture : ViewModelTestBase() {
    protected val store = FakeNoteContentStore()
    protected val embedder = FakeTextEmbedder()
    protected val index = FakeVectorIndex()
    protected val chunkNote = ChunkNoteUseCase(NoteSections(OutlineFinder()))
    protected val preferences = KeptPreferences()
    protected val viewModel by lazy {
        val dispatchers = FakeAppDispatchers(testDispatcher)
        val finder = JetBrainsMarkdownLinkFinder()

        val cache = NoteTextCache(store)

        GraphViewModel(
            VAULT,
            BuildNoteGraphUseCase(cache, finder, dispatchers),
            FindRelatedNotesUseCase(
                chunkNote,
                embedder,
                index,
                store,
                finder
            ),
            LinkNotesUseCase(store, ApplyLinkUpdatesUseCase(store)),
            ApplyLinkUpdatesUseCase(store),
            FuzzyMatcher(),
            cache,
            MarkdownLineStripper(),
            preferences,
            dispatchers
        )
    }

    @BeforeTest
    fun setUp() {
        store.texts[AREPAS] = "Mix the **flour**. See [[Menu]]."
        store.texts[MENU] = "Back to [[Arepas]] and [[Tasks]]."
        store.texts[TASKS] = "Buy flour."
        store.texts[LONE] = "Nothing here."
    }

    protected suspend fun indexed(paths: List<RelativePath>) {
        paths.forEach { path ->
            val chunks = chunkNote(path, store.texts.getValue(path))

            val embedded = embedChunks(embedder, path.nameWithoutExtension, chunks)

            val vectors = (embedded as Outcome.Success).value.map { (_, vector) -> vector }

            index.put(VAULT, path, chunks, vectors)
        }
    }

    protected fun TestScope.send(intent: GraphIntent) {
        viewModel.onIntent(intent)
        advanceUntilIdle()
        runCurrent()
    }

    protected fun runGraphTest(
        prepare: () -> Unit = {},
        body: suspend TestScope.() -> Unit
    ) = runViewModelTest(::viewModel) {
        prepare()

        send(GraphIntent.OnNotesChange(listOf(AREPAS, MENU, TASKS, LONE).map { entry(it.value) }))

        send(GraphIntent.OnShownChange(true))
        body()
    }

    protected class KeptPreferences : GraphPreferencesStore {
        var kept = GraphPreferences()

        override suspend fun read(vaultPath: String): GraphPreferences = kept

        override suspend fun write(vaultPath: String, preferences: GraphPreferences) {
            kept = preferences
        }
    }

    protected companion object {
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val MENU = RelativePath("Recipes/Menu.md")
        val TASKS = RelativePath("Guides/Tasks.md")
        val LONE = RelativePath("Lone.md")
        const val SAME_MEANING = "Corn flour and water and salt make a soft dough for the griddle every single morning."
    }
}
