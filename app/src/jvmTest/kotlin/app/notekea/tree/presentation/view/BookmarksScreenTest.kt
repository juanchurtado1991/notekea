package app.notekea.tree.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.view.EditorContent
import app.notekea.tree.domain.Bookmarks
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Bookmarks on screen: the section above the tree folds, a bookmark opens its entry, one dragged
 * down a row moves there, a gone one is removed with its ✕, and the star beside the note's title toggles its bookmark.
 */
class BookmarksScreenTest {
    private val base = TreePreviewData.state()
    private val missing = RelativePath("Old plan.md")
    private val clock = SceneClock()

    @Test
    fun `the section folds, a bookmark opens, moves when dragged and goes with its cross, and the star toggles`() {
        val treeIntents = mutableListOf<VaultTreeIntent>()
        val editorIntents = mutableListOf<EditorIntent>()

        UiThread.run {
            scene(treeIntents = treeIntents, editorIntents = editorIntents).use { scene ->
                clock.settle(scene)

                listOf(HEADER, FIRST_BOOKMARK, MISSING_REMOVE).forEach {
                    click(scene, it)
                }

                scene.clickDescription("Remove the bookmark") {
                    clock.settle(scene)
                }

                drag(scene, FIRST_BOOKMARK, SECOND_BOOKMARK)
            }
        }

        assertEquals(
            listOf<VaultTreeIntent>(
                BookmarkIntent.OnSectionToggle,
                BookmarkIntent.OnClick(base.rows[2].path),
                BookmarkIntent.OnRemove(missing),
                BookmarkIntent.OnMove(0, 1)
            ) to listOf<EditorIntent>(EditorIntent.OnBookmarkToggle),
            treeIntents.filterIsInstance<BookmarkIntent>() to
                editorIntents.filter { it == EditorIntent.OnBookmarkToggle }
        )
    }

    @Test
    fun `a bookmarked row's menu removes its bookmark with the whole label in view`() {
        // A longer label, "Remove from bookmarks", does not fit in the menu.
        val treeIntents = mutableListOf<VaultTreeIntent>()

        UiThread.run {
            scene(treeIntents = treeIntents, editorIntents = mutableListOf()).use { scene ->
                clock.settle(scene)

                scene.sendPointerEvent(PointerEventType.Move, IDEAS_ROW)

                clock.settle(scene)

                listOf(PointerEventType.Press, PointerEventType.Release).forEach { type ->
                    scene.sendPointerEvent(
                        type,
                        IDEAS_ROW,
                        buttons = PointerButtons(
                            isSecondaryPressed = type == PointerEventType.Press
                        ),
                        button = PointerButton.Secondary
                    )

                    clock.settle(scene)
                }

                click(scene, REMOVE_BOOKMARK_ITEM)
            }
        }

        assertEquals(
            listOf<VaultTreeIntent>(BookmarkIntent.OnToggle(base.rows[0].path)),
            treeIntents.filterIsInstance<BookmarkIntent>()
        )
    }

    private fun scene(
        treeIntents: MutableList<VaultTreeIntent>,
        editorIntents: MutableList<EditorIntent>
    ) = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
        NotekeaTheme(false) {
            VaultTreeContent(
                base.copy(
                    bookmarks = Bookmarks(
                        listOf(base.rows[2].path, base.rows[0].path, missing)
                    )
                ),
                TreePreviewData.VAULT_NAME,
                { treeIntents += it },
                SidebarRailActions()
            ) {
                EditorContent(
                    EditorState(RelativePath(NOTE)),
                    TextFieldState(BODY),
                    PreviewPlatformConventions.linux,
                    { editorIntents += it },
                    isBookmarked = true
                )
            }
        }
    }

    private fun click(scene: ImageComposeScene, position: Offset) {
        scene.sendPointerEvent(PointerEventType.Move, position)
        scene.sendPointerEvent(PointerEventType.Press, position)
        scene.sendPointerEvent(PointerEventType.Release, position)
        clock.settle(scene)
    }

    private fun drag(scene: ImageComposeScene, from: Offset, to: Offset) {
        val pressed = PointerButtons(true)

        scene.sendPointerEvent(PointerEventType.Move, from)

        scene.sendPointerEvent(
            PointerEventType.Press,
            from,
            buttons = pressed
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
            buttons = PointerButtons()
        )

        clock.settle(scene)
    }

    companion object {
        private const val BODY = "Plant in March.\n"
        private const val DRAG_STEPS = 8
        private const val HEIGHT = 520
        private const val NOTE = "Projects/Garden/Tomato plan.md"
        private const val WIDTH = 1100
        private val FIRST_BOOKMARK = Offset(140f, 93f)
        private val HEADER = Offset(110f, 65f)
        private val IDEAS_ROW = Offset(110f, 217f)
        private val REMOVE_BOOKMARK_ITEM = Offset(220f, 189f)
        private val MISSING_REMOVE = Offset(354f, 149f)
        private val SECOND_BOOKMARK = Offset(140f, 121f)
    }
}
