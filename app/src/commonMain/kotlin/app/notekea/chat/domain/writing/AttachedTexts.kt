package app.notekea.chat.domain.writing

import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.links.percentDecoded
import app.notekea.core.notes.domain.nameKeyOf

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

        val documents = targets
            .mapNotNull { target ->
                notes.firstOrNull {
                    it.file.path != note.file.path && isNamed(it, target)
                }
            }.distinct()

        val read = documents.map {
            it.file.path.name to noteTextCache.bodyOf(vaultPath, it).orEmpty()
        }

        val known = documents.mapTo(HashSet()) { nameKeyOf(it.file.path.name) }

        // A document attached that is not in the vault, or one with no text in it. A link to a note whose name has
        // a dot ("Dr. Who") and a picture are no documents, and are not said to be unread ones.
        val unread = targets
            .map { it.substringAfterLast('/') }
            .filter {
                DocumentFormat.of(RelativePath(it)) != null && nameKeyOf(it) !in known
            } +
            read.filter { it.second.isBlank() }.map { it.first }

        val attached = read.filter { it.second.isNotBlank() }

        // A note of embeds alone says nothing itself: with none of them read, it holds no text to work from.
        val own = body
            .takeIf {
                MarkdownPatterns.LINK.replace(it, "").isNotBlank()
            }.orEmpty()

        val text = own.trim() + attached.joinToString("") { (name, text) ->
            "\n\n## Attached document: $name\n\n${text.trim()}"
        }

        return ReadNote(
            text.trim(),
            attached.map { it.first },
            unread.distinct()
        )
    }

    // The files a note embeds or links, as written: `![[a.pdf]]`, `[[Folder/a.pdf|the contract]]`, `[x](a%20b.pdf)`.
    private fun targetsIn(body: String): List<String> {
        val wiki = MarkdownPatterns.notesLinkedIn(body)

        val inline = MarkdownPatterns.destinationsIn(text = body).map(::percentDecoded)

        return (wiki + inline)
            .map { it.trim() }
            .filter { target ->
                val extension = RelativePath.extensionOf(target)

                extension.isNotEmpty() &&
                    extension.length <= MAX_EXTENSION &&
                    !extension.equals(MARKDOWN, true) &&
                    !target.contains("://")
            }.distinct()
            .toList()
    }

    private fun isNamed(note: NoteEntry, target: String): Boolean {
        val path = note.file.path
        if (DocumentFormat.of(path = path) == null) return false

        return nameKeyOf(path.value) == nameKeyOf(target) ||
            nameKeyOf(path.name) == nameKeyOf(target.substringAfterLast('/'))
    }

    private companion object {
        const val MARKDOWN = "md"
        const val MAX_EXTENSION = 5
    }
}
