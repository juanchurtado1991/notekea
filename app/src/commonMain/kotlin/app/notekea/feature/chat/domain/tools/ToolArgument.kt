package app.notekea.feature.chat.domain.tools

data class ToolArgument(
    val name: String,
    val isRequired: Boolean = true,
    val isList: Boolean = false,
    val isValue: Boolean = false,
    val isReason: Boolean = false,
    val options: List<String> = emptyList()
)
