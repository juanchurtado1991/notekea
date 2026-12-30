package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.notekea.core.presentation.designsystem.theme.palette.FixedPalette

object NotekeaColors {
    val bookmark: Color
        @Composable get() = themed(FixedPalette.BookmarkDark, FixedPalette.BookmarkLight)

    val fileImage: Color
        @Composable get() = themed(FixedPalette.FileImageDark, FixedPalette.FileImageLight)

    val fileMedia: Color
        @Composable get() = themed(FixedPalette.FileMediaDark, FixedPalette.FileMediaLight)

    val filePdf: Color
        @Composable get() = themed(FixedPalette.FilePdfDark, FixedPalette.FilePdfLight)

    val onImage: Color = FixedPalette.OnImage

    val switchThumb: Color = FixedPalette.OnImage

    val success: Color
        @Composable get() = themed(FixedPalette.SuccessDark, FixedPalette.SuccessLight)

    val warning: Color
        @Composable get() = themed(FixedPalette.WarningDark, FixedPalette.WarningLight)

    @Composable
    fun statusAt(index: Int): Color = when (index) {
        NOT_LISTED -> MaterialTheme.colorScheme.outline
        0 -> MaterialTheme.colorScheme.onSurfaceVariant
        1 -> MaterialTheme.colorScheme.primary
        2 -> success
        else -> GraphPalette.colorAt(index)
    }

    @Composable
    private fun themed(dark: Color, light: Color): Color = if (MaterialTheme.colorScheme.isDark) dark else light

    private const val NOT_LISTED = -1
}
