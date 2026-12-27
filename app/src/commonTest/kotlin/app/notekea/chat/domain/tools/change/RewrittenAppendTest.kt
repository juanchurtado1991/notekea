package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

/** Text added to a note again takes the earlier one's place when it holds all of it; other text is its own. */
class RewrittenAppendTest {
    private fun appended(text: String) = PlannedStep(
        ActionKind.APPEND_TEXT,
        mapOf(ActionField.NOTE to "Ideas/Pomodoro", ActionField.TEXT to text)
    )

    @Test
    fun `text added again with more takes the earlier one's place, other text does not`() {
        val first = appended("Beneficios de la técnica Pomodoro:\n- menos distracciones")
        val again = appended("Beneficios de la técnica Pomodoro:\n- menos distracciones\n- pausas")
        val other = appended("Fuentes:\n- https://es.wikipedia.org/wiki/Técnica_Pomodoro")

        assertEquals(
            listOf(first, null),
            listOf(
                ChangeChecks.corrected(again, listOf(first)),
                ChangeChecks.corrected(other, listOf(first))
            )
        )
    }

    // Two tips under one label, or two lists under one heading: the second took the first's place, and it was lost.
    @Test
    fun `text that starts as the earlier did and leaves a line of it out stays beside it`() {
        val pairs = listOf(
            "Basil care tips: Provide adequate light" to "Basil care tips: Maintain optimal temperature",
            "Beneficios de la técnica Pomodoro:\n- menos distracciones" to
                "Beneficios de la técnica Pomodoro:\n- más foco\n- pausas",
            "$TIP\n\nThe pots go on the south window from May." to TIP.replace("compact", "sturdy"),
            "Call Ana about the garden budget meeting on Tuesday morning" to
                "Call Luis about the garden budget meeting on Tuesday morning"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                appended(other),
                listOf(appended(one))
            )
        }

        assertEquals(
            listOf(null, null, null, null),
            replaced
        )
    }

    // Two lines of small letters that differ in one word were taken for one said again, and the first was lost.
    @Test
    fun `lines that differ in a word are both kept, in any language, and so is one said in other words`() {
        val pairs = listOf(
            "llamar a la oficina para revisar el presupuesto del jardín el próximo lunes" to
                "llamar a la oficina para revisar el presupuesto del jardín el próximo martes",
            "ring the clinic about the results of the last test before monday" to
                "ring the clinic about the results of the first test before monday",
            "Pinch off the top cluster of leaves to prevent basil from flowering." to TIP
        )

        assertEquals(
            listOf<PlannedStep?>(null, null, null),
            pairs.map { (one, other) -> ChangeChecks.corrected(appended(other), listOf(appended(one))) }
        )
    }

    @Test
    fun `a section written again in other words takes the earlier one's place, in any language`() {
        val pairs = listOf(
            "## Cuidar la menta\n### Riego\n- cada dos días" to "## Cuidar la menta\n- regar con la tierra seca",
            "# 会議\n- 予算を確認する" to "# 会議\n- 来月の予算を見直す\n\n# 宿題\n- 資料を送る"
        )

        assertEquals(
            pairs.map { (one, _) -> appended(one) },
            pairs.map { (one, other) -> ChangeChecks.corrected(appended(other), listOf(appended(one))) }
        )
    }

    @Test
    fun `another heading, or a section beside it that is not written again, keeps both texts`() {
        val pairs = listOf(
            "## Riego\n- cada dos días" to "## Luz\n- media jornada de sol",
            "## Notes\n- seeds" to "### Notes\n- pots",
            "## Water\n- every two days\n\n## Light\n- half a day" to "## Water\n- once the soil is dry",
            "## Light\n- half a day" to "## Water\n- every two days\n\n## Light\n- morning sun",
            "Water\n- every two days" to "Water\n- once the soil is dry"
        )

        assertEquals(
            listOf<PlannedStep?>(null, null, null, null, null),
            pairs.map { (one, other) -> ChangeChecks.corrected(appended(other), listOf(appended(one))) }
        )
    }

    // Review of the repeated text (2026-12-12): close items of their own are not one said again.
    @Test
    fun `items alike but of their own stay apart`() {
        val pairs = listOf(
            "Water basil daily in the morning" to "Harvest basil leaves in the morning daily",
            "| Tomato | Water daily | Full sun |" to "| Basil | Water daily | Full sun |",
            "- [ ] Water the tomatoes every morning" to "- [ ] Water the peppers every morning",
            "1. [ ] Water the tomatoes every single morning before work" to
                "1. [ ] Water the peppers every single morning before work",
            "Basil grows best with steady warmth, rich soil and morning light" to
                "Basil grows best with steady warmth, sandy soil and evening shade",
            "Basil needs full sun and regular watering." to
                "[Basil needs full sun](https://x.com/basil-needs-full-sun) regular watering"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                appended(other),
                listOf(appended(one))
            )
        }

        assertEquals(
            listOf(null, null, null, null, null, null),
            replaced
        )
    }

    // The review of 2026-12-20: a box with no space after it and a link left open stopped counting as items.
    @Test
    fun `a task written with no space after its box and a link left open are items of their own`() {
        val pairs = listOf(
            "- [ ]Water the tomatoes every single morning before work" to
                "- [ ]Water the peppers every single morning before work",
            "Water the tomatoes every single morning before work, see [[Garden plan" to
                "Water the peppers every single morning before work, see [[Garden plan"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                appended(other),
                listOf(appended(one))
            )
        }

        assertEquals(
            listOf(null, null),
            replaced
        )
    }

    // Review of #240: links, times, dates and a one-word label are each their own line.
    @Test
    fun `lines whose start is a link, a time, a date or a short label stay apart`() {
        val pairs = listOf(
            "https://a.com/x" to "https://b.com/y",
            "10:30 call with Ana" to "10:45 standup",
            "2026-12-10: bought milk" to "2026-12-10: called Ana",
            "Note: buy soil" to "Note: water the basil"
        )

        val replaced = pairs.map { (one, other) ->
            ChangeChecks.corrected(
                appended(other),
                listOf(appended(one))
            )
        }

        assertEquals(
            listOf(null, null, null, null),
            replaced
        )
    }

    private companion object {
        const val TIP = "Add a note about preventing basil from flowering: pinch off the top cluster of leaves to " +
            "encourage a bushier, more compact plant."
    }
}
