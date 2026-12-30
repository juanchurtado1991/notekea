package com.testbuddy

import java.nio.file.Path
import java.nio.file.Paths

internal fun sampleSuite(cases: SuiteBuilder.() -> Unit): Suite = testBuddy("Sample", "1.0") {
    launch { folders -> SampleApp(folders) }
    data(sampleData())
    window(640, 480)
    cases()
}

internal fun sampleData(): Path = Paths.get(requireNotNull(Suite::class.java.getResource("/sample-data")).toURI())
