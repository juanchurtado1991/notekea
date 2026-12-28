package app.notekea.clips.data.browser

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test

class DownloadProbe {
    @Test
    fun probe() {
        val headers = mapOf("Content-Disposition" to "attachment; filename=\"nkmark-kept.html\"")
        fun page(script: String) = StandInSite.Page("<p id='said'>the page stays</p><script>$script</script>")
        val web = StandInWeb(
            mapOf(
                "/by-blob" to page(
                    "const a = document.createElement('a'); a.download = 'nkmark-blob.txt';" +
                        "a.href = URL.createObjectURL(new Blob(['x'])); document.body.append(a); a.click()"
                ),
                "/by-file" to page("location.href = '/nkmark-file.zip'"),
                "/by-header" to page("location.href = '/nkmark-kept'"),
                "/nkmark-file.zip" to StandInSite.Page("PK", "application/zip"),
                "/nkmark-kept" to StandInSite.Page("<p>kept</p>", headers = headers)
            )
        )
        runBlocking {
            web.fetcher.kept {
                listOf("/by-blob", "/by-file", "/by-header").forEach { path ->
                    println("PROOF " + path + " " + web.textOf(web.fetcher.fetch(web.addressOf(path))).take(60))
                    listOf(0L, 300L, 3000L).forEach { wait ->
                        delay(wait)
                        println("PROOF after $wait " + left())
                    }
                }
            }
        }
        println("PROOF closed " + left())
        web.close()
    }

    private fun left() = listOf(File(System.getProperty("user.home"), "Downloads"), File(System.getProperty("user.home"), "Desktop"), File(System.getProperty("java.io.tmpdir")))
        .flatMap { it.walkTopDown().filter { f -> f.isFile && ("nkmark" in f.name || "crdownload" in f.name || f.parentFile.name == "Downloads") }.toList() }
        .map { it.path }
}
