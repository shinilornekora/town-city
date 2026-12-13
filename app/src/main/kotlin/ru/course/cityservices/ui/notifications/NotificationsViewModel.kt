package ru.course.cityservices.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.course.cityservices.data.repository.NotificationsRepository
import ru.course.cityservices.model.Notification

data class NotificationsUiState(
    val notifications: List<Notification> = emptyList(),
)

class NotificationsViewModel(
    private val notifications: NotificationsRepository,
) : ViewModel() {

    val uiState: StateFlow<NotificationsUiState> = notifications.notifications
        .map { list -> NotificationsUiState(notifications = list) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = NotificationsUiState(notifications = notifications.notifications.value),
        )

    fun onNotificationClick(notificationId: Long) {
        notifications.markRead(notificationId = notificationId)
    }

    companion object {

        fun factory(notifications: NotificationsRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { NotificationsViewModel(notifications = notifications) }
        }
    }
}
