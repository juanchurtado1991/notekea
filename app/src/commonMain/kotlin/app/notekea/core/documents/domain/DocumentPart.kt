package app.notekea.core.documents.domain

data class DocumentPart(
    val kind: DocumentPartKind,
    val number: Int,
    val title: String,
    val range: IntRange
)
