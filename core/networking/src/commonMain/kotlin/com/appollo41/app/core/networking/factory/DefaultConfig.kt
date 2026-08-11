package com.appollo41.app.core.networking.factory

import com.appollo41.app.core.networking.exception.NetworkException
import io.github.aakira.napier.Napier
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.Json

/** The platform HttpClient engine: OkHttp on Android and desktop, Darwin on iOS. */
internal expect fun createHttpClientEngine(): HttpClientEngine

/** Single shared Json instance used by every client this module builds. */
val NetworkingJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

private fun Throwable.asNetworkException(): Throwable =
    when (this) {
        is CancellationException, is NetworkException -> this
        is ResponseException -> NetworkException.HttpException(statusCode = response.status.value, cause = this)
        else -> NetworkException.ConnectionException(cause = this)
    }

/**
 * Default configuration for every HttpClient built by [HttpClientFactory]: JSON content
 * negotiation, `Content-Type: application/json` on outgoing requests, sanitized Napier logging,
 * and a response validator translating Ktor failures into
 * [com.appollo41.app.core.networking.exception.NetworkException].
 *
 * [loggingTag] is the Napier tag for HTTP logs; `null` disables logging entirely.
 * [userAgent], when non-null, sets `User-Agent` on every request.
 */
fun HttpClientConfig<*>.installDefaultConfig(
    json: Json,
    userAgent: String? = null,
    loggingTag: String? = "HttpClient",
) {
    expectSuccess = true

    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, _ -> throw cause.asNetworkException() }
    }

    defaultRequest { contentType(ContentType.Application.Json) }

    install(ContentNegotiation) { json(json) }

    if (userAgent != null) {
        install(UserAgent) {
            agent = userAgent
        }
    }

    installSanitizedLogging(loggingTag)
}

/** Napier-backed HTTP logging with `Authorization` redacted; a `null` [loggingTag] disables it. */
private fun HttpClientConfig<*>.installSanitizedLogging(loggingTag: String?) {
    if (loggingTag == null) return
    install(Logging) {
        logger = object : Logger {
            override fun log(message: String) {
                Napier.v(tag = loggingTag) { message }
            }
        }
        level = LogLevel.ALL
        sanitizeHeader { it == HttpHeaders.Authorization }
    }
}
