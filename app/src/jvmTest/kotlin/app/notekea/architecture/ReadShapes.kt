package app.notekea.architecture

/**
 * The shapes of a read [GrammarCopies] judges by what a call is given and called on: a line cut at a table's pipes, a
 * link's alias read off its text, a line trimmed of a link's brackets or of emphasis stars.
 */
internal object ReadShapes {
    private const val PIPE = "|"
    private const val STAR = "*"

    // Marks a star trimmed with them is emphasis's by, whatever the text is: `trim('*', '_')`.
    private const val OTHER_MARKS = "_~=`#[]"

    // A name this short says nothing of what it holds (`l`, `it`): read as any text.
    private const val BARE_NAME = 2
    private val LINK_NAMES = listOf("link", "target", "alias", "label")
    private val SEPARATOR_NAMES = listOf("separator", "delimiter")
    private val GLOB_NAMES = listOf("glob", "pattern", "wildcard")

    // What a note's text is read in: its lines and their words, a row and its cells, a match's groups.
    private val TEXT_NAMES =
        listOf("line", "text", "title", "row", "cell", "word", "group", "value", "content")
    private val PARTS = Regex(pattern = "(?<=[a-z0-9])(?=[A-Z])|_")

    /**
     * The token a call named [call] reads by, given [chars] (its arguments' values) on a [receiver] and with a first
     * [argument] of those names; null for none. A web address's text is never Markdown (`address.trim('[', ']')`).
     */
    fun heldOf(
        call: String,
        chars: List<String>,
        receiver: List<String>,
        argument: List<String>
    ): String? {
        val named = receiver.lastOrNull()
        val isAddress = named?.let { TextReads.isAddressName(name = it) } == true
        val isGlob = isNamed(names = receiver, words = GLOB_NAMES)
        if (isAddress || isGlob) return null

        val isPipe = chars == listOf(PIPE)

        val isText =
            named == null ||
                named.length <= BARE_NAME ||
                isNamed(names = listOf(named), words = TEXT_NAMES)

        val isTrim = call in TextReads.ALL_TRIMS

        // A link's alias read off its text or target: `target.substringBefore("|")`, `link.split(ALIAS)`.
        val isLinkPipe = isPipe && isNamed(names = receiver + argument, words = LINK_NAMES)

        // A text cut at its row's pipes, not a value split at a separator the file names (`id.split(SEPARATOR)`).
        val isRowCut =
            isPipe &&
                call in TextReads.SPLITS &&
                isText &&
                !isNamed(names = argument, words = SEPARATOR_NAMES)

        val isLinkTrim =
            isTrim &&
                "[" in chars &&
                "]" in chars

        val isOtherMark = chars.any {
            it.length == 1 && it in OTHER_MARKS
        }

        // A star trimmed off a text's words, or with another mark: not a glob's (`pattern.trim('*')`).
        val isStarTrim =
            isTrim &&
                STAR in chars &&
                (isText || isOtherMark)

        return when {
            isLinkPipe -> "[[|"
            isRowCut -> PIPE
            isLinkTrim -> "[["
            isStarTrim -> STAR
            else -> null
        }
    }

    // Whether one of [names] has one of [words] as a whole word of it, its camelCase parts read alone, a plural too:
    // `cells` and `rowText` are, `pipeline`, `context`, `deadline` and `subtitle` are not.
    private fun isNamed(names: List<String>, words: List<String>): Boolean = names.any { name ->
        val parts = name.split(PARTS).map { it.lowercase() }

        parts.any {
            it in words || it.removeSuffix(suffix = "s") in words
        }
    }
}
