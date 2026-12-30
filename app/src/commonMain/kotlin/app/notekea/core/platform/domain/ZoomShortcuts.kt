package app.notekea.core.platform.domain

val PlatformConventions.zoomInShortcut: Shortcut
    get() = Shortcut(ShortcutKey.EQUALS, setOf(primaryModifier))

val PlatformConventions.zoomOutShortcut: Shortcut
    get() = Shortcut(ShortcutKey.MINUS, setOf(primaryModifier))

val PlatformConventions.zoomResetShortcut: Shortcut
    get() = Shortcut(ShortcutKey.DIGIT_0, setOf(primaryModifier))

val PlatformConventions.settingsShortcut: Shortcut
    get() = Shortcut(ShortcutKey.COMMA, setOf(primaryModifier))
