package app.notekea.chat.presentation.model

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** Whether the next message may still go on with a request, by what the request did ([ChatAction.isOver]). */
class RequestOverTest {
    // Held-out 15, batch 20a: after the five-star books were moved, "sapiens tambien" was routed alone and moved
    // nothing; a change made is no reason the next message cannot add to it.
    @Test
    fun `a change made leaves the request open, a note shown ends it`() {
        val moved = ChatAction(
            status = ActionStatus.DONE,
            steps = listOf(
                ActionStep(kind = ActionKind.MOVE, notes = listOf(DUNE), target = FAVOURITES)
            )
        )

        val opened = ChatAction(
            status = ActionStatus.DONE,
            shown = listOf(ActionStep(kind = ActionKind.OPEN_NOTE, notes = listOf(DUNE)))
        )

        assertEquals(
            expected = listOf(false, true),
            actual = listOf(moved.isOver, opened.isOver)
        )
    }

    private companion object {
        val DUNE = RelativePath(value = "Books/Dune.md")
        val FAVOURITES = RelativePath(value = "Books/favoritos")
    }
}
