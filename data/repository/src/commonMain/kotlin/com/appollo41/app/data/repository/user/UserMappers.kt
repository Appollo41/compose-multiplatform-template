package com.appollo41.app.data.repository.user

import com.appollo41.app.data.local.db.UserEntity
import com.appollo41.app.data.remote.users.dto.UserDto
import com.appollo41.app.domain.user.User

fun UserEntity.asUser() =
    User(
        id = this.id,
        name = this.name,
        email = this.email,
        sensitiveData = this.sensitiveData,
    )

fun UserDto.asUserEntity() =
    UserEntity(
        id = this.id,
        name = this.name,
        email = this.email,
        // Not carried on the wire.
        sensitiveData = 0,
    )
