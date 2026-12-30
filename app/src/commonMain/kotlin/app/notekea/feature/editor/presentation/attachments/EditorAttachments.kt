package app.notekea.feature.editor.presentation.attachments

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.designsystem.images.decodedImage
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.attachments.AttachmentFolder
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.attachments.AttachmentStore
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.files.VaultListing
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.feature.editor.domain.attachments.AttachFileUseCase
import app.notekea.feature.editor.domain.attachments.AttachmentSource
import app.notekea.feature.editor.domain.attachments.FilePosters
import app.notekea.feature.editor.domain.attachments.YouTubeDetails
import app.notekea.feature.editor.domain.embeds.Embed
import app.notekea.feature.editor.domain.embeds.EmbedFinder
import app.notekea.feature.editor.domain.embeds.EmbedProblem
import app.notekea.feature.editor.domain.embeds.EmbedText
import app.notekea.feature.editor.domain.embeds.EmbeddedNoteText

class EditorAttachments(
    private val vaultPath: String,
    private val noteScanner: NoteScanner,
    private val attachmentStore: AttachmentStore,
    private val vaultSettingsReader: VaultSettingsReader,
    private val attachFile: AttachFileUseCase,
    private val youTubeDetails: YouTubeDetails,
    private val dispatchers: AppDispatchers,
    private val filePosters: FilePosters = FilePosters { _, _ -> null }
) {
    private val embedFinder = EmbedFinder()
    private val embeddedNoteText = EmbeddedNoteText()
    private var listed: ListedFiles? = null
    private val images = mutableMapOf<RelativePath, CachedImage>()

    private val youTubePictures = mutableMapOf<String, CachedImage>()

    private var reading = 0

    suspend fun viewsOf(note: RelativePath, text: String): List<AttachmentView> {
        val current = ++reading

        val views = viewsIn(note, text, listOf(note))

        // Images of earlier notes are dropped; a reading started meanwhile prunes for itself.
        if (reading == current) {
            images.values.removeAll { it.reading < current }
            youTubePictures.values.removeAll { it.reading < current }
        }

        return views
    }

    private suspend fun viewsIn(
        note: RelativePath,
        text: String,
        chain: List<RelativePath>
    ): List<AttachmentView> {
        val embeds = embedFinder.embeds(text)

        if (embeds.isEmpty()) return emptyList()

        val views = viewsAmong(vaultFiles(), embeds, note, chain)

        // Files added or renamed outside Notekea since the last listing are found by listing again once.
        val isAnyMissing = views.any {
            it is AttachmentView.Missing || (it is AttachmentView.Notice && it.path == null)
        }

        return if (isAnyMissing) {
            viewsAmong(
                vaultFiles(true),
                embeds,
                note,
                chain
            )
        } else {
            views
        }
    }

    private suspend fun viewsAmong(
        vault: ListedFiles,
        embeds: List<Embed>,
        note: RelativePath,
        chain: List<RelativePath>
    ): List<AttachmentView> {
        return embeds.mapNotNull { embed ->
            val videoId = YouTubeLinks.idOf(embed.target)
            val file = embed.fileAmong(vault.attachments, note)

            when {
                videoId != null -> AttachmentView.YouTube(embed, videoId, youTubePictureOf(videoId))
                file != null -> AttachmentView.File(embed, file, pictureOf(file))
                else -> noteView(embed, vault.notes, chain)
            }
        }
    }

    private suspend fun pictureOf(path: RelativePath): ImageBitmap? =
        if (AttachmentKind.of(path.name) == AttachmentKind.IMAGE) {
            imageOf(path)
        } else {
            images[path]?.also { images[path] = it.copy(reading) }?.image
        }

    private suspend fun noteView(
        embed: Embed,
        notes: LinkResolver,
        chain: List<RelativePath>
    ): AttachmentView? {
        val name = MarkdownPatterns.noteOfTarget(embed.target)
        val path = notes.closestWiki(name, chain.last())
        val isLink = !embed.isOwnLine || name.isBlank()

        return when {
            path == null && EmbedTarget.isFile(embed.target) -> AttachmentView.Missing(embed, chain.size == 1)
            isLink -> null
            path == null -> AttachmentView.Notice(embed, EmbedProblem.MISSING_NOTE)
            path in chain -> AttachmentView.Notice(embed, EmbedProblem.CIRCULAR, path)
            chain.size > EmbedProblem.MAX_EMBED_DEPTH -> AttachmentView.Notice(embed, EmbedProblem.TOO_DEEP, path)
            else -> readNoteView(embed, path, chain)
        }
    }

    private suspend fun readNoteView(
        embed: Embed,
        path: RelativePath,
        chain: List<RelativePath>
    ): AttachmentView {
        val bytes = when (val read = attachmentStore.read(vaultPath, path)) {
            is Outcome.Success -> read.value
            is Outcome.Failure -> return unreadNotice(embed, path, read.error)
        }

        val text = textOf(bytes)
            ?: return AttachmentView.Notice(embed, EmbedProblem.UNREADABLE_NOTE, path)

        val shown = embeddedNoteText.of(text, embed.target)
            ?: return AttachmentView.Notice(embed, EmbedProblem.MISSING_SECTION, path)

        return AttachmentView.Note(
            embed,
            path,
            shown,
            viewsIn(
                path,
                shown,
                chain + path
            )
        )
    }

    private fun unreadNotice(embed: Embed, path: RelativePath, error: NotesError): AttachmentView.Notice =
        if (error is NotesError.EntryMissing) {
            AttachmentView.Notice(embed, EmbedProblem.MISSING_NOTE)
        } else {
            AttachmentView.Notice(embed, EmbedProblem.READ_FAILED, path)
        }

    private fun textOf(bytes: ByteArray): String? = try {
        bytes.decodeToString(throwOnInvalidSequence = true)
    } catch (_: CharacterCodingException) {
        null
    }

    /** A new image gets its own width, at most the default, so a small picture is never stretched. */
    suspend fun attach(
        note: RelativePath,
        source: AttachmentSource,
        replaced: Embed? = null,
        withDefaultWidth: Boolean = false
    ): Outcome<String, NotesError> = when (
        val attached = attachFile(
            vaultPath,
            note,
            source
        )
    ) {
        is Outcome.Failure -> {
            attached
        }

        is Outcome.Success -> {
            val width = replaced?.width ?: if (withDefaultWidth) defaultWidth(attached.value) else null

            Outcome.Success(
                vaultFiles(true).embeds.of(
                    attached.value,
                    note,
                    width,
                    replaced?.label
                )
            )
        }
    }

    private suspend fun defaultWidth(path: RelativePath): Int? = if (AttachmentKind.of(
            name = path.name
        ) == AttachmentKind.IMAGE
    ) {
        imageOf(path)?.width?.coerceAtMost(maximumValue = DEFAULT_IMAGE_WIDTH)
    } else {
        null
    }

    suspend fun files(): List<RelativePath> = vaultFiles(true).files

    suspend fun embedOf(path: RelativePath, note: RelativePath): String {
        return vaultFiles().embeds.of(path, note)
    }

    fun forgetFiles() {
        listed = null
        images.clear()
    }

    /** A video shown before the tool that makes pictures was here gets another try. */
    fun forgetMissingPictures() {
        images.values.removeAll { it.image == null }
    }

    private suspend fun vaultFiles(refresh: Boolean = false): ListedFiles {
        if (refresh || listed == null) {
            val attachmentFolder = AttachmentFolder(vaultSettingsReader.attachmentFolderPath(vaultPath))

            // A failed listing says nothing about the vault: the last one stays and the next reading retries.
            noteScanner
                .scan(vaultPath)
                .valueOrNull()
                ?.let { listed = ListedFiles(it, attachmentFolder) }
        }

        return listed ?: ListedFiles(VaultListing(emptySet(), emptyList()), AttachmentFolder())
    }

    suspend fun makePosters(views: List<AttachmentView>): Boolean {
        val missing = views
            .flatMap {
                listOf(it) + (it as? AttachmentView.Note)?.nested.orEmpty()
            }.filterIsInstance<AttachmentView.File>()
            .filter {
                it.image == null && FilePosters.has(it.path)
            }.map { it.path }
            .distinct()
            .filterNot {
                it in images
            }

        missing.forEach { path ->
            val poster = filePosters.of(vaultPath, path)

            images[path] = CachedImage(
                reading,
                poster?.let {
                    decodedImage(
                        it,
                        dispatchers.default,
                        CARD_PIXELS
                    )
                }
            )
        }

        return missing.any {
            images[it]?.image != null
        }
    }

    private suspend fun youTubePictureOf(id: String): ImageBitmap? {
        // A picture not there yet (still on its way) is asked for again next time.
        val image = youTubePictures[id]?.image ?: youTubeDetails
            .thumbnail(id)
            ?.let {
                decodedImage(it, dispatchers.default, CARD_PIXELS)
            } ?: return null

        youTubePictures[id] = CachedImage(reading, image)

        return image
    }

    private suspend fun imageOf(path: RelativePath): ImageBitmap? {
        val cached = images[path] ?: CachedImage(reading, decodeImage(path))

        images[path] = cached.copy(reading)

        return cached.image
    }

    private suspend fun decodeImage(path: RelativePath): ImageBitmap? {
        val bytes = attachmentStore.read(vaultPath, path).valueOrNull()

        return bytes?.let {
            decodedImage(it, dispatchers.default, IMAGE_PIXELS)
        }
    }

    private data class CachedImage(val reading: Int, val image: ImageBitmap?)

    private class ListedFiles(listing: VaultListing, attachmentFolder: AttachmentFolder) {
        val files = listing.attachments.map { it.path }
        val attachments by lazy { LinkResolver(emptyList(), files, attachmentFolder) }
        val embeds by lazy { EmbedText(files, attachmentFolder) }
        val notes by lazy { LinkResolver(listing.files.map { it.path }) }
    }

    companion object {
        const val DEFAULT_IMAGE_WIDTH = 400

        private const val IMAGE_PIXELS = 2_400
        private const val CARD_PIXELS = 960
    }
}
