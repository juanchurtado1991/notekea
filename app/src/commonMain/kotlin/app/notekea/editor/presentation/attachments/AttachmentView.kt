package app.notekea.editor.presentation.attachments

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedProblem

/**
 * One file embedded in the open note: [path] is null when missing; [problem] is what keeps an embedded note from
 * showing.
 */
data class AttachmentView(
    val embed: Embed,
    val kind: AttachmentKind,
    val path: RelativePath?,
    val image: ImageBitmap? = null,
    val isUnreadable: Boolean = false,
    val noteText: String? = null,
    val nested: List<AttachmentView> = emptyList(),
    val problem: EmbedProblem? = null,
    val location: String? = null,
    val youTubeId: String? = null
) {
    /** Shown as a picture: an image that was found, read and decoded. */
    val isPicture: Boolean get() = kind == AttachmentKind.IMAGE && image != null
}
