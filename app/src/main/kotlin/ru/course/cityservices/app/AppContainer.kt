package ru.course.cityservices.app

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.analytics.AndroidEventLogger
import ru.course.cityservices.data.local.AppDatabase
import ru.course.cityservices.data.local.DataStoreSessionStore
import ru.course.cityservices.data.local.SessionStore
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.data.remote.FakeApi
import ru.course.cityservices.data.repository.AuthRepository
import ru.course.cityservices.data.repository.DefaultAuthRepository
import ru.course.cityservices.data.repository.DefaultNotificationsRepository
import ru.course.cityservices.data.repository.DefaultRequestsRepository
import ru.course.cityservices.data.repository.DefaultServicesRepository
import ru.course.cityservices.data.repository.NotificationsRepository
import ru.course.cityservices.data.repository.RequestsRepository
import ru.course.cityservices.data.repository.ServicesRepository

/**
 * Ручной контейнер зависимостей (ADR-001). Создаётся один раз в [CityServicesApplication]
 * и только собирает объекты: бизнес-операций в нём нет.
 * Наружу видны репозитории и аналитика; сеть, база и DataStore остаются внутри
 */
class AppContainer(context: Context) {

    /**
     * Область корутин приложения: живёт столько же, сколько процесс.
     * Главный поток - как и прежде, все обращения к FakeApi идут из одного потока
     */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val analytics: AnalyticsTracker = AnalyticsTracker(logger = AndroidEventLogger())

    private val api: CityApi = FakeApi()

    private val database: AppDatabase = Room.databaseBuilder(
        context = context.applicationContext,
        klass = AppDatabase::class.java,
        name = "city-services.db",
    ).build()

    private val sessionStore: SessionStore = DataStoreSessionStore(context = context.applicationContext)

    val notificationsRepository: NotificationsRepository = DefaultNotificationsRepository()

    val authRepository: AuthRepository = DefaultAuthRepository(
        api = api,
        sessionStore = sessionStore,
        notifications = notificationsRepository,
        analytics = analytics,
    )

    val servicesRepository: ServicesRepository = DefaultServicesRepository(
        api = api,
        analytics = analytics,
    )

    val requestsRepository: RequestsRepository = DefaultRequestsRepository(
        api = api,
        dao = database.requestDao(),
        auth = authRepository,
        notifications = notificationsRepository,
        analytics = analytics,
    )

    init {
        // Опрос статусов заявок раз в 30 секунд, пока пользователь вошёл (ADR-002)
        applicationScope.launch { requestsRepository.pollStatuses() }
    }
}
