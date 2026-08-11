package com.appollo41.app.data.repository.user

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.appollo41.app.core.common.coroutines.DispatcherProvider
import com.appollo41.app.data.local.db.AppDatabase
import com.appollo41.app.data.remote.users.UsersApi
import com.appollo41.app.data.remote.users.dto.UserDto
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private class FakeUsersApi(private val users: List<UserDto>) : UsersApi {
    override suspend fun getUsers(): List<UserDto> = users
}

class UserRepositoryFetchTest {

    private val database: AppDatabase = Room.inMemoryDatabaseBuilder<AppDatabase>()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    @AfterTest
    fun tearDown() = database.close()

    private fun repositoryOf(vararg users: UserDto) =
        UserRepositoryImpl(
            database = database,
            usersApi = FakeUsersApi(users.toList()),
            dispatcherProvider = DispatcherProvider(),
        )

    @Test
    fun `fetchUsers stores the mapped entities`() =
        runTest {
            val repository = repositoryOf(
                UserDto(id = 1L, name = "Leanne Graham", username = "Bret", email = "Sincere@april.biz"),
                UserDto(id = 2L, name = "Ervin Howell", username = "Antonette", email = "Shanna@melissa.tv"),
            )

            repository.fetchUsers()

            val stored = repository.observeAllUsers().first()
            assertEquals(2, stored.size)
            assertEquals(listOf(1L, 2L), stored.map { it.id })
            assertEquals("Leanne Graham", stored.first { it.id == 1L }.name)
        }

    @Test
    fun `fetchUsers twice upserts rather than duplicating`() =
        runTest {
            val repository = repositoryOf(
                UserDto(id = 1L, name = "Leanne Graham", username = "Bret", email = "Sincere@april.biz"),
            )

            repository.fetchUsers()
            repository.fetchUsers()

            assertEquals(1, repository.observeAllUsers().first().size)
        }

    @Test
    fun `a locally created user survives a fetch`() =
        runTest {
            val repository = repositoryOf(
                UserDto(id = 1L, name = "Leanne Graham", username = "Bret", email = "Sincere@april.biz"),
            )
            repository.insertUser(name = "Local", email = "local@example.com")

            repository.fetchUsers()

            val stored = repository.observeAllUsers().first()
            assertEquals(2, stored.size)
            // The local row took a negative id, so the server id could not overwrite it.
            assertEquals(1, stored.count { it.id < 0 })
        }
}
