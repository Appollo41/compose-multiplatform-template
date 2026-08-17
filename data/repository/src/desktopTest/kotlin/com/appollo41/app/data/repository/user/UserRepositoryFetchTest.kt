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
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

private class FakeUsersApi(private val users: List<UserDto>) : UsersApi {
    override suspend fun getUsers(): List<UserDto> = users
}

private class FailingUsersApi(private val error: Throwable) : UsersApi {
    override suspend fun getUsers(): List<UserDto> = throw error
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

    private fun failingRepository(error: Throwable) =
        UserRepositoryImpl(
            database = database,
            usersApi = FailingUsersApi(error),
            dispatcherProvider = DispatcherProvider(),
        )

    @Test
    fun `fetchUsers stores the mapped entities`() =
        runTest {
            val repository = repositoryOf(
                UserDto(id = 1L, name = "Leanne Graham", username = "Bret", email = "Sincere@april.biz"),
                UserDto(id = 2L, name = "Ervin Howell", username = "Antonette", email = "Shanna@melissa.tv"),
            )

            // getOrThrow so a failure surfaces its own cause rather than an empty-table assertion.
            repository.fetchUsers().getOrThrow()

            val stored = repository.observeAllUsers().first()
            assertEquals(2, stored.size)
            assertEquals(listOf(1L, 2L), stored.map { it.id })
            assertEquals("Leanne Graham", stored.first { it.id == 1L }.name)
        }

    @Test
    fun `fetchUsers reports a failing api as a failure rather than throwing`() =
        runTest {
            val boom = IllegalStateException("network down")
            val repository = failingRepository(boom)

            val result = repository.fetchUsers()

            assertTrue(result.isFailure)
            assertSame(boom, result.exceptionOrNull())
            assertEquals(0, repository.observeAllUsers().first().size)
        }

    @Test
    fun `fetchUsers twice upserts rather than duplicating`() =
        runTest {
            val repository = repositoryOf(
                UserDto(id = 1L, name = "Leanne Graham", username = "Bret", email = "Sincere@april.biz"),
            )

            repository.fetchUsers().getOrThrow()
            repository.fetchUsers().getOrThrow()

            assertEquals(1, repository.observeAllUsers().first().size)
        }

    @Test
    fun `a locally created user survives a fetch`() =
        runTest {
            val repository = repositoryOf(
                UserDto(id = 1L, name = "Leanne Graham", username = "Bret", email = "Sincere@april.biz"),
            )
            repository.insertUser(name = "Local", email = "local@example.com")

            repository.fetchUsers().getOrThrow()

            val stored = repository.observeAllUsers().first()
            assertEquals(2, stored.size)
            // The local row took a negative id, so the server id could not overwrite it.
            assertEquals(1, stored.count { it.id < 0 })
        }
}
