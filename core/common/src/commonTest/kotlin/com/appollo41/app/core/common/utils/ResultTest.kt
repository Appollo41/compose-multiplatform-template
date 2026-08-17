package com.appollo41.app.core.common.utils

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private class Boom(message: String = "boom") : IllegalStateException(message)

class ResultTest {

    @Test
    fun `a success exposes its value`() {
        val result = Result.success(7)

        assertTrue(result.isSuccess)
        assertFalse(result.isFailure)
        assertEquals(7, result.getOrNull())
        assertEquals(7, result.getOrThrow())
        assertNull(result.exceptionOrNull())
    }

    @Test
    fun `a failure exposes its exception`() {
        val boom = Boom()
        val result = Result.failure<Int>(boom)

        assertTrue(result.isFailure)
        assertFalse(result.isSuccess)
        assertNull(result.getOrNull())
        assertSame(boom, result.exceptionOrNull())
        assertSame(boom, assertFailsWith<Boom> { result.getOrThrow() })
    }

    @Test
    fun `fold runs only the branch that matches`() {
        assertEquals("ok 1", Result.success(1).fold(onSuccess = { "ok $it" }, onFailure = { "err" }))
        assertEquals(
            "err boom",
            Result.failure<Int>(Boom()).fold(onSuccess = { "ok" }, onFailure = { "err ${it.message}" }),
        )
    }

    @Test
    fun `getOrElse and getOrDefault fall back only on failure`() {
        assertEquals(1, Result.success(1).getOrElse { -1 })
        assertEquals(-1, Result.failure<Int>(Boom()).getOrElse { -1 })
        assertEquals(1, Result.success(1).getOrDefault(-1))
        assertEquals(-1, Result.failure<Int>(Boom()).getOrDefault(-1))
    }

    @Test
    fun `map transforms a success and passes a failure through`() {
        assertEquals(2, Result.success(1).map { it * 2 }.getOrNull())

        val boom = Boom()
        assertSame(boom, Result.failure<Int>(boom).map { it * 2 }.exceptionOrNull())
    }

    @Test
    fun `map rethrows from a throwing transform`() {
        assertFailsWith<Boom> { Result.success(1).map { throw Boom() } }
    }

    @Test
    fun `mapCatching captures a throwing transform as a failure`() {
        val result = Result.success(1).mapCatching<Int, Int> { throw Boom() }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is Boom)
    }

    @Test
    fun `mapFailure replaces the exception and leaves a success alone`() {
        val mapped = Result.failure<Int>(Boom()).mapFailure { IllegalArgumentException("wrapped") }

        assertEquals("wrapped", mapped.exceptionOrNull()?.message)
        assertEquals(1, Result.success(1).mapFailure { Boom() }.getOrNull())
    }

    @Test
    fun `alsoCatching keeps the original value when the block succeeds`() {
        var seen: Int? = null

        val result = Result.success(3).alsoCatching { seen = it }

        assertEquals(3, seen)
        assertEquals(3, result.getOrNull())
    }

    @Test
    fun `alsoCatching turns a throwing block into a failure`() {
        val result = Result.success(3).alsoCatching { throw Boom() }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is Boom)
    }

    @Test
    fun `alsoCatching skips the block on a failure so errors bubble`() {
        var called = false

        val result = Result.failure<Int>(Boom()).alsoCatching { called = true }

        assertFalse(called)
        assertTrue(result.isFailure)
    }

    @Test
    fun `recover replaces a failure with a value`() {
        assertEquals(-1, Result.failure<Int>(Boom()).recover { -1 }.getOrNull())
        assertEquals(1, Result.success(1).recover { -1 }.getOrNull())
    }

    @Test
    fun `recoverCatching captures a throwing transform`() {
        val result = Result.failure<Int>(Boom()).recoverCatching<Int, Int> { throw Boom("again") }

        assertEquals("again", result.exceptionOrNull()?.message)
    }

    @Test
    fun `onSuccess and onFailure return the original result`() {
        val success = Result.success(1)
        val failure = Result.failure<Int>(Boom())

        assertSame(success, success.onSuccess { }.onFailure { })
        assertSame(failure, failure.onSuccess { }.onFailure { })
    }

    @Test
    fun `onSuccess fires for a success that holds null`() {
        var called = false

        Result.success<String?>(null).onSuccess { called = true }

        assertTrue(called, "onSuccess must key off the branch, not the nullability of the value")
    }

    @Test
    fun `onFailure fires only on a failure`() {
        var failures = 0

        Result.success(1).onFailure { failures++ }
        Result.failure<Int>(Boom()).onFailure { failures++ }

        assertEquals(1, failures)
    }

    @Test
    fun `runCatching wraps a thrown exception as a failure`() {
        val result = runCatching { throw Boom() }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is Boom)
    }

    @Test
    fun `runCatching rethrows CancellationException instead of capturing it`() {
        assertFailsWith<CancellationException> {
            runCatching { throw CancellationException("cancelled") }
        }
    }

    @Test
    fun `the receiver overload of runCatching passes the receiver to the block`() {
        assertEquals(5, "hello".runCatching { length }.getOrNull())
    }

    @Test
    fun `the receiver overload of runCatching rethrows CancellationException`() {
        assertFailsWith<CancellationException> {
            "hello".runCatching { throw CancellationException("cancelled") }
        }
    }

    @Test
    fun `asSuccess wraps a value`() {
        assertEquals(9, 9.asSuccess().getOrNull())
    }
}
