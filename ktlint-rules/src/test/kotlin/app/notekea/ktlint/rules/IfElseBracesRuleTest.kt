package app.notekea.ktlint.rules

import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import org.junit.jupiter.api.Test

class IfElseBracesRuleTest {
    private val assertThatCode = assertThatRule { IfElseBracesRule() }

    @Test
    fun `an if-else that fits stays on its line, and an if without else stays as it is`() {
        val code =
            """
            fun top(isFirst: Boolean) {
                val top = if (isFirst) radius else 0
                if (isShown) refresh()
            }
            """.trimIndent()

        assertThatCode(code).hasNoLintViolations()
    }

    @Test
    fun `an if-else that does not fit puts its branches in braces`() {
        val code =
            """
            fun label() {
                val label =
                    if (view.showsDone) hideDone else showDone
            }
            """.trimIndent()
        val formattedCode =
            """
            fun label() {
                val label =
                    if (view.showsDone) {
                        hideDone
                    } else {
                        showDone
                    }
            }
            """.trimIndent()

        assertThatCode(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to SHORT_MAX_LINE_LENGTH)
            .isFormattedAs(formattedCode)
    }

    companion object {
        private const val SHORT_MAX_LINE_LENGTH = 40
    }
}
