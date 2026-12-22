package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * Resolves links as Obsidian does, ignoring case. A wiki link with a folder matches a path or its end; a bare name
 * matches one note, the linking note's folder winning. A Markdown link is read from the linking note's folder (unless
 * it starts with `/`), then the root.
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
     * The note [link] opens: [resolve]'s, or for a name several notes share, [closestWiki]'s, so following, backlinks
     * and "Already linked" agree.
     */
    fun closest(
        link: NoteLink,
        source: RelativePath
    ): RelativePath? = resolve(link, source)?.target
        ?: closestWiki(target = link.target, source = source).takeIf { link.kind == LinkKind.WIKI }

    /**
     * Among notes sharing [target]'s name: the one in [source]'s folder, else the closest to the root, else the first
     * by path; null for none. For reading only: an ambiguous link is never rewritten.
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

    /** Its name when unique in the vault, else its path. */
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
     * Exactly as written, else ignoring case; a target without extension names a note (`[text](Note)` opens `Note.md`).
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

    /** Its extension written: `![[pic.png]]`, `![[assets/pic.png]]`. */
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
