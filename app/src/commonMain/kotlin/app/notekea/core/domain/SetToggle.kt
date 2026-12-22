package app.notekea.core.domain

/** This set without [item] when it holds it, with it when it does not. */
fun <T> Set<T>.toggled(item: T): Set<T> = if (item in this) this - item else this + item
