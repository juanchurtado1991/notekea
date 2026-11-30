package app.notekea.chat.domain.loop

import kotlin.test.Test
import kotlin.test.assertEquals

class EntryRivalsTest {
    // The 12B's blind pool, seed 13, 2026-11-29: "e-bike is 34 a day now" left every bike open, as e-bike was read
    // as bike.
    @Test
    fun `a word joined by hyphens tells its entry from those that write a part of it`() {
        val prices = listOf("| E-bike | € 32 |", "| City bike | € 14 |", "| Cargo bike | € 45 |")

        assertEquals(
            expected = listOf(prices[0]),
            actual = EntryRivals.of(
                task = "rental price list: e-bike is 34 a day now",
                note = "Price list",
                marked = prices[0],
                entries = prices
            )
        )
    }

    // The 12B's blind pool, seed 14, 2026-11-30: the one pending order marked was settled, as none of the four
    // under "## Pendientes de envío" writes pendiente itself.
    @Test
    fun `the heading of an entry's section is a word it writes`() {
        val pending = listOf("- Pedido 1041 — Marta — pagado", "- Pedido 1044 — Carmen — sin pagar")
        val sent = "- Pedido 1038 — Raúl — enviado el 2026-11-02"
        val headings = pending.associateWith { "## Pendientes de envío" } + (sent to "## Enviados")

        assertEquals(
            expected = listOf(pending[1], pending[0]),
            actual = EntryRivals.of(
                task = "marca el pedido pendiente como enviado",
                note = "Pedidos online",
                marked = pending[1],
                entries = pending + sent,
                headings = headings
            )
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-30: a rule that writes the tupí was opened with those of the section
    // Tupí, which a line added "en lo de la tupí" is not about.
    @Test
    fun `an entry that writes a word of the task is not told by its heading`() {
        val ear = "- Orejeras en la regruesadora y la tupí."
        val tupi = listOf("- Velocidad según la fresa.", "- Siempre con prensores.")
        val headings = mapOf(ear to "## 2. Equipos") + tupi.associateWith { "## 4. Tupí" }

        assertEquals(
            expected = listOf(ear),
            actual = EntryRivals.of(
                task = "añade a las normas, en lo de la tupí: nunca sin el protector",
                note = "Normas de seguridad",
                marked = ear,
                entries = listOf(ear) + tupi,
                headings = headings
            )
        )
    }

    // The 12B's blind pool, seed 14, 2026-11-30: "mark the flash repair as done" opened a field of the repair.
    @Test
    fun `a line told by its heading has no rivals of another kind`() {
        val repair =
            listOf("- Dropped off 2026-11-03 · status: in shop", "- Problem: cracked hot-shoe foot")

        val headings = repair.associateWith { "## Speedlight #2 (flash)" }

        assertEquals(
            expected = listOf(repair[0]),
            actual = EntryRivals.of(
                task = "mark the flash repair as done",
                note = "Repairs",
                marked = repair[0],
                entries = repair,
                headings = headings
            )
        )
    }

    // The 12B's blind pool, seed 11, 2026-11-30: under "## Appointments", the dated appointments led by other words
    // were no longer the rivals of the one marked (`87e5e235`).
    @Test
    fun `dated records stay rivals under a heading that writes a task word`() {
        val dates = listOf("- 2026-11-27 18:00 — physio", "- 2026-11-24 09:00 — dentist")
        val headings = dates.associateWith { "## Appointments" }

        assertEquals(
            expected = dates,
            actual = EntryRivals.of(
                task = "move my appointment to 17:00, same day",
                note = "Calendar",
                marked = dates[0],
                entries = dates,
                headings = headings
            )
        )
    }

    // The 12B's blind pool, seeds 10 to 14, 2026-11-30: the three observations under their heading, none marked, made
    // the change the whole note's.
    @Test
    fun `none marked, the entries of the one section whose heading the task names are open`() {
        val filed = "- 2026-10-02: acta de observaciones"

        val notes =
            listOf("1. Rasantes: corregir el trazado.", "2. Estacionamientos: acreditar el adicional.")

        val headings = notes.associateWith { "## Observaciones del acta" } + (filed to "")

        assertEquals(
            expected = notes,
            actual = EntryRivals.unmarkedOf(
                task = "marca la observación de la DOM como subsanada",
                note = "Permiso Ñuñoa",
                entries = listOf(filed) + notes,
                headings = headings
            )
        )
    }
}
