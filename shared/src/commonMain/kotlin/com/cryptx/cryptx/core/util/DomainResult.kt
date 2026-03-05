package com.cryptx.cryptx.core.util

/**
 * Result wrapper for domain operations that provides more context than kotlin.Result.
 */
sealed class DomainResult<out T> {
    data class Success<T>(val data: T) : DomainResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : DomainResult<Nothing>()
    data object Loading : DomainResult<Nothing>()

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error
    val isLoading: Boolean get() = this is Loading

    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }

    fun getOrThrow(): T = when (this) {
        is Success -> data
        is Error -> throw cause ?: IllegalStateException(message)
        is Loading -> throw IllegalStateException("Result is still loading")
    }

    fun <R> map(transform: (T) -> R): DomainResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Error -> Error(message, cause)
        is Loading -> Loading
    }

    suspend fun <R> flatMap(transform: suspend (T) -> DomainResult<R>): DomainResult<R> = when (this) {
        is Success -> transform(data)
        is Error -> Error(message, cause)
        is Loading -> Loading
    }

    companion object {
        inline fun <T> runCatching(block: () -> T): DomainResult<T> = try {
            Success(block())
        } catch (e: Throwable) {
            Error(e.message ?: "Unknown error", e)
        }

        suspend inline fun <T> runCatchingSuspend(crossinline block: suspend () -> T): DomainResult<T> = try {
            Success(block())
        } catch (e: Throwable) {
            Error(e.message ?: "Unknown error", e)
        }
    }
}
