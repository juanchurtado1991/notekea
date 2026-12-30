package app.notekea.feature.settings.domain.update

sealed interface UpdateCheck {
    data object NonePublished : UpdateCheck

    data object UpToDate : UpdateCheck

    data class Available(val version: PublishedVersion) : UpdateCheck
}
