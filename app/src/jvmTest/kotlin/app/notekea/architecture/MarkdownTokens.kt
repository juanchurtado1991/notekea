package app.notekea.architecture

/**
 * The Markdown tokens a text or a regex looks for ([GrammarCopies]): a heading's or a tag's `#`, a quote's `>`, a
 * list's marker and a rule's `---` where a line opens; `[[`, `]]`, `](`, `![`, `[!`, a fence, a task's box and a tag
 * anywhere, and in a regex a rule's dashes too.
 */
internal object MarkdownTokens {
    /** The tokens [text] holds, where a line opens in it ([isAnchored]: at its start too) or anywhere. */
    fun inText(text: String, isAnchored: Boolean): List<String> {
        val lines = text.split('\n')
        val heads = if (isAnchored) lines else lines.drop(n = 1)

        return (
            heads.flatMap { headTokens(head = it.trimStart(' ', '\t')) } + anywhere(text = text)
            ).distinct()
    }

    /** The tokens [pattern] looks for, read as the text it matches; with [isWhole], it matches a whole line. */
    fun inRegex(pattern: String, isWhole: Boolean): List<String> {
        val read = RegexText.normalized(pattern = pattern)
        val pieces = read.split(RegexText.LINE_START)
        val heads = if (isWhole) pieces else pieces.drop(n = 1)

        val starts = heads.flatMap {
            headTokens(head = it.trimStart(' ').substringBefore(RegexText.OR))
        }

        val rules = listOfNotNull(
            "---".takeIf {
                RULE in read
            },
            "tag".takeIf {
                RegexText.TAG_BOUNDARY in read
            }
        )

        return (starts + anywhere(text = read) + rules).distinct()
    }

    /** The tokens of characters looked for together (`setOf('-', '*')`): two list markers or more are a list's. */
    fun inChars(texts: List<String>, isAnchored: Boolean): List<String> {
        val markers = texts.filter {
            it.length == 1 && it in LIST_MARKERS
        }.distinct()

        val isList = isAnchored && markers.size >= 2

        return (
            texts.flatMap {
                inText(text = it, isAnchored = isAnchored)
            } + listOfNotNull("list".takeIf { isList })
            )
            .distinct()
    }

    private fun headTokens(head: String): List<String> = listOfNotNull(
        "#".takeIf { head.startsWith(prefix = "#") },
        ">".takeIf { head.startsWith(prefix = ">") },
        "list".takeIf { LIST_MARKER.containsMatchIn(input = head) },
        "---".takeIf { head.startsWith(prefix = "---") }
    )

    private fun anywhere(text: String): List<String> = HELD.filter {
        it in text
    } + listOfNotNull(
        "fence".takeIf { FENCE.containsMatchIn(input = text) },
        "box".takeIf { BOX.containsMatchIn(input = text) },
        "tag".takeIf { TAG.containsMatchIn(input = text) }
    )

    private const val LIST_MARKERS = "-*+"
    private val HELD = listOf("[[", "]]", "](", "![", "[!")
    private val LIST_MARKER = Regex(pattern = "^(?:[-*+]|\\d{1,9}[.)])[ \\t]")
    private val FENCE = Regex(pattern = "`{3}|~{3}")
    private const val RULE = "---"

    // A `#` that opens a word: a letter, a regex's class or escape, or a value only known when the app runs.
    private val TAG = Regex(pattern = "(?<![\\p{L}\\p{N}_&])#[\\p{L}\u0005\u0000]")
    private val BOX = Regex(pattern = "\\[[ xX]]")
}
