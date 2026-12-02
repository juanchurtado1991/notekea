package app.notekea.clips.data

import org.jsoup.Jsoup
import kotlin.test.Test
import kotlin.test.assertEquals

/** A page React streams has its hidden late parts put where its script puts them. */
class StreamedPartsTest {
    @Test
    fun `a streamed part goes into its place, and the hidden copy and the template go`() {
        val html = "<html><body><main><h1>Thermometer</h1><template id=\"B:0\"></template></main>" +
            "<div hidden id=\"S:0\"><p>It costs \$ 4.072 today.</p></div>" +
            "<div hidden id=\"S:1\"><span>Sold out</span></div>" +
            "<script>\$RC=function(b,c){};\$RC(\"B:0\",\"S:0\")</script></body></html>"

        val document = Jsoup.parse(html)
        StreamedParts.place(document = document)

        assertEquals(
            expected = listOf("Thermometer It costs \$ 4.072 today.", 0, 1),
            actual = listOf(
                document.selectFirst("main")?.text(),
                document.select("template").size,
                // A part no script call moves stays where it was.
                document.select("div[hidden]").size
            )
        )
    }

    @Test
    fun `a streamed segment names its part first and its place second`() {
        val html = "<html><body><main><template id=\"P:1\"></template></main>" +
            "<div hidden id=\"S:1\"><p>Opening hours: 9 to 18.</p></div>" +
            "<script>\$RS(\"S:1\",\"P:1\")</script></body></html>"

        val document = Jsoup.parse(html)
        StreamedParts.place(document = document)

        assertEquals(
            expected = "Opening hours: 9 to 18.",
            actual = document.selectFirst("main")?.text()
        )
    }

    // The code review of 2026-12-02: the part was put in place and its "Loading…" stayed beside it.
    @Test
    fun `a completed part takes the place of what was shown while it loaded`() {
        val html = "<html><body><main><!--$?--><template id=\"B:0\"></template>" +
            "<div>Loading prices…</div><!--/$--><p>Free delivery.</p></main>" +
            "<div hidden id=\"S:0\"><p>It costs \$ 4.072 today.</p></div>" +
            "<script>\$RC(\"B:0\",\"S:0\")</script></body></html>"

        val document = Jsoup.parse(html)
        StreamedParts.place(document = document)

        assertEquals(
            expected = "It costs \$ 4.072 today. Free delivery.",
            actual = document.selectFirst("main")?.text()
        )
    }
}
