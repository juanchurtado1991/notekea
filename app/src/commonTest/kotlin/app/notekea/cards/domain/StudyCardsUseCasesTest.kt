package app.notekea.cards.domain

import app.notekea.cards.data.GhostCardsReader
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Reading the deck, answering a card and making cards with the model (4.6), over fakes. */
class StudyCardsUseCasesTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val note = RelativePath(value = "Capitals.md")
    private val today = CalendarDate(year = 2026, month = 11, day = 11)

    @Test
    fun `the deck is the cards of the notes tagged flashcards`() = runTest {
        store.texts[note] = "#flashcards\nCapital of Peru::Lima"
        store.texts[RelativePath(value = "Other.md")] = "Capital of Chile::Santiago"

        val tagged = entry(path = note.value).let {
            it.copy(metadata = it.metadata.copy(textTags = listOf("flashcards")))
        }

        val deck = ReadDeckUseCase(noteContentStore = store)(
            vaultPath = VAULT,
            notes = listOf(tagged, entry(path = "Other.md"))
        )

        assertEquals(
            expected = listOf("Capital of Peru"),
            actual = deck.map { it.question }
        )
    }

    @Test
    fun `an answer writes the next date on the card's line, found by its question when the note moved on`() =
        runTest {
            store.texts[note] = "#flashcards\nCapital of Peru::Lima"

            val card = CardFormat.cardsOf(
                note = note,
                text = store.texts.getValue(note)
            ).single()

            store.texts[note] = "#flashcards\n\nA new first line\nCapital of Peru::Lima"

            val answered =
                AnswerCardUseCase(noteContentStore = store)(VAULT, card, CardAnswer.GOOD, today)

            assertEquals(
                expected = listOf<Any?>(3, "#flashcards\n\nA new first line\nCapital of Peru::Lima <!--SR:!2026-11-14,3,250-->"),
                actual = listOf(answered?.card?.line, store.texts[note])
            )
        }

    @Test
    fun `a card gone from its note is skipped and nothing is written`() = runTest {
        store.texts[note] = "#flashcards\nCapital of Peru::Lima"

        val card = CardFormat.cardsOf(
            note = note,
            text = store.texts.getValue(note)
        ).single()

        store.texts[note] = "#flashcards\nCapital of Chile::Santiago"

        val answered =
            AnswerCardUseCase(noteContentStore = store)(VAULT, card, CardAnswer.EASY, today)

        assertEquals(
            expected = listOf<Any?>(null, "#flashcards\nCapital of Chile::Santiago"),
            actual = listOf(answered, store.texts[note])
        )
    }

    @Test
    fun `only cards of a line of the note that backs them are kept, and none twice`() = runTest {
        store.texts[note] = PERU

        engine.reply = {
            cardsOf(
                card(question = "Capital of Peru?", answer = "Lima"),
                card(question = "capital of peru?", answer = "Lima"),
                card(question = "Its river?", answer = "Rímac", line = 7),
                card(question = "Old question", answer = "old")
            )
        }

        engine.scoreOf = { query, _ ->
            if ("Lima" in query) 2f else -8f
        }

        val made = MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        )(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf("Capital of Peru?"),
            actual = (made as Outcome.Success).value.map { it.question }
        )
    }

    // The developer's review of 2026-12-01: "How many nights at the B&B?" could not say which trip, the note's
    // folder alone told it.
    @Test
    fun `the model is given the note's folders with its title`() = runTest {
        val budget = RelativePath(value = "Trips/Norway 2023/Budget.md")
        store.texts[budget] = "The flight costs 180 euros."
        engine.reply = { cardsOf() }

        MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        )(vaultPath = VAULT, note = budget)

        assertEquals(
            expected = true,
            actual = engine.generated.single().last().text.startsWith(
                prefix = "Note \"Trips/Norway 2023/Budget\":"
            )
        )
    }

    // The developer's review of 2026-12-02: a task and a row of a log are not studied; and the model points at a
    // line by its number, where the small models copied its sentence wrong.
    @Test
    fun `the model is given the note's lines numbered, tasks and dated rows left out`() = runTest {
        store.texts[note] =
            "# Peru\n\nThe capital of Peru is Lima, on the coast.\n- [x] Book the flight to Lima for 480 euros\n" +
            "- 2026-11-02 — paid the hostel in Cusco, 90 euros\n- The hostel in Cusco costs 90 euros a night."

        engine.reply = {
            cardsOf(
                card(question = "Capital of Peru?", answer = "Lima"),
                card(question = "The flight to Peru costs?", answer = "480 euros", line = 3)
            )
        }

        engine.scoreOf = { _, _ -> 2f }

        val judged = MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        ).judged(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf(CardVerdict.KEPT, CardVerdict.UNPLACED),
            actual = (judged as Outcome.Success).value.map { it.verdict }
        )

        assertEquals(
            expected = "Note \"Capitals\":\n# Peru\n\n[1] The capital of Peru is Lima, on the coast.\n" +
                "[2] - The hostel in Cusco costs 90 euros a night.",
            actual = engine.generated.single().last().text
        )
    }

    // The developer's choice of 2026-12-02: the code says which note a card is of, the model need not.
    @Test
    fun `a question that does not write its note's title gets its name before it`() = runTest {
        val flat = RelativePath(value = "Pisos/Delicias 40.md")
        store.texts[flat] = "Inicio del contrato: 01/11/2022.\nBarrio: Arganzuela, cerca del río."

        engine.reply = {
            cardsOf(
                card(
                    question = "¿Cuándo empezó el contrato?",
                    answer = "01/11/2022",
                    subject = "Delicias 40"
                ),
                card(
                    question = "¿En qué barrio está Delicias 40?",
                    answer = "Arganzuela",
                    line = 2,
                    subject = "Delicias 40"
                )
            )
        }

        engine.scoreOf = { _, _ -> 2f }

        val made = MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        )(vaultPath = VAULT, note = flat)

        assertEquals(
            expected = listOf(
                ProposedCard(
                    question = "Pisos/Delicias 40: ¿Cuándo empezó el contrato?",
                    answer = "01/11/2022",
                    sentence = "Inicio del contrato: 01/11/2022.",
                    subject = "Delicias 40"
                ),
                ProposedCard(
                    question = "¿En qué barrio está Delicias 40?",
                    answer = "Arganzuela",
                    sentence = "Barrio: Arganzuela, cerca del río.",
                    subject = "Delicias 40"
                )
            ),
            actual = (made as Outcome.Success).value
        )
    }

    @Test
    fun `cards none of which the note backs are a problem, not a card`() = runTest {
        store.texts[note] = "# Peru\n\nThe capital of Peru is Lima, on the coast."
        engine.reply = { cardsOf(card(question = "Its river?", answer = "Rímac", line = 4)) }

        val made = MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        )(vaultPath = VAULT, note = note)

        assertEquals(
            expected = Outcome.Failure(error = CardsProblem.NONE_BACKED),
            actual = made
        )
    }

    @Test
    fun `each card proposed is told by the first check it fails`() = runTest {
        store.texts[note] = PERU

        engine.reply = {
            cardsOf(
                card(question = "Capital of Peru?", answer = "Lima"),
                card(question = "", answer = "Lima"),
                card(question = "Is Lima the capital?", answer = "Is Lima the capital?"),
                card(question = "Old question", answer = "old"),
                card(question = "Peru's capital now?", answer = "Lima", lasting = "no"),
                card(question = "Its river?", answer = "Rímac", line = 9),
                card(question = "Its capital city?", answer = "Lima"),
                card(question = "Lima's ocean?", answer = "Pacific", subject = "Lima"),
                card(question = "Lima's people?", answer = "10", subject = "Lima"),
                card(question = "Where is Lima?", answer = "on the coast", subject = "Lima"),
                card(question = "capital of peru?", answer = "Lima")
            )
        }

        // Only the capital's cards are backed: the reranker finds "Where is Lima?" not told by its sentence.
        engine.scoreOf = { query, _ ->
            if ("capital" in query.lowercase()) 2f else -8f
        }

        val judged = MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        ).judged(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf(
                CardVerdict.KEPT,
                CardVerdict.BLANK,
                CardVerdict.ECHO,
                CardVerdict.KNOWN,
                CardVerdict.FLEETING,
                CardVerdict.UNPLACED,
                CardVerdict.UNNAMED,
                CardVerdict.UNSOURCED,
                CardVerdict.UNFIGURED,
                CardVerdict.UNBACKED,
                CardVerdict.REPEATED
            ),
            actual = (judged as Outcome.Success).value.map { it.verdict }
        )
    }

    // The model's reply: the cards, as it writes them.
    private fun cardsOf(vararg cards: String): String =
        "{\"language\":\"English\",\"cards\":[${cards.joinToString(separator = ",")}]}"

    // One card as the model writes it: of the note's first line, about Peru and worth knowing unless told.
    private fun card(
        question: String,
        answer: String,
        line: Int = 1,
        subject: String = "Peru",
        lasting: String = "yes"
    ): String = "{\"line\":$line,\"subject\":\"$subject\",\"lasting\":\"$lasting\"," +
        "\"question\":\"$question\",\"answer\":\"$answer\"}"

    private companion object {
        // A note of one line a card can come from, with a card it already has.
        const val PERU =
            "# Peru\n\nThe capital of Peru is Lima, on the coast.\n\n#flashcards\nOld question::old"
    }
}
