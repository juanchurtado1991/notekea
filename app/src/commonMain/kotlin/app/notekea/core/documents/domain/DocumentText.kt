package app.notekea.core.documents.domain

data class DocumentText(val text: String, val parts: List<DocumentPart> = emptyList()) {
    fun partAt(offset: Int): DocumentPart? = parts.lastOrNull { it.range.first <= offset }
}
