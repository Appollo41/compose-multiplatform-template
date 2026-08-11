package com.appollo41.app.core.common.coroutines

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class DispatcherProviderTest {

    @Test
    fun `io returns a dispatcher`() {
        assertNotNull(DispatcherProvider().io())
    }

    @Test
    fun `io returns the same dispatcher on repeated calls`() {
        val provider = DispatcherProvider()
        assertSame(provider.io(), provider.io())
    }
}
