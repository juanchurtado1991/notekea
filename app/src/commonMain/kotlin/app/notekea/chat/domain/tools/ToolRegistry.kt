package app.notekea.chat.domain.tools

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.NamedFolders
import app.notekea.chat.domain.actions.VaultNames

/** The tools one turn is given; their prompt text and call grammar are generated from the tools themselves. */
class ToolRegistry(val tools: List<ChatTool>) {
    private val byName = tools.associateBy { it.name }

    operator fun get(name: String): ChatTool? = byName[name]

    /**
     * What identifies a repeated call: the tool and its target, or what the tool says tells its calls apart
     * ([DistinctCalls]).
     */
    suspend fun keyOf(call: ToolCall, context: ToolContext): String {
        val tool = byName[call.name]

        val told = (tool as? DistinctCalls)?.sameAs(
            call,
            context
        ) ?: tool?.targetOf(call, context)

        return "${call.name}:${told.orEmpty()}".lowercase()
    }

    /**
     * [call] without the arguments it could leave out and gives as [NOT_GIVEN]: a model writes the word where there is
     * nothing to say, and a tag or a section of that name would be looked for. Kept when the vault has a tag or a
     * folder of that name.
     */
    fun given(call: ToolCall, context: ToolContext): ToolCall {
        val optional = byName[call.name]
            ?.arguments
            .orEmpty()
            .filterNot { it.isRequired || it.isNoneSaid }
            .map { it.name }

        return call.copy(
            arguments = call.arguments.filterNot { (name, value) ->
                name in optional && isNotGiven(value, context)
            }
        )
    }

    fun ends(): ToolRegistry = ToolRegistry(
        tools.filter { it.effect == ToolEffect.ENDS }
    )

    /** The tools that change or end, none that looks: what a call may be once the turn has looked enough. */
    fun ending(): ToolRegistry = ToolRegistry(
        tools.filter { it.effect != ToolEffect.READS }
    )

    /** These tools without the one named [name]: a call made again is not offered a third time. */
    fun without(name: String): ToolRegistry = ToolRegistry(
        tools.filter { it.name != name }
    )

    fun without(names: Collection<String>): ToolRegistry = ToolRegistry(
        tools.filter {
            it.name !in names
        }
    )

    /** The one tool named [name], when these have it: a call that may only be that one. */
    fun only(name: String): ToolRegistry? = byName[name]?.let { ToolRegistry(listOf(it)) }

    /**
     * The tools as the prompt lists them: a line each, its name, its arguments and what it does, then how the open note
     * is named when some take one.
     */
    fun described(): String = tools.joinToString("\n") { tool ->
        val arguments = tool.arguments.joinToString { it.name }
        "- ${tool.name}${if (arguments.isEmpty()) "" else " ($arguments)"}: ${tool.description}"
    } + openNoteDescribed()

    private fun openNoteDescribed(): String {
        val takesNotes = tools.any { tool -> tool.arguments.any { it.name in NOTE_ARGUMENTS } }
        return if (takesNotes) "\n\nThe open note is named \"${VaultNames.OPEN_NOTE}\" in a call." else ""
    }

    /** The JSON schema of one call: any of the tools, named in [NAMED], with its own arguments and no other. */
    fun schema(): String = tools.joinToString(
        ",",
        "{\"anyOf\":[",
        "]}"
    ) { schemaOf(it) }

    private fun schemaOf(tool: ChatTool): String {
        val named = "\"$NAMED\":{\"const\":\"${tool.name}\"}"

        val properties = tool.arguments.map {
            val type = when {
                it.options.isNotEmpty() -> it.options.joinToString(",", "{\"enum\":[", "]}") { name -> "\"$name\"" }
                it.isList -> LIST
                it.isValue -> VALUE
                it.isReason -> REASON
                else -> TEXT
            }

            "\"${it.name}\":$type"
        }

        val required = listOf(NAMED) + tool
            .arguments
            .filter { it.isRequired }
            .map { it.name }

        return "{\"type\":\"object\",\"properties\":{" +
            (listOf(named) + properties).joinToString(",") +
            "},\"required\":[" +
            required.joinToString(",") { "\"$it\"" } +
            "],\"additionalProperties\":false}"
    }

    companion object {
        /** The field of a call that names its tool, written first. */
        const val NAMED = "tool"

        /** The most items a call may list: the grammar lets it write no more. */
        const val MOST_ITEMS = 12

        /** The word a model writes where it has nothing to say. */
        const val NOT_GIVEN = "none"
        private val NOTE_ARGUMENTS = setOf(ActionField.NOTE.written, ActionField.NOTES.written)
        private const val TEXT = "{\"type\":\"string\"}"
        private const val REASON = "{\"type\":\"string\",\"maxLength\":240}"
        private const val VALUE = "{\"anyOf\":[{\"type\":\"string\"},{\"type\":\"number\"},{\"type\":\"boolean\"}]}"
        private const val LIST = "{\"type\":\"array\",\"maxItems\":$MOST_ITEMS,\"items\":{\"type\":\"string\"}}"

        /** Whether [value] is [NOT_GIVEN], and no tag or folder of the vault is called so. */
        fun isNotGiven(value: String, context: ToolContext): Boolean =
            value.trim().equals(NOT_GIVEN, true) &&
                context.notes.none { it.hasTag(NOT_GIVEN) } &&
                NamedFolders.holding(NOT_GIVEN, context.notes).isEmpty()
    }
}
