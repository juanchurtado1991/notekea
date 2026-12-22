package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A find that fails says why and where else to look: "nothing found" alone had the 9B ask for "notes tagged idea"
 * three times in the loop's fifth run.
 */
class FindFailureTest {
    private val runner = FakeActionRunner()

    private val context = ToolContext(
        VAULT,
        emptyList(),
        "Archive my ideas: move the notes tagged idea into Archive/Ideas.",
        null
    )

    private suspend fun found(problem: ActionProblem): String {
        runner.problem = problem

        return FindTool(actionRunner = runner)
            .run(
                ToolCall(
                    FindTool.NAME,
                    mapOf(FindTool.QUERY to "notes tagged idea")
                ),
                context
            ).forModel
    }

    @Test
    fun `a failed find says why, and that tags, words and links are looked up with other tools`() = runTest {
        assertEquals(
            listOf(
                "find_notes notes tagged idea: nothing found, as no property \"tagged\" in the vault.",
                "find_notes notes tagged idea: nothing found, as it is not a choice by properties."
            ).map { "$it ${FoundRows.ELSEWHERE}" },
            listOf(
                found(ActionProblem.UnknownQuery("tagged")),
                found(ActionProblem.UnknownQuery(null))
            )
        )
    }

    @Test
    fun `more rows than are shown are said, with how many in all`() = runTest {
        runner.problem = null

        runner.found = FoundNotes(
            rows = (1..31).map { FoundRow(RelativePath("Notes/N$it.md")) }
        )

        val said = FindTool(actionRunner = runner)
            .run(
                ToolCall(
                    FindTool.NAME,
                    mapOf(FindTool.QUERY to "notes with a status")
                ),
                context
            ).forModel

        assertEquals(
            "(1 more, 31 in all: narrow the request to see them.)",
            said.substringAfterLast('\n')
        )
    }
}
