package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.editor.presentation.model.CardDraft
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope

@OptIn(ExperimentalCoroutinesApi::class)
class EditorCardsTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        listOf(LEASE to LEASE_TEXT, DECK to DECK_TEXT).forEach { (path, text) ->
            fixture.putOnDisk(path, text)
        }
    }

    @Test
    fun `a note whose properties tag it a deck gets the card alone`() = runViewModelTest(::viewModel) {
        send(EditorIntent.OnOpen(DECK))
        send(EditorIntent.OnCardOpen)
        send(EditorIntent.OnCardAdd("Rent?", "650 USD"))
        val written = fixture.store.texts[DECK]
        val expected = DECK_TEXT + "\nRent?::650 USD\n"
        assertEquals(expected, written)
    }

    @Test
    fun `the selection is the card's answer, and the card goes at the note's end, saved`() =
        runViewModelTest(::viewModel) {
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
    fun `a card without its question adds nothing, and a closed dialog leaves the note as it was`() =
        runViewModelTest(::viewModel) {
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
    fun `a card of the note is edited in the dialog, in its own line`() = runViewModelTest(::viewModel) {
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

    @Test
    fun `a card moved while its dialog is open is saved where it is, and one that is gone keeps the dialog`() =
        runViewModelTest(::viewModel) {
            fixture.store.texts[DECK] = DECK_TEXT + SCHEDULED
            send(EditorIntent.OnOpen(DECK))
            val line = SCHEDULED.lines().first()

            fun edit() {
                val text = viewModel.buffer.text.toString()
                val card = text.lines().first { "::" in it }
                val start = text.indexOf(card)
                send(EditorIntent.OnCardEdit(start until start + card.length))
            }

            edit()
            viewModel.buffer.edit { replace(0, 0, "Above\n\n") }
            send(EditorIntent.OnCardAdd("Rent now?", "700 USD"))
            val moved = viewModel.buffer.text.toString()

            edit()
            viewModel.buffer.edit { replace(0, length, "Nothing left") }
            send(EditorIntent.OnCardAdd("Rent?", "800 USD"))

            assertEquals(
                listOf(true, false, "Nothing left", true),
                listOf(
                    moved.startsWith("Above") && "Rent now?::700 USD" in moved,
                    line in moved,
                    viewModel.buffer.text.toString(),
                    viewModel.state.value.cardDraft
                        ?.isGone
                )
            )
        }

    private fun TestScope.send(intent: EditorIntent) = sendAndSettle(viewModel, intent, SETTLE_MILLIS)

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
