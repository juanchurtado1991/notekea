package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.loop.route.RouterQuestions.FOLLOWS
import app.notekea.chat.domain.loop.route.RouterQuestions.NO
import app.notekea.chat.domain.loop.route.RouterQuestions.PERSON
import app.notekea.chat.domain.loop.route.RouterQuestions.SAVE
import app.notekea.chat.domain.loop.route.RouterQuestions.SEARCHES
import app.notekea.chat.domain.loop.route.RouterQuestions.WRITES
import app.notekea.chat.domain.loop.route.RouterQuestions.YES
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.prompt.ShortAsked
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.TextFolder

/**
 * The first call of a turn, a cheap one: which kind of work the request is, so the loop is given only that work's
 * tools, which skill fits it, and whether it needs the web, which a request about a private person never gets
 * (`docs/agent-loop.md`). An unread reply is [WorkKind.ASK].
 */
class TurnRouter(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    /**
     * The request a turn works on: [task], or the [earlier] one and [task] when [task] only goes on with it ("créala"
     * after "…quiero guardarlas en una nota nueva" made an empty note, the dogfood round of 2026-12-08).
     */
    suspend fun requestOf(task: String, earlier: String?): String {
        if (earlier.isNullOrBlank()) return task

        val isFollowing = saysYes(
            messages = RouterQuestions.followsOf(task = task, earlier = earlier),
            field = FOLLOWS
        )

        return if (isFollowing) "$earlier${PastedText.GOES_ON}$task" else task
    }

    suspend fun route(task: String, skills: List<Skill>): TurnRoute {
        val route = changeAskedLast(task = task, skills = skills)
            ?: workOf(task = task, skills = skills)

        if (route.kind !in WEB_WORKS) return route

        // The web's offer taken asks for it by the app's own words: copied by the model, a long question was cut,
        // and the notes were searched again (the first batch's web 5, 2026-12-15).
        val isOffered = WebAsked.isOfferTaken(task = task)

        // A page's address the person writes asks for the web by itself, but of a change, which reads that page alone
        // ([Toolsets]); otherwise the model says from the words.
        val isPaged = route.kind != WorkKind.ORGANIZE && WebAsked.pagesOf(task = task).isNotEmpty()

        val isWeb =
            isOffered ||
                isPaged ||
                asksWeb(task = task, kind = route.kind)

        // The web only when the person asks for it (the developer, 2026-12-07): otherwise the notes answer, and a
        // question they do not hold offers the web.
        val isPrivate = isWeb && isAboutPerson(task = task)

        // "Busca en internet: como arreglo un iphone" asks how, yet the web in its words: a search, never help with
        // the app, which explained how to search instead (the web offer's own request, 2026-12-14).
        val isSearch = route.kind == WorkKind.HELP || (isOffered && route.kind == WorkKind.ASK)
        val kind = if (isSearch) WorkKind.WEB else route.kind
        // What is written is asked only of the web's turns and of a change that writes a page's address: there the
        // tools a turn is given depend on it.
        val isPageNamed = WebAsked.pagesOf(task = task).isNotEmpty()
        val writes = if (isWeb || isPageNamed) writesOf(task = task) else null

        if (isWeb && !isPrivate) return route.copy(kind = kind, isWeb = true, writes = writes)

        // A private person's life is never looked up on the web either, nor offered: the notes hold it or do not.
        return route.copy(
            kind = if (route.kind == WorkKind.WEB) WorkKind.ASK else route.kind,
            isPrivate = isPrivate,
            writes = writes
        )
    }

    /** Whether [task] asks to find out about a private person: the web is never searched nor offered for one. */
    suspend fun isAboutPerson(task: String): Boolean = saysYes(
        messages = RouterQuestions.personOf(task = task),
        field = PERSON
    )

    /**
     * What [task] asks written in the notes, null when the reply cannot be read. Asked apart from the work: a list of
     * the verbs that write said it before, and knew only the words and the two languages it held.
     */
    suspend fun writesOf(task: String): Writes? {
        // A request that goes on in other messages, the newest first: each is asked alone, and the first that asks
        // something written says it. Asked together, "search how long seeds take" and "add that to my garden plan"
        // were read as the search alone (first batch's web 1, 2026-12-16).
        val messages = task.split(PastedText.GOES_ON).reversed()
        var said: Writes? = null

        for (message in messages) {
            said = writesOfOne(message = message)
            if (said != Writes.NOTHING) break
        }

        return said
    }

    private suspend fun writesOfOne(message: String): Writes? {
        val said = replyTo(
            messages = RouterQuestions.writesOf(task = PastedText.wordsOf(request = message)),
            field = WRITES,
            values = Writes.entries.map { it.written }
        )

        return Writes.entries.firstOrNull { it.written == said }
    }

    /** Whether [task] asks to keep the chat's last [answer] as a note, word for word: "ok save that", "guárdalo". */
    suspend fun isSaveAsked(task: String, answer: String): Boolean = saysYes(
        messages = RouterQuestions.saveOf(task = task, answer = answer),
        field = SAVE
    )

    /** Whether [task] takes the chat's offer to search the web for [question], in any words: "dale", "yes please". */
    suspend fun isSearchTaken(task: String, question: String): Boolean = saysYes(
        messages = RouterQuestions.searchesOf(task = task, question = question),
        field = SEARCHES
    )

    private suspend fun workOf(task: String, skills: List<Skill>): TurnRoute {
        // Room for the longest skill name as well: one longer than the reply's room was cut, and the reply unread.
        val longest = skills
            .map { modelJson.quoted(text = it.name) }
            .maxByOrNull { it.length }
            .orEmpty()

        val tokens = ROUTE_TOKENS + llmEngine.countTokens(text = longest)

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = messagesOf(task = task, skills = skills),
                options = GenerationOptions(
                    maxTokens = tokens,
                    temperature = 0f,
                    jsonSchema = schemaOf(skills = skills)
                )
            )
        } catch (_: LlmException) {
            return NONE
        }

        val fields = modelJson.fields(json = json) ?: return NONE

        val skill = skills.firstOrNull { skill ->
            skill.name == fields[SKILL]
        }

        // A skill that needs one work's tools has them, whatever work the model said.
        val said = skill?.work ?: WorkKind.entries.firstOrNull {
            it.written == fields[WORK]
        } ?: WorkKind.ASK

        val kind = if (isAnswered(said = said, task = task, skill = skill)) WorkKind.ASK else said

        // A skill's own tools are only for its work: a step made twice is not followed by cards or a chart.
        val withheld =
            skills.flatMap { it.tools } - skill?.tools.orEmpty() + skill?.instead.orEmpty()

        return TurnRoute(
            kind = kind,
            skill = skill,
            withheld = withheld.toSet()
        )
    }

    // A skill whose work is an answer writes a note only when the person's words ask for one; a text the request
    // gives (an answer typed to be saved, "guárdalo" and the summary) is written.
    private suspend fun isAnswered(said: WorkKind, task: String, skill: Skill?): Boolean {
        // "garden plan in one line pls" wrote the whole note again as a line (practice, 2026-12-18).
        val isShort =
            said == WorkKind.WRITE &&
                skill == null &&
                ShortAsked.isIn(task = task)

        val isWrittenAnswer = isShort || (said == WorkKind.WRITE && skill?.isAnswer == true)
        if (!isWrittenAnswer) return false
        if (PastedText.of(request = task) != null) return false
        return writesOf(task = task) == Writes.NOTHING
    }

    // A question of yes or no, asked apart from the work and from each other: beside the work, a small model takes
    // a yes to the web for a vote for the web's work, and questions of the notes go to the web. Its reply is one
    // [field]; unread or failed, it is a no.
    private suspend fun saysYes(messages: List<ChatMessage>, field: String): Boolean = replyTo(
        messages = messages,
        field = field,
        values = listOf(YES, NO)
    ) == YES

    private suspend fun replyTo(
        messages: List<ChatMessage>,
        field: String,
        values: List<String>
    ): String? {
        // The reply as the model writes it, a field a line: room for it and a few tokens to spare, as a reply cut
        // before its "}" is read as no.
        val longest = values.maxBy { it.length }
        val reply = "{\n  \"$field\": \"$longest\"\n}"

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = messages,
                options = GenerationOptions(
                    maxTokens = llmEngine.countTokens(text = reply) + SPARE_TOKENS,
                    temperature = 0f,
                    jsonSchema = oneOf(field = field, values = values)
                )
            )
        } catch (_: LlmException) {
            return null
        }

        return modelJson.fields(json = json)?.get(field)
    }

    // Asked in words alone (the developer, 2026-12-07): "que es ghost serializer" went to the web, though a note
    // answers it. A question the notes do not hold is answered so, with the web offered.

    /**
     * Whether [task] asks for the web in its own words. A bare yes was not enough: the 12B at 3 bits said yes to "a q
     * hora abre el castillo de sintra?" (held-out case 10), so the words that ask are copied too, and must be there.
     */
    private suspend fun asksWeb(task: String, kind: WorkKind): Boolean {
        // The person's own words, without a question back, a file attached or an earlier answer kept: the words
        // copied are looked for there, and the reply is sized from them, not from a run of one letter.
        val said = PastedText.wordsOf(request = task)

        // Nothing of it names the web or a search: no copy of its words could, so the model is not asked.
        val folded = foldedOf(text = said)
        if (!isWebNamed(folded = folded)) return false

        // A change that only says "search" searches the notes it changes: "search duplicate recipes and delete them".
        // What it dictates after a colon asks nothing ("añade la tarea: buscar en internet vuelos a Roma"); after
        // one that asks nothing yet, it does: "Nota Dune: busca en internet cuántas páginas tiene y ponlo".
        val before = folded.substringBefore(delimiter = ": ")
        val asking = if (MADE.containsMatchIn(input = before)) before else folded

        val isNamed =
            WEB_NAMED.containsMatchIn(input = asking) || RESEARCHED.containsMatchIn(input = asking)

        if (kind == WorkKind.ORGANIZE && !isNamed) return false

        val reply = "{\n  \"$WORDS\": \"${said.take(n = MOST_WORDS)}\",\n  \"$WEB\": \"$YES\"\n}"

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = webMessagesOf(task = task),
                options = GenerationOptions(
                    maxTokens = llmEngine.countTokens(text = reply) + SPARE_TOKENS,
                    temperature = 0f,
                    jsonSchema = WEB_SCHEMA
                )
            )
        } catch (_: LlmException) {
            return false
        }

        val fields = modelJson.fields(json = json) ?: return false
        val words = fields[WORDS]?.trim().orEmpty()

        val copied = foldedOf(text = words)
        val isCopied = copied.isNotEmpty() && folded.contains(other = copied)

        // The words copied must name the web or a search of it: the 12B at 3 bits copied the whole question "a q
        // hora abre el palacio da pena en sintra?" as its asking words (third web suite 1, 2026-12-12).
        // The web named always asks; a search verb asks unless what it searches is the person's notes.
        val isNotes = NOTES_SEARCHED.containsMatchIn(input = copied) &&
            !WEB_NAMED.containsMatchIn(input = copied)

        return isCopied &&
            !isNotes &&
            isWebNamed(folded = copied) &&
            fields[WEB] == YES
    }

    private fun isWebNamed(folded: String): Boolean =
        WEB_NAMED.containsMatchIn(input = folded) || WEB_SEARCHED.containsMatchIn(input = folded)

    // Accents, case and spacing aside: "buscalo en internet" written, "búscalo en internet" copied.
    private fun foldedOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .replace(regex = SPACES, replacement = " ")
        .trim()

    private fun webMessagesOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a request to a person's notes app asks to use the web. Reply with JSON. " +
                "words: the request's own words that ask to search, research or look something up on the " +
                "internet, the web or online, in any language (busca en internet, investiga, look it up), " +
                "copied as written; \"\" when no words of it ask that. web: $YES only when words holds them, " +
                "or the request writes a page's address to read or keep. web: $NO for any other request, even " +
                "a question of a fact of the world, a price or where to buy something: the person's notes " +
                "are looked in first, and the web is offered to them."
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $task")
    )

    // A change the newest message asks for, when the request it goes on with was a question: "ok ponle un total a la
    // tabla" after two questions of the budget was routed with them as one, and answered (held-out 2, batch 20k). The
    // message is routed with those before it as context ("and in my Recipes folder" alone reads as a move, the
    // review), and a change it asks is the turn's work, the questions before it read with it.
    private suspend fun changeAskedLast(task: String, skills: List<Skill>): TurnRoute? {
        if (PastedText.GOES_ON !in task) return null
        val joined = workOf(task = task, skills = skills)
        if (joined.kind != WorkKind.ASK) return joined
        val message = task.substringAfterLast(delimiter = PastedText.GOES_ON)
        val earlier = task.substringBeforeLast(delimiter = PastedText.GOES_ON)
        val newest = "$message\n\n(Said after: $earlier. Route what this newest message asks.)"
        val last = workOf(task = newest, skills = skills)
        return if (last.kind in CHANGES) last else joined
    }

    private fun messagesOf(task: String, skills: List<Skill>): List<ChatMessage> {
        val kinds =
            WorkKind.entries.joinToString(separator = "\n") { "- ${it.written}: ${it.description}" }

        val ways = skills.joinToString(separator = "\n") { "- ${it.name}: ${it.description}" }

        return listOf(
            ChatMessage(
                role = ChatRole.SYSTEM,
                text = "You say how a request to a notes app is worked on. Reply with JSON. A request that " +
                    "asks to change anything at all is not ask, even when it first looks something up " +
                    "(find my recipes and tag them: organize). A question of how to do something in the app " +
                    "(how do I…, ¿cómo…?, is there a shortcut) or of what the chat can do is help, never done for " +
                    "them. A request that names anything in the notes is never talk. A request with a note to write (in a " +
                    "note X, make a note) is write, even when it compares or summarizes. Adding a task, a tag, " +
                    "a property or a link to a note is organize, never write.\n\n" +
                    "work, one of:\n$kinds\n\nskill, a way of doing it, or $NO_SKILL when no one fits:\n$ways"
            ),
            ChatMessage(role = ChatRole.USER, text = "Request: ${shownOf(task = task)}")
        )
    }

    // The work is said by the person's words; a long text given for a note is shown by its start and its end, where
    // words asking for it may stand ("…\n\nguárdalo en Recetas"). Shown whole, an overview to be saved ("ok save
    // that" and its 40 lines) was routed to ask, and nothing was saved (held-out 12, the 12B at 4 bits, batch 18q).
    private fun shownOf(task: String): String {
        val given = PastedText
            .of(request = task)
            ?.takeIf {
                it.length > MOST_GIVEN * 2
            }
            ?: return task

        val shown = "${given.take(n = MOST_GIVEN)}\n…\n${given.takeLast(n = MOST_GIVEN)}"
        return task.replace(oldValue = given, newValue = shown)
    }

    private fun oneOf(field: String, values: List<String>): String {
        val quoted = values.joinToString(separator = ",") { "\"$it\"" }

        return "{\"type\":\"object\",\"properties\":{\"$field\":{\"enum\":[$quoted]}}," +
            "\"required\":[\"$field\"]}"
    }

    // A skill's name is the vault's own text, so it is quoted: written bare, one holding a quote breaks the schema
    // and every turn is routed to ask.
    private fun schemaOf(skills: List<Skill>): String {
        val kinds = WorkKind.entries.joinToString(separator = ",") { "\"${it.written}\"" }

        val names = (skills.map { it.name } + NO_SKILL)
            .joinToString(separator = ",") { modelJson.quoted(text = it) }

        return "{\"type\":\"object\",\"properties\":{\"$WORK\":{\"enum\":[$kinds]}," +
            "\"$SKILL\":{\"enum\":[$names]}},\"required\":[\"$WORK\",\"$SKILL\"]}"
    }

    private companion object {
        const val WORK = "work"
        const val SKILL = "skill"
        const val NO_SKILL = "none"
        const val WEB = "web"
        const val WORDS = "words"
        const val MOST_WORDS = 60
        val SPACES = Regex(pattern = "\\s+")

        // Labelled word lists (the person's own words are the rule: the web only when asked in them), accents folded:
        // the web named ("internet", "online", "google"), or a search ("busca", "look it up") not of the notes.
        val WEB_NAMED = Regex(pattern = "\\b(internet|web|online|en linea|en la red|googl\\w*)\\b")

        val WEB_SEARCHED = Regex(
            pattern = "\\b(busc\\w*|search\\w*|look (it |this |that )?up|investig\\w*|research\\w*)\\b"
        )

        // A search never of the notes alone, even in a change of them.
        val RESEARCHED = Regex(pattern = "\\b(investig\\w*|research\\w*)\\b")

        // A labelled word list, accents folded: something written or changed is asked for, before a colon.
        val MADE = Regex(
            pattern = "\\b(make|turn|(re)?write|draft|shorten|change|replace|edit|create|add|append|insert|include|put|cut|" +
                "save|haz\\w*|deja\\w*|(re)?escrib\\w*|redact\\w*|acort\\w*|cambi\\w*|conviert\\w*|cre[ae]\\w*|" +
                "agreg\\w*|anad\\w*|pon\\w*|met[ea]\\w*|inclu[iy]\\w*|guard\\w*|" +
                "new note|nueva nota|nota nueva|(note|nota) (about|on|sobre|acerca))\\b"
        )

        val NOTES_SEARCHED = Regex(
            pattern = "\\b(busc\\w*|search\\w*|look (it |this |that )?up)( \\w+){0,3} " +
                "(notes?|notas?|vault|apuntes|journal|diario)\\b"
        )

        private val CHANGES = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)
        const val MOST_GIVEN = 300
        const val ROUTE_TOKENS = 40
        const val SPARE_TOKENS = 8

        // The works that can use the web: only they are asked whether the request needs it. Help is asked too, as a
        // search asked in the person's words is no question about the app, and organizing, as "look it up online and
        // add it to the note" is often routed there (practice web of 2026-12-17).
        val WEB_WORKS = setOf(
            WorkKind.ASK,
            WorkKind.WRITE,
            WorkKind.ORGANIZE,
            WorkKind.WEB,
            WorkKind.HELP
        )

        val WEB_SCHEMA =
            "{\"type\":\"object\",\"properties\":{\"$WORDS\":{\"type\":\"string\",\"maxLength\":$MOST_WORDS}," +
                "\"$WEB\":{\"enum\":[\"$YES\",\"$NO\"]}},\"required\":[\"$WORDS\",\"$WEB\"]}"

        val NONE = TurnRoute(kind = WorkKind.ASK, skill = null)
    }
}
