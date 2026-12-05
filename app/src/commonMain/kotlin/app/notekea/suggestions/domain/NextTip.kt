package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.suggestions.domain.SuggestionPreferences

/**
 * The tip shown on a day: the one shown since an earlier day while it is not learnt; else the first not learnt, from
 * the basics up, but at most one new tip a day (`docs/suggestions.md`, "Tips"). Null when there is none today.
 */
object NextTip {
    fun of(preferences: SuggestionPreferences, today: CalendarDate): Tip? {
        val shown = Tip.entries.firstOrNull { it.name == preferences.tip }
        if (shown != null && shown.name !in preferences.learnt) return shown
        val isNewToday = preferences.tipSince == today && shown != null
        if (isNewToday) return null

        return Tip.entries.firstOrNull {
            it.name !in preferences.learnt
        }
    }
}
