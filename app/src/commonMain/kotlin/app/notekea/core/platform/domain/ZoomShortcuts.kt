package app.notekea.core.platform.domain

val PlatformConventions.zoomInShortcut: Shortcut
    get() = Shortcut(
        ShortcutKey.PLUS,
        setOf(primaryModifier),
        listOf(
            Shortcut(ShortcutKey.EQUALS, setOf(primaryModifier)),
            Shortcut(ShortcutKey.EQUALS, setOf(primaryModifier, ShortcutModifier.SHIFT)),
            Shortcut(ShortcutKey.NUMPAD_ADD, setOf(primaryModifier))
        )
    )

val PlatformConventions.zoomOutShortcut: Shortcut
    get() = withNumberPad(ShortcutKey.MINUS, ShortcutKey.NUMPAD_SUBTRACT)

val PlatformConventions.zoomResetShortcut: Shortcut
    get() = withNumberPad(ShortcutKey.DIGIT_0, ShortcutKey.NUMPAD_0)

val PlatformConventions.settingsShortcut: Shortcut
    get() = Shortcut(ShortcutKey.COMMA, setOf(primaryModifier))

private fun PlatformConventions.withNumberPad(key: ShortcutKey, onNumberPad: ShortcutKey): Shortcut = Shortcut(
    key,
    setOf(primaryModifier),
    listOf(Shortcut(onNumberPad, setOf(primaryModifier)))
)
