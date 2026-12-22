package app.notekea.core.presentation.designsystem.theme.palette

import androidx.compose.ui.graphics.Color
import app.notekea.core.appearance.domain.ColorTheme

/**
 * The light and dark colors of every theme, and the error roles they share; every text, link and button reaches WCAG
 * AA. Text on Harbor's orange accent and dark-theme blue is dark because white there misses it.
 */
internal object ThemeColorSets {
    val ErrorDark = Color(0xFFFD9891)
    val ErrorLight = Color(0xFFAE2E24)
    val OnErrorDark = Color(0xFF1F1F21)
    val OnErrorLight = Color(0xFFFFFFFF)

    val light: Map<ColorTheme, ThemeColors> = mapOf(
        ColorTheme.HARBOR to ThemeColors(
            Color(0xFFF8F8F8),
            Color(0xFFFFFFFF),
            Color(0xFFEFEFF0),
            Color(0xFFF2F2F3),
            Color(0xFFF0F1F2),
            Color(0xFF292A2E),
            Color(0xFF505258),
            Color(0xFF1868DB),
            Color(0xFFFFFFFF),
            Color(0xFFE9F2FE),
            Color(0xFF1558BC),
            Color(0xFFDDDEE1),
            Color(0xFFEBECED),
            Color(0xFFE06C00),
            Color(0xFF1F1F21)
        ),
        ColorTheme.PAPER to ThemeColors(
            Color(0xFFF6F3EC),
            Color(0xFFFCFAF5),
            Color(0xFFEFEAE1),
            Color(0xFFF3EFE7),
            Color(0xFFEAE5DB),
            Color(0xFF2E2A26),
            Color(0xFF5E574F),
            Color(0xFFB33A31),
            Color(0xFFFFFFFF),
            Color(0xFFF9E3DE),
            Color(0xFF9C3229),
            Color(0xFFDCD5C9),
            Color(0xFFE8E2D8),
            Color(0xFF805610)
        ),
        ColorTheme.GRAPHITE to ThemeColors(
            Color(0xFFF7F7F8),
            Color(0xFFFDFDFD),
            Color(0xFFF0F0F2),
            Color(0xFFF4F4F6),
            Color(0xFFEAEAEE),
            Color(0xFF1B1C20),
            Color(0xFF5A5C65),
            Color(0xFF5753D6),
            Color(0xFFFFFFFF),
            Color(0xFFECEBFB),
            Color(0xFF3F3BB3),
            Color(0xFFDBDBE1),
            Color(0xFFE7E7EB),
            Color(0xFF0A6F75)
        ),
        ColorTheme.SKY to ThemeColors(
            Color(0xFFF5F7FA),
            Color(0xFFFFFFFF),
            Color(0xFFF0F3F7),
            Color(0xFFF7F9FB),
            Color(0xFFEBEFF4),
            Color(0xFF1E2832),
            Color(0xFF505E6B),
            Color(0xFF1265C0),
            Color(0xFFFFFFFF),
            Color(0xFFE2EFFD),
            Color(0xFF0D58A8),
            Color(0xFFDAE1E9),
            Color(0xFFE9EEF3),
            Color(0xFF9A4F00)
        ),
        ColorTheme.CANVAS to ThemeColors(
            Color(0xFFECEEF3),
            Color(0xFFFFFFFF),
            Color(0xFFE6E8EE),
            Color(0xFFEDEFF3),
            Color(0xFFF3F4F8),
            Color(0xFF1D1F2E),
            Color(0xFF52566F),
            Color(0xFF4B46D2),
            Color(0xFFFFFFFF),
            Color(0xFFE6E5FB),
            Color(0xFF3A35AD),
            Color(0xFFD4D7E1),
            Color(0xFFE3E5EC),
            Color(0xFFB0306C)
        ),
        ColorTheme.SEPIA to ThemeColors(
            Color(0xFFF2E9D7),
            Color(0xFFF8F1E3),
            Color(0xFFECE2CE),
            Color(0xFFF0E7D4),
            Color(0xFFE7DCC5),
            Color(0xFF3A2E24),
            Color(0xFF66553F),
            Color(0xFF8E4F22),
            Color(0xFFFFFFFF),
            Color(0xFFEAD7B9),
            Color(0xFF703A15),
            Color(0xFFD7C9AE),
            Color(0xFFE5D9C2),
            Color(0xFF52601B)
        ),
        ColorTheme.FOREST to ThemeColors(
            Color(0xFFF3F2EA),
            Color(0xFFFBFAF5),
            Color(0xFFE8EADF),
            Color(0xFFEEEFE6),
            Color(0xFFE5E7DB),
            Color(0xFF233023),
            Color(0xFF535E4D),
            Color(0xFF2D6843),
            Color(0xFFFFFFFF),
            Color(0xFFDCEADC),
            Color(0xFF21522F),
            Color(0xFFD4D8C7),
            Color(0xFFE3E6D9),
            Color(0xFF925625)
        )
    )

    val dark: Map<ColorTheme, ThemeColors> = mapOf(
        ColorTheme.HARBOR to ThemeColors(
            Color(0xFF18191A),
            Color(0xFF1F1F21),
            Color(0xFF232325),
            Color(0xFF1C1D1E),
            Color(0xFF2B2C2F),
            Color(0xFFCECFD2),
            Color(0xFFA9ABAF),
            Color(0xFF669DF1),
            Color(0xFF1F1F21),
            Color(0xFF1C2B42),
            Color(0xFFCECFD2),
            Color(0xFF3D3F43),
            Color(0xFF2B2C2F),
            Color(0xFFF68909)
        ),
        ColorTheme.PAPER to ThemeColors(
            Color(0xFF1F1D1B),
            Color(0xFF262422),
            Color(0xFF1C1A19),
            Color(0xFF222020),
            Color(0xFF312E2B),
            Color(0xFFE8E2D9),
            Color(0xFFA9A196),
            Color(0xFFF07B6F),
            Color(0xFF1F1D1B),
            Color(0xFF3E2724),
            Color(0xFFF4B3AB),
            Color(0xFF403B37),
            Color(0xFF2F2C29),
            Color(0xFFDDA75C)
        ),
        ColorTheme.GRAPHITE to ThemeColors(
            Color(0xFF111113),
            Color(0xFF17171A),
            Color(0xFF0F0F11),
            Color(0xFF141417),
            Color(0xFF202025),
            Color(0xFFE4E5E9),
            Color(0xFF9C9EA7),
            Color(0xFF9592F6),
            Color(0xFF111113),
            Color(0xFF26254A),
            Color(0xFFCBC9FF),
            Color(0xFF2D2D34),
            Color(0xFF1F1F24),
            Color(0xFF5CC9C2)
        ),
        ColorTheme.SKY to ThemeColors(
            Color(0xFF1A1D21),
            Color(0xFF202328),
            Color(0xFF17191D),
            Color(0xFF1C1F23),
            Color(0xFF2A2E34),
            Color(0xFFE4E8EE),
            Color(0xFF9BA5B0),
            Color(0xFF5DB0F6),
            Color(0xFF0E1924),
            Color(0xFF1B334A),
            Color(0xFFBBDDFC),
            Color(0xFF363B43),
            Color(0xFF2A2E34),
            Color(0xFFF2B84B)
        ),
        ColorTheme.CANVAS to ThemeColors(
            Color(0xFF131419),
            Color(0xFF1D1F28),
            Color(0xFF101116),
            Color(0xFF16171D),
            Color(0xFF272938),
            Color(0xFFE4E5EF),
            Color(0xFF9DA0B6),
            Color(0xFF8E8AF8),
            Color(0xFF131419),
            Color(0xFF2B2A52),
            Color(0xFFCFCDFF),
            Color(0xFF34364B),
            Color(0xFF262837),
            Color(0xFFF28AB8)
        ),
        ColorTheme.SEPIA to ThemeColors(
            Color(0xFF1D1914),
            Color(0xFF241F19),
            Color(0xFF191511),
            Color(0xFF201B16),
            Color(0xFF2F2820),
            Color(0xFFE4D6BF),
            Color(0xFFA99B85),
            Color(0xFFD79D62),
            Color(0xFF1D1914),
            Color(0xFF3B2F22),
            Color(0xFFEDC99E),
            Color(0xFF3E352B),
            Color(0xFF2E271F),
            Color(0xFFBCC37E)
        ),
        ColorTheme.FOREST to ThemeColors(
            Color(0xFF141A15),
            Color(0xFF1A211B),
            Color(0xFF121713),
            Color(0xFF161C17),
            Color(0xFF243026),
            Color(0xFFDDE3D4),
            Color(0xFF9BA693),
            Color(0xFF82C192),
            Color(0xFF121713),
            Color(0xFF223B2A),
            Color(0xFFB8DEC1),
            Color(0xFF2F3B31),
            Color(0xFF222B24),
            Color(0xFFDBA268)
        )
    )
}
