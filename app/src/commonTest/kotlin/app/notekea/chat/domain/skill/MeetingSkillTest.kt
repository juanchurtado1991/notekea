package app.notekea.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 20 on batch 9 (2026-12-12): a call still to come was routed to the meeting skill, which filled its
 * sections from other meetings and invented. The router reads only a skill's description: it names a meeting held
 * and its rough notes; the instructions write only from those notes.
 */
class MeetingSkillTest {
    @Test
    fun `the meeting skill is for the notes of a meeting held, and writes from them only`() {
        val skill = BuiltInSkills.all.first { it.name == "meeting notes" }

        val rules = listOf(
            skill.description to "a meeting that was held",
            skill.description to "written in the request or in a note it names",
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
