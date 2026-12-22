package app.notekea.editor.domain

/**
 * What a [NoteCard] shows: [FILE] is a file, image, video or note; the others are code, study cards, a query or a
 * divider.
 */
enum class CardKind {
    CODE,
    DECK,
    DIVIDER,
    FILE,
    QUERY
}
