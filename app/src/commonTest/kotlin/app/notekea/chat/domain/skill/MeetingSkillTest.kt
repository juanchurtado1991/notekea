package app.notekea.chat.domain.skill

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Held-out 20 on batch 9 (2026-12-12): "agenda: go over the inspector panel" added the sections this skill lists,
 * filled from other meetings and invented, to the call's note. The skill writes only from the request's rough notes.
 */
class MeetingSkillTest {
    @Test
    fun `the meeting skill writes from the request's notes only, never from other notes`() {
        val instructions = BuiltInSkills.all.first { it.name == "meeting notes" }.instructions

        val rules = listOf(
            "the ones the request writes or names",
            "Nothing comes from other notes",
            "write only what the request says"
        )

        assertTrue(
            actual = rules.all {
                it in instructions
            }
        )
    }
}
