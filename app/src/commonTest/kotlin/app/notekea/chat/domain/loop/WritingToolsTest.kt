package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertTrue

/** Writing works out its figures with the app's calculator, never a sum the model makes up. */
class WritingToolsTest {
    @Test
    fun `writing works out its figures with the app`() {
        val names = loopToolsets()
            .of(kind = WorkKind.WRITE, task = TurnTask("ponle un total a la tabla"), isWeb = false)
            .tools
            .map { it.name }

        assertTrue(CalculateTool.NAME in names)
    }
}
