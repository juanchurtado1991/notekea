package app.notekea.search.presentation.switcher

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.MarkdownLineStripper
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import app.notekea.search.domain.SearchNoteContentUseCase
import app.notekea.search.domain.SearchNotesUseCase
import app.notekea.search.domain.SearchPassagesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** The palette over the real search use cases and a content store that suspends like the disk. */
@OptIn(ExperimentalCoroutinesApi::class)
class QuickSwitcherViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore().apply { suspendsLikeDisk = true }
    private val embedder = FakeTextEmbedder()
    private val notes = listOf(
        note(
            AREPAS,
            "Mix the corn flour.\n",
            3,
            listOf("Corn cakes")
        ),
        note(CAFE, "Coffee with milk. #drinks\n", 2),
        note(PASTA, "Beans and corn.\n", 1),
        note(WELCOME, "Start with [[Arepas]].\n", 0)
    )
    private val viewModel by lazy {
        val dispatchers = FakeAppDispatchers(testDispatcher)
        val naturalNames = NaturalNameComparator()

        val cache = NoteTextCache(
            store
        )

        val content = SearchNoteContentUseCase(
            cache,
            naturalNames,
            MarkdownLineStripper(),
            dispatchers
        )

        QuickSwitcherViewModel(
            vaultPath = VAULT,
            searchNotes = SearchNotesUseCase(
                FuzzyMatcher(),
                naturalNames
            ),
            searchNoteContent = content,
            searchPassages = SearchPassagesUseCase(
                embedder,
                FakeVectorIndex(),
                cache,
                MarkdownLineStripper(),
                content
            ),
            dispatchers = dispatchers
        ).apply { onIntent(QuickSwitcherIntent.OnNotesChange(notes)) }
    }

    @Test
    fun `the palette opens on the most recent notes, and typing finds names and aliases at once`() =
        runViewModelTest(::viewModel) {
            send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
            val recent = names()
            send(QuickSwitcherIntent.OnQueryChange("cakes"))

            assertEquals(
                listOf("Arepas", "Café con leche", "Pasta e fagioli", "Welcome"),
                recent
            )

            assertEquals(
                listOf(
                    QuickSwitcherRow(
                        RelativePath(AREPAS),
                        "Arepas",
                        detailRanges = listOf(5..9),
                        folder = "Recipes",
                        detail = "Corn cakes"
                    )
                ),
                viewModel.state.value.rows
            )
        }

    @Test
    fun `content search waits for a pause in typing, then shows the matching lines`() = runViewModelTest(::viewModel) {
        send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT))
        send(QuickSwitcherIntent.OnQueryChange("co"))
        advanceTimeBy(TYPING_PAUSE_MILLIS)
        send(QuickSwitcherIntent.OnQueryChange("corn"))

        val whileTyping = viewModel.state.value.let {
            it.isSearching to it.rows
        }

        advanceTimeBy(AFTER_DEBOUNCE_MILLIS)
        runCurrent()

        assertEquals(
            true to emptyList(),
            whileTyping
        )

        assertEquals(
            listOf(
                "Arepas" to "Mix the corn flour.",
                "Pasta e fagioli" to "Beans and corn."
            ) to false,
            viewModel.state.value.let { state ->
                state.rows.map {
                    it.name to it.detail
                } to state.isSearching
            }
        )
    }

    @Test
    fun `a slow search never replaces the results of a newer one`() = runViewModelTest(::viewModel) {
        // The content search for "corn" is still reading notes when Tab switches to names, which answer at once.
        store.onRead = {
            store.onRead = {}
            viewModel.onIntent(QuickSwitcherIntent.OnModeSwitch)
        }

        send(
            QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT, "corn")
        )

        advanceTimeBy(AFTER_DEBOUNCE_MILLIS)
        runCurrent()

        assertEquals(
            QuickSwitcherMode.NOTES to listOf("Arepas"),
            viewModel.state.value.mode to names()
        )
    }

    @Test
    fun `arrows wrap around, and enter opens the selected note and closes the palette`() =
        runViewModelTest(::viewModel) {
            val effects = effectsOf(viewModel)
            send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
            send(QuickSwitcherIntent.OnSelectionMove(-1))
            val wrapped = viewModel.state.value.selectedIndex
            send(QuickSwitcherIntent.OnSelectionMove(1))
            send(QuickSwitcherIntent.OnSelectionMove(1))
            send(QuickSwitcherIntent.OnConfirm)

            assertEquals(
                3 to listOf(QuickSwitcherEffect.OpenNote(RelativePath(CAFE))),
                wrapped to effects
            )

            assertEquals(QuickSwitcherState(), viewModel.state.value)
        }

    @Test
    fun `enter right after the text opens a result of that text, not of the text before`() =
        runViewModelTest(::viewModel) {
            val effects = effectsOf(viewModel)
            send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
            viewModel.onIntent(QuickSwitcherIntent.OnQueryChange("Welcome"))
            send(QuickSwitcherIntent.OnConfirm)
            val welcome = QuickSwitcherEffect.OpenNote(RelativePath(WELCOME))
            assertEquals(listOf(welcome), effects)
        }

    @Test
    fun `notes that change while it is open leave the chosen row chosen, in names and in content`() =
        runViewModelTest(::viewModel) {
            val questions = listOf(QuickSwitcherMode.NOTES to "", QuickSwitcherMode.CONTENT to "corn")

            val chosen = questions.map { (mode, query) ->
                send(QuickSwitcherIntent.OnOpen(mode, query))
                send(QuickSwitcherIntent.OnSelectionMove(1))
                val before = viewModel.state.value.selectedPath()
                send(QuickSwitcherIntent.OnNotesChange(notes + note("Corn bread.md", "New corn.\n", 9)))
                val after = viewModel.state.value.selectedPath()
                send(QuickSwitcherIntent.OnClose)
                send(QuickSwitcherIntent.OnNotesChange(notes))
                before to after
            }

            assertEquals(
                listOf(CAFE to CAFE, PASTA to PASTA),
                chosen
            )
        }

    private fun QuickSwitcherState.selectedPath(): String? = rows.getOrNull(selectedIndex)?.path?.value

    @Test
    fun `closing without choosing says so, so the keyboard can go back to the note`() = runViewModelTest(::viewModel) {
        val effects = effectsOf(viewModel)
        send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
        send(QuickSwitcherIntent.OnClose)

        assertEquals(
            listOf<QuickSwitcherEffect>(QuickSwitcherEffect.Dismissed),
            effects
        )
    }

    @Test
    fun `tab switches between names and content, keeping the text`() = runViewModelTest(::viewModel) {
        send(
            QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES, "corn")
        )

        val byName = names()
        send(QuickSwitcherIntent.OnModeSwitch)

        assertEquals(listOf("Arepas"), byName)

        assertEquals(
            Triple(
                QuickSwitcherMode.CONTENT,
                "corn",
                listOf("Arepas", "Pasta e fagioli")
            ),
            viewModel.state.value.let { Triple(it.mode, it.query, names()) }
        )
    }

    @Test
    fun `a tag opens content search with the tag typed, and clicking a result opens it`() =
        runViewModelTest(::viewModel) {
            val effects = effectsOf(viewModel)

            send(
                QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT, "#drinks")
            )

            val found = names()
            send(QuickSwitcherIntent.OnRowClick(RelativePath(CAFE)))

            assertEquals(listOf("Café con leche"), found)

            assertEquals(
                listOf(QuickSwitcherEffect.OpenNote(RelativePath(CAFE))),
                effects
            )
        }

    @Test
    fun `a note chosen to link is linked instead of opened, and linking stays on names`() =
        runViewModelTest(::viewModel) {
            val effects = effectsOf(viewModel)

            send(
                QuickSwitcherIntent.OnOpen(
                    QuickSwitcherMode.NOTES,
                    "cafe",
                    LINK
                )
            )

            send(QuickSwitcherIntent.OnModeSwitch)
            val mode = viewModel.state.value.mode
            send(QuickSwitcherIntent.OnConfirm)
            send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))

            assertEquals(
                Triple(
                    QuickSwitcherMode.NOTES,
                    listOf(QuickSwitcherEffect.LinkNote(RelativePath(CAFE))),
                    QuickSwitcherPurpose.OPEN
                ),
                Triple(mode, effects.toList(), viewModel.state.value.purpose)
            )
        }

    @Test
    fun `closing the palette keeps what it knows about the index`() = runViewModelTest(::viewModel) {
        send(QuickSwitcherIntent.OnIndexChange(false))
        send(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT))
        send(QuickSwitcherIntent.OnClose)
        assertEquals(false, viewModel.state.value.isIndexReady)
    }

    @Test
    fun `notes that change while the palette is open update the results`() = runViewModelTest(::viewModel) {
        send(
            QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES, "ideas")
        )

        val before = names()

        send(
            QuickSwitcherIntent.OnNotesChange(
                notes + note("Ideas.md", "", 4)
            )
        )

        assertEquals(
            emptyList<String>() to listOf("Ideas"),
            before to names()
        )
    }

    private fun note(
        path: String,
        text: String,
        modified: Long,
        aliases: List<String> = emptyList()
    ): NoteEntry {
        store.texts[RelativePath(path)] = text

        return entry(
            path,
            modified,
            NoteMetadata.NONE.copy(aliases = aliases)
        )
    }

    private fun TestScope.send(intent: QuickSwitcherIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun names(): List<String> = viewModel.state.value.rows
        .map { it.name }

    companion object {
        private val LINK = QuickSwitcherPurpose.LINK
        private const val AFTER_DEBOUNCE_MILLIS = 151L
        private const val AREPAS = "Recipes/Arepas.md"
        private const val CAFE = "Recipes/Café con leche.md"
        private const val PASTA = "Recipes/Pasta e fagioli.md"
        private const val TYPING_PAUSE_MILLIS = 100L
        private const val WELCOME = "Welcome.md"
    }
}
