package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note is rewritten from its own text, its lists numbered, and a figure it does not write fails it. */
class NoteRewriterTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cv = RelativePath("CV Daniela.md")

    private val rewriter = NoteRewriter(
        engine,
        NoteTextCache(store)
    )

    private val step = ActionStep(
        ActionKind.REWRITE_NOTE,
        listOf(cv),
        text = "formatéala con secciones"
    )

    private suspend fun rewritten(reply: String): Any = try {
        engine.reply = { reply }

        rewriter
            .of(step, VAULT, listOf(entry(cv.value)))
            .content
            .single()
            .text
    } catch (problem: ComposeProblem) {
        problem.problem
    }

    @Test
    fun `a note is written again, and a figure it does not write fails it`() = runTest {
        store.texts[cv] = "Daniela Pérez. Gestión de proyectos, 5 años. Inteligencia artificial."

        val formatted = "## Perfil\n\n1. Gestión de proyectos, 5 años\n2. Inteligencia artificial"
        val invented = "## Perfil\n\nGestión de proyectos, 5 años, 12 clientes."

        assertEquals(
            listOf<Any>("$formatted\n", ActionProblem.NotKept),
            listOf(rewritten(formatted), rewritten(invented))
        )
    }

    // The Mac's probe of 2026-12-07: the Arepas written again lost its picture, "![[plate.png|240]]" made "!240".
    @Test
    fun `a note written again keeps its links, pictures and block ids, or fails`() = runTest {
        store.texts[cv] = "Daniela Pérez. ^perfil\n\n![[foto.png|240]] Ver [[Proyectos]]."

        val kept = "## Perfil\n\nDaniela Pérez. ^perfil\n\n![[foto.png|240]]\n\nVer [[Proyectos]]."
        val lost = "## Perfil\n\nDaniela Pérez.\n\n!240 Ver Proyectos."

        assertEquals(
            listOf<Any>("$kept\n", ActionProblem.NotKept),
            listOf(rewritten(kept), rewritten(lost))
        )
    }

    // The user suite of 2026-12-09: the summary of Dune formatted as a table left out its "#Dune" and "[[Dune]]",
    // each on a line of its own, and nothing was written. Such lines are put back at the end.
    @Test
    fun `lines that are only a link or a tag, left out, are put back at the end`() = runTest {
        store.texts[cv] = "# Dune\n\nRated 5.\n\n#Dune\n\n[[Dune]]"

        assertEquals(
            "| Rating | 5 |\n\n#Dune\n[[Dune]]\n",
            rewritten("| Rating | 5 |")
        )
    }

    // A block id alone is its paragraph's: put at the end it would be another's, so the rewrite still fails.
    @Test
    fun `a block id left out is not put back, and the rewrite fails`() = runTest {
        store.texts[cv] = "Rated 5.\n^rating\n\n[[Dune]]"
        assertEquals(ActionProblem.NotKept, rewritten("| Rating | 5 |"))
    }

    // The developer's use of 2026-12-10: a contract of 2,444 words was refused whole. A note the context cannot hold is
    // written again part by part, its sections in order.
    @Test
    fun `a note too long for one call is written again part by part`() = runTest {
        val first = "# Terms\n\n" + "The freelancer works for the client. ".repeat(18).trim()
        val second = "# Payment\n\n" + "The client pays through the site. ".repeat(18).trim()
        store.texts[cv] = "$first\n\n$second"
        engine.tokensOf = { it.length }

        engine.reply = { it.last().text.substringAfter("The note:\n") }

        assertEquals(
            listOf<Any>("$first\n\n$second\n", 2),
            listOf(written(), engine.generated.size)
        )
    }

    // The review of 2026-12-11: a part that came back empty or cut short was joined to the others, its text lost.
    @Test
    fun `of a note in parts, one written back short is refused`() = runTest {
        val first = "# Terms\n\n" + "The freelancer works for the client. ".repeat(18).trim()
        val second = "# Payment\n\n" + "The client pays through the site. ".repeat(18).trim()
        store.texts[cv] = "$first\n\n$second"
        engine.tokensOf = { it.length }

        engine.reply = {
            val part = it.last().text.substringAfter("The note:\n")
            if (part.startsWith("# Payment")) "# Payment" else part
        }

        assertEquals(ActionProblem.NotKept, written())
    }

    private suspend fun goneLines(): List<String> = rewriter
        .of(step, VAULT, listOf(entry(cv.value)))
        .gone

    private suspend fun written(): Any = try {
        engine.generated.clear()

        rewriter
            .of(step, VAULT, listOf(entry(cv.value)))
            .content
            .single()
            .text
    } catch (problem: ComposeProblem) {
        problem.problem
    }

    // The developer's feedback, 2026-12-10: "sin los números de página" took "13" out of "Page 2 of 13", and the
    // contract was refused. A figure left out is said on the card; one added still fails it.
    @Test
    fun `a figure left out is kept to show on the card, and one added still fails`() = runTest {
        store.texts[cv] = "## Page 2\n\nContract Page 2 of 13\n\nThe fee is 450 a month."

        val dropped = try {
            engine.reply = { "## Fees\n\nThe fee is 450 a month." }

            rewriter
                .of(step, VAULT, listOf(entry(cv.value)))
                .dropped
        } catch (problem: ComposeProblem) {
            problem.problem
        }

        assertEquals(
            listOf<Any>(listOf("13"), ActionProblem.NotKept),
            listOf(dropped, rewritten("## Fees\n\nThe fee is 450 a month, 99 clients."))
        )
    }

    // Held-out 16 (2026-12-11): Café con leche made a recipe left out "Mornings in Lisbon taste like this too." and
    // was refused. It is written once more with the sentence named; left out again, it was refused until 2026-12-29,
    // and so was every note asked to be shorter: the card now lists it.
    @Test
    fun `a sentence left out is named in one more writing, and left out again the card lists it`() = runTest {
        store.texts[cv] =
            "Half strong coffee, half hot milk. Mornings in Lisbon taste like this too."

        val recipe = "## Ingredients\n\n- Half strong coffee\n- Half hot milk"
        val kept = "$recipe\n\nMornings in Lisbon taste like this too."

        engine.reply = {
            if ("left out" in it.last().text) kept else recipe
        }

        val named = written()

        engine.reply = { recipe }

        assertEquals(
            listOf<Any>("$kept\n", listOf("Mornings in Lisbon taste like this too."), 4),
            listOf(named, goneLines(), engine.generated.size)
        )
    }

    // The review of 2026-12-29: a paragraph made shorter in other words showed no warning at all.
    @Test
    fun `a note written in other words says it is replaced whole, one that keeps its lines does not`() = runTest {
        val note = "Yesterday we walked along the river until sunset and talked about moving abroad."
        store.texts[cv] = note
        val longer = "$note\n\nPacking boxes, selling furniture, learning Portuguese, finding schools: everything waits."

        val ends = listOf("A long stroll; perhaps leaving someday.", longer, "$note Again.").map { reply ->
            engine.reply = { reply }
            rewriter.of(step, VAULT, listOf(entry(cv.value))).isReplaced
        }

        assertEquals(listOf(true, false, false), ends)
    }

    @Test
    fun `a rewrite that only ticked a task is refused, never shown with the tick undone`() = runTest {
        store.texts[cv] = "- [ ] Milk\n- [ ] Bread"

        val ticked = listOf("- [x] Milk\n- [ ] Bread", "- [ ] Bread\n- [x] Milk").map {
            rewritten(it)
        }

        assertEquals(
            listOf<Any>(ActionProblem.NotKept, "- [ ] Bread\n- [ ] Milk\n"),
            ticked
        )
    }

    // "ordena mi lista de lectura alfabeticamente" (practice, 2026-12-17): its boxes came back all ticked.
    @Test
    fun `a list put in order keeps each task's box as the note has it`() = runTest {
        store.texts[cv] = "- [x] [[Pragmatic]]\n- [ ] [[Dune]]\n- [ ] [[Sapiens]]"

        assertEquals(
            "- [ ] [[Dune]]\n- [x] [[Pragmatic]]\n- [ ] [[Sapiens]]\n",
            rewritten("- [x] [[Dune]]\n- [x] [[Pragmatic]]\n- [x] [[Sapiens]]")
        )
    }
}
