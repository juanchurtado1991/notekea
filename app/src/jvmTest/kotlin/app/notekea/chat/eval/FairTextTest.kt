package app.notekea.chat.eval

import kotlin.test.Test
import kotlin.test.assertEquals

/** The fair check of an answer: what a right answer worded otherwise still holds. */
class FairTextTest {
    private fun held(wanted: String, answer: String) = FairText.isHeld(
        wanted,
        FairText.plain(answer)
    )

    @Test
    fun `emphasis, commas and spaces do not hide a figure`() {
        assertEquals(
            listOf(true, true, true),
            listOf(
                held("38 días", "Faltan **38** días."),
                held("1,350", "`1350` euros"),
                held("Rosa Quesada", "Rosa\n  Quesada")
            )
        )
    }

    @Test
    fun `a day is held by its words in English or Spanish, and another day is not`() {
        assertEquals(
            listOf(true, true, true, false, false),
            listOf(
                held("2026-12-06", "on 6 December 2026"),
                held("2026-12-06", "on December 6"),
                held("2026-12-06", "el 6 de diciembre"),
                held("2026-12-06", "on 16 December"),
                held("2026-12-01", "on December 16")
            )
        )
    }

    // The web exams of 2026-12-02: "16 días" was a right answer to a task that wanted "dieciséis días".
    @Test
    fun `a number in words is held by its figure, and another figure is not`() {
        assertEquals(
            listOf(true, true, true, true, false, false),
            listOf(
                held("dieciséis días", "tarda unos **16 días** en nacer"),
                held("veinte mil", "Existen 20.000 especies"),
                held("treinta y tres días", "33 días de salario por año"),
                held("two hundred and five", "205 bones"),
                held("veinte mil", "Existen 200.000 especies"),
                held("tres años", "vive 13 años")
            )
        )
    }
}
