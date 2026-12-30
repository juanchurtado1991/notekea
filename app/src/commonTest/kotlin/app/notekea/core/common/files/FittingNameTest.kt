package app.notekea.core.common.files

import kotlin.test.Test
import kotlin.test.assertEquals

class FittingNameTest {
    @Test
    fun `a name that fits stays, and a longer one is cut to 255 bytes with its suffix and extension whole`() {
        val stems = listOf("日".repeat(81) + "a", "日".repeat(81) + "b", "😀".repeat(63) + "x", "n".repeat(251))
        val fitted = stems.map { fittingName(it, " (conflict)", ".md") }

        assertEquals(
            listOf<Any>("Plan (conflict).md", true, true, stems.size, false),
            listOf(
                fittingName("Plan", " (conflict)", ".md"),
                fitted.all { it.encodeToByteArray().size <= 255 },
                fitted.all { it.endsWith(" (conflict).md") },
                fitted.toSet().size,
                fitted.any { REPLACEMENT in it.encodeToByteArray().decodeToString() }
            )
        )
    }

    @Test
    fun `an extension too long to keep is cut with the rest`() {
        val name = fittingName("Plan", " 2", "." + "x".repeat(254))

        assertEquals(true to true, (name.length <= 255) to name.endsWith(" 2"))
    }

    private companion object {
        const val REPLACEMENT = '\uFFFD'
    }
}
