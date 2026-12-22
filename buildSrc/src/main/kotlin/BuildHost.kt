/** The system the build runs on, as the JVM names it: each installer is built on its own system. */
internal object BuildHost {
    private const val OS_NAME = "os.name"
    private const val OS_ARCH = "os.arch"
    private const val LINUX = "Linux"
    private const val MAC = "Mac"
    private const val WINDOWS = "Windows"
    private const val ARM_64 = "aarch64"
    private const val ARM = "arm"

    val os: String = System.getProperty(OS_NAME)
    val arch: String = System.getProperty(OS_ARCH)
    val isLinux = os.startsWith(LINUX)
    val isMac = os.startsWith(MAC)
    val isWindows = os.startsWith(WINDOWS)
    val isArm = ARM_64 in arch || ARM in arch
}
