package app.notekea.core.notes.domain

import app.notekea.core.platform.composed

fun nameKeyOf(name: String): String = name.composed().lowercase()
