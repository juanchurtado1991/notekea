package app.notekea.architecture

internal class TokenOperands(private val values: SourceValues) {
    private val tokens = values.kotlin.tokens

    val openers = openersOf()

    fun textOf(at: Int): String = tokens.getOrNull(at)?.let {
        it.literal?.let { "" } ?: it.text
    } ?: ""

    fun isLoop(at: Int): Boolean = openers[at] > 0 && textOf(at = openers[at] - 1) == "for"

    fun before(at: Int): Pair<Int, Int>? {
        var start = at

        while (start > 0) {
            val previous = tokens[start - 1]
            val text = textOf(start - 1)
            val isPart = previous.literal != null || (previous.isName && text !in KEYWORDS)

            val isLineBreak =
                tokens[start].isLineStart &&
                    text !in MEMBER &&
                    textOf(at = start) !in MEMBER

            if (isLineBreak && start < at) break

            start = when {
                text == ")" ||
                    text == "]" ||
                    text == "}" -> {
                    values.pairOf(index = start - 1).takeIf { it >= 0 } ?: return null
                }

                isPart ||
                    text in MEMBER ||
                    text == "!!" -> {
                    start - 1
                }

                else -> {
                    break
                }
            }
        }

        return (start to at).takeIf { start < at }
    }

    fun after(at: Int): Pair<Int, Int>? {
        var end = at + 1

        while (end < tokens.size) {
            val token = tokens[end]
            val text = textOf(end)
            val isFirst = end == at + 1
            val isChained = !isFirst && tokens[end - 1].text in MEMBER

            end = when {
                isFirst && (token.literal != null || (token.isName && text !in KEYWORDS)) -> end + 1
                isChained && token.isName -> end + 1
                !isFirst && (text in MEMBER || text == "!!") -> end + 1
                text == "(" && (isFirst || tokens[end - 1].isName) -> values.pairOf(index = end) + 1
                text == "[" && !isFirst -> values.pairOf(index = end) + 1
                else -> break
            }
        }

        return (at + 1 to end).takeIf {
            end > at + 1
        }
    }

    fun branchEnd(from: Int, end: Int): Int {
        if (textOf(at = from) == "{") return values.pairOf(index = from) + 1
        var at = from

        while (at < end) {
            val isNextBranch = (at > from && tokens[at].isLineStart) || textOf(at = at) == ";"
            if (isNextBranch) return if (textOf(at = at) == ";") at + 1 else at
            at = if (textOf(at = at) in OPENERS) values.pairOf(index = at) + 1 else at + 1
        }

        return at
    }

    fun lambdaReceiverOf(at: Int): Pair<Int, Int>? {
        val open = generateSequence(seed = openers[at].takeIf { it >= 0 }) {
            openers[it].takeIf { open -> open >= 0 }
        }.firstOrNull {
            textOf(at = it) == "{"
        } ?: return null

        val isCalledOn = open >= 2 && textOf(at = open - 2) in MEMBER
        return if (isCalledOn) before(open - 2) else null
    }

    fun isTextScope(at: Int): Boolean {
        val isScoped = generateSequence(seed = openers[at].takeIf { it >= 0 }) {
            openers[it].takeIf { open -> open >= 0 }
        }.any {
            textOf(at = it) == "{" && isScopeBlock(it)
        }

        return isScoped || isInTextExtension(at)
    }

    private fun isScopeBlock(open: Int): Boolean {
        val isWith = textOf(at = open - 1) == ")" && textOf(at = values.pairOf(index = open - 1) - 1) == "with"

        val isRun = textOf(at = open - 1) in SCOPES && textOf(at = open - 2) in MEMBER
        return isWith || isRun
    }

    private fun isInTextExtension(at: Int): Boolean {
        for (declared in at - 1 downTo 0) {
            val keyword = textOf(declared)
            val isDeclaration = keyword == "fun" || keyword == "val"

            val isAround = isDeclaration && at < declarationEnd(declared)

            if (!isAround) continue

            val isTextReceiver = textOf(at = declared + 1) in TEXT_TYPES &&
                textOf(at = declared + 2) in MEMBER

            if (isTextReceiver) return true
            if (keyword == "fun") return false
        }

        return false
    }

    private fun declarationEnd(declared: Int): Int {
        val end = SourceValues.statementEnd(tokens, declared)
        val isGetter = textOf(at = declared) == "val" && textOf(at = end) == "get"
        return if (isGetter) SourceValues.statementEnd(tokens, end) else end
    }

    private fun openersOf(): IntArray {
        val open = ArrayDeque<Int>()

        return IntArray(tokens.size) { at ->
            val text = textOf(at)
            if (text in CLOSERS) open.removeLastOrNull()
            val opener = open.lastOrNull() ?: -1
            if (text in OPENERS) open.addLast(at)
            opener
        }
    }

    companion object {
        val MEMBER = setOf(".", "?.")
        val OPENERS = setOf("(", "[", "{")
        val CLOSERS = setOf(")", "]", "}")
        val KEYWORDS = setOf("return", "if", "else", "when", "in", "is", "val", "var", "throw", "fun")
        private val SCOPES = setOf("run", "apply")
        private val TEXT_TYPES = setOf("String", "CharSequence", "StringBuilder")
    }
}
