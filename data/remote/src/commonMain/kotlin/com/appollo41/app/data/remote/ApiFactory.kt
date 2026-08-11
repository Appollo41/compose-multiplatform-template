package com.appollo41.app.data.remote

import com.appollo41.app.data.remote.users.UsersApi
import com.appollo41.app.data.remote.users.createUsersApi
import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.HttpClient

/**
 * Binds the typed Ktorfit APIs. Stateless: it neither owns nor caches clients, so the caller keeps
 * the client lifecycle. Hosting the builder here keeps Ktorfit off `:data:repository`'s classpath.
 */
object ApiFactory {

    fun createUsersApi(client: HttpClient, baseUrl: String): UsersApi = ktorfit(client, baseUrl).createUsersApi()

    private fun ktorfit(client: HttpClient, baseUrl: String): Ktorfit =
        Ktorfit.Builder()
            .httpClient(client)
            .baseUrl(baseUrl)
            .build()
}
