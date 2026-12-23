package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import kotlin.test.Test
import kotlin.test.assertEquals

/** The loop's rules: each said once, and one of a tool only where the tool is. */
class LoopPromptTest {
    private fun rulesOf(tools: ToolRegistry): String =
        LoopPrompt.system(tools, null, null).substringBefore("\n\nTools:\n")

    // A turn that only answers was told of ask_user, propose, clip and the web, none of which it had.
    @Test
    fun `a rule names a tool only in a turn that is given it`() {
        val named = listOf("ask_user", "propose", "write_note", "clip ", "fetch", "count,")

        val told = listOf(
            ToolRegistry(listOf(AnswerTool())),
            ToolRegistry(listOf(AnswerTool(), AskUserTool(), ProposeTool()))
        ).map { tools ->
            val rules = rulesOf(tools)
            named.filter { it in rules }
        }

        assertEquals(listOf(emptyList(), listOf("ask_user", "propose")), told)
    }

    // One rule said to ask only between ways left open, another only for what is missing, a third never to ask of a
    // note's content.
    @Test
    fun `when to ask is one rule, and in doubt it is to ask`() {
        val rules = rulesOf(ToolRegistry(listOf(AnswerTool(), AskUserTool())))

        assertEquals(
            listOf(true, 1),
            listOf(
                "In doubt, ask" in rules,
                rules.lines().count { "ask_user" in it }
            )
        )
    }
}
