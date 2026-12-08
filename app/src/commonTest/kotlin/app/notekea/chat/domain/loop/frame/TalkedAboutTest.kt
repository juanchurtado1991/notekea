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
    private val picks = mutableListOf<String>()

    private suspend fun frameOf(
        alone: String,
        isChange: Boolean = true,
        candidates: List<FrameCandidates.Candidate> = listOf(readingList, deepWork),
        words: String = "esa nota"
    ): List<RelativePath>? {
        engine.reply = { messages ->
            val shown = messages.last().text

            when (messages.first().text) {
                FramePrompts.COUNT -> {
                    """{"count":"one","words":"$words","thing":"note"}"""
                }

                FramePrompts.PICK -> {
                    picks += shown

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
            candidates = candidates,
            memory = emptyList(),
            isChange = isChange
        )?.notes
    }

    @Test
    fun `that note is the one the chat is on, asked alone`() = runTest {
        assertEquals(expected = listOf(deepWork.path), actual = frameOf(alone = "N1"))
    }

    // "Now format that note with a table" after a summary of Dune: "note" found the note named "Related notes".
    @Test
    fun `the word note names no note, so that note is still the one the chat is on`() = runTest {
        val related = candidate(path = "Ideas/Related notes.md")

        assertEquals(
            expected = listOf(deepWork.path),
            actual = frameOf(
                alone = "N1",
                candidates = listOf(related, deepWork),
                words = "that note"
            )
        )
    }

    // The review of the fix: in a vault with a note or a folder named "Notes", the word stays a name.
    @Test
    fun `the word note is left out of the frame's words unless a note or folder is named by it`() {
        assertEquals(
            expected = listOf("that", "my Notes"),
            actual = listOf(listOf("Books"), listOf("Notes", "Ideas"))
                .zip(listOf("that note", "my Notes")) {
                        names,
                        words
                    ->
                    FrameWords.withoutNoteWord(text = words, names = names)
                }
        )
    }

    @Test
    fun `the note the chat is on said to be none of it leaves every note to pick from`() = runTest {
        assertEquals(
            expected = listOf(readingList.path),
            actual = frameOf(alone = FramePrompts.NOT_SAID)
        )
    }

    @Test
    fun `a question is asked of every note, as before, an open note being no that-note to it`() =
        runTest {
            assertEquals(
                expected = listOf(readingList.path),
                actual = frameOf(alone = "N1", isChange = false)
            )
        }

    @Test
    fun `the note talked about, picked, is not asked about again with its namesakes`() = runTest {
        val namesake = candidate(path = "Work/Deep Work.md")

        assertEquals(
            expected = listOf(deepWork.path) to 1,
            actual = frameOf(
                alone = "N1",
                candidates = listOf(deepWork, namesake)
            ) to picks.size
        )
    }

    @Test
    fun `every note talked about and none picked is not asked again`() = runTest {
        assertEquals(
            expected = emptyList<RelativePath>() to 1,
            actual = frameOf(
                alone = FramePrompts.NOT_SAID,
                candidates = listOf(deepWork)
            ) to picks.size
        )
    }
}
