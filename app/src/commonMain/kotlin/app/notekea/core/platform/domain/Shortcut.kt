package app.notekea.core.platform.domain

/** The [alternates] do the same, for other keyboards, and are never shown. */
data class Shortcut(
    val key: ShortcutKey,
    val modifiers: Set<ShortcutModifier>,
    val alternates: List<Shortcut> = emptyList()
)
