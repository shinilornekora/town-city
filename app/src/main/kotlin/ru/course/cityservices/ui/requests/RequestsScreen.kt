package ru.course.cityservices.ui.requests

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.data.repository.RequestsRepository
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.model.ServiceRequest
import ru.course.cityservices.ui.component.StatusBadge
import ru.course.cityservices.util.TimeFormat

@Composable
fun RequestsRoute(
    requests: RequestsRepository,
    onBack: () -> Unit,
) {
    val viewModel: RequestsViewModel = viewModel(factory = RequestsViewModel.factory(requests = requests))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    RequestsScreen(
        state = state,
        onFilterSelect = viewModel::onFilterSelect,
        onBack = onBack,
    )
}

@Composable
fun RequestsScreen(
    state: RequestsUiState,
    onFilterSelect: (RequestStatus?) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(weight = 1f),
                text = "Мои заявки",
                style = MaterialTheme.typography.headlineSmall,
            )
            TextButton(onClick = onBack) {
                Text(text = "Назад")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        StatusFilterChips(
            options = state.filters,
            selected = state.filter,
            onSelect = onFilterSelect,
        )
        Spacer(modifier = Modifier.height(height = 8.dp))

        state.error?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(height = 8.dp))
        }

        when {
            state.loading && state.requests.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.requests.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Заявок пока нет")
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.weight(weight = 1f)) {
                    items(items = state.requests, key = { request -> request.id }) { request ->
                        RequestCard(request = request)
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(
    request: ServiceRequest,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    modifier = Modifier.weight(weight = 1f),
                    text = "Заявка №${request.id}",
                    style = MaterialTheme.typography.titleSmall,
                )
                StatusBadge(status = request.status)
            }
            Spacer(modifier = Modifier.height(height = 4.dp))
            Text(
                text = request.comment,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Адрес: ${request.address}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = TimeFormat.relative(instant = request.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusFilterChips(
    options: List<RequestStatus>,
    selected: RequestStatus?,
    onSelect: (RequestStatus?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(state = rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = {
                Text(text = "Все")
            }
        )
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = {
                    Text(text = option.title)
                }
            )
        }
    }
}
