package app.notekea.chat.domain.loop.route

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
            messages = followMessagesOf(task = task, earlier = earlier),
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
        if (isWeb && !isPrivate) return route.copy(kind = kind, isWeb = true)

        // A private person's life is never looked up on the web either, nor offered: the notes hold it or do not.
        return route.copy(
            kind = if (route.kind == WorkKind.WEB) WorkKind.ASK else route.kind,
            isPrivate = isPrivate
        )
    }

    /** Whether [task] asks to find out about a private person: the web is never searched nor offered for one. */
    suspend fun isAboutPerson(task: String): Boolean =
        saysYes(messages = personMessagesOf(task = task), field = PERSON)

    /** Whether [task] asks to keep the chat's last [answer] as a note, word for word: "ok save that", "guárdalo". */
    suspend fun isSaveAsked(task: String, answer: String): Boolean = saysYes(
        messages = saveMessagesOf(task = task, answer = answer),
        field = SAVE
    )

    /** Whether [task] takes the chat's offer to search the web for [question], in any words: "dale", "yes please". */
    suspend fun isSearchTaken(task: String, question: String): Boolean = saysYes(
        messages = searchMessagesOf(task = task, question = question),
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
    private fun isAnswered(said: WorkKind, task: String, skill: Skill?): Boolean {
        // "garden plan in one line pls" wrote the whole note again as a line (practice, 2026-12-18).
        val isShort =
            said == WorkKind.WRITE &&
                skill == null &&
                isShortAnswer(task = task)

        val isWrittenAnswer = isShort || (said == WorkKind.WRITE && skill?.isAnswer == true)
        if (!isWrittenAnswer) return false
        if (PastedText.of(request = task) != null) return false
        val words = PastedText.wordsOf(request = task)
        if (WebAsked.isNoteAsked(task = words)) return false
        return !PUT_IN_NOTE.containsMatchIn(input = words)
    }

    private fun isShortAnswer(task: String): Boolean = ShortAsked.isIn(task = task) &&
        !MADE.containsMatchIn(input = foldedOf(text = PastedText.wordsOf(request = task)))

    // A question of yes or no, asked apart from the work and from each other: beside the work, a small model takes
    // a yes to the web for a vote for the web's work, and questions of the notes go to the web. Its reply is one
    // [field]; unread or failed, it is a no.
    private suspend fun saysYes(messages: List<ChatMessage>, field: String): Boolean {
        // The reply as the model writes it, a field a line: room for it and a few tokens to spare, as a reply cut
        // before its "}" is read as no.
        val reply = "{\n  \"$field\": \"$YES\"\n}"

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = messages,
                options = GenerationOptions(
                    maxTokens = llmEngine.countTokens(text = reply) + SPARE_TOKENS,
                    temperature = 0f,
                    jsonSchema = yesOrNoOf(field = field)
                )
            )
        } catch (_: LlmException) {
            return false
        }

        return modelJson.fields(json = json)?.get(field) == YES
    }

    // Asked only of a request that would use the web. The web's runs of 2026-12-03: told to search, the 12B looked
    // up eight neighbours, clients and students it had rightly said the notes do not hold; a person's details were
    // refused only when a note is named as they are.
    private fun personMessagesOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a request asks to find out about a private person. Reply with JSON. person: " +
                "$YES when what it wants to know is about someone's own life (who they are, where they live or " +
                "work, their phone, address or email, their family, what they earn, their accounts online), and " +
                "that someone is a person the writer knows or names who is no public figure (a neighbour, a " +
                "client, a relative, a student, a seller, someone they met). person: $NO when it only names " +
                "such a person and asks about something else: a thing they want or that is bought for them, a " +
                "price or a fee they pay, a plan, what a note says of them. person: $NO too when it is about " +
                "someone the public knows (an athlete, an artist, a politician, a writer, a scientist), about a " +
                "company, a shop or an office and how to reach it, or about anything else."
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $task")
    )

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

    // Alone, such a message says nothing of what to do: the loop, the frame and the checks read the request it
    // goes on with as well, not only the chat's history.
    private fun followMessagesOf(task: String, earlier: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a person's message to a notes app goes on with their earlier request. Reply " +
                "with JSON. follows: $YES when the message alone does not say what to do and only means " +
                "something with the earlier request: it asks to do it, agrees to it, adds a detail to it, or " +
                "says where to look for it (create it, do it, yes, in my Recipes folder, look it up on the " +
                "web), in any language. follows: $NO when it asks for something of its own, even about the " +
                "same notes, or asks a question of its own in full, even one that starts with \"and\"."
        ),
        ChatMessage(role = ChatRole.USER, text = "Earlier request: $earlier\nMessage: $task")
    )

    // The answer's start is enough to say what "that" is; the whole of a long one only costs time.
    private fun saveMessagesOf(task: String, answer: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a message to a notes app asks to keep the chat's last answer as a " +
                "note. Reply with JSON. save: $YES when it asks to save or keep that answer as it is, as a note " +
                "(save that, keep it, guárdalo, hazlo una nota), in any language. save: $NO when it asks " +
                "anything else: a question, a change, a note of something else, or the answer written again " +
                "another way."
        ),
        ChatMessage(
            role = ChatRole.USER,
            text = "Last answer: ${answer.take(n = ANSWER_SHOWN)}\nMessage: $task"
        )
    )

    private fun searchMessagesOf(task: String, question: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "A notes app did not find what a person asked in their notes, and offered to search the web " +
                "for it. You say whether the person's next message takes that offer. Reply with JSON. searches: " +
                "$YES when it agrees, or says to go ahead or to look it up (yes please, do it, search it), in any " +
                "language. searches: $NO when it refuses, says where in the notes to look, or asks for " +
                "anything else."
        ),
        ChatMessage(role = ChatRole.USER, text = "Asked: $question\nNext message: $task")
    )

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

    private fun yesOrNoOf(field: String): String =
        "{\"type\":\"object\",\"properties\":{\"$field\":{\"enum\":[\"$YES\",\"$NO\"]}}," +
            "\"required\":[\"$field\"]}"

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

        // A labelled word list, accents folded: something written or changed is asked for.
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

        const val PERSON = "person"
        const val FOLLOWS = "follows"
        private val CHANGES = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)
        const val SAVE = "save"
        const val SEARCHES = "searches"
        const val MOST_GIVEN = 300
        const val ANSWER_SHOWN = 300
        const val YES = "yes"
        const val NO = "no"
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

        // What is done put in a note, or kept: "resúmelas en una nota", "into my notes", "y guárdalo", "save it".
        private val PUT_IN_NOTE = Regex(
            pattern = "\\b(in|into|as|en|como) (a |an |una |un )?(new |nueva )?(note|nota)\\b|\\binto my notes\\b|" +
                "\\bguárd|\\bguard[ae]|\\bsave\\b",
            option = RegexOption.IGNORE_CASE
        )
    }
}
