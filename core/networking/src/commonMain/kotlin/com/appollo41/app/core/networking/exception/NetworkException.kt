package com.appollo41.app.core.networking.exception

import io.ktor.http.HttpStatusCode

/**
 * Transport-tier failures produced by the shared HttpClient. Ktor's own exceptions are translated
 * into these at the client boundary, so no Ktor type escapes `core:networking`.
 */
sealed class NetworkException(cause: Throwable?) : Exception(cause) {

    /** The server responded with a non-2xx status. [statusCode] is that HTTP status. */
    class HttpException(val statusCode: Int, cause: Throwable?) : NetworkException(cause) {
        /** `true` when the status is 401 Unauthorized. */
        val isUnauthorized: Boolean get() = statusCode == HttpStatusCode.Unauthorized.value

        /** `true` when the status is 403 Forbidden. */
        val isForbidden: Boolean get() = statusCode == HttpStatusCode.Forbidden.value
    }

    /** The request produced no response: no connectivity, timeout, DNS, or another transport error. */
    class ConnectionException(cause: Throwable?) : NetworkException(cause)
}
