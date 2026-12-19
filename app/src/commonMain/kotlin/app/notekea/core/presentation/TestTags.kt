package app.notekea.core.presentation

/**
 * Marks on the parts of the window whose text the Auto-Test must find in one place only: the same note names show in
 * the tree, the palette's results and the inspector's sections (Related, Connections), so a case that means the tree
 * looks inside [TREE]. Invisible to people and screen readers.
 */
object TestTags {
    const val CARD_ANSWER = "card-answer"
    const val CARD_QUESTION = "card-question"
    const val CHART_BAR = "chart-bar"
    const val CHART_SHAPES = "chart-shapes"
    const val CHAT_DROP_FILE = "chat-drop-file"
    const val PALETTE_RESULTS = "palette-results"
    const val PIECE_DETAIL = "piece-detail"
    const val PIECE_DIALOG = "piece-dialog"
    const val PIECE_TEXT = "piece-text"
    const val TREE = "tree"
}
