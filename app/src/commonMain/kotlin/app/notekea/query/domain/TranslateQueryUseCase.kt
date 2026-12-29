package app.notekea.query.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ModelQuestion
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.nameKeyOf

/**
 * Turns a request in plain words into a vault query: the model only writes the query, which is checked against the
 * [QueryCatalog] before it runs. An unknown property is not guessed: it comes back with the closest ones.
 */
class TranslateQueryUseCase(
    private val llmEngine: LlmEngine,
    private val reader: QueryJsonReader
) {
    suspend operator fun invoke(
        request: String,
        catalog: QueryCatalog,
        today: String
    ): QueryTranslation {
        val reply = ModelQuestion.outcomeOf(
            llmEngine,
            QueryPrompt.messages(request, catalog, today),
            GenerationOptions(
                MAX_TOKENS,
                0f,
                jsonSchema = QueryPrompt.SCHEMA
            )
        )

        val json = when (reply) {
            is Outcome.Success -> {
                reply.value
            }

            is Outcome.Failure -> {
                val isNoModel = reply.error == LlmError.NoModel
                return if (isNoModel) QueryTranslation.NoModel else QueryTranslation.Failed
            }
        }

        val written = reader.read(json) ?: return QueryTranslation.Failed

        return checked(written, catalog)
    }

    /** [query] with the catalog's spelling of every name, or the first property it does not know. */
    private fun checked(query: VaultQuery, catalog: QueryCatalog): QueryTranslation {
        val names = catalog.keys.associateBy { PropertyKeys.nameOf(it.name) }

        val filters = query.filters.map { filter ->
            when (filter.condition) {
                QueryCondition.IN_FOLDER -> {
                    filter.copy(
                        property = "",
                        value = folderOf(
                            filter.value.trim('/'),
                            catalog.folders
                        )
                            ?: return QueryTranslation.UnknownFolder(
                                filter.value,
                                closest(filter.value, catalog.folders)
                            )
                    )
                }

                QueryCondition.HAS_TAG -> {
                    filter.copy(property = "", value = MarkdownSyntax.tagNameOf(filter.value))
                }

                // A property no note has is empty in every note: "no priority" with no priority written yet.
                else -> {
                    filter.copy(
                        property = names[PropertyKeys.nameOf(filter.property)]?.name
                            ?: filter.property.takeIf { filter.condition == QueryCondition.IS_EMPTY }
                            ?: return unknown(
                                filter.property,
                                catalog.keys.map { it.name }
                            )
                    )
                }
            }
        }

        // A test with nothing to look for ("has tag" and no tag) is no request understood: run without it, the query
        // would show more notes than were asked for.
        if (filters.any { !it.isWhole }) return QueryTranslation.Failed

        // An order by a property the vault lacks asks which was meant too, rather than leaving the order out.
        val sort = query.sort?.let { sort ->
            val known = names[PropertyKeys.nameOf(sort.property)]
                ?: return unknown(
                    sort.property,
                    catalog.keys.map { it.name }
                )

            sort.copy(known.name)
        }

        val checked = VaultQuery(filters, sort)

        val unknownTag = filters
            .filter { it.condition == QueryCondition.HAS_TAG }
            .map { it.value }
            .firstOrNull { tag -> catalog.tags.none { MarkdownSyntax.isTagUnder(it, tag) } }
            ?: return QueryTranslation.Query(checked)

        return QueryTranslation.UnknownTag(unknownTag, closest(unknownTag, catalog.tags), checked)
    }

    // A folder by its path, or by its own name where one folder alone has it: "Projects" is Work/Projects.
    private fun folderOf(
        named: String,
        folders: List<String>
    ): String? = folders.firstOrNull { nameKeyOf(it) == nameKeyOf(named) }
        ?: folders.singleOrNull {
            nameKeyOf(it.substringAfterLast(delimiter = '/')) == nameKeyOf(named)
        }

    private fun unknown(
        name: String,
        among: List<String>
    ): QueryTranslation = QueryTranslation.UnknownProperty(
        name,
        closest(name, among)
    )

    private fun closest(name: String, among: List<String>): List<String> = among
        .sortedBy {
            closeness(
                it.lowercase(),
                name.lowercase()
            )
        }.take(SUGGESTIONS)

    /** How far apart two names are: shared start counts most, then length. */
    private fun closeness(first: String, second: String): Int {
        val shared = first.commonPrefixWith(second).length
        return kotlin.math.abs(first.length - second.length) - shared * PREFIX_WEIGHT
    }

    private companion object {
        const val MAX_TOKENS = 300
        const val SUGGESTIONS = 3
        const val PREFIX_WEIGHT = 4
    }
}
