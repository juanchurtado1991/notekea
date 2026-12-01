package app.notekea.chat.domain.loop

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

        val isWeb = kind == WorkKind.WEB || fields[WEB] == YES

        return TurnRoute(
            kind = kind,
            skill = skills.firstOrNull {
                it.name == fields[SKILL]
            },
            isWeb = isWeb
        )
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
                    "work, one of:\n$kinds\n\nskill, a way of doing it, or $NO_SKILL when no one fits:\n$ways" +
                    "\n\nweb, $YES when the request asks for anything from the web (to research or look something " +
                    "up online, or a page whose address it writes) or needs a fact of the world that a person's " +
                    "own notes would not hold (a result, a record, a launch, a law, a measure of nature), " +
                    "whatever its work; else $NO. What the person did, owns, owes or plans is in their notes: $NO."
            ),
            ChatMessage(role = ChatRole.USER, text = "Request: $task")
        )
    }

    // A skill's name is the vault's own text: written bare, one holding a quote broke the schema and every turn was
    // routed to ask (the bug hunt of 2026-11-17, E12).
    private fun schemaOf(skills: List<Skill>): String {
        val kinds = WorkKind.entries.joinToString(separator = ",") { "\"${it.written}\"" }

        val names = (skills.map { it.name } + NO_SKILL)
            .joinToString(separator = ",") { modelJson.quoted(text = it) }

        return "{\"type\":\"object\",\"properties\":{\"$WORK\":{\"enum\":[$kinds]}," +
            "\"$SKILL\":{\"enum\":[$names]},\"$WEB\":{\"enum\":[\"$YES\",\"$NO\"]}}," +
            "\"required\":[\"$WORK\",\"$SKILL\",\"$WEB\"]}"
    }

    private companion object {
        const val WORK = "work"
        const val SKILL = "skill"
        const val NO_SKILL = "none"
        const val WEB = "web"
        const val YES = "yes"
        const val NO = "no"
        const val ROUTE_TOKENS = 40

        val NONE = TurnRoute(kind = WorkKind.ASK, skill = null)
    }
}
