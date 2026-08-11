package com.appollo41.app.shared.di

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedModulesTest {

    @Test
    fun `sharedModules exposes every layer`() {
        // coroutines, networking, database, remote, repository
        assertEquals(5, sharedModules.size)
    }
}
