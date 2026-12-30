package app.notekea.editor.presentation.attachments

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedProblem

sealed interface AttachmentView {
    val embed: Embed

    data class File(
        override val embed: Embed,
        val path: RelativePath,
        val image: ImageBitmap? = null
    ) : AttachmentView {
        val kind: AttachmentKind get() = AttachmentKind.of(path.name)
    }

    data class Missing(override val embed: Embed, val isLocatable: Boolean = true) : AttachmentView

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

    data class Notice(
        override val embed: Embed,
        val problem: EmbedProblem,
        val path: RelativePath? = null
    ) : AttachmentView
}
