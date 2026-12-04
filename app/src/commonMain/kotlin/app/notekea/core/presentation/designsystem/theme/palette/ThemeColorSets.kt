package app.notekea.core.presentation.designsystem.theme.palette

import androidx.compose.ui.graphics.Color
import app.notekea.core.appearance.domain.ColorTheme

/**
 * The light and dark colors of the six themes beside Workspace Blue, picked by the developer on 2026-12-04
 * (`docs/premium-themes.md`). Every text, link and button reaches WCAG AA (`ColorThemeSchemesTest`).
 */
internal object ThemeColorSets {
    val light: Map<ColorTheme, ThemeColors> = mapOf(
        ColorTheme.PAPER to ThemeColors(
            page = Color(color = 0xFFF6F3EC),
            surface = Color(color = 0xFFFCFAF5),
            sidebar = Color(color = 0xFFEFEAE1),
            chrome = Color(color = 0xFFF3EFE7),
            raised = Color(color = 0xFFEAE5DB),
            ink = Color(color = 0xFF2E2A26),
            muted = Color(color = 0xFF5E574F),
            lead = Color(color = 0xFFB33A31),
            onLead = Color(color = 0xFFFFFFFF),
            selection = Color(color = 0xFFF9E3DE),
            onSelection = Color(color = 0xFF9C3229),
            outline = Color(color = 0xFFDCD5C9),
            divider = Color(color = 0xFFE8E2D8),
            accent = Color(color = 0xFF805610)
        ),
        ColorTheme.GRAPHITE to ThemeColors(
            page = Color(color = 0xFFF7F7F8),
            surface = Color(color = 0xFFFDFDFD),
            sidebar = Color(color = 0xFFF0F0F2),
            chrome = Color(color = 0xFFF4F4F6),
            raised = Color(color = 0xFFEAEAEE),
            ink = Color(color = 0xFF1B1C20),
            muted = Color(color = 0xFF5A5C65),
            lead = Color(color = 0xFF5753D6),
            onLead = Color(color = 0xFFFFFFFF),
            selection = Color(color = 0xFFECEBFB),
            onSelection = Color(color = 0xFF3F3BB3),
            outline = Color(color = 0xFFDBDBE1),
            divider = Color(color = 0xFFE7E7EB),
            accent = Color(color = 0xFF0A6F75)
        ),
        ColorTheme.SKY to ThemeColors(
            page = Color(color = 0xFFF5F7FA),
            surface = Color(color = 0xFFFFFFFF),
            sidebar = Color(color = 0xFFF0F3F7),
            chrome = Color(color = 0xFFF7F9FB),
            raised = Color(color = 0xFFEBEFF4),
            ink = Color(color = 0xFF1E2832),
            muted = Color(color = 0xFF505E6B),
            lead = Color(color = 0xFF1265C0),
            onLead = Color(color = 0xFFFFFFFF),
            selection = Color(color = 0xFFE2EFFD),
            onSelection = Color(color = 0xFF0D58A8),
            outline = Color(color = 0xFFDAE1E9),
            divider = Color(color = 0xFFE9EEF3),
            accent = Color(color = 0xFF9A4F00)
        ),
        ColorTheme.CANVAS to ThemeColors(
            page = Color(color = 0xFFECEEF3),
            surface = Color(color = 0xFFFFFFFF),
            sidebar = Color(color = 0xFFE6E8EE),
            chrome = Color(color = 0xFFEDEFF3),
            raised = Color(color = 0xFFF3F4F8),
            ink = Color(color = 0xFF1D1F2E),
            muted = Color(color = 0xFF52566F),
            lead = Color(color = 0xFF4B46D2),
            onLead = Color(color = 0xFFFFFFFF),
            selection = Color(color = 0xFFE6E5FB),
            onSelection = Color(color = 0xFF3A35AD),
            outline = Color(color = 0xFFD4D7E1),
            divider = Color(color = 0xFFE3E5EC),
            accent = Color(color = 0xFFB0306C)
        ),
        ColorTheme.SEPIA to ThemeColors(
            page = Color(color = 0xFFF2E9D7),
            surface = Color(color = 0xFFF8F1E3),
            sidebar = Color(color = 0xFFECE2CE),
            chrome = Color(color = 0xFFF0E7D4),
            raised = Color(color = 0xFFE7DCC5),
            ink = Color(color = 0xFF3A2E24),
            muted = Color(color = 0xFF66553F),
            lead = Color(color = 0xFF8E4F22),
            onLead = Color(color = 0xFFFFFFFF),
            selection = Color(color = 0xFFEAD7B9),
            onSelection = Color(color = 0xFF703A15),
            outline = Color(color = 0xFFD7C9AE),
            divider = Color(color = 0xFFE5D9C2),
            accent = Color(color = 0xFF52601B)
        ),
        ColorTheme.FOREST to ThemeColors(
            page = Color(color = 0xFFF3F2EA),
            surface = Color(color = 0xFFFBFAF5),
            sidebar = Color(color = 0xFFE8EADF),
            chrome = Color(color = 0xFFEEEFE6),
            raised = Color(color = 0xFFE5E7DB),
            ink = Color(color = 0xFF233023),
            muted = Color(color = 0xFF535E4D),
            lead = Color(color = 0xFF2D6843),
            onLead = Color(color = 0xFFFFFFFF),
            selection = Color(color = 0xFFDCEADC),
            onSelection = Color(color = 0xFF21522F),
            outline = Color(color = 0xFFD4D8C7),
            divider = Color(color = 0xFFE3E6D9),
            accent = Color(color = 0xFF925625)
        )
    )

    val dark: Map<ColorTheme, ThemeColors> = mapOf(
        ColorTheme.PAPER to ThemeColors(
            page = Color(color = 0xFF1F1D1B),
            surface = Color(color = 0xFF262422),
            sidebar = Color(color = 0xFF1C1A19),
            chrome = Color(color = 0xFF222020),
            raised = Color(color = 0xFF312E2B),
            ink = Color(color = 0xFFE8E2D9),
            muted = Color(color = 0xFFA9A196),
            lead = Color(color = 0xFFF07B6F),
            onLead = Color(color = 0xFF1F1D1B),
            selection = Color(color = 0xFF3E2724),
            onSelection = Color(color = 0xFFF4B3AB),
            outline = Color(color = 0xFF403B37),
            divider = Color(color = 0xFF2F2C29),
            accent = Color(color = 0xFFDDA75C)
        ),
        ColorTheme.GRAPHITE to ThemeColors(
            page = Color(color = 0xFF111113),
            surface = Color(color = 0xFF17171A),
            sidebar = Color(color = 0xFF0F0F11),
            chrome = Color(color = 0xFF141417),
            raised = Color(color = 0xFF202025),
            ink = Color(color = 0xFFE4E5E9),
            muted = Color(color = 0xFF9C9EA7),
            lead = Color(color = 0xFF9592F6),
            onLead = Color(color = 0xFF111113),
            selection = Color(color = 0xFF26254A),
            onSelection = Color(color = 0xFFCBC9FF),
            outline = Color(color = 0xFF2D2D34),
            divider = Color(color = 0xFF1F1F24),
            accent = Color(color = 0xFF5CC9C2)
        ),
        ColorTheme.SKY to ThemeColors(
            page = Color(color = 0xFF1A1D21),
            surface = Color(color = 0xFF202328),
            sidebar = Color(color = 0xFF17191D),
            chrome = Color(color = 0xFF1C1F23),
            raised = Color(color = 0xFF2A2E34),
            ink = Color(color = 0xFFE4E8EE),
            muted = Color(color = 0xFF9BA5B0),
            lead = Color(color = 0xFF5DB0F6),
            onLead = Color(color = 0xFF0E1924),
            selection = Color(color = 0xFF1B334A),
            onSelection = Color(color = 0xFFBBDDFC),
            outline = Color(color = 0xFF363B43),
            divider = Color(color = 0xFF2A2E34),
            accent = Color(color = 0xFFF2B84B)
        ),
        ColorTheme.CANVAS to ThemeColors(
            page = Color(color = 0xFF131419),
            surface = Color(color = 0xFF1D1F28),
            sidebar = Color(color = 0xFF101116),
            chrome = Color(color = 0xFF16171D),
            raised = Color(color = 0xFF272938),
            ink = Color(color = 0xFFE4E5EF),
            muted = Color(color = 0xFF9DA0B6),
            lead = Color(color = 0xFF8E8AF8),
            onLead = Color(color = 0xFF131419),
            selection = Color(color = 0xFF2B2A52),
            onSelection = Color(color = 0xFFCFCDFF),
            outline = Color(color = 0xFF34364B),
            divider = Color(color = 0xFF262837),
            accent = Color(color = 0xFFF28AB8)
        ),
        ColorTheme.SEPIA to ThemeColors(
            page = Color(color = 0xFF1D1914),
            surface = Color(color = 0xFF241F19),
            sidebar = Color(color = 0xFF191511),
            chrome = Color(color = 0xFF201B16),
            raised = Color(color = 0xFF2F2820),
            ink = Color(color = 0xFFE4D6BF),
            muted = Color(color = 0xFFA99B85),
            lead = Color(color = 0xFFD79D62),
            onLead = Color(color = 0xFF1D1914),
            selection = Color(color = 0xFF3B2F22),
            onSelection = Color(color = 0xFFEDC99E),
            outline = Color(color = 0xFF3E352B),
            divider = Color(color = 0xFF2E271F),
            accent = Color(color = 0xFFBCC37E)
        ),
        ColorTheme.FOREST to ThemeColors(
            page = Color(color = 0xFF141A15),
            surface = Color(color = 0xFF1A211B),
            sidebar = Color(color = 0xFF121713),
            chrome = Color(color = 0xFF161C17),
            raised = Color(color = 0xFF243026),
            ink = Color(color = 0xFFDDE3D4),
            muted = Color(color = 0xFF9BA693),
            lead = Color(color = 0xFF82C192),
            onLead = Color(color = 0xFF121713),
            selection = Color(color = 0xFF223B2A),
            onSelection = Color(color = 0xFFB8DEC1),
            outline = Color(color = 0xFF2F3B31),
            divider = Color(color = 0xFF222B24),
            accent = Color(color = 0xFFDBA268)
        )
    )
}
