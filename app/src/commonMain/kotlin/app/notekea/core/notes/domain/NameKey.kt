package app.notekea.core.notes.domain

import app.notekea.core.platform.composed

/**
 * What a file's name or path is compared by: two are the same whatever their case and however their accents are
 * written. Only for comparing; the disk is asked for the path as it holds it.
 */
fun nameKeyOf(name: String): String = name.composed().lowercase()
