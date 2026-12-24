package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind

/**
 * The changes the loop may propose, each an action under the name and arguments the model is given; the app carries
 * them out after the card's Do it.
 */
object ChangeTools {
    val writeNote = ChangeTool(
        "write_note",
        "a new note written from what you read: its title, the notes to write it from (notes of " +
            "the vault, or the address of a page you fetched in this task), and in text one sentence saying " +
            "what it must hold (a table of…, a summary of…). Never the note's own text: the app writes it " +
            "afterwards from those notes and pages, citing each. A folder only when the task names one.",
        ActionKind.WRITE_FROM_NOTES,
        listOf(ActionField.TITLE, ActionField.NOTES, ActionField.TEXT, ActionField.FOLDER),
        setOf(ActionField.FOLDER)
    )

    // The text pasted in the request split into notes by topic (3.9): the app writes them from that text alone.
    val notesFromText = ChangeTool(
        "notes_from_text",
        "only when the task asks for several notes or notes by topic: the long text pasted in " +
            "the task split into notes, one per topic, in a new folder: the folder's name. The app writes them " +
            "from the pasted text. For a note of the pasted text, create_note.",
        ActionKind.NOTES_FROM_TEXT,
        listOf(ActionField.FOLDER)
    )

    val createNote = ChangeTool(
        "create_note",
        "a new note: one note of the text pasted in the task, kept as written; an empty note; " +
            "or one from a template. Its title, and the folder or the template when the task names one. Never " +
            "a note the task says what to hold: that is write_note.",
        ActionKind.CREATE_NOTE,
        listOf(ActionField.TITLE, ActionField.FOLDER, ActionField.TEMPLATE),
        setOf(ActionField.FOLDER, ActionField.TEMPLATE)
    )

    val append = ChangeTool(
        "append",
        "text added at the end of a note: the note and the text, as it will be written; a table " +
            "row added after the table that ends it joins it. Never a " +
            "task (add_task), a tag (add_tag), a property (set_property) or a line changed (change_line).",
        ActionKind.APPEND_TEXT,
        listOf(ActionField.NOTE, ActionField.TEXT)
    )

    val makeChart = ChangeTool(
        "make_chart",
        "a chart made as a file: its title, and in text, for a flowchart, its arrows, one a line: " +
            "`step -> next step`, its steps the ones the notes or the task give, each in a few words. A step " +
            "ending with ? is a decision, with an arrow for each answer, the answer after a colon: " +
            "`Paid? -> Ship: yes` and `Paid? -> Remind: no`; draw one only where the notes or the task give a " +
            "choice or ask for one. Every step is in an arrow. " +
            "Ideas in kinds with no arrow between them (a SWOT, pros and cons) are a heading each, `## Strengths`, " +
            "with its ideas a line each under it. The app draws it. A chart made is changed by drawing it " +
            "again whole, with the same title and folder. A folder only when the task names one.",
        ActionKind.CREATE_CHART,
        listOf(ActionField.TITLE, ActionField.TEXT, ActionField.FOLDER),
        setOf(ActionField.FOLDER)
    )

    val makeCards = ChangeTool(
        "make_cards",
        "study cards made from a note and added to it: the note, or a folder for each of its notes.",
        ActionKind.MAKE_CARDS,
        listOf(ActionField.NOTE, ActionField.FOLDER),
        setOf(ActionField.NOTE, ActionField.FOLDER),
        ChangeMisuse::cardsUnasked
    )

    val addTag = ChangeTool(
        "add_tag",
        "a tag added to notes: the notes and the tag.",
        ActionKind.ADD_TAG,
        listOf(ActionField.NOTES, ActionField.TAG)
    )

    val setProperty = ChangeTool(
        "set_property",
        "a property set on notes: the notes, the property as the vault names it, and its value " +
            "(a status, a priority, a date: never complete_task for them).",
        ActionKind.SET_PROPERTY,
        listOf(ActionField.NOTES, ActionField.PROPERTY, ActionField.VALUE)
    )

    val addTask = ChangeTool(
        "add_task",
        "one task added to a note: the note, the task's text, and due, its " +
            "day, when it has one. Call it once for each task. Never a task marked done (complete_task).",
        ActionKind.ADD_TASK,
        listOf(ActionField.NOTE, ActionField.TEXT, ActionField.DUE),
        setOf(ActionField.DUE)
    )

    val completeTask = ChangeTool(
        "complete_task",
        "a task marked done: its note and the task's text as the tasks tool gave it. Never a " +
            "task added (add_task) or a status set (set_property).",
        ActionKind.COMPLETE_TASK,
        listOf(ActionField.NOTE, ActionField.TEXT)
    )

    val changeLine = ChangeTool(
        "change_line",
        "one line of a note changed in place (a time, a date, a figure, a name): the note, line as " +
            "the note writes it now, and text as the whole line must read. Never text added (append), a task " +
            "marked done (complete_task) or a property (set_property).",
        ActionKind.CHANGE_LINE,
        listOf(ActionField.NOTE, ActionField.LINE, ActionField.TEXT)
    )

    // What change_line adds when its text is empty: the line taken out, shown struck through on the card.
    val removeLine = ChangeTool(
        changeLine.name,
        changeLine.description,
        ActionKind.REMOVE_LINE,
        listOf(ActionField.NOTE, ActionField.LINE)
    )

    // "Make the note pretty", "format it": a note's own text written anew, in order.
    val rewriteNote = ChangeTool(
        "rewrite_note",
        "a note's own text written again as the task asks (formatted with headings, lists, tables " +
            "or callouts, tidied, made clearer), every fact of it kept: the note, in text what to change, and " +
            "translated, true only when the task asks for it in another language. The app writes it from the " +
            "note. Never new facts (write_note) or one line (change_line).",
        ActionKind.REWRITE_NOTE,
        listOf(ActionField.NOTE, ActionField.TEXT, ActionField.TRANSLATED)
    )

    val link = ChangeTool(
        "link",
        "a link from one note to another: the note that gets the link, and the target it leads to.",
        ActionKind.LINK_NOTES,
        listOf(ActionField.NOTE, ActionField.TARGET)
    )

    val move = ChangeTool(
        "move",
        "notes moved into a folder: the notes, and the target folder.",
        ActionKind.MOVE,
        listOf(ActionField.NOTES, ActionField.TARGET)
    )

    val rename = ChangeTool(
        "rename",
        "a note renamed: the note, and its new title.",
        ActionKind.RENAME,
        listOf(ActionField.NOTE, ActionField.TITLE)
    )

    val createFolder = ChangeTool(
        "create_folder",
        "a new folder: its name or path.",
        ActionKind.CREATE_FOLDER,
        listOf(ActionField.FOLDER),
        unasked = ChangeMisuse::folderUnnamed
    )

    val bookmark = ChangeTool(
        "bookmark",
        "a note added to the bookmarks: the note.",
        ActionKind.BOOKMARK,
        listOf(ActionField.NOTE)
    )

    val trash = ChangeTool(
        "trash",
        "notes moved to the trash: the notes.",
        ActionKind.TRASH,
        listOf(ActionField.NOTES)
    )

    val clip = ChangeTool(
        "clip",
        "a web page saved into the vault's web sources: its address, only one the task itself wrote.",
        ActionKind.CLIP_URL,
        listOf(ActionField.URL),
        unasked = ChangeMisuse::unwrittenClipped
    )
}
