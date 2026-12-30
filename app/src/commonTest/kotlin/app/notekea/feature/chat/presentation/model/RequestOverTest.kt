package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals

class RequestOverTest {
    @Test
    fun `a change made leaves the request open, a note shown ends it`() {
        val moved = ChatAction(
            ActionStatus.DONE,
            steps = listOf(ActionStep(ActionKind.MOVE, listOf(DUNE), target = FAVOURITES))
        )

        val opened = ChatAction(ActionStatus.DONE, shown = listOf(ActionStep(ActionKind.OPEN_NOTE, listOf(DUNE))))

        assertEquals(listOf(false, true), listOf(moved.isOver, opened.isOver))
    }

    private companion object {
        val DUNE = RelativePath("Books/Dune.md")
        val FAVOURITES = RelativePath("Books/favoritos")
    }
}
