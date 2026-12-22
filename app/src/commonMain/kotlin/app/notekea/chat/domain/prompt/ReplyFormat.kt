package app.notekea.chat.domain.prompt

/** How a chat reply is shaped: the shape follows the content, and a simple answer stays a plain sentence. */
object ReplyFormat {
    const val MARKDOWN =
        "Shape the reply to its content with Markdown: steps in order as a numbered list, one step a line; " +
            "several things as a bulleted list; **bold** for the key name or value; `code` for commands, file " +
            "names and shortcuts. A simple answer stays one plain sentence: no heading, no list of one item."
}
