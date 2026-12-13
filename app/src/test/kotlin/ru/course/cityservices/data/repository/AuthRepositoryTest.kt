package ru.course.cityservices.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.course.cityservices.data.remote.AuthDto
import ru.course.cityservices.model.LoginResult
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.model.User
import ru.course.cityservices.testing.DEMO_SESSION
import ru.course.cityservices.testing.DataFixture
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class AuthRepositoryTest {

    private val data = DataFixture(session = null)

    @Test
    fun `успешный вход сохраняет сессию`() = runTest {
        val result = data.auth.login(username = "RUT", password = "RUT")

        assertEquals(LoginResult.Success(User(id = 1L, username = "RUT", displayName = "RUT MIIT")), result)
        assertEquals(DEMO_SESSION, data.sessionStore.session.value)
        assertEquals("RUT MIIT", data.auth.currentUser.first()?.displayName)
    }

    @Test
    fun `неверный пароль - WrongCredentials без сохранения сессии`() = runTest {
        data.api.loginResponse = AuthDto(
            success = false,
            userId = -1L,
            displayName = "",
            error = "Неверное имя пользователя или пароль.",
            errorCode = AuthDto.INVALID_CREDENTIALS,
        )

        assertEquals(LoginResult.WrongCredentials, data.auth.login(username = "RUT", password = "x"))
        assertNull(data.sessionStore.session.value)
    }

    @Test
    fun `недоступный сервер авторизации - ServerError с текстом сервера`() = runTest {
        data.api.loginResponse = AuthDto(
            success = false,
            userId = -1L,
            displayName = "",
            error = "Сервер авторизации недоступен. Попробуйте позже.",
            errorCode = AuthDto.SERVICE_UNAVAILABLE,
        )

        val result = data.auth.login(username = "RUT", password = "RUT")

        assertEquals(LoginResult.ServerError("Сервер авторизации недоступен. Попробуйте позже."), result)
    }

    @Test
    fun `сбой сети - NetworkError`() = runTest {
        data.api.failure = IOException("Сеть недоступна")

        assertEquals(LoginResult.NetworkError, data.auth.login(username = "RUT", password = "RUT"))
        assertNull(data.sessionStore.session.value)
    }

    @Test
    fun `отмена корутины не превращается в ошибку входа`() = runTest {
        data.api.failure = CancellationException("экран закрыт")

        val thrown = runCatching { data.auth.login(username = "RUT", password = "RUT") }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    @Test
    fun `выход очищает сессию и уведомления`() = runTest {
        data.auth.login(username = "RUT", password = "RUT")
        data.notifications.onStatusChanged(requestId = 1L, from = RequestStatus.CREATED, to = RequestStatus.ACCEPTED)

        data.auth.logout()

        assertNull(data.auth.currentUserOrNull())
        assertTrue(data.notifications.notifications.value.isEmpty())
    }
}
