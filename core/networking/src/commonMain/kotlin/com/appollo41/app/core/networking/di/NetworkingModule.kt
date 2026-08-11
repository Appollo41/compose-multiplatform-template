package com.appollo41.app.core.networking.di

import com.appollo41.app.core.networking.factory.HttpClientFactory
import org.koin.dsl.module

val networkingModule = module {
    single { HttpClientFactory.createHttpClient() }
}
