package app.notekea.feature.settings.presentation.about

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.headlessScene
import app.notekea.feature.settings.domain.update.PublishedVersion
import app.notekea.feature.settings.domain.update.UpdateCheck
import app.notekea.feature.settings.presentation.about.update.AboutUpdates
import app.notekea.feature.settings.presentation.about.update.UpdateState
import kotlin.test.Test
import kotlin.test.assertEquals

class AboutUpdatesTest {
    private val clock = SceneClock(6)

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun `the keyboard stays on the button while it asks and answers, and the answer is announced`() {
        val state = mutableStateOf(UpdateState())
        val focused = mutableListOf<List<String>>()
        var announced = emptyList<String>()

        UiThread.run {
            headlessScene(WIDTH, HEIGHT, Density(1f)) {
                NotekeaTheme(false) { AboutUpdates(state.value, {}) }
            }.use { scene ->
                clock.settle(scene)
                scene.sendKeyEvent(KeyEvent(Key.Tab, KeyEventType.KeyDown))

                listOf(
                    UpdateState(),
                    UpdateState(isChecking = true),
                    UpdateState(check = UpdateCheck.Available(PublishedVersion(1, 0, 1)))
                ).forEach {
                    state.value = it
                    clock.settle(scene)
                    focused += textsWhere(scene) { node -> node.config.getOrNull(SemanticsProperties.Focused) == true }
                }

                announced = textsWhere(scene) {
                    it.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite
                }
            }
        }

        assertEquals(
            listOf(listOf("Check for updates"), listOf("Checking…"), listOf("Open the download page")),
            focused
        )

        assertEquals(listOf("Updates", "Version 1.0.1 is out"), announced)
    }

    private fun textsWhere(scene: ImageComposeScene, isWanted: (SemanticsNode) -> Boolean): List<String> = scene
        .semanticsOwners
        .flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }
        .filter(isWanted)
        .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
        .map { it.text }

    private companion object {
        const val HEIGHT = 300
        const val WIDTH = 600
    }
}
