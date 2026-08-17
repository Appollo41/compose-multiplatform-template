package com.appollo41.app.users.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appollo41.app.core.common.utils.onFailure
import com.appollo41.app.core.common.utils.runCatching
import com.appollo41.app.domain.user.User
import com.appollo41.app.domain.user.UserRepository
import com.appollo41.app.users.list.UserListContract.UiEvent
import com.appollo41.app.users.list.UserListContract.UiState
import com.appollo41.app.users.list.model.UserUiModel
import io.github.aakira.napier.Napier
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch

class UserListViewModel(private val userRepository: UserRepository) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()
    private fun setState(reducer: UiState.() -> UiState) = _state.getAndUpdate(reducer)

    private val events = MutableSharedFlow<UiEvent>()
    fun setEvent(event: UiEvent) = viewModelScope.launch { events.emit(event) }

    init {
        observeEvents()
        observeAllUsers()
    }

    private fun observeAllUsers() =
        viewModelScope.launch {
            userRepository.observeAllUsers().collect {
                setState {
                    copy(
                        users = it.mapAsUserUiModel(),
                    )
                }
            }
        }

    private fun observeEvents() =
        viewModelScope.launch {
            events.collect {
                when (it) {
                    UiEvent.GenerateRandomUser -> generateRandomUser()
                    UiEvent.RefreshUsers -> refreshUsers()
                }
            }
        }

    // The UI layer only sees `domain`, so the network/database exception types the repository can
    // throw are not on its classpath — a refresh failure is handled uniformly regardless of cause.
    private fun refreshUsers() =
        viewModelScope.launch {
            runCatching { userRepository.fetchUsers() }
                .onFailure { error -> Napier.w(throwable = error) { "Failed to refresh users." } }
        }

    private fun generateRandomUser() =
        viewModelScope.launch {
            userRepository.insertUser(
                name = Uuid.random().toString(),
                email = "developer@appollo41.com",
            )
        }

    private fun List<User>.mapAsUserUiModel() =
        this.map {
            UserUiModel(id = it.id, name = it.name, email = it.email)
        }
}
