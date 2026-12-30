package app.notekea.shell.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.shell.data.chat.TrashLast
import kotlin.test.Test
import kotlin.test.assertEquals

class TrashLastTest {
    @Test
    fun `trash steps go last in one step, a note inside a trashed folder going with the folder`() {
        val append = ActionStep(ActionKind.APPEND_TEXT, listOf(HOME))

        val ordered = TrashLast.ordered(
            listOf(
                trash(IDEAS_NOTE),
                append,
                trash(IDEAS)
            )
        )

        assertEquals(listOf(append, trash(IDEAS)), ordered)
    }

    @Test
    fun `a trash a later step names stays where it was written`() {
        val steps = listOf(trash(IDEAS), ActionStep(ActionKind.CREATE_FOLDER, folder = IDEAS))

        assertEquals(steps, TrashLast.ordered(steps))
    }

    @Test
    fun `a trash whose name a later rename takes stays where it was written`() {
        val steps = listOf(
            trash(RelativePath("Ideas.md")),
            ActionStep(
                ActionKind.RENAME,
                listOf(RelativePath("Draft.md")),
                title = "Ideas"
            )
        )

        assertEquals(steps, TrashLast.ordered(steps))
    }

    private fun trash(path: RelativePath) = ActionStep(ActionKind.TRASH, listOf(path))

    private companion object {
        val HOME = RelativePath("Home.md")
        val IDEAS = RelativePath("Ideas")
        val IDEAS_NOTE = RelativePath("Ideas/Arepas.md")
    }
}
