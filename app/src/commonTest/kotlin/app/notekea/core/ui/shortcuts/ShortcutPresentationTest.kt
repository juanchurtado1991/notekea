package app.notekea.core.ui.shortcuts

import androidx.compose.ui.input.key.Key
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.platform.domain.zoomInShortcut
import app.notekea.core.platform.domain.zoomOutShortcut
import app.notekea.core.platform.domain.zoomResetShortcut
import kotlin.test.Test
import kotlin.test.assertEquals

class ShortcutPresentationTest {
    private val everyModifier = Shortcut(ShortcutKey.O, ShortcutModifier.entries.toSet())

    @Test
    fun `labels follow each platform's notation and modifier order`() {
        assertEquals(
            listOf("⌃⌥⇧⌘O", "Ctrl+Alt+Shift+Win+O", "Ctrl+Alt+Shift+Win+O"),
            listOf(
                OperatingSystem.MACOS,
                OperatingSystem.LINUX,
                OperatingSystem.WINDOWS
            ).map { everyModifier.label(it) }
        )
    }

    @Test
    fun `keys are listed one by one for keycaps, in the platform's order`() {
        assertEquals(
            listOf(listOf("⌃", "⌥", "⇧", "⌘", "O"), listOf("Ctrl", "Alt", "Shift", "Win", "O")),
            listOf(OperatingSystem.MACOS, OperatingSystem.WINDOWS).map {
                everyModifier.keys(it)
            }
        )
    }

    @Test
    fun `toggling a task reads as each platform writes it`() {
        assertEquals(
            listOf("⌘↩", "Ctrl+Enter"),
            listOf(
                Shortcut(key = ShortcutKey.ENTER, modifiers = setOf(ShortcutModifier.COMMAND))
                    .label(OperatingSystem.MACOS),
                Shortcut(key = ShortcutKey.ENTER, modifiers = setOf(ShortcutModifier.CONTROL))
                    .label(OperatingSystem.WINDOWS)
            )
        )
    }

    @Test
    fun `search in all notes reads as each platform writes it`() {
        val search = { modifier: ShortcutModifier ->
            Shortcut(ShortcutKey.F, setOf(modifier, ShortcutModifier.SHIFT))
        }

        assertEquals(
            listOf("⇧⌘F", "Ctrl+Shift+F"),
            listOf(
                search(ShortcutModifier.COMMAND).label(OperatingSystem.MACOS),
                search(ShortcutModifier.CONTROL).label(OperatingSystem.LINUX)
            )
        )
    }

    @Test
    fun `named keys use symbols on macOS and words elsewhere`() {
        val shortcuts = listOf(
            Shortcut(ShortcutKey.ENTER, emptySet()),
            Shortcut(ShortcutKey.BACKSPACE, setOf(ShortcutModifier.COMMAND)),
            Shortcut(ShortcutKey.DELETE, emptySet()),
            Shortcut(ShortcutKey.BACKSLASH, setOf(ShortcutModifier.COMMAND)),
            Shortcut(ShortcutKey.F2, emptySet())
        )

        assertEquals(listOf("↩", "⌘⌫", "⌦", "⌘\\", "F2"), shortcuts.map { it.label(OperatingSystem.MACOS) })

        assertEquals(
            listOf("Enter", "Win+Backspace", "Delete", "Win+\\", "F2"),
            shortcuts.map { it.label(OperatingSystem.WINDOWS) }
        )
    }

    @Test
    fun `the zoom answers to the keys that zoom on US, Spanish, German and French keyboards and on the number pad`() {
        val control = setOf(ShortcutModifier.CONTROL)
        val conventions = PreviewPlatformConventions.linux

        val zoomsIn = listOf(
            Key.Plus to control,
            Key.Equals to control,
            Key.Equals to control + ShortcutModifier.SHIFT,
            Key.NumPadAdd to control,
            Key.Equals to emptySet()
        ).map { (key, modifiers) -> conventions.zoomInShortcut.matches(key, modifiers) }

        val others = listOf(
            conventions.zoomOutShortcut.matches(Key.NumPadSubtract, control),
            conventions.zoomResetShortcut.matches(Key.NumPad0, control)
        )

        assertEquals(listOf(true, true, true, true, false), zoomsIn)
        assertEquals(listOf(true, true), others)
        assertEquals("Ctrl++", conventions.zoomInShortcut.label(OperatingSystem.LINUX))
    }

    @Test
    fun `tree and editor shortcut keys match their compose keys`() {
        val pressed = listOf(
            Key.Backslash,
            Key.Backspace,
            Key.Delete,
            Key.Enter,
            Key.F2,
            Key.N,
            Key.S,
            Key.F,
            Key.E,
            Key.P
        )

        val keys = listOf(
            ShortcutKey.BACKSLASH,
            ShortcutKey.BACKSPACE,
            ShortcutKey.DELETE,
            ShortcutKey.ENTER,
            ShortcutKey.F2,
            ShortcutKey.N,
            ShortcutKey.S,
            ShortcutKey.F,
            ShortcutKey.E,
            ShortcutKey.P
        )

        assertEquals(
            List(keys.size) { true },
            keys.zip(pressed).map { (key, composeKey) ->
                Shortcut(key = key, modifiers = emptySet()).matches(composeKey, emptySet())
            }
        )
    }

    @Test
    fun `a shortcut matches only its key with exactly its modifiers`() {
        val openFolder = Shortcut(ShortcutKey.O, setOf(ShortcutModifier.CONTROL))

        val control = setOf(ShortcutModifier.CONTROL)

        assertEquals(
            listOf(true, false, false, false),
            listOf(
                openFolder.matches(Key.O, control),
                openFolder.matches(Key.Q, control),
                openFolder.matches(Key.O, emptySet()),
                openFolder.matches(Key.O, control + ShortcutModifier.SHIFT)
            )
        )

        assertEquals(
            listOf(true, true),
            listOf(
                Shortcut(key = ShortcutKey.F4, modifiers = setOf(ShortcutModifier.ALT)).matches(
                    Key.F4,
                    setOf(ShortcutModifier.ALT)
                ),
                Shortcut(key = ShortcutKey.Q, modifiers = emptySet()).matches(Key.Q, emptySet())
            )
        )
    }
}
