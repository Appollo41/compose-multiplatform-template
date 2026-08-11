package com.appollo41.app.users.repository

import com.appollo41.app.core.common.coroutines.DispatcherProvider
import com.appollo41.app.data.local.db.AppDatabase
import com.appollo41.app.data.local.db.UserEntity
import kotlinx.coroutines.withContext
import kotlin.random.Random

class UserRepository(
    private val database: AppDatabase,
    private val dispatcherProvider: DispatcherProvider,
) {

    fun observeAllUsers() = database.users().observeAllUsers()

    fun observeUser(id: Long) = database.users().observeUser(id = id)

    suspend fun insertUser(name: String, email: String) = withContext(dispatcherProvider.io()) {
        database.users().insertUser(
            user = UserEntity(
                id = -Random.nextLong(from = 1, until = Long.MAX_VALUE),
                name = name,
                email = email,
                sensitiveData = Random.nextInt(from = 1, until = 1_000),
            ),
        )
    }

    suspend fun deleteUser(id: Long) {
        withContext(dispatcherProvider.io()) {
            database.users().deleteUser(id = id)
        }
    }
}
