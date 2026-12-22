package app.notekea.core.domain

/** Result of an operation that can fail in expected ways; [E] is the feature's sealed error type. */
sealed class Outcome<out T, out E> {
    data class Failure<out E>(val error: E) : Outcome<Nothing, E>()

    data class Success<out T>(val value: T) : Outcome<T, Nothing>()

    fun valueOrNull(): T? = (this as? Success)?.value

    fun errorOrNull(): E? = (this as? Failure)?.error

    inline fun <R> map(transform: (T) -> R): Outcome<R, E> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }
}
