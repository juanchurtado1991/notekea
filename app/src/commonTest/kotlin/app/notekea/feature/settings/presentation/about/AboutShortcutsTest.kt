package app.notekea.feature.settings.presentation.about

import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.platform.domain.ResolvePlatformConventionsUseCase
import app.notekea.core.platform.domain.ShortcutKey
import kotlin.test.Test
import kotlin.test.assertEquals

class AboutShortcutsTest {
    private val groups = AboutShortcuts.groups(PreviewPlatformConventions.linux)

    @Test
    fun `About lists notes, writing and the workspace, opening a note first, and no shortcut twice`() {
        val shortcuts = groups.flatMap { group ->
            group.shortcuts.map { it.shortcut }
        }

        assertEquals(
            Triple(
                listOf(12, 8, 14),
                PreviewPlatformConventions.linux.quickSwitcherShortcut,
                shortcuts.size
            ),
            Triple(
                groups.map { it.shortcuts.size },
                groups
                    .first()
                    .shortcuts
                    .first()
                    .shortcut,
                shortcuts.distinct().size
            )
        )
    }

    @Test
    fun `no key does two things on any system, and what is shown is on every keyboard`() {
        val shown = mutableSetOf<ShortcutKey>()

        val repeated = SYSTEMS.associateWith { name ->
            val conventions = ResolvePlatformConventionsUseCase(FakeSystemEnvironment(name, HOME, emptyMap()))()

            val shortcuts = AboutShortcuts
                .groups(conventions)
                .flatMap { group -> group.shortcuts.map { it.shortcut } } + conventions.goToTabShortcuts

            shown += shortcuts.map { it.key }

            (shortcuts + shortcuts.flatMap { it.alternates })
                .groupBy { it.key to it.modifiers }
                .filterValues { it.size > 1 }
                .keys
        }

        assertEquals(SYSTEMS.associateWith { emptySet() }, repeated)
        assertEquals(emptySet(), shown intersect setOf(ShortcutKey.BACKSLASH, ShortcutKey.EQUALS))
    }

    private companion object {
        const val HOME = "/home/ana"
        val SYSTEMS = listOf("Linux", "Mac OS X", "Windows 11")
    }
}
