package app.notekea.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Suite3 25 and fresh 20, batch 20o: the summary of the meetings left out the Kickoff's tasks, Ana drafting the
 * announcement and Luis the release builds. A summary gives the tasks a note gives, each with who does it.
 */
class SummarySkillTest {
    @Test
    fun `a summary gives the tasks of what it sums up, each with who does it`() {
        val skill = BuiltInSkills.all.first { it.name == "document summary" }
        assertTrue(actual = "the tasks it gives, each with who does it" in skill.instructions)
    }
}
