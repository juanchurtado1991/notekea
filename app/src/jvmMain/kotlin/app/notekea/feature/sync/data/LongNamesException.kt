package app.notekea.feature.sync.data

internal class LongNamesException(val names: List<String>) :
    IllegalStateException("Names too long for this disk: ${names.joinToString()}")
