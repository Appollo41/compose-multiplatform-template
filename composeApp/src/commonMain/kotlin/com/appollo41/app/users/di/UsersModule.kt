package com.appollo41.app.users.di

import com.appollo41.app.users.details.UserDetailsViewModel
import com.appollo41.app.users.list.UserListViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val usersModule = module {

    viewModelOf(::UserListViewModel)

    viewModelOf(::UserDetailsViewModel)
}
