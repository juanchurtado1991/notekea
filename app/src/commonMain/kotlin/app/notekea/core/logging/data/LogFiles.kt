package app.notekea.core.logging.data

object LogFiles {
    const val FOLDER = "logs"

    const val KEPT = 3

    const val MAX_BYTES = 1_000_000L

    fun name(index: Int): String = if (index == 0) "notekea.log" else "notekea.$index.log"
}
