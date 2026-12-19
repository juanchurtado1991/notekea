package app.notekea.editor.presentation.view

import androidx.compose.ui.Modifier

/**
 * Scrolls the [page] at once to the cursor the text field asks to show, below the toolbar. The list slides there by
 * itself, and the page was still moving when the next key came, with the cursor out of its place.
 */
internal fun Modifier.cursorInView(page: EditorPageState): Modifier =
    this then CursorInViewElement(page = page)
