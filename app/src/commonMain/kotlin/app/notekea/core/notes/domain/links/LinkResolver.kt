package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.attachments.AttachmentFolder

/**
 * Obsidian's rules: a bare name prefers the linking note's folder; attachments also the attachment folder, then the
 * root.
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

    fun closest(link: NoteLink, source: RelativePath): RelativePath? = resolve(link, source)?.target
        ?: closestWiki(target = link.target, source = source).takeIf { link.kind == LinkKind.WIKI }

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

    fun linkTo(path: RelativePath, source: RelativePath): String {
        val target = wikiTarget(path, source)
        return if (isWikiLinkable(target)) "[[$target]]" else markdownLink(path.nameWithoutExtension, path, source)
    }

    fun wikiTarget(
        path: RelativePath,
        source: RelativePath
    ): String = if (named(path.nameWithoutExtension).singleOrNull() == path) {
        path.nameWithoutExtension
    } else {
        wikiPathTo(path, source)
    }

    /** A top-level note's bare name opens a same-named note in [source]'s folder, so the path may be relative. */
    fun wikiPathTo(path: RelativePath, source: RelativePath): String {
        val fromRoot = path.bare()
        val isExact = RelativePath.SEPARATOR in fromRoot || resolveWiki(fromRoot, source) == path
        return if (isExact) fromRoot else relativeWiki(source.folder, path)
    }

    fun hasFile(folder: RelativePath, target: String): Boolean = fileAt(folder, target) != null

    fun isUniqueName(name: String): Boolean = named(name).size == 1

    private fun named(name: String): List<RelativePath> {
        val key = nameKeyOf(name)
        return byName[key].orEmpty() + attachmentsByName[key].orEmpty()
    }

    private fun resolveMarkdown(target: String, source: RelativePath, isEmbed: Boolean): ResolvedLink? {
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

    private fun fileAt(folder: RelativePath, target: String): RelativePath? {
        val path = resolvedFrom(folder, target) ?: return null

        val note = RelativePath(RelativePath.withoutMarkdownExtension(path.value) + RelativePath.MARKDOWN_EXTENSION)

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
        fun of(files: Collection<RelativePath>): LinkResolver {
            val (notes, attachments) = files.partition { it.isMarkdown }
            return LinkResolver(notes, attachments)
        }
    }
}
