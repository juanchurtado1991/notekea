package app.notekea.core.preferences.domain

/** Never, or once every [days]; [id] is how the choice is kept. */
enum class WebUpdateEvery(
    val id: String,
    val days: Int?
) {
    NEVER("never", null),
    DAILY("daily", 1),
    WEEKLY("weekly", 7),
    MONTHLY("monthly", 30);

    /** [today] and [lastDay] are day numbers; [lastDay] is null for never. */
    fun isDue(today: Long, lastDay: Long?): Boolean {
        val every = days ?: return false
        return lastDay == null || today - lastDay >= every
    }

    companion object {
        fun fromId(id: String?): WebUpdateEvery = entries.firstOrNull { it.id == id } ?: NEVER
    }
}
