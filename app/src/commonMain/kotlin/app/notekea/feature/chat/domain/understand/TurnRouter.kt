package app.notekea.feature.chat.domain.understand

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.fieldsOf
import app.notekea.feature.chat.domain.skill.Skill
import app.notekea.feature.chat.domain.turn.TaskChoice
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.RouterQuestions.FOLLOWS
import app.notekea.feature.chat.domain.understand.RouterQuestions.NO
import app.notekea.feature.chat.domain.understand.RouterQuestions.PERSON
import app.notekea.feature.chat.domain.understand.RouterQuestions.SAVE
import app.notekea.feature.chat.domain.understand.RouterQuestions.SEARCHES
import app.notekea.feature.chat.domain.understand.RouterQuestions.YES
import kotlinx.coroutines.withContext

class TurnRouter(private val llmEngine: LlmEngine, private val modelJson: ModelJson) {
    private val reader = RequestReader(llmEngine, modelJson)

    suspend fun requestOf(task: TurnTask, earlier: TurnTask?): TurnTask {
        if (earlier == null || earlier.text.isBlank()) return task

        val isFollowing = withContext(LongText.of(earlier.file)) {
            saysYes(RouterQuestions.followsOf(task.text, earlier.text), FOLLOWS)
        }

        return if (isFollowing) earlier.goingOn(task.text).copy(language = task.language) else task
    }

    suspend fun answeredOf(task: TurnTask, reply: TaskPart.Answered): TurnTask {
        val asked = "${task.text}$APP_ASKS${reply.question} ${reply.options.joinToString("; ")}"

        val follows = withContext(LongText.of(task.file)) {
            saidOf(RouterQuestions.followsOf(reply.answer, asked), FOLLOWS)
        }

        return if (follows == NO) {
            TurnTask(reply.answer)
        } else {
            task.with(reply)
        }
    }

    suspend fun route(task: TurnTask, skills: List<Skill>): TurnRoute {
        val asked = reader.of(task)

        val route = (
            changeAskedLast(task, skills, asked)
                ?: workOf(task, skills, asked)
        ).copy(asked = asked)

        if (route.kind !in WEB_WORKS) return route

        val isOffered = task.choice == TaskChoice.Web

        val isPaged = route.kind != WorkKind.ORGANIZE && WebAsked.pagesOf(task).isNotEmpty()

        val isWeb =
            isOffered ||
                isPaged ||
                asked?.isWeb == true

        val aboutPerson = if (isWeb) isAboutPerson(task.text) else null

        // An asked-how question that chose the web is a search, not help with the app.
        val isSearch = route.kind == WorkKind.HELP || (isOffered && route.kind == WorkKind.ASK)
        val kind = if (isSearch) WorkKind.WEB else route.kind

        if (isWeb && aboutPerson == false) {
            return route.copy(kind, isWeb = true, aboutPerson = aboutPerson)
        }

        return route.copy(if (route.kind == WorkKind.WEB) WorkKind.ASK else route.kind, aboutPerson = aboutPerson)
    }

    suspend fun isAboutPerson(task: String): Boolean? = when (saidOf(RouterQuestions.personOf(task), PERSON)) {
        YES -> true
        NO -> false
        else -> null
    }

    suspend fun isSaveAsked(task: String, answer: String): Boolean = saysYes(RouterQuestions.saveOf(task, answer), SAVE)

    suspend fun isSearchTaken(task: String, question: TurnTask): Boolean = withContext(LongText.of(question.file)) {
        saysYes(RouterQuestions.searchesOf(task, question.text), SEARCHES)
    }

    private suspend fun workOf(task: TurnTask, skills: List<Skill>, asked: Asked?): TurnRoute {
        // Room for the longest skill name: a cut reply is not read.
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

    // A skill's own tools are only for its work; with none chosen, every skill's tools are withheld.
    private fun routeOf(kind: WorkKind, skills: List<Skill>, skill: Skill?): TurnRoute {
        val withheld = skills.flatMap { it.tools } - skill?.tools.orEmpty() + skill?.instead.orEmpty()

        return TurnRoute(
            kind,
            skill,
            withheld = withheld.toSet()
        )
    }

    private fun isAnswered(said: WorkKind, task: TurnTask, skill: Skill?, asked: Asked?): Boolean {
        val isShort =
            said == WorkKind.WRITE &&
                skill == null &&
                asked?.short.orEmpty().isNotEmpty()

        val isWrittenAnswer = isShort || (said == WorkKind.WRITE && skill?.isAnswer == true)
        if (!isWrittenAnswer) return false
        if (task.given != null) return false
        return asked?.writes == Writes.NOTHING
    }

    // Asked apart from the work: beside it, a small model takes a yes to the web for web work.
    private suspend fun saysYes(messages: List<ChatMessage>, field: String): Boolean = saidOf(messages, field) == YES

    private suspend fun saidOf(messages: List<ChatMessage>, field: String): String? {
        // A reply cut before its "}" is read as no, so leave room to spare.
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

    private fun shownOf(task: TurnTask): String {
        val given = task.given ?: return task.text
        return task.text.replace(given, TextEnds.of(given))
    }

    // A skill name is vault text, so it is quoted; a bare quote would break the schema.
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
        const val ROUTE_TOKENS = 40
        const val SPARE_TOKENS = 8

        val WEB_WORKS = setOf(
            WorkKind.ASK,
            WorkKind.WRITE,
            WorkKind.ORGANIZE,
            WorkKind.WEB,
            WorkKind.HELP
        )
    }
}
