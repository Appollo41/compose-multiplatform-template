package com.appollo41.app.domain.user

import kotlinx.coroutines.flow.Flow

interface UserRepository {

    fun observeAllUsers(): Flow<List<User>>

    fun observeUser(id: Long): Flow<User?>

    suspend fun insertUser(name: String, email: String)

    suspend fun deleteUser(id: Long)

    /** Fetches users from the remote source and upserts them locally. */
    suspend fun fetchUsers()
}
