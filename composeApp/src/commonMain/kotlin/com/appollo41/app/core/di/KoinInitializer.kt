package com.appollo41.app.core.di

import com.appollo41.app.shared.di.initKoin as initSharedKoin
import com.appollo41.app.users.di.usersModule
import org.koin.dsl.KoinAppDeclaration

fun initKoin(config: KoinAppDeclaration? = null) =
    initSharedKoin(uiModules = listOf(usersModule), config = config)
