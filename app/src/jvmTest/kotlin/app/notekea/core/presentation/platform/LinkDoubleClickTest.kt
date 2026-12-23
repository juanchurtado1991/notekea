package app.notekea.core.presentation.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.domain.LinkOpener
import app.notekea.core.platform.domain.LinkProblem
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.components.markdown.NotekeaMarkdown
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals

/** A link that asks first, double-clicked: the scene gets the clicks where the pointer is, as a window does. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
class LinkDoubleClickTest {
    @Test
    fun `the second click of a double click leaves the question, and a later one outside it cancels`() = UiThread.run {
        val viewModel = LinkOpeningViewModel(YesOpener)
        val clock = SceneClock()
        val time = UnconfinedTestDispatcher()

        val scene = ImageComposeScene(900, 700, coroutineContext = time) {
            NotekeaTheme(false) {
                LinkOpening(viewModel) {
                    Box(Modifier.fillMaxSize()) { NotekeaMarkdown("[my invoice]($UNKNOWN)") }
                }
            }
        }

        try {
            clock.settle(scene)
            click(scene, clock)
            val once = viewModel.state.value.asked
            click(scene, clock)
            val twice = viewModel.state.value.asked
            time.scheduler.advanceTimeBy(LATER_MILLIS)
            clock.settle(scene)
            click(scene, clock)

            assertEquals(listOf(UNKNOWN, UNKNOWN, null), listOf(once, twice, viewModel.state.value.asked))
        } finally {
            scene.close()
            viewModel.viewModelScope.cancel()
        }
    }

    private fun click(scene: ImageComposeScene, clock: SceneClock) {
        listOf(PointerEventType.Move, PointerEventType.Press, PointerEventType.Release).forEach { type ->
            scene.sendPointerEvent(type, LINK, button = PointerButton.Primary.takeIf { type != PointerEventType.Move })
            clock.settle(scene)
        }
    }

    private object YesOpener : LinkOpener {
        override suspend fun open(address: String): Outcome<Unit, LinkProblem> = Outcome.Success(Unit)
    }

    private companion object {
        const val UNKNOWN = "search:query=setup"
        const val LATER_MILLIS = 501L
        val LINK = Offset(30f, 10f)
    }
}
