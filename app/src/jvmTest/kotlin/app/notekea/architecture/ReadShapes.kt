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
    private val LINE_NAMES = listOf("line", "text", "title", "groupValues")
    private val LINK_NAMES = listOf("link", "target", "alias", "label")
    private val SEPARATOR_NAMES = listOf("separator", "delimiter")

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
        val isAddress = receiver.lastOrNull()?.let { TextReads.isAddressName(name = it) } == true
        if (isAddress) return null

        val isPipe = chars == listOf(PIPE)
        val isLine = isNamed(names = receiver, words = LINE_NAMES)
        val isTrim = call in TextReads.ALL_TRIMS

        // A link's alias read off its text or target: `target.substringBefore("|")`, `link.split(ALIAS)`.
        val isLinkPipe = isPipe && isNamed(names = receiver + argument, words = LINK_NAMES)

        // A line cut at its row's pipes, not a value split at a separator the file names (`id.split(SEPARATOR)`).
        val isRowCut =
            isPipe &&
                call in TextReads.SPLITS &&
                isLine &&
                !isNamed(names = argument, words = SEPARATOR_NAMES)

        val isLinkTrim =
            isTrim &&
                "[" in chars &&
                "]" in chars

        val isOtherMark = chars.any {
            it.length == 1 && it in OTHER_MARKS
        }

        // A star trimmed off a line's words, or with another mark: not a glob's (`pattern.trim('*')`).
        val isStarTrim =
            isTrim &&
                STAR in chars &&
                (isLine || isOtherMark)

        return when {
            isLinkPipe -> "[[|"
            isRowCut -> PIPE
            isLinkTrim -> "[["
            isStarTrim -> STAR
            else -> null
        }
    }

    private fun isNamed(names: List<String>, words: List<String>): Boolean = names.any { name ->
        words.any { name.contains(other = it, ignoreCase = true) }
    }
}
