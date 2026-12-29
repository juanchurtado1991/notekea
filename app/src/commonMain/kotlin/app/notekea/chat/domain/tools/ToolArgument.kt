package app.notekea.chat.domain.tools

/**
 * A tool argument; an [isValue] one may also be a number or true/false, an [isReason] one a short sentence written
 * before the rest, and one with [options] is one of them. In one that [isNoneSaid] the word "none" means something, and
 * its tool reads it.
 */
data class ToolArgument(
    val name: String,
    val isRequired: Boolean = true,
    val isList: Boolean = false,
    val isValue: Boolean = false,
    val isReason: Boolean = false,
    val isNoneSaid: Boolean = false,
    val options: List<String> = emptyList()
)
