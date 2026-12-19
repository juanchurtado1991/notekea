package app.notekea.editor.presentation.outline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.resources.Res
import app.notekea.resources.outline_title
import org.jetbrains.compose.resources.stringResource

private const val CARD_MAX_HEIGHT_DP = 420
private const val CARD_WIDTH_DP = 220
private const val TICK_ALPHA = 0.45f
private const val TICK_GAP_DP = 6
private const val TICK_HEIGHT_DP = 2
private const val TICK_MAX_WIDTH_DP = 18
private const val TICK_MIN_WIDTH_DP = 6
private const val TICK_STEP_DP = 5

/**
 * The note's outline at the page's right edge, taking no room from the text: a dash per heading, shorter the deeper.
 * Hovering them shows the headings in a card over the note; a click or [focus]'s request (`Mod+Shift+O`) holds it
 * open with the keyboard in it, until a heading is chosen, Esc or the keyboard goes elsewhere.
 */
@Composable
internal fun OutlineRail(
    content: OutlineContent,
    focus: OutlineFocus?,
    modifier: Modifier = Modifier
) {
    val hover = remember { MutableInteractionSource() }
    val isHovered by hover.collectIsHoveredAsState()
    var isHeld by remember { mutableStateOf(value = false) }
    val ownRequester = remember { FocusRequester() }
    val requester = focus?.requester ?: ownRequester

    HoldOnRequest(
        focus = focus,
        onHold = { isHeld = true }
    )

    Box(
        modifier = modifier.hoverable(interactionSource = hover),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (isHovered || isHeld) {
            OutlineCard(
                content = content,
                requester = requester,
                isHeld = isHeld,
                onRelease = { isHeld = false }
            )
        } else {
            OutlineTicks(
                content = content,
                onHold = { isHeld = true }
            )
        }
    }
}

/** Holds the card open each time [focus] asks (its count of requests changes), not for the requests made before. */
@Composable
private fun HoldOnRequest(focus: OutlineFocus?, onHold: () -> Unit) {
    val opens = focus?.opens ?: 0
    var seen by remember(focus) { mutableIntStateOf(value = opens) }

    LaunchedEffect(opens) {
        if (opens != seen) {
            seen = opens
            onHold()
        }
    }
}

/** A dash per heading, the current one in the accent; a click holds the card open. */
@Composable
private fun OutlineTicks(content: OutlineContent, onHold: () -> Unit) {
    val label = stringResource(resource = Res.string.outline_title)

    Column(
        modifier = Modifier
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onHold)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(all = NotekeaDimensions.SpacingS)
            .heightIn(max = CARD_MAX_HEIGHT_DP.dp)
            .clipToBounds(),
        verticalArrangement = Arrangement.spacedBy(space = TICK_GAP_DP.dp),
        horizontalAlignment = Alignment.End
    ) {
        content.headings.forEachIndexed { index, heading ->
            // Read in the dash, so the view scrolling to another heading repaints two dashes, not the rail.
            val isCurrent = remember(index, content) {
                {
                    index == content.current()
                }
            }

            OutlineTick(depth = heading.depth, isCurrent = isCurrent)
        }
    }
}

@Composable
private fun OutlineTick(depth: Int, isCurrent: () -> Boolean) {
    val isShownCurrent by remember(isCurrent) { derivedStateOf(calculation = isCurrent) }
    val colors = MaterialTheme.colorScheme

    val width =
        (TICK_MAX_WIDTH_DP - depth * TICK_STEP_DP).coerceAtLeast(minimumValue = TICK_MIN_WIDTH_DP)

    val color = if (isShownCurrent) {
        colors.primary
    } else {
        colors.onSurfaceVariant.copy(alpha = TICK_ALPHA)
    }

    Box(
        modifier = Modifier
            .width(width = width.dp)
            .height(height = TICK_HEIGHT_DP.dp)
            .clip(shape = MaterialTheme.shapes.small)
            .background(color = color)
    )
}

/**
 * The headings in a card over the note. Held open ([isHeld]), it takes the keyboard, and lets go ([onRelease]) when a
 * heading is chosen, on Esc or when the keyboard leaves it.
 */
@Composable
private fun OutlineCard(
    content: OutlineContent,
    requester: FocusRequester,
    isHeld: Boolean,
    onRelease: () -> Unit
) {
    var hadFocus by remember { mutableStateOf(value = false) }

    fun go(index: Int) {
        onRelease()
        content.onHeadingClick(index)
    }

    fun leave() {
        onRelease()
        content.onLeave()
    }

    Surface(
        modifier = Modifier
            .padding(end = NotekeaDimensions.SpacingS)
            .width(width = CARD_WIDTH_DP.dp)
            .onFocusChanged {
                if (hadFocus && !it.hasFocus) onRelease()
                hadFocus = it.hasFocus
            },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = NotekeaDimensions.BorderWidth,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = NotekeaDimensions.SpacingS
    ) {
        OutlineList(
            outline = content.headings,
            current = content.current,
            focusRequester = requester,
            onHeadingClick = { go(index = it) },
            onLeave = { leave() },
            modifier = Modifier.heightIn(max = CARD_MAX_HEIGHT_DP.dp)
        )
    }

    LaunchedEffect(isHeld) {
        if (isHeld) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
    }
}

@Preview
@Composable
private fun OutlineRailPreview() {
    NotekeaPreviewThemes {
        OutlineRail(
            content = OutlineContent(
                headings = EditorPreviewData.outline,
                current = { 1 },
                onHeadingClick = {},
                onLeave = {}
            ),
            focus = null
        )
    }
}
