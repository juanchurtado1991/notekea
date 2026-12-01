package app.notekea.chat.domain.loop

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.frame.FrameCandidates
import app.notekea.chat.domain.loop.frame.FramePrompts
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.frame.TaskFramer
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names a task writes, which tell one note of a set from another (`docs/agent-frame.md`), short ones too. */
class TaskFramerNamesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(llmEngine = engine, modelJson = GhostModelJson())

    private fun candidate(
        path: String,
        words: Set<String> = emptySet()
    ) = FrameCandidates.Candidate(
        path = RelativePath(value = path),
        gist = "",
        entries = emptyList(),
        words = words
    )

    // Each question's reply, by the prompt that asks it.
    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>
    ): TaskFrame? {
        engine.reply = { messages -> replies[messages.first().text].orEmpty() }

        return framer.frameOf(
            task = task,
            candidates = candidates,
            memory = emptyList(),
            isChange = true
        )
    }

    // The code review of 2026-12-01: the names of a thing to add were folded and read again as common words, so
    // "Tom" and "IBM" told nothing apart and the frame asked which Tom.
    @Test
    fun `a name of three letters tells a thing to add apart`() = runTest {
        val weber = candidate(
            path = "People/Tom Weber.md",
            words = setOf("tom", "ibm")
        )

        val hale = candidate(
            path = "People/Tom Hale.md",
            words = setOf("tom", "acme")
        )

        val frame = frameOf(
            task = "add a task to call Tom from IBM",
            candidates = listOf(weber, hale),
            replies = mapOf(
                FramePrompts.COUNT to
                    """{"count":"one","words":"a task","which":"to call Tom from IBM","thing":"new"}"""
            )
        )

        assertEquals(expected = weber.path, actual = frame?.meant)
    }

    // The code review of 2026-12-01: a name of three letters the task writes made no set of the notes it names, and
    // the one Tom picked was settled of two.
    @Test
    fun `a note picked that a name of three letters names is open with the others it names`() =
        runTest {
            val baird = candidate(path = "People/Tom Baird.md")
            val reid = candidate(path = "People/Tom Reid.md")

            val frame = frameOf(
                task = "add to Tom's note that he came to office hours today",
                candidates = listOf(baird, reid),
                replies = mapOf(
                    FramePrompts.COUNT to """{"count":"one","words":"office hours","thing":"new"}""",
                    FramePrompts.PICK to """{"pick":"N1"}"""
                )
            )

            assertEquals(
                expected = listOf(baird.path, reid.path),
                actual = frame?.openNotes
            )
        }
}
