package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.presentation.workspace.PaneContext
import app.notekea.tree.presentation.filepreview.FileDetails
import app.notekea.tree.presentation.filepreview.FilePreview

/**
 * A file's tab: a document in its viewer, a video played ([VideoTab]), any other file as its preview with its app and
 * folder.
 */
@Composable
internal fun FileTab(path: RelativePath, context: PaneContext) {
    if (DocumentFormat.of(path = path) != null) {
        return DocumentTab(path, context)
    }

    val state = context.state
    val file = state.tree.attachments[path] ?: return

    val details = @Composable {
        FileDetails(
            context.workspaceState.previews[path]?.takeIf { it.file == file }
                ?: FilePreview(file),
            state.platformConventions,
            context.viewModels.tree::onIntent
        )
    }

    if (AttachmentKind.of(path.name) != AttachmentKind.VIDEO) return details()

    VideoTab(
        path,
        "${state.vaultPath}${RelativePath.SEPARATOR}${path.value}",
        details
    )
}
