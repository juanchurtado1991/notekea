package app.notekea.feature.vault.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.welcome_busy
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WelcomeBusyHint() {
    val text = stringResource(Res.string.welcome_busy)

    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaProgressIndicator(text)
        NotekeaMutedText(text)
    }
}
