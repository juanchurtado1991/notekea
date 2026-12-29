package app.notekea.chat.domain.writing

import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink

/**
 * A note read with the documents it attaches (`![[contract.pdf]]`), so the chat works from what a pasted PDF says
 * rather than the embed line.
 */
internal class AttachedTexts(private val noteTextCache: NoteTextCache) {
    /** [note]'s text and, under a heading each, the text of the documents among [notes] it attaches. */
    suspend fun of(vaultPath: String, note: NoteEntry, notes: Collection<NoteEntry>): ReadNote {
        val whole = noteTextCache.bodyOf(vaultPath, note).orEmpty()

        // A clipped page is read from the page's own text: the notes a model wrote about it above are no source
        // to answer or write from either.
        val original = WebSourcesFolder.originalStartIn(whole)
        val body = original?.let { whole.substring(it) } ?: whole

        // What it attaches is looked for in all of it: a document pasted above a clipped page's text is attached too.
        val targets = targetsIn(whole)
        val found = targets.associateWith(documentsOf(notes, note.file.path))

        val documents = found
            .values
            .filterNotNull()
            .filter { it.file.path != note.file.path }
            .distinct()

        val read = documents.map {
            it.file.path to noteTextCache.bodyOf(vaultPath, it).orEmpty()
        }

        // A document attached that is not in the vault, or one with no text in it. A link to a note whose name has
        // a dot ("Dr. Who") and a picture are no documents, and are not said to be unread ones.
        val unread = targets
            .filter { found[it] == null }
            .map { it.target.substringAfterLast('/') }
            .filter { DocumentFormat.of(RelativePath(it)) != null } +
            read.filter { it.second.isBlank() }.map { it.first.name }

        val attached = read.filter { it.second.isNotBlank() }

        // A note of embeds alone says nothing itself: with none of them read, it holds no text to work from.
        val own = body
            .takeIf {
                MarkdownPatterns.LINK.replace(it, "").isNotBlank()
            }.orEmpty()

        val text = own.trim() + attached.joinToString("") { (path, text) ->
            "\n\n## Attached document: ${path.name}\n\n${text.trim()}"
        }

        return ReadNote(
            text.trim(),
            attached.map { it.first },
            unread.distinct()
        )
    }

    // The files a note embeds or links, as written: `![[a.pdf]]`, `[[Folder/a.pdf|the contract]]`, `[x](a%20b.pdf)`.
    private fun targetsIn(body: String): List<NoteLink> {
        val wiki = MarkdownPatterns.notesLinkedIn(body).map { linkOf(it, LinkKind.WIKI) }
        val inline = MarkdownPatterns.destinationsIn(text = body).map { (address, isEmbed) ->
            linkOf(address, LinkKind.MARKDOWN_ENCODED, isEmbed)
        }

        return (wiki + inline)
            .filter { link ->
                val extension = RelativePath.extensionOf(link.target)

                extension.isNotEmpty() &&
                    extension.length <= MAX_EXTENSION &&
                    !extension.equals(MARKDOWN, true) &&
                    !link.target.contains("://")
            }.distinct()
            .toList()
    }

    private fun linkOf(written: String, kind: LinkKind, isEmbed: Boolean = false): NoteLink {
        val target = written.trim()
        return NoteLink(0, target.length, target, kind, isEmbed)
    }

    /**
     * The document a link of [source] leads to, as the app resolves it. A bare name several share is the one beside
     * [source], or none: which of them is not guessed.
     */
    private fun documentsOf(notes: Collection<NoteEntry>, source: RelativePath): (NoteLink) -> NoteEntry? {
        val byPath = notes.filter { DocumentFormat.of(it.file.path) != null }.associateBy { it.file.path }
        val resolver = LinkResolver.of(byPath.keys)

        return { link ->
            val path = resolver.resolve(link, source)?.target
            path?.takeIf { isNamed(it, link, source) || resolver.isUniqueName(it.name) }?.let { byPath[it] }
        }
    }

    // Whether [link] says where [path] is: by its folder, beside [source], or at the root for a Markdown link
    // that is no embed.
    private fun isNamed(path: RelativePath, link: NoteLink, source: RelativePath): Boolean =
        RelativePath.SEPARATOR in link.target ||
            path.folder == source.folder ||
            (link.kind != LinkKind.WIKI && !link.isEmbed && path.folder == RelativePath.ROOT)

    private companion object {
        const val MARKDOWN = "md"
        const val MAX_EXTENSION = 5
    }
}
