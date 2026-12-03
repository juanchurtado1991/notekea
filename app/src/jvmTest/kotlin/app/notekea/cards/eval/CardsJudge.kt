package app.notekea.cards.eval

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText

/**
 * The study cards' judge, by the developer's rules and as strict as the reviews of December 2026 (`resources/cards`): a
 * card, studied without its note, passes when it names its subject, is worth remembering for long, cannot be guessed,
 * is no sentence with a gap and has one right answer; and which sentences of a note are worth a card, for the cover.
 */
internal class CardsJudge(private val engine: LlmEngine) {
    private val json = GhostModelJson()

    /**
     * The rules [card] fails, by name; none when it passes. Null when a reply cannot be read. Whether it names its
     * subject is asked apart, strictly: asked beside the other rules, the judge let most questions pass.
     */
    suspend fun failedOf(card: MadeCard): List<String>? {
        val shown = "Note: ${card.note}\nSentence: ${card.sentence}\n" +
            "Question: ${card.question}\nAnswer: ${card.answer}"

        val named = fieldsOf(rules = NAMED, schema = NAMED_SCHEMA, shown = shown) ?: return null
        val worth = fieldsOf(rules = RULES, schema = CARD_SCHEMA, shown = shown) ?: return null
        val fields = named + worth

        return RULE_NAMES.filter { (name, good) ->
            fields[name] != good
        }.map { it.first }
    }

    private suspend fun fieldsOf(
        rules: String,
        schema: String,
        shown: String
    ): Map<String, String>? {
        val reply = ReplyText.of(
            llmEngine = engine,
            messages = listOf(
                ChatMessage(role = ChatRole.SYSTEM, text = rules),
                ChatMessage(role = ChatRole.USER, text = shown)
            ),
            options = GenerationOptions(
                maxTokens = CARD_TOKENS,
                temperature = 0f,
                jsonSchema = schema
            )
        )

        return json.fields(json = reply)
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

        // A reply as the model writes it, a field a line: what the note is about and a yes or no, or four of them.
        private const val CARD_TOKENS = 120

        // A sentence's line of the reply, "S12": "yes", as the model indents it: about ten tokens.
        private const val WORTH_TOKENS = 16

        // What the note is about, written before the rule that is judged against it.
        private const val ABOUT = "about"
        private const val NAMES_SUBJECT = "names_subject"

        // The rules asked together, each with the reply that passes it.
        private val ASKED_TOGETHER = listOf(
            "memorable" to "yes",
            "guessable" to "no",
            "gap" to "no",
            "one_answer" to "yes"
        )

        // Each rule and the reply that passes it.
        private val RULE_NAMES = listOf(NAMES_SUBJECT to "yes") + ASKED_TOGETHER

        private const val YES_OR_NO = "{\"enum\":[\"yes\",\"no\"]}"

        private val NAMED_SCHEMA =
            "{\"type\":\"object\",\"properties\":{\"$ABOUT\":{\"type\":\"string\"}," +
                "\"$NAMES_SUBJECT\":$YES_OR_NO},\"required\":[\"$ABOUT\",\"$NAMES_SUBJECT\"]}"

        private val CARD_SCHEMA = "{\"type\":\"object\",\"properties\":{" +
            ASKED_TOGETHER.joinToString(separator = ",") { "\"${it.first}\":$YES_OR_NO" } +
            "},\"required\":[" + ASKED_TOGETHER.joinToString(separator = ",") { "\"${it.first}\"" } + "]}"

        private const val STUDIED =
            "Note is where the sentence is from, its folders and title. The person studies the card alone, " +
                "months later, among the cards of hundreds of other notes, and does not see Note."

        // The developer's rules, as strict as the reviews of 2026-12-01 and 2026-12-02, and what is worth studying as
        // the developer fixed it that day (four kinds that are not, three that are). The examples are of no vault,
        // so the judge is not told the cards it is measured on.
        private const val NAMED =
            "You judge whether a study flashcard's question names its subject. $STUDIED Reply with JSON:\n" +
                "- $ABOUT: in a few words, whose or which thing the note is of, as its folders and title tell " +
                "(\"Leo's school\", \"the Norway 2023 trip\", \"the Elm Street lab\").\n" +
                "- $NAMES_SUBJECT: yes when the question alone tells which one it asks about: it writes whose " +
                "or which $ABOUT says, or it names its own thing well enough to be of nothing else (a person's " +
                "full name, a street and number, a titled thing, a named plan, event or technical term). A " +
                "question may begin with its note's folders and title, before a colon (\"Trips/Budget: what " +
                "does the ferry ticket cost?\", \"Flat/Appliances: until when is the oven under " +
                "warranty?\"): that says which it asks about, yes, unless that name and the thing asked of are " +
                "both words any note could use (\"Work/Outline: what are the three parts of the review?\", " +
                "\"Home: what are the tasks of the shop?\"). No when whose or which it is is left to Note " +
                "(\"when was the essay handed in?\" of School/Leo - School; \"how many nights in Tromsø?\" " +
                "of Trips/Norway 2023/Itinerary; \"who keeps the keys?\" of Elm Street lab/Keys), when it " +
                "names a person by a first name alone, with no family name nor who they are, or, with no " +
                "note's name before it, names its thing by a word any note could use (\"the meeting\", \"the " +
                "budget\", \"the samples\", \"the house\"), by its date alone, or by a place or an item of a " +
                "list with nothing of whose list or which plan it is."

        private const val RULES =
            "You judge a study flashcard made from a sentence of someone's notes. $STUDIED Reply with JSON, yes " +
                "or no for each:\n" +
                "- memorable: what the card asks and answers, whatever else its sentence holds, is still " +
                "worth knowing a year from now: knowledge, a rule or how something is done, who does what, a " +
                "fact of a person, a place or a thing, a figure or a plan the person set (a rent, the price " +
                "they sell at and what it costs them to make, a parameter or a rate of an experiment or a " +
                "paper, a dose, a warranty's end, a legal date, a savings target, a birthday, where and when " +
                "their business works, the date, the nights or the budget of a trip or an event to come, a " +
                "deadline agreed or what someone asked them for). Not the notes' own data (their tags, when a " +
                "note was made, which note to look at, what a note is about, an open question they keep), not " +
                "what changes by the week (what is left in stock, a turn of a rota), not a record of a day (a " +
                "task done, a receipt, a purchase, one sale, a shift, a session, a row of a log or of a trip's " +
                "diary), not a payment toward an event or a past trip's costs, not a guess or a running total " +
                "(the price of something wished for, what was spent so far), not a trivial preference " +
                "(someone's favourite route), not a phone number or an address to look up, and not what the " +
                "question already says.\n" +
                "- guessable: it can be answered without having learned it: a yes or no question, the answer " +
                "written in the question, or only one sensible answer.\n" +
                "- gap: it is the sentence copied with a word left out.\n" +
                "- one_answer: the question asks one thing and the answer is that thing, whole and exact. Not " +
                "when it asks two or more things at once (a date and a place, an amount and a deadline, a " +
                "start and an end: each is a card of its own), unless they are one thing (a name and its " +
                "firm, a short closed list, one person's role). Not when the question is open or vague " +
                "(\"what are the details?\", \"what does he think of it?\", \"what is it about?\"), when " +
                "the answer says little by itself (\"fine\", \"normal\"), repeats the question, leaves out " +
                "part of what the sentence says of it, shortens a list or a chain losing its steps, or writes " +
                "a word the sentence does not."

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
