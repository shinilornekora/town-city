package ru.course.cityservices.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.course.cityservices.data.repository.AuthRepository

data class SplashUiState(
    val sessionChecked: Boolean = false,
    val loggedIn: Boolean = false,
)

/**
 * Проверяет сохранённую сессию при запуске
 */
class SplashViewModel(private val auth: AuthRepository) : ViewModel() {

    private val state = MutableStateFlow(value = SplashUiState())
    val uiState: StateFlow<SplashUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val user = auth.currentUserOrNull()

            state.value = SplashUiState(sessionChecked = true, loggedIn = user != null)
        }
    }

    companion object {

        fun factory(auth: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SplashViewModel(auth = auth) }
        }
    }
}
