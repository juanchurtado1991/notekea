package app.notekea.editor.presentation.outline

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The open note's outline, over real use cases and fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorOutlineTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        putOnDisk(AREPAS, "---\ntags: [recipe]\n---\n# Arepas\n\n## Dough\nMix.\n")
        putOnDisk(PLAIN, "No headings here.\n")
    }

    @Test
    fun `the outline lists the body's headings and follows typing, and another note brings its own`() = runOutlineTest {
        open(AREPAS)
        val opened = viewModel.state.value.outline
        type("# Arepas\n\n## Dough\nMix.\n### Rest\n")

        val typed = viewModel.state.value.outline
            .map { it.text }

        open(PLAIN)

        assertEquals(
            Triple(
                listOf(
                    OutlineHeading(1, "Arepas", 0, 0),
                    OutlineHeading(2, "Dough", 10, 1)
                ),
                listOf("Arepas", "Dough", "Rest"),
                emptyList()
            ),
            Triple(opened, typed, viewModel.state.value.outline)
        )
    }

    @Test
    fun `a note tagged as a deck, in its properties or its text, shows its cards as cards, and another does not`() =
        runOutlineTest {
            putOnDisk(DECK, "---\ntags: [flashcards]\n---\nQ::A\n")
            open(DECK)
            val tagged = viewModel.state.value.isDeck
            open(PLAIN)
            val plain = viewModel.state.value.isDeck
            type("#flashcards\n\nQ::A\n")

            assertEquals(
                Triple(true, false, true),
                Triple(tagged, plain, viewModel.state.value.isDeck)
            )
        }

    @Test
    fun `choosing a heading in edit mode puts the cursor at its end, scrolls to it and gives the text the keyboard`() =
        runOutlineTest {
            open(AREPAS)
            val effects = effectsOf(viewModel)

            send(EditorIntent.OnHeadingClick(1))

            assertEquals(
                TextRange(index = 18) to listOf(
                    EditorEffect.RevealHeading(viewModel.state.value.outline[1]),
                    EditorEffect.FocusText
                ),
                viewModel.buffer.selection to effects.toList()
            )
        }

    @Test
    fun `choosing a heading that is gone does nothing`() = runOutlineTest {
        open(AREPAS)
        val opened = viewModel.buffer.selection
        val effects = effectsOf(viewModel)

        send(EditorIntent.OnHeadingClick(5))

        assertEquals(
            opened to emptyList<EditorEffect>(),
            viewModel.buffer.selection to effects.toList()
        )
    }

    @Test
    fun `a mention chosen in Connections is selected once its note opens, or at once in the open note`() =
        runOutlineTest {
            open(PLAIN)

            send(
                EditorIntent.OnRevealRequest(
                    AREPAS,
                    10..17
                )
            )

            val waiting = viewModel.buffer.selection
            open(AREPAS)
            val opened = viewModel.buffer.selection

            send(
                EditorIntent.OnRevealRequest(
                    AREPAS,
                    2..7
                )
            )

            assertEquals(
                Triple(
                    TextRange(0),
                    TextRange(10, 18),
                    TextRange(2, 8)
                ),
                Triple(waiting, opened, viewModel.buffer.selection)
            )
        }

    // The developer's request of 2026-11-14: a source clicked in the chat took the keyboard from it.
    @Test
    fun `a passage only shown is selected without the keyboard, any other takes it`() = runOutlineTest {
        open(AREPAS)
        val effects = effectsOf(viewModel)

        send(
            EditorIntent.OnRevealRequest(
                AREPAS,
                2..7,
                true
            )
        )

        val quiet = effects.toList()

        send(
            EditorIntent.OnRevealRequest(
                AREPAS,
                2..7
            )
        )

        assertEquals(
            listOf<Any?>(
                TextRange(2, 8),
                emptyList<EditorEffect>(),
                true
            ),
            listOf<Any?>(
                viewModel.buffer.selection,
                quiet,
                effects.isNotEmpty()
            )
        )
    }

    @Test
    fun `going back to a note puts the cursor where it was left`() = runOutlineTest {
        open(AREPAS)

        viewModel.buffer.edit { selection = TextRange(2, 8) }

        open(PLAIN)
        val plain = viewModel.buffer.selection
        open(AREPAS)

        assertEquals(
            TextRange(index = 0) to TextRange(2, 8),
            plain to viewModel.buffer.selection
        )
    }

    private fun TestScope.open(path: RelativePath) {
        send(EditorIntent.OnOpen(path))
    }

    private fun TestScope.type(text: String) {
        viewModel.buffer.edit { replace(0, length, text) }
        settle()
    }

    /** Sends [intent], then lets the edits reach the ViewModel and the outline be found again. */
    private fun TestScope.send(intent: EditorIntent) {
        viewModel.onIntent(intent)
        settle()
    }

    private fun TestScope.settle() {
        runCurrent()
        Snapshot.sendApplyNotifications()
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    private fun putOnDisk(path: RelativePath, text: String) {
        fixture.store.texts[path] = text
        fixture.scanner.addNote(file(path.value))
        fixture.operations.existing += path
    }

    private fun runOutlineTest(body: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private const val SETTLE_MILLIS = 400L
        private val AREPAS = RelativePath("Recipes/Arepas.md")
        private val PLAIN = RelativePath("Plain.md")
        private val DECK = RelativePath("Deck.md")
    }
}
