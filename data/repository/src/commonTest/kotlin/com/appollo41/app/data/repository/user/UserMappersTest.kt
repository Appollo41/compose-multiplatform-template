package com.appollo41.app.data.repository.user

import com.appollo41.app.data.local.db.UserEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class UserMappersTest {

    @Test
    fun `asUser copies every field`() {
        val entity = UserEntity(id = 7L, name = "Ada", email = "ada@example.com", sensitiveData = 42)

        val user = entity.asUser()

        assertEquals(7L, user.id)
        assertEquals("Ada", user.name)
        assertEquals("ada@example.com", user.email)
        assertEquals(42, user.sensitiveData)
    }

    @Test
    fun `asUser preserves negative locally assigned ids`() {
        val entity = UserEntity(id = -12L, name = "Local", email = "local@example.com", sensitiveData = 1)

        assertEquals(-12L, entity.asUser().id)
    }
}
