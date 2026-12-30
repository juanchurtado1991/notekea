import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import kotlin.io.path.createTempDirectory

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
        control.writeText(withPackagesOf(librariesOf(content), control.readText()))

        run("dpkg-deb", "--root-owner-group", "--build", content.path, deb.path)
        content.deleteRecursively()
    }

    fun withPackagesOf(libraries: Set<String>, control: String): String {
        val lines = control.lines()
        check(lines.any { it.startsWith(DEPENDS) }) { "jpackage's control file has no $DEPENDS line:\n$control" }

        val optional = libraries.mapNotNull(OPTIONAL_PACKAGES::get)
        val recommended = if (optional.isEmpty()) emptyList() else listOf("$RECOMMENDS ${optional.joinToString()}")
        val packages = listOf("$DEPENDS ${packagesOf(libraries - OPTIONAL_PACKAGES.keys).joinToString()}") + recommended

        return lines.flatMap { if (it.startsWith(DEPENDS)) packages else listOf(it) }.joinToString("\n")
    }

    private fun packagesOf(libraries: Set<String>): List<String> {
        val unknown = libraries - PACKAGES.keys

        check(unknown.isEmpty()) {
            "No package is known for ${unknown.joinToString()}, which the app needs on Linux. " +
                "Add to DebDependencies the package that has it on every system supported (README.md)."
        }

        return (libraries.map(PACKAGES::getValue) + MENU_TOOLS).distinct().sorted()
    }

    /** The libraries that the files of [folder], and those inside its jars, name and none of them is. */
    private fun librariesOf(folder: File): Set<String> {
        val installed = folder.walkTopDown().filter { it.isFile && it.header().isElf() }.toList()
        check(installed.isNotEmpty()) { "$folder has no program" }

        val unpacked = createTempDirectory().toFile()
        val inJars = nativesInJars(folder, unpacked, machine = installed.first().header().machine())
        val named = namedBy(installed) + namedBy(inJars).filter { GLIBC in it }

        unpacked.deleteRecursively()
        return named.flatten().toSet() - (installed + inJars).map { it.name }.toSet()
    }

    /** Those for this processor. A jar also has some for other systems, told apart by their C library. */
    private fun nativesInJars(folder: File, target: File, machine: List<Byte>): List<File> = folder
        .walkTopDown()
        .filter { it.extension == JAR }
        .flatMap { jar -> ZipFile(jar).use { nativesIn(it, target.resolve(jar.name), machine) } }
        .toList()

    private fun nativesIn(jar: ZipFile, target: File, machine: List<Byte>): List<File> {
        val natives = jar.entries().toList().filter { entry ->
            val header = jar.getInputStream(entry).use { it.readNBytes(HEADER_SIZE) }
            header.isElf() && header.machine() == machine
        }

        return natives.map { entry ->
            target.resolve(entry.name).also { file ->
                file.parentFile.mkdirs()
                jar.getInputStream(entry).use { Files.copy(it, file.toPath()) }
            }
        }
    }

    private fun namedBy(binaries: List<File>): List<Set<String>> = binaries.map { binary ->
        NEEDED.findAll(run("readelf", "--dynamic", binary.path)).map { it.groupValues[1] }.toSet()
    }

    private fun File.header(): ByteArray = inputStream().use { it.readNBytes(HEADER_SIZE) }

    private fun ByteArray.isElf(): Boolean = size == HEADER_SIZE && take(ELF.size) == ELF

    private fun ByteArray.machine(): List<Byte> = slice(MACHINE)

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
    private const val RECOMMENDS = "Recommends:"
    private const val JAR = "jar"
    private const val GLIBC = "libc.so.6"
    private const val LIBC = "libc6"

    /** Its `xdg-desktop-menu` puts the app in the menu. */
    private const val MENU_TOOLS = "xdg-utils"

    private const val HEADER_SIZE = 20
    private val ELF = listOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte())
    private val MACHINE = 18..19
    private val NEEDED = Regex("""\(NEEDED\).*\[(.+)]""")

    // Where Ubuntu 24.04 and Debian 13 renamed a package, the new name goes first: there, other packages give the old
    // one too.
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
        GLIBC to LIBC,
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

    /** Without Vulkan the chat runs on the processor. */
    private val OPTIONAL_PACKAGES = mapOf("libvulkan.so.1" to "libvulkan1")
}
