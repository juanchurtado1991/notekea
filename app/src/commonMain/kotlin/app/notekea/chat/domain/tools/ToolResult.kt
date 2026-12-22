package app.notekea.chat.domain.tools

/**
 * What a tool found, as the model reads it next ([forModel]); an error is a result too, written so the next call can
 * correct it.
 */
data class ToolResult(
    val forModel: String,
    val origin: ToolOrigin = ToolOrigin.VAULT
)
