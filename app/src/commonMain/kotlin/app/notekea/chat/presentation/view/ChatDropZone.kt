package app.notekea.chat.presentation.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chat_drop_title
import org.jetbrains.compose.resources.stringResource

private const val ENTER_MS = 180
private const val LEAVE_MS = 160
private const val LAND_MS = 340
private const val PULSE_MS = 1800
private const val RINGS = 3
private const val RING_ALPHA = 0.5f
private const val WASH_ALPHA = 0.78f
private const val GLOW_ALPHA = 0.24f
private const val ARRIVED_SCALE = 0.82f
private const val LANDED_SCALE = 0.7f
private const val PREVIEW_HEIGHT_DP = 420

private val KINDS = listOf("PDF", "DOCX", "PPTX", "XLSX", "EPUB", "MD", "TXT")
private val ICON_CIRCLE = 56.dp
private val RING_REACH = 64.dp
private val FIELD_ROOM = 140.dp

/**
 * Over the chat while a drag carrying files is over it ([isOver]): the chat dims under a glow, rings pulse from a
 * file and the kinds it takes are named. Dropped ([isLanding]), the file flies down to where its card appears; a
 * drag that leaves only fades (the developer's choice of 2026-12-14, design C).
 */
@Composable
internal fun ChatDropZone(isOver: Boolean, isLanding: Boolean, modifier: Modifier = Modifier) {
    // Whether it lands is known as the drag ends: a file read before the flight is over does not send it back up.
    val landed = remember(isOver) { isLanding }

    AnimatedVisibility(
        visible = isOver,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = ENTER_MS)),
        exit = fadeOut(animationSpec = tween(durationMillis = if (landed) LAND_MS else LEAVE_MS))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // The file's way down, from the middle to just above the question field, where the card shows.
            val down = (maxHeight / 2 - FIELD_ROOM).coerceAtLeast(minimumValue = 0.dp)

            val flight by transition.animateDp(
                transitionSpec = { tween(durationMillis = LAND_MS, easing = FastOutSlowInEasing) },
                label = "flight"
            ) {
                val isFlying = it == EnterExitState.PostExit && landed
                if (isFlying) down else 0.dp
            }

            val size by transition.animateFloat(
                transitionSpec = { spring(dampingRatio = 0.6f) },
                label = "size"
            ) {
                when (it) {
                    EnterExitState.Visible -> 1f
                    EnterExitState.PreEnter -> ARRIVED_SCALE
                    EnterExitState.PostExit -> if (landed) LANDED_SCALE else 1f
                }
            }

            val words by transition.animateFloat(label = "words") {
                if (it == EnterExitState.Visible) 1f else 0f
            }

            DropOverlay(flight = flight, size = size, words = words)
        }
    }
}

@Composable
private fun DropOverlay(flight: Dp, size: Float, words: Float) {
    val colors = MaterialTheme.colorScheme

    val glow = Brush.radialGradient(
        colors = listOf(colors.primary.copy(alpha = GLOW_ALPHA), colors.surface.copy(alpha = 0f))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color = colors.surface.copy(alpha = WASH_ALPHA))
            .background(brush = glow),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PulsingFile(modifier = Modifier.offset(y = flight).scale(scale = size))

            Column(
                modifier = Modifier.alpha(alpha = words),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(resource = Res.string.chat_drop_title),
                    modifier = Modifier.padding(top = NotekeaDimensions.SpacingM),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )

                Kinds()
            }
        }
    }
}

// The file in its circle, with rings that keep leaving it while the drag is over the chat.
@Composable
private fun PulsingFile(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = PULSE_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rings"
    )

    Box(
        modifier = modifier
            .size(size = ICON_CIRCLE + RING_REACH * 2)
            .drawBehind {
                repeat(times = RINGS) { ring ->
                    val step = (pulse + ring.toFloat() / RINGS) % 1f
                    val radius = (ICON_CIRCLE / 2 + RING_REACH * step).toPx()

                    drawCircle(
                        color = colors.primary.copy(alpha = RING_ALPHA * (1f - step)),
                        radius = radius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size = ICON_CIRCLE)
                .background(color = colors.primary, shape = CircleShape)
                .testTag(tag = TestTags.CHAT_DROP_FILE),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = NotekeaIcons.OtherFile,
                contentDescription = null,
                modifier = Modifier.size(size = NotekeaDimensions.IconSize * 1.5f),
                tint = colors.onPrimary
            )
        }
    }
}

// The kinds of file the chat reads, as their files are named.
@Composable
private fun Kinds() {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.padding(top = NotekeaDimensions.SpacingS),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        KINDS.forEach { kind ->
            Text(
                text = kind,
                modifier = Modifier
                    .background(
                        color = colors.surfaceVariant,
                        shape = MaterialTheme.shapes.extraSmall
                    )
                    .padding(horizontal = NotekeaDimensions.SpacingS, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun ChatDropZonePreview() {
    NotekeaPreviewThemes {
        Box(modifier = Modifier.size(width = 360.dp, height = PREVIEW_HEIGHT_DP.dp)) {
            ChatDropZone(isOver = true, isLanding = false)
        }
    }
}
