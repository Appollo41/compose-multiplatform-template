package com.appollo41.app.data.repository.di

import com.appollo41.app.data.repository.user.UserRepositoryImpl
import com.appollo41.app.domain.user.UserRepository
import org.koin.dsl.bind
import org.koin.dsl.module

val repositoryModule = module {
    single {
        UserRepositoryImpl(
            database = get(),
            usersApi = get(),
            dispatcherProvider = get(),
        )
    } bind UserRepository::class
}
