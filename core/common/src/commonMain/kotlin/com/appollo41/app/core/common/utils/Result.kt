// The function count is the API surface of one type, not several responsibilities sharing a file;
// splitting it would scatter `Result`'s operators across files for no gain.
@file:Suppress("TooManyFunctions")

package com.appollo41.app.core.common.utils

import kotlin.coroutines.cancellation.CancellationException

/**
 * A discriminated union of a successful value and a failure exception.
 *
 * Mirrors the shape of [kotlin.Result] but is a plain sealed class rather than an inline value
 * class, which buys two things the stdlib type cannot offer:
 *
 *  - it is usable as a return type anywhere, including suspend functions and interface members
 *    that the stdlib type is restricted from;
 *  - its [runCatching] builders rethrow [CancellationException] instead of capturing it, so a
 *    cancelled coroutine stays cancelled rather than being reported as an ordinary failure.
 *
 * The `RequireCustomResult` and `RequireCustomRunCatching` detekt rules keep the stdlib
 * equivalents out of the codebase.
 */
sealed class Result<T> {

    @PublishedApi
    internal data class Success<T>(val value: T) : Result<T>()

    @PublishedApi
    internal data class Failure<T>(val exception: Throwable) : Result<T>()

    /** Returns `true` if this instance represents a successful outcome. */
    val isSuccess: Boolean get() = this is Success

    /** Returns `true` if this instance represents a failed outcome. */
    val isFailure: Boolean get() = this is Failure

    /** Returns the encapsulated value, or `null` if this is a [failure][isFailure]. */
    fun getOrNull(): T? = fold(onSuccess = { it }, onFailure = { null })

    /** Returns the encapsulated [Throwable], or `null` if this is a [success][isSuccess]. */
    fun exceptionOrNull(): Throwable? = fold(onSuccess = { null }, onFailure = { it })

    /** Returns the encapsulated value, or throws the encapsulated [Throwable]. */
    fun getOrThrow(): T =
        when (this) {
            is Failure<T> -> throw exception
            is Success<T> -> value
        }

    companion object {
        /** Wraps [value] as a successful outcome. */
        fun <T> success(value: T): Result<T> = Success(value)

        /** Wraps [exception] as a failed outcome. */
        fun <T> failure(exception: Throwable): Result<T> = Failure(exception = exception)
    }
}

/**
 * Returns the result of [onSuccess] for an encapsulated value, or of [onFailure] for an
 * encapsulated exception.
 *
 * Rethrows anything either branch throws.
 */
inline fun <R, T> Result<T>.fold(onSuccess: (value: T) -> R, onFailure: (error: Throwable) -> R): R =
    when (this) {
        is Result.Failure<T> -> onFailure(exception)
        is Result.Success<T> -> onSuccess(value)
    }

/** Returns the encapsulated value, or the result of [onFailure] for an encapsulated exception. */
inline fun <R, T : R> Result<T>.getOrElse(onFailure: (Throwable) -> R): R =
    fold(onSuccess = { it }, onFailure = onFailure)

/** Returns the encapsulated value, or [defaultValue] if this is a failure. */
// Not `inline`: it takes no function parameter, so inlining it would buy nothing.
fun <R, T : R> Result<T>.getOrDefault(defaultValue: R): R = fold(onSuccess = { it }, onFailure = { defaultValue })

/**
 * Returns [transform] applied to the encapsulated value, or the original exception.
 *
 * Rethrows anything [transform] throws; see [mapCatching] to capture it instead.
 */
inline fun <R, T> Result<T>.map(transform: (value: T) -> R): Result<R> =
    when (this) {
        is Result.Success<T> -> Result.success(transform(value))
        is Result.Failure<T> -> Result.failure(exception)
    }

/**
 * Returns [transform] applied to the encapsulated value, or the original exception.
 *
 * Captures anything [transform] throws as a failure; see [map] to rethrow instead.
 */
inline fun <R, T> Result<T>.mapCatching(transform: (value: T) -> R): Result<R> =
    when (this) {
        is Result.Success<T> -> runCatching { transform(value) }
        is Result.Failure<T> -> Result.failure(exception)
    }

/**
 * Returns [transform] applied to the encapsulated exception, or the original value.
 *
 * Use this to translate an exception into a domain-specific type without unwrapping the result.
 */
inline fun <T> Result<T>.mapFailure(transform: (exception: Throwable) -> Throwable): Result<T> =
    when (this) {
        is Result.Success<T> -> Result.success(value)
        is Result.Failure<T> -> Result.failure(transform(exception))
    }

/**
 * Runs [block] on the encapsulated value and returns this result unchanged, or the failure from
 * [block] if it threw.
 *
 * On a failure the block is skipped and the original exception bubbles, which lets a chain of these
 * handle its errors in one place at the end.
 */
inline fun <T> Result<T>.alsoCatching(block: (value: T) -> Unit): Result<T> =
    when (this) {
        is Result.Success<T> -> runCatching { block(value) }.map { this.value }
        is Result.Failure<T> -> Result.failure(exception)
    }

/**
 * Returns [transform] applied to the encapsulated exception, or the original value.
 *
 * Rethrows anything [transform] throws; see [recoverCatching] to capture it instead.
 */
inline fun <R, T : R> Result<T>.recover(transform: (exception: Throwable) -> R): Result<R> =
    when (this) {
        is Result.Failure<T> -> Result.success(transform(exception))
        is Result.Success<T> -> Result.success(value)
    }

/**
 * Returns [transform] applied to the encapsulated exception, or the original value.
 *
 * Captures anything [transform] throws as a failure; see [recover] to rethrow instead.
 */
inline fun <R, T : R> Result<T>.recoverCatching(transform: (exception: Throwable) -> R): Result<R> =
    when (this) {
        is Result.Failure<T> -> runCatching { transform(exception) }
        is Result.Success<T> -> Result.success(value)
    }

/** Runs [action] on the encapsulated value and returns this result unchanged. */
inline fun <T> Result<T>.onSuccess(action: (value: T) -> Unit): Result<T> {
    // Branches on the type rather than on `getOrNull() != null`, so a success holding `null`
    // still runs the action.
    if (this is Result.Success<T>) action(value)
    return this
}

/** Runs [action] on the encapsulated exception and returns this result unchanged. */
inline fun <T> Result<T>.onFailure(action: (exception: Throwable) -> Unit): Result<T> {
    if (this is Result.Failure<T>) action(exception)
    return this
}

/** Wraps the receiver as a successful result. */
fun <T> T.asSuccess(): Result<T> = Result.success(this)

/**
 * Runs [block] and wraps its outcome, capturing any [Throwable] as a failure.
 *
 * [CancellationException] is rethrown rather than captured, so cancelling the surrounding
 * coroutine is not mistaken for the block failing.
 */
// Catching Throwable is the contract: the caller asked for any failure to come back as a value.
@Suppress("TooGenericExceptionCaught")
inline fun <R> runCatching(block: () -> R): Result<R> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

/**
 * Runs [block] with the receiver as `this` and wraps its outcome, capturing any [Throwable] as a
 * failure.
 *
 * [CancellationException] is rethrown rather than captured, as in [runCatching].
 */
@Suppress("TooGenericExceptionCaught")
inline fun <T, R> T.runCatching(block: T.() -> R): Result<R> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
