import java.io.File

/**
 * What a `.deb` asks for: the packages of the libraries its own files name. jpackage asks for those of every library
 * that these load in turn too, by their names on the system that builds, and other systems lack some.
 */
object DebDependencies {
    fun rewrite(deb: File) {
        val content = deb.resolveSibling("${deb.nameWithoutExtension}-content")
        content.deleteRecursively()
        run("dpkg-deb", "--raw-extract", deb.path, content.path)

        val control = content.resolve("DEBIAN/control")
        control.writeText(withDepends(control.readText(), packagesOf(librariesOf(content))))

        run("dpkg-deb", "--root-owner-group", "--build", content.path, deb.path)
        content.deleteRecursively()
    }

    fun withDepends(control: String, packages: List<String>): String {
        val lines = control.lines()
        check(lines.any { it.startsWith(DEPENDS) }) { "jpackage's control file has no $DEPENDS line:\n$control" }

        return lines.joinToString("\n") {
            if (it.startsWith(DEPENDS)) "$DEPENDS ${packages.joinToString()}" else it
        }
    }

    fun packagesOf(libraries: Set<String>): List<String> {
        val unknown = libraries - PACKAGES.keys

        check(unknown.isEmpty()) {
            "No package is known for ${unknown.joinToString()}, which the app needs on Linux. " +
                "Add to DebDependencies the package that has it on every system supported (README.md)."
        }

        return (libraries.map(PACKAGES::getValue) + MENU_TOOLS).distinct().sorted()
    }

    /** The libraries that the files of [folder] name and none of them is. */
    private fun librariesOf(folder: File): Set<String> {
        val binaries = folder.walkTopDown().filter { it.isFile && it.isElf() }.toList()
        check(binaries.isNotEmpty()) { "$folder has no program" }

        val named = NEEDED.findAll(run("readelf", "--dynamic", *binaries.map { it.path }.toTypedArray()))

        return named.map { it.groupValues[1] }.toSet() - binaries.map { it.name }.toSet()
    }

    private fun File.isElf(): Boolean = inputStream().use { it.readNBytes(ELF.size).contentEquals(ELF) }

    private fun run(vararg command: String): String {
        val process = ProcessBuilder(*command)
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .apply { environment()["LC_ALL"] = "C" }
            .start()

        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "${command.first()} failed" }
        return output
    }

    private const val DEPENDS = "Depends:"
    private const val LIBC = "libc6"

    /** Its `xdg-desktop-menu` puts the app in the menu. */
    private const val MENU_TOOLS = "xdg-utils"

    private val ELF = byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte())
    private val NEEDED = Regex("""\(NEEDED\).*\[(.+)]""")

    // Where Ubuntu 24.04 and Debian 13 renamed a package, the new name goes first: other packages give the old one there.
    private val PACKAGES = mapOf(
        "ld-linux-aarch64.so.1" to LIBC,
        "ld-linux-x86-64.so.2" to LIBC,
        "libGL.so.1" to "libgl1",
        "libX11.so.6" to "libx11-6",
        "libXext.so.6" to "libxext6",
        "libXi.so.6" to "libxi6",
        "libXrender.so.1" to "libxrender1",
        "libXtst.so.6" to "libxtst6",
        "libasound.so.2" to "libasound2t64 | libasound2",
        "libc.so.6" to LIBC,
        "libdl.so.2" to LIBC,
        "libfontconfig.so.1" to "libfontconfig1",
        "libfreetype.so.6" to "libfreetype6",
        "libgcc_s.so.1" to "libgcc-s1",
        "libglib-2.0.so.0" to "libglib2.0-0t64 | libglib2.0-0",
        "libgobject-2.0.so.0" to "libglib2.0-0t64 | libglib2.0-0",
        "libgstapp-1.0.so.0" to "libgstreamer-plugins-base1.0-0",
        "libgstreamer-1.0.so.0" to "libgstreamer1.0-0",
        "libm.so.6" to LIBC,
        "libpthread.so.0" to LIBC,
        "librt.so.1" to LIBC,
        "libstdc++.so.6" to "libstdc++6",
        "libwayland-client.so.0" to "libwayland-client0",
        "libwayland-cursor.so.0" to "libwayland-cursor0",
        "libz.so.1" to "zlib1g"
    )
}
