package app.notekea.feature.suggestions.domain.tips

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.suggestions.domain.SuggestionPreferences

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
