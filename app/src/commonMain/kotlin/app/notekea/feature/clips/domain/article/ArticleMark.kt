package app.notekea.feature.clips.domain.article

import app.notekea.core.common.Fnv1a
import app.notekea.feature.clips.domain.clip.WebClipNote

internal data class ArticleMark(
    val version: Int = FIRST_VERSION,
    val kept: String? = null,
    val page: String? = null
) {
    val isCurrent: Boolean get() = version == EXTRACTION

    val lastRead: String? get() = page ?: kept

    /** Quoted: a hash of digits alone would be read as a number, and rounded. */
    val line: String
        get() = WebClipNote.ARTICLE + listOfNotNull(version, kept.orEmpty(), page).joinToString("-", "\"", "\"")

    companion object {
        /** Raise it when the article extractor gives other text of a page that did not change. */
        const val EXTRACTION = 4

        private const val FIRST_VERSION = 1

        private val LINE = Regex(
            "^article-hash:\\s*[\"']?(?:(\\d+)-)?([0-9a-f]*)(?:-([0-9a-f]+))?[\"']?\\s*$",
            RegexOption.MULTILINE
        )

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
