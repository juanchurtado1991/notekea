package app.notekea.feature.suggestions.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.feature.suggestions.domain.SuggestionFixtures.lookOf
import app.notekea.feature.suggestions.domain.facts.FactCheck
import app.notekea.feature.suggestions.domain.facts.FactLines
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class ModelLooksThreadsTest {
    private val engine = FakeLlmEngine()

    private val looks = ModelLooks(
        FactLines(JetBrainsMarkdownLinkFinder()),
        FactCheck(engine),
        FolderChoice(engine),
        engine
    )

    @Test
    fun `the notes are looked at again while the model is asked, and no answer is lost`() {
        val kinds = setOf(SuggestionKind.FOLDERS)
        val roots = (1..NOTES).associate { "Note $it.md" to "Text." }
        val look = lookOf(roots + ("Homes/Flat.md" to "A flat."))

        runBlocking(Dispatchers.Default) {
            val asking = launch { looks.ask(look, kinds) {} }
            while (asking.isActive) looks.of(look, kinds)
        }

        assertEquals(ModelLooks.Said(emptyList(), false), looks.of(look, kinds))
    }

    private companion object {
        const val NOTES = 2_000
    }
}
