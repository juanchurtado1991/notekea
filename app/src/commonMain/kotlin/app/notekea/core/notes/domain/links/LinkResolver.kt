package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.AttachmentFolder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * Resolves links as Obsidian does, by [nameKeyOf]. A wiki link with a folder matches a path or its end; a bare name
 * matches one note, the linking note's folder winning; a relative one is first the note at that very place. A Markdown
 * link is read from the linking note's folder (unless it starts with `/`), then the root. Of the attachments that share
 * a bare name, a wiki link or an embed is to the one in the note's folder, else in its [attachmentFolder], else the
 * closest to the root.
 */
class LinkResolver(
    notePaths: Collection<RelativePath>,
    attachmentPaths: Collection<RelativePath> = emptyList(),
    private val attachmentFolder: AttachmentFolder = AttachmentFolder()
) {
    private val notes = notePaths.toSet()
    private val attachments = attachmentPaths.toSet()
    private val files = notes + attachments
    private val byPath = files.associateBy { nameKeyOf(it.value) }
    private val byName = notes.groupBy { nameKeyOf(it.nameWithoutExtension) }
    private val attachmentsByName = attachments.groupBy { nameKeyOf(it.name) }

    fun resolve(link: NoteLink, source: RelativePath): ResolvedLink? = when (link.kind) {
        LinkKind.WIKI -> {
            resolveWiki(link.target, source)?.let {
                ResolvedLink(it, false)
            }
        }

        LinkKind.MARKDOWN_ANGLE -> {
            resolveMarkdown(link.target, source, link.isEmbed)
        }

        LinkKind.MARKDOWN_ENCODED -> {
            resolveMarkdown(percentDecoded(link.target), source, link.isEmbed)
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
     * by path; null for none. A rename leaves such a link; a move rewrites it when it would open another.
     */
    fun closestWiki(target: String, source: RelativePath): RelativePath? {
        val name = wikiPath(target, source)?.let { nameKeyOf(it.value) } ?: return null
        relativeFile(target, name)?.takeIf { it in notes }?.let { return it }

        val candidates = if (RelativePath.SEPARATOR in name) {
            val withExtension = name + RelativePath.MARKDOWN_EXTENSION

            notes.filter {
                val path = nameKeyOf(it.value)

                path == withExtension ||
                    path.endsWith(RelativePath.SEPARATOR + withExtension)
            }
        } else {
            byName[name].orEmpty()
        }

        return closestOf(candidates, listOf(source.folder))
    }

    /** Of [candidates], one in the first of [folders] that has any, else the closest to the root. */
    private fun closestOf(candidates: List<RelativePath>, folders: List<RelativePath>): RelativePath? =
        candidates.minWithOrNull(
            compareBy<RelativePath>(
                { path -> folders.indexOf(path.folder).let { if (it < 0) folders.size else it } },
                { path ->
                    path.value.count {
                        it == RelativePath.SEPARATOR.single()
                    }
                },
                { nameKeyOf(it.value) }
            )
        )

    /**
     * The link of [source] to [path]: `[[name]]`, or a Markdown one when a wiki link cannot hold the name (`C# notes`).
     */
    fun linkTo(path: RelativePath, source: RelativePath): String {
        val target = wikiTarget(path, source)
        return if (isWikiLinkable(target)) "[[$target]]" else markdownLink(path.nameWithoutExtension, path, source)
    }

    /** How a wiki link of [source] names [path]: its name when nothing else in the vault has it, else [wikiPathTo]. */
    fun wikiTarget(
        path: RelativePath,
        source: RelativePath
    ): String = if (named(path.nameWithoutExtension).singleOrNull() == path) {
        path.nameWithoutExtension
    } else {
        wikiPathTo(path, source)
    }

    /**
     * [path] from the vault's root. A top-level note's is its bare name, which opens a note of that name in [source]'s
     * folder: where it does not lead to it, the path is relative to that folder.
     */
    fun wikiPathTo(path: RelativePath, source: RelativePath): String {
        val fromRoot = path.bare()
        val isExact = RelativePath.SEPARATOR in fromRoot || resolveWiki(fromRoot, source) == path
        return if (isExact) fromRoot else relativeWiki(source.folder, path)
    }

    /** Whether a Markdown link of a note in [folder] finds [target] there. */
    fun hasFile(folder: RelativePath, target: String): Boolean = fileAt(folder, target) != null

    /** Whether a bare `[[name]]` would point to exactly one note or attachment. */
    fun isUniqueName(name: String): Boolean = named(name).size == 1

    private fun named(name: String): List<RelativePath> {
        val key = nameKeyOf(name)
        return byName[key].orEmpty() + attachmentsByName[key].orEmpty()
    }

    private fun resolveMarkdown(target: String, source: RelativePath, isEmbed: Boolean): ResolvedLink? {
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

        val elsewhere = sharedAttachment(nameKeyOf(target), source).takeIf { isEmbed }
            ?: fileAt(RelativePath.ROOT, target.removePrefix(RelativePath.SEPARATOR))
            ?: resolveWiki(target, source)

        return elsewhere?.let { ResolvedLink(it, false) }
    }

    /** Exactly as written, else ignoring case; else the note of that name (`[text](Note)` opens `Note.md`). */
    private fun fileAt(folder: RelativePath, target: String): RelativePath? {
        val path = resolvedFrom(folder, target) ?: return null

        val note = RelativePath(
            RelativePath.withoutMarkdownExtension(path.value) + RelativePath.MARKDOWN_EXTENSION
        )

        return listOf(path, note)
            .firstNotNullOfOrNull { candidate ->
                candidate.takeIf {
                    it in files
                } ?: byPath[nameKeyOf(candidate.value)]
            }
    }

    private fun resolveWiki(target: String, source: RelativePath): RelativePath? {
        val name = wikiPath(target, source)?.let { nameKeyOf(it.value) } ?: return null
        return relativeFile(target, name) ?: resolveWikiNote(name, source) ?: resolveWikiAttachment(name, source)
    }

    /** What is at the very place a relative [target] names, whose path is [key]; null for a target of another kind. */
    private fun relativeFile(target: String, key: String): RelativePath? = if (isRelativeWiki(target)) {
        byPath[key + RelativePath.MARKDOWN_EXTENSION] ?: byPath[key]
    } else {
        null
    }

    private fun resolveWikiNote(name: String, source: RelativePath): RelativePath? {
        if (RelativePath.SEPARATOR in name) {
            val withExtension = name + RelativePath.MARKDOWN_EXTENSION

            return byPath[withExtension]
                ?: notes
                    .filter {
                        nameKeyOf(it.value).endsWith(RelativePath.SEPARATOR + withExtension)
                    }.singleOrNull()
        }

        val candidates = byName[name].orEmpty()

        return candidates.singleOrNull() ?: candidates.singleOrNull { it.parent == source.parent }
    }

    /** Its extension written: `![[pic.png]]`, `![[assets/pic.png]]`. */
    private fun resolveWikiAttachment(name: String, source: RelativePath): RelativePath? {
        if (RelativePath.SEPARATOR !in name) return sharedAttachment(name, source)

        return byPath[name]?.takeIf { it in attachments }
            ?: attachmentsByName[name.substringAfterLast(RelativePath.SEPARATOR)]
                .orEmpty()
                .singleOrNull { nameKeyOf(it.value).endsWith(RelativePath.SEPARATOR + name) }
    }

    private fun sharedAttachment(name: String, source: RelativePath): RelativePath? =
        closestOf(attachmentsByName[name].orEmpty(), listOf(source.folder, attachmentFolder.folderFor(source)))

    companion object {
        /** Over [files], the vault's notes and its other files: only a note is linked without its extension. */
        fun of(files: Collection<RelativePath>): LinkResolver {
            val (notes, attachments) = files.partition { it.isMarkdown }
            return LinkResolver(notes, attachments)
        }
    }
}
