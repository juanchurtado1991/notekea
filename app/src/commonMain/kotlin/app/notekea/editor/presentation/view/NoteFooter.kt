package app.notekea.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * Rows the shell adds at the note's foot: [items] adds them to the page's list, drawn through `page` to keep the page's
 * width. Only the active pane's note has one.
 */
@Stable
class NoteFooter(
    val items: LazyListScope.(page: @Composable (content: @Composable () -> Unit) -> Unit) -> Unit
)
