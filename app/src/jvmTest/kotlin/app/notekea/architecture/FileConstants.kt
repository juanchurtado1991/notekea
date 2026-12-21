package app.notekea.architecture

/** The constants the files declare, by object and name ([SourceValues]): what a value read anywhere is made of. */
internal object FileConstants {
    private const val PASSES = 3

    /** Core's homes of the Markdown grammar: the packages that may read it, and whose constants are its own. */
    val HOMES = setOf(
        "app.notekea.core.domain.markdown",
        "app.notekea.core.notes.domain.frontmatter",
        "app.notekea.core.notes.domain.links"
    )

    /** Whether [packageName] is one of [HOMES] or inside one. */
    fun isHome(packageName: String?): Boolean = HOMES.any {
        packageName == it || packageName?.startsWith(prefix = "$it.") == true
    }

    /** The constants of the files of [sources] by object and name, a constant made of others' too. */
    fun of(sources: List<String>): Map<String, SourceValue> =
        (1..PASSES).fold(initial = emptyMap()) { core, _ ->
            sources
                .map { SourceValues(kotlin = KotlinSource(source = it), core = core).constants() }
                .fold(initial = emptyMap()) { all, next ->
                    all + next
                }
        }
}
