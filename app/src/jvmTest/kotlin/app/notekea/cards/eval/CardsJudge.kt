package app.notekea.cards.eval

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText

/**
 * The study cards' judge, by the developer's rules (`resources/cards`): a card, studied without its note, passes
 * when it names its subject, is worth remembering for long, cannot be guessed, is no sentence with a gap and has one
 * right answer; and which sentences of a note are worth a card at all, for the cover.
 */
internal class CardsJudge(private val engine: LlmEngine) {
    private val json = GhostModelJson()

    /** The rules [card] fails, by name; none when it passes. Null when the judge's reply cannot be read. */
    suspend fun failedOf(card: MadeCard): List<String>? {
        val reply = ReplyText.of(
            llmEngine = engine,
            messages = listOf(
                ChatMessage(role = ChatRole.SYSTEM, text = RULES),
                ChatMessage(
                    role = ChatRole.USER,
                    text = "Note: ${card.note}\nSentence: ${card.sentence}\n" +
                        "Question: ${card.question}\nAnswer: ${card.answer}"
                )
            ),
            options = GenerationOptions(
                maxTokens = CARD_TOKENS,
                temperature = 0f,
                jsonSchema = CARD_SCHEMA
            )
        )

        val fields = json.fields(json = reply) ?: return null

        return RULE_NAMES.filter { (name, good) ->
            fields[name] != good
        }.map { it.first }
    }

    /** Which of [sentences] are worth a study card, by their place; null when the reply cannot be read. */
    suspend fun worthOf(sentences: List<String>): Set<Int>? {
        val ids = sentences.indices.map { "S${it + 1}" }

        val listed = sentences
            .mapIndexed { index, sentence -> "${ids[index]}: $sentence" }
            .joinToString(separator = "\n")

        val schema = "{\"type\":\"object\",\"properties\":{" +
            ids.joinToString(separator = ",") { "\"$it\":{\"enum\":[\"yes\",\"no\"]}" } +
            "},\"required\":[" + ids.joinToString(separator = ",") { "\"$it\"" } + "]}"

        val reply = ReplyText.of(
            llmEngine = engine,
            messages = listOf(
                ChatMessage(role = ChatRole.SYSTEM, text = WORTH),
                ChatMessage(role = ChatRole.USER, text = listed)
            ),
            options = GenerationOptions(
                maxTokens = WORTH_TOKENS * ids.size + WORTH_TOKENS,
                temperature = 0f,
                jsonSchema = schema
            )
        )

        val fields = json.fields(json = reply) ?: return null

        return ids
            .indices
            .filter {
                fields[ids[it]] == "yes"
            }
            .toSet()
    }

    companion object {
        /** The rules a card is judged by, as the developer's reviews name their columns. */
        val RULES_JUDGED: List<String>
            get() = RULE_NAMES.map { it.first }

        private const val CARD_TOKENS = 120

        // A sentence's line of the reply, "S12": "yes", as the model indents it: about ten tokens.
        private const val WORTH_TOKENS = 16

        // Each rule and the reply that passes it.
        private val RULE_NAMES = listOf(
            "memorable" to "yes",
            "guessable" to "no",
            "gap" to "no",
            "one_answer" to "yes",
            "names_subject" to "yes"
        )

        private val CARD_SCHEMA = "{\"type\":\"object\",\"properties\":{" +
            RULE_NAMES.joinToString(separator = ",") { "\"${it.first}\":{\"enum\":[\"yes\",\"no\"]}" } +
            "},\"required\":[" + RULE_NAMES.joinToString(separator = ",") { "\"${it.first}\"" } + "]}"

        private const val RULES =
            "You judge a study flashcard made from a sentence of someone's notes. Note is where the sentence is " +
                "from, its folders and title: the card is studied alone, without them. Reply with JSON, yes or " +
                "no for each:\n- memorable: it is " +
                "worth remembering for long: knowledge, a lasting fact, a name, a rule, a figure that stays true, " +
                "as one the person sets or keeps does (the price they sell a dish at, a savings target, a " +
                "birthday). Not a record of a day gone by (a task done, a receipt, a purchase, a shift, a row of " +
                "a log), not a figure that changes or is only looked up (a shop's price to check, a total so " +
                "far), not a question about the note itself.\n- guessable: it can be answered without having learned it: a yes or no " +
                "question, the answer written in the question, or only one sensible answer.\n- gap: it is the " +
                "sentence copied with a word left out.\n- one_answer: it has one right answer, the card's: it " +
                "asks one clear thing, not a vague or open one (\"what are the details?\"), its answer leaves out " +
                "no part of the sentence the question asks for and says nothing the sentence does not.\n" +
                "- names_subject: the question names who or what it asks about, the person, place, thing or " +
                "event, so someone who never saw the note knows which one it is (\"what is the rent?\" does " +
                "not; \"what is the rent of the flat on Calle Sol?\" does). What the note's folders and title " +
                "tell of whose or which it is (the trip, the project, the person), the question writes too when " +
                "it would fit another one without it (\"how many nights in Tromsø?\" of Trips/Norway " +
                "2023/Itinerary does not; \"how many nights in Tromsø on the Norway 2023 trip?\" does). A first " +
                "name, a place or a date alone, with nothing of whose or which, does not (\"when is Leo's " +
                "exam?\", \"what was spent at the market?\"), nor \"the results\" or \"both of them\". A " +
                "question that names its subject passes even if it is short."

        private const val WORTH =
            "You read the sentences of someone's note (S1, S2…). Say yes for a sentence worth a study flashcard: it " +
                "holds a fact, a figure, a name, a date, a definition or a rule the person would want to remember. " +
                "Say no for filler, a passing remark, a reminder to self, a link or a title. Reply with JSON: each " +
                "id with yes or no."
    }
}

/** A card as the cards' set made it: where it is from and what it asks. */
internal data class MadeCard(
    val vault: String,
    val note: String,
    val sentence: String,
    val question: String,
    val answer: String
) {
    fun line(): String = listOf(vault, note, sentence, question, answer)
        .joinToString(separator = "\t") { clean(it) }

    companion object {
        fun of(line: String): MadeCard? = line
            .split('\t')
            .takeIf { it.size == FIELDS }
            ?.let { MadeCard(it[0], it[1], it[2], it[3], it[4]) }

        private const val FIELDS = 5

        private fun clean(text: String): String = text.replace('\t', ' ').replace('\n', ' ')
    }
}
