package com.testbuddy

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasTestTag
import com.testbuddy.ShortcutModifier.Mod
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class CaseScopeTest {
    private val workFolder = Files.createTempDirectory("case-scope-test")

    @Test
    fun `click, type and a shortcut drive the app and expectations see the result`() {
        val result = runCase {
            click("Clicked 0 times")
            expectText("Clicked 1 times")
            expectText("Hello again")
            click("first draft")
            type("edited ")
            press(Mod + Key.S)
            expectFile("notes/draft.txt", containing = "edited")
        }

        assertIs<CaseResult.Passed>(result)
    }

    @Test
    fun `a save made in the background is waited for`() {
        val result = runCase {
            click("first draft")
            type("later ")
            click("Save later")
            expectFile("notes/draft.txt", containing = "later")
        }

        assertIs<CaseResult.Passed>(result)
    }

    @Test
    fun `an icon is clicked by its label, and a field is cleared`() {
        val result = runCase {
            clickIcon("Add ten")
            expectText("Clicked 10 times")
            click("first draft")
            clearText()
            type("fresh")
            press(Mod + Key.S)
            expectFile("notes/draft.txt", "fresh")
        }

        assertIs<CaseResult.Passed>(result)

        val missing = assertIs<CaseResult.Failed>(runCase { clickIcon("Nowhere") })

        assertEquals("expected a button labeled \"Nowhere\", it did not appear", missing.message)

        val nothing = assertIs<CaseResult.Failed>(runCase { clearText() })

        assertEquals("nothing was ready to clear: click a text field first", nothing.message)
    }

    @Test
    fun `a right click reaches the element's menu`() {
        assertIs<CaseResult.Passed>(
            runCase {
                rightClick("Right-click me")
                expectText("Menu open")
            }
        )
    }

    @Test
    fun `words inside a longer text are clicked where they are drawn`() {
        assertIs<CaseResult.Passed>(
            runCase {
                clickWords("guide")
                expectText("Guide opened")
            }
        )

        val stayed = assertIs<CaseResult.Failed>(
            runCase { expectNoText("need a precise", true) }
        )

        assertEquals("expected \"need a precise\" to go away, it stayed", stayed.message)
    }

    @Test
    fun `a text below the window is scrolled to before it is clicked`() {
        assertIs<CaseResult.Passed>(
            runCase {
                clickWords("far below")
                expectText("Far text clicked")
            }
        )
    }

    @Test
    fun `scrolling brings a far row into view`() {
        assertIs<CaseResult.Passed>(runCase { scrollTo("Row 99") })
    }

    @Test
    fun `scrolling waits for a row that loads late`() {
        assertIs<CaseResult.Passed>(
            runCase {
                click("Fail later")
                scrollTo("Something failed")
            }
        )
    }

    @Test
    fun `scrolling finds what loaded elsewhere while a list took the whole wait to go through`() {
        val suite = sampleSuite {
            launch { SlowListApp(scrollMillis = 300) }
            automated("T-1", "A case") { scrollTo("Loaded meanwhile") }
        }

        val result = SuiteRunner(suite, workFolder, waitMillis = 100)
            .run(suite.automated.single())

        assertIs<CaseResult.Passed>(result)
    }

    @Test
    fun `scrolling a named list finds a far row that loads late, whatever another list takes to go through`() {
        val suite = sampleSuite {
            launch { LateListApp(loadMillis = 300, scrollMillis = 1_500) }
            automated("T-1", "A case") { scrollTo("Row 99", list = hasTestTag(LATE_LIST)) }
        }

        val result = SuiteRunner(suite, workFolder, waitMillis = 1_000)
            .run(suite.automated.single())

        assertIs<CaseResult.Passed>(result)
    }

    @Test
    fun `scrolling to a row no list has says so`() {
        val result = assertIs<CaseResult.Failed>(runCase { scrollTo("Row 100") })
        assertEquals("expected a list holding \"Row 100\", none had it", result.message)
    }

    @Test
    fun `a text that never shows fails with a message a tester can read`() {
        val result = assertIs<CaseResult.Failed>(runCase { expectText("Goodbye") })
        assertEquals("expected to see \"Goodbye\", it did not appear", result.message)
    }

    @Test
    fun `typing with no field focused says where to click`() {
        val result = assertIs<CaseResult.Failed>(runCase { type("lost") })

        assertEquals(
            "nothing was ready to type \"lost\" in: click a text field first",
            result.message
        )
    }

    @Test
    fun `a text that stays fails expectNoText`() {
        val result = assertIs<CaseResult.Failed>(runCase { expectNoText("Save later") })
        assertEquals("expected \"Save later\" to go away, it stayed", result.message)
    }

    @Test
    fun `a text that shows late gets past expectNoText but not expectTextStaysAway`() {
        assertIs<CaseResult.Passed>(
            runCase {
                click("Fail later")
                expectNoText("Something failed")
            }
        )

        val late = assertIs<CaseResult.Failed>(
            runCase {
                click("Fail later")
                expectTextStaysAway("Something failed")
            }
        )

        assertEquals("expected \"Something failed\" to stay away, it appeared", late.message)
    }

    @Test
    fun `a text that never shows passes expectTextStaysAway`() {
        assertIs<CaseResult.Passed>(
            runCase { expectTextStaysAway("Never", settleMillis = 100) }
        )
    }

    @Test
    fun `a file changed by a late save fails expectFileStays, and one left alone passes`() {
        val changed = assertIs<CaseResult.Failed>(
            runCase {
                click("first draft")
                type("later ")
                click("Save later")
                expectFileStays("notes/draft.txt", "first draft")
            }
        )

        assertEquals("expected \"notes/draft.txt\" to stay as it was, it changed", changed.message)

        val untouched = runCase {
            expectFileStays("notes/draft.txt", "first draft", 100)
        }

        assertIs<CaseResult.Passed>(untouched)
    }

    @Test
    fun `settle lets the app run for the time it is given`() {
        val started = TimeSource.Monotonic.markNow()
        assertIs<CaseResult.Passed>(runCase { settle(200) })
        assertTrue(started.elapsedNow() >= 200.milliseconds)
    }

    @Test
    fun `file expectations say what the file holds instead`() {
        val wrong = assertIs<CaseResult.Failed>(
            runCase { expectFile("notes/draft.txt", "other") }
        )

        assertEquals(
            "expected \"notes/draft.txt\" to read \"other\", it reads \"first draft\"",
            wrong.message
        )

        val missing = assertIs<CaseResult.Failed>(runCase { expectFile("notes/none.txt") })

        assertEquals("expected the file \"notes/none.txt\", it does not exist", missing.message)

        val there = assertIs<CaseResult.Failed>(runCase { expectNoFile("notes/draft.txt") })

        assertEquals("expected no file \"notes/draft.txt\", it is there", there.message)

        assertIs<CaseResult.Passed>(runCase { expectNoFile("notes/none.txt") })
    }

    @Test
    fun `a file outside the case's data cannot be reached`() {
        val result = assertIs<CaseResult.Failed>(runCase { file("../../escape.txt") })

        assertEquals(
            "IllegalArgumentException: \"../../escape.txt\" is outside the case's data folder",
            result.message
        )
    }

    private fun runCase(body: CaseScope.() -> Unit): CaseResult {
        val suite = sampleSuite { automated("T-1", "A case", body = body) }

        val runner = SuiteRunner(
            suite,
            workFolder,
            waitMillis = SHORT_WAIT_MILLIS
        )

        return runner.run(suite.automated.single())
    }

    private companion object {
        const val SHORT_WAIT_MILLIS = 2_000L
    }
}
