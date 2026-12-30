package app.notekea.feature.meetings.data.macos

import java.lang.reflect.Proxy
import javax.sound.sampled.TargetDataLine
import kotlin.test.Test
import kotlin.test.assertEquals

class MacTrackTest {
    @Test
    fun `a device that gives nothing does not keep it waiting, and what waits is given whole`() {
        var waiting = 0

        val line = lineOf { method, arguments ->
            when (method) {
                "available" -> waiting

                "read" -> (arguments[2] as Int).also { asked ->
                    check(asked <= waiting) { "A real line would wait for more sound" }
                    waiting -= asked
                }

                else -> error("$method is not needed")
            }
        }

        val track = MacTrack(line)

        assertEquals(0, track.next().size)
        waiting = 9_600
        assertEquals(listOf(9_600, 0), List(2) { track.next().size })
    }

    private fun lineOf(answer: (String, List<Any?>) -> Any?): TargetDataLine = Proxy.newProxyInstance(
        TargetDataLine::class.java.classLoader,
        arrayOf(TargetDataLine::class.java)
    ) { _, method, arguments -> answer(method.name, arguments.orEmpty().toList()) } as TargetDataLine
}
