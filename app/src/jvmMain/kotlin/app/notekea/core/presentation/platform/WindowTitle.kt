package app.notekea.core.presentation.platform

object WindowTitle {
    private const val APP_NAME = "Notekea"
    private const val SEPARATOR = " — "

    fun of(vaultName: String?, activeTabName: String?): String = listOfNotNull(
        activeTabName,
        vaultName,
        APP_NAME
    ).joinToString(SEPARATOR)
}
