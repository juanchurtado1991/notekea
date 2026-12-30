package app.notekea.feature.editor.domain.blocks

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

    fun nameOf(fence: String): String = BY_NAME
        .firstOrNull { (_, written) ->
            written.equals(fence, true)
        }?.first ?: fence
}
