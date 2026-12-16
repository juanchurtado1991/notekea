package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind

/**
 * The changes the loop may propose, each one of 3.9's actions under the name and with the arguments the model is
 * given (`docs/agent-loop.md`, "The tools"): the app carries them out after the card's Do it, as it always did.
 */
object ChangeTools {
    val writeNote = ChangeTool(
        name = "write_note",
        description = "a new note written from what you read: its title, the notes to write it from (notes of " +
            "the vault, or the address of a page you fetched in this task), and in text one sentence saying " +
            "what it must hold (a table of…, a summary of…). Never the note's own text: the app writes it " +
            "afterwards from those notes and pages, citing each.",
        kind = ActionKind.WRITE_FROM_NOTES,
        fields = listOf(ActionField.TITLE, ActionField.NOTES, ActionField.TEXT, ActionField.FOLDER),
        optional = setOf(ActionField.FOLDER),
        misuse = ChangeMisuse::givenRewritten
    )

    // The text pasted in the request split into notes by topic (3.9): the app writes them from that text alone.
    val notesFromText = ChangeTool(
        name = "notes_from_text",
        description = "only when the task asks for several notes or notes by topic: the long text pasted in " +
            "the task split into notes, one per topic, in a new folder: the folder's name. The app writes them " +
            "from the pasted text. For a note of the pasted text, create_note.",
        kind = ActionKind.NOTES_FROM_TEXT,
        fields = listOf(ActionField.FOLDER)
    )

    val createNote = ChangeTool(
        name = "create_note",
        description = "a new note: one note of the text pasted in the task, kept as written; an empty note; " +
            "or one from a template. Its title, and the folder or the template when the task names one. Never " +
            "a note the task says what to hold: that is write_note.",
        kind = ActionKind.CREATE_NOTE,
        fields = listOf(ActionField.TITLE, ActionField.FOLDER, ActionField.TEMPLATE),
        optional = setOf(ActionField.FOLDER, ActionField.TEMPLATE),
        misuse = ChangeMisuse::emptyNote
    )

    val append = ChangeTool(
        name = "append",
        description = "text added at the end of a note: the note and the text, as it will be written; a table " +
            "row added after the table that ends it joins it, and a text that starts with one of the note's " +
            "headings (`## Ingredients`, then `- 2 eggs`) goes at the end of that section. Never a " +
            "task (add_task), a tag (add_tag), a property (set_property) or a line changed (change_line).",
        kind = ActionKind.APPEND_TEXT,
        fields = listOf(ActionField.NOTE, ActionField.TEXT),
        misuse = ChangeMisuse::taskAppended
    )

    val makeChart = ChangeTool(
        name = "make_chart",
        description = "a chart made as a file: its title, and in text, for a flowchart, its arrows, one a line: " +
            "`step -> next step`, its steps the ones the notes or the task give, each in a few words. A step " +
            "ending with ? is a decision, with an arrow for each answer, the answer after a colon: " +
            "`Paid? -> Ship: yes` and `Paid? -> Remind: no`; draw one only where the notes or the task give a " +
            "choice or ask for one. Every step is in an arrow. " +
            "Ideas in kinds with no arrow between them (a SWOT, pros and cons) are a heading each, `## Strengths`, " +
            "with its ideas a line each under it. The app draws it. A chart made is changed by drawing it " +
            "again whole, with the same title and folder.",
        kind = ActionKind.CREATE_CHART,
        fields = listOf(ActionField.TITLE, ActionField.TEXT, ActionField.FOLDER),
        optional = setOf(ActionField.FOLDER)
    )

    val makeCards = ChangeTool(
        name = "make_cards",
        description = "study cards made from a note and added to it: the note, or a folder for each of its notes.",
        kind = ActionKind.MAKE_CARDS,
        fields = listOf(ActionField.NOTE, ActionField.FOLDER),
        optional = setOf(ActionField.NOTE, ActionField.FOLDER),
        misuse = ChangeMisuse::cardsUnasked
    )

    val addTag = ChangeTool(
        name = "add_tag",
        description = "a tag added to notes: the notes and the tag.",
        kind = ActionKind.ADD_TAG,
        fields = listOf(ActionField.NOTES, ActionField.TAG)
    )

    val setProperty = ChangeTool(
        name = "set_property",
        description = "a property set on notes: the notes, the property as the vault names it, and its value " +
            "(a status, a priority, a date: never complete_task for them).",
        kind = ActionKind.SET_PROPERTY,
        fields = listOf(ActionField.NOTES, ActionField.PROPERTY, ActionField.VALUE),
        misuse = ChangeMisuse::tagAsProperty
    )

    val addTask = ChangeTool(
        name = "add_task",
        description = "one task added to a note: the note, the task's text, and due as a date from the date " +
            "tool when the task has a day. Call it once for each task. Never a task marked done (complete_task).",
        kind = ActionKind.ADD_TASK,
        fields = listOf(ActionField.NOTE, ActionField.TEXT, ActionField.DUE),
        optional = setOf(ActionField.DUE),
        unasked = ChangeMisuse::taskUnasked
    )

    val completeTask = ChangeTool(
        name = "complete_task",
        description = "a task marked done: its note and the task's text as the tasks tool gave it. Never a " +
            "task added (add_task) or a status set (set_property).",
        kind = ActionKind.COMPLETE_TASK,
        fields = listOf(ActionField.NOTE, ActionField.TEXT),
        misuse = ChangeMisuse::doneUnasked
    )

    val changeLine = ChangeTool(
        name = "change_line",
        description = "one line of a note changed in place (a time, a date, a figure, a name): the note, line as " +
            "the note writes it now, and text as the whole line must read. Never text added (append), a task " +
            "marked done (complete_task) or a property (set_property).",
        kind = ActionKind.CHANGE_LINE,
        fields = listOf(ActionField.NOTE, ActionField.LINE, ActionField.TEXT)
    )

    // What change_line adds when its text is empty: the line taken out, shown struck through on the card.
    val removeLine = ChangeTool(
        name = changeLine.name,
        description = changeLine.description,
        kind = ActionKind.REMOVE_LINE,
        fields = listOf(ActionField.NOTE, ActionField.LINE)
    )

    // "Make the note pretty", "format it": the developer's CV note could only be written anew (2026-12-07).
    val rewriteNote = ChangeTool(
        name = "rewrite_note",
        description = "a note's own text written again as the task asks (formatted with headings, lists, tables " +
            "or callouts, tidied, made clearer), every fact of it kept: the note, and in text what to change. The " +
            "app writes it from the note. Never new facts (write_note) or one line (change_line).",
        kind = ActionKind.REWRITE_NOTE,
        fields = listOf(ActionField.NOTE, ActionField.TEXT)
    )

    val link = ChangeTool(
        name = "link",
        description = "a link from one note to another: the note that gets the link, and the target it leads to.",
        kind = ActionKind.LINK_NOTES,
        fields = listOf(ActionField.NOTE, ActionField.TARGET)
    )

    val move = ChangeTool(
        name = "move",
        description = "notes moved into a folder: the notes, and the target folder.",
        kind = ActionKind.MOVE,
        fields = listOf(ActionField.NOTES, ActionField.TARGET)
    )

    val rename = ChangeTool(
        name = "rename",
        description = "a note renamed: the note, and its new title.",
        kind = ActionKind.RENAME,
        fields = listOf(ActionField.NOTE, ActionField.TITLE)
    )

    val createFolder = ChangeTool(
        name = "create_folder",
        description = "a new folder: its name or path.",
        kind = ActionKind.CREATE_FOLDER,
        fields = listOf(ActionField.FOLDER),
        unasked = ChangeMisuse::folderUnnamed
    )

    val bookmark = ChangeTool(
        name = "bookmark",
        description = "a note added to the bookmarks: the note.",
        kind = ActionKind.BOOKMARK,
        fields = listOf(ActionField.NOTE)
    )

    val trash = ChangeTool(
        name = "trash",
        description = "notes moved to the trash: the notes.",
        kind = ActionKind.TRASH,
        fields = listOf(ActionField.NOTES)
    )

    val clip = ChangeTool(
        name = "clip",
        description = "a web page saved into the vault's web sources: its address, only one the task itself wrote.",
        kind = ActionKind.CLIP_URL,
        fields = listOf(ActionField.URL),
        misuse = ChangeMisuse::unwrittenClipped
    )
}
