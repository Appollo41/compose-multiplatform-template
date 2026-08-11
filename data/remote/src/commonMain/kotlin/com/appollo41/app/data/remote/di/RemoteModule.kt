package com.appollo41.app.data.remote.di

import com.appollo41.app.core.common.config.NetworkConfig
import com.appollo41.app.data.remote.ApiFactory
import com.appollo41.app.data.remote.users.UsersApi
import org.koin.dsl.module

val remoteModule = module {
    single<UsersApi> {
        ApiFactory.createUsersApi(client = get(), baseUrl = NetworkConfig.BASE_URL)
    }
}
