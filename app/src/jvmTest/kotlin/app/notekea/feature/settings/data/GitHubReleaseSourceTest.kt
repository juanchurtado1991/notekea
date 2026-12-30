package app.notekea.feature.settings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.feature.settings.domain.update.PublishedVersion
import app.notekea.feature.settings.domain.update.UpdateError
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.net.UnknownHostException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

class GitHubReleaseSourceTest {
    private val asked = mutableListOf<Request>()
    private var answer: (Interceptor.Chain) -> Response = { throw UnknownHostException() }

    private val client = HttpClient(OkHttp) {
        expectSuccess = false

        engine {
            addInterceptor { chain ->
                asked += chain.request()
                answer(chain)
            }
        }
    }

    @AfterTest
    fun close() = client.close()

    @Test
    fun `the newest release's tag is its version, and nothing but the app's name is sent`() {
        assertEquals(Outcome.Success(PublishedVersion(1, 2, 3)), answered(200, release("v1.2.3")))

        val request = asked.single()
        assertEquals("https://api.github.com/repos/juanchurtado1991/notekea/releases/latest", request.url.toString())
        assertEquals("Notekea", request.header("User-Agent"))
    }

    @Test
    fun `a repository with no finished release has no version`() {
        assertEquals(Outcome.Success(null), answered(404, """{"message":"Not Found"}"""))
    }

    @Test
    fun `a refusal, a text that is no release and an endless one are no answer`() {
        val endless = """{"body":"${"x".repeat(1_100_000)}","tag_name":"v1.2.3"}"""

        assertEquals(
            List(4) { Outcome.Failure(UpdateError.NoAnswer) },
            listOf(
                answered(403, """{"message":"API rate limit exceeded"}"""),
                answered(200, "<html>sign in to this Wi-Fi</html>"),
                answered(200, release("m5-rc1")),
                answered(200, endless)
            )
        )
    }

    @Test
    fun `with no internet it says so`() {
        assertEquals(Outcome.Failure(UpdateError.Offline), newest())
    }

    /** What GitHub answers, as it did for m1-rc1, with one of its six installers. */
    private fun release(tag: String): String =
        """
        {"url":"https://api.github.com/repos/o/r/releases/1","html_url":"https://github.com/o/r/releases/tag/$tag",
        "id":1,"author":{"login":"github-actions[bot]","id":41898282,"site_admin":false},"node_id":"RE_1",
        "tag_name":"$tag","target_commitish":"main","name":"Notekea $tag","draft":false,"immutable":false,
        "prerelease":false,"created_at":"2026-10-30T02:14:07Z","published_at":"2026-10-30T02:53:49Z",
        "assets":[{"name":"Notekea-1.1.1.msi","label":"","uploader":{"login":"github-actions[bot]"},
        "digest":"sha256:f7fb","size":134669096,"tag_name":"not this one"}],
        "tarball_url":"https://api.github.com/repos/o/r/tarball/$tag","body":"## Notes\r\n\"m1\" & más"}
        """.trimIndent()

    private fun answered(status: Int, body: String): Outcome<PublishedVersion?, UpdateError> {
        answer = { chain ->
            Response
                .Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(status)
                .message("")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }

        return newest()
    }

    private fun newest() = runBlocking { GitHubReleaseSource(client, FakeAppDispatchers(Dispatchers.IO)).newest() }
}
