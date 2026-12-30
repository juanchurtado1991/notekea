package app.notekea.feature.chat.domain.writing

data class SectionAsked(
    val url: String,
    val prefix: String,
    val count: Int,
    val more: Int,
    val summary: String? = null,
    val canGoDeeper: Boolean = false,
    val isIndex: Boolean = false,
    val depth: Int = 1,
    val isCounted: Boolean = false,
    val isOtherSubjects: Boolean = false
) {
    companion object {
        const val MOST_SUMMARIZED = 40
    }
}
