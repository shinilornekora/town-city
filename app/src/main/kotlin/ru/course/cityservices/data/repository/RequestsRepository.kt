package ru.course.cityservices.data.repository

import android.database.sqlite.SQLiteException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.data.local.RequestDao
import ru.course.cityservices.data.local.RequestEntity
import ru.course.cityservices.data.mapper.statusOf
import ru.course.cityservices.data.mapper.toEntity
import ru.course.cityservices.data.mapper.toModel
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.domain.RequestValidator
import ru.course.cityservices.model.CreateRequestResult
import ru.course.cityservices.model.RefreshResult
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.model.ServiceRequest
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Заявки текущего пользователя (ADR-002): создание, локальное хранение в Room,
 * синхронизация статусов с сервером и периодический опрос
 */
interface RequestsRepository {

    fun observeRequests(): Flow<List<ServiceRequest>>

    suspend fun create(serviceId: Long, comment: String, address: String): CreateRequestResult

    suspend fun refresh(): RefreshResult

    /**
     * Бесконечный опрос статусов, пока есть вошедший пользователь.
     * Запускается один раз в области корутин приложения (AppContainer)
     */
    suspend fun pollStatuses(period: Duration = POLL_PERIOD)

    companion object {

        val POLL_PERIOD: Duration = 30.seconds
    }
}

class DefaultRequestsRepository(
    private val api: CityApi,
    private val dao: RequestDao,
    private val auth: AuthRepository,
    private val notifications: NotificationsRepository,
    private val analytics: AnalyticsTracker,
    private val clock: Clock = Clock.System,
) : RequestsRepository {

    // Опрос и ручное обновление не должны сравнивать статусы одновременно (иначе двойные уведомления)
    private val refreshLock = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRequests(): Flow<List<ServiceRequest>> =
        auth.currentUser.flatMapLatest { user ->
            if (user == null) {
                flowOf(value = emptyList())
            } else {
                dao.observeForUser(userId = user.id).map { rows -> rows.map { row -> row.toModel() } }
            }
        }

    override suspend fun create(
        serviceId: Long,
        comment: String,
        address: String,
    ): CreateRequestResult {
        val errors = RequestValidator.validate(comment = comment, address = address)
        if (!errors.isEmpty) {
            return CreateRequestResult.ValidationError(errors = errors)
        }

        val user = auth.currentUserOrNull()
            ?: return CreateRequestResult.Failed(reason = CreateRequestResult.FailureReason.NO_SESSION)

        val (row, sent) = try {
            val created = api.createRequest(
                userId = user.id,
                serviceId = serviceId,
                comment = comment,
                address = address,
            )

            created.toEntity() to true
        } catch (exception: IOException) {
            // Сеть недоступна: заявка сохраняется на устройстве со статусом «Создана»
            val now = clock.now()
            val local = RequestEntity(
                id = now.toEpochMilliseconds(),
                userId = user.id,
                serviceId = serviceId,
                status = RequestStatus.CREATED.title,
                comment = comment,
                address = address,
                createdAt = now,
            )

            local to false
        }

        try {
            dao.insert(request = row)
        } catch (exception: SQLiteException) {
            return CreateRequestResult.Failed(reason = CreateRequestResult.FailureReason.STORAGE)
        }

        return if (sent) {
            analytics.track(event = "request_created", params = mapOf("serviceId" to serviceId.toString()))
            CreateRequestResult.Created(request = row.toModel())
        } else {
            analytics.track(event = "request_saved_locally")
            CreateRequestResult.SavedOffline(request = row.toModel())
        }
    }

    override suspend fun refresh(): RefreshResult = refreshLock.withLock {
        val user = auth.currentUserOrNull() ?: return RefreshResult.NoSession

        val fromServer = try {
            api.getRequests(userId = user.id)
        } catch (exception: IOException) {
            analytics.track(event = "requests_refresh_failed")

            return RefreshResult.NetworkError
        }

        val localById = dao.forUser(userId = user.id).associateBy { row -> row.id }
        var changed = 0

        fromServer.forEach { server ->
            val old = localById[server.id]

            when {
                // Незнакомая серверная заявка: сохраняем без уведомления
                old == null -> dao.insert(request = server.toEntity())

                old.status != server.status -> {
                    dao.insert(request = server.toEntity())
                    notifications.onStatusChanged(
                        requestId = server.id,
                        from = statusOf(title = old.status),
                        to = statusOf(title = server.status),
                    )
                    changed++

                    analytics.track(
                        event = "request_status_changed",
                        params = mapOf("requestId" to server.id.toString())
                    )
                }
            }
        }

        RefreshResult.Updated(changedStatuses = changed)
    }

    override suspend fun pollStatuses(period: Duration) {
        auth.currentUser
            .map { user -> user?.id }
            .distinctUntilChanged()
            .collectLatest { userId ->
                if (userId == null) return@collectLatest

                while (true) {
                    delay(duration = period)
                    refresh()
                }
            }
    }
}
