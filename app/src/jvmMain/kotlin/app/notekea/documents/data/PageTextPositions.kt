package app.notekea.documents.data

import app.notekea.core.domain.StringPatterns
import app.notekea.documents.domain.PageMark
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition

/**
 * Where a passage lies on a PDF page: the page's text with the position of each letter, the passage looked for by its
 * first words (spaces and case set aside, as Tika and PDFBox space words differently), and a mark per line it covers,
 * on the page as it is drawn: its crop box, turned as the page says.
 */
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

                // PDFBox places a letter on the page as seen when its text reads upright, which is as the page is
                // drawn only for text written along with the page's own turn.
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

    /** [mark] once its page turns [degrees] clockwise, in quarter turns. */
    private fun turned(mark: PageMark, degrees: Int): PageMark = (0 until degrees.mod(FULL_TURN) / QUARTER_TURN)
        .fold(mark) { current, _ ->
            PageMark(
                1f - current.top - current.height,
                current.left,
                current.height,
                current.width
            )
        }

    // The letters whose characters make the [length] characters from [start] of the page's text.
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
