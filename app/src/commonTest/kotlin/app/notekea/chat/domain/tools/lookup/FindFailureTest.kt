package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.actions.NearbyNotes
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A find that fails says why and where else to look. */
class FindFailureTest {
    private val runner = FakeActionRunner()

    private val context = ToolContext(
        VAULT,
        emptyList(),
        TurnTask("Archive my ideas: move the notes tagged idea into Archive/Ideas."),
        null
    )

    private suspend fun found(problem: ActionProblem): String {
        runner.problem = problem

        return replyOf(FindTool(runner), context, FindTool.QUERY to "notes tagged idea")
    }

    @Test
    fun `a failed find says why, and that tags, words and links are looked up with other tools`() = runTest {
        assertEquals(
            listOf(
                "find \"notes tagged idea\": nothing found, as no property \"tagged\" in the vault.",
                "find \"notes tagged idea\": nothing found, as it is not a choice by properties.",
                "find \"notes tagged idea\": nothing found, as no note has the tag \"idea\"."
            ).map { "$it ${FoundRows.ELSEWHERE}" },
            listOf(
                found(ActionProblem.UnknownQuery("tagged")),
                found(ActionProblem.UnknownQuery(null)),
                found(ActionProblem.UnknownTag("idea"))
            )
        )
    }

    private suspend fun foundNear(nearby: NearbyNotes): ToolResult {
        runner.found = FoundNotes(query = "a query", nearby = nearby)

        return FindTool(runner).run(
            ToolCall(FindTool.NAME, mapOf(FindTool.QUERY to "songs with heard false")),
            context
        )
    }

    // The conversations of 2026-12-27: told only which properties the books have, the model filtered by another, then
    // asked the person for one.
    @Test
    fun `notes no property tells apart are given as not filtered by it, and prove no match`() = runTest {
        val given = foundNear(
            NearbyNotes(
                listOf("singer", "year"),
                listOf("heard"),
                listOf("Canciones/Alfonsina.md", "Canciones/Volver.md").map(::RelativePath)
            )
        )

        val said = "find \"songs with heard false\": nothing found with the query:\na query.\n" +
            "None of the notes it looked in has a value for heard, so nothing says which of them match.\n" +
            "These are the notes NOT filtered by heard:\n" +
            "- \"Canciones/Alfonsina\" \n- \"Canciones/Volver\" \n" +
            "The notes it looked in have these properties: singer, year."

        assertEquals(
            listOf<Any>(ToolResult(said), emptyList<FoundNotes>()),
            listOf(given, context.tables)
        )
    }

    @Test
    fun `with no note to give, a find came back empty, and asks for no other filter`() = runTest {
        val given = listOf(
            NearbyNotes(listOf("singer")),
            NearbyNotes(listOf("singer"), listOf("heard"))
        ).map { foundNear(it) }

        val none = "None of the notes it looked in has a value for heard, so nothing says which of them match.\n"

        assertEquals(
            listOf("", none).map {
                ToolResult(
                    "find \"songs with heard false\": nothing found with the query:\na query.\n$it" +
                        "The notes it looked in have these properties: singer.",
                    true
                )
            },
            given
        )
    }

    @Test
    fun `more rows than are shown are said, with how many in all`() = runTest {
        runner.problem = null

        runner.found = FoundNotes(
            rows = (1..31).map { FoundRow(RelativePath("Notes/N$it.md")) }
        )

        val said = replyOf(FindTool(runner), context, FindTool.QUERY to "notes with a status")

        assertEquals(
            "(1 more, 31 in all: narrow the request to see them.)",
            said.substringAfterLast('\n')
        )
    }
}
