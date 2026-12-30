package com.testbuddy

public enum class HostSystem {
    WINDOWS,
    MACOS,
    LINUX;

    public companion object {
        public fun current(): HostSystem = of(System.getProperty("os.name").orEmpty())

        internal fun of(osName: String): HostSystem {
            val name = osName.lowercase()

            return when {
                name.startsWith("windows") -> WINDOWS
                name.startsWith("mac") -> MACOS
                else -> LINUX
            }
        }
    }
}
