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
import app.notekea.editor.presentation.sidepanel.OutlineSection
import app.notekea.editor.presentation.sidepanel.SidePanelActions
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
    private val clock = SceneClock(frames = 5)

    @Test
    fun `a folder card's menu is the tree's, without New note, and its actions name the card`() {
        val intents = mutableListOf<VaultTreeIntent>()
        var shown = emptyList<String>()

        scene(content = {
            val state = TreePreviewData.state()

            FolderGrid(
                folder = RelativePath(value = FOLDER),
                fileCount = 1,
                cards = listOf(
                    FolderCard(path = CARD, kind = FolderCard.Kind.NOTE)
                ),
                covers = emptyMap(),
                onOpen = {},
                onCoverNeeded = { _, _ -> },
                cardMenu = { card, content ->
                    EntryMenuArea(
                        row = card.asTreeRow(),
                        state = { state },
                        onIntent = { intents += it },
                        content = content
                    )
                }
            )
        }) { scene ->
            scene.rightClickText(text = CARD.nameWithoutExtension) { clock.settle(scene = scene) }
            shown = scene.texts()
            scene.clickText(text = "Rename") { clock.settle(scene = scene) }
        }

        assertEquals(
            expected = listOf<VaultTreeIntent>(VaultTreeIntent.OnRenameRequest(path = CARD)),
            actual = intents
        )

        assertTrue(
            actual = "Delete note" in shown && "New note" !in shown,
            message = shown.toString()
        )
    }

    @Test
    fun `a note's menu opens its graph, and several chosen offer only their deletion`() {
        val opened = mutableListOf<RelativePath>()
        val intents = mutableListOf<VaultTreeIntent>()
        var several = emptyList<String>()

        scene(content = {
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
                        row = note,
                        state = { state },
                        onIntent = {}
                    ) { Text(text = ONE) }

                    EntryMenuArea(
                        row = note,
                        state = {
                            state.copy(selectedPath = note.path, marked = setOf(other.path))
                        },
                        onIntent = { intents += it }
                    ) { Text(text = TWO) }
                }
            }
        }) { scene ->
            scene.rightClickText(text = ONE) { clock.settle(scene = scene) }

            scene.clickText(text = "Open graph") {
                repeat(times = MENU_CLOSE_SETTLES) { clock.settle(scene = scene) }
            }

            scene.rightClickText(text = TWO) { clock.settle(scene = scene) }
            several = scene.texts()
        }

        assertEquals(expected = 1, actual = opened.size)

        assertTrue(
            actual = "Delete 2 items" in several &&
                "Rename" !in several &&
                "Open graph" !in several,
            message = several.toString()
        )
    }

    @Test
    fun `an outline heading's menu goes to it`() {
        val chosen = mutableListOf<Int>()

        scene(content = {
            OutlineSection(
                outline = OutlineFinder().headings(text = "# First\n\n## Second\n"),
                current = { 0 },
                focusRequester = remember { FocusRequester() },
                actions = SidePanelActions(
                    onHeadingClick = { chosen += it },
                    onModeSelect = {},
                    onSectionToggle = {},
                    onHide = {},
                    onLeave = {}
                )
            )
        }) { scene ->
            scene.rightClickText(text = "Second") { clock.settle(scene = scene) }
            scene.clickText(text = "Go to heading") { clock.settle(scene = scene) }
        }

        assertEquals(expected = listOf(1), actual = chosen)
    }

    @Test
    fun `a recent vault's menu opens or removes it, and one whose folder is gone offers Locate`() {
        val sent = mutableListOf<String>()
        var locate = emptyList<String>()

        scene(content = { RecentRow(isMissing = false, sent = sent) }) { scene ->
            scene.rightClickText(text = VAULT) { clock.settle(scene = scene) }

            scene.clickText(text = "Remove") {
                repeat(times = MENU_CLOSE_SETTLES) { clock.settle(scene = scene) }
            }

            scene.rightClickText(text = VAULT) { clock.settle(scene = scene) }
            scene.clickText(text = "Open vault") { clock.settle(scene = scene) }
        }

        scene(content = { RecentRow(isMissing = true, sent = mutableListOf()) }) { scene ->
            scene.rightClickText(text = VAULT) { clock.settle(scene = scene) }
            locate = scene.texts()
        }

        assertEquals(
            expected = listOf("remove", "open"),
            actual = sent
        )

        assertTrue(
            actual = locate.count { it == "Locate…" } == 2,
            message = locate.toString()
        )
    }

    @Composable
    private fun RecentRow(isMissing: Boolean, sent: MutableList<String>) {
        RecentVaultRow(
            recentVault = RecentVaultStatus(
                vault = Vault.fromPath(path = "/home/ana/$VAULT"),
                lastOpened = ElapsedTime.JustNow,
                isMissing = isMissing
            ),
            platformConventions = PreviewPlatformConventions.linux,
            onOpen = { sent += "open" },
            onLocate = { sent += "locate" },
            onRemove = { sent += "remove" }
        )
    }

    private fun scene(content: @Composable () -> Unit, drive: (ImageComposeScene) -> Unit) {
        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    Box(modifier = Modifier.fillMaxSize()) { content() }
                }
            }.use { scene ->
                clock.settle(scene = scene)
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
        private val CARD = RelativePath(value = "Recipes/Arepas.md")
    }
}
