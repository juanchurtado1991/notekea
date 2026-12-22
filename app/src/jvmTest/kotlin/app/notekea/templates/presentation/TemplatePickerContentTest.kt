package app.notekea.templates.presentation

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.click
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The template picker palette, rendered headless on the AWT event thread: a click on a row chooses
 * that template, and Create, without a templates folder, asks for it with the example template in the app's language.
 */
class TemplatePickerContentTest {
    private val clock = SceneClock(3)

    @Test
    fun `clicking a template chooses it, and create asks for the folder with its example`() {
        val rows = listOf("Meeting notes", "Weekly review").map {
            TemplatePickerRow(RelativePath("Templates/$it.md"), it)
        }

        val listed = clicks(
            TemplatePickerState(true, rows = rows, hasTemplates = true),
            {
                click(FIRST) { clock.render(this) }
                click(SECOND) { clock.render(this) }
            }
        )

        val created = clicks(
            TemplatePickerState(true, hasFolder = false),
            // Create by its word, wherever the layout puts the button.
            {
                clickText(CREATE) { clock.render(this) }
            }
        )

        assertEquals(
            listOf(
                TemplatePickerIntent.OnRowClick(0),
                TemplatePickerIntent.OnRowClick(1)
            ) to
                listOf("Meeting notes" to true),
            listed to created.filterIsInstance<TemplatePickerIntent.OnCreateFolderClick>().map {
                it.exampleName to
                    it.exampleText.startsWith("---\ntags: meeting\n---\n# {{title}}\n")
            }
        )
    }

    private fun clicks(
        state: TemplatePickerState,
        act: ImageComposeScene.() -> Unit
    ): List<TemplatePickerIntent> {
        val intents = mutableListOf<TemplatePickerIntent>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    TemplatePickerContent(
                        state,
                        PreviewPlatformConventions.linux,
                        {
                            if (it !is TemplatePickerIntent.OnQueryChange) intents += it
                        }
                    )
                }
            }.use { scene ->
                clock.settle(scene)
                scene.act()
            }
        }

        return intents
    }

    companion object {
        private const val DENSITY = 1.5f
        private const val WINDOW_HEIGHT = 640
        private const val WINDOW_WIDTH = 1200
        private const val CREATE = "Create"
        private val FIRST = Offset(600f, 227f)
        private val SECOND = Offset(600f, 287f)
    }
}
