package com.appollo41.app.data.repository.user

import com.appollo41.app.data.local.db.UserEntity
import com.appollo41.app.domain.user.User

fun UserEntity.asUser() = User(
    id = this.id,
    name = this.name,
    email = this.email,
    sensitiveData = this.sensitiveData,
)
