package app.notekea.feature.meetings.data.windows

import java.io.IOException
import java.nio.file.AccessDeniedException

/** What the answers of Windows mean: a negative one is a failure. */
internal class SoundFailure(name: String, val code: Int) : IOException("$name failed: ${code.toHexString()}") {
    companion object {
        const val NO_DEVICE = 0x80070490.toInt()
        private const val NOT_ALLOWED = 0x80070005.toInt()

        fun check(name: String, code: Int) {
            if (code == NOT_ALLOWED) throw AccessDeniedException(name)
            if (code < 0) throw SoundFailure(name, code)
        }
    }
}
