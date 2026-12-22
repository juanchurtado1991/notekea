package app.notekea.core.domain.markdown

/**
 * The callout types of Obsidian and the names that mean the same ([aliases]), as written after `[!`. [of] reads a
 * written type, ignoring letter case; an unknown type is a [NOTE], so it never shows as broken text.
 */
enum class CalloutKind(val aliases: List<String>) {
    NOTE(emptyList()),
    ABSTRACT(listOf("summary", "tldr")),
    INFO(emptyList()),
    TODO(emptyList()),
    TIP(listOf("hint", "important")),
    SUCCESS(listOf("check", "done")),
    QUESTION(listOf("help", "faq")),
    WARNING(listOf("caution", "attention")),
    FAILURE(listOf("fail", "missing")),
    DANGER(listOf("error")),
    BUG(emptyList()),
    EXAMPLE(emptyList()),
    QUOTE(listOf("cite"));

    companion object {
        fun of(type: String): CalloutKind {
            val written = type.lowercase()

            return entries.firstOrNull {
                it.name.lowercase() == written || written in it.aliases
            } ?: NOTE
        }
    }
}
