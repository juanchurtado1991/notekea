package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The cards of a note as Obsidian's Spaced Repetition plugin reads and writes them (4.6). */
class CardFormatTest {
    private val note = RelativePath(value = "Capitals.md")

    @Test
    fun `a note without the tag has no cards, and code and half cards are left out`() {
        val text =
            "#flashcards\n\nCapital of Peru::Lima\n```\nnot::a card\n```\n::no question\n- Capital of Chile::Santiago"

        assertEquals(
            expected = listOf<Any?>(
                emptyList<StudyCard>(),
                listOf("Capital of Peru" to "Lima", "Capital of Chile" to "Santiago"),
                listOf(2, 7)
            ),
            actual = listOf(
                CardFormat.cardsOf(note = note, text = "Capital of Peru::Lima"),
                CardFormat.cardsOf(note = note, text = text).map {
                    it.question to it.answer
                },
                CardFormat.cardsOf(note = note, text = text).map { it.line }
            )
        )
    }

    @Test
    fun `a schedule is read at the end of the line or on the line below`() {
        val text =
            "#flashcards\nA::1 <!--SR:!2026-11-20,3,250-->\nB::2\n<!--SR:!2026-12-01,10,230-->\nC::3"

        val cards = CardFormat.cardsOf(note = note, text = text)

        assertEquals(
            expected = listOf(
                Triple(
                    CalendarDate(year = 2026, month = 11, day = 20),
                    3,
                    250
                ),
                Triple(
                    CalendarDate(year = 2026, month = 12, day = 1),
                    10,
                    230
                ),
                Triple(null, 0, CardSchedule.START_EASE)
            ),
            actual = cards.map { Triple(it.due, it.interval, it.ease) }
        )
    }

    @Test
    fun `a schedule is written in place of the one the card had, where it was`() {
        val text =
            "#flashcards\nA::1 <!--SR:!2026-11-20,3,250-->\nB::2\n<!--SR:!2026-12-01,10,230-->\nC::3"

        val cards = CardFormat.cardsOf(note = note, text = text)

        val due = CalendarDate(year = 2027, month = 1, day = 5)

        val written = cards.fold(initial = text) { current, card ->
            CardFormat.scheduled(
                text = current,
                card = card.copy(due = due, interval = 7, ease = 270)
            )
        }

        assertEquals(
            expected = "#flashcards\nA::1 <!--SR:!2027-01-05,7,270-->\nB::2\n<!--SR:!2027-01-05,7,270-->\n" +
                "C::3 <!--SR:!2027-01-05,7,270-->",
            actual = written
        )
    }

    @Test
    fun `new cards go under a heading and the tag, their sentence in a comment, separators taken out`() {
        assertEquals(
            expected = "\n\n## Flashcards\n\n#flashcards\n\nWhat is a:b?::it <!--source: a:b is it - see-->\n",
            actual = CardFormat.blockOf(
                cards = listOf(
                    ProposedCard(
                        question = "What is a::b?",
                        answer = "it",
                        sentence = "a::b is it -- see"
                    )
                )
            )
        )
    }

    // 1dcd38161: a card rewritten in its note lost a "* " or "1. " marker and a quote's "> " before its list.
    @Test
    fun `a card rewritten in its note keeps its indent, quote and list marker`() {
        val text = "#flashcards\n* q1::a1\n1. q2::a2\n> - q3::a3"
        val cards = CardFormat.cardsOf(note = note, text = text)
        val with = ProposedCard(question = "Q", answer = "A", sentence = "S")

        assertEquals(
            expected = listOf("* ", "1. ", "> - ").map {
                "$it" + "Q::A <!--source: S-->"
            },
            actual = cards.map { card ->
                CardFormat.replaced(text = text, card = card, with = with).lines()[card.line]
            }
        )
    }

    // The developer's Ghost note, 2026-12-07: cards one under another were read as one paragraph.
    @Test
    fun `new cards are written apart, a blank line between them`() {
        val cards = listOf("Rent?" to "650 USD", "Term?" to "3 years").map { (question, answer) ->
            ProposedCard(question = question, answer = answer, sentence = "")
        }

        assertEquals(
            expected = "\n\n## Flashcards\n\n#flashcards\n\nRent?::650 USD <!--source: -->\n\n" +
                "Term?::3 years <!--source: -->\n",
            actual = CardFormat.blockOf(cards = cards)
        )
    }

    @Test
    fun `a card's sentence is read off its answer, kept when scheduled, and its card outdated once it is gone`() {
        val card = "Capital of Peru::Lima <!--source: The capital of Peru is Lima-->"
        val text = "#flashcards\n\nThe capital of Peru is Lima.\n\n$card"

        val read = CardFormat.cardsOf(note = note, text = text).single()

        val scheduled = CardFormat.scheduled(
            text = text,
            card = read.copy(
                due = CalendarDate(year = 2026, month = 11, day = 14),
                interval = 3
            )
        )

        val edited = CardFormat
            .cardsOf(
                note = note,
                text = text.replace(
                    oldValue = "The capital of Peru is Lima.",
                    newValue = "Lima is the capital."
                )
            )
            .single()

        assertEquals(
            expected = listOf<Any?>(
                "Lima",
                "The capital of Peru is Lima",
                false,
                "$card <!--SR:!2026-11-14,3,250-->",
                true
            ),
            actual = listOf(
                read.answer,
                read.source,
                read.isOutdated,
                scheduled.lines().last(),
                edited.isOutdated
            )
        )
    }

    // The code review of 2026-11-13: a deck tagged in its properties, or "#Flashcards", had no cards.
    @Test
    fun `the deck's tag counts in any case and among the note's properties`() {
        val texts = listOf(
            "#Flashcards\n\nCapital of Peru::Lima",
            "---\ntags: [geography, flashcards]\n---\nCapital of Peru::Lima",
            "---\ntags:\n  - flashcards\n---\nCapital of Peru::Lima",
            "About flashcards in general.\n\nCapital of Peru::Lima"
        )

        assertEquals(
            expected = listOf(1, 1, 1, 0),
            actual = texts.map { CardFormat.cardsOf(note = note, text = it).size }
        )
    }

    // A card written by hand from the editor: a deck's first card brings the cards' heading and tag, a later one comes
    // under them, and the plugin and Study find both.
    @Test
    fun `a card written by hand starts the deck once, and the next goes under it`() {
        val first = "# Lease\n\nThe rent is 650 USD."
        val once = first + hand(text = first, question = "Rent?", answer = "650 USD")
        val twice = once + hand(text = once, question = "Term?", answer = "3 years")
        val questions = CardFormat.cardsOf(note = note, text = twice).map { it.question }

        val written = "# Lease\n\nThe rent is 650 USD.\n\n## Flashcards\n\n#flashcards\n\n" +
            "Rent?::650 USD\n\nTerm?::3 years\n"

        val expected = written to listOf("Rent?", "Term?")
        val actual = twice to questions
        assertEquals(expected = expected, actual = actual)
    }

    // The fifth review of 2026-12-20: a question that opens with a mark lost it when its line was read back.
    @Test
    fun `a card added by hand reads back with the question as written`() {
        val questions = listOf("1. Step one", "> quoted", "- dash")

        val text = questions.fold(initial = "#flashcards\n") { note, it ->
            note + hand(note, question = it, answer = "B")
        }

        val read = CardFormat.cardsOf(
            note = RelativePath(value = "Deck.md"),
            text = text
        ).map { it.question }

        assertEquals(expected = questions, actual = read)
    }

    // The sixth review of 2026-12-20: a card rewritten after a list's marker read a question's "[1] " as a task's box.
    @Test
    fun `a card rewritten after a marker keeps a question that opens with a box`() {
        val text = "#flashcards\n- q1::a1\n1. q2::a2\n> - q3::a3"
        val cards = CardFormat.cardsOf(note = note, text = text)
        val with = ProposedCard(question = "[1] Smith claims what?", answer = "A", sentence = "S")

        val read = cards.map { card ->
            val replaced = CardFormat.replaced(text = text, card = card, with = with)

            CardFormat
                .cardsOf(note = note, text = replaced)
                .single { it.line == card.line }
                .question
        }

        assertEquals(
            expected = List(size = 3) { with.question },
            actual = read
        )
    }

    private fun hand(text: String, question: String, answer: String): String =
        CardFormat.handAdded(text = text, question = question, answer = answer)

    // The review of the named facts (2026-12-12): "servings: 6" was found in "servings: 60" as letters run together.
    @Test
    fun `a short fact by its name is quoted only by its whole words`() {
        val notes = listOf("servings: 6", "servings: 60", "servings: 8")

        assertEquals(
            expected = listOf(true, false, false),
            actual = notes.map { note ->
                CardFormat.isQuoted(sentence = "servings: 6", text = "# Arepas\n$note")
            }
        )
    }
}
