package com.appollo41.app.data.repository.user

import com.appollo41.app.data.remote.users.dto.UserDto
import kotlin.test.Test
import kotlin.test.assertEquals

class UserDtoMapperTest {

    @Test
    fun `asUserEntity keeps the server id`() {
        val entity = UserDto(id = 3L, name = "Clementine", username = "clem", email = "clem@example.com")
            .asUserEntity()

        assertEquals(3L, entity.id)
        assertEquals("Clementine", entity.name)
        assertEquals("clem@example.com", entity.email)
    }

    @Test
    fun `asUserEntity defaults sensitiveData to zero because it is not on the wire`() {
        val entity = UserDto(id = 3L, name = "Clementine", username = null, email = "clem@example.com")
            .asUserEntity()

        assertEquals(0, entity.sensitiveData)
    }
}
