package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.presentation.model.CardDraft
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A study card written by hand from the editor's More menu, over real use cases and fakes. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorCardsTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        listOf(LEASE to LEASE_TEXT, DECK to DECK_TEXT).forEach { (path, text) ->
            fixture.store.texts[path] = text
            fixture.scanner.addNote(file(path.value))
            fixture.operations.existing += path
        }
    }

    // The code review of PR B: a deck tagged in the note's properties got a second heading and tag.
    @Test
    fun `a note whose properties tag it a deck gets the card alone`() = runCardTest {
        send(EditorIntent.OnOpen(DECK))
        send(EditorIntent.OnCardOpen)
        send(EditorIntent.OnCardAdd("Rent?", "650 USD"))
        val written = fixture.store.texts[DECK]
        // Apart from the line above it, as every card is (2026-12-07).
        val expected = DECK_TEXT + "\nRent?::650 USD\n"
        assertEquals(expected, written)
    }

    @Test
    fun `the selection is the card's answer, and the card goes at the note's end, saved`() = runCardTest {
        send(EditorIntent.OnOpen(LEASE))
        select("650 USD")
        send(EditorIntent.OnCardOpen)
        val draft = viewModel.state.value.cardDraft
        send(EditorIntent.OnCardAdd("Rent?", "650 USD"))

        assertEquals(
            listOf(CardDraft("650 USD"), null, LEASE_TEXT + CARDS),
            listOf(draft, viewModel.state.value.cardDraft, fixture.store.texts[LEASE])
        )
    }

    private fun select(text: String) {
        val start = LEASE_TEXT.indexOf(text)
        val end = start + text.length
        val selected = TextRange(start, end)
        viewModel.buffer.edit { selection = selected }
    }

    @Test
    fun `a card without its question adds nothing, and a closed dialog leaves the note as it was`() = runCardTest {
        send(EditorIntent.OnOpen(LEASE))
        send(EditorIntent.OnCardOpen)
        send(EditorIntent.OnCardAdd(" ", "650 USD"))
        send(EditorIntent.OnCardClose)

        assertEquals(
            listOf(LEASE_TEXT, null),
            listOf(viewModel.buffer.text.toString(), viewModel.state.value.cardDraft)
        )
    }

    @Test
    fun `a card of the note is edited in the dialog, in its own line`() = runCardTest {
        fixture.store.texts[DECK] = DECK_TEXT + SCHEDULED
        send(EditorIntent.OnOpen(DECK))
        val start = viewModel.buffer.text.indexOf("Rent?")
        val line = SCHEDULED.lines().first()
        send(EditorIntent.OnCardEdit(start until start + line.length))
        val draft = viewModel.state.value.cardDraft
        send(EditorIntent.OnCardAdd("Rent now?", "700 USD"))

        assertEquals(
            listOf(
                "Rent?" to "650 USD",
                null,
                DECK_TEXT + SCHEDULED.replace("Rent?::650 USD", "Rent now?::700 USD")
            ),
            listOf(
                draft?.let {
                    it.question to it.answer
                },
                viewModel.state.value.cardDraft,
                fixture.store.texts[DECK]
            )
        )
    }

    /** Sends [intent], then lets the edits reach the ViewModel and its saves reach the disk. */
    private fun TestScope.send(intent: EditorIntent) {
        viewModel.onIntent(intent)
        runCurrent()
        Snapshot.sendApplyNotifications()
        advanceTimeBy(SETTLE_MILLIS)
        runCurrent()
    }

    private fun runCardTest(body: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private const val LEASE_TEXT = "# Lease\n\nThe rent is 650 USD.\n"
        private const val CARDS = "\n## Flashcards\n\n#flashcards\n\nRent?::650 USD\n"
        private const val SCHEDULED = "Rent?::650 USD\n<!--SR:!2026-12-01,3,250-->\n"
        private const val SETTLE_MILLIS = 2_000L
        private const val DECK_TEXT = "---\ntags: [flashcards]\n---\n# Rent\n"
        private val DECK = RelativePath("Rent.md")
        private val LEASE = RelativePath("Lease.md")
    }
}
