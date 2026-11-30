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
}
