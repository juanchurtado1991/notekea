package app.notekea.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The meeting skill writes only from the notes the request writes or names; with none, the note is made from the
 * template with nothing written in it.
 */
class MeetingSkillTest {
    @Test
    fun `the meeting skill writes from the request's notes only`() {
        val skill = BuiltInSkills.all.first { it.name == "meeting notes" }

        val rules = listOf(
            skill.instructions to "the ones the request writes or names",
            skill.instructions to "Nothing comes from other notes",
            skill.instructions to "When the request writes or names none (a meeting still to come)"
        )

        assertEquals(
            rules.map { it.second },
            rules
                .filter { (text, rule) ->
                    rule in text
                }.map { it.second }
        )
    }
}
