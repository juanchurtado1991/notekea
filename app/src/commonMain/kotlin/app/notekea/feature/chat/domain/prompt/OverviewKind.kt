package app.notekea.feature.chat.domain.prompt

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

enum class OverviewKind(
    val written: String,
    private val description: String,
    val instructions: String
) {
    SUMMARY(
        "summary",
        "what the notes hold or are about: the big picture, what is in here",
        "Say what the user's notes are about, from the map of the vault below, as a list by folder: " +
            "name every note the map names of each, with what its words say beside it in a few words of your own, " +
            "never the map's words copied out, and its due date, status or goal when it has one; with no words " +
            "after its name, what the name seems to be for. ${OverviewRules.PROPERTIES} Tell a folder of dated " +
            "notes in one line, by its first and last date as the map gives them. ${OverviewRules.TRUE} End by " +
            "offering to answer a question about any of them."
    ),
    SHORT(
        "short",
        "the same asked to be short, in a few lines",
        "Say in a few lines what the user's notes are about, from the map of the vault below: a short " +
            "list, one line a folder, with what its notes are about together, in your own words, and then, by " +
            "name, each of its notes that has a due date, a status or a goal, with that. " +
            "${OverviewRules.PROPERTIES} A folder of dated notes is told by its first and last date as the map " +
            "gives them. ${OverviewRules.TRUE} End by offering to answer a question about any of them."
    ),
    IMPORTANT(
        "important",
        "which notes matter most or come first",
        "Say which of the user's notes matter most, from the map of the vault below: the ones marked " +
            "with a priority, a status or a due date, and why, by what the map gives. ${OverviewRules.TRUE}"
    ),
    BETTER(
        "better",
        "how the vault could be better, what to mend or improve in it, other than its folders",
        "Say how the user's vault could be better: give what the app found below, each by its note, " +
            "and nothing else: never general advice, nor a fault or a disagreement the app did not find."
    ),
    FOLDERS(
        "folders",
        "how the notes or the folders, or those of one folder, could be organized or laid out",
        "Propose a better structure for the folders of the user's vault, from the map below, as a " +
            "short list: the folders to keep, merge or add, and only the notes that would change folder, each with " +
            "where it goes and never one to the folder it is in, with each change the map shows is worth making " +
            "(a folder of one note, a note at the root, a folder of mixed kinds); when none is, say the folders " +
            "are fine as they are. Move a note only when what " +
            "it is about belongs with the notes of the other folder. A note is never a folder, nor are the notes at " +
            "the root. ${OverviewRules.NOTHING_MOVES}"
    ),

    ONE_FOLDER(
        "folder",
        "",
        "Propose how the folder of the user's vault below could be laid out better, as one short " +
            "list: subfolders for its notes by kind, person or project, a line each, with the notes that go in it by " +
            "name. Put each note the map names in one subfolder, and none in two. ${OverviewRules.NOTHING_MOVES}"
    );

    companion object {
        private const val ASKS = "asks"
        private const val FOLDER = "folder"
        private const val MOST_ASKED = 2
        private val ASKED = entries - ONE_FOLDER

        val SCHEMA: String = ASKED.joinToString(
            ",",
            "{\"type\":\"object\",\"properties\":{\"$ASKS\":{\"type\":\"array\",\"items\":{\"enum\":[",
            "]},\"minItems\":1,\"maxItems\":$MOST_ASKED}},\"required\":[\"$ASKS\"]}"
        ) { "\"${it.written}\"" }

        fun messagesOf(question: String): List<ChatMessage> {
            val kinds = ASKED.joinToString("\n") { "- ${it.written}: ${it.description}" }

            return listOf(
                ChatMessage(
                    ChatRole.SYSTEM,
                    "You say what a message about all of a person's notes asks. Reply with JSON. $ASKS: the " +
                        "one it asks, or two only when it asks two different things:\n$kinds"
                ),
                ChatMessage(ChatRole.USER, "Message: $question")
            )
        }

        fun of(reply: Map<String, String>?): List<OverviewKind> {
            val asked = reply?.get(ASKS).orEmpty().lines()
            val named = ASKED.filter { it.written in asked }

            val kinds = if (SHORT in named) named - SUMMARY else named
            return kinds.ifEmpty { listOf(SUMMARY) }
        }

        fun folderMessagesOf(question: String, folders: List<String>): List<ChatMessage> {
            val named = folders
                .mapIndexed { index, folder -> "${index + 1}: only the notes in the folder \"$folder\"" }
                .joinToString("\n")

            return listOf(
                ChatMessage(
                    ChatRole.SYSTEM,
                    "You say what a person asks to have organized. Reply with JSON. $FOLDER, one of:\n" +
                        "0: all their notes or folders, or several of them\n$named\n" +
                        "A folder's name may be in the message as a plain word that says something else: then it is 0."
                ),
                ChatMessage(ChatRole.USER, "Message: $question")
            )
        }

        fun folderSchemaOf(folders: List<String>): String {
            val numbers = (0..folders.size).joinToString(",") { "\"$it\"" }
            return "{\"type\":\"object\",\"properties\":{\"$FOLDER\":{\"enum\":[$numbers]}},\"required\":[\"$FOLDER\"]}"
        }

        fun folderOf(folders: List<String>, reply: Map<String, String>?): String? =
            reply?.get(FOLDER)?.toIntOrNull()?.let { folders.getOrNull(it - 1) }
    }
}
