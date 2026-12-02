package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/**
 * The first call of a turn, a cheap one: which kind of work the request is, so the loop is given only that work's
 * tools, which skill fits it, and whether it needs the web (`docs/agent-loop.md`). An unread reply is [WorkKind.ASK].
 */
class TurnRouter(
    private val llmEngine: LlmEngine,
    private val modelJson: ModelJson
) {
    suspend fun route(task: String, skills: List<Skill>): TurnRoute {
        val route = workOf(task = task, skills = skills)
        if (route.kind !in WEB_WORKS) return route
        return route.copy(isWeb = needsWeb(task = task))
    }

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

        val kind = WorkKind.entries.firstOrNull {
            it.written == fields[WORK]
        } ?: WorkKind.ASK

        return TurnRoute(
            kind = kind,
            skill = skills.firstOrNull {
                it.name == fields[SKILL]
            }
        )
    }

    // Asked apart from the work: beside it, a small model takes a yes for a vote for the web's work, and questions
    // of the notes go to the web.
    private suspend fun needsWeb(task: String): Boolean {
        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = webMessagesOf(task = task),
                options = GenerationOptions(
                    maxTokens = llmEngine.countTokens(text = WEB_REPLY) + SPARE_TOKENS,
                    temperature = 0f,
                    jsonSchema = WEB_SCHEMA
                )
            )
        } catch (_: LlmException) {
            return false
        }

        return modelJson.fields(json = json)?.get(WEB) == YES
    }

    // The person's own first, then the world's: asked the other way, the E2B said the web for 165 of 439 requests of
    // the notes and for 19 of 20 the notes answer. Worded against `WebNeedEvalChatModelTest`, 839 requests a model.
    private fun webMessagesOf(task: String): List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.SYSTEM,
            text = "You say whether a request to a person's notes app needs the web. Reply with JSON. web: " +
                "$NO when all it asks about is the person's own, which their notes hold (my, our, I, we: " +
                "their work, clients and shifts, their money, invoices and debts, their dates, plans and " +
                "tasks, their people and how to reach them, their things), a sum or a count of days worked " +
                "out from it too. web: $YES when it says to search, research or look something up online, " +
                "asks where to buy something or what a shop charges, writes a page's address, or asks a fact " +
                "of the world that is the same for everyone and no person's notes would hold (a result, a " +
                "record, a launch, a law, an official price, a measure of nature); and $YES too when it asks " +
                "such a fact beside their notes (my budget against a shop's price, my time against the " +
                "record, what the law says of my case, how tall the plant in my note grows)."
        ),
        ChatMessage(role = ChatRole.USER, text = "Request: $task")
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
            ChatMessage(role = ChatRole.USER, text = "Request: $task")
        )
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
        const val YES = "yes"
        const val NO = "no"
        const val ROUTE_TOKENS = 40

        // The web question's reply as the model writes it, a field a line: room for it and a few tokens to spare,
        // as a reply cut before its "}" is read as no.
        val WEB_REPLY = "{\n  \"$WEB\": \"$YES\"\n}"
        const val SPARE_TOKENS = 8

        // The works that can use the web: only they are asked whether the request needs it.
        val WEB_WORKS = setOf(WorkKind.ASK, WorkKind.WRITE, WorkKind.WEB)

        val WEB_SCHEMA =
            "{\"type\":\"object\",\"properties\":{\"$WEB\":{\"enum\":[\"$YES\",\"$NO\"]}}," +
                "\"required\":[\"$WEB\"]}"

        val NONE = TurnRoute(kind = WorkKind.ASK, skill = null)
    }
}
