package com.appollo41.app.shared.di

import com.appollo41.app.core.common.coroutines.coroutinesModule
import com.appollo41.app.core.networking.di.networkingModule
import com.appollo41.app.data.local.di.databaseModule
import com.appollo41.app.data.remote.di.remoteModule
import com.appollo41.app.data.repository.di.repositoryModule
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/** Every non-UI Koin module, in dependency order. */
val sharedModules: List<Module> = listOf(
    coroutinesModule,
    networkingModule,
    databaseModule(),
    remoteModule,
    repositoryModule,
)

/**
 * Starts Koin with [sharedModules] plus any [uiModules] the presentation layer contributes —
 * ViewModels live above this module, so they are passed in rather than declared here.
 */
fun initKoin(uiModules: List<Module> = emptyList(), config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(sharedModules + uiModules)
    }
}
