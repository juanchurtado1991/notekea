package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.tools.app.CountTool
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals

class LoopPromptTest {
    @Test
    fun `the rule on adding figures names count's arguments as the tool has them`() {
        val tools = loopToolsets().of(WorkKind.ASK, TurnTask("how much did I spend?"), false)
        val rules = LoopPrompt.system(tools, null, null).substringBefore("Tools:")

        val written = "${CountTool.WHAT}: ${CountTool.FIGURES}, ${CountTool.OF}: the word, ${CountTool.WHERE}: the note"
        assertEquals(true, "($written)" in rules)
    }
}
