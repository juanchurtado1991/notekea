package app.notekea.feature.clips.data

import app.notekea.core.common.LineEnds
import app.notekea.core.common.StringPatterns
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

internal object PageBody {
    /** Null when over the cap; throws what cut a body short, never returning part of it as the page. */
    suspend fun read(
        channel: ByteReadChannel,
        maxBytes: Int,
        declaredLength: Long?,
        declaredCharset: Charset?
    ): String? {
        val isTooLong = declaredLength != null && declaredLength > maxBytes
        if (isTooLong) return null

        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER)

        while (!channel.isClosedForRead) {
            val read = channel.readAvailable(buffer)
            if (read < 0) break
            bytes.write(buffer, 0, read)

            if (bytes.size() > maxBytes) return null
        }

        // A channel cut by a failure also reads as closed.
        channel.closedCause?.let { throw it }

        return textOf(bytes.toByteArray(), declaredCharset)
    }

    fun textOf(content: ByteArray, declaredCharset: Charset?): String {
        val charset = declaredCharset ?: sniffed(content) ?: Charsets.UTF_8

        return LineEnds.withEnds(String(content, charset), StringPatterns.NEW_LINE)
    }

    private fun sniffed(bytes: ByteArray): Charset? {
        val head = String(
            bytes,
            0,
            minOf(bytes.size, SNIFF_BYTES),
            Charsets.ISO_8859_1
        )

        val name = META_CHARSET
            .find(head)
            ?.groupValues
            ?.get(index = 1)
            ?: return null

        return runCatching { Charset.forName(name) }.getOrNull()
    }

    private const val BUFFER = 64 * 1024
    private const val SNIFF_BYTES = 1024

    private val META_CHARSET = Regex("<meta[^>]*?charset\\s*=\\s*[\"']?([A-Za-z0-9_.:-]+)", RegexOption.IGNORE_CASE)
}
