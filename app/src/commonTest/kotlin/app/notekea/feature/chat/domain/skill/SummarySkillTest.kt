package app.notekea.feature.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertTrue

class SummarySkillTest {
    @Test
    fun `a summary gives the tasks of what it sums up, each with who does it`() {
        val skill = BuiltInSkills.all.first { it.name == "document summary" }
        assertTrue("the tasks it gives, each with who does it" in skill.instructions)
    }
}
