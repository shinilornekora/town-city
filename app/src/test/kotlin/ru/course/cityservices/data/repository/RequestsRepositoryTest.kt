package ru.course.cityservices.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.data.local.RequestEntity
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.model.CreateRequestResult
import ru.course.cityservices.model.RefreshResult
import ru.course.cityservices.model.RequestFieldErrors
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.testing.DataFixture
import ru.course.cityservices.testing.FIXED_NOW
import ru.course.cityservices.testing.FixedClock
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class RequestsRepositoryTest {

    private val data = DataFixture()
    private val repository = DefaultRequestsRepository(
        api = data.api,
        dao = data.dao,
        auth = data.auth,
        notifications = data.notifications,
        analytics = data.analytics,
        clock = FixedClock,
    )

    private val comment = "Яма у подъезда, примерно 30 см."
    private val address = "ул. Ленина, 12"

    @Test
    fun `ошибки полей возвращаются без обращения к серверу`() = runTest {
        val result = repository.create(serviceId = 1L, comment = "яма", address = " ")

        assertEquals(
            CreateRequestResult.ValidationError(
                RequestFieldErrors(
                    comment = "Комментарий слишком короткий (минимум 10 символов)",
                    address = "Адрес не заполнен",
                )
            ),
            result,
        )
        assertEquals(0, data.api.createCalls)
    }

    @Test
    fun `созданная заявка сохраняется в базе текущего пользователя`() = runTest {
        val result = repository.create(serviceId = 1L, comment = comment, address = address)

        assertTrue(result is CreateRequestResult.Created)
        assertEquals(listOf(1L), data.dao.forUser(userId = 1L).map { row -> row.userId })
    }

    @Test
    fun `при сбое сети заявка сохраняется на устройстве`() = runTest {
        data.api.failure = IOException("Тайм-аут запроса")

        val result = repository.create(serviceId = 1L, comment = comment, address = address)

        result as CreateRequestResult.SavedOffline
        assertEquals(RequestStatus.CREATED, result.request.status)
        assertEquals(FIXED_NOW.toEpochMilliseconds(), data.dao.forUser(userId = 1L).single().id)
    }

    @Test
    fun `без сессии заявка не создаётся`() = runTest {
        data.auth.logout()

        val result = repository.create(serviceId = 1L, comment = comment, address = address)

        assertEquals(CreateRequestResult.Failed(CreateRequestResult.FailureReason.NO_SESSION), result)
    }

    @Test
    fun `в списке только заявки вошедшего пользователя`() = runTest {
        data.dao.insert(entity(id = 1L, userId = 1L))
        data.dao.insert(entity(id = 2L, userId = 2L))

        val visible = repository.observeRequests().first()

        assertEquals(listOf(1L), visible.map { request -> request.id })
    }

    @Test
    fun `смена статуса на сервере обновляет базу и создаёт уведомление`() = runTest {
        data.dao.insert(entity(id = 10L, userId = 1L, status = "Создана"))
        data.api.serverRequests += dto(id = 10L, status = "Принята")
        data.api.serverRequests += dto(id = 11L, status = "В работе")

        val result = repository.refresh()

        assertEquals(RefreshResult.Updated(changedStatuses = 1), result)
        assertEquals("Принята", data.dao.forUser(userId = 1L).first { row -> row.id == 10L }.status)
        assertEquals(2, data.dao.forUser(userId = 1L).size)
        assertEquals(
            listOf("Статус заявки №10: Создана → Принята"),
            data.notifications.notifications.value.map { notification -> notification.text },
        )
    }

    @Test
    fun `сбой сети при обновлении - NetworkError`() = runTest {
        data.api.failure = IOException("Сеть недоступна")

        assertEquals(RefreshResult.NetworkError, repository.refresh())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `опрос статусов идёт раз в период и останавливается после выхода`() = runTest {
        backgroundScope.launch { repository.pollStatuses(period = 30.seconds) }
        runCurrent()

        advanceTimeBy(30.seconds + 1.milliseconds)
        assertEquals(1, data.api.requestsCalls)

        advanceTimeBy(30.seconds)
        assertEquals(2, data.api.requestsCalls)

        data.auth.logout()
        advanceTimeBy(90.seconds)
        assertEquals(2, data.api.requestsCalls)
    }

    private fun entity(id: Long, userId: Long, status: String = "Создана") = RequestEntity(
        id = id,
        userId = userId,
        serviceId = 1L,
        status = status,
        comment = comment,
        address = address,
        createdAt = FIXED_NOW,
    )

    private fun dto(id: Long, status: String) = RequestDto(
        id = id,
        userId = 1L,
        serviceId = 1L,
        status = status,
        comment = comment,
        address = address,
        createdAt = FIXED_NOW,
    )
}
