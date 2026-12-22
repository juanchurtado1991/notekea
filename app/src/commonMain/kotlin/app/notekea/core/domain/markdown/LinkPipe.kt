package app.notekea.core.domain.markdown

/**
 * How a row reads a wiki link's pipe: [NO_ROW], as Obsidian draws no table there unless escaped (`\|`); [IN_CELL], kept
 * in its cell.
 */
enum class LinkPipe { NO_ROW, IN_CELL }
