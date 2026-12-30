package com.testbuddy

import androidx.compose.ui.input.key.Key

public class Shortcut internal constructor(private val modifiers: List<ShortcutModifier>, internal val key: Key) {
    internal fun modifierKeysOn(system: HostSystem): List<Key> = modifiers.map {
        it.keyOn(system)
    }

    override fun toString(): String = (
        modifiers.map { it.toString() } + key.toString()
    ).joinToString("+")

    internal fun describe(system: HostSystem): String {
        val names = modifiers.map { modifier ->
            when (modifier) {
                ShortcutModifier.Mod -> if (system == HostSystem.MACOS) "Cmd" else "Ctrl"
                else -> modifier.toString()
            }
        }

        return (names + keyName(key)).joinToString("+")
    }
}

internal fun keyName(key: Key): String = key.toString().removePrefix("Key: ")
