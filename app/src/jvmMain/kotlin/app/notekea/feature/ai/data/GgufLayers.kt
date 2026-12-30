package app.notekea.feature.ai.data

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object GgufLayers {
    private const val MAGIC = 0x46554747
    private const val BLOCK_COUNT = ".block_count"
    private const val MOST_KEYS = 4_096
    private const val MOST_TEXT_BYTES = 1L shl 20

    fun of(path: String): Int? = try {
        DataInputStream(File(path).inputStream().buffered()).use { reader ->
            countOf(LittleEndian(reader))
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun countOf(reader: LittleEndian): Int? {
        if (reader.int() != MAGIC) return null
        reader.int()
        reader.long()
        val keys = reader.long().coerceAtMost(MOST_KEYS.toLong())

        repeat(keys.toInt()) {
            val key = reader.text()
            val type = reader.int()
            val isBlockCount = key.endsWith(BLOCK_COUNT) && type == UINT32
            if (isBlockCount) return reader.int()
            reader.skip(type)
        }

        return null
    }

    private const val UINT32 = 4
    private const val STRING = 8
    private const val ARRAY = 9
    private val ONE_BYTE = listOf(0, 1, 7)
    private val TWO_BYTES = listOf(2, 3)
    private val FOUR_BYTES = listOf(4, 5, 6)
    private val EIGHT_BYTES = listOf(10, 11, 12)
    private val FIXED = ONE_BYTE.associateWith { 1 } + TWO_BYTES.associateWith { 2 } +
        FOUR_BYTES.associateWith { 4 } + EIGHT_BYTES.associateWith { 8 }

    private class LittleEndian(private val input: DataInputStream) {
        fun int(): Int = ByteBuffer
            .wrap(bytes(4))
            .order(ByteOrder.LITTLE_ENDIAN)
            .int

        fun long(): Long = ByteBuffer
            .wrap(bytes(8))
            .order(ByteOrder.LITTLE_ENDIAN)
            .long

        fun text(): String {
            val length = long()
            require(length in 0..MOST_TEXT_BYTES) { "length $length" }
            return bytes(length.toInt()).decodeToString()
        }

        fun skip(type: Int) {
            when (type) {
                STRING -> {
                    input.skipNBytes(long())
                }

                ARRAY -> {
                    val itemType = int()
                    repeat(long().toInt()) { skip(itemType) }
                }

                else -> {
                    input.skipNBytes((FIXED[type] ?: throw IOException("type $type")).toLong())
                }
            }
        }

        private fun bytes(n: Int): ByteArray = ByteArray(size = n).also { input.readFully(it) }
    }
}
