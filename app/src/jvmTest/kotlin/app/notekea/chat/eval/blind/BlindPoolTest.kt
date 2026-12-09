package app.notekea.chat.eval.blind

import kotlin.test.Test
import kotlin.test.assertEquals

/** A quick check measures the first exams of the whole sample, compared with the same exams of a whole run. */
class BlindPoolTest {
    @Test
    fun `fewer exams are the first of the seed's ten`() {
        val whole = BlindPool
            .sampleOf(seed = SEED)
            .map { it.id }

        val quick = BlindPool
            .sampleOf(seed = SEED, exams = QUICK)
            .map { it.id }

        assertEquals(
            expected = whole.take(n = QUICK),
            actual = quick
        )
    }

    @Test
    fun `the count stays between one and ten`() {
        val none = BlindPool.sampleOf(seed = SEED, exams = 0)
        val all = BlindPool.sampleOf(seed = SEED, exams = BlindPool.unsealed.size)
        assertEquals(expected = 1, actual = none.size)
        assertEquals(expected = BlindPool.SAMPLE, actual = all.size)
    }

    private companion object {
        const val SEED = 10L
        const val QUICK = 4
    }
}
