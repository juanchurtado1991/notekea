package app.notekea.feature.clips.domain.article

internal fun articleOf(page: FetchedPage, body: String = "About ${page.url}."): Article = Article(
    page
        .url
        .substringAfterLast(delimiter = '/')
        .replaceFirstChar { it.uppercase() },
    listOf(body)
)
