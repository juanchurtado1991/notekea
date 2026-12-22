package app.notekea.clips.domain

/** The article read from [page], titled with its address's last part. */
internal fun articleOf(page: FetchedPage, body: String = "About ${page.url}."): Article = Article(
    page
        .url
        .substringAfterLast(delimiter = '/')
        .replaceFirstChar { it.uppercase() },
    listOf(body)
)
