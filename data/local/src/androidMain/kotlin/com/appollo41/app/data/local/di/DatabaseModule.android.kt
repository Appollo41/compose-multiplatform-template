package com.appollo41.app.data.local.di

import com.appollo41.app.data.local.db.AppDatabase
import com.appollo41.app.data.local.db.buildAppDatabase
import com.appollo41.app.data.local.db.getDatabaseBuilder
import org.koin.dsl.module

actual fun databaseModule() =
    module {
        single<AppDatabase> {
            buildAppDatabase(
                builder = getDatabaseBuilder(
                    context = get(),
                ),
            )
        }
    }
