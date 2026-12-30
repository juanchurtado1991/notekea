package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChangeArgumentsTest {
    private fun contextOf(task: String, template: String = "") = ToolContext(
        VAULT,
        listOf("Home.md", "Projects/Trip to Lisbon.md").map { entry(it) },
        TurnTask(task),
        null,
        words = SaidWords(WordsQuestions.NEW_NOTE to listOf(template))
    )

    private suspend fun said(
        context: ToolContext,
        arguments: Map<String, String>,
        tool: ChangeTool = ChangeTools.setProperty
    ): String = replyOf(tool, context, arguments)

    private fun valueOf(context: ToolContext): String? = context
        .work
        .changes
        .lastOrNull()
        ?.fields
        ?.values
        ?.last()

    @Test
    fun `a value may be a number in the grammar, and a bare number reaches the step as its text`() = runTest {
        val context = contextOf("set priority 3 on my Lisbon trip")

        val fields = GhostModelJson().fields(
            """{"tool":"set_property","notes":["Projects/Trip to Lisbon"],""" +
                """"property":"priority","value":3}"""
        )

        val call = ToolCall.of(checkNotNull(fields))

        ChangeTools.setProperty.run(checkNotNull(call), context)

        val schema = ToolRegistry(listOf(ChangeTools.setProperty)).schema()

        assertEquals(
            listOf(true, "3"),
            listOf(
                "\"value\":{\"anyOf\":[{\"type\":\"string\"},{\"type\":\"number\"}," +
                    "{\"type\":\"boolean\"}]}" in schema,
                valueOf(context)
            )
        )
    }

    @Test
    fun `an object around a value is its value, and braces alone are refused quoting what was written`() = runTest {
        val context = contextOf("set priority 2 on my Lisbon trip")
        val trip = "Projects/Trip to Lisbon"

        said(
            context,
            mapOf(
                "notes" to trip,
                "property" to "priority",
                "value" to "{\"value\": 2}"
            )
        )

        val braces = said(
            contextOf("set priority 2 on my Lisbon trip"),
            mapOf(
                "notes" to trip,
                "property" to "priority",
                "value" to "}"
            )
        )

        val unknown = said(
            contextOf("tag Tacos as home"),
            mapOf("notes" to "Tacos", "tag" to "home"),
            ChangeTools.addTag
        )

        assertEquals(
            listOf(
                "2",
                "set_property: not added. The value written, \"}\", holds no value",
                "add_tag: not added, no note is named \"Tacos\". Correct it"
            ),
            listOf(
                valueOf(context),
                braces.substringBefore(": write"),
                unknown.substringBefore(" and call")
            )
        )
    }

    @Test
    fun `a value keeps the marks that are its own, and loses the pair a broken call puts around it`() {
        assertEquals(
            listOf("6\"", "rock 'n'", "\"Dune\" and \"Emma\"", "2", "high", "high", ""),
            listOf("6\"", "rock 'n'", "\"Dune\" and \"Emma\"", "{2}", "\"high\"", "{ \"high\" }", "\"}")
                .map(ChangeChecks::writtenOf)
        )
    }

    @Test
    fun `a template the vault has no note of is left out, and the note is made`() = runTest {
        val words = "anota esto: el dentista me dijo q vuelva en marzo"
        val context = contextOf(words)

        val said = said(
            context,
            mapOf("title" to "Dentist", "template" to words),
            ChangeTools.createNote
        )

        val step = context.work.changes.single()

        assertEquals(listOf("create_note: added", null), listOf(said.substringBefore("."), step[ActionField.TEMPLATE]))
    }

    @Test
    fun `a template the task asks for that names no note is refused`() = runTest {
        val said = said(
            contextOf("crea una nota con la plantilla Reunion semanal", "la plantilla Reunion semanal"),
            mapOf("title" to "Lunes", "template" to "Reunion semanal"),
            ChangeTools.createNote
        )

        assertEquals("create_note: not added", said.substringBefore(","))
    }

    @Test
    fun `the repeat key is the whole text, and a change on more notes replaces the one it corrects`() = runTest {
        val context = contextOf("set status to done on Home and my Lisbon trip")
        val registry = ToolRegistry(listOf(ChangeTools.append))
        val start = "a".repeat(70)

        val keys = listOf("$start one", "$start two").map {
            registry.keyOf(ToolCall("append", mapOf("note" to "Home", "text" to it)), context)
        }

        listOf("Home", "Home\nProjects/Trip to Lisbon").forEach {
            said(
                context,
                mapOf(
                    "notes" to it,
                    "property" to "status",
                    "value" to "done"
                )
            )
        }

        assertEquals(
            listOf<Any>(2, listOf(listOf("Home", "Projects/Trip to Lisbon"))),
            listOf(keys.distinct().size, context.work.changes.map { it.notes })
        )
    }

    @Test
    fun `a correction says it replaces the earlier change`() = runTest {
        val context = contextOf("set status to done on Home and my Lisbon trip")

        val answers = listOf("Home", "Home\nProjects/Trip to Lisbon").map {
            said(
                context,
                mapOf(
                    "notes" to it,
                    "property" to "status",
                    "value" to "done"
                )
            )
        }

        assertEquals(
            listOf(false, true),
            answers.map {
                REPLACED in it
            }
        )
    }

    @Test
    fun `a chart drawn again by its title replaces its first drawing, one chart kept`() = runTest {
        val context = contextOf("make a flowchart of the arepas recipe")

        val answers = listOf("Mix -> Rest -> Cook -> Serve", "Mix -> Rest -> Cook").map {
            said(
                context,
                mapOf("title" to "Arepas", "text" to it),
                ChangeTools.makeChart
            )
        }

        assertEquals(
            listOf<Any>(false, true, listOf("Mix -> Rest -> Cook")),
            listOf(
                "It replaces" in answers.first(),
                "It replaces" in answers.last(),
                context.work.changes.map {
                    it[ActionField.TEXT]
                }
            )
        )
    }

    private companion object {
        const val REPLACED = "It replaces the earlier set_property, Home, status, done."
    }
}
