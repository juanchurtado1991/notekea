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
        assertEquals(Outcome.Success(PublishedVersion(1, 2, 3)), answered(200, """{"id":7,"tag_name":"v1.2.3"}"""))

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
                answered(200, """{"tag_name":"m5-rc1"}"""),
                answered(200, endless)
            )
        )
    }

    @Test
    fun `with no internet it says so`() {
        assertEquals(Outcome.Failure(UpdateError.Offline), newest())
    }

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
