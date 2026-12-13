package ru.course.cityservices.analytics

import android.util.Log

/**
 * Реализация журнала событий на android.util.Log
 */
class AndroidEventLogger : EventLogger {

    override fun log(tag: String, message: String) {
        Log.d(tag, message)
    }
}
