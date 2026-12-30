package app.notekea.core.ui.errors

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.NotekeaSectionHeader
import app.notekea.core.designsystem.components.layout.NotekeaFold
import app.notekea.resources.Res
import app.notekea.resources.error_details
import org.jetbrains.compose.resources.stringResource

/** The words of another program, folded under the sentence that explains them. */
@Composable
fun ErrorDetails(text: String) {
    var isOpen by remember(text) { mutableStateOf(false) }

    Column {
        NotekeaSectionHeader(
            stringResource(Res.string.error_details),
            isOpen = isOpen,
            onToggle = { isOpen = !isOpen }
        )

        NotekeaFold(isOpen) {
            SelectionContainer { NotekeaMutedText(text) }
        }
    }
}
