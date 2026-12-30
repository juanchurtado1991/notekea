package app.notekea.core.ui.llm

import androidx.compose.runtime.Composable
import app.notekea.core.designsystem.components.NotekeaChip
import app.notekea.core.designsystem.components.feedback.NotekeaTooltip
import app.notekea.resources.Res
import app.notekea.resources.chat_beta
import app.notekea.resources.chat_beta_explain
import org.jetbrains.compose.resources.stringResource

@Composable
fun ChatBetaChip() {
    NotekeaTooltip(stringResource(Res.string.chat_beta_explain)) {
        NotekeaChip(stringResource(Res.string.chat_beta))
    }
}
