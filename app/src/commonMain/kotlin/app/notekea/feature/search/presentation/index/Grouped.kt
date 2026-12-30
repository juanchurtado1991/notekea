package app.notekea.feature.search.presentation.index

private const val GROUP = 3

internal fun grouped(count: Int): String = count
    .toString()
    .reversed()
    .chunked(size = GROUP)
    .joinToString(",")
    .reversed()
