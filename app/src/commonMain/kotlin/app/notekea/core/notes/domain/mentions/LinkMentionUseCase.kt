package app.notekea.core.notes.domain.mentions

import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.isWikiLinkable
import app.notekea.core.notes.domain.links.markdownLink
import app.notekea.core.notes.domain.nameKeyOf

/**
 * Turns unlinked mentions into `[[target]]`, or `[[target|words]]` when written differently, as short as stays
 * unambiguous; a Markdown link for a name a wiki link cannot hold. A place whose words no longer name its note is left,
 * and nothing is written to a file changed meanwhile.
 */
class LinkMentionUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase
) {
    /** [named] are the places in [source]'s body, by the note each names; null when none was linked. */
    suspend operator fun invoke(
        vaultPath: String,
        source: RelativePath,
        named: Map<RelativePath, IntRange>,
        notes: Map<RelativePath, NoteEntry>
    ): NoteRewrite? {
        val original = noteContentStore.read(vaultPath, source) ?: return null
        val document = NoteDocument.fromText(original)
        val resolver = LinkResolver(notes.keys)

        // From the last to the first, so the places found still hold.
        val body = named.entries.sortedByDescending { it.value.first }.fold(document.body) { body, (target, range) ->
            val words = notes[target]?.let { wordsNaming(it, body, range) } ?: return@fold body
            val link = linkTo(target, words, resolver.wikiTarget(target, source), source, isRow(body, range.first))
            body.replaceRange(range, link)
        }

        if (body == document.body) return null
        val rewrite = NoteRewrite(source, original, document.copy(body = body).toText())
        return applyLinkUpdates.ifUnchanged(vaultPath, rewrite)
    }

    private fun wordsNaming(note: NoteEntry, body: String, range: IntRange): String? {
        if (range.last >= body.length) return null
        val words = body.substring(range)
        val names = listOf(note.file.path.nameWithoutExtension) + note.metadata.aliases
        return words.takeIf { names.any { nameKeyOf(it.trim()) == nameKeyOf(words) } }
    }

    private fun isRow(body: String, offset: Int): Boolean {
        val line = body.substring(body.lineStartAt(offset), offset)
        return TableRow.opensRow(line.trimStart())
    }

    /** For a name that would end a wiki link early (`C# notes`), `[words](C%23%20notes.md)`. */
    private fun linkTo(
        target: RelativePath,
        words: String,
        wikiTarget: String,
        source: RelativePath,
        isInTable: Boolean
    ): String {
        if (!isWikiLinkable(wikiTarget)) {
            return markdownLink(words, target, source)
        }

        val bar = if (isInTable) {
            MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED
        } else {
            MarkdownSyntax.LINK_LABEL_SEPARATOR
        }

        return if (words == wikiTarget) "[[$wikiTarget]]" else "[[$wikiTarget$bar$words]]"
    }
}
