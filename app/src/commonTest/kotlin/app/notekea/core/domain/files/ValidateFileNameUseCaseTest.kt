package app.notekea.core.domain.files

import kotlin.test.Test
import kotlin.test.assertEquals

class ValidateFileNameUseCaseTest {
    private val validateFileName = ValidateFileNameUseCase()

    @Test
    fun `names that cannot be a file or folder on every system are rejected`() {
        val invalid = listOf("", ".", "..", "a/b", "a\\b", "a:b", "a*b", "a?b", "a\"b", "a<b", "a>b", "a|b")

        assertEquals(
            emptyList(),
            invalid.filter { validateFileName(it) }
        )
    }

    @Test
    fun `a name is measured in bytes, up to the 255 a file system takes`() {
        val longest = "é".repeat(n = 127) + "a"

        assertEquals(
            listOf(true, false, false),
            listOf(longest, longest + "a", "é".repeat(128)).map {
                validateFileName(it)
            }
        )
    }

    @Test
    fun `ordinary names are accepted, including spaces, dots and accents`() {
        val valid = listOf("My Notes", "Café con leche", "2026-10-24", ".hidden", "v1.2", "a..b")

        assertEquals(
            valid,
            valid.filter { validateFileName(it) }
        )
    }
}
