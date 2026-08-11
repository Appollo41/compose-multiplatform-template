package com.appollo41.app.users.list.model

import androidx.compose.runtime.Stable

@Stable
data class UserUiModel(
    val id: Long,
    val name: String,
    val email: String,
)
