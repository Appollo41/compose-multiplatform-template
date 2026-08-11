package com.appollo41.app.data.remote.users

import com.appollo41.app.core.networking.factory.NetworkingJson
import com.appollo41.app.data.remote.ApiFactory
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

private const val USERS_JSON = """
[
  {"id": 1, "name": "Leanne Graham", "username": "Bret", "email": "Sincere@april.biz"},
  {"id": 2, "name": "Ervin Howell", "username": "Antonette", "email": "Shanna@melissa.tv"}
]
"""

private fun jsonClient(engine: MockEngine) =
    HttpClient(engine) {
        install(ContentNegotiation) { json(NetworkingJson) }
    }

private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

class UsersApiTest {

    @Test
    fun `getUsers parses the response body`() =
        runTest {
            var requestedPath: String? = null
            val engine = MockEngine { request ->
                requestedPath = request.url.encodedPath
                respond(content = USERS_JSON, status = HttpStatusCode.OK, headers = jsonHeaders())
            }

            val users = ApiFactory.createUsersApi(jsonClient(engine), "https://example.com/").getUsers()

            assertEquals(2, users.size)
            assertEquals(1L, users[0].id)
            assertEquals("Leanne Graham", users[0].name)
            assertEquals("Sincere@april.biz", users[0].email)
            assertEquals("/users", requestedPath)
        }

    @Test
    fun `getUsers tolerates a missing username`() =
        runTest {
            val engine = MockEngine {
                respond(
                    content = """[{"id": 9, "name": "No Handle", "email": "nine@example.com"}]""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }

            val users = ApiFactory.createUsersApi(jsonClient(engine), "https://example.com/").getUsers()

            assertEquals(null, users.single().username)
        }
}
