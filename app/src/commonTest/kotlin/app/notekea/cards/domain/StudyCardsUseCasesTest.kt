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

/** Reading the deck, answering a card and making cards with the model, over fakes. */
class StudyCardsUseCasesTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val note = RelativePath("Capitals.md")
    private val today = CalendarDate(2026, 11, 11)

    private val makeCards = MakeCardsUseCase(
        engine,
        GhostCardsReader(),
        store,
        NoteSections(OutlineFinder())
    )

    @Test
    fun `the deck is the cards of the notes tagged flashcards`() = runTest {
        store.texts[note] = "#flashcards\nCapital of Peru::Lima"
        store.texts[RelativePath("Other.md")] = "Capital of Chile::Santiago"

        val tagged = entry(path = note.value).let {
            it.copy(metadata = it.metadata.copy(textTags = listOf("flashcards")))
        }

        val deck = ReadDeckUseCase(noteContentStore = store)(
            VAULT,
            listOf(tagged, entry("Other.md"))
        )

        assertEquals(
            listOf("Capital of Peru"),
            deck.map { it.question }
        )
    }

    @Test
    fun `an answer writes the next date on the card's line, found by its question when the note moved on`() = runTest {
        store.texts[note] = "#flashcards\nCapital of Peru::Lima"

        val card = CardFormat
            .cardsOf(
                note,
                store.texts.getValue(note)
            ).single()

        store.texts[note] = "#flashcards\n\nA new first line\nCapital of Peru::Lima"

        val answered = AnswerCardUseCase(noteContentStore = store)(VAULT, card, CardAnswer.GOOD, today)

        assertEquals(
            listOf<Any?>(
                3,
                "#flashcards\n\nA new first line\nCapital of Peru::Lima <!--SR:!2026-11-14,3,250-->"
            ),
            listOf(answered?.line, store.texts[note])
        )
    }

    @Test
    fun `a card gone from its note is skipped and nothing is written`() = runTest {
        store.texts[note] = "#flashcards\nCapital of Peru::Lima"

        val card = CardFormat
            .cardsOf(
                note,
                store.texts.getValue(note)
            ).single()

        store.texts[note] = "#flashcards\nCapital of Chile::Santiago"

        val answered = AnswerCardUseCase(noteContentStore = store)(VAULT, card, CardAnswer.EASY, today)

        assertEquals(
            listOf<Any?>(null, "#flashcards\nCapital of Chile::Santiago"),
            listOf(answered, store.texts[note])
        )
    }

    // The answer was written over what was saved between the note's reading and its writing.
    @Test
    fun `a note saved as its card is about to be written keeps what was saved`() = runTest {
        val read = "#flashcards\nCapital of Peru::Lima"
        val saved = "$read\nWritten meanwhile."
        val card = CardFormat.cardsOf(note, read).single()

        store.staleReads += read
        store.texts[note] = saved

        val answered = AnswerCardUseCase(store)(VAULT, card, CardAnswer.GOOD, today)

        assertEquals(
            listOf<Any?>(null, saved),
            listOf(answered, store.texts[note])
        )
    }

    @Test
    fun `only cards of a line of the note that backs them are kept, and none twice`() = runTest {
        store.texts[note] = PERU

        script(listOf(1, 1, 7)) {
            cardsOf(
                card("Capital of Peru?", "Lima"),
                card("capital of peru?", "Lima"),
                card("Old question", "old")
            )
        }

        engine.scoreOf = { query, _ ->
            if ("Lima" in query) 2f else -8f
        }

        val made = makeCards(VAULT, note)

        assertEquals(
            listOf("Capital of Peru?"),
            (made as Outcome.Success).value.map { it.question }
        )
    }

    // The developer's review of 2026-12-01: "How many nights at the B&B?" could not say which trip, the note's
    // folder alone told it.
    @Test
    fun `the model is given the note's folders with its title`() = runTest {
        val budget = RelativePath("Trips/Norway 2023/Budget.md")
        store.texts[budget] = "The flight costs 180 euros."
        script(emptyList()) { cardsOf() }

        makeCards(VAULT, budget)

        assertEquals(
            true,
            engine.generated.single().last().text.startsWith(
                "Note \"Trips/Norway 2023/Budget\":"
            )
        )
    }

    // The E2B's cards of 2026-12-02: it thought before its JSON on a note in eight and ran out of room, and 27 of
    // 217 notes got no cards; told to reply with the JSON alone, it did in each note tried.
    @Test
    fun `the model that chooses the lines is told to reply with the JSON alone, at once`() = runTest {
        store.texts[note] = PERU
        script(emptyList()) { cardsOf() }
        makeCards(VAULT, note)
        val task = engine.generated
            .single()
            .first()
            .text

        assertEquals(
            true,
            task.endsWith("Reply with the JSON alone, at once.")
        )
    }

    // The developer's review of 2026-12-02: a task and a row of a log are not studied; and the model points at a
    // line by its number, where the small models copied its sentence wrong.
    @Test
    fun `the model is given the note's lines numbered, tasks and dated rows left out`() = runTest {
        store.texts[note] =
            "# Peru\n\nThe capital of Peru is Lima, on the coast.\n- [x] Book the flight to Lima for 480 euros\n" +
            "- 2026-11-02 — paid the hostel in Cusco, 90 euros\n- The hostel in Cusco costs 90 euros a night."

        script(listOf(1, 3)) {
            cardsOf(card("Capital of Peru?", "Lima"))
        }

        engine.scoreOf = { _, _ -> 2f }

        val judged = makeCards.judged(VAULT, note)

        assertEquals(
            listOf(CardVerdict.KEPT),
            (judged as Outcome.Success).value.map { it.verdict }
        )

        assertEquals(
            "Note \"Capitals\":\n# Peru\n\n[1] The capital of Peru is Lima, on the coast.\n" +
                "[2] - The hostel in Cusco costs 90 euros a night.",
            engine.generated
                .first()
                .last()
                .text
        )
    }

    // The developer's direction of 2026-12-02, divide and conquer: one call chooses the lines, one a line writes
    // its cards, one a card says what kind of thing it asks, and each has one thing to do.
    @Test
    fun `each line's cards are written in a call of their own, and each card sorted in another`() = runTest {
        val flat = RelativePath("Pisos/Delicias 40.md")
        store.texts[flat] = "# Delicias 40\n## Contrato\nInicio del contrato: 01/11/2022.\nBarrio: Arganzuela."

        script(listOf(1), "Spanish") {
            cardsOf(
                card(
                    "¿Cuándo empezó el contrato?",
                    "01/11/2022",
                    "Delicias 40"
                )
            )
        }

        makeCards(VAULT, flat)

        val asked = engine
            .generated
            .drop(n = 1)
            .map { it.last().text }

        assertEquals(
            listOf(
                "Note \"Pisos/Delicias 40\", under \"Delicias 40 › Contrato\"\nLanguage: Spanish\n" +
                    "Line: Inicio del contrato: 01/11/2022.",
                "Note: Pisos/Delicias 40\nSentence: Inicio del contrato: 01/11/2022.\n" +
                    "Question: Pisos/Delicias 40: ¿Cuándo empezó el contrato?\nAnswer: 01/11/2022"
            ),
            asked
        )
    }

    // The developer's choice of 2026-12-02: the code says which note a card is of, the model need not. It is judged
    // so, and written without it since 2026-12-07: Study shows the note, and in the note it was noise.
    @Test
    fun `a question is judged with its note's name before it, and written without it`() = runTest {
        val flat = RelativePath("Pisos/Delicias 40.md")
        store.texts[flat] = "Inicio del contrato: 01/11/2022.\nBarrio: Arganzuela, cerca del río."

        script(listOf(1, 2)) { line ->
            if ("Inicio" in line) {
                cardsOf(
                    card(
                        "¿Cuándo empezó el contrato?",
                        "01/11/2022",
                        "Delicias 40"
                    )
                )
            } else {
                cardsOf(
                    card(
                        "¿En qué barrio está Delicias 40?",
                        "Arganzuela",
                        "Delicias 40"
                    )
                )
            }
        }

        engine.scoreOf = { _, _ -> 2f }

        val made = makeCards(VAULT, flat)

        assertEquals(
            listOf(
                ProposedCard(
                    "¿Cuándo empezó el contrato?",
                    "01/11/2022",
                    "Inicio del contrato: 01/11/2022.",
                    "Delicias 40"
                ),
                ProposedCard(
                    "¿En qué barrio está Delicias 40?",
                    "Arganzuela",
                    "Barrio: Arganzuela, cerca del río.",
                    "Delicias 40"
                )
            ),
            (made as Outcome.Success).value
        )
    }

    // The developer's rule of 2026-12-02, asked of the model a card a call: a rota's turn is not studied.
    @Test
    fun `a card the model sorts among what nobody studies is left out`() = runTest {
        store.texts[note] =
            "The capital of Peru is Lima, on the coast.\nOn Thursday Rosa covers the kitchen of the shop."

        engine.scoreOf = { _, _ -> 2f }

        script(
            listOf(1, 2),
            kind = { card ->
                if ("Rosa" in card) CardKind.CHANGING else CardKind.KNOWLEDGE
            }
        ) { line ->
            if ("Rosa" in line) {
                cardsOf(
                    card("Who covers the kitchen of Peru on Thursday?", "Rosa")
                )
            } else {
                cardsOf(card("Capital of Peru?", "Lima"))
            }
        }

        val judged = makeCards.judged(VAULT, note)

        assertEquals(
            listOf(CardVerdict.KEPT, CardVerdict.UNSTUDIED),
            (judged as Outcome.Success).value.map { it.verdict }
        )
    }

    @Test
    fun `cards none of which the note backs are a problem, not a card`() = runTest {
        store.texts[note] = "# Peru\n\nThe capital of Peru is Lima, on the coast."

        script(listOf(1)) { cardsOf(card("Its river?", "Rímac")) }

        assertEquals(
            Outcome.Failure(CardsProblem.NONE_BACKED),
            makeCards(VAULT, note)
        )
    }

    @Test
    fun `each card written is told by the first check it fails`() = runTest {
        store.texts[note] = PERU

        script(listOf(1)) {
            cardsOf(
                card("Capital of Peru?", "Lima"),
                card("", "Lima"),
                card("Is Lima the capital?", "Is Lima the capital?"),
                card("Old question", "Lima"),
                card("Its capital city?", "Lima"),
                card("Lima's ocean?", "Pacific", "Lima"),
                card("Lima's people?", "10", "Lima"),
                card("Where is Lima?", "on the coast", "Lima"),
                card("capital of peru?", "Lima")
            )
        }

        // Only the capital's cards are backed: the reranker finds "Where is Lima?" not told by its sentence.
        engine.scoreOf = { query, _ ->
            if ("capital" in query.lowercase()) 2f else -8f
        }

        val judged = makeCards.judged(VAULT, note)

        assertEquals(
            listOf(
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
            (judged as Outcome.Success).value.map { it.verdict }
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
                task.startsWith(CHOOSING) -> "{\"language\":\"$language\",\"lines\":$lines}"
                task.startsWith(SORTING) -> "{\"kind\":\"${kind(asked).id}\"}"
                else -> cards(asked.substringAfter("Line: "))
            }
        }
    }

    // The cards the model writes for a line.
    private fun cardsOf(vararg cards: String): String = "{\"cards\":[${cards.joinToString(",")}]}"

    // One card as the model writes it, about Peru unless told.
    private fun card(question: String, answer: String, subject: String = "Peru"): String =
        "{\"subject\":\"$subject\",\"question\":\"$question\",\"answer\":\"$answer\"}"

    private companion object {
        // A note of one line a card can come from, with a card it already has.
        const val PERU = "# Peru\n\nThe capital of Peru is Lima, on the coast.\n\n#flashcards\nOld question::old"

        // How the model's task starts when it chooses a note's lines, and when it sorts a card.
        const val CHOOSING = "You choose the lines"
        const val SORTING = "You sort a study flashcard"
    }
}
