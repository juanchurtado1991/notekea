package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.node.ModifierNodeElement

internal data class CursorInViewElement(val page: EditorPageState) :
    ModifierNodeElement<CursorInViewNode>() {
    override fun create(): CursorInViewNode = CursorInViewNode(page)

    override fun update(node: CursorInViewNode) {
        node.page = page
    }
}
