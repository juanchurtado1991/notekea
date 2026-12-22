package app.notekea.tree.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.domain.time.ElapsedTime
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.platform.LocalGraphOpener
import app.notekea.core.presentation.rightClickText
import app.notekea.core.presentation.texts
import app.notekea.editor.presentation.outline.OutlineList
import app.notekea.shell.presentation.tabs.FolderGrid
import app.notekea.tree.domain.FolderCard
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.vault.domain.RecentVaultStatus
import app.notekea.vault.domain.Vault
import app.notekea.vault.presentation.welcome.RecentVaultRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What a right click offers beyond the tree: a folder grid's card the tree's own menu, an outline heading Go to
 * heading, and a recent vault Open and Remove.
 */
class EntryMenusScreenTest {
    private val clock = SceneClock(5)

    @Test
    fun `a folder card's menu is the tree's, without New note, and its actions name the card`() {
        val intents = mutableListOf<VaultTreeIntent>()
        var shown = emptyList<String>()

        scene({
            val state = TreePreviewData.state()

            FolderGrid(
                RelativePath(FOLDER),
                1,
                listOf(
                    FolderCard(CARD, FolderCard.Kind.NOTE)
                ),
                emptyMap(),
                {},
                { _, _ -> },
                { card, content ->
                    EntryMenuArea(
                        card.asTreeRow(),
                        { state },
                        { intents += it },
                        content = content
                    )
                }
            )
        }) { scene ->
            scene.rightClickText(CARD.nameWithoutExtension) { clock.settle(scene) }
            shown = scene.texts()
            scene.clickText("Rename") { clock.settle(scene) }
        }

        assertEquals(
            listOf<VaultTreeIntent>(VaultTreeIntent.OnRenameRequest(CARD)),
            intents
        )

        assertTrue(
            "Delete note" in shown && "New note" !in shown,
            shown.toString()
        )
    }

    @Test
    fun `a note's menu opens its graph, and several chosen offer only their deletion`() {
        val opened = mutableListOf<RelativePath>()
        val intents = mutableListOf<VaultTreeIntent>()
        var several = emptyList<String>()

        scene({
            val state = TreePreviewData.state()

            val note = state.rows.first {
                it is TreeRow.Note
            }

            val other = state.rows.last {
                it is TreeRow.Note && it != note
            }

            CompositionLocalProvider(LocalGraphOpener provides { opened += it }) {
                Column {
                    EntryMenuArea(
                        note,
                        { state },
                        {}
                    ) { Text(ONE) }

                    EntryMenuArea(
                        note,
                        {
                            state.copy(selectedPath = note.path, marked = setOf(other.path))
                        },
                        { intents += it }
                    ) { Text(TWO) }
                }
            }
        }) { scene ->
            scene.rightClickText(ONE) { clock.settle(scene) }

            scene.clickText("Open graph") {
                repeat(MENU_CLOSE_SETTLES) { clock.settle(scene) }
            }

            scene.rightClickText(TWO) { clock.settle(scene) }
            several = scene.texts()
        }

        assertEquals(1, opened.size)

        assertTrue(
            "Delete 2 items" in several &&
                "Rename" !in several &&
                "Open graph" !in several,
            several.toString()
        )
    }

    @Test
    fun `an outline heading's menu goes to it`() {
        val chosen = mutableListOf<Int>()

        scene({
            OutlineList(
                OutlineFinder().headings("# First\n\n## Second\n"),
                { 0 },
                remember { FocusRequester() },
                { chosen += it },
                {}
            )
        }) { scene ->
            scene.rightClickText("Second") { clock.settle(scene) }
            scene.clickText("Go to heading") { clock.settle(scene) }
        }

        assertEquals(listOf(1), chosen)
    }

    @Test
    fun `a recent vault's menu opens or removes it, and one whose folder is gone offers Locate`() {
        val sent = mutableListOf<String>()
        var locate = emptyList<String>()

        scene({ RecentRow(false, sent) }) { scene ->
            scene.rightClickText(VAULT) { clock.settle(scene) }

            scene.clickText("Remove") {
                repeat(MENU_CLOSE_SETTLES) { clock.settle(scene) }
            }

            scene.rightClickText(VAULT) { clock.settle(scene) }
            scene.clickText("Open vault") { clock.settle(scene) }
        }

        scene({ RecentRow(true, mutableListOf()) }) { scene ->
            scene.rightClickText(VAULT) { clock.settle(scene) }
            locate = scene.texts()
        }

        assertEquals(
            listOf("remove", "open"),
            sent
        )

        assertTrue(
            locate.count { it == "Locate…" } == 2,
            locate.toString()
        )
    }

    @Composable
    private fun RecentRow(isMissing: Boolean, sent: MutableList<String>) {
        RecentVaultRow(
            RecentVaultStatus(
                Vault.fromPath("/home/ana/$VAULT"),
                ElapsedTime.JustNow,
                isMissing
            ),
            PreviewPlatformConventions.linux,
            { sent += "open" },
            { sent += "locate" },
            { sent += "remove" }
        )
    }

    private fun scene(content: @Composable () -> Unit, drive: (ImageComposeScene) -> Unit) {
        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }.use { scene ->
                clock.settle(scene)
                drive(scene)
            }
        }
    }

    companion object {
        private const val FOLDER = "Recipes"
        private const val HEIGHT = 700
        private const val MENU_CLOSE_SETTLES = 10
        private const val ONE = "One note"
        private const val TWO = "Two notes"
        private const val VAULT = "Notes"
        private const val WIDTH = 800
        private val CARD = RelativePath("Recipes/Arepas.md")
    }
}
