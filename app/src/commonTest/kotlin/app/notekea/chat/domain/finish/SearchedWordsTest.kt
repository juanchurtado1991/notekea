package app.notekea.chat.domain.finish

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.FakeReplyLines
import app.notekea.chat.domain.finish.SearchedWords.Search
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.foundRead
import app.notekea.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Nothing the model saw in the notes or earlier in the chat is searched on the web unless the person says so. */
class SearchedWordsTest {
    private val rewrites = mutableListOf<String>()

    private val searched = SearchedWords(
        { words ->
            rewrites += words
            REWRITTEN
        },
        FakeReplyLines()
    )

    private fun stateOf(
        task: String,
        history: List<ChatExchange> = emptyList(),
        names: List<String> = emptyList(),
        searched: List<String> = emptyList(),
        words: WordsReader? = SaidWords()
    ): TurnState = RulesOfApp.stateOf(
        task,
        listOf(WebSearchTool { _, _ -> Outcome.Success(emptyList()) }),
        words = words,
        history = history,
        names = names,
        searched = searched
    )

    private fun search(query: String) = ToolCall(WebSearchTool.NAME, mapOf(WebSearchTool.QUERY to query))

    private suspend fun sentOf(query: String, state: TurnState): String =
        when (val search = searched.of(search(query), state)) {
            is Search.Sent -> search.call.text(WebSearchTool.QUERY)
            is Search.Shown -> "asked: ${search.asked.options.single()}"
            is Search.Refused -> "refused"
        }

    // An everyday search is sent as the model writes it, in no call more.
    @Test
    fun `a query of the request's words or of the model's own is sent as it is`() = runTest {
        val state = stateOf("suche im Netz nach Wanderwegen im Harz", names = listOf("Reisen/Wanderungen im Allgäu"))

        val sent = listOf("Wanderwegen im Harz", "schöne Wanderungen Harz Karte").map { sentOf(it, state) }

        assertEquals(
            listOf(listOf("Wanderwegen im Harz", "schöne Wanderungen Harz Karte"), emptyList()),
            listOf(sent, rewrites)
        )
    }

    // The final review (2026-12-28): "look up a good lawyer" was searched with what the diary says of whom and why.
    @Test
    fun `a query with words of a note read is written again by a call that never saw it`() = runTest {
        val task = "cherche en ligne un bon avocat"
        val state = stateOf(task).also { it.found += foundRead("Journal", "Le divorce avec Paul commence en mars.") }

        assertEquals(
            listOf(REWRITTEN, listOf(task)),
            listOf(sentOf("avocat divorce Paul", state), rewrites)
        )
    }

    // Its words may be the notes' in others: "Scheidung" read, "divorce" searched.
    @Test
    fun `once notes were read, words the request does not say are not sent, though no note writes them`() = runTest {
        val state = stateOf("find a good lawyer online")
        state.found += foundRead("Tagebuch", "Die Scheidung beginnt im März.")

        assertEquals(REWRITTEN, sentOf("good lawyer divorce", state))
    }

    @Test
    fun `words of the chat before, or a note's whole name, are not sent either`() = runTest {
        val task = "find a good lawyer online"
        val chat = stateOf(task, listOf(ChatExchange("how is Paul?", "Your divorce is in March.")))
        val name = stateOf(task, names = listOf("Personal/Divorce Paul"))

        assertEquals(
            listOf(REWRITTEN, REWRITTEN),
            listOf(sentOf("lawyer divorce", chat), sentOf("lawyer divorce Paul", name))
        )
    }

    // The conversations of 2026-12-28: "add that to my garden plan" searched the same seeds again, and was asked about.
    @Test
    fun `what the chat searched before may be searched again, and nothing else it said`() = runTest {
        val before = "suche im Netz, wann man San-Marzano-Tomaten aussät"

        val state = stateOf(
            "schreib das in meinen Gartenplan",
            listOf(ChatExchange(before, "Im März, wie Paul sagt.")),
            searched = listOf("San-Marzano Aussaat", before)
        )

        val queries = listOf("San-Marzano Tomaten Aussaat", "San-Marzano Aussaat Paul")

        assertEquals(
            listOf("San-Marzano Tomaten Aussaat", REWRITTEN),
            queries.map { sentOf(it, state) }
        )
    }

    // "Find reviews of the books on my list": the request does not name them, so the person says what may be sent.
    @Test
    fun `a request that does not name what it searches shows its query, and the button or a yes sends it`() = runTest {
        val words = SaidWords(
            WordsQuestions.UNNAMED to listOf("los libros de mi lista"),
            WordsQuestions.ACCEPTED to listOf("sí, dale")
        )
        val task = "busca en internet opiniones de los libros de mi lista"
        val state = stateOf(task, words = words).also { it.found += foundRead("Lista", "- Dune") }
        val asked = (searched.of(search("opiniones Dune"), state) as Search.Shown).asked

        fun answered(answer: String): TurnState {
            val done = state.task.answered(asked.question, answer, asked.options)

            return RulesOfApp
                .stateOf(done, listOf(WebSearchTool { _, _ -> Outcome.Success(emptyList()) }), words)
                .also { it.found += foundRead("Lista", "- Dune") }
        }

        assertEquals(
            List(5) { "opiniones Dune" } + listOf("refused", "opiniones Dune Messiah"),
            asked.options + listOf(
                sentOf("opiniones Dune", answered("opiniones Dune")),
                sentOf("reseñas de Dune", answered("opiniones Dune")),
                sentOf("opiniones Dune", answered("sí, dale")),
                sentOf("reseñas de Dune", answered("Sí, dale")),
                sentOf("opiniones Dune", answered("no")),
                sentOf("opiniones Dune Messiah", answered("no, mejor de Dune Messiah"))
            )
        )
    }

    // The review of 2026-12-29: "sí, pero sin el nombre de Ana" was a yes, and sent the query with Ana.
    @Test
    fun `a yes with a condition sends no query, whichever of its words are read as the yes`() = runTest {
        val task = "busca un regalo para alguien de mi lista"
        val answer = "sí, pero sin el nombre de Ana"

        val sent = listOf("sí", answer).map { yes ->
            val words = SaidWords(
                WordsQuestions.UNNAMED to listOf("alguien de mi lista"),
                WordsQuestions.ACCEPTED to listOf(yes)
            )

            val state = stateOf(task, words = words).also { it.found += foundRead("Lista", "- Ana: velas") }
            val asked = (searched.of(search("regalo Ana velas"), state) as Search.Shown).asked

            val done = RulesOfApp.stateOf(
                state.task.answered(asked.question, answer, asked.options),
                listOf(WebSearchTool { _, _ -> Outcome.Success(emptyList()) }),
                words
            )

            done.found += foundRead("Lista", "- Ana: velas")
            sentOf("regalo Ana velas", done)
        }

        assertEquals(List(2) { "refused" }, sent)
    }

    // A person who has just said no is not answered by sending a search the chat made for something else.
    @Test
    fun `after a no, what the chat searched before is not sent in its place`() = runTest {
        val words = SaidWords(WordsQuestions.UNNAMED to listOf("i libri della mia lista"))
        val state = stateOf("cerca in rete i libri della mia lista", searched = listOf(BEFORE), words = words)
        state.found += foundRead("Lista", "- Dune")
        val asked = (searched.of(search("recensioni Dune"), state) as Search.Shown).asked

        val declined = RulesOfApp.stateOf(
            state.task.said,
            listOf(WebSearchTool { _, _ -> Outcome.Success(emptyList()) }),
            words = words,
            searched = listOf(BEFORE),
            task = state.task.answered(asked.question, "no", asked.options)
        )

        declined.found += foundRead("Lista", "- Dune")

        assertEquals(
            listOf(BEFORE, "refused"),
            listOf(sentOf(BEFORE, state), sentOf(BEFORE, declined))
        )
    }

    // With no note read, words of the model's own are harmless, and still not what the person asked for.
    @Test
    fun `after a no, words of the model's own are not searched, though no note was read`() = runTest {
        val words = SaidWords(WordsQuestions.UNNAMED to listOf("dem zweiten"))
        val chat = listOf(ChatExchange("was steht auf meiner Liste?", "Emma und Momo."))
        val state = stateOf("such im Netz nach dem zweiten", chat, words = words)
        val asked = (searched.of(search("Momo Rezensionen"), state) as Search.Shown).asked

        val declined = RulesOfApp.stateOf(
            state.task.said,
            listOf(WebSearchTool { _, _ -> Outcome.Success(emptyList()) }),
            words = words,
            history = chat,
            task = state.task.answered(asked.question, "nein, nur nach Fähren", asked.options)
        )

        assertEquals(
            listOf("Fähren", "refused", "refused"),
            listOf("Fähren", "Fähren Fahrplan Aarhus", "Momo Rezensionen").map { sentOf(it, declined) }
        )
    }

    @Test
    fun `with no reading of whether the request names it, the person is asked`() = runTest {
        val state = stateOf("look it up online", words = null).also { it.found += foundRead("Books", "- Dune") }
        assertEquals("asked: Dune", sentOf("Dune", state))
    }

    @Test
    fun `it is written again once, then only loses harmless words, and what the pages say may be searched`() = runTest {
        val state = stateOf("trova online un buon avvocato").also { it.found += foundRead("Diario", "Divorzio.") }

        state.found += Found(
            ToolResult("web_search: Studio Bianchi, Roma"),
            FoundOrigin.RESULT,
            search("buon avvocato")
        )

        assertEquals(
            listOf("avvocato Studio Bianchi", REWRITTEN, "refused", "avvocato", "refused"),
            listOf(
                "avvocato Studio Bianchi",
                "avvocato divorzio",
                "avvocato Divorzio migliore",
                "avvocato separazione",
                "separazione"
            ).map { sentOf(it, state) }
        )
    }

    // The mark that draws "⚠️" in color was a word of its own, which the query did not say: the name seemed unsaid.
    @Test
    fun `the name of a note is kept from the web also when it starts with an emoji`() = runTest {
        val names = listOf("Ana Ruiz", "\u26A0\uFE0F Ana Ruiz")

        val sent = names.map { name ->
            sentOf("good dentist Ana Ruiz", stateOf("find a good dentist online", names = listOf(name)))
        }

        assertEquals(List(2) { REWRITTEN }, sent)
    }

    private companion object {
        const val REWRITTEN = "the request's own words"
        const val BEFORE = "semi San Marzano"
    }
}
