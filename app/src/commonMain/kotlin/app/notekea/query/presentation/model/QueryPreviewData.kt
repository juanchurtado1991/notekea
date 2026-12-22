package app.notekea.query.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.query.domain.QueryCatalog
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryKey
import app.notekea.query.domain.QueryResult
import app.notekea.query.domain.QueryRow
import app.notekea.query.domain.QuerySort
import app.notekea.query.domain.QueryValueKind
import app.notekea.query.domain.VaultQuery

/** A few books for the Query tab's previews. */
internal object QueryPreviewData {
    val ratingFilter = QueryFilter(
        QueryCondition.MORE_THAN,
        "rating",
        "3"
    )

    val state = QueryState(
        VaultQuery(
            listOf(
                QueryFilter(QueryCondition.IN_FOLDER, value = "Books"),
                ratingFilter
            ),
            QuerySort("rating", true),
            listOf("author", "rating")
        ),
        QueryResult(
            listOf(
                row("Dune", "Frank Herbert", "5")
            ),
            listOf("author", "rating"),
            total = 40
        ),
        QueryCatalog(
            listOf(
                QueryKey("author", QueryValueKind.TEXT),
                QueryKey("rating", QueryValueKind.NUMBER)
            ),
            listOf("Books"),
            listOf("book")
        ),
        false
    )

    private fun row(name: String, author: String, rating: String) = QueryRow(
        RelativePath("Books/$name.md"),
        listOf(
            NoteProperty(
                "author",
                PropertyValue.Text(author)
            ),
            NoteProperty(
                "rating",
                PropertyValue.Number(rating)
            )
        )
    )
}
