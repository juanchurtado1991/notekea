package app.notekea.chat.domain.loop

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The thing of the notes a task names, when it is another kind's: "the jonas design" is a design, not a Jonas. */
class TaskFramerOwnedTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(
        llmEngine = engine,
        modelJson = GhostModelJson()
    )

    private fun candidate(
        path: String,
        links: Set<String> = emptySet()
    ) = FrameCandidates.Candidate(
        path = RelativePath(value = path),
        gist = "",
        entries = emptyList(),
        links = links
    )

    private val becker = candidate(path = "Clients/Jonas Becker.md")
    private val wolf = candidate(path = "Clients/Jonas Wolf.md")

    private val koi = candidate(
        path = "Designs/Koi back piece.md",
        links = setOf("jonas becker")
    )

    private val botanical = candidate(
        path = "Designs/Botanical forearm.md",
        links = setOf("jonas wolf")
    )

    // A design that links to no Jonas is none of theirs.
    private val rose = candidate(path = "Designs/Rose sleeve.md")

    private suspend fun frameOf(words: String) = run {
        engine.reply = { messages ->
            if (messages.first().text == FramePrompts.COUNT) {
                """{"count":"one","words":"$words","thing":"note"}"""
            } else {
                ""
            }
        }

        framer.frameOf(
            task = "add a task to $words: print the stencil",
            candidates = listOf(becker, wolf, koi, botanical, rose),
            memory = emptyList(),
            isChange = true
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-29: "add a task to the jonas design" was asked between the two Jonas.
    @Test
    fun `the notes of another kind the task's words name that link to the notes it names are its thing`() =
        runTest {
            assertEquals(
                expected = listOf(listOf(koi.path, botanical.path), listOf(koi.path)),
                actual = listOf(
                    frameOf(words = "the jonas design")?.openNotes,
                    frameOf(words = "the Jonas Becker design")?.notes
                )
            )
        }
}
