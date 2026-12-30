package app.notekea.shell.presentation.workspace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.resources.Res
import app.notekea.resources.switch_vault_confirm
import app.notekea.resources.switch_vault_message
import app.notekea.resources.switch_vault_title
import app.notekea.resources.tree_cancel
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SwitchVaultDialog(
    vaultName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    NotekeaConfirmDialog(
        stringResource(Res.string.switch_vault_title),
        stringResource(Res.string.switch_vault_message, vaultName),
        stringResource(Res.string.switch_vault_confirm),
        stringResource(Res.string.tree_cancel),
        onConfirm,
        onDismiss
    )
}

@Composable
internal fun switchVaultAsked(vaultName: String, onSwitchVault: () -> Unit): () -> Unit {
    var isAsked by remember { mutableStateOf(false) }

    if (isAsked) {
        SwitchVaultDialog(
            vaultName,
            onSwitchVault,
            { isAsked = false }
        )
    }

    return { isAsked = true }
}
