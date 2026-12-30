package app.notekea.core.notes.domain.files

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.nameKeyOf

/** Compares without allocating, as large vaults compare names thousands of times. */
class NaturalNameComparator : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var startA = 0
        var startB = 0

        while (startA < a.length && startB < b.length) {
            val endA = chunkEnd(a, startA)

            val endB = chunkEnd(b, startB)

            val result = compareChunks(
                a,
                startA,
                endA,
                b,
                startB,
                endB
            )

            if (result != 0) return result
            startA = endA
            startB = endB
        }

        return compareValues(startA < a.length, startB < b.length).takeIf {
            it != 0
        } ?: a.compareTo(b)
    }

    private fun chunkEnd(name: String, start: Int): Int {
        val isDigits = isAsciiDigit(name[start])
        var end = start + 1

        fun isSameKind(index: Int): Boolean = index < name.length && isAsciiDigit(char = name[index]) == isDigits

        while (isSameKind(end)) end++

        return end
    }

    private fun compareChunks(
        a: String,
        startA: Int,
        endA: Int,
        b: String,
        startB: Int,
        endB: Int
    ): Int {
        // Only ASCII digits, as chunkEnd cuts runs: other digits would create order cycles.
        val areNumbers = isAsciiDigit(a[startA]) && isAsciiDigit(b[startB])

        if (!areNumbers) {
            return compareText(
                a,
                startA,
                endA,
                b,
                startB,
                endB
            )
        }

        val digitsA = a
            .substring(startIndex = startA, endIndex = endA)
            .trimStart(StringPatterns.ZERO_CHAR)

        val digitsB = b
            .substring(startIndex = startB, endIndex = endB)
            .trimStart(StringPatterns.ZERO_CHAR)

        return compareValuesBy(digitsA, digitsB, { it.length }, { it })
    }

    private fun compareText(
        a: String,
        startA: Int,
        endA: Int,
        b: String,
        startB: Int,
        endB: Int
    ): Int {
        val isAscii = (startA until endA).all { a[it].code < ASCII_END } &&
            (startB until endB).all { b[it].code < ASCII_END }

        if (!isAscii) {
            return nameKeyOf(a.substring(startA, endA)).compareTo(nameKeyOf(b.substring(startB, endB)))
        }

        val length = minOf(endA - startA, endB - startB)

        for (offset in 0 until length) {
            val result = a[startA + offset].lowercaseChar().compareTo(b[startB + offset].lowercaseChar())

            if (result != 0) return result
        }

        return (endA - startA).compareTo(endB - startB)
    }

    private fun isAsciiDigit(char: Char): Boolean = char in '0'..'9'

    companion object {
        private const val ASCII_END = 128
    }
}
