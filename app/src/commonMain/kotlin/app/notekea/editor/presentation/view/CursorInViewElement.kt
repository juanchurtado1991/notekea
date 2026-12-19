package app.notekea.editor.presentation.view

import androidx.compose.ui.node.ModifierNodeElement

/** [cursorInView]'s element. */
internal data class CursorInViewElement(val page: EditorPageState) :
    ModifierNodeElement<CursorInViewNode>() {
    override fun create(): CursorInViewNode = CursorInViewNode(page = page)

    override fun update(node: CursorInViewNode) {
        node.page = page
    }
}
