package app.notekea.editor.data

import app.notekea.core.domain.FakeAppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.FileHandle
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.Sink
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What YouTube says of a video, answered here: nothing leaves this computer. */
@OptIn(ExperimentalPathApi::class)
class KtorYouTubeDetailsTest {
    private val folder = Files.createTempDirectory("notekea-youtube")

    private val client = HttpClient(OkHttp) {
        engine { addInterceptor(::answer) }
    }

    @AfterTest
    fun close() {
        client.close()
        folder.deleteRecursively()
    }

    @Test
    fun `a video's picture cut by a full disk is not kept, and one written whole is`() {
        val kept = listOf(FullDisk(), FileSystem.SYSTEM).map { disk ->
            val details = KtorYouTubeDetails(client, disk, folder.toOkioPath(), FakeAppDispatchers(Dispatchers.IO))
            runBlocking {
                details.fetch(ID)
                details.thumbnail(ID)?.decodeToString()
            }
        }

        assertEquals(listOf(null, PICTURE), kept)
    }

    private fun answer(chain: Interceptor.Chain): Response {
        val isPicture = chain
            .request()
            .url.host
            .endsWith("ytimg.com")

        return Response
            .Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body((if (isPicture) PICTURE else DETAILS).toResponseBody("application/json".toMediaType()))
            .build()
    }

    /** A disk that takes the start of what is written and no more. */
    private class FullDisk : ForwardingFileSystem(SYSTEM) {
        override fun openReadWrite(file: Path, mustCreate: Boolean, mustExist: Boolean): FileHandle {
            startOf(file)
            throw IOException("No space left on device")
        }

        override fun sink(file: Path, mustCreate: Boolean): Sink {
            startOf(file)
            throw IOException("No space left on device")
        }

        private fun startOf(file: Path) = SYSTEM.write(file) { writeUtf8("pic") }
    }

    private companion object {
        const val ID = "abcdefghijk"
        const val PICTURE = "picture"
        const val DETAILS = """{"title":"A video","thumbnail_url":"https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg"}"""
    }
}
