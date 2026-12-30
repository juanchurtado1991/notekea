package app.notekea.feature.meetings.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SaidAgainTest {
    @Test
    fun `two readings of a voice say the same`() {
        val voice = listOf(
            "Sí." to "Si.",
            "Sí." to "Sí, sí.",
            "好" to "好的",
            "Vale." to "vale, vale",
            "Yes" to "Yeah",
            "La última vez tardamos cuatro semanas y el cliente se quejó con razón." to
                "La última de las tardamos cuatro semanas y el cliente hizo esta contracción."
        )

        assertEquals(emptyList(), voice.filterNot { (one, other) -> SaidAgain.isSame(one, other) })
    }

    @Test
    fun `two readings of a noise do not, however long`() {
        val noise = listOf(
            "嗯。" to "",
            "Titta." to "南溪县。",
            "Ou seja, a gente tem que ter uma visão de tudo." to "Agora é a hora de vocês se juntarem.",
            "The meeting starts at nine and everyone should bring the report they wrote last week. We go through the " +
                "numbers first, then the plan for spring, and leave the open questions for the end of the morning." to
                "I walked down to the harbour because the weather was fine. A man was painting his boat green, two " +
                "children threw bread to the gulls, and nobody seemed to be in a hurry to get back home before dark."
        )

        assertEquals(emptyList(), noise.filter { (one, other) -> SaidAgain.isSame(one, other) })
    }
}
