package app.notekea.clips.domain

import app.notekea.core.domain.Fnv1a

/**
 * What a clipped note says of its article, in the property `article-hash`: the [version] of the extractor that read it,
 * the hash of the article it [kept], null when it was not said, and the hash of what its [page] gave when read last,
 * null when it is the article kept.
 */
internal data class ArticleMark(
    val version: Int = FIRST_VERSION,
    val kept: String? = null,
    val page: String? = null
) {
    /** Whether the page would give the same text now, unless it changed. */
    val isCurrent: Boolean get() = version == EXTRACTION

    /** What the page gave when read last. */
    val lastRead: String? get() = page ?: kept

    /** The property's line. Quoted: a hash of digits alone would be read as a number, and rounded. */
    val line: String
        get() = WebClipNote.ARTICLE + listOfNotNull(version, kept.orEmpty(), page).joinToString("-", "\"", "\"")

    companion object {
        /** Raise it when the extractor ([ArticleExtractor]) gives other text of a page that did not change. */
        const val EXTRACTION = 2

        // The one of the marks that say none, and of the notes with no mark.
        private const val FIRST_VERSION = 1

        private val LINE = Regex(
            "^article-hash:\\s*[\"']?(?:(\\d+)-)?([0-9a-f]*)(?:-([0-9a-f]+))?[\"']?\\s*$",
            RegexOption.MULTILINE
        )

        /** The mark in [text], the note's properties or one line of them; null when it has none. */
        fun of(text: String): ArticleMark? = LINE.find(text)?.destructured?.let { (version, kept, page) ->
            ArticleMark(
                version.toIntOrNull() ?: FIRST_VERSION,
                kept.ifEmpty { null },
                page.ifEmpty { null }
            )
        }

        fun hashOf(article: String): String =
            Fnv1a.hexOf(article.fold(Fnv1a.START) { hash, char -> Fnv1a.next(hash, char.code.toLong()) })
    }
}
