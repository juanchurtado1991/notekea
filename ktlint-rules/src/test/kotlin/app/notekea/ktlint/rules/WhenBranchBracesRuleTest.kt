package app.notekea.ktlint.rules

import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import org.junit.jupiter.api.Test

class WhenBranchBracesRuleTest {
    private val assertThatCode = assertThatRule { WhenBranchBracesRule() }

    @Test
    fun `a when of branches of one line stays a table`() {
        val code =
            """
            fun whenOf(task: Task): TaskWhen = when {
                task.isDone -> TaskWhen.DONE
                else -> TaskWhen.LATER
            }
            """.trimIndent()

        assertThatCode(code).hasNoLintViolations()
    }

    @Test
    fun `a when with a branch of several lines puts every branch in braces`() {
        val code =
            """
            fun onIntent(intent: Intent) {
                when (intent) {
                    Intent.OnShown -> {
                        isShown = true
                        refresh()
                    }

                    is Intent.OnTagChange -> change { it.copy(tag = intent.tag) }
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun onIntent(intent: Intent) {
                when (intent) {
                    Intent.OnShown -> {
                        isShown = true
                        refresh()
                    }

                    is Intent.OnTagChange -> {
                        change { it.copy(tag = intent.tag) }
                    }
                }
            }
            """.trimIndent()

        assertThatCode(code).isFormattedAs(formattedCode)
    }

    @Test
    fun `a branch that does nothing becomes empty braces`() {
        val code =
            """
            fun open(outcome: Outcome) {
                when (outcome) {
                    is Outcome.Failure -> {
                        report(outcome)
                        retry()
                    }

                    is Outcome.Success -> Unit
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun open(outcome: Outcome) {
                when (outcome) {
                    is Outcome.Failure -> {
                        report(outcome)
                        retry()
                    }

                    is Outcome.Success -> {}
                }
            }
            """.trimIndent()

        assertThatCode(code).isFormattedAs(formattedCode)
    }
}
