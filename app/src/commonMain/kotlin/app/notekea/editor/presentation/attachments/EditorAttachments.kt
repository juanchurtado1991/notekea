package app.notekea.editor.presentation.attachments

import androidx.compose.ui.graphics.ImageBitmap
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.YouTubeLinks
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
import kotlinx.coroutines.withContext

/**
 * The files and notes embedded in the open note of the vault at [vaultPath]: it finds them in the text, resolves them
 * among the vault's files, decodes the images (kept until their files change), reads the text an embedded note shows,
 * three notes deep at most, and attaches new files, giving the embed to write.
 */
class EditorAttachments(
    private val vaultPath: String,
    private val attachmentStore: AttachmentStore,
    private val vaultSettingsReader: VaultSettingsReader,
    private val attachFile: AttachFileUseCase,
    private val youTubeDetails: YouTubeDetails,
    private val dispatchers: AppDispatchers,
    private val filePosters: FilePosters = FilePosters { _, _ -> null }
) {
    private val embedFinder = EmbedFinder()
    private val embeddedNoteText = EmbeddedNoteText()
    private var files: List<RelativePath>? = null
    private var folderSetting: String? = null
    private val images = mutableMapOf<RelativePath, CachedImage>()

    // The pictures of the YouTube videos shown, by id: read from the app's data folder, never the network. Like the
    // images, only the note shown keeps them.
    private val youTubePictures = mutableMapOf<String, CachedImage>()

    // Counts the readings of a note's embeds, so a picture no reading has used since the last one is let go.
    private var reading = 0
    private var noteResolver: LinkResolver? = null
    private var noteResolverFiles: List<RelativePath>? = null

    /**
     * The files and notes embedded in [text] of [note], resolved, with the images read and each embedded note's own
     * embeds inside it, down to [EmbedProblem.MAX_EMBED_DEPTH] notes.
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
        val embeds = embedFinder.embeds(text, true)

        if (embeds.isEmpty()) return emptyList()

        val views = viewsAmong(vaultFiles(), embeds, note, chain)

        // A file or note added, moved or renamed outside Notekea since the last listing is found by listing again once.
        val isAnyMissing = views.any {
            it.path == null && it.kind != AttachmentKind.YOUTUBE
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

    /** The [embeds] of [note], resolved among [files]. */
    private suspend fun viewsAmong(
        files: List<RelativePath>,
        embeds: List<Embed>,
        note: RelativePath,
        chain: List<RelativePath>
    ): List<AttachmentView> {
        val resolver = AttachmentResolver(
            files,
            AttachmentFolder(setting = folderSetting).folderFor(note)
        )

        val notes = noteResolverOf(files)

        return embeds.mapNotNull { embed ->
            // A note embedded inside a sentence stays a link, so only notes on their own line are read.
            if (embed.isNote) {
                return@mapNotNull embed.takeIf { it.isOwnLine }?.let { noteView(it, notes, chain) }
            }

            YouTubeLinks.idOf(embed.target)?.let {
                return@mapNotNull AttachmentView(
                    embed,
                    AttachmentKind.YOUTUBE,
                    null,
                    youTubeId = it,
                    image = youTubePictureOf(it)
                )
            }

            fileView(
                embed,
                resolver.resolve(embed, note)
            )
        }
    }

    /** The vault's notes as links resolve them, built again only when the vault's files were listed again. */
    private fun noteResolverOf(files: List<RelativePath>): LinkResolver = noteResolver?.takeIf {
        noteResolverFiles === files
    }
        ?: LinkResolver(notePaths = files.filter { it.isMarkdown }).also {
            noteResolver = it
            noteResolverFiles = files
        }

    /** A file [embed] found at [path] (null when missing), with its picture read when it is an image. */
    private suspend fun fileView(embed: Embed, path: RelativePath?): AttachmentView {
        val kind = AttachmentKind.of(path?.name ?: embed.target)

        val image = when {
            path == null -> null

            kind == AttachmentKind.IMAGE -> imageOf(path)

            // A PDF's first page and a video's frame, once made ([makePosters]); the card shows without it until then.
            else -> images[path]?.also { images[path] = it.copy(reading) }?.image
        }

        val location = path
            ?.takeIf { kind == AttachmentKind.VIDEO }
            ?.let { "$vaultPath${RelativePath.SEPARATOR}${it.value}" }

        return AttachmentView(
            embed,
            path = path,
            kind = kind,
            image = image,
            location = location,
            isUnreadable = path != null &&
                kind == AttachmentKind.IMAGE &&
                image == null
        )
    }

    /**
     * The note [embed] shows inside the last note of [chain], with its text and that text's own embeds, or why it
     * cannot show it: missing, without the section, already in [chain] or too deep. Null for an embed of a section
     * of the same note (`![[#Heading]]`), which stays a link.
     */
    private suspend fun noteView(
        embed: Embed,
        notes: LinkResolver,
        chain: List<RelativePath>
    ): AttachmentView? {
        val name = MarkdownPatterns.noteOfTarget(embed.target)
        if (name.isBlank()) return null

        val view = AttachmentView(embed, AttachmentKind.NOTE, null)

        val path = notes.closestWiki(
            name,
            chain.last()
        )
            ?: return view.copy(problem = EmbedProblem.MISSING_NOTE)

        val problem = when {
            path in chain -> EmbedProblem.CIRCULAR
            chain.size >= EmbedProblem.MAX_EMBED_DEPTH + 1 -> EmbedProblem.TOO_DEEP
            else -> null
        }

        if (problem != null) {
            return view.copy(path = path, problem = problem)
        }

        val bytes = attachmentStore.read(vaultPath, path).valueOrNull()
            ?: return view.copy(problem = EmbedProblem.MISSING_NOTE)

        val text = textOf(bytes) ?: return view.copy(
            path = path,
            problem = EmbedProblem.UNREADABLE_NOTE
        )

        val shown = embeddedNoteText.of(text, embed.target)
            ?: return view.copy(path = path, problem = EmbedProblem.MISSING_SECTION)

        return view.copy(
            path = path,
            noteText = shown,
            nested = viewsIn(
                path,
                shown,
                chain + path
            )
        )
    }

    /** [bytes] as text; null when they are not UTF-8, as for the note itself. */
    private fun textOf(bytes: ByteArray): String? = try {
        bytes.decodeToString(throwOnInvalidSequence = true)
    } catch (_: CharacterCodingException) {
        null
    }

    /**
     * Attaches [source] to [note] and gives the embed to write for it, `![[name.png]]` or with its path, with [width]
     * when given. A new image ([withDefaultWidth]) gets a width the user sees and can change: its own, at most
     * [DEFAULT_IMAGE_WIDTH], so a small picture is never stretched.
     */
    suspend fun attach(
        note: RelativePath,
        source: AttachmentSource,
        width: Int? = null,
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
            val shownWidth = width ?: if (withDefaultWidth) defaultWidth(attached.value) else null

            Outcome.Success(
                EmbedText(files = vaultFiles(true)).of(
                    attached.value,
                    shownWidth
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

    /** The vault's files other than notes, listed again: one may have been added outside Notekea. */
    suspend fun files(): List<RelativePath> = vaultFiles(true)

    /** The embed of the vault's file [path], `![[name]]` or with its path when another file has its name. */
    suspend fun embedOf(path: RelativePath): String {
        val embeds = EmbedText(vaultFiles())
        return embeds.of(path)
    }

    /** A pasted image, named as Obsidian names it. */
    fun pastedImage(bytes: ByteArray): AttachmentSource = attachFile.pastedImage(bytes)

    /** Lists the vault's files again, and forgets the pictures, after the vault changed outside Notekea. */
    fun forgetFiles() {
        files = null
        images.clear()
    }

    private suspend fun vaultFiles(refresh: Boolean = false): List<RelativePath> {
        if (refresh || files == null) {
            folderSetting = vaultSettingsReader.attachmentFolderPath(vaultPath)

            // A listing that failed says nothing about the vault: the last one stays, and the next reading tries again.
            attachmentStore
                .files(vaultPath)
                .valueOrNull()
                ?.let { files = it }
        }

        return files.orEmpty()
    }

    /**
     * Makes the pictures [views] are still without: a PDF's first page, a video's frame ([FilePosters], slow the first
     * time). True when one was made, so the note's embeds are read again to show it.
     */
    suspend fun makePosters(views: List<AttachmentView>): Boolean {
        val missing = views
            .flatMap {
                listOf(it) + it.nested
            }.mapNotNull {
                it.path?.takeIf { path ->
                    it.image == null && FilePosters.has(path)
                }
            }.distinct()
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

    /** The picture at [path], decoded once and kept while the notes read use it (null when it cannot be read). */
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

    companion object {
        /** The widest a new image is embedded, in the note's units (dp), so it fits beside the text it belongs to. */
        const val DEFAULT_IMAGE_WIDTH = 400

        // As wide as a picture is ever drawn on a dense screen: an embedded image, and a card's small one.
        private const val IMAGE_PIXELS = 2_400
        private const val CARD_PIXELS = 960
    }
}
