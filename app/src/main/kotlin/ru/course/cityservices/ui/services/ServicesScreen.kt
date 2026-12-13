package ru.course.cityservices.ui.services

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.data.repository.AuthRepository
import ru.course.cityservices.data.repository.NotificationsRepository
import ru.course.cityservices.data.repository.ServicesRepository
import ru.course.cityservices.model.Service
import ru.course.cityservices.ui.component.ServiceCard

@Composable
fun ServicesRoute(
    services: ServicesRepository,
    auth: AuthRepository,
    notifications: NotificationsRepository,
    analytics: AnalyticsTracker,
    onOpenService: (serviceId: Long) -> Unit,
    onRequests: () -> Unit,
    onNotifications: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val viewModel: ServicesViewModel = viewModel(
        factory = ServicesViewModel.factory(
            services = services,
            auth = auth,
            notifications = notifications,
            analytics = analytics,
        )
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.loggedOut) {
        if (state.loggedOut) onLoggedOut()
    }

    ServicesScreen(
        state = state,
        onOpen = { service ->
            viewModel.onServiceClick(service = service)
            onOpenService(service.id)
        },
        onRequests = onRequests,
        onNotifications = onNotifications,
        onLogout = viewModel::onLogoutClick,
    )
}

@Composable
fun ServicesScreen(
    state: ServicesUiState,
    onOpen: (Service) -> Unit,
    onRequests: () -> Unit,
    onNotifications: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = "Здравствуйте, ${state.userName}",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = "Каталог городских услуг",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onLogout) {
                Text(text = "Выйти")
            }
        }

        Spacer(modifier = Modifier.height(height = 12.dp))
        Row {
            Button(
                modifier = Modifier.weight(weight = 1f),
                onClick = onRequests,
            ) {
                Text(text = "Мои заявки")
            }
            Spacer(modifier = Modifier.width(width = 8.dp))
            Button(
                modifier = Modifier.weight(weight = 1f),
                onClick = onNotifications,
            ) {
                Text(text = if (state.unreadCount > 0) "Уведомления (${state.unreadCount})" else "Уведомления")
            }
        }

        state.error?.let { message ->
            Spacer(modifier = Modifier.height(height = 8.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(modifier = Modifier.height(height = 12.dp))

        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.services.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Каталог пуст. Проверьте соединение.")
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.weight(weight = 1f)) {
                    items(items = state.services, key = { service -> service.id }) { service ->
                        ServiceCard(
                            modifier = Modifier.padding(vertical = 6.dp),
                            service = service,
                            onOpen = onOpen,
                        )
                    }
                }
            }
        }
    }
}
