package ru.course.cityservices.ui.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.data.repository.AuthRepository

@Composable
fun SplashRoute(
    auth: AuthRepository,
    onSessionChecked: (loggedIn: Boolean) -> Unit,
) {
    val viewModel: SplashViewModel = viewModel(factory = SplashViewModel.factory(auth = auth))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.sessionChecked) {
        if (state.sessionChecked) onSessionChecked(state.loggedIn)
    }

    SplashScreen()
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}
