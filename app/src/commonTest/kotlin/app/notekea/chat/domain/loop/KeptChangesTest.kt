package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.tool.app.ShowTools
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.HandTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change asked for that a later call or a later card dropped in silence (2026-12-15). */
class KeptChangesTest {
    private val engine = FakeLlmEngine()
    private val sapiens = RelativePath(value = "Books/Sapiens.md")

    private val runTurn = loopTurn(
        engine = engine,
        cache = NoteTextCache(contentStore = FakeNoteContentStore()),
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.setProperty,
                    ChangeTools.append,
                    AnswerTool(),
                    ProposeTool(),
                    ShowTools.of { false }.first(),
                    HandTool.help
                )
            )
        )
    )

    private suspend fun proposed(
        task: String,
        calls: List<String>,
        waiting: List<ActionStep> = emptyList(),
        asked: AskedChange? = null
    ): List<ActionStep> {
        val left = ArrayDeque(elements = calls)

        engine.reply = { messages ->
            val prompt = messages.first().text

            when {
                ReadingReply.ASKED in prompt -> {
                    ReadingReply.of(changes = listOfNotNull(asked).toTypedArray())
                }

                prompt.startsWith(prefix = "You say how a request") -> {
                    """{"work":"organize","skill":"none"}"""
                }

                prompt.startsWith(prefix = CALLS) -> {
                    left.removeFirstOrNull() ?: PROPOSE
                }

                else -> {
                    "Done."
                }
            }
        }

        val last = runTurn(
            task = task,
            vaultPath = VAULT,
            notes = listOf(entry(path = sapiens.value)),
            context = ActionContext(
                today = "2026-12-15",
                notes = listOf("Books/Sapiens"),
                waiting = waiting
            ),
            openNote = null
        )
            .toList()
            .last()

        return (last as AgentStep.Proposed).steps
    }

    // The second batch (2026-12-16): a change asked got only an answer, with its tools at hand.
    @Test
    fun `an answer to a request for a change is told to make it`() = runTest {
        val steps = proposed(
            task = "set the rating of Sapiens to 4",
            calls = listOf(
                """{"tool":"answer","text":"Sapiens can be rated 4."}""",
                set(property = RATING, value = "4"),
                PROPOSE
            ),
            asked = AskedChange.PROPERTY
        )

        assertEquals(
            expected = listOf<String?>("4"),
            actual = steps.map { it.value }
        )
    }

    // The first batch's web 6: three books appended, then two, then the three again, and the card had two. The shorter
    // list is held once, so it is called twice to take the place of the first.
    @Test
    fun `a change put back after another took its place is in the proposal again`() = runTest {
        val three = append(text = "- [ ] Digital Minimalism\\n- [ ] Slow Productivity")
        val two = append(text = "- [ ] Digital Minimalism")

        val steps = proposed(
            task = "add Digital Minimalism and Slow Productivity to Sapiens",
            calls = listOf(three, two, two, three, PROPOSE)
        )

        assertEquals(
            expected = listOf<String?>("- [ ] Digital Minimalism\n- [ ] Slow Productivity"),
            actual = steps.map { it.text }
        )
    }

    // The review of 2026-12-15: one change alone, and two of one kind on one note; one worded otherwise is put right.
    @Test
    fun `the change alone on the waiting card, or one of two of a kind, is told of too`() =
        runTest {
            fun tasks(vararg texts: String) = texts.map { text ->
                ActionStep(kind = ActionKind.APPEND_TEXT, notes = listOf(sapiens), text = text)
            }

            suspend fun isTold(waiting: List<ActionStep>, call: String): Boolean {
                proposed(
                    task = "add milk, bread and rating 4 to Sapiens",
                    calls = listOf(call, PROPOSE),
                    waiting = waiting
                )

                return engine
                    .generated
                    .last { it.first().text.startsWith(prefix = CALLS) }
                    .last()
                    .text
                    .contains(other = "the card this one replaces also holds")
            }

            assertEquals(
                expected = listOf(true, true, false),
                actual = listOf(
                    isTold(
                        waiting = tasks("milk"),
                        call = set(property = RATING, value = "4")
                    ),
                    isTold(
                        waiting = tasks("milk", "bread"),
                        call = append(text = "milk")
                    ),
                    isTold(waiting = tasks("milk"), call = append(text = "whole milk"))
                )
            )
        }

    // Practice 13: the card replaced finished Sapiens and rated it 5; the one in its place had no rating.
    @Test
    fun `a card that replaces a waiting one is told once of the change it lacks`() = runTest {
        val waiting = listOf(FINISHED to "true", RATING to "5").map { (property, value) ->
            ActionStep(
                kind = ActionKind.SET_PROPERTY,
                notes = listOf(sapiens),
                property = property,
                value = value
            )
        }

        val finished = set(property = FINISHED, value = "true")
        val rated = set(property = RATING, value = "5")
        val task = "ponle rating 5 y finished true a Sapiens"

        val told = proposed(
            task = task,
            calls = listOf(finished, PROPOSE, rated, PROPOSE),
            waiting = waiting
        )

        // Said once: proposed again without it, the person took it back.
        val takenBack = proposed(
            task = task,
            calls = listOf(finished, PROPOSE, PROPOSE),
            waiting = waiting
        )

        assertEquals(
            expected = listOf(listOf<String?>(FINISHED, RATING), listOf<String?>(FINISHED)),
            actual = listOf(told, takenBack).map { steps ->
                steps.map { it.property }
            }
        )
    }

    // The review of 2026-12-19 (L3): a turn that ended on a note opened or on the app's guide dropped the changes it
    // had added, unsaid.
    @Test
    fun `a turn that ends on a note shown or on the guide ends on the card of its changes`() =
        runTest {
            val rated = set(property = RATING, value = "4")

            val ends = listOf(
                """{"tool":"open_note","note":"Books/Sapiens"}""",
                """{"tool":"help"}"""
            )

            assertEquals(
                expected = listOf(listOf<String?>("4"), listOf("4")),
                actual = ends.map { end ->
                    proposed(
                        task = "set the rating of Sapiens to 4 and open it",
                        calls = listOf(rated, end)
                    ).map { it.value }
                }
            )
        }

    private fun append(text: String) = """{"tool":"append","note":"Books/Sapiens","text":"$text"}"""

    private fun set(property: String, value: String) =
        """{"tool":"set_property","notes":["Books/Sapiens"],"property":"$property","value":"$value"}"""

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val FINISHED = "finished"
        const val RATING = "rating"
        const val PROPOSE = """{"tool":"propose","summary":"The changes."}"""
    }
}
