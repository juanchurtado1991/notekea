package app.notekea.editor.domain

/** The languages offered for a code block, by name and as written after the fence (the names the note colors). */
object CodeLanguages {
    val BY_NAME = listOf(
        "Python" to "python",
        "JavaScript" to "javascript",
        "TypeScript" to "typescript",
        "Java" to "java",
        "Kotlin" to "kotlin",
        "C#" to "csharp",
        "C++" to "cpp",
        "Go" to "go",
        "Rust" to "rust",
        "Shell" to "shell"
    )

    /** The name of [fence]'s language, or [fence] itself for one that is not offered. */
    fun nameOf(fence: String): String = BY_NAME.firstOrNull { (_, written) ->
        written.equals(other = fence, ignoreCase = true)
    }?.first ?: fence
}
