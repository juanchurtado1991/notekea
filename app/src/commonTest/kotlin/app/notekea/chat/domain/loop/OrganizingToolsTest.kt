package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-09: "ordena mejor mi receta de pancakes" and "dame una idea de cena", routed as
 * organizing, could only write a new note. Organizing also writes a note again and answers.
 */
class OrganizingToolsTest {
    @Test
    fun `organizing writes a note again and answers`() {
        val toolsets = loopToolsets()

        val names = toolsets
            .of(kind = WorkKind.ORGANIZE, task = "ordena mejor mi receta", isWeb = false)
            .tools
            .map { it.name }

        assertEquals(
            expected = listOf(true, true),
            actual = listOf(ChangeTools.rewriteNote.name in names, AnswerTool.NAME in names)
        )
    }
}
