package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A thin vertical scrollbar, shown only while there is more to see; Android draws none. */
@Composable
expect fun NotekeaScrollbar(state: ScrollState, modifier: Modifier = Modifier)

/** [NotekeaScrollbar] along the bottom edge of what [state] scrolls sideways (a `horizontalScroll` row). */
@Composable
expect fun NotekeaHorizontalScrollbar(state: ScrollState, modifier: Modifier = Modifier)

/** [NotekeaScrollbar] for a lazy list's [state]. */
@Composable
expect fun NotekeaLazyScrollbar(state: LazyListState, modifier: Modifier = Modifier)
