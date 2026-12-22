package app.notekea.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.settings_title
import org.jetbrains.compose.resources.stringResource

private const val SIDEBAR_WIDTH_DP = 200
private const val TINT_ALPHA = 0.4f
private const val CHOSEN_ALPHA = 0.08f

/**
 * Settings' sidebar, as macOS's System Settings: "Settings", then each section with its icon; the chosen one on a
 * faint wash, its icon in the accent.
 */
@Composable
internal fun SettingsSidebar(
    section: SettingsSection,
    onSectionChoose: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .width(width = SIDEBAR_WIDTH_DP.dp)
            .fillMaxHeight()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(TINT_ALPHA)
            ).padding(NotekeaDimensions.SpacingM),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        Text(
            stringResource(Res.string.settings_title),
            Modifier.padding(NotekeaDimensions.SpacingS),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )

        SettingsSection.entries.forEach {
            SectionRow(
                it,
                it == section,
                { onSectionChoose(it) }
            )
        }
    }
}

@Composable
private fun SectionRow(section: SettingsSection, isChosen: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(NotekeaDimensions.ControlRadius)
    val colors = MaterialTheme.colorScheme
    val wash = if (isChosen) colors.onSurface.copy(CHOSEN_ALPHA) else Color.Transparent

    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape = shape)
            .focusBorder(color = colors.primary, shape = shape)
            .background(color = wash)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(
                NotekeaDimensions.SpacingS,
                NotekeaDimensions.SpacingXs
            ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Icon(
            section.icon,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            if (isChosen) colors.primary else colors.onSurfaceVariant
        )

        Text(
            stringResource(section.label),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isChosen) FontWeight.Medium else FontWeight.Normal
            ),
            color = colors.onSurface
        )
    }
}

@Preview
@Composable
private fun SettingsSidebarPreview() {
    NotekeaPreviewThemes {
        SettingsSidebar(SettingsSection.GENERAL, {})
    }
}
