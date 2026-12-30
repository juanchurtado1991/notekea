package app.notekea.tree.presentation.filepreview

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.notekea.core.notes.domain.RelativePath

private const val PREVIEW_BODY = "Planting starts in March.\n\n- [ ] Buy **seeds**\n- [ ] Prepare the beds #garden\n"

/** What the main area shows for a note at [path] in previews: sample text, so the tree needs no editor. */
@Composable
internal fun PreviewNoteContent(path: RelativePath?) {
    Text(
        path?.nameWithoutExtension.orEmpty() + "\n\n" + PREVIEW_BODY,
        style = MaterialTheme.typography.bodyLarge
    )
}
