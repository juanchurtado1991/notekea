package app.notekea.chat.domain.understand

import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.fieldsOf
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.understand.RouterQuestions.FOLLOWS
import app.notekea.chat.domain.understand.RouterQuestions.NO
import app.notekea.chat.domain.understand.RouterQuestions.PERSON
import app.notekea.chat.domain.understand.RouterQuestions.SAVE
import app.notekea.chat.domain.understand.RouterQuestions.SEARCHES
import app.notekea.chat.domain.understand.RouterQuestions.YES
import app.notekea.chat.domain.turn.TaskChoice
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText
import app.notekea.core.llm.domain.ModelQuestion
import kotlinx.coroutines.withContext

/**
 * A turn's first, cheap call: the request's kind of work, so the loop gets only its tools, its skill, and whether it
 * needs the web, never for a private person. An unread reply is [WorkKind.ASK].
 */
class TurnRouter(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    private val reader = RequestReader(llmEngine, modelJson)

    /**
     * The request a turn works on: [task], or the [earlier] one and [task] when [task] only continues it ("créala"
     * after asking for a new note).
     */
    suspend fun requestOf(task: TurnTask, earlier: TurnTask?): TurnTask {
        if (earlier == null || earlier.text.isBlank()) return task

        val isFollowing = withContext(LongText.of(earlier.file)) {
            saysYes(
                RouterQuestions.followsOf(task.text, earlier.text),
                FOLLOWS
            )
        }

        return if (isFollowing) earlier.goingOn(task.text) else task
    }

    /**
     * The request a turn works on when the person typed [reply] where [task] asked back with options: [task] answered
     * by it, or [reply] alone when it asks for something of its own. Unread, it is an answer.
     */
    suspend fun answeredOf(task: TurnTask, reply: TaskPart.Answered): TurnTask {
        val asked = "${task.text}$APP_ASKS${reply.question} ${reply.options.joinToString("; ")}"

        val follows = withContext(LongText.of(task.file)) {
            saidOf(RouterQuestions.followsOf(reply.answer, asked), FOLLOWS)
        }

        return if (follows == NO) {
            TurnTask(reply.answer)
        } else {
            task.answered(reply.question, reply.answer, reply.options)
        }
    }

    suspend fun route(task: TurnTask, skills: List<Skill>): TurnRoute {
        val asked = reader.of(task)

        val route = (
            changeAskedLast(task, skills, asked)
                ?: workOf(task, skills, asked)
        ).copy(asked = asked)

        if (route.kind !in WEB_WORKS) return route

        // The web's offer taken asks for it by itself: asked of the model, a long question may be read as cut, and the
        // notes searched again.
        val isOffered = task.choice == TaskChoice.Web

        // A page's address the person writes asks for the web by itself, but of a change, which reads that page alone
        // ([Toolsets]); otherwise the model says from the words.
        val isPaged = route.kind != WorkKind.ORGANIZE && WebAsked.pagesOf(task).isNotEmpty()

        val isWeb =
            isOffered ||
                isPaged ||
                asked?.isWeb == true

        // The web only when the person asks for it: otherwise the notes answer, and a question they do not hold offers
        // the web.
        val aboutPerson = if (isWeb) isAboutPerson(task.text) else null

        // "como arreglo un iphone" asks how, yet its web was chosen: a search, never help with
        // the app, which would explain how to search instead.
        val isSearch = route.kind == WorkKind.HELP || (isOffered && route.kind == WorkKind.ASK)
        val kind = if (isSearch) WorkKind.WEB else route.kind

        if (isWeb && aboutPerson == false) {
            return route.copy(kind, isWeb = true, aboutPerson = aboutPerson)
        }

        // A private person's life is never looked up on the web either, nor offered: the notes hold it or do not.
        return route.copy(
            if (route.kind == WorkKind.WEB) WorkKind.ASK else route.kind,
            aboutPerson = aboutPerson
        )
    }

    /**
     * Whether [task] asks to find out about a private person: the web is never searched nor offered for one. Null when
     * the reply is not read: it may be one, and the web stays closed.
     */
    suspend fun isAboutPerson(task: String): Boolean? = when (saidOf(RouterQuestions.personOf(task), PERSON)) {
        YES -> true
        NO -> false
        else -> null
    }

    /** Whether [task] asks to keep the chat's last [answer] as a note, word for word: "ok save that", "guárdalo". */
    suspend fun isSaveAsked(task: String, answer: String): Boolean = saysYes(
        RouterQuestions.saveOf(task, answer),
        SAVE
    )

    /** Whether [task] takes the chat's offer to search the web for [question], in any words: "dale", "yes please". */
    suspend fun isSearchTaken(task: String, question: TurnTask): Boolean = withContext(LongText.of(question.file)) {
        saysYes(
            RouterQuestions.searchesOf(task, question.text),
            SEARCHES
        )
    }

    private suspend fun workOf(task: TurnTask, skills: List<Skill>, asked: Asked?): TurnRoute {
        // Room for the longest skill name as well: one longer than the reply's room was cut, and the reply unread.
        val longest = skills
            .map { modelJson.quoted(it.name) }
            .maxByOrNull { it.length }
            .orEmpty()

        val tokens = ROUTE_TOKENS + llmEngine.countTokens(longest)

        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            messagesOf(task, skills),
            tokens,
            schemaOf(skills)
        ) ?: return routeOf(WorkKind.ASK, skills, null)

        val skill = skills.firstOrNull { skill ->
            skill.name == fields[SKILL]
        }

        // A skill that needs one work's tools has them, whatever work the model said.
        val said = skill?.work ?: WorkKind.entries.firstOrNull {
            it.written == fields[WORK]
        } ?: WorkKind.ASK

        val kind = if (isAnswered(said, task, skill, asked)) {
            WorkKind.ASK
        } else {
            said
        }

        return routeOf(kind, skills, skill)
    }

    // A skill's own tools are only for its work: a step made twice is not followed by cards or a chart. With none
    // chosen, a router that failed too, every skill's tools are withheld, never all offered.
    private fun routeOf(kind: WorkKind, skills: List<Skill>, skill: Skill?): TurnRoute {
        val withheld = skills.flatMap { it.tools } - skill?.tools.orEmpty() + skill?.instead.orEmpty()

        return TurnRoute(
            kind,
            skill,
            withheld = withheld.toSet()
        )
    }

    // A skill whose work is an answer writes a note only when the person's words ask for one; a text the request
    // gives (an answer typed to be saved, "guárdalo" and the summary) is written.
    private fun isAnswered(said: WorkKind, task: TurnTask, skill: Skill?, asked: Asked?): Boolean {
        // "garden plan in one line pls" is an answer asked short, not the note written again as a line.
        val isShort =
            said == WorkKind.WRITE &&
                skill == null &&
                asked?.short.orEmpty().isNotEmpty()

        val isWrittenAnswer = isShort || (said == WorkKind.WRITE && skill?.isAnswer == true)
        if (!isWrittenAnswer) return false
        if (task.given != null) return false
        return asked?.writes == Writes.NOTHING
    }

    // A question of yes or no, asked apart from the work and from each other: beside the work, a small model takes
    // a yes to the web for a vote for the web's work, and questions of the notes go to the web. Its reply is one
    // [field]; unread or failed, it is a no.
    private suspend fun saysYes(messages: List<ChatMessage>, field: String): Boolean = saidOf(messages, field) == YES

    // The reply to a question of yes or no, null when it is unread or failed.
    private suspend fun saidOf(messages: List<ChatMessage>, field: String): String? {
        // The reply as the model writes it, a field a line: room for it and a few tokens to spare, as a reply cut
        // before its "}" is read as no.
        val reply = "{\n  \"$field\": \"$YES\"\n}"

        val fields = ModelQuestion.fieldsOf(
            llmEngine,
            modelJson,
            messages,
            llmEngine.countTokens(text = reply) + SPARE_TOKENS,
            "{\"type\":\"object\",\"properties\":{\"$field\":{\"enum\":[\"$YES\",\"$NO\"]}}," +
                "\"required\":[\"$field\"]}"
        )

        return fields?.get(field)
    }

    // A change the newest message asks for, when the request it goes on with was a question: "ok ponle un total a la
    // tabla" after two questions of the budget, routed with them as one, would be answered. The message is routed
    // with those before it as context ("and in my Recipes folder" alone reads as a move), and a change it asks is
    // the turn's work, the questions before it read with it. So is talk that asks no change: "en español" after an
    // answer says that answer again, and does not look for it all once more.
    private suspend fun changeAskedLast(
        task: TurnTask,
        skills: List<Skill>,
        asked: Asked?
    ): TurnRoute? {
        val earlier = task.earlier ?: return null
        val joined = workOf(task, skills, asked)
        if (joined.kind != WorkKind.ASK) return joined
        val newest = "${task.newest.text}\n\n(Said after: ${earlier.text}. Route what this newest message asks.)"
        val last = workOf(TurnTask(newest), skills, asked)
        val isTalk = last.kind == WorkKind.TALK && asked?.newest?.isEmpty() == true
        return if (last.kind in CHANGES || isTalk) last else joined
    }

    private fun messagesOf(task: TurnTask, skills: List<Skill>): List<ChatMessage> {
        val kinds = WorkKind.entries.joinToString("\n") { "- ${it.written}: ${it.description}" }

        val ways = skills.joinToString("\n") { "- ${it.name}: ${it.description}" }

        return listOf(
            ChatMessage(
                ChatRole.SYSTEM,
                "You say how a request to a notes app is worked on. Reply with JSON. A request that " +
                    "asks to change anything at all is not ask, even when it first looks something up " +
                    "(find my recipes and tag them: organize). A question of how to do something in the app " +
                    "(how do I…, ¿cómo…?, is there a shortcut) or of what the chat can do is help, never done for " +
                    "them. A request that names anything in the notes is never talk. A request with a note to write " +
                    "(in a " +
                    "note X, make a note) is write, even when it compares or summarizes. Adding a task, a tag, " +
                    "a property or a link to a note is organize, never write.\n\n" +
                    "work, one of:\n$kinds\n\nskill, a way of doing it, or $NO_SKILL when no one fits:\n$ways"
            ),
            ChatMessage(ChatRole.USER, "Request: ${shownOf(task)}")
        )
    }

    // The work is said by the person's words; a long text given for a note is shown by its start and its end, where
    // words asking for it may stand ("…\n\nguárdalo en Recetas"). Shown whole, an overview to be saved ("ok save
    // that" and its 40 lines) is routed to ask, and nothing is saved.
    private fun shownOf(task: TurnTask): String {
        val given = task.given?.takeIf { it.length > MOST_GIVEN * 2 } ?: return task.text

        val shown = "${given.take(MOST_GIVEN)}\n…\n${given.takeLast(MOST_GIVEN)}"
        return task.text.replace(given, shown)
    }

    // A skill's name is the vault's own text, so it is quoted: written bare, one holding a quote breaks the schema
    // and every turn is routed to ask.
    private fun schemaOf(skills: List<Skill>): String {
        val kinds = WorkKind.entries.joinToString(",") { "\"${it.written}\"" }

        val names = (skills.map { it.name } + NO_SKILL)
            .joinToString(",") { modelJson.quoted(it) }

        return "{\"type\":\"object\",\"properties\":{\"$WORK\":{\"enum\":[$kinds]}," +
            "\"$SKILL\":{\"enum\":[$names]}},\"required\":[\"$WORK\",\"$SKILL\"]}"
    }

    private companion object {
        const val WORK = "work"
        const val SKILL = "skill"
        const val NO_SKILL = "none"
        const val APP_ASKS = "\nThe app asks back: "
        private val CHANGES = setOf(WorkKind.WRITE, WorkKind.ORGANIZE)
        const val MOST_GIVEN = 300
        const val ROUTE_TOKENS = 40
        const val SPARE_TOKENS = 8

        // The works that can use the web: only they are asked whether the request needs it. Help is asked too, as a
        // search asked in the person's words is no question about the app, and organizing, as "look it up online and
        // add it to the note" is often routed there.
        val WEB_WORKS = setOf(
            WorkKind.ASK,
            WorkKind.WRITE,
            WorkKind.ORGANIZE,
            WorkKind.WEB,
            WorkKind.HELP
        )
    }
}
