package app.notekea.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
private const val MARK_WIDTH_DP = 3

/**
 * Settings' sidebar, as macOS's System Settings: "Settings", then each section with its icon; the chosen one on a
 * faint wash, marked by a short bar in the accent at its start, its icon in the accent.
 */
@Composable
internal fun SettingsSidebar(
    section: SettingsSection,
    onSectionChoose: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(width = SIDEBAR_WIDTH_DP.dp)
            .fillMaxHeight()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = TINT_ALPHA)
            )
            .padding(all = NotekeaDimensions.SpacingM),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        Text(
            text = stringResource(resource = Res.string.settings_title),
            modifier = Modifier.padding(all = NotekeaDimensions.SpacingS),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )

        SettingsSection.entries.forEach {
            SectionRow(
                section = it,
                isChosen = it == section,
                onClick = { onSectionChoose(it) }
            )
        }
    }
}

@Composable
private fun SectionRow(section: SettingsSection, isChosen: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(size = NotekeaDimensions.ControlRadius)
    val colors = MaterialTheme.colorScheme
    val wash = if (isChosen) colors.onSurface.copy(alpha = CHOSEN_ALPHA) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape = shape)
            .focusBorder(color = colors.primary, shape = shape)
            .background(color = wash)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(end = NotekeaDimensions.SpacingS)
            .padding(vertical = NotekeaDimensions.SpacingXs),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = MARK_WIDTH_DP.dp, height = NotekeaDimensions.IconSize)
                .clip(shape = shape)
                .background(color = if (isChosen) colors.primary else Color.Transparent)
        )

        Icon(
            imageVector = section.icon,
            contentDescription = null,
            modifier = Modifier.size(size = NotekeaDimensions.IconSize),
            tint = if (isChosen) colors.primary else colors.onSurfaceVariant
        )

        Text(
            text = stringResource(resource = section.label),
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
        SettingsSidebar(section = SettingsSection.GENERAL, onSectionChoose = {})
    }
}
