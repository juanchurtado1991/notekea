package app.notekea.chat.eval

/**
 * Numbers in words as figures, in English and Spanish: "dieciséis días" is "16 días", "treinta y tres" "33", "veinte
 * mil" "20000", as "20.000" is. Test code: the words are a list on purpose.
 */
internal object NumberWords {
    /** [text] with each run of number words written as its figure, and no dots between thousands. */
    fun figured(text: String): String {
        val words = WORD.findAll(text).toList()
        val written = StringBuilder()
        var copied = 0
        var index = 0

        while (index < words.size) {
            val end = runEnd(words, index, text)

            if (end == index) {
                index++
                continue
            }

            val run = words.subList(index, end).map { it.value }
            written.append(text, copied, words[index].range.first)
            written.append(valueOf(run))
            copied = words[end - 1].range.last + 1
            index = end
        }

        written.append(text.substring(copied))

        return written.toString().replace(THOUSANDS_DOT, "")
    }

    // Where the run of number words from [start] ends, or [start] when none begins there.
    private fun runEnd(words: List<MatchResult>, start: Int, text: String): Int {
        var end = start

        while (end < words.size) {
            val isIn = isInRun(words, end, start, text)
            if (!isIn) break
            end++
        }

        return end
    }

    // A number word right after the one before it; "y" and "and" join two of them ("treinta y tres"), and "un" or
    // "a" counts only before a hundred, thousand or million ("un millón").
    private fun isInRun(words: List<MatchResult>, at: Int, start: Int, text: String): Boolean {
        val word = words[at].value
        val next = words.getOrNull(at + 1)?.value
        val after = if (at == start) 0 else words[at - 1].range.last + 1
        val gap = if (at == start) " " else text.substring(after, words[at].range.first)
        val isNumber = word in VALUES || word in SCALES

        val isJoiner =
            word in JOINERS &&
                at > start &&
                next in VALUES

        val isArticle = word in ARTICLES && next in SCALES

        val isRunWord =
            isNumber ||
                isJoiner ||
                isArticle

        return GAP.matches(gap) && isRunWord
    }

    private fun valueOf(words: List<String>): Long {
        var total = 0L
        var current = 0L

        words.forEach { word ->
            when (word) {
                in ARTICLES -> {
                    current = 1
                }

                in HUNDREDS -> {
                    current = maxOf(current, 1) * HUNDRED
                }

                in THOUSANDS -> {
                    total += maxOf(current, 1) * THOUSAND
                    current = 0
                }

                in MILLIONS -> {
                    total = maxOf(total + current, 1) * MILLION
                    current = 0
                }

                else -> {
                    current += VALUES[word] ?: 0
                }
            }
        }

        return total + current
    }

    private const val HUNDRED = 100L
    private const val THOUSAND = 1_000L
    private const val MILLION = 1_000_000L

    private val WORD = Regex("\\p{L}+")
    private val GAP = Regex("[\\s-]+")
    private val THOUSANDS_DOT = Regex("(?<=\\d)\\.(?=\\d{3}(?!\\d))")

    private val JOINERS = setOf("y", "and")
    private val ARTICLES = setOf("un", "una", "a", "one")
    private val HUNDREDS = setOf("hundred")
    private val THOUSANDS = setOf("mil", "thousand")
    private val MILLIONS = setOf("millón", "millon", "millones", "million", "millions")
    private val SCALES = HUNDREDS + THOUSANDS + MILLIONS

    // "once" and "one" are left out: in English they are mostly no number ("once a week", "no one").
    private val VALUES = mapOf(
        "dos" to 2,
        "tres" to 3,
        "cuatro" to 4,
        "cinco" to 5,
        "seis" to 6,
        "siete" to 7,
        "ocho" to 8,
        "nueve" to 9,
        "diez" to 10,
        "doce" to 12,
        "trece" to 13,
        "catorce" to 14,
        "quince" to 15,
        "dieciséis" to 16,
        "dieciseis" to 16,
        "diecisiete" to 17,
        "dieciocho" to 18,
        "diecinueve" to 19,
        "veinte" to 20,
        "veintiuno" to 21,
        "veintiún" to 21,
        "veintidós" to 22,
        "veintidos" to 22,
        "veintitrés" to 23,
        "veintitres" to 23,
        "veinticuatro" to 24,
        "veinticinco" to 25,
        "veintiséis" to 26,
        "veintiseis" to 26,
        "veintisiete" to 27,
        "veintiocho" to 28,
        "veintinueve" to 29,
        "treinta" to 30,
        "cuarenta" to 40,
        "cincuenta" to 50,
        "sesenta" to 60,
        "setenta" to 70,
        "ochenta" to 80,
        "noventa" to 90,
        "cien" to 100,
        "ciento" to 100,
        "doscientos" to 200,
        "trescientos" to 300,
        "cuatrocientos" to 400,
        "quinientos" to 500,
        "seiscientos" to 600,
        "setecientos" to 700,
        "ochocientos" to 800,
        "novecientos" to 900,
        "two" to 2,
        "three" to 3,
        "four" to 4,
        "five" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "eleven" to 11,
        "twelve" to 12,
        "thirteen" to 13,
        "fourteen" to 14,
        "fifteen" to 15,
        "sixteen" to 16,
        "seventeen" to 17,
        "eighteen" to 18,
        "nineteen" to 19,
        "twenty" to 20,
        "thirty" to 30,
        "forty" to 40,
        "fifty" to 50,
        "sixty" to 60,
        "seventy" to 70,
        "eighty" to 80,
        "ninety" to 90
    ).mapValues { it.value.toLong() }
}
