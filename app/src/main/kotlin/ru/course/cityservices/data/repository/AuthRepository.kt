package ru.course.cityservices.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.data.local.SessionStore
import ru.course.cityservices.data.mapper.toSessionData
import ru.course.cityservices.data.mapper.toUser
import ru.course.cityservices.data.remote.AuthDto
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.model.LoginResult
import ru.course.cityservices.model.User
import java.io.IOException

/**
 * Вход, выход и текущая сессия (ADR-002). Сессия хранится в DataStore и читается оттуда же,
 * поэтому после перезапуска процесса пользователь остаётся вошедшим
 */
interface AuthRepository {

    val currentUser: Flow<User?>

    suspend fun currentUserOrNull(): User?

    suspend fun login(username: String, password: String): LoginResult

    suspend fun logout()
}

class DefaultAuthRepository(
    private val api: CityApi,
    private val sessionStore: SessionStore,
    private val notifications: NotificationsRepository,
    private val analytics: AnalyticsTracker,
) : AuthRepository {

    override val currentUser: Flow<User?> =
        sessionStore.session.map { session -> session?.toUser() }

    override suspend fun currentUserOrNull(): User? = currentUser.first()

    override suspend fun login(username: String, password: String): LoginResult {
        val response = try {
            api.login(username = username, password = password)
        } catch (exception: IOException) {
            analytics.track(
                event = "login_error",
                params = mapOf("type" to exception.javaClass.simpleName)
            )

            return LoginResult.NetworkError
        }

        if (!response.success) {
            analytics.track(
                event = "login_failed",
                params = mapOf("reason" to (response.errorCode ?: "unknown"))
            )

            return when (response.errorCode) {
                AuthDto.SERVICE_UNAVAILABLE -> LoginResult.ServerError(
                    message = response.error ?: "Сервер авторизации недоступен."
                )

                else -> LoginResult.WrongCredentials
            }
        }

        val user = User(id = response.userId, username = username, displayName = response.displayName)
        sessionStore.save(data = user.toSessionData())
        analytics.track(event = "login_success", params = mapOf("user" to username))

        return LoginResult.Success(user = user)
    }

    override suspend fun logout() {
        sessionStore.clear()
        notifications.clear()

        analytics.track(event = "logout")
    }
}
