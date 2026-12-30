package app.notekea.core.notes.domain.frontmatter

sealed interface FrontmatterContent {
    data object None : FrontmatterContent

    data class Properties(val properties: List<NoteProperty>) : FrontmatterContent

    data class Invalid(val line: Int) : FrontmatterContent
}
