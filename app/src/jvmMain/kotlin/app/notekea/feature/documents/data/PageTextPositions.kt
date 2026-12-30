package app.notekea.feature.documents.data

import app.notekea.core.common.StringPatterns
import app.notekea.feature.documents.domain.PageMark
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition

/** Passage found by its first words, ignoring spaces and case, as Tika and PDFBox space words differently. */
internal object PageTextPositions {
    private const val LOOKED_FOR = 80
    private const val QUARTER_TURN = 90
    private const val HALF_TURN = 180
    private const val FULL_TURN = 360

    fun marksOf(document: PDDocument, page: Int, passage: String): List<PageMark> {
        val letters = mutableListOf<TextPosition>()

        val stripper = object : PDFTextStripper() {
            override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                letters += textPositions.orEmpty()
            }
        }

        stripper.startPage = page + 1
        stripper.endPage = page + 1
        stripper.getText(document)

        val kept = letters.filter { it.unicode.isNotBlank() }
        val pageText = kept.joinToString("") { it.unicode }.lowercase()

        val wanted = passage
            .replace(StringPatterns.WHITESPACE, "")
            .lowercase()
            .take(LOOKED_FOR)

        if (wanted.isEmpty()) return emptyList()

        val start = pageText.indexOf(wanted)
        if (start < 0) return emptyList()

        val found = positionsCovering(kept, start, wanted.length)

        val drawn = document.getPage(page)

        return found
            .groupBy { it.dir to (it.yDirAdj / it.heightDir).toInt() }
            .map { (key, line) ->
                val direction = key.first.toInt()

                // PDFBox places letters as seen with text upright, which matches the drawn page only for text turned
                // with it.
                val box = drawn.cropBox
                val isAcross = direction % HALF_TURN != 0
                val width = if (isAcross) box.height else box.width
                val height = if (isAcross) box.width else box.height

                val left = line.minOf { it.xDirAdj }

                val right = line.maxOf {
                    it.xDirAdj + it.widthDirAdj
                }

                val top = line.minOf {
                    it.yDirAdj - it.heightDir
                }

                val bottom = line.maxOf { it.yDirAdj }

                val upright = PageMark(
                    left / width,
                    top / height,
                    (right - left) / width,
                    (bottom - top) / height
                )

                turned(upright, drawn.rotation - direction)
            }
    }

    private fun turned(mark: PageMark, degrees: Int): PageMark = (0 until degrees.mod(FULL_TURN) / QUARTER_TURN)
        .fold(mark) { current, _ ->
            PageMark(
                1f - current.top - current.height,
                current.left,
                current.height,
                current.width
            )
        }

    private fun positionsCovering(
        kept: List<TextPosition>,
        start: Int,
        length: Int
    ): List<TextPosition> {
        var offset = 0

        return kept.filter { letter ->
            val at = offset
            offset += letter.unicode.length
            at + letter.unicode.length > start && at < start + length
        }
    }
}
