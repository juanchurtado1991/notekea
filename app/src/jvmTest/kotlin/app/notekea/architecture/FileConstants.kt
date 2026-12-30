package app.notekea.architecture

internal object FileConstants {
    private const val PASSES = 3

    val HOMES = setOf(
        "app.notekea.core.common.markdown",
        "app.notekea.core.notes.domain.frontmatter",
        "app.notekea.core.notes.domain.links"
    )

    fun of(sources: List<String>): Map<String, SourceValue> = (1..PASSES).fold(emptyMap()) { core, _ ->
        sources
            .map { SourceValues(KotlinSource(it), core).constants() }
            .fold(emptyMap()) { all, next ->
                all + next
            }
    }
}
