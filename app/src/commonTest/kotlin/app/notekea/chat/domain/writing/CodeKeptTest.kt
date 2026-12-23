package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.lookup.CalloutText
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The rules a written note's text goes through leave its code as the model wrote it. */
class CodeKeptTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader()
    )

    @Test
    fun `a comment and brackets in code stay, a title and a dead link outside it go`() = runTest {
        val code = "```bash\n# Install it\nif [[ -f setup.sh ]]; then ./setup.sh; fi\n```"
        engine.reply = { "# Another title\n\nRun it, then see [[Nowhere]] and `[[ -f x ]]`.\n\n$code\n\nDone." }

        val written = compose(
            ActionStep(ActionKind.CREATE_NOTE, title = "Setup", text = "how to install it"),
            TurnTask("write a note on how to install it"),
            VAULT,
            emptyList()
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text

        assertEquals(
            listOf(true, true, false, false),
            listOf(
                code in text,
                "see Nowhere and `[[ -f x ]]`." in text,
                "[[Nowhere]]" in text,
                "Another title" in text
            )
        )
    }

    @Test
    fun `an embed of a file that is not in the vault goes, and its caption stays without its size`() = runTest {
        engine.reply = { "# Bread\n\nLike ![[dough.png|this dough|300]] here." }

        val written = compose(
            ActionStep(ActionKind.CREATE_NOTE, title = "Bread", text = "how to knead bread"),
            TurnTask("write a note on how to knead bread"),
            VAULT,
            emptyList()
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text

        assertEquals(true, "Like this dough here." in text, text)
    }

    @Test
    fun `a site and an address in a block of code are left as they are`() {
        val pages = listOf(ReadPage("https://www.example.org/api/v1/users", "Users"))
        val code = "```\nexample.org\nhttps://www.example.org/api/v1/user\n```"

        assertEquals(
            listOf(code, code),
            listOf(SiteLinks.of(code, pages), PageLinks.kept(code, pages))
        )
    }

    @Test
    fun `words in brackets in a block of code are no slot`() {
        assertEquals(
            false,
            Placeholders.isIn("Run it:\n\n```\n(insert your name here)\n```", emptyList())
        )
    }

    @Test
    fun `a callout written in a block of code is given as written`() {
        val note = "How to write one:\n\n```\n> [!tip] Title\n> Its text.\n```"
        assertEquals(note, CalloutText.plain(note))
    }
}
