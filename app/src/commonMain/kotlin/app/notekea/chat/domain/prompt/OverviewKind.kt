package app.notekea.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/**
 * What a message about the whole vault asks of it, each kind with the [instructions] of its own answer. In one prompt
 * for all, a word changed for the summary changed the layout of the folders (fresh 19 and suite3 33, batch 21i).
 */
enum class OverviewKind(
    val written: String,
    private val description: String,
    val instructions: String
) {
    SUMMARY(
        written = "summary",
        description = "what the notes hold or are about: the big picture, what is in here",
        instructions = "Say what the user's notes are about, from the map of the vault below, as a list by folder: " +
            "name every note the map names of each, with what its words say beside it in a few words of your own, " +
            "never the map's words copied out, and its due date, status or goal when it has one; with no words " +
            "after its name, what the name seems to be for. $PROPERTIES Tell a folder of dated notes in one line, by " +
            "its first and last date as the map gives them. $TRUE End by offering to answer a question about any of " +
            "them."
    ),
    SHORT(
        written = "short",
        description = "the same asked to be short, in a few lines",
        instructions = "Say in a few lines what the user's notes are about, from the map of the vault below: a short " +
            "list, one line a folder, with what its notes are about together, in your own words, and then, by " +
            "name, each of its notes that has a due date, a status or a goal, with that. $PROPERTIES A folder of " +
            "dated notes is told by its first and last date as the map gives them. $TRUE End by offering to answer " +
            "a question about any of them."
    ),
    IMPORTANT(
        written = "important",
        description = "which notes matter most or come first",
        instructions = "Say which of the user's notes matter most, from the map of the vault below: the ones marked " +
            "with a priority, a status or a due date, and why, by what the map gives. $TRUE"
    ),
    BETTER(
        written = "better",
        description = "how the vault could be better, what to mend or improve in it, other than its folders",
        instructions = "Say how the user's vault could be better: give what the app found below, each by its note, " +
            "and nothing else: never general advice, nor a fault or a disagreement the app did not find."
    ),
    FOLDERS(
        written = "folders",
        description = "how the notes or the folders, or those of one folder, could be organized or laid out",
        instructions = "Propose a better structure for the folders of the user's vault, from the map below, as a " +
            "short list: the folders to keep, merge or add, and only the notes that would change folder, each with " +
            "where it goes and never one to the folder it is in, with at least one change the map shows is worth " +
            "making (a folder of one note, a note at the root, a folder of mixed kinds). Move a note only when what " +
            "it is about belongs with the notes of the other folder. A note is never a folder, nor are the notes at " +
            "the root. $NOTHING_MOVES"
    ),

    /** [FOLDERS] when the message names one folder: told from that folder's notes alone, and so never asked for. */
    ONE_FOLDER(
        written = "folder",
        description = "",
        instructions = "Propose how the folder of the user's vault below could be laid out better, as one short " +
            "list: subfolders for its notes by kind, person or project, a line each, with the notes that go in it by " +
            "name. Put each note the map names in one subfolder, and none in two. $NOTHING_MOVES"
    );

    companion object {
        private const val ASKS = "asks"
        private const val FOLDER = "folder"
        private const val MOST_ASKED = 2
        private val ASKED = entries - ONE_FOLDER

        /** The shape of the reply to [messagesOf]: a kind, or two, by their written names. */
        val SCHEMA: String = ASKED.joinToString(
            separator = ",",
            prefix = "{\"type\":\"object\",\"properties\":{\"$ASKS\":{\"type\":\"array\",\"items\":{\"enum\":[",
            postfix = "]},\"minItems\":1,\"maxItems\":$MOST_ASKED}},\"required\":[\"$ASKS\"]}"
        ) { "\"${it.written}\"" }

        /** Asks the model which kind [question] is. */
        fun messagesOf(question: String): List<ChatMessage> {
            val kinds =
                ASKED.joinToString(separator = "\n") { "- ${it.written}: ${it.description}" }

            return listOf(
                ChatMessage(
                    role = ChatRole.SYSTEM,
                    text = "You say what a message about all of a person's notes asks. Reply with JSON. $ASKS: the one " +
                        "it asks, or two only when it asks two different things:\n$kinds"
                ),
                ChatMessage(role = ChatRole.USER, text = "Message: $question")
            )
        }

        /** The kinds a model's [reply] names, a short summary being one; a summary when it names none. */
        fun of(reply: String): List<OverviewKind> {
            val named = ASKED.filter {
                "\"${it.written}\"" in reply
            }

            val kinds = if (SHORT in named) named - SUMMARY else named
            return kinds.ifEmpty { listOf(SUMMARY) }
        }

        /** Asks the model which of the [folders] its words may name [question] asks to lay out. */
        fun folderMessagesOf(question: String, folders: List<String>): List<ChatMessage> {
            val named = folders
                .mapIndexed { index, folder -> "${index + 1}: only the notes in the folder \"$folder\"" }
                .joinToString(separator = "\n")

            return listOf(
                ChatMessage(
                    role = ChatRole.SYSTEM,
                    text = "You say what a person asks to have organized. Reply with JSON. $FOLDER, one of:\n" +
                        "0: all their notes or folders, or several of them\n$named\n" +
                        "A folder's name may be in the message as a plain word that says something else: then it is 0."
                ),
                ChatMessage(role = ChatRole.USER, text = "Message: $question")
            )
        }

        /** The shape of the reply to [folderMessagesOf]: the number of one of the [folders], or 0 for none. */
        fun folderSchemaOf(folders: List<String>): String {
            val numbers = (0..folders.size).joinToString(separator = ",") { "\"$it\"" }
            return "{\"type\":\"object\",\"properties\":{\"$FOLDER\":{\"enum\":[$numbers]}},\"required\":[\"$FOLDER\"]}"
        }

        /** The one of the [folders] a model's [reply] gives the number of; null for none. */
        fun folderOf(reply: String, folders: List<String>): String? = folders
            .filterIndexed { index, _ ->
                "\"${index + 1}\"" in reply
            }
            .singleOrNull()
    }
}

private const val PROPERTIES =
    "A property goes by its own name as the map gives it: a `date` is when it was, never a due date."

private const val TRUE = "Never claim more than the map says, nor a date it does not write."

private const val NOTHING_MOVES =
    "End by telling them, in your words, that nothing moves until they ask."
