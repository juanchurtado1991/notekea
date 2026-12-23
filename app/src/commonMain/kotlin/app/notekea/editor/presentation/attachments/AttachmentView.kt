package app.notekea.editor.presentation.attachments

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedProblem

/** What the open note shows for one of its embeds. */
sealed interface AttachmentView {
    val embed: Embed

    /** A file of the vault; [image] is the picture itself, or the poster of a PDF or video, once read. */
    data class File(
        override val embed: Embed,
        val path: RelativePath,
        val image: ImageBitmap? = null
    ) : AttachmentView {
        val kind: AttachmentKind get() = AttachmentKind.of(path.name)
    }

    /** A file the vault does not have; another can take its place ([isLocatable]) only in the open note's own text. */
    data class Missing(
        override val embed: Embed,
        val isLocatable: Boolean = true
    ) : AttachmentView

    data class YouTube(
        override val embed: Embed,
        val id: String,
        val thumbnail: ImageBitmap?
    ) : AttachmentView

    data class Note(
        override val embed: Embed,
        val path: RelativePath,
        val text: String,
        val nested: List<AttachmentView> = emptyList()
    ) : AttachmentView

    /** Why an embedded note does not show; [path] is null for a missing one. */
    data class Notice(
        override val embed: Embed,
        val problem: EmbedProblem,
        val path: RelativePath? = null
    ) : AttachmentView
}
