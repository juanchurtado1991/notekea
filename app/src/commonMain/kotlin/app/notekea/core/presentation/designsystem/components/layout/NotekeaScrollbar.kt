package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Android draws none. */
@Composable
expect fun NotekeaScrollbar(state: ScrollState, modifier: Modifier = Modifier)

@Composable
expect fun NotekeaHorizontalScrollbar(state: ScrollState, modifier: Modifier = Modifier)

@Composable
expect fun NotekeaLazyScrollbar(state: LazyListState, modifier: Modifier = Modifier)
