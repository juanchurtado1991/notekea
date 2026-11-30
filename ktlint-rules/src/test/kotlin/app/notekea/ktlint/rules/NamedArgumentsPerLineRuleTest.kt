package app.notekea.ktlint.rules

import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import org.junit.jupiter.api.Test

class NamedArgumentsPerLineRuleTest {
    private val assertThatCode = assertThatRule { NamedArgumentsPerLineRule() }

    @Test
    fun `annotation stays on the line`() {
        val code =
            """
            @Suppress(names = "a", other = "b")
            val note = 1
            """.trimIndent()

        assertThatCode(code).hasNoLintViolations()
    }

    @Test
    fun `call inside a condition or a string stays on the line`() {
        val code =
            """
            fun label(): String = if (isSame(indexed = old, current = new)) "same" else "${'$'}{name(first = a, last = b)}"
            """.trimIndent()

        assertThatCode(code).hasNoLintViolations()
    }

    @Test
    fun `call with one named argument stays on the line`() {
        val code =
            """
            val note = guarded(fallback = Unit) { load() }
            val pair = Pair(first, second)
            """.trimIndent()

        assertThatCode(code).hasNoLintViolations()
    }

    @Test
    fun `simple named arguments that fit go on the call's line`() {
        val code =
            """
            fun delete() {
                queries.deleteState(
                    vault = vaultPath,
                    path = path.value
                )
                format(template, first = a, last = keyOf(group = group)) { it.trim() }
            }
            class Rule : Base(id = ID, about = ABOUT)
            """.trimIndent()
        val formattedCode =
            """
            fun delete() {
                queries.deleteState(vault = vaultPath, path = path.value)
                format(template, first = a, last = keyOf(group = group)) { it.trim() }
            }
            class Rule : Base(id = ID, about = ABOUT)
            """.trimIndent()

        assertThatCode(code).isFormattedAs(formattedCode)
    }

    @Test
    fun `named arguments that are not all simple go one per line`() {
        val code =
            """
            val start = minOf(a = row.start + BOX_END, b = row.end)
            val row = TaskRow(path = path, due = whenOf(task = it, today = today))
            """.trimIndent()
        val formattedCode =
            """
            val start = minOf(
                a = row.start + BOX_END,
                b = row.end
            )
            val row = TaskRow(
                path = path,
                due = whenOf(task = it, today = today)
            )
            """.trimIndent()

        assertThatCode(code).isFormattedAs(formattedCode)
    }

    @Test
    fun `named arguments that do not fit go one per line`() {
        val code =
            """
            val text = format(template, first = firstName, last = lastName)
            """.trimIndent()
        val formattedCode =
            """
            val text = format(
                template,
                first = firstName,
                last = lastName
            )
            """.trimIndent()

        assertThatCode(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to SHORT_MAX_LINE_LENGTH)
            .isFormattedAs(formattedCode)
    }

    companion object {
        private const val SHORT_MAX_LINE_LENGTH = 40
    }
}
