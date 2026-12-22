package app.notekea.core.platform.domain

val PlatformConventions.graphShortcut: Shortcut
    get() = Shortcut(ShortcutKey.G, setOf(primaryModifier))
