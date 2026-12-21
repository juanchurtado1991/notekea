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

    private val LINK_NAMES = listOf("link", "target", "alias", "label")
    private val SEPARATOR_NAMES = listOf("separator", "delimiter")
    private val GLOB_NAMES = listOf("glob", "pattern", "wildcard")

    // What a note's text is read in, a name's last word: its lines and their words, a row, its cells and a header. A
    // match's groups only as the whole name (`groupName` is none).
    private val TEXT_NAMES = listOf("line", "text", "row", "cell", "word", "header")
    private val TEXT_WHOLE_NAMES = listOf("group", "groupvalue")

    // A title, a value or a content only as a chain's whole root: never what another value holds (`window.title`,
    // `state.value`, `response.content`), nor a longer name (`windowTitle`, `envValue`).
    private val ROOT_NAMES = listOf("title", "value", "content")

    // A name that says nothing of what it holds: one letter, or `it` when no member call holds its lambda (`{ it }`
    // given to a value, `f { it }`); a lambda called on a member reads `it` as its receiver ([TokenOperands.namesIn]).
    private val BARE = Regex(pattern = "[A-Za-z]|it")
    private val PARTS = Regex(pattern = "(?<=[a-z0-9])(?=[A-Z])|_")

    /**
     * The token a call named [call] reads by, given [chars] (its arguments' values), the names of its first [argument]
     * and of its [receiver]'s values (null: none written, a text's scope); null for none.
     */
    fun heldOf(
        call: String,
        chars: List<String>,
        argument: List<String>,
        receiver: List<String>?
    ): String? {
        // A chain is a text's when any name in it or in the call's argument is one by its last word
        // (`marks.text.split('|')`, `textOf(line)`), when its root is bare (`l`) or a [ROOT_NAMES] whole, or when
        // [receiver] is null (a text's extension or scope, [GrammarCopies]); a web address's, a glob's or a
        // separator's when any name in it is one. A function's name is none, so a receiver of calls alone outside a
        // text's scope is no text (`reader.readLine()`, `loadIds()`). A web address's text is never Markdown.
        val names = receiver.orEmpty() + argument
        val isAddress = names.any { TextReads.isAddressName(name = it) }
        val isGlob = isNamed(names = names, words = GLOB_NAMES)
        if (isAddress || isGlob) return null

        val isPipe = chars == listOf(PIPE)

        val isText =
            receiver == null ||
                isTextChain(receiver = receiver) ||
                argument.any { isTextName(name = it) }

        val isTrim = call in TextReads.ALL_TRIMS

        // A link's alias read off its text or target: `target.substringBefore("|")`, `link.split(ALIAS)`.
        val isLinkPipe = isPipe && isNamed(names = names, words = LINK_NAMES)

        // A text cut at its row's pipes, not a value split at a separator the file names (`id.split(SEPARATOR)`).
        val isRowCut =
            isPipe &&
                call in TextReads.SPLITS &&
                isText &&
                !isNamed(names = names, words = SEPARATOR_NAMES)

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

    /** Whether a chain of these value names is a text's: its root bare or a [ROOT_NAMES], or a text's name in it. */
    fun isTextChain(receiver: List<String>): Boolean {
        val root = receiver.firstOrNull() ?: return false
        return isRootText(root = root) || receiver.any { isTextName(name = it) }
    }

    // A root that is a text's by its name: bare, or a title, a value or a content as the whole name.
    private fun isRootText(root: String): Boolean =
        root.matches(regex = BARE) || root.lowercase().removeSuffix(suffix = "s") in ROOT_NAMES

    // A name is what its last word says (`rowText` is a text, `headerValue` not): one of [TEXT_NAMES], or one of
    // [TEXT_WHOLE_NAMES] as the whole name.
    private fun isTextName(name: String): Boolean {
        val last = name.split(PARTS).last()

        return isNamed(names = listOf(last), words = TEXT_NAMES) ||
            name.lowercase().removeSuffix(suffix = "s") in TEXT_WHOLE_NAMES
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
