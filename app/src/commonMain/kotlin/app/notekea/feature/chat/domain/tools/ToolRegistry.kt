package app.notekea.feature.chat.domain.tools

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.VaultNames

class ToolRegistry(val tools: List<ChatTool>) {
    private val byName = tools.associateBy { it.name }

    operator fun get(name: String): ChatTool? = byName[name]

    suspend fun keyOf(call: ToolCall, context: ToolContext): String {
        val tool = byName[call.name]

        val told = (tool as? DistinctCalls)?.sameAs(call, context) ?: tool?.targetOf(call, context)

        return "${call.name}:${told.orEmpty()}".lowercase()
    }

    fun ends(): ToolRegistry = ToolRegistry(tools.filter { it.effect == ToolEffect.ENDS })

    fun ending(): ToolRegistry = ToolRegistry(tools.filter { it.effect != ToolEffect.READS })

    fun without(name: String): ToolRegistry = ToolRegistry(tools.filter { it.name != name })

    fun without(names: Collection<String>): ToolRegistry = ToolRegistry(
        tools.filter {
            it.name !in names
        }
    )

    fun only(name: String): ToolRegistry? = byName[name]?.let { ToolRegistry(listOf(it)) }

    fun described(): String = tools.joinToString("\n") { tool ->
        val arguments = tool.arguments.joinToString { it.name }
        "- ${tool.name}${if (arguments.isEmpty()) "" else " ($arguments)"}: ${tool.description}"
    } + openNoteDescribed()

    private fun openNoteDescribed(): String {
        val takesNotes = tools.any { tool -> tool.arguments.any { it.name in NOTE_ARGUMENTS } }
        return if (takesNotes) "\n\nThe open note is named \"${VaultNames.OPEN_NOTE}\" in a call." else ""
    }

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
        const val NAMED = "tool"

        const val MOST_ITEMS = 12

        private val NOTE_ARGUMENTS = setOf(ActionField.NOTE.written, ActionField.NOTES.written)
        private const val TEXT = "{\"type\":\"string\"}"
        private const val REASON = "{\"type\":\"string\",\"maxLength\":240}"
        private const val VALUE = "{\"anyOf\":[{\"type\":\"string\"},{\"type\":\"number\"},{\"type\":\"boolean\"}]}"
        private const val LIST = "{\"type\":\"array\",\"maxItems\":$MOST_ITEMS,\"items\":{\"type\":\"string\"}}"
    }
}
