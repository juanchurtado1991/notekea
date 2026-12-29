package app.notekea.clips.data.browser

import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a page does by itself while it is read, in a real browser: it downloads, asks the person, goes elsewhere or
 * never ends (the review of 2026-12-28).
 */
class PageBehaviourTest {
    private val mark = "notekea-${UUID.randomUUID()}"
    private val web = StandInWeb(pagesWith(mark))

    @AfterTest
    fun tearDown() = web.close()

    @Test
    fun `a page that starts downloads is read as it is, and nothing is written on the computer`() {
        val read = listOf("/by-blob", "/by-file", "/by-header").map { "the page stays" in web.read(it) }

        assertEquals(listOf<Any>(List(3) { true }, emptyList<Path>()), listOf(read, written()))
    }

    @Test
    fun `a page sent as a file to keep is given as that file`() {
        assertEquals("<p>kept: ñ</p>" to emptyList(), web.read("/$mark-kept") to written())
    }

    @Test
    fun `a page that asks the person something goes on, answered no`() {
        assertEquals(true, "answered false null" in web.read("/asking"))
    }

    @Test
    fun `a page whose script leads to a refusal, to nothing or to this computer is told as that`() {
        val read = listOf("/leads-to-refusal", "/leads-to-nothing", "/leads-home").map { web.read(it) }

        assertEquals(listOf("REFUSED", "OFFLINE", "LOCAL_ADDRESS"), read)
        assertEquals(false, "/secret" in web.site.asked)
    }

    @Test
    fun `a page whose script leads to another is that other, however long it takes to answer`() {
        val read = runBlocking { web.fetcher.fetch(web.addressOf("/leads-on")) }
        val page = (read as Outcome.Success<FetchedPage>).value

        assertEquals(listOf<Any>(web.addressOf("/late"), true), listOf(page.url, "the other page" in page.html))
    }

    // The second look of 2026-12-28: the text was thrown away as a download, and "one moment" was the page read.
    @Test
    fun `a page whose script leads to a text is that text, and one that leads to a PDF stays as it is`() {
        val read = listOf("/leads-to-text", "/leads-to-json", "/leads-to-pdf").map { web.read(it) }

        assertEquals(listOf("the text ñ", "{\"a\":1}"), read.take(2))
        assertEquals(true, "the page stays" in read.last())
    }

    @Test
    fun `a page or a file that never ends is too large, as soon as it is, packed or not`() {
        val read = listOf("/endless", "/endless-packed", "/endless.txt").map { web.read(it) }

        assertEquals(List(3) { "TOO_LARGE" }, read)
    }

    // The files of this test's downloads, wherever a browser may leave one.
    private fun written(): List<Path> {
        val home = Path.of(System.getProperty("user.home"))
        val places = listOf(home, home.resolve("Downloads"), Path.of(""), Path.of(System.getProperty("java.io.tmpdir")))

        return places
            .filter { it.isDirectory() }
            .flatMap { it.listDirectoryEntries("$mark*") } +
            Files.walk(web.profiles).use { files -> files.filter { mark in it.fileName.toString() }.toList() }
    }

    private companion object {
        const val LATE_MILLIS = 1_500L

        fun page(script: String) = StandInSite.Page("<p id='said'>the page stays</p><script>$script</script>")

        // Once it is loaded: its text is there to be taken for the page's.
        fun going(address: String) = page("addEventListener('load', () => location.replace('$address'))")

        fun toKeep(mark: String) = mapOf("Content-Disposition" to "attachment; filename=\"$mark-kept.html\"")

        fun pagesWith(mark: String) = mapOf(
            "/by-blob" to page(
                "const a = document.createElement('a'); a.download = '$mark-blob.txt';" +
                    "a.href = URL.createObjectURL(new Blob(['x'])); document.body.append(a); a.click()"
            ),
            "/by-file" to page("location.href = '/$mark-file.zip'"),
            "/by-header" to page("location.href = '/$mark-kept'"),
            "/$mark-file.zip" to StandInSite.Page("PK", "application/zip"),
            "/$mark-kept" to StandInSite.Page("<p>kept: ñ</p>", headers = toKeep(mark)),
            "/asking" to page(
                "alert('a'); const yes = confirm('b'); const said = prompt('c');" +
                    "document.getElementById('said').textContent = 'answered ' + yes + ' ' + said"
            ),
            "/leads-to-refusal" to going("/refused"),
            "/refused" to StandInSite.Page("a long refusal", status = 403, waitMillis = LATE_MILLIS),
            "/leads-to-nothing" to going("http://gone.test/"),
            "/leads-home" to going("http://internal.test/secret"),
            "/leads-on" to going("/late"),
            "/leads-to-text" to going("/said.txt"),
            "/leads-to-json" to going("/said.json"),
            "/leads-to-pdf" to going("/said.pdf"),
            "/said.txt" to StandInSite.Page("the text ñ", "text/plain; charset=utf-8"),
            "/said.json" to StandInSite.Page("{\"a\":1}", "application/json"),
            "/said.pdf" to StandInSite.Page("%PDF-1.7", "application/pdf"),
            "/late" to StandInSite.Page("<p>the other page</p>", waitMillis = LATE_MILLIS),
            "/endless" to StandInSite.Page("<p>on and on</p>", isEndless = true),
            "/endless-packed" to StandInSite.Page(
                "<p>on and on</p>",
                headers = mapOf("Content-Encoding" to "gzip"),
                isEndless = true
            ),
            "/endless.txt" to StandInSite.Page("on and on\n", "text/plain", isEndless = true)
        )
    }
}
