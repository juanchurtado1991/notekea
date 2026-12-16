package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.route.AskedChange
import app.notekea.chat.domain.plan.ActionKind
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A call that is not the change asked is told so, by the reading of the request and no list of verbs: both models set
 * status to tracked on every project for "tag the notes that have a status property with tracked" (the fifth run).
 */
class AskedOtherwiseTest {
    private fun toldOf(kind: ActionKind, vararg asked: AskedChange): Boolean = AskedOtherwise.of(
        kind = kind,
        asked = asked.toSet()
    ) != null

    @Test
    fun `a change that answers none of those asked is told so`() {
        assertEquals(
            expected = List(size = 5) { true },
            actual = listOf(
                toldOf(ActionKind.ADD_TASK, AskedChange.TAG),
                toldOf(ActionKind.ADD_TASK, AskedChange.RENAME),
                toldOf(ActionKind.APPEND_TEXT, AskedChange.ADD_TASK),
                toldOf(ActionKind.SET_PROPERTY, AskedChange.TAG),
                toldOf(ActionKind.COMPLETE_TASK, AskedChange.PROPERTY)
            )
        )
    }

    @Test
    fun `one that answers a change asked, or a request read with none, is left alone`() {
        assertEquals(
            expected = List(size = 6) { false },
            actual = listOf(
                toldOf(ActionKind.ADD_TASK, AskedChange.TAG, AskedChange.ADD_TASK),
                toldOf(ActionKind.ADD_TASK, AskedChange.ADD_TEXT),
                toldOf(ActionKind.ADD_TASK),
                toldOf(ActionKind.SET_PROPERTY, AskedChange.PROPERTY, AskedChange.TAG),
                toldOf(ActionKind.APPEND_TEXT, AskedChange.MOVE),
                toldOf(ActionKind.ADD_TAG, AskedChange.MOVE)
            )
        )
    }
}
