package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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
        val call = ToolCall("read", mapOf("note" to " Arepas "))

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
        val named = ToolCall("read", mapOf("note" to "arepas"))

        val byPath = ToolCall("read", mapOf("note" to "Recipes/Arepas.md"))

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

    @Test
    fun `a reason is a short text the grammar asks for before the rest of the call`() {
        val figures = FakeTool(
            "tally",
            "figures.",
            listOf(ToolArgument("why", isReason = true), ToolArgument("how"))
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
