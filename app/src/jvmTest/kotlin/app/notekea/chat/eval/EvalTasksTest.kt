package app.notekea.chat.eval

import kotlin.test.Test
import kotlin.test.assertEquals

class EvalTasksTest {
    private val tasks = listOf("Mark the water bill as paid", "what is my budget?", "tag my sleep log")

    @Test
    fun `with neither words nor a list every task is held`() {
        val all = EvalTasks(emptyList(), null)

        assertEquals(
            tasks,
            tasks.filter { all.holds(it) }
        )
    }

    @Test
    fun `words hold the tasks that write one of them`() {
        val worded = EvalTasks(
            listOf("budget", "sleep"),
            null
        )

        assertEquals(
            tasks.drop(1),
            tasks.filter { worded.holds(it) }
        )
    }

    @Test
    fun `a list holds its tasks as written, whatever their case, and no task that only holds one`() {
        val listed = EvalTasks(
            emptyList(),
            setOf("mark the water bill as paid", "budget")
        )

        assertEquals(
            tasks.take(1),
            tasks.filter { listed.holds(it) }
        )
    }

    @Test
    fun `words and a list together hold what both do`() {
        val both = EvalTasks(
            listOf("budget"),
            setOf("mark the water bill as paid", "what is my budget?")
        )

        assertEquals(
            listOf("what is my budget?"),
            tasks.filter { both.holds(it) }
        )
    }
}
