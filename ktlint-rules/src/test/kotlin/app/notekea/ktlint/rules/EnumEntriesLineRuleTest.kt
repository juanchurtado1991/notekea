package app.notekea.ktlint.rules

import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import org.junit.jupiter.api.Test

class EnumEntriesLineRuleTest {
    private val assertThatCode = assertThatRule { EnumEntriesLineRule() }

    @Test
    fun `plain entries that fit go on one line`() {
        val code =
            """
            enum class TaskWhen {
                OVERDUE,
                TODAY,
                DONE
            }
            """.trimIndent()
        val formattedCode =
            """
            enum class TaskWhen {
                OVERDUE, TODAY, DONE
            }
            """.trimIndent()

        assertThatCode(code).isFormattedAs(formattedCode)
    }

    @Test
    fun `entries with arguments or comments stay as they are`() {
        val code =
            """
            enum class Size(val bytes: Int) {
                SMALL(1),
                LARGE(2)
            }

            enum class Kind {
                // The default.
                NOTE,
                DATE
            }
            """.trimIndent()

        assertThatCode(code).hasNoLintViolations()
    }
}
