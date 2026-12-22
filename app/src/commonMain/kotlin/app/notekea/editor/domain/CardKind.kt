package app.notekea.editor.domain

/** What a [NoteCard] shows: a file, an image, a video or a note ([FILE]), code, study cards, a query, a line across. */
enum class CardKind {
    CODE,
    DECK,
    DIVIDER,
    FILE,
    QUERY
}
