package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import app.notekea.core.presentation.designsystem.theme.palette.FixedPalette

/** Colors with a meaning of their own that the Material roles have no slot for. */
object NotekeaColors {
    /** The star of a bookmarked note or entry. */
    val bookmark: Color
        @Composable get() = themed(
            FixedPalette.BookmarkDark,
            FixedPalette.BookmarkLight
        )

    val fileImage: Color
        @Composable get() = themed(
            FixedPalette.FileImageDark,
            FixedPalette.FileImageLight
        )

    val fileMedia: Color
        @Composable get() = themed(
            FixedPalette.FileMediaDark,
            FixedPalette.FileMediaLight
        )

    val filePdf: Color
        @Composable get() = themed(
            FixedPalette.FilePdfDark,
            FixedPalette.FilePdfLight
        )

    /** Text and icons on a picture's dark shade: white whatever the theme. */
    val onImage: Color = FixedPalette.OnImage

    /** A switch's thumb: white in both modes, as macOS draws it. */
    val switchThumb: Color = FixedPalette.OnImage

    /** What went well and needs nothing done, such as a saved note. */
    val success: Color
        @Composable get() = themed(
            FixedPalette.SuccessDark,
            FixedPalette.SuccessLight
        )

    /** A warning that is not an error, such as an embed that loops or nests too deep. */
    val warning: Color
        @Composable get() = themed(
            FixedPalette.WarningDark,
            FixedPalette.WarningLight
        )

    /**
     * The color of the status at [index] among the user's statuses: grey, the accent, green, then the graph's colors;
     * -1 (not among them) is muted.
     */
    @Composable
    fun statusAt(index: Int): Color = when (index) {
        NOT_LISTED -> MaterialTheme.colorScheme.outline
        0 -> MaterialTheme.colorScheme.onSurfaceVariant
        1 -> MaterialTheme.colorScheme.primary
        2 -> success
        else -> GraphPalette.colorAt(index)
    }

    @Composable
    private fun themed(
        dark: Color,
        light: Color
    ): Color = if (MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE) {
        dark
    } else {
        light
    }

    private const val DARK_LUMINANCE = 0.5f
    private const val NOT_LISTED = -1
}
