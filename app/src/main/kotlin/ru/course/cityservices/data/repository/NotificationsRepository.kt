package ru.course.cityservices.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.course.cityservices.model.Notification
import ru.course.cityservices.model.RequestStatus
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Clock

/**
 * Уведомления о смене статуса заявок (ADR-002). Хранятся в памяти, как и раньше,
 * но владелец у списка один - этот репозиторий
 */
interface NotificationsRepository {

    val notifications: StateFlow<List<Notification>>

    val unreadCount: Flow<Int>

    fun onStatusChanged(requestId: Long, from: RequestStatus, to: RequestStatus)

    fun markRead(notificationId: Long)

    fun clear()
}

class DefaultNotificationsRepository(
    private val clock: Clock = Clock.System,
) : NotificationsRepository {

    private val state = MutableStateFlow<List<Notification>>(value = emptyList())
    private val nextId = AtomicLong(1L)

    override val notifications: StateFlow<List<Notification>> = state.asStateFlow()

    override val unreadCount: Flow<Int> =
        state.map { list -> list.count { notification -> !notification.isRead } }

    override fun onStatusChanged(requestId: Long, from: RequestStatus, to: RequestStatus) {
        val notification = Notification(
            id = nextId.getAndIncrement(),
            requestId = requestId,
            text = "Статус заявки №$requestId: ${from.title} → ${to.title}",
            createdAt = clock.now(),
        )

        state.update { list -> listOf(notification) + list }
    }

    override fun markRead(notificationId: Long) {
        // Новый список с новой копией элемента - подписчики (и счётчик на каталоге) видят изменение
        state.update { list ->
            list.map { notification ->
                if (notification.id == notificationId) notification.copy(isRead = true) else notification
            }
        }
    }

    override fun clear() {
        state.value = emptyList()
    }
}
