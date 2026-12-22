package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.tasks.TaskFinder
import kotlin.test.Test
import kotlin.test.assertEquals

class TaskFinderTest {
    private val finder = TaskFinder()

    @Test
    fun `tasks are found in every kind of list, quotes included, checked or not`() {
        val text = "- [ ] Buy flour\n* [x] Soak beans\n+ [X] Done\n1. [ ] First\n  - [ ] Nested\n> - [ ] In a quote\n"

        assertEquals(
            listOf(false, true, true, false, false, false),
            finder.tasks(text = text).map { it.isDone }
        )

        assertEquals(
            List(6) { '[' },
            finder.tasks(text = text).map {
                text[it.stateIndex - 1]
            }
        )
    }

    @Test
    fun `brackets that are not a task, and tasks in code, are left alone`() {
        val text = "[ ] Not a list item\n- [link](url)\n- [ ]no space\n```\n- [ ] In code\n```\n- [ ] Real\n"

        assertEquals(
            listOf(text.indexOf(string = "- [ ] Real") + 3),
            finder.tasks(text = text).map { it.stateIndex }
        )
    }

    @Test
    fun `the task on the cursor line toggles to the other state`() {
        val text = "Intro\n- [ ] Buy flour\n- [x] Soak beans"

        assertEquals(
            listOf(null, 'x', ' '),
            listOf(2, text.indexOf("flour"), text.length).map { offset ->
                finder.taskAt(text, offset)?.toggledState
            }
        )
    }

    @Test
    fun `a shorter fence inside a longer one does not end the code`() {
        val text = "````\n```\n- [ ] inside\n````\n- [ ] outside"

        assertEquals(
            listOf(text.lastIndexOf(string = "[ ]") + 1),
            finder.tasks(text = text).map { it.stateIndex }
        )
    }
}
