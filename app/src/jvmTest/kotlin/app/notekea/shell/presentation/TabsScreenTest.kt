package app.notekea.shell.presentation

import androidx.compose.material3.Text
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceContent
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceStartActions
import app.notekea.shell.presentation.workspace.WorkspaceState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The editor's tabs on screen: a click selects a tab, its close button and the middle button close
 * it, its menu splits right, a click in a pane gives it the keyboard, and a tab dragged to the other pane, or to the
 * right edge of a single one, moves there.
 */
class TabsScreenTest {
    private val notes = listOf("Recipes/Arepas.md", "Welcome.md", "Ideas.md").map {
        RelativePath(it)
    }
    private val tree = notes.fold(VaultTree.EMPTY) { tree, path ->
        tree.withNote(
            NoteEntry(file(path.value), NoteMetadata.NONE)
        )
    }
    private val single = notes
        .fold(Workspace.EMPTY) { workspace, path -> workspace.open(path) }
    private val clock = SceneClock(10)

    @Test
    fun `a click selects a tab, its close and middle buttons close it, and its menu splits right`() {
        val intents = scene(single) { scene ->
            click(scene, WELCOME_TAB)
            click(scene, AREPAS_CLOSE)
            click(scene, IDEAS_TAB, PointerButton.Tertiary)
            click(scene, AREPAS_TAB, PointerButton.Secondary)
            click(scene, SPLIT_RIGHT)
        }

        assertEquals(
            listOf(
                WorkspaceIntent.OnTabSelect(0, 1),
                WorkspaceIntent.OnTabClose(0, 0),
                WorkspaceIntent.OnTabClose(0, 2),
                WorkspaceIntent.OnTabMove(
                    notes[0],
                    1,
                    0
                )
            ),
            intents.filterNot {
                it is WorkspaceIntent.OnPaneFocus
            }
        )
    }

    @Test
    fun `a click in the other pane gives it the keyboard, and a tab dragged there or to a single pane's edge moves`() {
        val split = scene(single.splitRight()) { scene ->
            click(scene, LEFT_PANE)
            drag(scene, AREPAS_TAB, RIGHT_PANE)
        }

        val edge = scene(single) { scene ->
            drag(scene, AREPAS_TAB, RIGHT_EDGE)
        }

        assertEquals(
            listOf(
                WorkspaceIntent.OnPaneFocus(0),
                WorkspaceIntent.OnTabMove(
                    notes[0],
                    1,
                    1
                )
            ) to listOf<WorkspaceIntent>(
                WorkspaceIntent.OnTabMove(
                    notes[0],
                    1,
                    0
                )
            ),
            split
                .filterNot {
                    it is WorkspaceIntent.OnTabSelect
                }.distinct() to
                edge.filter {
                    it is WorkspaceIntent.OnTabMove
                }
        )
    }

    @Test
    fun `a tab dragged along its own row takes the place where it is dropped`() {
        val intents = scene(single) { scene ->
            drag(scene, AREPAS_TAB, BEFORE_IDEAS)
        }

        assertEquals(
            listOf<WorkspaceIntent>(
                WorkspaceIntent.OnTabMove(
                    notes[0],
                    0,
                    1
                )
            ),
            intents.filter {
                it is WorkspaceIntent.OnTabMove
            }
        )
    }

    private fun scene(
        workspace: Workspace,
        actions: (ImageComposeScene) -> Unit
    ): List<WorkspaceIntent> {
        val intents = mutableListOf<WorkspaceIntent>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    WorkspaceContent(
                        WorkspaceState(workspace, tree = tree),
                        PreviewPlatformConventions.linux,
                        { intents += it },
                        WorkspaceStartActions(),
                        emptySet()
                    ) { _, path, _ -> Text(path.value) }
                }
            }.use { scene ->
                clock.settle(scene)
                actions(scene)
            }
        }

        return intents
    }

    private fun click(
        scene: ImageComposeScene,
        position: Offset,
        button: PointerButton = PointerButton.Primary
    ) {
        val pressed = PointerButtons(
            button == PointerButton.Primary,
            button == PointerButton.Secondary,
            button == PointerButton.Tertiary
        )

        scene.sendPointerEvent(PointerEventType.Move, position)

        scene.sendPointerEvent(
            PointerEventType.Press,
            position,
            buttons = pressed,
            button = button
        )

        clock.settle(scene)

        scene.sendPointerEvent(
            PointerEventType.Release,
            position,
            buttons = PointerButtons(),
            button = button
        )

        clock.settle(scene)
    }

    private fun drag(scene: ImageComposeScene, from: Offset, to: Offset) {
        val pressed = PointerButtons(true)

        scene.sendPointerEvent(PointerEventType.Move, from)

        scene.sendPointerEvent(
            PointerEventType.Press,
            from,
            buttons = pressed,
            button = PointerButton.Primary
        )

        (1..DRAG_STEPS).forEach { step ->
            val position = from + (to - from) * (step.toFloat() / DRAG_STEPS)

            scene.sendPointerEvent(
                PointerEventType.Move,
                position,
                buttons = pressed
            )

            clock.settle(scene)
        }

        scene.sendPointerEvent(
            PointerEventType.Release,
            to,
            buttons = PointerButtons(),
            button = PointerButton.Primary
        )

        // A tab let go on its row glides into its place before it moves there.
        repeat(GLIDE_SETTLES) { clock.settle(scene) }
    }

    companion object {
        private const val DRAG_STEPS = 10
        private const val GLIDE_SETTLES = 2
        private const val HEIGHT = 400
        private const val WIDTH = 900
        private val AREPAS_CLOSE = Offset(91f, 17f)
        private val AREPAS_TAB = Offset(40f, 17f)
        private val BEFORE_IDEAS = Offset(230f, 17f)
        private val IDEAS_TAB = Offset(268f, 17f)
        private val LEFT_PANE = Offset(200f, 200f)
        private val RIGHT_EDGE = Offset(820f, 200f)
        private val RIGHT_PANE = Offset(650f, 200f)
        private val SPLIT_RIGHT = Offset(85f, 145f)
        private val WELCOME_TAB = Offset(160f, 17f)
    }
}
