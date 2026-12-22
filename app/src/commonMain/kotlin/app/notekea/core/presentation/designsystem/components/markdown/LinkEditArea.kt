package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.piece_edit_link
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val BUTTON_SIZE = 22.dp

/** What is between a link and its button, which the pointer crosses without losing it. */
private val GAP = NotekeaDimensions.SpacingS

private const val PREVIEW_LINK = "the recipe"

/**
 * A text ([content], laid out as [layout] says) whose links show an Edit button beside them while the pointer is over
 * one ([linkAt], its characters in the laid out text) or over its button, which calls [onEdit] with those characters.
 */
@Composable
internal fun LinkEditArea(
    layout: () -> TextLayoutResult?,
    linkAt: (Offset) -> IntRange?,
    onEdit: (IntRange) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var area by remember { mutableStateOf(IntSize.Zero) }
    var hovered by remember { mutableStateOf<IntRange?>(null) }
    val currentLayout by rememberUpdatedState(layout)
    val currentLinkAt by rememberUpdatedState(linkAt)

    val hovers = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val position = event.changes.first().position

                val held = hovered?.takeIf {
                    buttonPlace(
                        link = it,
                        size = BUTTON_SIZE.toPx(),
                        gap = GAP.toPx(),
                        area = area,
                        layout = currentLayout()
                    )?.inflate(delta = GAP.toPx())
                        ?.contains(offset = position) == true
                }

                hovered = if (event.type == PointerEventType.Exit) {
                    null
                } else {
                    held ?: currentLinkAt(position)
                }
            }
        }
    }

    Box(modifier.onSizeChanged { area = it }.then(hovers)) {
        content()

        hovered?.let { link ->
            fun edit() {
                hovered = null
                onEdit(link)
            }

            LinkEditButton(
                { edit() },
                Modifier.offset {
                    val place = buttonPlace(
                        link,
                        BUTTON_SIZE.toPx(),
                        GAP.toPx(),
                        area,
                        currentLayout()
                    )

                    place?.topLeft?.let {
                        IntOffset(
                            it.x.roundToInt(),
                            it.y.roundToInt()
                        )
                    } ?: IntOffset.Zero
                }
            )
        }
    }
}

/**
 * After the [link]'s last character, with a [gap]; without room there in the [area], under it, or over it on the last
 * line: never on the link, where a click opens it. Null once the text is another one.
 */
private fun buttonPlace(
    link: IntRange,
    size: Float,
    gap: Float,
    area: IntSize,
    layout: TextLayoutResult?
): Rect? {
    val text = layout?.takeIf { link.last < it.layoutInput.text.length } ?: return null
    val end = text.getBoundingBox(link.last)
    val isBeside = end.right + gap + size <= area.width
    val isOver = end.bottom + size > area.height && end.top >= size

    val place = when {
        isBeside -> {
            Offset(
                end.right + gap,
                end.center.y - size / 2
            )
        }

        isOver -> {
            Offset(
                end.right - size,
                end.top - size
            )
        }

        else -> {
            Offset(
                end.right - size,
                end.bottom
            )
        }
    }

    return Rect(
        place,
        Size(size, size)
    )
}

@Composable
private fun LinkEditButton(onClick: () -> Unit, modifier: Modifier) {
    Surface(
        modifier
            .size(size = BUTTON_SIZE)
            // The focus stays in the text, where the person was writing.
            .focusProperties { canFocus = false }
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onClick),
        MaterialTheme.shapes.small,
        MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                NotekeaIcons.Rename,
                stringResource(Res.string.piece_edit_link),
                Modifier.size(NotekeaDimensions.BadgeIconSize),
                MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun LinkEditAreaPreview() {
    NotekeaPreviewThemes {
        LinkEditArea(
            { null },
            { null },
            {}
        ) {
            Text(PREVIEW_LINK)
            LinkEditButton({}, Modifier)
        }
    }
}
