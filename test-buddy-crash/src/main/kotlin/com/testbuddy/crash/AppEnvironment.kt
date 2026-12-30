package com.testbuddy.crash

import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.util.Locale

public data class AppEnvironment(
    val system: String,
    val java: String,
    val language: String,
    val screen: String
) {
    public fun lines(): List<String> = listOf(
        "OS: $system",
        "Java: $java",
        "Language: $language",
        "Screen: $screen"
    )

    public companion object {
        public fun current(): AppEnvironment = AppEnvironment(
            "${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})",
            System.getProperty("java.version").orEmpty(),
            Locale.getDefault().toLanguageTag(),
            screen()
        )

        private fun screen(): String {
            if (GraphicsEnvironment.isHeadless()) return NO_SCREEN
            val size = Toolkit.getDefaultToolkit().screenSize

            val transform = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .defaultScreenDevice
                .defaultConfiguration
                .defaultTransform

            return "${size.width}×${size.height} at ${Math.round(transform.scaleX * PERCENT)}%"
        }

        private const val NO_SCREEN = "no screen"
        private const val PERCENT = 100
    }
}
