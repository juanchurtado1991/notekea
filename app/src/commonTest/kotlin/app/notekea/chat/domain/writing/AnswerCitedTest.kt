package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 web 5 (2026-12-13): "actually add it to my garden plan instead" of a web answer whose tips each cite their
 * page appended the tips with no link. A line the answer backs gets its page's link; a line of its own does not.
 */
class AnswerCitedTest {
    @Test
    fun `text appended from the last answer cites the page each line came from`() {
        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(
                ActionField.NOTE to "Projects/Garden plan",
                ActionField.TEXT to "- Remove blossoms as soon as they are spotted, before the leaves turn " +
                    "bitter.\n- Water the beds on Sundays."
            )
        )

        val cited = AnswerCited.of(steps = listOf(step), answer = ANSWER).single()

        assertEquals(
            expected = "- Remove blossoms as soon as they are spotted, before the leaves turn bitter. " +
                "([basil.org](https://basil.org/blooms))\n- Water the beds on Sundays.",
            actual = cited[ActionField.TEXT]
        )
    }

    // Suite3 web 5 (2026-12-16): the answer cites the page read again in other words, and no tip copied had a link.
    @Test
    fun `a line of a page read again cites it, though the answer says it in other words`() {
        val page = ReadPage(
            address = "https://basil.org/blooms",
            text = "Cut the spikes at once with disinfected scissors, close to where the leaves begin."
        )

        val own =
            "- Water the beds on Sundays, then sweep the path and put the hose away in the shed."

        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(
                ActionField.TEXT to "- Cut the spikes with disinfected scissors where the leaves begin.\n" +
                    "$own"
            )
        )

        assertEquals(
            expected = "- Cut the spikes with disinfected scissors where the leaves begin. " +
                "([basil.org](https://basil.org/blooms))\n$own",
            actual = AnswerCited
                .of(steps = listOf(step), answer = ANSWER, read = listOf(page))
                .single()[ActionField.TEXT]
        )
    }

    // Practice web 3 (2026-12-16): cooking times read in Spanish, added in English, had no link.
    @Test
    fun `text in another language than its page is cited by the figures the page writes`() {
        val page = ReadPage(
            address = "https://cocina.mx/frijoles",
            text = "Remojados, de 20 a 25 minutos en la olla; sin remojar, de 30 a 35 minutos."
        )

        val texts = listOf(
            "Cooking time: 20-25 minutes if soaked, or 30-35 minutes if not.",
            "Cooking time: 40-45 minutes."
        ).map { text ->
            val step = PlannedStep(
                kind = ActionKind.APPEND_TEXT,
                fields = mapOf(ActionField.TEXT to text)
            )

            AnswerCited
                .of(steps = listOf(step), answer = null, read = listOf(page))
                .single()[ActionField.TEXT]
                .orEmpty()
        }

        assertEquals(
            expected = listOf(true, false),
            actual = texts.map {
                "https://cocina.mx/frijoles" in it
            }
        )
    }

    @Test
    fun `an answer that cites no page leaves the text as it is`() {
        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to "- Remove blossoms as soon as they are spotted.")
        )

        assertEquals(
            expected = listOf(step),
            actual = AnswerCited.of(
                steps = listOf(step),
                answer = "Remove blossoms as soon as they are spotted."
            )
        )
    }

    // The review of 2026-12-13: a task's date and a block id end their line; a link after them cuts them off. The page
    // is linked under them (the first batch's web 6, 2026-12-15).
    @Test
    fun `a task and a line a block id ends are cited under them, never in their line`() {
        val text =
            "- [ ] Remove blossoms as soon as they are spotted, before the leaves turn bitter\n" +
                "Remove blossoms as soon as they are spotted, before the leaves turn bitter ^tip"

        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to text)
        )

        assertEquals(
            expected = "$text\n\n[basil.org](https://basil.org/blooms)",
            actual = AnswerCited
                .of(steps = listOf(step), answer = ANSWER)
                .single()[ActionField.TEXT]
        )
    }

    // The first batch's web 4 (2026-12-15): hours listed a few words a line went into the trip note with no link.
    @Test
    fun `short lines a page read backs together get its link under them, others none`() {
        val page = ReadPage(
            address = "https://monastery.pt/hours",
            text = "Opening hours of the monastery: Tuesday to Sunday, 09:30 to 17:30, last entry 17:00. Closed on " +
                "Mondays."
        )

        val texts = listOf(
            "## Monastery\n- **Hours**: Tuesday to Sunday\n- **Last entry**: 17:00\n- **Closed**: Mondays",
            "- Call the landlord about the broken window"
        )

        val cited = texts.map { text ->
            val step = PlannedStep(
                kind = ActionKind.APPEND_TEXT,
                fields = mapOf(ActionField.TEXT to text)
            )

            AnswerCited
                .of(steps = listOf(step), answer = null, read = listOf(page))
                .single()[ActionField.TEXT]
        }

        val source = "[monastery.pt](https://monastery.pt/hours)"

        assertEquals(
            expected = listOf("${texts.first()}\n\n$source", texts.last()),
            actual = cited
        )
    }

    @Test
    fun `a title found on the one page read is linked to it, one the person writes is not`() {
        val page = ReadPage(
            address = "https://libros.es/dune",
            text = "1. La quinta estación, de N. K. Jemisin."
        )

        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to "- [ ] [[La quinta estación]]")
        )

        val linked = listOf("agrega un libro como Dune", "agrega La quinta estacion").map { task ->
            "libros.es" in AnswerCited
                .of(steps = listOf(step), answer = null, read = listOf(page), task = task)
                .single()[ActionField.TEXT]
                .orEmpty()
        }

        assertEquals(
            expected = listOf(true, false),
            actual = linked
        )
    }

    // The review of 2026-12-17: a dinner "20:30" was linked to a recipe's "20-30 min" of the answer before.
    @Test
    fun `a text in another language is cited by its figures from the one page read now, never the person's own`() {
        val page = ReadPage(
            address = "https://frijol.es/olla",
            text = "Olla: 20 a 25 minutos en remojo."
        )

        val twin = page.copy(address = "https://otro.es/olla")
        val text = "Pressure cooker: 20-25 minutes."

        val step = PlannedStep(
            kind = ActionKind.APPEND_TEXT,
            fields = mapOf(ActionField.TEXT to text)
        )

        fun linked(
            read: List<ReadPage>,
            task: String = "",
            answer: String? = null
        ): Boolean = AnswerCited
            .of(steps = listOf(step), answer = answer, read = read, task = task)
            .single()[ActionField.TEXT] != text

        assertEquals(
            expected = listOf(true, false, false, false),
            actual = listOf(
                linked(read = listOf(page)),
                linked(read = listOf(page, twin)),
                linked(read = listOf(page), task = "agrega 20-25 minutos a la receta"),
                linked(read = emptyList(), answer = "Asar 20 a 25 min [site](https://asado.es/a)")
            )
        )
    }

    // The first batch's web 1 (2026-12-15): added in three words and three figures, it had no link.
    @Test
    fun `a short line is known by its figures, and one with other figures is not`() {
        val page = ReadPage(
            address = "https://plant.net/san-marzano",
            text = "Tomato, San Marzano. Germination takes 6-14 days at an optimal temperature of 80°F."
        )

        val cited = listOf(
            "Germination: 6-14 days (at 80°F).",
            "Germination: 3-21 days (at 65°F)."
        ).map { text ->
            val step = PlannedStep(
                kind = ActionKind.APPEND_TEXT,
                fields = mapOf(ActionField.TEXT to text)
            )

            "plant.net/san-marzano" in AnswerCited
                .of(steps = listOf(step), answer = null, read = listOf(page))
                .single()[ActionField.TEXT]
                .orEmpty()
        }

        assertEquals(
            expected = listOf(true, false),
            actual = cited
        )
    }

    // Practice web 6 (2026-12-15): "…/melting-point_of_gold" led nowhere.
    @Test
    fun `an answer links the pages it read by their own address, also when it wrote none`() {
        val page = ReadPage(
            address = "https://metals.org/melting-point-of-gold",
            text = "Pure gold melts at 1064 degrees Celsius, a fixed point of the temperature scale."
        )

        val line = "Pure gold melts at 1064 degrees Celsius, a fixed point of the temperature scale"
        val linked = "$line [metals.org](${page.address})"

        assertEquals(
            expected = listOf("$linked.", true, "Dune is by Frank Herbert."),
            actual = listOf(
                AnswerCited.inAnswer(
                    answer = "$line [metals.org](https://metals.org/melting-point_of_gold).",
                    read = listOf(page)
                ),
                page.address in AnswerCited.inAnswer(answer = "$line.", read = listOf(page)),
                AnswerCited.inAnswer(answer = "Dune is by Frank Herbert.", read = emptyList())
            )
        )
    }

    private companion object {
        const val ANSWER =
            "1. **Remove blossoms** as soon as they are spotted to keep the leaves from turning bitter " +
                "([basil.org](https://basil.org/blooms)).\n2. **Pinch** the top leaves of young plants " +
                "([herbs.net](https://herbs.net/pinch))."
    }
}
