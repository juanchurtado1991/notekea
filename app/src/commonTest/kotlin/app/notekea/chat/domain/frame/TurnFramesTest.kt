package app.notekea.chat.domain.frame

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notes a frame is built from: those the memory names among them, though no search finds them. */
class TurnFramesTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())
    private val search = PassageSearch(FakeTextEmbedder(), FakeVectorIndex(), cache, engine)
    private val frames = TurnFrames(TaskFramer(engine, GhostModelJson()), search, VaultGuide(cache))

    // "my garden budget" says no "the", and the note "the garden budget" means was never shown.
    @Test
    fun `a note the memory names is shown when the task says its name with other small words, in any language`() =
        runTest {
            val notes = listOf(entry("Goals.md"), entry("Ziele.md"))

            val memory = listOf(
                MemoryLine(MemorySection.PEOPLE, "\"the garden budget\" is [[Goals]]", null),
                MemoryLine(MemorySection.PEOPLE, "\"das Haushaltsbuch\" ist [[Ziele]]", null)
            )

            val found = listOf("add 40 to my garden budget", "setz 40 in unser Haushaltsbuch", "add 40 to the rent")
                .map { task ->
                    frames
                        .inputsOf(TurnTask(task), VAULT, notes, memory, true, emptyList(), null)
                        .found
                        .map { it.value }
                }

            assertEquals(listOf(listOf("Goals.md"), listOf("Ziele.md"), emptyList()), found)
        }
}
