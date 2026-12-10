package app.notekea.chat.domain.loop.route

/**
 * The kinds of work a turn can be, each with its own few tools (`docs/agent-loop.md`, "Toolsets"): the router names
 * one from the request, as the model reads it ([written], [description]).
 */
enum class WorkKind(
    val written: String,
    val description: String,
    val isReply: Boolean = false
) {
    WRITE(
        written = "write",
        description = "a new note is written when the request asks for a note (a summary, a table, a " +
            "comparison or a list in a note), study cards or a quiz, or a chart drawn (a flowchart, a SWOT), " +
            "whatever it is written from (notes, tasks, " +
            "meetings), what the person says written down (note this:, anota esto:), a pasted text turned into " +
            "notes, an empty note is created, text is added to a note, " +
            "or a whole note or chart is written again (formatted, tidied, a chart with ideas added). Never a " +
            "task, tag, property, link or one line of a note changed (organize), or a question of how to do " +
            "it (help)."
    ),
    ORGANIZE(
        written = "organize",
        description = "notes are tagged, given a property or a task (add a task to…), linked, moved, renamed, " +
            "bookmarked or trashed, or a folder is created; a task is marked done; one line of a note is " +
            "changed; the chat is asked to remember " +
            "or forget something from now on (remember…, recuerda…, forget…, olvida…), never what it is " +
            "told to write down (write)."
    ),
    WEB(
        written = "web",
        description = "the web: searched for something the notes do not hold (search the web, look it up online, " +
            "busca en internet, where can I buy…), or a page whose address the request writes read or saved."
    ),
    ASK(
        written = "ask",
        description = "only when the request changes nothing: a question answered from the notes, or " +
            "something counted, compared, summarized or looked up in them, or notes and tasks found and listed."
    ),
    APP(
        written = "app",
        description = "the app itself does something on screen now: a note or today's note opened, a panel " +
            "(backlinks, outline, graph, bookmarks…), the app's search opened on words, the theme, the panes, " +
            "the note as Markdown. Never notes or tasks listed (ask), a bookmark, tag or property (organize), " +
            "or how to do it (help)."
    ),

    // Replies the loop hands to the chat's own answers, with no tool to call (`docs/agent-loop.md`, step 6).
    TALK(
        written = "talk",
        description = "not about anything the notes hold: a greeting, thanks, small talk, or the chat's last " +
            "reply asked again another way (shorter, in Spanish).",
        isReply = true
    ),
    HELP(
        written = "help",
        description = "how to use Notekea itself, or what the chat can do: where a feature is, a shortcut, how " +
            "do I do something in the app, in any language (how do I add a tag?, ¿cómo cambio el tema?): a " +
            "question, never done for them. Never a question about the person's " +
            "own life, work or things: their notes hold that, and it is ask.",
        isReply = true
    ),
    OVERVIEW(
        written = "overview",
        description = "what the vault holds as a whole: its folders, its topics, what is in it, or how its " +
            "folders could be laid out better (suggested, nothing moved).",
        isReply = true
    )
}
