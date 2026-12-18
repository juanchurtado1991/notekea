package app.notekea.editor.presentation.outline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopover
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.toolbar.ToolbarButton
import app.notekea.resources.Res
import app.notekea.resources.outline_title
import org.jetbrains.compose.resources.stringResource

// Below the sticky toolbar, by the note's title.
private const val MARGIN_TOP_DP = 72

/** The outline in the page's right margin, under a small title; it stays while the note scrolls. */
@Composable
internal fun MarginOutline(
    content: OutlineContent,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(width = OutlinePlace.MARGIN_WIDTH)
            .padding(top = MARGIN_TOP_DP.dp, end = NotekeaDimensions.SpacingM)
    ) {
        Text(
            text = stringResource(resource = Res.string.outline_title),
            modifier = Modifier.padding(
                start = NotekeaDimensions.SpacingS,
                bottom = NotekeaDimensions.SpacingXs
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlineList(
            outline = content.headings,
            current = content.current,
            focusRequester = focusRequester,
            onHeadingClick = content.onHeadingClick,
            onLeave = content.onLeave
        )
    }
}

@Preview
@Composable
private fun MarginOutlinePreview() {
    NotekeaPreviewThemes {
        MarginOutline(
            content = OutlineContent(
                headings = EditorPreviewData.outline,
                current = { 1 },
                onHeadingClick = {},
                onLeave = {}
            ),
            focusRequester = remember { FocusRequester() }
        )
    }
}
