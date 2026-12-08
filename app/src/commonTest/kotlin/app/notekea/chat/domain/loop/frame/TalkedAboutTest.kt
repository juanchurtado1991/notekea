package app.notekea.chat.domain.loop.frame

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "Agrégale a esa nota la etiqueta lectura" after an answer about Deep Work (the Mac probe, 2026-12-08): words that
 * name no note are asked first of the notes the chat is on; shown every note, the E4B took Reading list.
 */
class TalkedAboutTest {
    private val engine = FakeLlmEngine()
    private val framer = TaskFramer(llmEngine = engine, modelJson = GhostModelJson())

    private val readingList = candidate(path = "Books/Reading list.md")
    private val deepWork = candidate(path = "Books/Deep Work.md", isTalkedAbout = true)

    private fun candidate(path: String, isTalkedAbout: Boolean = false) = FrameCandidates.Candidate(
        path = RelativePath(value = path),
        gist = "",
        entries = emptyList(),
        isTalkedAbout = isTalkedAbout
    )

    // The model as the probe saw it: shown every note, the first; shown the talked-about one alone, [alone].
    private suspend fun frameOf(alone: String): List<RelativePath>? {
        engine.reply = { messages ->
            val shown = messages.last().text

            when (messages.first().text) {
                FramePrompts.COUNT -> {
                    """{"count":"one","words":"esa nota","thing":"note"}"""
                }

                FramePrompts.PICK -> {
                    if ("N2" in shown) {
                        """{"pick":"N1"}"""
                    } else {
                        """{"pick":"$alone"}"""
                    }
                }

                else -> {
                    ""
                }
            }
        }

        return framer.frameOf(
            task = "agrégale a esa nota la etiqueta lectura",
            candidates = listOf(readingList, deepWork),
            memory = emptyList(),
            isChange = true
        )?.notes
    }

    @Test
    fun `that note is the one the chat is on, asked alone`() = runTest {
        assertEquals(expected = listOf(deepWork.path), actual = frameOf(alone = "N1"))
    }

    @Test
    fun `the note the chat is on said to be none of it leaves every note to pick from`() = runTest {
        assertEquals(
            expected = listOf(readingList.path),
            actual = frameOf(alone = FramePrompts.NOT_SAID)
        )
    }
}
