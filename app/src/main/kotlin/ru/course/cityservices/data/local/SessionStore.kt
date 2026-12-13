package ru.course.cityservices.data.local

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Сохранённая сессия в том виде, в каком она лежит на устройстве
 */
data class SessionData(val username: String, val userId: Long, val displayName: String)

/**
 * Хранилище сессии. Интерфейс нужен, чтобы репозиторий входа проверялся тестом без Android
 */
interface SessionStore {

    val session: Flow<SessionData?>

    suspend fun save(data: SessionData)

    suspend fun clear()
}

private val Context.sessionDataStore by preferencesDataStore(name = "session")

/**
 * Хранилище сессии на DataStore. Имя файла и ключи прежние - сохранённый вход не теряется
 */
class DataStoreSessionStore(private val context: Context) : SessionStore {

    override val session: Flow<SessionData?> = context.sessionDataStore.data.map { prefs ->
        val id = prefs[USER_ID] ?: return@map null
        val name = prefs[USERNAME] ?: return@map null

        SessionData(username = name, userId = id, displayName = prefs[DISPLAY_NAME] ?: name)
    }

    override suspend fun save(data: SessionData) {
        context.sessionDataStore.edit { prefs ->
            prefs[USER_ID] = data.userId
            prefs[USERNAME] = data.username
            prefs[DISPLAY_NAME] = data.displayName
        }
    }

    override suspend fun clear() {
        context.sessionDataStore.edit(transform = MutablePreferences::clear)
    }

    private companion object {

        val USER_ID = longPreferencesKey(name = "user_id")

        val USERNAME = stringPreferencesKey(name = "username")

        val DISPLAY_NAME = stringPreferencesKey(name = "display_name")
    }
}
