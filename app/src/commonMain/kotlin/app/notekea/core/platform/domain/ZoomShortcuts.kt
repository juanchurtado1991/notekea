package app.notekea.core.platform.domain

/*
 * The app's zoom shortcuts, the same on every system with its primary modifier, as browsers and
 * editors have them: `Mod+=` larger, `Mod+-` smaller, `Mod+0` back to the system's size.
 */

val PlatformConventions.zoomInShortcut: Shortcut
    get() = Shortcut(ShortcutKey.EQUALS, setOf(primaryModifier))

val PlatformConventions.zoomOutShortcut: Shortcut
    get() = Shortcut(ShortcutKey.MINUS, setOf(primaryModifier))

val PlatformConventions.zoomResetShortcut: Shortcut
    get() = Shortcut(ShortcutKey.DIGIT_0, setOf(primaryModifier))

/** `Mod+,` opens Settings, as macOS's apps do (5.2), the same on every system with its primary modifier. */
val PlatformConventions.settingsShortcut: Shortcut
    get() = Shortcut(ShortcutKey.COMMA, setOf(primaryModifier))
