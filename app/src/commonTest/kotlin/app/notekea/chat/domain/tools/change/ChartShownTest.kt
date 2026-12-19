package app.notekea.chat.domain.tools.change

import kotlin.test.Test
import kotlin.test.assertEquals

/** A chain of four steps on one line was told as "0 steps and 1 arrows" (the suite, 2026-12-16). */
class ChartShownTest {
    @Test
    fun `a chart's steps are counted by name, on one line or several`() {
        val shown = listOf(
            "Mix -> Rest -> Shape -> Cook",
            "Mix -> Rest\nRest -> Shape",
            "Mix\nRest",
            "## Salty\nArepas\n## Sweet\nPancakes"
        ).map { ChartShown.of(script = it) }

        assertEquals(
            expected = listOf(
                "4 steps and 3 arrows",
                "3 steps and 2 arrows",
                "2 steps and 0 arrows",
                "2 groups and 2 ideas"
            ),
            actual = shown
        )
    }
}
