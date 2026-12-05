package app.notekea.suggestions.domain

import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.suggestions.domain.SuggestionFixtures.TODAY
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tip of a day: the basics first, the one shown kept while not learnt, at most one new a day. */
class NextTipTest {
    @Test
    fun `the first tip is the first not learnt, from the basics up`() {
        val learnt = setOf(Tip.NOTE_WITH_CHAT.name)
        val tip = NextTip.of(preferences = SuggestionPreferences(learnt = learnt), today = TODAY)
        assertEquals(expected = Tip.LINK_NOTES, actual = tip)
    }

    @Test
    fun `a tip learnt today leaves none until tomorrow, when the next one comes`() {
        val shown = SuggestionPreferences(
            learnt = setOf(Tip.NOTE_WITH_CHAT.name),
            tip = Tip.NOTE_WITH_CHAT.name,
            tipSince = TODAY
        )

        assertEquals(
            expected = listOf(null, Tip.LINK_NOTES),
            actual = listOf(
                NextTip.of(preferences = shown, today = TODAY),
                NextTip.of(
                    preferences = shown,
                    today = TODAY.plusDays(days = 1)
                )
            )
        )
    }

    @Test
    fun `a tip shown since an earlier day stays while it is not learnt`() {
        val shown = SuggestionPreferences(
            tip = Tip.TAGS.name,
            tipSince = TODAY.plusDays(days = -3)
        )

        assertEquals(
            expected = Tip.TAGS,
            actual = NextTip.of(preferences = shown, today = TODAY)
        )
    }
}
