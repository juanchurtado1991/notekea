import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DebDependenciesTest {
    @Test
    fun `the package asks only for what the app names, not for what the system that built it has`() {
        val control = "Package: notekea\nDepends: libpcre3, libx11-6, xdg-utils \nInstalled-Size: 1\n"

        assertEquals(
            "Package: notekea\nDepends: libx11-6, xdg-utils\nInstalled-Size: 1\n",
            DebDependencies.withDepends(control, DebDependencies.packagesOf(setOf("libX11.so.6")))
        )
    }

    @Test
    fun `a package renamed in newer systems is asked for by either name, once`() {
        assertEquals(
            listOf("libglib2.0-0t64 | libglib2.0-0", "xdg-utils"),
            DebDependencies.packagesOf(setOf("libglib-2.0.so.0", "libgobject-2.0.so.0"))
        )
    }

    @Test
    fun `a library with no known package fails the build and is named`() {
        val failure = assertFailsWith<IllegalStateException> {
            DebDependencies.packagesOf(setOf("libc.so.6", "libnew.so.7"))
        }

        assertContains(failure.message.orEmpty(), "libnew.so.7")
    }

    @Test
    fun `a control file with nothing to replace fails the build`() {
        assertFailsWith<IllegalStateException> { DebDependencies.withDepends("Package: notekea\n", listOf("libc6")) }
    }
}
