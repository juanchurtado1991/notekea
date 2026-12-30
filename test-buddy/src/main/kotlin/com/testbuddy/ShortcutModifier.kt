package com.testbuddy

import androidx.compose.ui.input.key.Key

/** `Mod` is Cmd on macOS and Ctrl elsewhere; `Ctrl` is Ctrl everywhere. */
public sealed class ShortcutModifier {
    public operator fun plus(key: Key): Shortcut = Shortcut(listOf(this), key)

    public operator fun plus(other: ShortcutModifier): Chord = Chord(listOf(this, other))

    internal abstract fun keyOn(system: HostSystem): Key

    public data object Mod : ShortcutModifier() {
        override fun keyOn(system: HostSystem): Key = if (system == HostSystem.MACOS) {
            Key.MetaLeft
        } else {
            Key.CtrlLeft
        }
    }

    public data object Shift : ShortcutModifier() {
        override fun keyOn(system: HostSystem): Key = Key.ShiftLeft
    }

    public data object Alt : ShortcutModifier() {
        override fun keyOn(system: HostSystem): Key = Key.AltLeft
    }

    public data object Ctrl : ShortcutModifier() {
        override fun keyOn(system: HostSystem): Key = Key.CtrlLeft
    }
}
