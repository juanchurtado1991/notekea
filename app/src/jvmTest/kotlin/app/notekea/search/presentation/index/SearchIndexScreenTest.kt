package app.notekea.search.presentation.index

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.texts
import app.notekea.search.domain.IndexProgress
import app.notekea.search.domain.SkipReason
import app.notekea.search.domain.SkippedNote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * The search index's status, details and notice, rendered headless: what each state says,
 * and what a click on the status, Rebuild index and Dismiss send.
 */
class SearchIndexScreenTest {
    private val clock = SceneClock(5)

    @Test
    fun `the status says how far a run is, how many notes are ready, or that search is unavailable`() {
        val running = SearchIndexState(
            true,
            IndexProgress(1204, 337)
        )

        val ready = SearchIndexState(readyNotes = 1204)

        val failed = SearchIndexState(readyNotes = 3, error = IndexRunError.Model)

        val shown = listOf(running, ready, failed).map { state ->
            render { SearchIndexStatus(state, {}) }.texts
        }

        assertEquals(
            listOf(
                "Indexing · 27 %",
                "1,204 notes ready to search",
                "Search unavailable"
            ),
            shown.map { it.single() }
        )
    }

    @Test
    fun `a click on the status opens its details, a second one closes them, and Rebuild index starts over`() {
        val intents = mutableListOf<SearchIndexIntent>()

        val start = SearchIndexState(
            true,
            IndexProgress(
                1204,
                340,
                skipped = listOf(SkippedNote(HUGE, SkipReason.TOO_LARGE))
            ),
            2.minutes
        )

        val opened = render(listOf(STATUS)) {
            DetailsHost(start, intents)
        }.texts

        val closed = render(listOf(STATUS, STATUS)) {
            DetailsHost(start, intents)
        }.texts

        render(listOf(STATUS, "Rebuild index")) {
            DetailsHost(start, intents)
        }

        assertTrue(
            "340 of 1,204 notes · about 2 minutes left" in opened,
            opened.toString()
        )

        assertTrue(
            "Huge export.md — larger than 5 MB" in opened,
            opened.toString()
        )

        assertTrue(
            "Rebuild index" !in closed,
            closed.toString()
        )

        assertEquals(
            SearchIndexIntent.OnRebuildClick,
            intents.last()
        )
    }

    /** The status with its details opening and closing as the ViewModel does on its intents. */
    @Composable
    private fun DetailsHost(start: SearchIndexState, intents: MutableList<SearchIndexIntent>) {
        var state by remember { mutableStateOf(start) }

        SearchIndexStatus(state) { intent ->
            intents += intent

            state = when (intent) {
                SearchIndexIntent.OnDetailsToggle -> {
                    state.copy(
                        isDetailsOpen = !state.isDetailsOpen
                    )
                }

                SearchIndexIntent.OnDetailsDismiss -> {
                    state.copy(isDetailsOpen = false)
                }

                else -> {
                    state
                }
            }
        }
    }

    @Test
    fun `the first run's notice says the notes are being read, and Dismiss hides it`() {
        val intents = mutableListOf<SearchIndexIntent>()

        val notice = render(listOf("Dismiss")) {
            SearchIndexNotice({ intents += it })
        }.texts

        assertTrue(notice.any { it.startsWith("Notekea is reading your notes.") })

        assertEquals(
            listOf<SearchIndexIntent>(SearchIndexIntent.OnNoticeDismiss),
            intents
        )
    }

    private class Rendered(val texts: List<String>)

    private fun render(
        clicks: List<String> = emptyList(),
        content: @Composable () -> Unit
    ): Rendered {
        var texts = emptyList<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) { content() }
            }.use { scene ->
                clock.settle(scene)

                clicks.forEach {
                    scene.clickText(it) { clock.settle(scene) }
                }

                texts = scene.texts()
            }
        }

        return Rendered(texts)
    }

    private companion object {
        val HUGE = RelativePath("Huge export.md")
        const val STATUS = "Indexing · 28 %"
        const val WIDTH = 900
        const val HEIGHT = 600
    }
}
