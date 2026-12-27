package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tools.app.CountTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals

/** The loop's rules, told before the tools they are of. */
class LoopPromptTest {
    // The word went in "what", which holds one of a list since: the rule sent the model to a call it cannot write.
    @Test
    fun `the rule on adding figures names count's arguments as the tool has them`() {
        val tools = loopToolsets().of(WorkKind.ASK, TurnTask("how much did I spend?"), false)
        val rules = LoopPrompt.system(tools, null, null).substringBefore("Tools:")

        assertEquals(
            true,
            "(${CountTool.WHAT}: ${CountTool.FIGURES}, ${CountTool.OF}: the word, ${CountTool.WHERE}: the note)" in rules
        )
    }
}
