package app.notekea.feature.meetings.data.linux

import app.notekea.feature.meetings.data.SoundSystem
import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.MeetingVoice
import com.sun.jna.Callback
import com.sun.jna.Pointer
import java.io.IOException

/** Linux: the monitor of the speakers, and the microphone. All happens in [turn], on the thread that calls it. */
internal class PulseConnection(private val name: String) : SoundSystem {
    private val loop: Pointer = PulseLibrary.pointer(MAINLOOP_NEW) ?: throw IOException(NO_SOUND_LOOP)
    private val devices = mutableMapOf<MeetingVoice, String?>()
    private var isAnswered = false

    // A field, or the callback would be collected while the server still has it.
    private val onServer = object : ServerCallback {
        override fun invoke(context: Pointer?, server: Pointer?, data: Pointer?) {
            val speakers = server?.getPointer(SPEAKERS_OFFSET)?.getString(0)
            devices[MeetingVoice.OTHERS] = speakers?.let { it + MONITOR }
            // Without a microphone, the sound of the speakers takes its place.
            devices[MeetingVoice.YOU] =
                server?.getPointer(MICROPHONE_OFFSET)?.getString(0)?.takeUnless { it.endsWith(MONITOR) }
            isAnswered = true
        }
    }

    val context: Pointer = PulseLibrary.pointer(CONTEXT_NEW, PulseLibrary.pointer(LOOP_API, loop), name)
        ?: throw IOException(NO_SOUND_CONTEXT)

    init {
        try {
            check(PulseLibrary.int(CONTEXT_CONNECT, context, null, NO_AUTOSPAWN, null) >= 0)
            waitFor { stateOf(CONTEXT_GET_STATE) == CONTEXT_READY }
        } catch (exception: IOException) {
            close()
            throw exception
        }
    }

    override fun deviceOf(voice: MeetingVoice): String? {
        isAnswered = false
        val asked = PulseLibrary.pointer(CONTEXT_GET_SERVER_INFO, context, onServer, null)
        waitFor { isAnswered }
        asked?.let { PulseLibrary.call(OPERATION_UNREF, it) }
        return devices[voice]
    }

    override fun open(voice: MeetingVoice, device: String): SoundTrack = PulseTrack(this, name, device)

    /** Lets the server say what it has, waiting [micros] at most for it. False when it had nothing. */
    fun turn(micros: Int = TURN_MICROS): Boolean {
        check(PulseLibrary.int(MAINLOOP_PREPARE, loop, micros) >= 0)
        check(PulseLibrary.int(MAINLOOP_POLL, loop) >= 0)
        val done = PulseLibrary.int(MAINLOOP_DISPATCH, loop)
        check(done >= 0)
        check(stateOf(CONTEXT_GET_STATE) <= CONTEXT_READY)
        return done > 0
    }

    fun waitFor(isDone: () -> Boolean) {
        var turns = 0

        while (!isDone()) {
            check(turns++ < MAX_TURNS)
            turn()
        }
    }

    override fun close() {
        PulseLibrary.call(CONTEXT_DISCONNECT, context)
        PulseLibrary.call(CONTEXT_UNREF, context)
        PulseLibrary.call(MAINLOOP_FREE, loop)
    }

    private fun stateOf(function: String): Int = PulseLibrary.int(function, context)

    private fun check(isDone: Boolean) {
        if (!isDone) throw IOException(NO_ANSWER)
    }

    private interface ServerCallback : Callback {
        fun invoke(context: Pointer?, server: Pointer?, data: Pointer?)
    }

    private companion object {
        const val MAINLOOP_NEW = "pa_mainloop_new"
        const val NO_SOUND_LOOP = "No sound loop"
        const val CONTEXT_NEW = "pa_context_new"
        const val NO_SOUND_CONTEXT = "No sound context"
        const val CONTEXT_CONNECT = "pa_context_connect"
        const val CONTEXT_GET_STATE = "pa_context_get_state"
        const val CONTEXT_GET_SERVER_INFO = "pa_context_get_server_info"
        const val OPERATION_UNREF = "pa_operation_unref"
        const val MAINLOOP_PREPARE = "pa_mainloop_prepare"
        const val MAINLOOP_POLL = "pa_mainloop_poll"
        const val MAINLOOP_DISPATCH = "pa_mainloop_dispatch"
        const val CONTEXT_DISCONNECT = "pa_context_disconnect"
        const val CONTEXT_UNREF = "pa_context_unref"
        const val MAINLOOP_FREE = "pa_mainloop_free"
        const val NO_ANSWER = "The sound server does not answer"
        const val LOOP_API = "pa_mainloop_get_api"
        const val MONITOR = ".monitor"
        const val NO_AUTOSPAWN = 1
        const val CONTEXT_READY = 4
        const val TURN_MICROS = 100_000

        // Turns end early when something comes, so this is a ceiling for a server that never answers.
        const val MAX_TURNS = 1_000

        // Where pa_server_info has the names of the default devices.
        const val SPEAKERS_OFFSET = 48L
        const val MICROPHONE_OFFSET = 56L
    }
}
