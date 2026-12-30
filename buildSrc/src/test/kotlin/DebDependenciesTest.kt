import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DebDependenciesTest {
    @Test
    fun `the package asks only for what the app names, not for what the system that built it has`() {
        assertEquals("Depends: libx11-6, xdg-utils", packages("libX11.so.6"))
    }

    @Test
    fun `a package renamed in newer systems is asked for by either name, once`() {
        assertEquals(
            "Depends: libglib2.0-0t64 | libglib2.0-0, xdg-utils",
            packages("libglib-2.0.so.0", "libgobject-2.0.so.0")
        )
    }

    @Test
    fun `what the app can go without is recommended`() {
        assertEquals("Depends: libc6, xdg-utils\nRecommends: libvulkan1", packages("libc.so.6", "libvulkan.so.1"))
    }

    @Test
    fun `a library with no known package fails the build and is named`() {
        val failure = assertFailsWith<IllegalStateException> { packages("libc.so.6", "libnew.so.7") }

        assertContains(failure.message.orEmpty(), "libnew.so.7")
    }

    @Test
    fun `a control file with nothing to replace fails the build`() {
        assertFailsWith<IllegalStateException> {
            DebDependencies.withPackagesOf(setOf("libc.so.6"), "Package: notekea\n")
        }
    }

    private fun packages(vararg libraries: String): String = DebDependencies
        .withPackagesOf(libraries.toSet(), "$BEFORE\nDepends: libpcre3, libx11-6, xdg-utils \n$AFTER")
        .removeSurrounding("$BEFORE\n", "\n$AFTER")

    private companion object {
        const val BEFORE = "Package: notekea"
        const val AFTER = "Installed-Size: 1\n"
    }
}
