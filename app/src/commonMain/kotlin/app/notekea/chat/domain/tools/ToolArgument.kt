package app.notekea.chat.domain.tools

/**
 * A tool argument; an [isValue] one may also be a number or true/false, an [isReason] one a short sentence written
 * before the rest, an [isDay] one a day's code, an [isFlag] one true or false, and one with [options] is one of them.
 */
data class ToolArgument(
    val name: String,
    val isRequired: Boolean = true,
    val isList: Boolean = false,
    val isValue: Boolean = false,
    val isReason: Boolean = false,
    val isDay: Boolean = false,
    val isFlag: Boolean = false,
    val options: List<String> = emptyList()
)
