package app.notekea.core.presentation.designsystem.theme

import androidx.compose.ui.graphics.Color

object CanvasColors {
    val presets: List<Pair<String, Color>> = listOf(
        "1" to Color(0xFFD9645E),
        "2" to Color(0xFFD98A4E),
        "3" to Color(0xFFC9A93E),
        "4" to Color(0xFF5FA88C),
        "5" to Color(0xFF5EA3B0),
        "6" to Color(0xFF9A93D6)
    )

    private const val HEX_LENGTH = 7
    private const val HEX_RADIX = 16
    private const val OPAQUE = 0xFF000000

    fun of(written: String?): Color? {
        if (written == null) return null
        val preset = presets.firstOrNull { it.first == written }?.second
        if (preset != null) return preset
        val isHex = written.length == HEX_LENGTH && written.startsWith("#")

        val value = written
            .drop(n = 1)
            .toLongOrNull(HEX_RADIX)
            ?.takeIf { isHex } ?: return null

        return Color(OPAQUE or value)
    }
}
