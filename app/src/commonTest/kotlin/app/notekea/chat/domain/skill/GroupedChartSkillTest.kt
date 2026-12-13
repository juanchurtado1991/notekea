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
            "the facts written in the notes the request is about",
            "Sort each fact that fits under its kind yourself",
            "even when no note names the kinds",
            "never add a fact the notes do not give"
        )

        assertEquals(
            expected = rules,
            actual = rules.filter { rule ->
                rule in skill.instructions
            }
        )
    }
}
