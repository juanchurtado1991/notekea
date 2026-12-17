package app.notekea.chat.domain.tool.words

import app.notekea.chat.domain.plan.ActionKind

/**
 * Whether a message asks for a change of one kind, asked on its own: the reading of the whole request names the
 * changes it finds, and one it leaves out must not be refused for good ("pasa lo de A a B y borra A", the review of
 * 2026-12-16).
 */
internal object ChangeQuestions {
    private const val FIELD = "asked"

    private val MEANINGS = mapOf(
        ActionKind.ADD_TASK to "that a task or something to do be added",
        ActionKind.APPEND_TEXT to "that text be written in a note",
        ActionKind.COMPLETE_TASK to "that a task be marked done",
        ActionKind.SET_PROPERTY to "that a field of a note be set: its status, its rating, a date",
        ActionKind.ADD_TAG to "that a tag be put on notes",
        ActionKind.LINK_NOTES to "that notes be linked to each other",
        ActionKind.MOVE to "that notes be moved to a folder",
        ActionKind.RENAME to "that a note be given another name",
        ActionKind.TRASH to "that notes be deleted"
    )

    // Messages of two changes or one, and the words of each.
    private val EXAMPLES = listOf(
        "mets Rome dans Archives et étiquette-la voyage" to mapOf(
            ActionKind.MOVE to "mets Rome dans Archives",
            ActionKind.ADD_TAG to "étiquette-la voyage"
        ),
        "renombra Idea a Plan y enlázala con Metas" to mapOf(
            ActionKind.RENAME to "renombra Idea a Plan",
            ActionKind.LINK_NOTES to "enlázala con Metas"
        ),
        "remind me to buy flour, and delete Old list" to mapOf(
            ActionKind.ADD_TASK to "remind me to buy flour",
            ActionKind.TRASH to "delete Old list"
        ),
        "setz den Status von Loft auf fertig und schreib dazu, dass die Schlüssel da sind" to mapOf(
            ActionKind.SET_PROPERTY to "setz den Status von Loft auf fertig",
            ActionKind.APPEND_TEXT to "schreib dazu, dass die Schlüssel da sind"
        ),
        "ya pagué la luz, táchala" to mapOf(
            ActionKind.COMPLETE_TASK to "táchala"
        )
    )

    private val QUESTIONS = MEANINGS.mapValues { (kind, meaning) ->
        WordsQuestion(
            fields = listOf(
                FIELD to "the words that ask $meaning. \"\" when the message asks only for other things."
            ),
            examples = EXAMPLES.map { (message, words) ->
                message to "{\"$FIELD\":\"${words[kind].orEmpty()}\"}"
            }
        )
    }

    /** The question of a change of [kind]; null for a kind none is refused of. */
    fun of(kind: ActionKind): WordsQuestion? = QUESTIONS[kind]
}
