package com.appollo41.app.core.networking.factory

import com.appollo41.app.core.networking.exception.NetworkException
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class NetworkExceptionMappingTest {

    private fun clientOf(engine: MockEngine) =
        HttpClient(engine) {
            installDefaultConfig(json = NetworkingJson, loggingTag = null)
        }

    @Test
    fun `non-2xx becomes HttpException carrying the status`() =
        runTest {
            val client = clientOf(MockEngine { respondError(HttpStatusCode.NotFound) })

            val error = assertFailsWith<NetworkException.HttpException> {
                client.get("https://example.com/anything")
            }

            assertEquals(404, error.statusCode)
        }

    @Test
    fun `401 is reported as unauthorized`() =
        runTest {
            val client = clientOf(MockEngine { respondError(HttpStatusCode.Unauthorized) })

            val error = assertFailsWith<NetworkException.HttpException> {
                client.get("https://example.com/anything")
            }

            assertTrue(error.isUnauthorized)
        }

    @Test
    fun `a transport failure becomes ConnectionException`() =
        runTest {
            // Any non-ResponseException throwable maps the same way; IOException is JVM-only
            // and would not resolve in a shared commonTest source set.
            val client = clientOf(MockEngine { throw IllegalStateException("no route to host") })

            assertFailsWith<NetworkException.ConnectionException> {
                client.get("https://example.com/anything")
            }
        }

    @Test
    fun `a 2xx response is returned unchanged`() =
        runTest {
            val client = clientOf(MockEngine { respond("ok", HttpStatusCode.OK) })

            assertEquals(HttpStatusCode.OK, client.get("https://example.com/anything").status)
        }
}
