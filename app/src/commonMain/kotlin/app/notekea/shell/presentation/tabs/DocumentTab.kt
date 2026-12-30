package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.core.notes.domain.RelativePath
import app.notekea.documents.presentation.DocumentViewerScreen
import app.notekea.shell.presentation.workspace.PaneContext

/** A document's tab: its read-only viewer, at the passage a citation or a search result asked for. */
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
