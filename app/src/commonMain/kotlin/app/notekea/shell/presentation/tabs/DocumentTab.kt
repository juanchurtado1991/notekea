package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.documents.presentation.DocumentViewerScreen
import app.notekea.shell.presentation.workspace.PaneContext

@Composable
internal fun DocumentTab(path: RelativePath, context: PaneContext) {
    val reveal = context.viewModels.editors.documents.request
        ?.takeIf { it.path == path }

    DocumentViewerScreen(
        context.state.vaultPath,
        path,
        context.state.tree.attachments[path],
        passage = reveal?.range,
        count = reveal?.count ?: 0
    )
}
