package app.notekea.settings.presentation.about

import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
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
}
