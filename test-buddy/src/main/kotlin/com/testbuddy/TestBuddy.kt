package com.testbuddy

public fun testBuddy(
    appName: String,
    version: String,
    language: TesterLanguage = TesterLanguage.ENGLISH,
    build: SuiteBuilder.() -> Unit
): Suite = SuiteBuilder(
    appName = appName,
    version = version,
    language = language
).apply(build).build()
