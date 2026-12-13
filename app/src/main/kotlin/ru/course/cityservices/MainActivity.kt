package ru.course.cityservices

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.course.cityservices.app.CityServicesApplication
import ru.course.cityservices.navigation.CityServicesNavHost
import ru.course.cityservices.ui.theme.CityServicesTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Контейнер уже создан в Application; активность его только берёт
        val container = (application as CityServicesApplication).container

        setContent {
            CityServicesTheme {
                CityServicesNavHost(container = container)
            }
        }
    }
}
