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
        val tip = NextTip.of(SuggestionPreferences(learnt = learnt), TODAY)
        assertEquals(Tip.LINK_NOTES, tip)
    }

    @Test
    fun `a tip learnt today leaves none until tomorrow, when the next one comes`() {
        val shown = SuggestionPreferences(
            learnt = setOf(Tip.NOTE_WITH_CHAT.name),
            tip = Tip.NOTE_WITH_CHAT.name,
            tipSince = TODAY
        )

        assertEquals(
            listOf(null, Tip.LINK_NOTES),
            listOf(
                NextTip.of(shown, TODAY),
                NextTip.of(
                    shown,
                    TODAY.plusDays(1)
                )
            )
        )
    }

    @Test
    fun `a tip shown since an earlier day stays while it is not learnt`() {
        val shown = SuggestionPreferences(
            tip = Tip.TAGS.name,
            tipSince = TODAY.plusDays(-3)
        )

        assertEquals(
            Tip.TAGS,
            NextTip.of(shown, TODAY)
        )
    }
}
