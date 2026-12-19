package app.notekea.connections.presentation

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.connections.domain.NoteMentions
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.PassageSnippet
import app.notekea.core.notes.domain.index.RelatedNote
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.nodes
import app.notekea.core.presentation.rightClickText
import app.notekea.core.presentation.texts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The connections at the note's foot, rendered headless: which sections show and their counts, the errors they say,
 * their rows, and what their clicks and hover actions send.
 */
class ConnectionItemsScreenTest {
    private val clock = SceneClock(frames = 5)
    private val sent = mutableListOf<String>()

    /** The keys of the rows the last [render] showed. */
    private var keys = emptyList<Any>()

    private val actions = ConnectionActions(
        onOpen = { sent += "open ${it.value}" },
        onReveal = { path, range -> sent += "reveal ${path.value} $range" },
        onOpenBeside = { sent += "beside ${it.value}" },
        onInsertLink = { sent += "link ${it.value}" }
    )

    @Test
    fun `each section shows with its count only when it has notes, and Related says an error`() {
        val shown = render(mentions = MENTIONS)
        val empty = render(related = RelatedNotesState(isIndexReady = true))

        val failed = render(
            related = RelatedNotesState(isIndexReady = true, error = IndexRunError.Model)
        )

        val titles = listOf("Linked from", "Mentioned without a link", "Related")

        assertTrue(
            actual = shown.containsAll(elements = titles) && shown.count { it == "1" } == 3,
            message = shown.toString()
        )

        assertEquals(
            expected = listOf(
                emptyList(),
                listOf("Related", "Related notes need the search model, which could not be loaded.")
            ),
            actual = listOf(empty, failed)
        )
    }

    @Test
    fun `a line ends the note above its connections, and there is none without them`() {
        render(mentions = MENTIONS)
        val withConnections = keys
        render(related = RelatedNotesState(isIndexReady = true))

        assertEquals(
            expected = Pair<Any?, List<Any>>(FOOT_LINE_KEY, emptyList()),
            actual = withConnections.firstOrNull() to keys
        )
    }

    @Test
    fun `a related row opens its note on a click, and opens it beside or links it from its hover actions`() {
        render(
            hoverText = "Tomato soup",
            clicks = listOf("Insert link", "Open to the side"),
            textClicks = listOf("Tomato soup")
        )

        assertEquals(
            expected = listOf("link $SOUP", "beside $SOUP", "open $SOUP"),
            actual = sent
        )
    }

    @Test
    fun `a linked row reveals the mention in its note and says how many times it names the note`() {
        val shown = render(
            related = RelatedNotesState(),
            mentions = MENTIONS,
            textClicks = listOf("Weekly menu")
        )

        assertTrue(
            actual = listOf("Weekly menu", "Recipes · 2 mentions", "Monday: Arepas and soup.").all {
                it in shown
            },
            message = shown.toString()
        )

        assertEquals(expected = listOf("reveal $MENU 8..17"), actual = sent)
    }

    @Test
    fun `an unlinked row links on its Link button`() {
        val intents = mutableListOf<NoteMentionsIntent>()

        render(
            mentions = MENTIONS,
            onMentionsIntent = { intents += it },
            hoverText = "Lisbon trip",
            textClicks = listOf("Link")
        )

        assertEquals(
            expected = listOf<NoteMentionsIntent>(NoteMentionsIntent.OnLink(mention = UNLINKED)),
            actual = intents
        )
    }

    @Test
    fun `a row's menu opens its note, or opens it to the side`() {
        render(mentions = MENTIONS, onScene = ::openThenOpenBeside)

        render(
            related = RELATED.copy(
                linked = listOf(RelativePath(value = MENU)),
                isLinkedOpen = true
            ),
            onScene = ::openBeside
        )

        assertEquals(
            expected = listOf("reveal $MENU 8..17", "beside $MENU", "beside $MENU"),
            actual = sent
        )
    }

    @Test
    fun `an unlinked row shows Link without the pointer on it`() {
        val shown = render(mentions = MENTIONS)

        assertTrue(
            actual = "Link" in shown,
            message = shown.toString()
        )
    }

    @Test
    fun `a row's actions reach screen readers, with Related's on hover only on screen`() {
        var unlinked = emptyList<String>()
        var related = emptyList<String>()

        render(
            mentions = MENTIONS.copy(
                mentions = NoteMentions(linked = emptyList(), unlinked = listOf(UNLINKED))
            ),
            related = RelatedNotesState(),
            onScene = { unlinked = it.customActionLabels() }
        )

        val shown = render(onScene = { related = it.customActionLabels() })

        assertEquals(
            expected = Triple(listOf("Link"), listOf("Open to the side", "Insert link"), false),
            actual = Triple(unlinked, related, "Insert link" in shown)
        )
    }

    private fun ImageComposeScene.customActionLabels(): List<String> = nodes().flatMap { node ->
        node
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
            .map { it.label }
    }

    @Test
    fun `a failed search says so and tries again, never that nothing was found`() {
        val intents = mutableListOf<NoteMentionsIntent>()

        val shown = render(
            mentions = NoteMentionsState(note = RelativePath(value = AREPAS), searchFailed = true),
            onMentionsIntent = { intents += it },
            textClicks = listOf("Try again")
        )

        assertEquals(
            expected = Triple(true, true, listOf<NoteMentionsIntent>(NoteMentionsIntent.OnRetry)),
            actual = Triple(
                "The notes could not be searched." in shown,
                "Linked from" in shown,
                intents
            )
        )
    }

    @Test
    fun `a long list of mentions composes only its visible rows`() {
        val many = (1..MANY_MENTIONS).map { index ->
            UNLINKED.copy(source = RelativePath(value = "Note $index.md"))
        }

        val shown = render(
            related = RelatedNotesState(),
            mentions = NoteMentionsState(
                mentions = NoteMentions(linked = many, unlinked = emptyList())
            )
        )

        val rows = shown.count { it.startsWith(prefix = "Note ") }

        assertTrue(
            actual = rows in 1..MAX_COMPOSED_ROWS,
            message = "$rows rows"
        )
    }

    private fun openThenOpenBeside(scene: ImageComposeScene) {
        scene.rightClickText(text = "Weekly menu") { clock.settle(scene = scene) }

        scene.clickText(text = "Open") {
            repeat(times = MENU_CLOSE_SETTLES) { clock.settle(scene = scene) }
        }

        openBeside(scene = scene)
    }

    private fun openBeside(scene: ImageComposeScene) {
        scene.rightClickText(text = "Weekly menu") { clock.settle(scene = scene) }
        scene.clickText(text = "Open to the side") { clock.settle(scene = scene) }
    }

    private fun render(
        related: RelatedNotesState = RELATED,
        mentions: NoteMentionsState = NoteMentionsState(),
        onMentionsIntent: (NoteMentionsIntent) -> Unit = {},
        hoverText: String? = null,
        clicks: List<String> = emptyList(),
        textClicks: List<String> = emptyList(),
        onScene: (ImageComposeScene) -> Unit = {}
    ): List<String> {
        var texts = emptyList<String>()
        val list = LazyListState()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    LazyColumn(state = list) {
                        connectionItems(
                            related = related,
                            mentions = mentions,
                            onRelatedIntent = {},
                            onMentionsIntent = onMentionsIntent,
                            actions = actions
                        ) { it() }
                    }
                }
            }.use { scene ->
                clock.settle(scene = scene)

                hoverText?.let { hover(scene = scene, text = it) }

                texts = scene.texts()
                keys = list.layoutInfo.visibleItemsInfo.map { it.key }
                onScene(scene)

                clicks.forEach {
                    scene.clickDescription(description = it) { clock.settle(scene = scene) }
                }

                textClicks.forEach {
                    scene.clickText(text = it) { clock.settle(scene = scene) }
                }
            }
        }

        return texts
    }

    private fun hover(scene: ImageComposeScene, text: String) {
        val node = scene.nodes().first {
            it
                .config
                .getOrNull(SemanticsProperties.Text)
                ?.any { t -> t.text == text } == true
        }

        scene.sendPointerEvent(
            eventType = PointerEventType.Move,
            position = node.boundsInRoot.center
        )

        clock.settle(scene = scene)
    }

    private companion object {
        const val AREPAS = "Recipes/Arepas.md"
        const val MENU = "Recipes/Weekly menu.md"
        const val SOUP = "Recipes/Tomato soup.md"
        const val PASSAGE = "Summer tomatoes from the beds make it sweeter."
        const val MANY_MENTIONS = 500
        const val MAX_COMPOSED_ROWS = 30
        const val MENU_CLOSE_SETTLES = 10
        const val WIDTH = 320
        const val HEIGHT = 600
        val RELATED = RelatedNotesState(
            related = listOf(
                RelatedNote(
                    path = RelativePath(value = SOUP),
                    score = 1f,
                    snippet = PassageSnippet(text = PASSAGE, highlight = PASSAGE.indices)
                )
            ),
            isIndexReady = true
        )
        val UNLINKED = NoteMention(
            source = RelativePath(value = "Travel/Lisbon trip.md"),
            range = 9..14,
            count = 1,
            passage = "We found arepas by the river.",
            highlight = 9..14
        )
        val MENTIONS = NoteMentionsState(
            note = RelativePath(value = AREPAS),
            mentions = NoteMentions(
                linked = listOf(
                    NoteMention(
                        source = RelativePath(value = MENU),
                        range = 8..17,
                        count = 2,
                        passage = "Monday: Arepas and soup.",
                        highlight = 8..13
                    )
                ),
                unlinked = listOf(UNLINKED)
            )
        )
    }
}
