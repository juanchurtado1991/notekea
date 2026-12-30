package app.notekea.core.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.FenceTracker

fun CharSequence.lineStartAt(index: Int): Int = lastIndexOf(char = NEW_LINE_CHAR, startIndex = index - 1) + 1

fun CharSequence.lineEndAt(index: Int): Int = indexOf(
    char = NEW_LINE_CHAR,
    startIndex = index
).takeIf { it >= 0 } ?: length

fun CharSequence.lineAt(index: Int): IndexedValue<String> {
    val start = lineStartAt(index)
    return IndexedValue(start, substring(start, lineEndAt(index)))
}

fun CharSequence.lineNumberAt(index: Int): Int {
    val end = index.coerceIn(0..length)

    return 1 + (0 until end).count {
        this[it] == NEW_LINE_CHAR
    }
}

fun CharSequence.lineRangeOf(number: Int): IntRange {
    val lines = split(NEW_LINE_CHAR)

    val start = lines.take(n = number - 1).sumOf {
        it.length + 1
    }

    val length = lines.getOrNull(number - 1)?.length ?: 0
    return start until start + length
}

inline fun CharSequence.forEachLine(action: (start: Int, end: Int) -> Unit) {
    var start = 0

    while (true) {
        val end = lineEndAt(start)
        action(start, end)
        if (end >= length) return
        start = end + 1
    }
}

inline fun CharSequence.forEachLineOutsideCode(action: (start: Int, end: Int) -> Unit) {
    val fences = FenceTracker()

    forEachLine { start, end ->
        val isCode = fences.read(this, start, end)
        if (!isCode) action(start, end)
    }
}
