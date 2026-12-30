package app.notekea.feature.chat.domain.tools

/** Errors are results too, written so the next call can correct them. */
data class ToolResult(
    val forModel: String,
    val isEmpty: Boolean = false,
    val isOnce: Boolean = false,
    val worked: String? = null,
    val notes: List<String> = emptyList(),
    val beside: String = "",
    val assumed: List<String> = emptyList()
) {
    val own: String get() = forModel.removeSuffix(beside)
}
