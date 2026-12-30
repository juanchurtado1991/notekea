package app.notekea.feature.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertEquals

class GroupedChartSkillTest {
    @Test
    fun `the grouped chart sorts the facts of the notes itself`() {
        val skill = BuiltInSkills.all.first { it.name == "grouped chart" }

        val rules = listOf(
            "the facts written in the notes the request is about",
            "Sort each fact that fits under its kind yourself",
            "even when no note names the kinds",
            "never add a fact the notes do not give",
            "a ## heading for each kind, in the language of the request"
        )

        assertEquals(
            rules,
            rules.filter { rule ->
                rule in skill.instructions
            }
        )
    }
}
