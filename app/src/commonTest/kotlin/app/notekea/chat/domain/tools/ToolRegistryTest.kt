package app.notekea.chat.domain.tools

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * What the model is told of a turn's tools and the grammar that holds its call come from the tools themselves, so a new
 * tool is one class.
 */
class ToolRegistryTest {
    private val read = FakeTool(
        "read",
        "a note's name; you get its text.",
        listOf(ToolArgument("note"))
    )

    private val write = FakeTool(
        "write_note",
        "a new note written from others.",
        listOf(
            ToolArgument("title"),
            ToolArgument("folder", false),
            ToolArgument("notes", isList = true)
        ),
        ToolEffect.PROPOSES
    )

    private val tasks = FakeTool("tasks", "the open tasks.")

    private val registry = ToolRegistry(listOf(read, write, tasks))

    private val context = ToolContext(
        VAULT,
        listOf(entry("Recipes/Arepas.md")),
        TurnTask("read the arepas"),
        null
    )

    @Test
    fun `the prompt lists each tool with its arguments and what it does`() {
        assertEquals(
            "- read (note): a note's name; you get its text.\n" +
                "- write_note (title, folder, notes): a new note written from others.\n" +
                "- tasks: the open tasks.\n\n" +
                "The open note is named \"this note\" in a call.",
            registry.described()
        )
    }

    // The suite of 2026-12-27: `list` with the tag "none" gave the notes with no tag as what the vault holds.
    @Test
    fun `an argument that can be left out and is written none is not given, one the tool needs is`() {
        val calls = listOf(
            ToolCall("write_note", mapOf("title" to "None", "folder" to " None ", "notes" to "Arepas")),
            ToolCall("write_note", mapOf("title" to "Soup", "folder" to "Nonesuch", "notes" to "none")),
            ToolCall("unknown", mapOf("folder" to "none"))
        )

        assertEquals(
            listOf(
                calls[0].copy(arguments = mapOf("title" to "None", "notes" to "Arepas")),
                calls[1],
                calls[2]
            ),
            calls.map { registry.given(it, contextOf("Recipes/Arepas.md")) }
        )
    }

    @Test
    fun `none is given where the vault has a folder called so`() {
        val call = ToolCall("write_note", mapOf("title" to "Soup", "folder" to "none", "notes" to "Arepas"))
        assertEquals(call, registry.given(call, contextOf("None/Arepas.md")))
    }

    private fun contextOf(path: String) = ToolContext(VAULT, listOf(entry(path)), TurnTask("a soup"), null)

    @Test
    fun `the grammar names the tool first and admits only that tool's arguments`() {
        val text = "{\"type\":\"string\"}"
        val list = "{\"type\":\"array\",\"maxItems\":12,\"items\":{\"type\":\"string\"}}"

        assertEquals(
            "{\"anyOf\":[" +
                "{\"type\":\"object\",\"properties\":{\"tool\":{\"const\":\"read\"},\"note\":$text}," +
                "\"required\":[\"tool\",\"note\"],\"additionalProperties\":false}," +
                "{\"type\":\"object\",\"properties\":{\"tool\":{\"const\":\"write_note\"},\"title\":$text," +
                "\"folder\":$text,\"notes\":$list},\"required\":[\"tool\",\"title\",\"notes\"]," +
                "\"additionalProperties\":false}," +
                "{\"type\":\"object\",\"properties\":{\"tool\":{\"const\":\"tasks\"}}," +
                "\"required\":[\"tool\"],\"additionalProperties\":false}]}",
            registry.schema()
        )
    }

    @Test
    fun `a tool is found by its name, and a name no tool has by none`() = runTest {
        val call = ToolCall(
            "read",
            mapOf("note" to " Arepas ")
        )

        assertEquals(
            listOf<Any?>("read Arepas", null, "Arepas"),
            listOf<Any?>(
                registry["read"]?.run(call, context)?.forModel,
                registry["delete_everything"],
                call.text("note")
            )
        )
    }

    @Test
    fun `a call made twice is told by its tool and what it acts on, however it is written`() = runTest {
        val named = ToolCall(
            "read",
            mapOf("note" to "arepas")
        )

        val byPath = ToolCall(
            "read",
            mapOf("note" to "Recipes/Arepas.md")
        )

        assertEquals(
            listOf("read:recipes/arepas", "read:recipes/arepas", "tasks:"),
            listOf(
                registry.keyOf(named, context),
                registry.keyOf(byPath, context),
                registry.keyOf(ToolCall("tasks"), context)
            )
        )
    }

    @Test
    fun `what a turn read is kept apart from what held no text, and blind only when nothing held any`() {
        val reads = TurnReads()
        reads.addEmpty("Scan")
        val blind = reads.blind
        reads.add(RelativePath("Recipes/Arepas.md"))
        reads.add(RelativePath("Recipes/Arepas.md"))

        assertEquals(
            listOf<Any>(
                listOf("Scan"),
                listOf("Recipes/Arepas.md"),
                emptyList<String>()
            ),
            listOf<Any>(blind, reads.read.map { it.value }, reads.blind)
        )
    }

    // Dev, 2026-11-24: a reason before each call halved the figures worked out wrong, and brought questions back; kept
    // to the tools that work a figure out, it is written after the tool and before its figures.
    @Test
    fun `a reason is a short text the grammar asks for before the rest of the call`() {
        val figures = FakeTool(
            "tally",
            "figures.",
            listOf(
                ToolArgument("why", isReason = true),
                ToolArgument("how")
            )
        )

        val reason = "{\"type\":\"string\",\"maxLength\":240}"

        assertEquals(
            "{\"anyOf\":[{\"type\":\"object\",\"properties\":{\"tool\":{\"const\":\"tally\"}," +
                "\"why\":$reason,\"how\":{\"type\":\"string\"}},\"required\":[\"tool\",\"why\",\"how\"]," +
                "\"additionalProperties\":false}]}",
            ToolRegistry(listOf(figures)).schema()
        )
    }
}
