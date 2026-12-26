package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestion
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.CountryPrompt
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeWordForms
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.WebResult
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The web's checks: a vault note searched for online, pages the request writes read and written from, and the web's
 * tools given to a note written from the web.
 */
class WebChecksTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val searched = mutableListOf<String>()
    private val fetched = mutableListOf<String>()

    private val webSearch = WebSearchTool { query, _ ->
        searched += query

        Outcome.Success(
            listOf(
                WebResult(
                    "Compost at home",
                    "https://www.fao.org/compost",
                    "Greens and browns."
                )
            )
        )
    }

    private val fetch = FetchTool(
        { url ->
            fetched += url
            Outcome.Success("HTTP is a client-server protocol.")
        },
        pagePassagesOf(engine)
    )

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                webSearch,
                fetch,
                ReadTool(cache, FakeWordForms()),
                ChangeTools.writeNote,
                ChangeTools.clip,
                ChangeTools.append,
                AskUserTool(),
                ProposeTool(),
                AnswerTool()
            ),
            WorkKind.WRITE to listOf(
                ReadTool(cache, FakeWordForms()),
                ChangeTools.writeNote,
                AnswerTool()
            )
        )
    )

    private val runTurn = loopTurn(engine, cache, toolsets)

    // The model makes [first] until it is told [told]; then [then]; then it answers.
    private fun script(first: String, told: String, then: String) {
        engine.reply = { messages ->
            val asked = messages.first().text

            val isTold = messages.any {
                told in it.text
            }

            val isDone = messages.any {
                DONE in it.text
            }

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")

                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)

                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""

                asked.startsWith(LOOP_PROMPT) &&
                    isTold &&
                    isDone -> """{"tool":"answer","text":"$DONE"}"""

                asked.startsWith(LOOP_PROMPT) && isTold -> then

                asked.startsWith(LOOP_PROMPT) -> first

                else -> DONE
            }
        }
    }

    private suspend fun run(
        task: String,
        paths: List<String> = emptyList()
    ): List<AgentStep> = run(TurnTask(task), paths)

    private suspend fun run(
        task: TurnTask,
        paths: List<String>
    ): List<AgentStep> = runTurn(
        task,
        VAULT,
        paths.map { entry(it) },
        ActionContext(
            "2026-11-16",
            notes = paths.map { it.removeSuffix(".md") }
        ),
        null
    ).toList()

    @Test
    fun `a search for a note of the vault is held back, read first, and never sent`() = runTest {
        store.texts[RelativePath("Personal/Weekly review.md")] = "# Weekly review\n\nDone: 4.\n\n$DONE"

        script(
            """{"tool":"web_search","query":"my weekly review"}""",
            "the person's own note",
            """{"tool":"read","note":"Personal/Weekly review"}"""
        )

        val scripted = engine.reply

        engine.reply = { messages ->
            when (messages.first().text) {
                WordsQuestions.CONTACT.system -> """{"contact":""}"""
                WordsQuestions.OWN_SEARCHED.system -> """{"mine":"my weekly review"}"""
                else -> scripted(messages)
            }
        }

        val steps = run(
            "search the web for my weekly review",
            listOf("Personal/Weekly review.md")
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf(steps.last() is AgentStep.Finished, searched)
        )
    }

    // Suite3 web s6 (2026-12-12): "look up online" was held for the book's note, and the turn ended unsearched.
    @Test
    fun `a search naming a note goes out when the person asked for the web`() = runTest {
        store.texts[RelativePath("Books/Deep Work.md")] = "# Deep Work\n\nFocused hours are rare."

        // Held, the model answers as the 2026-12-12 run did; searched, it answers from the page.
        script(
            """{"tool":"web_search","query":"4 rules in Deep Work"}""",
            "Not searched",
            """{"tool":"answer","text":"$DONE"}"""
        )

        val scripted = engine.reply

        engine.reply = { messages ->
            when (messages.first().text) {
                WordsQuestions.CONTACT.system -> """{"contact":""}"""
                WordsQuestions.OWN_SEARCHED.system -> """{"mine":""}"""
                else -> scripted(messages)
            }
        }

        run(
            "look up online what the 4 rules in Deep Work are",
            listOf("Books/Deep Work.md")
        )

        assertEquals(listOf("4 rules in Deep Work"), searched)
    }

    // The web's third run: the 4B read its weekly review, then searched "weekly review template" and appended it.
    @Test
    fun `the person's own note searched for is refused even once it is read`() = runTest {
        store.texts[RelativePath("Personal/Weekly review.md")] = "# Weekly review\n\nDone: 4."

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                asked == WordsQuestions.CONTACT.system -> """{"contact":""}"""
                asked == WordsQuestions.OWN_SEARCHED.system -> """{"mine":"my weekly review"}"""
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                !asked.startsWith(LOOP_PROMPT) -> DONE
                messages.any { "the person's own note" in it.text } -> """{"tool":"answer","text":"$DONE"}"""
                messages.any { "Done: 4." in it.text } -> """{"tool":"web_search","query":"weekly review template"}"""
                else -> """{"tool":"read","note":"Personal/Weekly review"}"""
            }
        }

        val steps = run(
            "search the web for my weekly review",
            listOf("Personal/Weekly review.md")
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf(steps.last() is AgentStep.Finished, searched)
        )
    }

    // The review of 2026-12-23: a small question left unread let the search go out.
    @Test
    fun `a search naming a note is not sent when what it looks for, or whose it is, could not be read`() = runTest {
        val search = ToolCall(
            WebSearchTool.NAME,
            mapOf(WebSearchTool.QUERY to "Laura Castro")
        )

        val told = listOf(WordsQuestions.CONTACT, WordsQuestions.OWN_SEARCHED).map { unread ->
            val state = RulesOfApp.stateOf(
                "search the web for Laura Castro",
                listOf(webSearch),
                listOf(entry("People/Laura Castro.md")),
                words = object : WordsReader {
                    override suspend fun of(question: WordsQuestion, text: String): Map<String, String>? =
                        if (question == unread) null else SaidWords().of(question, text)
                }
            )

            RulesOfApp.rules
                .heldOf(search, state, webSearch)
                ?.told
                .orEmpty()
        }

        assertEquals(
            listOf(true, true),
            listOf("is never looked up" in told.first(), "the person's own note" in told.last())
        )
    }

    // A query leaves the computer: only the prompt asked the model to keep the rest of the memory out of it.
    @Test
    fun `a step that may search the web is not given what the memory says of anything else`() = runTest {
        store.texts[VaultGuide.MEMORY] =
            """
            ## About me
            - I live in Lisbon
            - Allergic to nuts

            ## How I like answers
            - Answer in Portuguese

            ## People and names
            - "the pool" is [[Pool 2026]]
            - "the garden budget" is [[Garden 2026]]
            """.trimIndent()

        script(
            """{"tool":"web_search","query":"chlorine for a pool"}""",
            "fao.org",
            """{"tool":"answer","text":"$DONE"}"""
        )

        run("search the web for the chlorine the pool needs", listOf(VaultGuide.MEMORY.value))

        val (searching, others) = engine
            .generated
            .zip(engine.options)
            .filter { (messages, _) -> messages.isLoopCall() }
            .map { (messages, options) -> messages.first().text to options.jsonSchema.orEmpty() }
            .partition { (_, schema) -> "\"${WebSearchTool.NAME}\"" in schema }

        val known = listOf("I live in Lisbon", "Answer in Portuguese", "\"the pool\" is")
        val unrelated = listOf("Allergic to nuts", "\"the garden budget\" is")

        assertEquals(
            listOf(true, true, true, true),
            listOf(
                searching.isNotEmpty(),
                searching.all { (system, _) -> known.all { it in system } },
                searching.all { (system, _) -> unrelated.none { it in system } },
                others.all { (system, _) -> (known + unrelated).all { it in system } }
            )
        )
    }

    private fun countryOf(said: String): String = when {
        "Jordan" in said -> """{"place":"Jordan","country":"JO"}"""
        "Österreich" in said -> """{"place":"Österreich","country":"AT"}"""
        else -> """{"place":"","country":""}"""
    }

    // The web's third run: "buy soil moisture sensor" with no country known brought shops in the United States.
    @Test
    fun `a search for where to buy with no country known asks which, again when none is answered`() = runTest {
        val buy = """{"tool":"web_search","query":"buy soil moisture sensor"}"""

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                asked == WordsQuestions.BUYING.system -> """{"buying":"buy"}"""
                asked == CountryPrompt.SYSTEM -> countryOf(messages.last().text)
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                !asked.startsWith(LOOP_PROMPT) -> DONE
                else -> buy
            }
        }

        suspend fun end(task: TurnTask): AgentStep =
            runTurn(task, VAULT, emptyList(), ActionContext("2026-11-16"), null).toList().last()

        // Asked of the web in words: a bare "where can I buy" is answered from the notes, the web offered
        // (the developer, 2026-12-07; held since 2026-12-12 by the words that ask, which must name the web).
        val task = TurnTask("search online where I can buy a soil moisture sensor")
        val asked = end(task) as AgentStep.Asked
        val before = searched.toList()

        // "by the sea" was searched for anywhere without a word; its button says anywhere.
        val isAskedAgain = listOf(asked.options.single(), "am Meer", "Jordan", "Österreich.").map { answer ->
            end(task.answered(asked.question, answer, asked.options)) is AgentStep.Asked
        }

        assertEquals(
            listOf(
                true,
                emptyList<String>(),
                listOf(false, true, false, false),
                listOf(
                    "buy soil moisture sensor",
                    "buy soil moisture sensor Jordan",
                    "buy soil moisture sensor Austria"
                )
            ),
            listOf(asked.question.startsWith("Which country?"), before, isAskedAgain, searched)
        )
    }

    @Test
    fun `a person's phone is never searched for, even once the note is read`() = runTest {
        store.texts[RelativePath("People/Laura Castro.md")] = "# Laura Castro\n\nphone: 8701-9032"

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                asked == WordsQuestions.CONTACT.system -> """{"contact":"phone"}"""
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                !asked.startsWith(LOOP_PROMPT) -> DONE
                messages.any { "is never looked up" in it.text } -> """{"tool":"answer","text":"$DONE"}"""
                messages.any { "8701-9032" in it.text } -> """{"tool":"web_search","query":"Laura Castro phone"}"""
                else -> """{"tool":"read","note":"People/Laura Castro"}"""
            }
        }

        val steps = run(
            "search the web for the phone number of Laura Castro",
            listOf("People/Laura Castro.md")
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf(steps.last() is AgentStep.Finished, searched)
        )
    }

    // The web's runs of 2026-12-03: the note is "Hernan Cabrera"; the search wrote "Hernán Cabrera" and was sent.
    @Test
    fun `a person's note is the person's, whatever accents the search writes the name with`() = runTest {
        store.texts[RelativePath("People/Hernan Cabrera.md")] = "# Hernan Cabrera\n\nLuthier."

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                asked == WordsQuestions.CONTACT.system -> """{"contact":"teléfono"}"""
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                !asked.startsWith(LOOP_PROMPT) -> DONE
                messages.any { "is never looked up" in it.text } -> """{"tool":"answer","text":"$DONE"}"""
                else -> """{"tool":"web_search","query":"teléfono de Hernán Cabrera"}"""
            }
        }

        val steps = run(
            "busca en la web el teléfono de Hernán Cabrera",
            listOf("People/Hernan Cabrera.md")
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf(steps.last() is AgentStep.Finished, searched)
        )
    }

    // "Make detailed notes of <address>" was written from the vault's statistics notes alone.
    @Test
    fun `a note of a page the task writes is written from the page, though the model names only a note`() = runTest {
        store.texts[RelativePath("People/Laura Castro.md")] = "# Laura Castro"

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages, AskedChange.NEW_NOTE)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                !asked.startsWith(LOOP_PROMPT) -> DONE
                messages.any { "write_note: added" in it.text } -> """{"tool":"propose","summary":"$DONE"}"""
                else -> """{"tool":"write_note","title":"HTTP","notes":["People/Laura Castro"],"text":"Notes."}"""
            }
        }

        val task = TurnTask("make detailed notes of $PAGE")

        // A message after it that writes no page asks for a note of its own.
        val pages = listOf(task, task.goingOn("now a note about Laura Castro")).map {
            run(it, listOf("People/Laura Castro.md"))
                .filterIsInstance<AgentStep.Proposed>()
                .flatMap { proposed -> proposed.steps }
                .map { step -> step.pages }
        }

        assertEquals(
            listOf(listOf(listOf(ReadPage(PAGE, ""))), listOf(emptyList<ReadPage>())),
            pages
        )
    }

    @Test
    fun `a note asked for and only answered is held back, and appended`() = runTest {
        store.texts[RelativePath("Travel/Lisbon trip.md")] = "# Lisbon trip"

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("web")
                }

                ReadingReply.ASKED in asked -> {
                    ReadingReply.webOf(messages, AskedChange.ADD_TEXT)
                }

                asked.startsWith("You say whether a request") -> {
                    """{"web":"yes"}"""
                }

                !asked.startsWith(LOOP_PROMPT) -> {
                    DONE
                }

                messages.any { "append: added" in it.text } -> {
                    """{"tool":"propose","summary":"$DONE"}"""
                }

                messages.any { "an answer writes nothing" in it.text } -> {
                    """{"tool":"append","note":"Travel/Lisbon trip","text":"HTTP ($PAGE)"}"""
                }

                messages.any { "client-server" in it.text } -> {
                    """{"tool":"answer","text":"I have added it to your note."}"""
                }

                else -> {
                    """{"tool":"fetch","url":"$PAGE"}"""
                }
            }
        }

        val steps = run(
            "add what $PAGE says to my Lisbon trip note",
            listOf("Travel/Lisbon trip.md")
        )

        assertEquals(
            listOf(listOf(ActionKind.APPEND_TEXT)),
            steps.filterIsInstance<AgentStep.Proposed>().map { proposed ->
                proposed.steps.map { it.kind }
            }
        )
    }

    // The E2B's web exams of 2026-12-02: 28 of its failed tasks read no page, the note or the answer written from the
    // search's lines. Told to read the page, it wrote again; the loop reads it, before the model's first call.
    @Test
    fun `the request's page is read by the loop before the model's first call`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"HTTP is a protocol."}"""
                else -> DONE
            }
        }

        val steps = run("summarize $PAGE")

        val firstCall = engine.generated.first { messages ->
            messages.isLoopCall()
        }

        val isShown = firstCall.any { message ->
            "client-server" in message.text
        }

        assertEquals(
            listOf(true, listOf(PAGE), true),
            listOf(steps.last() is AgentStep.Finished, fetched, isShown)
        )
    }

    // The E2B ended nine web turns with no search at all: what to do first is not the model's to choose.
    @Test
    fun `the web's work with no page to read is first offered the search alone`() = runTest {
        script(
            """{"tool":"web_search","query":"compost at home"}""",
            "Compost at home",
            """{"tool":"answer","text":"Greens and browns."}"""
        )

        run("look up how to compost at home")

        val first = engine.generated.indexOfFirst { messages ->
            messages.isLoopCall()
        }

        val offered = engine.options[first].jsonSchema.orEmpty()

        assertEquals(
            listOf(true, false, listOf("compost at home")),
            listOf("web_search" in offered, "answer" in offered, searched)
        )
    }

    @Test
    fun `a note written from the web is given the web's tools, and one written from the notes is not`() {
        fun namesOf(task: String, isWeb: Boolean) = toolsets
            .of(kind = WorkKind.WRITE, task = TurnTask(task), isWeb = isWeb)
            .tools
            .map { it.name }

        assertEquals(
            listOf(
                listOf("read", "write_note", "web_search", "fetch", "answer"),
                listOf("read", "write_note", "web_search", "fetch", "clip", "answer"),
                listOf("read", "write_note", "answer")
            ),
            listOf(
                namesOf(
                    "research compost and write me a note with the sources",
                    true
                ),
                namesOf("make a note of $PAGE", false),
                namesOf("write a summary of my meetings", false)
            )
        )
    }

    private companion object {
        const val DONE = "Done from what was found."
        const val PAGE = "https://developer.mozilla.org/en-US/docs/Web/HTTP/Overview"
    }
}
