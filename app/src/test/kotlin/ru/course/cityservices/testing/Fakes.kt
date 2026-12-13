package ru.course.cityservices.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.data.local.RequestDao
import ru.course.cityservices.data.local.RequestEntity
import ru.course.cityservices.data.local.SessionData
import ru.course.cityservices.data.local.SessionStore
import ru.course.cityservices.data.remote.AuthDto
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.data.remote.ServiceDto
import ru.course.cityservices.data.repository.DefaultAuthRepository
import ru.course.cityservices.data.repository.DefaultNotificationsRepository
import kotlin.time.Clock
import kotlin.time.Instant

// Подменные реализации для JVM-тестов: без Android, без задержек, полностью предсказуемые

val FIXED_NOW: Instant = Instant.fromEpochMilliseconds(1_700_000_000_000L)

object FixedClock : Clock {

    override fun now(): Instant = FIXED_NOW
}

fun silentAnalytics(): AnalyticsTracker = AnalyticsTracker(logger = { _, _ -> }, clock = FixedClock)

val DEMO_SESSION = SessionData(username = "RUT", userId = 1L, displayName = "RUT MIIT")

class FakeSessionStore(initial: SessionData? = null) : SessionStore {

    override val session = MutableStateFlow(value = initial)

    override suspend fun save(data: SessionData) {
        session.value = data
    }

    override suspend fun clear() {
        session.value = null
    }
}

class FakeRequestDao : RequestDao {

    val rows = MutableStateFlow<Map<Long, RequestEntity>>(value = emptyMap())

    override suspend fun insert(request: RequestEntity) {
        rows.update { current -> current + (request.id to request) }
    }

    override fun observeForUser(userId: Long): Flow<List<RequestEntity>> =
        rows.map { current -> select(current = current, userId = userId) }

    override suspend fun forUser(userId: Long): List<RequestEntity> =
        select(current = rows.value, userId = userId)

    private fun select(current: Map<Long, RequestEntity>, userId: Long) =
        current.values.filter { row -> row.userId == userId }.sortedByDescending { row -> row.createdAt }
}

/**
 * Управляемый «сервер»: ответы задаются в тесте, [failure] выбрасывается из любого вызова
 */
class StubCityApi : CityApi {

    var loginResponse = AuthDto(success = true, userId = 1L, displayName = "RUT MIIT")
    var services = listOf(
        ServiceDto(id = 1L, title = "Уборка снега", description = "Расчистка снега.", category = "Дороги"),
        ServiceDto(id = 2L, title = "Освещение", description = "Неисправный фонарь.", category = "Дворы"),
    )
    val serverRequests = mutableListOf<RequestDto>()
    var failure: Throwable? = null

    var catalogCalls = 0
        private set
    var createCalls = 0
        private set
    var requestsCalls = 0
        private set

    private var nextId = 500L

    override suspend fun login(username: String, password: String): AuthDto {
        failure?.let { throw it }
        return loginResponse
    }

    override suspend fun getServices(): List<ServiceDto> {
        catalogCalls++
        failure?.let { throw it }
        return services
    }

    override suspend fun getRequests(userId: Long): List<RequestDto> {
        requestsCalls++
        failure?.let { throw it }
        return serverRequests.filter { request -> request.userId == userId }
    }

    override suspend fun createRequest(
        userId: Long,
        serviceId: Long,
        comment: String,
        address: String,
    ): RequestDto {
        createCalls++
        failure?.let { throw it }

        val created = RequestDto(
            id = nextId++,
            userId = userId,
            serviceId = serviceId,
            status = "Создана",
            comment = comment,
            address = address,
            createdAt = FIXED_NOW,
        )
        serverRequests += created

        return created
    }
}

/**
 * Набор связанных объектов слоя данных для одного теста
 */
class DataFixture(session: SessionData? = DEMO_SESSION) {

    val api = StubCityApi()
    val dao = FakeRequestDao()
    val sessionStore = FakeSessionStore(initial = session)
    val analytics = silentAnalytics()
    val notifications = DefaultNotificationsRepository(clock = FixedClock)
    val auth = DefaultAuthRepository(
        api = api,
        sessionStore = sessionStore,
        notifications = notifications,
        analytics = analytics,
    )
}

/**
 * Подменяет главный поток (Dispatchers.Main) тестовым на время теста ViewModel
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
