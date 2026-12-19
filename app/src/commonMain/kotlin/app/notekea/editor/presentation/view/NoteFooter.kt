package app.notekea.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * What the shell adds at the note's foot, under its last line: [items] adds rows to the page's list, drawing each
 * through `page`, which keeps it at the page's width. Only the active pane's note has one.
 */
@Stable
class NoteFooter(
    val items: LazyListScope.(page: @Composable (content: @Composable () -> Unit) -> Unit) -> Unit
)
