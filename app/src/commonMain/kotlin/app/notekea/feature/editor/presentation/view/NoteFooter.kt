package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

@Stable
class NoteFooter(val items: LazyListScope.(page: @Composable (content: @Composable () -> Unit) -> Unit) -> Unit)
