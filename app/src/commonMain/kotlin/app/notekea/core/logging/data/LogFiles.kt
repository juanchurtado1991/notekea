package app.notekea.core.logging.data

object LogFiles {
    const val FOLDER = "logs"

    /** The current file and two older ones. */
    const val KEPT = 3

    const val MAX_BYTES = 1_000_000L

    /** `notekea.log` for [index] 0, the current file; `notekea.<index>.log` for the older ones. */
    fun name(index: Int): String = if (index == 0) "notekea.log" else "notekea.$index.log"
}
