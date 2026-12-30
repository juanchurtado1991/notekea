package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext

internal object AsWritten {
    /** Fixed in code and told, since told to fix it the models wrote it the same again. */
    suspend fun of(
        called: PlannedStep,
        optional: Set<ActionField>,
        context: ToolContext,
        words: NewNoteWords
    ): PlannedStep {
        val task = context.task

        val places = when {
            called.kind in ActionKind.NEW_FILES -> PLACES
            called[ActionField.NOTE] != null -> setOf(ActionField.FOLDER)
            else -> emptySet()
        }

        val unnamed = (optional intersect places).filter { field ->
            val value = called[field] ?: return@filter false
            val isTemplate = field == ActionField.TEMPLATE

            val isNamed = PlaceNamed.of(
                field,
                value,
                title = called[ActionField.TITLE],
                context = context
            )

            val isAsked = words.template.isNotEmpty()
            val isNote = context.noteNamed(name = value) != null
            val isVaults = ChangeChecks.isTemplate(value, context)

            val isGiven = called.kind == ActionKind.CREATE_NOTE && task.kept != null

            if (isTemplate) {
                isGiven || (!(isAsked && (isVaults || isNamed)) && !(isNote && isNamed))
            } else {
                !isNamed
            }
        }

        val step = NewNoteFolder.placed(called.copy(fields = called.fields - unnamed.toSet()), context)

        val tag = step[ActionField.TAG]?.let {
            MarkdownSyntax.tagNameOf(it, true)
        }

        val named = tag
            ?.takeIf {
                called.kind == ActionKind.ADD_TAG && it.lowercase() !in task.text.lowercase()
            }?.let { context.wordsFor(WordsQuestions.TAG) }
            ?.let { MarkdownSyntax.tagNameOf(it, true) }

        val isOther = !named.isNullOrEmpty()

        if (!isOther) return step

        return step.copy(fields = step.fields + (ActionField.TAG to named.orEmpty()))
    }

    suspend fun wordsOf(step: PlannedStep, context: ToolContext): NewNoteWords {
        val isEmpty = step.kind == ActionKind.CREATE_NOTE &&
            (step[ActionField.TEMPLATE] != null || context.task.given == null)

        val isFromTemplate = step.kind == ActionKind.WRITE_FROM_NOTES &&
            step.notes.any { ChangeChecks.isTemplate(it, context) }

        val isAsked = isEmpty || isFromTemplate
        if (!isAsked) return NewNoteWords()

        val said = context.fieldsFor(WordsQuestions.NEW_NOTE)?.values?.toList()
            ?: return NewNoteWords()

        return NewNoteWords(said.first().orEmpty(), said.last().orEmpty())
    }

    private val PLACES = setOf(ActionField.FOLDER, ActionField.TEMPLATE)
}
