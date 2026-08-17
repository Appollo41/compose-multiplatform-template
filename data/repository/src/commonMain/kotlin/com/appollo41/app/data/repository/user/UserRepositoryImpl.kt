package com.appollo41.app.data.repository.user

import com.appollo41.app.core.common.coroutines.DispatcherProvider
import com.appollo41.app.core.common.utils.Result
import com.appollo41.app.core.common.utils.runCatching
import com.appollo41.app.data.local.db.AppDatabase
import com.appollo41.app.data.local.db.UserEntity
import com.appollo41.app.data.remote.users.UsersApi
import com.appollo41.app.domain.user.User
import com.appollo41.app.domain.user.UserRepository
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class UserRepositoryImpl(
    private val database: AppDatabase,
    private val usersApi: UsersApi,
    private val dispatcherProvider: DispatcherProvider,
) : UserRepository {

    override fun observeAllUsers(): Flow<List<User>> =
        database.users().observeAllUsers().map { users -> users.map { it.asUser() } }

    override fun observeUser(id: Long): Flow<User?> = database.users().observeUser(id = id).map { it?.asUser() }

    override suspend fun insertUser(name: String, email: String) =
        withContext(dispatcherProvider.io()) {
            database.users().upsertUser(
                user = UserEntity(
                    // Negative so a locally created user can never collide with a server id.
                    id = -Random.nextLong(from = 1, until = Long.MAX_VALUE),
                    name = name,
                    email = email,
                    sensitiveData = Random.nextInt(from = 1, until = 1_000),
                ),
            )
        }

    override suspend fun deleteUser(id: Long) =
        withContext(dispatcherProvider.io()) {
            database.users().deleteUser(id = id)
        }

    override suspend fun fetchUsers(): Result<Unit> =
        withContext(dispatcherProvider.io()) {
            runCatching {
                val users = usersApi.getUsers()
                database.users().upsertAll(users = users.map { it.asUserEntity() })
            }
        }
}
