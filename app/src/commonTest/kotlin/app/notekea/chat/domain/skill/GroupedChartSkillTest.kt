package app.notekea.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 7 (batches 13 to 15, 2026-12-12): a FODA of the kitchen notes was answered not found, the model looking
 * for strengths and threats written as such. The skill says the sorting is the model's own, from the notes' facts.
 */
class GroupedChartSkillTest {
    @Test
    fun `the grouped chart sorts the facts of the notes itself`() {
        val skill = BuiltInSkills.all.first { it.name == "grouped chart" }

        val rules = listOf(
            "the facts of the notes the request is about",
            "sort each under the kind it fits yourself",
            "no note names the kinds"
        )

        assertEquals(
            expected = rules,
            actual = rules.filter { rule ->
                rule in skill.instructions
            }
        )
    }
}
