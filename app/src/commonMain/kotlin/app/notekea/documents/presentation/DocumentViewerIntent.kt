package app.notekea.documents.presentation

sealed interface DocumentViewerIntent {
    /** Show the passage [range] of the document's text, asked for the [count]th time. */
    data class OnReveal(
        val range: IntRange,
        val count: Int
    ) : DocumentViewerIntent

    /** Page [page] (from 0) came into view and is drawn if it is not yet. */
    data class OnPageShown(val page: Int) : DocumentViewerIntent

    data object OnOpenInApp : DocumentViewerIntent

    /**
     * Its tab left the screen: the drawn pages and the open PDF are released, as the ViewModel lives while the vault is
     * open; they are drawn again when it comes back.
     */
    data object OnHidden : DocumentViewerIntent
}
