package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.text.NoteTextCache

internal class AttachedTexts(private val noteTextCache: NoteTextCache) {
    suspend fun of(vaultPath: String, note: NoteEntry, notes: Collection<NoteEntry>): ReadNote {
        val whole = noteTextCache.bodyOf(vaultPath, note).orEmpty()

        val original = WebSourcesFolder.originalStartIn(whole)
        val body = original?.let { whole.substring(it) } ?: whole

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

        val unread = targets
            .filter { found[it] == null }
            .map { it.target.substringAfterLast('/') }
            .filter { DocumentFormat.of(RelativePath(it)) != null } +
            read.filter { it.second.isBlank() }.map { it.first.name }

        val attached = read.filter { it.second.isNotBlank() }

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

    /** A bare name several documents share is the one beside the source, or none; never guessed. */
    private fun documentsOf(notes: Collection<NoteEntry>, source: RelativePath): (NoteLink) -> NoteEntry? {
        val byPath = notes.filter { DocumentFormat.of(it.file.path) != null }.associateBy { it.file.path }
        val resolver = LinkResolver.of(byPath.keys)

        return { link ->
            val path = resolver.resolve(link, source)?.target
            path?.takeIf { isNamed(it, link, source) || resolver.isUniqueName(it.name) }?.let { byPath[it] }
        }
    }

    private fun isNamed(path: RelativePath, link: NoteLink, source: RelativePath): Boolean =
        RelativePath.SEPARATOR in link.target ||
            path.folder == source.folder ||
            (link.kind != LinkKind.WIKI && !link.isEmbed && path.folder == RelativePath.ROOT)

    private companion object {
        const val MARKDOWN = "md"
        const val MAX_EXTENSION = 5
    }
}
