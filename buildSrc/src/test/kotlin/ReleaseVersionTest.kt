import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReleaseVersionTest {
    @Test
    fun `a release's tag gives the version shown and the installers' number`() {
        val release = ReleaseVersion.of("v1.2.3")

        assertEquals(
            listOf("1.2.3", "1.2.3", "1.2.3"),
            listOf(release.shown, release.packageNumber(isMac = false), release.packageNumber(isMac = true))
        )
    }

    @Test
    fun `a candidate is shown by its tag, and each one installs over the last and under the first release`() {
        val candidates = listOf("m5-rc1", "m5-rc2", "m5-rc10").map(ReleaseVersion::of)

        assertEquals(listOf("m5-rc1", "m5-rc2", "m5-rc10"), candidates.map { it.shown })
        assertEquals(listOf("0.5.1", "0.5.2", "0.5.10"), candidates.map { it.packageNumber(isMac = false) })
    }

    @Test
    fun `on macOS, which refuses a first number of 0, a candidate has the first release's`() {
        assertEquals("1.0.0", ReleaseVersion.of("m5-rc1").packageNumber(isMac = true))
    }

    @Test
    fun `a tag that is no version fails the build`() {
        listOf("v0.1.0", "v1.0", "1.0.0", "v1.0.0-beta", "m5", "main").forEach { tag ->
            assertFailsWith<IllegalArgumentException>(tag) { ReleaseVersion.of(tag) }
        }
    }
}
