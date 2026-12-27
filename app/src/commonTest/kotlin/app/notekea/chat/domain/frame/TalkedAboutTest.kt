package app.notekea.chat.domain.frame

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Words that name no note are asked first of the notes the chat is on ("add the tag to that note" after an answer about
 * one).
 */
class TalkedAboutTest {
    private val engine = FakeLlmEngine()
    private val framer = TaskFramer(engine, GhostModelJson())

    private val readingList = candidate("Books/Reading list.md")
    private val deepWork = candidate("Books/Deep Work.md", isTalkedAbout = true)

    // The model as the probe saw it: shown every note, the first; shown the talked-about one alone, [alone].
    private val picks = mutableListOf<String>()

    private suspend fun frameOf(
        alone: String,
        isChange: Boolean = true,
        candidates: List<FrameCandidates.Candidate> = listOf(readingList, deepWork),
        words: String = "esa nota",
        named: String = ""
    ): List<RelativePath>? {
        engine.reply = { messages ->
            val shown = messages.last().text

            when (messages.first().text) {
                FramePrompts.COUNT -> {
                    """{"count":"one","words":"$words","thing":"note"}"""
                }

                FramePrompts.CALLED -> {
                    """{"named":"$named"}"""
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

        return framer
            .frameOf(
                TurnTask("agrégale a esa nota la etiqueta lectura"),
                candidates,
                emptyList(),
                isChange
            )?.notes
    }

    @Test
    fun `that note is the one the chat is on, asked alone`() = runTest {
        assertEquals(listOf(deepWork.path), frameOf("N1"))
    }

    // "Now format that note with a table" after a summary of Dune: "note" found the note named "Related notes".
    @Test
    fun `a set found by the word for a note is no name, in any language, unless the request names one`() = runTest {
        val related = candidate("Ideas/Related notes.md")
        val garden = candidate("Ideeën/Tuin notitie.md")
        val quick = listOf(candidate("Ideas/Nota rápida.md"), candidate("Ideas/Nota larga.md"))

        val framed = listOf(
            Triple(listOf(related), "that note", ""),
            Triple(listOf(garden), "de notitie", ""),
            Triple(quick, "esa nota", ""),
            Triple(listOf(related), "the related note", "the related")
        ).map { (others, words, named) ->
            frameOf(
                "N1",
                candidates = others + deepWork,
                words = words,
                named = named
            )
        }

        assertEquals(
            List(3) { listOf(deepWork.path) } + listOf(listOf(related.path)),
            framed
        )
    }

    @Test
    fun `beside the note open, only those named by more than the word for a note are asked about`() = runTest {
        val asked = listOf(
            Triple("my shopping things note", "my shopping things", listOf("Lists/Shopping.md", "Ideas/Old notes.md")),
            Triple("die Notiz Einkauf Sachen", "Einkauf Sachen", listOf("Haus/Einkauf.md", "Ideen/Notiz Garten.md"))
        ).map { (words, named, paths) ->
            picks.clear()
            frameOf("N1", candidates = paths.map { candidate(it) } + deepWork, words = words, named = named)
            paths.map { it.substringAfter('/').removeSuffix(".md") in picks.first() }
        }

        assertEquals(List(2) { listOf(true, false) }, asked)
    }

    @Test
    fun `the note the chat is on said to be none of it leaves every note to pick from`() = runTest {
        assertEquals(
            listOf(readingList.path),
            frameOf(FramePrompts.NOT_SAID)
        )
    }

    @Test
    fun `a question is asked of every note, as before, an open note being no that-note to it`() = runTest {
        assertEquals(
            listOf(readingList.path),
            frameOf("N1", false, named = "esa nota")
        )
    }

    // The review of 2026-12-26: "what does this note say?" was answered from the notes that write "note".
    @Test
    fun `a question that points at the open note is of it, whatever other notes are named`() = runTest {
        val others = listOf("this note" to "Ideas/Related notes.md", "diese Notiz" to "Ideen/Notiz Garten.md")

        val framed = others.map { (words, path) ->
            frameOf("N1", false, listOf(candidate(path), deepWork), words)
        }

        assertEquals(List(2) { listOf(deepWork.path) }, framed)
    }

    @Test
    fun `the note talked about, picked, is not asked about again with its namesakes`() = runTest {
        val namesake = candidate("Work/Deep Work.md")

        assertEquals(
            listOf(deepWork.path) to 1,
            frameOf(
                alone = "N1",
                candidates = listOf(deepWork, namesake)
            ) to picks.size
        )
    }

    @Test
    fun `every note talked about and none picked is not asked again`() = runTest {
        assertEquals(
            emptyList<RelativePath>() to 1,
            frameOf(
                alone = FramePrompts.NOT_SAID,
                candidates = listOf(deepWork)
            ) to picks.size
        )
    }
}
