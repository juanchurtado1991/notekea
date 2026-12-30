package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals

class OrganizingToolsTest {
    @Test
    fun `organizing writes a note again and answers`() {
        val toolsets = loopToolsets()

        val names = toolsets
            .of(kind = WorkKind.ORGANIZE, task = TurnTask("ordena mejor mi receta"), isWeb = false)
            .tools
            .map { it.name }

        assertEquals(listOf(true, true), listOf(ChangeTools.rewriteNote.name in names, AnswerTool.NAME in names))
    }
}
