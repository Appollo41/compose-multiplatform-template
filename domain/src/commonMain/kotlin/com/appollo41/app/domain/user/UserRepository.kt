package com.appollo41.app.domain.user

import com.appollo41.app.core.common.utils.Result
import kotlinx.coroutines.flow.Flow

interface UserRepository {

    fun observeAllUsers(): Flow<List<User>>

    fun observeUser(id: Long): Flow<User?>

    suspend fun insertUser(name: String, email: String)

    suspend fun deleteUser(id: Long)

    /**
     * Fetches users from the remote source and upserts them locally.
     *
     * Returns the outcome rather than throwing: the UI layer only sees `domain`, so the network and
     * database exception types this can fail with are not on its classpath.
     */
    suspend fun fetchUsers(): Result<Unit>
}
