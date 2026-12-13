package app.notekea.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 20 on batch 9 (2026-12-12): a call still to come was routed to the meeting skill, which filled its
 * sections from other meetings and invented. The instructions write only from the notes the request writes or
 * names.
 */
class MeetingSkillTest {
    @Test
    fun `the meeting skill writes from the request's notes only`() {
        val skill = BuiltInSkills.all.first { it.name == "meeting notes" }

        val rules = listOf(
            skill.instructions to "the ones the request writes or names",
            skill.instructions to "Nothing comes from other notes"
        )

        assertEquals(
            expected = rules.map { it.second },
            actual = rules.filter { (text, rule) ->
                rule in text
            }.map { it.second }
        )
    }
}
