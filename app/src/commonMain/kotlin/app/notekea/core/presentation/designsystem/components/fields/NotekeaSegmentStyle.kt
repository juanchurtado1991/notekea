package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.focusBorder

private const val INSET_DP = 2
private const val TRACK_RADIUS_DP = 7
private const val THUMB_RADIUS_DP = 5

private val segmentShape = RoundedCornerShape(size = THUMB_RADIUS_DP.dp)

/** The muted track every selector of the app sits on. */
internal fun Modifier.segmentTrack(colors: ColorScheme): Modifier = clip(
    shape = RoundedCornerShape(size = TRACK_RADIUS_DP.dp)
)
    .background(color = colors.surfaceVariant)
    .padding(all = INSET_DP.dp)

/**
 * A choice on its track: the chosen one on the selection's blue wash (design B), each ringed while the keyboard
 * holds it ([focusBorder]).
 */
internal fun Modifier.segmentThumb(isSelected: Boolean, colors: ColorScheme): Modifier =
    focusBorder(color = colors.primary, shape = segmentShape)
        .clip(shape = segmentShape)
        .background(color = if (isSelected) colors.primaryContainer else Color.Transparent)

/** The ink of a choice: the chosen one in the selection's blue, which reads at AA on its wash; the others muted. */
internal fun segmentInk(isSelected: Boolean, colors: ColorScheme): Color =
    if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
