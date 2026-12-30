package app.notekea.feature.sync.data

internal class SameNamesException(
    val names: List<String>
) : IllegalStateException(
        "On this computer these names are the same, give one of them another: ${names.joinToString()}"
    )
