package com.appollo41.app.data.remote.users.dto

import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Long,
    val name: String,
    val username: String? = null,
    val email: String,
)
