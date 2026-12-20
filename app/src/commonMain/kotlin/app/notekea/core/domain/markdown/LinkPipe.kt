package app.notekea.core.domain.markdown

/**
 * How a row reads a wiki link's pipe (`| [[Plan|Draft]] | 2 |`): [NO_ROW], the editor's, as Obsidian draws no table
 * there unless it is escaped (`\|`); [IN_CELL], kept in its cell as the link reads; [CUT], a cell's end, as GFM reads.
 */
enum class LinkPipe { NO_ROW, IN_CELL, CUT }
