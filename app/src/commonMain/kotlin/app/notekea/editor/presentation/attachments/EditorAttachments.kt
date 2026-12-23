package app.notekea.editor.presentation.attachments

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultListing
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.presentation.designsystem.images.decodedImage
import app.notekea.editor.domain.AttachFileUseCase
import app.notekea.editor.domain.AttachmentFolder
import app.notekea.editor.domain.AttachmentResolver
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedFinder
import app.notekea.editor.domain.EmbedProblem
import app.notekea.editor.domain.EmbedText
import app.notekea.editor.domain.EmbeddedNoteText
import app.notekea.editor.domain.FilePosters
import app.notekea.editor.domain.YouTubeDetails

/**
 * The files and notes embedded in the open note: finds them in the text, resolves them, decodes the images (kept until
 * their files change), reads embedded notes three deep at most, and attaches new files.
 */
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
    private var folderSetting: String? = null
    private val images = mutableMapOf<RelativePath, CachedImage>()

    // The pictures of the YouTube videos shown, by id: read from the app's data folder, never the network. Like the
    // images, only the note shown keeps them.
    private val youTubePictures = mutableMapOf<String, CachedImage>()

    // Counts the readings of a note's embeds, so a picture no reading has used since the last one is let go.
    private var reading = 0

    /**
     * The files and notes embedded in [text] of [note], resolved, each embedded note with its own embeds, down to
     * [EmbedProblem.MAX_EMBED_DEPTH] notes.
     */
    suspend fun viewsOf(note: RelativePath, text: String): List<AttachmentView> {
        val current = ++reading

        val views = viewsIn(note, text, listOf(note))

        // Only the pictures this note shows stay decoded: the notes shown before keep nothing in memory. A reading
        // started meanwhile (the text changed again) prunes for itself.
        if (reading == current) {
            images.values.removeAll { it.reading < current }
            youTubePictures.values.removeAll { it.reading < current }
        }

        return views
    }

    /** The embeds of [text], written in [note]; [chain] holds the notes shown around it, [note] last. */
    private suspend fun viewsIn(
        note: RelativePath,
        text: String,
        chain: List<RelativePath>
    ): List<AttachmentView> {
        val embeds = embedFinder.embeds(text)

        if (embeds.isEmpty()) return emptyList()

        val views = viewsAmong(vaultFiles(), embeds, note, chain)

        // A file or note added, moved or renamed outside Notekea since the last listing is found by listing again once.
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

    /** The [embeds] of [note], resolved among the files of [vault]. */
    private suspend fun viewsAmong(
        vault: ListedFiles,
        embeds: List<Embed>,
        note: RelativePath,
        chain: List<RelativePath>
    ): List<AttachmentView> {
        val resolver = AttachmentResolver(
            vault.files,
            AttachmentFolder(setting = folderSetting).folderFor(note)
        )

        return embeds.mapNotNull { embed ->
            val videoId = YouTubeLinks.idOf(embed.target)
            val file = resolver.resolve(embed, note)

            when {
                videoId != null -> AttachmentView.YouTube(embed, videoId, youTubePictureOf(videoId))
                file != null -> AttachmentView.File(embed, file, pictureOf(file))
                else -> noteView(embed, vault.notes, chain)
            }
        }
    }

    /** The picture of the file at [path]: an image read, or the poster of a PDF or video once made ([makePosters]). */
    private suspend fun pictureOf(path: RelativePath): ImageBitmap? =
        if (AttachmentKind.of(path.name) == AttachmentKind.IMAGE) {
            imageOf(path)
        } else {
            images[path]?.also { images[path] = it.copy(reading) }?.image
        }

    /**
     * The note [embed], which names no file of the vault, shows inside the last note of [chain], or why it cannot be
     * shown. Null for what stays a link: a note embedded in a sentence and a section of the same note
     * (`![[#Heading]]`).
     */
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
        val bytes = attachmentStore.read(vaultPath, path).valueOrNull()
            ?: return AttachmentView.Notice(embed, EmbedProblem.MISSING_NOTE)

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

    /** [bytes] as text; null when they are not UTF-8. */
    private fun textOf(bytes: ByteArray): String? = try {
        bytes.decodeToString(throwOnInvalidSequence = true)
    } catch (_: CharacterCodingException) {
        null
    }

    /**
     * Attaches [source] to [note] and gives the embed to write, with the caption and width of the one it [replaced]. A
     * new image ([withDefaultWidth]) gets a visible width: its own, at most [DEFAULT_IMAGE_WIDTH], so a small picture
     * is never stretched.
     */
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
                EmbedText(vaultFiles(true).files).of(
                    attached.value,
                    note,
                    width,
                    replaced?.label
                )
            )
        }
    }

    /** The width a new image is embedded at: its own, at most [DEFAULT_IMAGE_WIDTH]; null for other files. */
    private suspend fun defaultWidth(path: RelativePath): Int? = if (AttachmentKind.of(
            name = path.name
        ) == AttachmentKind.IMAGE
    ) {
        imageOf(path)?.width?.coerceAtMost(maximumValue = DEFAULT_IMAGE_WIDTH)
    } else {
        null
    }

    /** The vault's files other than notes, listed again, as one may have been added outside Notekea. */
    suspend fun files(): List<RelativePath> = vaultFiles(true).files

    /** The embed in [note] of the vault's file [path]: `![[name]]`, or with its path when another file has its name. */
    suspend fun embedOf(path: RelativePath, note: RelativePath): String {
        val embeds = EmbedText(vaultFiles().files)
        return embeds.of(path, note)
    }

    /** Lists the vault's files again and forgets the pictures, after the vault changed outside Notekea. */
    fun forgetFiles() {
        listed = null
        images.clear()
    }

    private suspend fun vaultFiles(refresh: Boolean = false): ListedFiles {
        if (refresh || listed == null) {
            folderSetting = vaultSettingsReader.attachmentFolderPath(vaultPath)

            // A listing that failed says nothing about the vault: the last one stays, and the next reading tries again.
            noteScanner
                .scan(vaultPath)
                .valueOrNull()
                ?.let { listed = ListedFiles(it) }
        }

        return listed ?: ListedFiles(VaultListing(emptySet(), emptyList()))
    }

    /**
     * Makes the posters [views] still lack ([FilePosters], slow the first time); true when one was made, so the embeds
     * are read again to show it.
     */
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

    /** The YouTube picture of [id], decoded once and kept while notes use it; null when it cannot be read. */
    private suspend fun youTubePictureOf(id: String): ImageBitmap? {
        // A picture not there yet (its title and picture are still on their way) is asked for again next time.
        val image = youTubePictures[id]?.image ?: youTubeDetails
            .thumbnail(id)
            ?.let {
                decodedImage(it, dispatchers.default, CARD_PIXELS)
            } ?: return null

        youTubePictures[id] = CachedImage(reading, image)

        return image
    }

    private suspend fun imageOf(path: RelativePath): ImageBitmap? {
        val cached = images[path] ?: CachedImage(
            reading,
            decodeImage(path)
        )

        images[path] = cached.copy(reading)

        return cached.image
    }

    private suspend fun decodeImage(path: RelativePath): ImageBitmap? {
        val bytes = attachmentStore.read(vaultPath, path).valueOrNull()

        return bytes?.let {
            decodedImage(it, dispatchers.default, IMAGE_PIXELS)
        }
    }

    /** A decoded picture, and the reading of a note's embeds that last used it. */
    private data class CachedImage(
        val reading: Int,
        val image: ImageBitmap?
    )

    /** The vault as last listed: its files that are not notes, and its notes as links resolve them. */
    private class ListedFiles(listing: VaultListing) {
        val files = listing.attachments.map { it.path }
        val notes by lazy { LinkResolver(listing.files.map { it.path }) }
    }

    companion object {
        /** The widest a new image is embedded, in dp, so it fits beside its text. */
        const val DEFAULT_IMAGE_WIDTH = 400

        // As wide as a picture is ever drawn on a dense screen: an embedded image, and a card's small one.
        private const val IMAGE_PIXELS = 2_400
        private const val CARD_PIXELS = 960
    }
}
