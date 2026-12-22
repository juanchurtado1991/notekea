package app.notekea.chat.presentation.model

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.notes.domain.RelativePath

/** A chat as the previews show it: an answered question with its sources, and one being written. */
internal object ChatPreviewData {
    private val AREPAS = RelativePath("Recipes/Arepas.md")
    private val DEEP_WORK = RelativePath("Books/Deep Work.md")

    val sources = listOf(
        AnswerSource(
            1,
            AREPAS,
            listOf("Arepas", "Ingredients"),
            0..60,
            "2 cups of pre-cooked corn flour, 2½ cups of warm water, 1 teaspoon of salt."
        ),
        AnswerSource(
            2,
            AREPAS,
            listOf("Arepas", "Steps"),
            61..120,
            "Mix the flour, the water and the salt, then let it rest five minutes."
        )
    )

    val answered = ChatEntry(
        1,
        "How do I make the arepa dough?",
        ChatScope.VAULT,
        ChatStep.WRITING,
        "Mix the flour with warm water and salt [1], then rest it five minutes [2].",
        sources,
        null,
        TurnOutcome.ANSWERED,
        null
    )

    val writing = answered.copy(
        2,
        "¿Cuánto reposa la masa?",
        step = ChatStep.WRITING,
        answer = "Reposa cinco minutos [2]",
        outcome = null
    )

    /** A note to write from two books, on its card. */
    val proposed = ChatAction(
        ActionStatus.PROPOSED,
        steps = listOf(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(DEEP_WORK, RelativePath("Books/Atomic Habits.md")),
                title = "Focus and habits",
                content = listOf(
                    NoteDraft(
                        RelativePath("Books/Focus and habits.md"),
                        "# Focus and habits\n\n## Deep work\n- Long blocks of focus [[Deep Work]]"
                    )
                )
            ),
            ActionStep(ActionKind.ADD_TAG, listOf(AREPAS), tag = "food")
        )
    )

    /** The books rated 4 or more, as the chat finds them. */
    val found = ChatAction(
        ActionStatus.FINISHED,
        listOf(
            FoundNotes(
                listOf("rating"),
                listOf(
                    FoundRow(RelativePath("Books/Dune.md"), listOf("5")),
                    FoundRow(RelativePath("Books/Deep Work.md"), listOf("4"))
                )
            )
        )
    )

    val state = ChatState(
        listOf(answered, writing),
        "",
        model = ModelReadiness.READY,
        isIndexReady = true,
        noteName = "Arepas",
        folderName = "Recipes"
    )
}
