package app.notekea.feature.chat.domain.tools

data class ToolCall(val name: String, val arguments: Map<String, String> = emptyMap()) {
    fun text(name: String): String = arguments[name]?.trim().orEmpty()

    fun list(name: String): List<String> = arguments[name]
        .orEmpty()
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    companion object {
        fun of(fields: Map<String, String>): ToolCall? {
            val name = fields[ToolRegistry.NAMED]?.takeIf { it.isNotBlank() } ?: return null

            return ToolCall(name.trim(), fields - ToolRegistry.NAMED)
        }
    }
}
