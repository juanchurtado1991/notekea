package app.notekea.core.notes.domain.frontmatter

sealed interface FrontmatterContent {
    data object None : FrontmatterContent

    /** In written order. */
    data class Properties(val properties: List<NoteProperty>) : FrontmatterContent

    /** Text the form cannot read, at [line] (1 for the first line under `---`): shown as source only. */
    data class Invalid(val line: Int) : FrontmatterContent
}
