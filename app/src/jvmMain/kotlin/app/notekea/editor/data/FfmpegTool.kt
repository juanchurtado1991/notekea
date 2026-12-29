package app.notekea.editor.data

import app.notekea.core.download.data.ArchivedProgram
import app.notekea.core.download.domain.DownloadFile

/**
 * The FFmpeg Notekea downloads for a system: bytedeco's LGPL build on Maven Central, its jar's [size] and [sha256], and
 * the folder of its files inside the jar ([folder]).
 */
internal data class FfmpegTool(
    val folder: String,
    val sha256: String,
    val size: Long,
    val program: String
) {
    /** The jar as it is installed: the program and its libraries, without Java's own bindings. */
    val archived: ArchivedProgram
        get() {
            val jar = "ffmpeg-$VERSION-$folder.jar"

            return ArchivedProgram(
                DownloadFile(jar, "$REPOSITORY/$VERSION/$jar", size, sha256),
                VERSION,
                program,
                "$JAR_ROOT/$folder"
            ) { JNI !in it }
        }

    companion object {
        const val VERSION = "8.1.2-1.5.14"
        private const val REPOSITORY = "https://repo1.maven.org/maven2/org/bytedeco/ffmpeg"
        private const val JAR_ROOT = "org/bytedeco/ffmpeg"
        private const val JNI = "jni"
        private const val PROGRAM = "ffmpeg"
        private const val WINDOWS_PROGRAM = "ffmpeg.exe"

        // SHA-256 of each jar, downloaded once on 2026-11-11; their SHA-1 matched Maven Central's.
        private val TOOLS = listOf(
            FfmpegTool(
                "linux-x86_64",
                "6d0f000c4ddede3b669aa7c5c585e9b71f69b7f621fed7ab28ec01045dc336d0",
                26_915_834,
                PROGRAM
            ),
            FfmpegTool(
                "linux-arm64",
                "c8729978c862b0e2e5643ade1b41266c5ba8c34b791f41104e5794ad3cefd0bf",
                26_304_735,
                PROGRAM
            ),
            FfmpegTool(
                "macosx-x86_64",
                "b5a8f5124fb2d04412bd01eb5ca469d153d1c396fd0c67a33d3f9a1501c94c0c",
                23_977_215,
                PROGRAM
            ),
            FfmpegTool(
                "macosx-arm64",
                "af57468c0bb7b2e9c8c93547e6d599e2b4faa4117118555be92675850972420c",
                20_582_183,
                PROGRAM
            ),
            FfmpegTool(
                "windows-x86_64",
                "67ebc3e6940add83b1b8a9dfd337a5c67556f2b72cb3225efe91a26874445c8e",
                30_441_678,
                WINDOWS_PROGRAM
            )
        )

        /** The tool for a system ([system]: "linux", "macosx" or "windows") and its [architecture]; null when none. */
        fun of(system: String, architecture: String): FfmpegTool? {
            val isArm = architecture.lowercase() in setOf("aarch64", "arm64")
            val folder = "$system-${if (isArm) "arm64" else "x86_64"}"
            return TOOLS.firstOrNull { it.folder == folder }
        }
    }
}
