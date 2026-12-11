package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Whether a note's text tags it as a deck of study cards, as the Spaced Repetition plugin reads its tags. */
class StudyDeckTest {
    // The code review of 2026-12-11: a body bullet starting with the word, and another tag starting the same, made a
    // deck.
    @Test
    fun `the tag, a deck under it and the tags property count, a bullet or another tag do not`() {
        val texts = listOf(
            "#Flashcards",
            "#flashcards/spanish",
            "---\ntags: [geography, flashcards]\n---",
            "---\ntags:\n  - geography\n  - flashcards\n---",
            "tags:\r\n  - flashcards/math\r\n",
            "- Flashcards help me revise\nUse Foo::bar here",
            "#flashcards-old",
            "---\ntags: [flashcards-old]\naliases:\n  - flashcards\n---"
        )

        assertEquals(
            expected = listOf(true, true, true, true, true, false, false, false),
            actual = texts.map { StudyDeck.isTagged(text = it) }
        )
    }
}
