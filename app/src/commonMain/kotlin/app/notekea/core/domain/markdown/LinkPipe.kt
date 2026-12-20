package app.notekea.core.domain.markdown

/**
 * How a row reads a wiki link's pipe (`| [[Plan|Draft]] | 2 |`): [NO_ROW], the editor's, as Obsidian draws no table
 * there unless it is escaped (`\|`); [IN_CELL], kept in its cell as the link reads. GFM cuts a cell there
 * ([TableRow.isInTable] counts it so).
 */
enum class LinkPipe { NO_ROW, IN_CELL }
