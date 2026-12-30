package app.notekea.clips.domain

internal fun articleOf(page: FetchedPage, body: String = "About ${page.url}."): Article = Article(
    page
        .url
        .substringAfterLast(delimiter = '/')
        .replaceFirstChar { it.uppercase() },
    listOf(body)
)
