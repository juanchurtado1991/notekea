package app.notekea.core.ui.llm

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.notekea.core.designsystem.components.NotekeaChip
import app.notekea.core.designsystem.components.feedback.NotekeaTooltip
import app.notekea.resources.Res
import app.notekea.resources.chat_beta
import app.notekea.resources.chat_beta_explain
import org.jetbrains.compose.resources.stringResource

@Composable
fun ChatBetaChip() {
    val label = stringResource(Res.string.chat_beta)
    val explanation = stringResource(Res.string.chat_beta_explain)

    NotekeaTooltip(explanation) {
        NotekeaChip(label, Modifier.semantics { contentDescription = "$label. $explanation" })
    }
}
