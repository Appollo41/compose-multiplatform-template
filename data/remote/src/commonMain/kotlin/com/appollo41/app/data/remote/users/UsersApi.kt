package com.appollo41.app.data.remote.users

import com.appollo41.app.data.remote.users.dto.UserDto
import de.jensklingenberg.ktorfit.http.GET

interface UsersApi {

    @GET("users")
    suspend fun getUsers(): List<UserDto>
}
