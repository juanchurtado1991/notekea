package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.guards.RulesOfApp
import app.notekea.feature.chat.domain.prompt.AnswerPrompt.NOT_FOUND
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class EndAnswerReadsTest {
    private val fetch = FetchTool({ Outcome.Success("") }, pagePassagesOf(FakeLlmEngine()))

    @Test
    fun `an answer from a web page does not name the notes read in part that it does not cite`() = runTest {
        val state = RulesOfApp.stateOf("when are roses pruned?", listOf(fetch))
        state.turn.web.keep(ReadPage(PAGE, "$SAID, before the buds open."))
        state.turn.reads.add(RelativePath("Lease.md"), "The owner prunes them.")
        state.found += Found("$SAID ($PAGE)", FoundOrigin.RESULT, ToolCall(FetchTool.NAME, emptyMap()))

        val engine = FakeLlmEngine().apply {
            reply = { messages ->
                if (messages.first().text.startsWith("Say how much")) """{"holds":"part"}""" else ANSWER
            }
        }

        val end = EndAnswer(AgentFinalAnswer(engine, GhostModelJson()), WebOffer({ false }, { null }))
            .of(state, ANSWER, {}) as AgentStep.Finished

        assertEquals(listOf(PAGE), end.pages.map { it.address })
        assertEquals(emptyList(), end.readInPart)
    }

    @Test
    fun `an answer not found names every note read in part, also when the note meant was opened`() = runTest {
        val told = listOf("Short.", null).map { wholeOf ->
            val meant = TaskFrame(listOf(FrameTarget(MEANT)), FrameCount.ONE, listOf(MEANT))
            val state = RulesOfApp.stateOf("who pays?", listOf(fetch), frame = meant)
            state.turn.reads.add(MEANT, wholeOf ?: LONG)
            if (wholeOf != null) state.turn.reads.give(MEANT, wholeOf.indices)
            state.turn.reads.add(RelativePath("Garden.md"), LONG)
            state.found += Found("read \"Lease\": …", FoundOrigin.RESULT, ToolCall("read", emptyMap()))

            val engine = FakeLlmEngine().apply {
                reply = { messages ->
                    if (messages.first().text.startsWith("Say how much")) """{"holds":"part"}""" else NOT_FOUND
                }
            }

            val end = EndAnswer(AgentFinalAnswer(engine, GhostModelJson()), WebOffer({ false }, { null }))
                .of(state, NOT_FOUND, {}) as AgentStep.Finished

            assertEquals(listOf(MEANT), end.sources.map { it.note })
            end.readInPart
        }

        assertEquals(listOf(listOf("Garden"), listOf("Lease", "Garden")), told)
    }

    private companion object {
        val MEANT = RelativePath("Lease.md")
        const val LONG = "A long text that was never given."
        const val PAGE = "https://garden.org/a"
        const val SAID = "Climbing roses are pruned in March"
        const val ANSWER = "$SAID [garden.org]($PAGE)."
    }
}
