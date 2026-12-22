package app.notekea.core.documents.domain

/** [number] counts from 1 among parts of its [kind]; [range] is where it lies in the text. */
data class DocumentPart(
    val kind: DocumentPartKind,
    val number: Int,
    val title: String,
    val range: IntRange
)
