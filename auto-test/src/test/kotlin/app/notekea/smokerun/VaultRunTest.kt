package app.notekea.smokerun

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Automated smoke runs of the vault: opening it and coming back to it from the
 * recent vaults, leaving it right after typing, its tree, tabs and bookmarks, on a copy of the Sample Vault.
 */
@OptIn(ExperimentalTestApi::class)
class VaultRunTest {
    @Test
    fun `a vault opens, is left for the welcome screen and opens again from Recent`() = smokeRun(
        "vault"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)
        leaveVault()
        waitForText(RECENT)
        onNode(hasText(SAMPLE_VAULT)).performClick()
        waitForText(HOME)
    }

    @Test
    fun `leaving the vault right after typing keeps what was typed in the file`() = smokeRun(
        "vault-leave"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)

        openNote(PANCAKES, PANCAKES_TEXT)

        editor(textPart = PANCAKES_TEXT).performTextInputSelection(TextRange(0))
        editor(textPart = PANCAKES_TEXT).performTextInput(TYPED)
        leaveVault()
        waitForText(RECENT)

        // Checked at once, not after the autosave's pause: leaving the vault clears its editors, so it saves first.
        assertTrue(
            File(
                app.vaultPath(SAMPLE_VAULT),
                PANCAKES_FILE
            ).readText().contains(TYPED)
        )
    }

    @Test
    fun `a folder opens in the tree, and notes open in tabs that close`() = smokeRun(
        "tree-and-tabs"
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)

        onNode(hasText(RECIPES)).performClick()
        waitForText(PANCAKES)

        openNote(AREPAS, INGREDIENTS)

        openNote(PANCAKES, PANCAKES_TEXT)

        val before = onAllNodes(
            hasContentDescription(CLOSE_TAB)
        ).fetchSemanticsNodes().size

        pressShortcut(Key.W)
        waitForIdle()

        val after = onAllNodes(
            hasContentDescription(CLOSE_TAB)
        ).fetchSemanticsNodes().size

        assertEquals(
            before - 1,
            after
        )
    }

    @Test
    fun `the open note is bookmarked with its shortcut`() = smokeRun("bookmarks") { app ->
        openVault(app, SAMPLE_VAULT, HOME)
        openNote(PANCAKES, PANCAKES_TEXT)
        pressShortcut(Key.B, true)
        waitForText(BOOKMARKS)
    }

    companion object {
        private const val AREPAS = "Arepas"
        private const val BOOKMARKS = "Bookmarks"
        private const val CLOSE_TAB = "Close tab"
        private const val HOME = "Home"
        private const val INGREDIENTS = "Ingredients"
        private const val PANCAKES = "Pancakes"
        private const val PANCAKES_FILE = "Recipes/Pancakes.md"
        private const val PANCAKES_TEXT = "Rest the batter"
        private const val RECENT = "Recent"
        private const val RECIPES = "Recipes"
        private const val SWITCH_VAULT = "Open another vault"
        private const val TYPED = "Typed before leaving. "
    }
}
