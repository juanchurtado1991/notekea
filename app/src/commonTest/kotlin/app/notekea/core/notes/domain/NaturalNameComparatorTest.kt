package app.notekea.core.notes.domain

import kotlin.math.sign
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NaturalNameComparatorTest {
    private val comparator = NaturalNameComparator()

    @Test
    fun `numbers compare by value and letter case is ignored`() {
        val names = listOf(
            "Note 10",
            "note 2",
            "Note 1",
            "2026-10-10",
            "2026-10-9",
            "apple",
            "Banana",
            "Note 02b"
        )

        assertEquals(
            listOf(
                "2026-10-9",
                "2026-10-10",
                "apple",
                "Banana",
                "Note 1",
                "note 2",
                "Note 02b",
                "Note 10"
            ),
            names.sortedWith(comparator)
        )
    }

    @Test
    fun `huge numbers and names equal except for case still have a stable order`() {
        val names = listOf(
            "v99999999999999999999999",
            "v100000000000000000000000",
            "Arepas",
            "arepas",
            "Arepa"
        )

        assertEquals(
            listOf(
                "Arepa",
                "Arepas",
                "arepas",
                "v99999999999999999999999",
                "v100000000000000000000000"
            ),
            names.sortedWith(comparator)
        )
    }

    @Test
    fun `the order is the one the earlier pattern-based comparison gave, for any names`() {
        val random = Random(SEED)

        val names = List(NAME_COUNT) { randomName(random) }

        names.zipWithNext().forEach { (a, b) ->
            assertEquals(
                referenceCompare(a, b).sign,
                comparator.compare(a, b).sign,
                "\"$a\" against \"$b\""
            )
        }
    }

    @Test
    fun `the order holds across three names when one has digits of another script`() {
        val random = Random(SEED)

        repeat(NAME_COUNT) {
            val (a, b, c) = List(TRIPLE) { randomName(random) }
            val isChain = comparator.compare(a, b) < 0 && comparator.compare(b, c) < 0

            if (isChain) {
                assertTrue(
                    comparator.compare(a, c) < 0,
                    "\"$a\" < \"$b\" < \"$c\", but \"$a\" is not before \"$c\""
                )
            }
        }
    }

    private fun randomName(random: Random): String = String(
        CharArray(random.nextInt(MAX_NAME_LENGTH)) {
            ALPHABET.random(random)
        }
    )

    /**
     * The older pattern-based comparison, kept to prove the faster one orders names the same; only ASCII digits count.
     */
    private fun referenceCompare(a: String, b: String): Int {
        val chunksA = CHUNK
            .findAll(input = a)
            .map { it.value }
            .toList()

        val chunksB = CHUNK
            .findAll(input = b)
            .map { it.value }
            .toList()

        chunksA.zip(chunksB).forEach { (chunkA, chunkB) ->
            val areNumbers = chunkA.first() in ASCII_DIGITS && chunkB.first() in ASCII_DIGITS

            val result = if (areNumbers) {
                compareValuesBy(chunkA.trimStart('0'), chunkB.trimStart('0'), { it.length }, { it })
            } else {
                chunkA.lowercase().compareTo(chunkB.lowercase())
            }

            if (result != 0) return result
        }

        return compareValues(chunksA.size, chunksB.size).takeIf {
            it != 0
        } ?: a.compareTo(b)
    }

    @Test
    fun `a name is in one place whether its accents are joined or apart`() {
        val names = listOf("Caf\u00E9 2", "Cafz", "Cafe\u0301 1", "Caf\u00E9 3")

        assertEquals(
            listOf("Cafz", "Cafe\u0301 1", "Caf\u00E9 2", "Caf\u00E9 3"),
            names.sortedWith(NaturalNameComparator())
        )
    }

    companion object {
        private const val ALPHABET = "aAzZ0019 -_.éÉİıß٣"
        private val ASCII_DIGITS = '0'..'9'
        private const val MAX_NAME_LENGTH = 8
        private const val NAME_COUNT = 20_000
        private const val SEED = 118
        private const val TRIPLE = 3
        private val CHUNK = Regex("\\d+|\\D+")
    }
}
