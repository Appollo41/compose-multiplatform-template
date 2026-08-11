package com.appollo41.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.appollo41.app.data.local.db.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Upsert
    suspend fun upsertUser(user: UserEntity)

    @Upsert
    suspend fun upsertAll(users: List<UserEntity>)

    @Query("SELECT * FROM UserEntity")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM UserEntity WHERE id = :id")
    fun observeUser(id: Long): Flow<UserEntity?>

    @Query("DELETE FROM UserEntity WHERE id = :id")
    suspend fun deleteUser(id: Long)
}
