package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * Resolves links the way Obsidian does, among [notePaths] and [attachmentPaths], ignoring letter case. A wiki link with
 * a folder must match a path or the end of one ([wikiPath]); a bare name must match one note's name, the linking note's
 * folder winning. A Markdown link is read from the linking note's folder (not when it starts with `/`), then the root.
 */
class LinkResolver(
    notePaths: Collection<RelativePath>,
    attachmentPaths: Collection<RelativePath> = emptyList()
) {
    private val notes = notePaths.toSet()
    private val attachments = attachmentPaths.toSet()
    private val files = notes + attachments
    private val byLowerPath = files.associateBy { it.value.lowercase() }
    private val byLowerName = notePaths.groupBy { it.nameWithoutExtension.lowercase() }
    private val attachmentsByLowerName = attachmentPaths.groupBy { it.name.lowercase() }

    fun resolve(link: NoteLink, source: RelativePath): ResolvedLink? = when (link.kind) {
        LinkKind.WIKI -> {
            resolveWiki(link.target, source)?.let {
                ResolvedLink(it, false)
            }
        }

        LinkKind.MARKDOWN_ANGLE -> {
            resolveMarkdown(link.target, source)
        }

        LinkKind.MARKDOWN_ENCODED -> {
            resolveMarkdown(percentDecoded(link.target), source)
        }
    }

    /**
     * The note [link] leads to when read, not rewritten: the one [resolve] finds, or for a wiki link to a name several
     * notes share, the closest ([closestWiki]). Following it, backlinks and "Already linked" all agree on this note.
     */
    fun closest(
        link: NoteLink,
        source: RelativePath
    ): RelativePath? = resolve(link, source)?.target
        ?: closestWiki(target = link.target, source = source).takeIf { link.kind == LinkKind.WIKI }

    /**
     * The note a wiki link to [target] leads to when [resolve] finds no single one because several notes share its
     * name: the one in [source]'s folder, else the one closest to the vault root, else the first by path. Null when no
     * note matches. Only for reading a link: an ambiguous link is still never rewritten.
     */
    fun closestWiki(target: String, source: RelativePath): RelativePath? {
        val name = wikiPath(target, source)?.value?.lowercase() ?: return null

        val candidates = if (RelativePath.SEPARATOR in name) {
            val withExtension = name + RelativePath.MARKDOWN_EXTENSION

            notes.filter {
                val path = it.value.lowercase()

                path == withExtension ||
                    path.endsWith(RelativePath.SEPARATOR + withExtension)
            }
        } else {
            byLowerName[name].orEmpty()
        }

        return candidates.minWithOrNull(
            compareBy<RelativePath>(
                { it.parent != source.parent },
                { path ->
                    path.value.count {
                        it == RelativePath.SEPARATOR.single()
                    }
                },
                { it.value.lowercase() }
            )
        )
    }

    /** How a new wiki link to [path] is written: its name when that is unique in the vault, else its path. */
    fun wikiTarget(path: RelativePath): String = if (isUniqueName(path.nameWithoutExtension)) {
        path.nameWithoutExtension
    } else {
        withoutMarkdownExtension(path.value)
    }

    /** Whether a bare `[[name]]` would point to exactly one note or attachment. */
    fun isUniqueName(name: String): Boolean {
        val key = name.lowercase()
        return byLowerName[key].orEmpty().size + attachmentsByLowerName[key].orEmpty().size == 1
    }

    private fun resolveMarkdown(target: String, source: RelativePath): ResolvedLink? {
        // A leading "/" starts at the vault's root, never at the linking note's folder.
        val isFromRoot = target.startsWith(RelativePath.SEPARATOR)

        val fromSource = if (isFromRoot) {
            null
        } else {
            fileAt(source.folder, target)
        }

        if (fromSource != null) {
            return ResolvedLink(fromSource, true)
        }

        val fromRoot = fileAt(
            RelativePath.ROOT,
            target.removePrefix(RelativePath.SEPARATOR)
        )

        return (
            fromRoot ?: resolveWiki(target, source)
        )?.let { ResolvedLink(it, false) }
    }

    /**
     * The note or attachment [target] names read from [folder]: exactly as written, else ignoring letter case, and
     * for a target with no extension, the note it names (`[text](Note)` opens `Note.md`, as Obsidian does).
     */
    private fun fileAt(folder: RelativePath, target: String): RelativePath? {
        val path = resolvedFrom(folder, target) ?: return null

        val note = RelativePath(path.value + RelativePath.MARKDOWN_EXTENSION)
        val hasExtension = EXTENSION_MARK in path.name

        return listOfNotNull(path, note.takeUnless { hasExtension })
            .firstNotNullOfOrNull { candidate ->
                candidate.takeIf {
                    it in files
                } ?: byLowerPath[candidate.value.lowercase()]
            }
    }

    private fun resolveWiki(target: String, source: RelativePath): RelativePath? {
        val name = wikiPath(target, source)?.value?.lowercase() ?: return null
        return resolveWikiNote(name, source) ?: resolveWikiAttachment(name)
    }

    private fun resolveWikiNote(name: String, source: RelativePath): RelativePath? {
        if (RelativePath.SEPARATOR in name) {
            val withExtension = name + RelativePath.MARKDOWN_EXTENSION

            return byLowerPath[withExtension]
                ?: notes
                    .filter {
                        it
                            .value
                            .lowercase()
                            .endsWith(RelativePath.SEPARATOR + withExtension)
                    }.singleOrNull()
        }

        val candidates = byLowerName[name].orEmpty()

        return candidates.singleOrNull() ?: candidates.singleOrNull { it.parent == source.parent }
    }

    /** The attachment a wiki link or embed names, its extension written: `![[pic.png]]`, `![[assets/pic.png]]`. */
    private fun resolveWikiAttachment(name: String): RelativePath? {
        if (RelativePath.SEPARATOR !in name) return attachmentsByLowerName[name]?.singleOrNull()

        val suffix = RelativePath.SEPARATOR + name

        val exact = attachments.firstOrNull {
            it.value.lowercase() == name
        }

        return exact ?: attachments.singleOrNull { it.value.lowercase().endsWith(suffix) }
    }

    companion object {
        private const val EXTENSION_MARK = '.'

        fun withoutMarkdownExtension(target: String): String {
            val isMarkdown = target.endsWith(
                RelativePath.MARKDOWN_EXTENSION,
                true
            )

            if (!isMarkdown) return target

            return target.dropLast(RelativePath.MARKDOWN_EXTENSION.length)
        }
    }
}
