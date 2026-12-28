package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionKind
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

/**
 * What a rewrite leaves out is told, however short (the review of 2026-12-28: a list of short lines came back with six
 * of them missing, and nothing said so).
 */
class GoneLinesTest {
    @Test
    fun `the short lines a rewrite left out are told on its step, those it kept in other marks are not`() = runTest {
        val list = RelativePath("Reis/Paklijst.md")
        val store = FakeNoteContentStore()
        store.texts[list] = "- Touw\n- Ana bellen\n- [ ] Tent\n- Zeep\n- Touw\n- 3 kaarsen voor Ana"
        val engine = FakeLlmEngine().apply { reply = { "## Kopen\n\n1. 2 kaarsen voor Ana\n2. Touw\n\n- [ ] Tent" } }

        val step = NoteRewriter(engine, NoteTextCache(store)).of(
            ActionStep(ActionKind.REWRITE_NOTE, listOf(list), text = "netjes"),
            VAULT,
            listOf(entry(list.value))
        )

        assertEquals(listOf("Ana bellen", "Zeep", "Touw", "3"), step.leftOut)
    }

    @Test
    fun `a line put in order, in a table or beside others is not gone`() {
        val body = "- Rope\n- Call Ana\n- Milk, 2 bottles"
        val table = "| What | How many |\n| --- | --- |\n| Milk, bottles | 2 |\n| Rope | |\n\nCall Ana today."

        assertEquals(
            listOf(emptyList(), emptyList()),
            listOf("- Call Ana\n- Milk, 2 bottles\n- Rope", table).map { GoneLines.of(it, body) }
        )
    }

    @Test
    fun `a sentence left out of a paragraph is told, in a script without spaces too`() {
        assertEquals(
            listOf(listOf("Trae cuerda."), listOf("縄を買う。")),
            listOf(
                GoneLines.of("Salimos el lunes temprano.", "Salimos el lunes temprano. Trae cuerda."),
                GoneLines.of("月曜日に出る。牛乳を買う。", "月曜日に出る。縄を買う。牛乳を買う。")
            )
        )
    }

    // Two languages in one note were taken for a translation, and the half left out went unsaid.
    @Test
    fun `a note of two languages that loses one says it, and a translation says how many lines it has`() {
        val body = "- Llamar a la abogada mañana\n- Buy the rope for the tent"
        val shopping = "- Rope\n- Candles\n- Bottles"

        assertEquals(
            listOf<Any?>(listOf("Llamar a la abogada mañana"), null, emptyList<String>(), 3 to 2),
            listOf(
                GoneLines.of("- Buy the rope for the tent", body),
                GoneLines.fewerIn("- Buy the rope for the tent", body),
                GoneLines.of("- Cuerda\n- Velas", shopping),
                GoneLines.fewerIn("- Cuerda\n- Velas", shopping)
            )
        )
    }
}
