package com.appollo41.app.core.networking.factory

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine

/**
 * Builds Ktor clients on one shared, process-wide engine — the only resource holding a connection
 * pool and threads. Clients themselves are cheap wrappers built fresh per call and are not cached;
 * callers wanting a long-lived client hold onto the one they get.
 */
object HttpClientFactory {

    /** The single pooled engine, shared by every client this factory builds. */
    private val engine: HttpClientEngine = createHttpClientEngine()

    fun createHttpClient(loggingTag: String? = "HttpClient"): HttpClient =
        HttpClient(engine) {
            installDefaultConfig(json = NetworkingJson, loggingTag = loggingTag)
        }
}
