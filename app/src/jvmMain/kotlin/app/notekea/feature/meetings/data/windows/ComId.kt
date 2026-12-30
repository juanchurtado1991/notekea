package app.notekea.feature.meetings.data.windows

import com.sun.jna.Memory
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The names Windows knows its sound objects by. */
@OptIn(ExperimentalUuidApi::class)
internal enum class ComId(private val text: String) {
    DEVICES_CLASS("bcde0395-e52f-467c-8e3d-c4579291692e"),
    DEVICES("a95664d2-9614-4f35-a746-de8db63617e6"),
    CLIENT("1cb9ad4c-dbfa-4c32-b178-c2f568a703b2"),
    CAPTURE("c8adbd64-e71e-48a0-a4de-185c395cd317");

    /** Windows keeps the first three parts with their bytes turned round. */
    fun inMemory(): Memory {
        val bytes = Uuid.parse(text).toByteArray()
        val ordered = TURNED.map { bytes[it] } + bytes.drop(TURNED.size)
        return Memory(bytes.size.toLong()).apply { write(0, ordered.toByteArray(), 0, bytes.size) }
    }

    private companion object {
        val TURNED = listOf(3, 2, 1, 0, 5, 4, 7, 6)
    }
}
