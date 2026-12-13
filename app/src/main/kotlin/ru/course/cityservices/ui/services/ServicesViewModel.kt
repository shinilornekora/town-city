package ru.course.cityservices.ui.services

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.data.repository.AuthRepository
import ru.course.cityservices.data.repository.NotificationsRepository
import ru.course.cityservices.data.repository.ServicesRepository
import ru.course.cityservices.model.CatalogResult
import ru.course.cityservices.model.Service

data class ServicesUiState(
    val userName: String = "",
    val loading: Boolean = true,
    val services: List<Service> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null,
    val loggedOut: Boolean = false,
)

class ServicesViewModel(
    private val services: ServicesRepository,
    private val auth: AuthRepository,
    notifications: NotificationsRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val state = MutableStateFlow(value = ServicesUiState())
    val uiState: StateFlow<ServicesUiState> = state.asStateFlow()

    init {
        loadCatalog()

        viewModelScope.launch {
            combine(auth.currentUser, notifications.unreadCount) { user, unread ->
                user?.displayName.orEmpty() to unread
            }.collect { (name, unread) ->
                state.update { it.copy(userName = name, unreadCount = unread) }
            }
        }
    }

    fun loadCatalog() {
        state.update { it.copy(loading = true) }

        viewModelScope.launch {
            val result = services.loadCatalog()

            state.update { it.reduce(result = result) }
        }
    }

    fun onServiceClick(service: Service) {
        analytics.track(event = "service_opened", params = mapOf("id" to service.id.toString()))
    }

    fun onLogoutClick() {
        // Выход выполняется в области ViewModel; переход на экран входа - только после завершения
        viewModelScope.launch {
            auth.logout()

            state.update { it.copy(loggedOut = true) }
        }
    }

    companion object {

        fun factory(
            services: ServicesRepository,
            auth: AuthRepository,
            notifications: NotificationsRepository,
            analytics: AnalyticsTracker,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ServicesViewModel(
                    services = services,
                    auth = auth,
                    notifications = notifications,
                    analytics = analytics,
                )
            }
        }
    }
}

internal fun ServicesUiState.reduce(result: CatalogResult): ServicesUiState = when (result) {
    is CatalogResult.Success -> copy(loading = false, services = result.services, error = null)
    CatalogResult.NetworkError -> copy(loading = false, error = "Не удалось загрузить каталог услуг")
}
