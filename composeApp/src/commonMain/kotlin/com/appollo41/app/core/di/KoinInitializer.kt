package com.appollo41.app.core.di

import com.appollo41.app.core.common.coroutines.coroutinesModule
import com.appollo41.app.core.networking.di.networkingModule
import com.appollo41.app.data.local.di.databaseModule
import com.appollo41.app.data.remote.di.remoteModule
import com.appollo41.app.data.repository.di.repositoryModule
import com.appollo41.app.users.di.usersModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(
            databaseModule(),
            coroutinesModule,
            networkingModule,
            remoteModule,
            repositoryModule,
            usersModule,
        )
    }
}