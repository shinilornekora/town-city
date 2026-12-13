package ru.course.cityservices.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import ru.course.cityservices.app.AppContainer
import ru.course.cityservices.ui.detail.ServiceDetailRoute
import ru.course.cityservices.ui.login.LoginRoute
import ru.course.cityservices.ui.notifications.NotificationsRoute
import ru.course.cityservices.ui.requests.RequestsRoute
import ru.course.cityservices.ui.services.ServicesRoute
import ru.course.cityservices.ui.splash.SplashRoute

/**
 * Корень интерфейса: стек переходов из ключей и сопоставление «ключ -> экран».
 * Зависимости экранам передаются из [AppContainer]; у каждого элемента стека
 * свои ViewModel (декоратор ViewModelStore)
 */
@Composable
fun CityServicesNavHost(container: AppContainer) {
    val backStack = rememberNavBackStack(Splash)

    Scaffold { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(paddingValues = innerPadding),
            onBack = { backStack.pop() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<Splash> {
                    SplashRoute(
                        auth = container.authRepository,
                        onSessionChecked = { loggedIn -> backStack.replaceWith(if (loggedIn) Services else Login) },
                    )
                }

                entry<Login> {
                    LoginRoute(
                        auth = container.authRepository,
                        onLoggedIn = { backStack.replaceWith(Services) },
                    )
                }

                entry<Services> {
                    ServicesRoute(
                        services = container.servicesRepository,
                        auth = container.authRepository,
                        notifications = container.notificationsRepository,
                        analytics = container.analytics,
                        onOpenService = { serviceId -> backStack.add(ServiceDetail(serviceId = serviceId)) },
                        onRequests = { backStack.add(Requests) },
                        onNotifications = { backStack.add(Notifications) },
                        onLoggedOut = { backStack.replaceWith(Login) },
                    )
                }

                entry<ServiceDetail> { key ->
                    ServiceDetailRoute(
                        serviceId = key.serviceId,
                        services = container.servicesRepository,
                        requests = container.requestsRepository,
                        onBack = { backStack.pop() },
                        onCreated = {
                            backStack.pop()
                            backStack.add(Requests)
                        },
                    )
                }

                entry<Requests> {
                    RequestsRoute(
                        requests = container.requestsRepository,
                        onBack = { backStack.pop() },
                    )
                }

                entry<Notifications> {
                    NotificationsRoute(
                        notifications = container.notificationsRepository,
                        onBack = { backStack.pop() },
                    )
                }
            },
        )
    }
}

private fun NavBackStack<NavKey>.pop() {
    // Корневой экран не снимается: стек не должен оставаться пустым
    if (size > 1) removeAt(lastIndex)
}

private fun NavBackStack<NavKey>.replaceWith(key: NavKey) {
    clear()
    add(key)
}
