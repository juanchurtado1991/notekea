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

    private val makeCards = MakeCardsUseCase(
        llmEngine = engine,
        reader = GhostCardsReader(),
        noteContentStore = store,
        noteSections = NoteSections(outlineFinder = OutlineFinder())
    )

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

        script(lines = listOf(1, 1, 7)) {
            cardsOf(
                card(question = "Capital of Peru?", answer = "Lima"),
                card(question = "capital of peru?", answer = "Lima"),
                card(question = "Old question", answer = "old")
            )
        }

        engine.scoreOf = { query, _ ->
            if ("Lima" in query) 2f else -8f
        }

        val made = makeCards(vaultPath = VAULT, note = note)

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
        script(lines = emptyList()) { cardsOf() }

        makeCards(vaultPath = VAULT, note = budget)

        assertEquals(
            expected = true,
            actual = engine.generated.single().last().text.startsWith(
                prefix = "Note \"Trips/Norway 2023/Budget\":"
            )
        )
    }

    // The E2B's cards of 2026-12-02: it thought before its JSON on a note in eight and ran out of room, and 27 of
    // 217 notes got no cards; told to reply with the JSON alone, it did in each note tried.
    @Test
    fun `the model that chooses the lines is told to reply with the JSON alone, at once`() =
        runTest {
            store.texts[note] = PERU
            script(lines = emptyList()) { cardsOf() }
            makeCards(vaultPath = VAULT, note = note)
            val task = engine.generated.single().first().text

            assertEquals(
                expected = true,
                actual = task.endsWith(suffix = "Reply with the JSON alone, at once.")
            )
        }

    // The developer's review of 2026-12-02: a task and a row of a log are not studied; and the model points at a
    // line by its number, where the small models copied its sentence wrong.
    @Test
    fun `the model is given the note's lines numbered, tasks and dated rows left out`() = runTest {
        store.texts[note] =
            "# Peru\n\nThe capital of Peru is Lima, on the coast.\n- [x] Book the flight to Lima for 480 euros\n" +
            "- 2026-11-02 — paid the hostel in Cusco, 90 euros\n- The hostel in Cusco costs 90 euros a night."

        script(lines = listOf(1, 3)) {
            cardsOf(card(question = "Capital of Peru?", answer = "Lima"))
        }

        engine.scoreOf = { _, _ -> 2f }

        val judged = makeCards.judged(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf(CardVerdict.KEPT),
            actual = (judged as Outcome.Success).value.map { it.verdict }
        )

        assertEquals(
            expected = "Note \"Capitals\":\n# Peru\n\n[1] The capital of Peru is Lima, on the coast.\n" +
                "[2] - The hostel in Cusco costs 90 euros a night.",
            actual = engine.generated.first().last().text
        )
    }

    // The developer's direction of 2026-12-02, divide and conquer: one call chooses the lines, one a line writes
    // its cards, one a card says what kind of thing it asks, and each has one thing to do.
    @Test
    fun `each line's cards are written in a call of their own, and each card sorted in another`() =
        runTest {
            val flat = RelativePath(value = "Pisos/Delicias 40.md")
            store.texts[flat] = "# Delicias 40\n## Contrato\nInicio del contrato: 01/11/2022.\nBarrio: Arganzuela."

            script(lines = listOf(1), language = "Spanish") {
                cardsOf(
                    card(
                        question = "¿Cuándo empezó el contrato?",
                        answer = "01/11/2022",
                        subject = "Delicias 40"
                    )
                )
            }

            makeCards(vaultPath = VAULT, note = flat)

            val asked = engine
                .generated
                .drop(n = 1)
                .map { it.last().text }

            assertEquals(
                expected = listOf(
                    "Note \"Pisos/Delicias 40\", under \"Delicias 40 › Contrato\"\nLanguage: Spanish\n" +
                        "Line: Inicio del contrato: 01/11/2022.",
                    "Note: Pisos/Delicias 40\nSentence: Inicio del contrato: 01/11/2022.\n" +
                        "Question: Pisos/Delicias 40: ¿Cuándo empezó el contrato?\nAnswer: 01/11/2022"
                ),
                actual = asked
            )
        }

    // The developer's choice of 2026-12-02: the code says which note a card is of, the model need not. It is judged
    // so, and written without it since 2026-12-07: Study shows the note, and in the note it was noise.
    @Test
    fun `a question is judged with its note's name before it, and written without it`() = runTest {
        val flat = RelativePath(value = "Pisos/Delicias 40.md")
        store.texts[flat] = "Inicio del contrato: 01/11/2022.\nBarrio: Arganzuela, cerca del río."

        script(lines = listOf(1, 2)) { line ->
            if ("Inicio" in line) {
                cardsOf(
                    card(
                        question = "¿Cuándo empezó el contrato?",
                        answer = "01/11/2022",
                        subject = "Delicias 40"
                    )
                )
            } else {
                cardsOf(
                    card(
                        question = "¿En qué barrio está Delicias 40?",
                        answer = "Arganzuela",
                        subject = "Delicias 40"
                    )
                )
            }
        }

        engine.scoreOf = { _, _ -> 2f }

        val made = makeCards(vaultPath = VAULT, note = flat)

        assertEquals(
            expected = listOf(
                ProposedCard(
                    question = "¿Cuándo empezó el contrato?",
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

    // The developer's rule of 2026-12-02, asked of the model a card a call: a rota's turn is not studied.
    @Test
    fun `a card the model sorts among what nobody studies is left out`() = runTest {
        store.texts[note] =
            "The capital of Peru is Lima, on the coast.\nOn Thursday Rosa covers the kitchen of the shop."

        engine.scoreOf = { _, _ -> 2f }

        script(
            lines = listOf(1, 2),
            kind = { card ->
                if ("Rosa" in card) CardKind.CHANGING else CardKind.KNOWLEDGE
            }
        ) { line ->
            if ("Rosa" in line) {
                cardsOf(
                    card(question = "Who covers the kitchen of Peru on Thursday?", answer = "Rosa")
                )
            } else {
                cardsOf(card(question = "Capital of Peru?", answer = "Lima"))
            }
        }

        val judged = makeCards.judged(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf(CardVerdict.KEPT, CardVerdict.UNSTUDIED),
            actual = (judged as Outcome.Success).value.map { it.verdict }
        )
    }

    @Test
    fun `cards none of which the note backs are a problem, not a card`() = runTest {
        store.texts[note] = "# Peru\n\nThe capital of Peru is Lima, on the coast."

        script(lines = listOf(1)) { cardsOf(card(question = "Its river?", answer = "Rímac")) }

        assertEquals(
            expected = Outcome.Failure(error = CardsProblem.NONE_BACKED),
            actual = makeCards(vaultPath = VAULT, note = note)
        )
    }

    @Test
    fun `each card written is told by the first check it fails`() = runTest {
        store.texts[note] = PERU

        script(lines = listOf(1)) {
            cardsOf(
                card(question = "Capital of Peru?", answer = "Lima"),
                card(question = "", answer = "Lima"),
                card(question = "Is Lima the capital?", answer = "Is Lima the capital?"),
                card(question = "Old question", answer = "Lima"),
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

        val judged = makeCards.judged(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf(
                CardVerdict.KEPT,
                CardVerdict.BLANK,
                CardVerdict.ECHO,
                CardVerdict.KNOWN,
                CardVerdict.UNNAMED,
                CardVerdict.UNSOURCED,
                CardVerdict.UNFIGURED,
                CardVerdict.UNBACKED,
                CardVerdict.REPEATED
            ),
            actual = (judged as Outcome.Success).value.map { it.verdict }
        )
    }

    // The model's replies: the lines it chooses of the note, the cards it writes for the line asked of it, and the
    // kind it gives each card it is asked to sort, knowledge unless told.
    private fun script(
        lines: List<Int>,
        language: String = "English",
        kind: (card: String) -> CardKind = { CardKind.KNOWLEDGE },
        cards: (line: String) -> String
    ) {
        engine.reply = { messages ->
            val task = messages.first().text
            val asked = messages.last().text

            when {
                task.startsWith(prefix = CHOOSING) -> "{\"language\":\"$language\",\"lines\":$lines}"
                task.startsWith(prefix = SORTING) -> "{\"kind\":\"${kind(asked).id}\"}"
                else -> cards(asked.substringAfter(delimiter = "Line: "))
            }
        }
    }

    // The cards the model writes for a line.
    private fun cardsOf(vararg cards: String): String =
        "{\"cards\":[${cards.joinToString(separator = ",")}]}"

    // One card as the model writes it, about Peru unless told.
    private fun card(question: String, answer: String, subject: String = "Peru"): String =
        "{\"subject\":\"$subject\",\"question\":\"$question\",\"answer\":\"$answer\"}"

    private companion object {
        // A note of one line a card can come from, with a card it already has.
        const val PERU =
            "# Peru\n\nThe capital of Peru is Lima, on the coast.\n\n#flashcards\nOld question::old"

        // How the model's task starts when it chooses a note's lines, and when it sorts a card.
        const val CHOOSING = "You choose the lines"
        const val SORTING = "You sort a study flashcard"
    }
}
