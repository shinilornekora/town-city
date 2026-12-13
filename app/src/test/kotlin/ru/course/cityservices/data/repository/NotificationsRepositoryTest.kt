package ru.course.cityservices.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.testing.FixedClock

class NotificationsRepositoryTest {

    private val repository = DefaultNotificationsRepository(clock = FixedClock)

    @Test
    fun `новое уведомление появляется первым`() {
        repository.onStatusChanged(requestId = 1L, from = RequestStatus.CREATED, to = RequestStatus.ACCEPTED)
        repository.onStatusChanged(requestId = 2L, from = RequestStatus.ACCEPTED, to = RequestStatus.IN_PROGRESS)

        val texts = repository.notifications.value.map { notification -> notification.text }

        assertEquals(
            listOf("Статус заявки №2: Принята → В работе", "Статус заявки №1: Создана → Принята"),
            texts,
        )
    }

    @Test
    fun `отметка прочитано создаёт новую копию и уменьшает счётчик`() = runTest {
        repository.onStatusChanged(requestId = 1L, from = RequestStatus.CREATED, to = RequestStatus.ACCEPTED)
        val before = repository.notifications.value.single()

        repository.markRead(notificationId = before.id)

        val after = repository.notifications.value.single()
        assertEquals(true, after.isRead)
        assertEquals(false, before.isRead)
        assertNotSame(before, after)
        assertEquals(0, repository.unreadCount.first())
    }
}
