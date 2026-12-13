package ru.course.cityservices.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ru.course.cityservices.data.local.RequestEntity
import ru.course.cityservices.data.remote.AuthDto
import ru.course.cityservices.data.repository.DefaultRequestsRepository
import ru.course.cityservices.data.repository.DefaultServicesRepository
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.testing.DataFixture
import ru.course.cityservices.testing.FIXED_NOW
import ru.course.cityservices.testing.FixedClock
import ru.course.cityservices.testing.MainDispatcherRule
import ru.course.cityservices.ui.detail.ServiceDetailViewModel
import ru.course.cityservices.ui.login.LoginViewModel
import ru.course.cityservices.ui.notifications.NotificationsViewModel
import ru.course.cityservices.ui.requests.RequestsViewModel
import ru.course.cityservices.ui.services.ServicesViewModel
import java.io.IOException

// ViewModel проверяются на JVM с настоящими репозиториями поверх подменных сервера, базы и DataStore.
// Так проверяются сценарии экранов без эмулятора: что окажется в UiState после действия пользователя
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val data = DataFixture(session = null)
    private val services = DefaultServicesRepository(api = data.api, analytics = data.analytics)
    private val requests = DefaultRequestsRepository(
        api = data.api,
        dao = data.dao,
        auth = data.auth,
        notifications = data.notifications,
        analytics = data.analytics,
        clock = FixedClock,
    )

    // Вход

    @Test
    fun `вход с пустыми полями показывает ошибку и не идёт на сервер`() {
        val viewModel = LoginViewModel(auth = data.auth)

        viewModel.onLoginClick()

        assertEquals("Заполните имя пользователя и пароль", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.loggedIn)
    }

    @Test
    fun `успешный вход переводит состояние в loggedIn`() {
        val viewModel = LoginViewModel(auth = data.auth)

        viewModel.onDemoFill()
        viewModel.onLoginClick()

        assertTrue(viewModel.uiState.value.loggedIn)
        assertFalse(viewModel.uiState.value.loading)
    }

    @Test
    fun `неверный пароль показывается текстом ошибки`() {
        data.api.loginResponse = AuthDto(
            success = false,
            userId = -1L,
            displayName = "",
            errorCode = AuthDto.INVALID_CREDENTIALS,
        )
        val viewModel = LoginViewModel(auth = data.auth)

        viewModel.onUsernameChange(value = "RUT")
        viewModel.onPasswordChange(value = "123")
        viewModel.onLoginClick()

        assertEquals("Неверное имя пользователя или пароль.", viewModel.uiState.value.error)
    }

    // Каталог

    @Test
    fun `каталог, имя пользователя и счётчик уведомлений собираются в одно состояние`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        data.notifications.onStatusChanged(requestId = 1L, from = RequestStatus.CREATED, to = RequestStatus.ACCEPTED)

        val viewModel = ServicesViewModel(
            services = services,
            auth = data.auth,
            notifications = data.notifications,
            analytics = data.analytics,
        )

        val state = viewModel.uiState.value
        assertEquals("RUT MIIT", state.userName)
        assertEquals(2, state.services.size)
        assertEquals(1, state.unreadCount)
        assertFalse(state.loading)
    }

    @Test
    fun `ошибка каталога становится частью состояния экрана`() = runTest {
        data.api.failure = IOException("Сеть недоступна")

        val viewModel = ServicesViewModel(
            services = services,
            auth = data.auth,
            notifications = data.notifications,
            analytics = data.analytics,
        )

        assertEquals("Не удалось загрузить каталог услуг", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.loading)
    }

    @Test
    fun `выход завершается до перехода на экран входа`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        val viewModel = ServicesViewModel(
            services = services,
            auth = data.auth,
            notifications = data.notifications,
            analytics = data.analytics,
        )

        viewModel.onLogoutClick()

        assertTrue(viewModel.uiState.value.loggedOut)
        assertNull(data.sessionStore.session.value)
    }

    // Карточка услуги

    @Test
    fun `карточка получает услугу по идентификатору из ключа навигации`() = runTest {
        val viewModel = ServiceDetailViewModel(serviceId = 2L, services = services, requests = requests)

        assertEquals("Освещение", viewModel.uiState.value.service?.title)
        assertFalse(viewModel.uiState.value.loading)
    }

    @Test
    fun `ошибки полей заявки показываются у своих полей`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        val viewModel = ServiceDetailViewModel(serviceId = 1L, services = services, requests = requests)

        viewModel.onCommentChange(value = "Яма у подъезда, примерно 30 см.")
        viewModel.onSubmit()

        val state = viewModel.uiState.value
        assertNull(state.commentError)
        assertEquals("Адрес не заполнен", state.addressError)
        assertFalse(state.created)
    }

    @Test
    fun `созданная заявка переводит состояние в created`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        val viewModel = ServiceDetailViewModel(serviceId = 1L, services = services, requests = requests)

        viewModel.onCommentChange(value = "Яма у подъезда, примерно 30 см.")
        viewModel.onAddressChange(value = "ул. Ленина, 12")
        viewModel.onSubmit()

        assertTrue(viewModel.uiState.value.created)
        assertEquals(1, data.dao.forUser(userId = 1L).size)
    }

    @Test
    fun `заявка без сети остаётся на экране с сообщением`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        val viewModel = ServiceDetailViewModel(serviceId = 1L, services = services, requests = requests)
        data.api.failure = IOException("Тайм-аут запроса")

        viewModel.onCommentChange(value = "Яма у подъезда, примерно 30 см.")
        viewModel.onAddressChange(value = "ул. Ленина, 12")
        viewModel.onSubmit()

        assertEquals("Не удалось отправить заявку. Заявка сохранена локально.", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.created)
    }

    // Мои заявки

    @Test
    fun `фильтр по статусу применяется во ViewModel`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        data.dao.insert(entity(id = 1L, status = "Создана"))
        data.dao.insert(entity(id = 2L, status = "Выполнена"))
        val viewModel = RequestsViewModel(requests = requests)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(2, viewModel.uiState.value.requests.size)

        viewModel.onFilterSelect(status = RequestStatus.DONE)

        assertEquals(listOf(2L), viewModel.uiState.value.requests.map { request -> request.id })
        assertEquals(RequestStatus.DONE, viewModel.uiState.value.filter)
    }

    @Test
    fun `ошибка обновления заявок показывается на экране заявок`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        data.api.failure = IOException("Сеть недоступна")
        val viewModel = RequestsViewModel(requests = requests)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals("Не удалось обновить заявки", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.loading)
    }

    // Уведомления

    @Test
    fun `нажатие на уведомление отмечает его прочитанным`() = runTest {
        data.notifications.onStatusChanged(requestId = 5L, from = RequestStatus.ACCEPTED, to = RequestStatus.DONE)
        val viewModel = NotificationsViewModel(notifications = data.notifications)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val id = viewModel.uiState.value.notifications.single().id
        viewModel.onNotificationClick(notificationId = id)

        assertTrue(viewModel.uiState.value.notifications.single().isRead)
    }

    private fun entity(id: Long, status: String) = RequestEntity(
        id = id,
        userId = 1L,
        serviceId = 1L,
        status = status,
        comment = "Комментарий к заявке",
        address = "ул. Ленина, 12",
        createdAt = FIXED_NOW,
    )
}
