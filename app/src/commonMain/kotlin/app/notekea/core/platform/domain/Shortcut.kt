package app.notekea.core.platform.domain

/** Toolkit-independent; the presentation layer maps it. */
data class Shortcut(
    val key: ShortcutKey,
    val modifiers: Set<ShortcutModifier>
)
