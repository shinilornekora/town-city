package ru.course.cityservices.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.course.cityservices.data.repository.AuthRepository
import ru.course.cityservices.model.LoginResult

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val loggedIn: Boolean = false,
)

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {

    private val state = MutableStateFlow(value = LoginUiState())
    val uiState: StateFlow<LoginUiState> = state.asStateFlow()

    fun onUsernameChange(value: String) {
        state.update { current -> current.copy(username = value) }
    }

    fun onPasswordChange(value: String) {
        state.update { current -> current.copy(password = value) }
    }

    fun onDemoFill() {
        state.update { current -> current.copy(username = DEMO_LOGIN, password = DEMO_LOGIN) }
    }

    fun onLoginClick() {
        val current = state.value
        if (current.loading) return

        if (current.username.isBlank() || current.password.isBlank()) {
            state.update { it.copy(error = "Заполните имя пользователя и пароль") }
            return
        }

        state.update { it.copy(loading = true, error = null) }

        viewModelScope.launch {
            val result = auth.login(username = current.username, password = current.password)

            state.update { it.reduce(result = result) }
        }
    }

    companion object {

        private const val DEMO_LOGIN = "RUT"

        fun factory(auth: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { LoginViewModel(auth = auth) }
        }
    }
}

/**
 * Результат входа -> новое состояние экрана
 */
internal fun LoginUiState.reduce(result: LoginResult): LoginUiState = when (result) {
    is LoginResult.Success -> copy(loading = false, error = null, loggedIn = true)
    LoginResult.WrongCredentials -> copy(loading = false, error = "Неверное имя пользователя или пароль.")
    is LoginResult.ServerError -> copy(loading = false, error = result.message)
    LoginResult.NetworkError -> copy(loading = false, error = "Не удалось выполнить вход. Проверьте соединение.")
}
