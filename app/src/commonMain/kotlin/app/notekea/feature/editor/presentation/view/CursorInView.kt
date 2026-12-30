package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.Modifier

/** Scrolls at once: the list's own slide is still moving when the next key comes. */
internal fun Modifier.cursorInView(page: EditorPageState): Modifier = this then CursorInViewElement(page)
