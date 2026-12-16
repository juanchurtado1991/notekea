package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult

/**
 * The turn's end when it changes the vault: the changes added so far go on the card for the person's Do it, with a
 * line of what they are for. With no change added, the line is the turn's answer (`docs/agent-loop.md`, step 5). A
 * task that asks a question beside its changes ([isAsked]) has it answered here, as the card showed the changes alone.
 */
class ProposeTool(private val isAsked: Boolean = false) : ChatTool {
    override val name = NAME

    override val description =
        "end the task: the changes you added are shown to the person to confirm, with one sentence saying " +
            "what they do. Call it once every change the task asks for is added." +
            if (isAsked) {
                " answer: the answer to the question the task asks too, from what you read, in the language of " +
                    "the question."
            } else {
                ""
            }

    override val arguments = (if (isAsked) listOf(ANSWER, SUMMARY) else listOf(SUMMARY)).map {
        ToolArgument(name = it)
    }

    override val effect = ToolEffect.ENDS

    override fun targetOf(call: ToolCall, context: ToolContext): String = ""

    override suspend fun run(
        call: ToolCall,
        context: ToolContext
    ): ToolResult = ToolResult(forModel = call.text(name = SUMMARY))

    companion object {
        const val NAME = "propose"
        const val SUMMARY = "summary"
        const val ANSWER = "answer"

        /**
         * Whether the newest message of [task] asks a question and something else too: "cuánta agua llevan? y cambia el
         * reposo". A change asked as a question ("can you move it? thanks a lot") asks nothing to answer.
         */
        fun isAskedIn(task: String): Boolean {
            val said = PastedText
                .wordsOf(request = task.substringAfterLast(delimiter = PastedText.GOES_ON))
                .replace(regex = ADDRESS, replacement = "")

            val rest = QUESTION.replace(input = said, replacement = " ")
            return rest != said && WORD.findAll(input = rest).count() >= ORDER_WORDS
        }

        // From a question's own word to its mark, the order before it in the sentence aside. In Spanish the words that
        // join sentences as well ("como", "cuando") ask with their accent, or as a sentence's first word: "q se decidio
        // en el kickoff? y agrega una tarea…" was not answered (practice 22, 2026-12-16).
        private val QUESTION = Regex(
            pattern = "((?<!\\p{L})(how|what|which|who|whose|when|where|why|qu[eé] tan|qué|cómo|cuándo|dónde|" +
                "quién(es)?|cu[aá]l(es)?|cu[aá]nt[oa]s?)|" +
                "(^|[.;!?¿\\n])\\s*(q|que|como|cuando|donde|quien(es)?))(?!\\p{L})[^.;!?¿\\n]*\\?",
            option = RegexOption.IGNORE_CASE
        )
        private val ADDRESS = Regex(pattern = "https?://\\S+")
        private val WORD = Regex(pattern = "\\p{L}+")

        // An order has a verb and its object.
        private const val ORDER_WORDS = 2
    }
}
