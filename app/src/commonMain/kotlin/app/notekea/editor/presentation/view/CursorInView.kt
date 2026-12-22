package app.notekea.editor.presentation.view

import androidx.compose.ui.Modifier

/**
 * Scrolls the [page] at once to the cursor the text field asks to show, below the toolbar: the list's own slide is
 * still moving when the next key comes.
 */
internal fun Modifier.cursorInView(page: EditorPageState): Modifier = this then CursorInViewElement(page)
