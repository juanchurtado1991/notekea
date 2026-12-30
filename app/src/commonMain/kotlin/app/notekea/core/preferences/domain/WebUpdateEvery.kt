package app.notekea.core.preferences.domain

enum class WebUpdateEvery(val id: String, val days: Int?) {
    NEVER("never", null),
    DAILY("daily", 1),
    WEEKLY("weekly", 7),
    MONTHLY("monthly", 30);

    fun isDue(today: Long, lastDay: Long?): Boolean {
        val every = days ?: return false
        return lastDay == null || today - lastDay >= every
    }

    companion object {
        fun fromId(id: String?): WebUpdateEvery = entries.firstOrNull { it.id == id } ?: NEVER
    }
}
