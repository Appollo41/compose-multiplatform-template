package com.appollo41.app.domain.user

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val sensitiveData: Int,
)
