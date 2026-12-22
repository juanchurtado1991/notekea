package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** Organizing can also rewrite a note and answer, not only write a new note. */
class OrganizingToolsTest {
    @Test
    fun `organizing writes a note again and answers`() {
        val toolsets = loopToolsets()

        val names = toolsets
            .of(kind = WorkKind.ORGANIZE, task = TurnTask("ordena mejor mi receta"), isWeb = false)
            .tools
            .map { it.name }

        assertEquals(
            listOf(true, true),
            listOf(ChangeTools.rewriteNote.name in names, AnswerTool.NAME in names)
        )
    }
}
