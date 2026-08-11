package com.appollo41.app.core.common.config

/** Endpoints the app talks to. */
object NetworkConfig {
    /** Trailing slash is required — Ktorfit resolves relative paths against it. */
    const val BASE_URL = "https://jsonplaceholder.typicode.com/"
}
