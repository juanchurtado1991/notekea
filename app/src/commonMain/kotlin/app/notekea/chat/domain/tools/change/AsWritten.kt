package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath

/**
 * A change put in the person's own words: the tag the task writes in place of another the model wrote for it
 * ("travel" for "con viaje"), and a place it does not name left out.
 */
internal object AsWritten {
    /** [called] as the task writes it; changed here and said, as told to change it the models wrote it again. */
    suspend fun of(
        called: PlannedStep,
        optional: Set<ActionField>,
        context: ToolContext,
        words: NewNoteWords
    ): PlannedStep {
        val task = context.task

        // A folder or a template the task does not name is left out: the new note goes where the app puts it; a
        // template of the vault the task asks for, in any words, is kept. A
        // folder a change reads, as a folder's cards, is left out only beside a note it names (cards of a new note
        // "in Biologia"); alone, the model is told to ask for it, never given the open note in its place.
        val places = when {
            called.kind in PLACED -> PLACES
            called[ActionField.NOTE] != null -> setOf(ActionField.FOLDER)
            else -> emptySet()
        }

        val unnamed = (optional intersect places).filter { field ->
            val value = called[field] ?: return@filter false
            val isTemplate = field == ActionField.TEMPLATE

            val isNamed = PlaceNamed.of(
                field = field,
                value = value,
                title = called[ActionField.TITLE],
                context = context
            )

            // One asked for is kept in any words ("la plantilla de reuniones" for Templates/Meeting), and refused when
            // no note has its name; one never asked for that names no note is left out, or the person's words written
            // as one would be refused again and again.
            val isAsked = words.template.isNotEmpty()
            val isNote = context.noteNamed(name = value) != null
            val isVaults = ChangeChecks.isTemplate(name = value, context = context)

            // An answer to keep is the note: made from the template, "save it in Meetings" would keep none of it. Any
            // other second line leaves the template the person names.
            val isGiven = called.kind == ActionKind.CREATE_NOTE && PastedText.KEPT in task

            if (isTemplate) {
                isGiven || (!(isAsked && (isVaults || isNamed)) && !(isNote && isNamed))
            } else {
                !isNamed
            }
        }

        val step = NewNoteFolder.placed(
            step = called.copy(fields = called.fields - unnamed.toSet()),
            context = context
        )

        val tag = step[ActionField.TAG]?.let {
            MarkdownSyntax.tagNameOf(written = it, isEveryMarkCut = true)
        }

        // Asked only of a tag the task does not write.
        val named = tag
            ?.takeIf {
                called.kind == ActionKind.ADD_TAG && it.lowercase() !in task.lowercase()
            }
            ?.let { context.wordsFor(question = WordsQuestions.TAG) }
            ?.let { MarkdownSyntax.tagNameOf(written = it, isEveryMarkCut = true) }

        val isOther = !named.isNullOrEmpty()

        if (!isOther) return step

        return step.copy(fields = step.fields + (ActionField.TAG to named.orEmpty()))
    }

    /** What the task says of the note [step] makes: with no text given, or written from a note of templates. */
    suspend fun wordsOf(step: PlannedStep, context: ToolContext): NewNoteWords {
        val isEmpty = step.kind == ActionKind.CREATE_NOTE &&
            (step[ActionField.TEMPLATE] != null || PastedText.of(request = context.task) == null)

        val isFromTemplate = step.kind == ActionKind.WRITE_FROM_NOTES &&
            step.notes.any { ChangeChecks.isTemplate(name = it, context = context) }

        val isAsked = isEmpty || isFromTemplate
        if (!isAsked) return NewNoteWords()

        val said = context.fieldsFor(question = WordsQuestions.NEW_NOTE)?.values?.toList()
            ?: return NewNoteWords()

        return NewNoteWords(
            template = said.first(),
            holds = said.last()
        )
    }

    // Where a new note goes: left out when the task does not name it; a due date or the notes stay as written.
    val PLACED = setOf(
        ActionKind.CREATE_NOTE,
        ActionKind.WRITE_FROM_NOTES,
        ActionKind.NOTES_FROM_TEXT,
        ActionKind.CREATE_CHART
    )

    private val PLACES = setOf(ActionField.FOLDER, ActionField.TEMPLATE)
}
