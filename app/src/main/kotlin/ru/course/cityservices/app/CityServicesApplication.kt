package ru.course.cityservices.app

import android.app.Application

/**
 * Точка сборки приложения. Контейнер создаётся один раз на процесс,
 * поэтому поворот экрана больше не пересоздаёт FakeApi, базу и репозитории
 */
class CityServicesApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        container = AppContainer(context = this)
    }
}
