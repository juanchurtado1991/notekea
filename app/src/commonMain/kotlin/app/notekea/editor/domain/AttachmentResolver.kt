package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.isRelativeWiki
import app.notekea.core.notes.domain.links.resolvedFrom
import app.notekea.core.notes.domain.nameKeyOf

/**
 * Finds the file an [Embed] shows among [files] as Obsidian does, by [nameKeyOf]: a target with a folder is a path from
 * the vault root (a Markdown link tries the note's folder first, a relative one is read from it); a bare name is looked
 * for in the note's folder, the attachments folder, then anywhere, shortest path first.
 */
class AttachmentResolver(
    files: Collection<RelativePath>,
    private val attachmentFolder: RelativePath
) {
    private val byPath = files.associateBy { nameKeyOf(it.value) }
    private val byName = files.groupBy { nameKeyOf(it.name) }

    fun resolve(embed: Embed, note: RelativePath): RelativePath? {
        val target = MarkdownPatterns.noteOfTarget(embed.target).trim()

        val noteFolder = note.folder

        if (embed.kind == EmbedKind.MARKDOWN) {
            resolvedFrom(noteFolder, target)?.let { find(it) }?.let {
                return it
            }
        }

        if (RelativePath.SEPARATOR in target) {
            return resolvedFrom(
                if (isRelativeWiki(target)) noteFolder else RelativePath.ROOT,
                target
            )?.let { find(it) }
        }

        val candidates = byName[nameKeyOf(target)].orEmpty()

        return candidates.minWithOrNull(
            compareBy<RelativePath>(
                { it.parent != noteFolder },
                { it.parent != attachmentFolder },
                { path ->
                    path.value.count {
                        it == RelativePath.SEPARATOR.single()
                    }
                },
                { nameKeyOf(it.value) }
            )
        )
    }

    private fun find(path: RelativePath): RelativePath? = byPath[nameKeyOf(path.value)]
}
