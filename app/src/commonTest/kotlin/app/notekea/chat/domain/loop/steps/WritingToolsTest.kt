package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.tool.app.CalculateTool
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The held-out suite of 2026-12-09: "ponle un total a la tabla" wrote 5050 for 7050, a sum the model made up, as
 * writing had no calculator. Writing works out its figures with the app's.
 */
class WritingToolsTest {
    @Test
    fun `writing works out its figures with the app`() {
        val names = loopToolsets()
            .of(kind = WorkKind.WRITE, task = "ponle un total a la tabla", isWeb = false)
            .tools
            .map { it.name }

        assertTrue(actual = CalculateTool.NAME in names)
    }
}
